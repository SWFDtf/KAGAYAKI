package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Energiestrahl, der ein 2D-Distanzfeld per Sphere-Tracing abfährt und am Treffer Funken erzeugt ({@code #1561}).
 *
 * <p>{@link #fire(float, float, float, float)} wird pro Bild neu aufgerufen und liest das Feld dabei frisch aus,
 * deshalb unterbricht ein bewegtes Hindernis den Strahl im selben Bild. Der Schritt ist stets höchstens so groß wie
 * der Abstand zum nächsten Hindernis, der Strahl dringt also nicht ein. Am Treffer entstehen {@code sparkCount}
 * Funken, die in die Richtung der Strahlspiegelung gestreut werden. {@link #updateSparks(float)} bewegt sie
 * mit Schwerkraft fort. Dies ist die CPU-Referenz; der Raymarch im Fragment-Shader ist nicht enthalten.</p>
 */
public final class SdfRayLaser {

    /** Abstand, ab dem ein Punkt als Treffer gilt. */
    public static final float HIT_EPSILON = 1e-3f;

    /** Lebensdauer eines Funkens in Sekunden. */
    public static final float SPARK_LIFETIME = 1f;

    private static final int MAX_STEPS = 256;
    private static final float GRAVITY = 9.8f;

    /** Signiertes Distanzfeld: negativ im Hindernis, positiv im freien Raum. */
    @FunctionalInterface
    public interface Sdf {

        /**
         * Distanz eines Punktes zur nächsten Oberfläche.
         *
         * @param x X-Koordinate
         * @param y Y-Koordinate
         * @return Distanz ({@code >= 0} außerhalb von Hindernissen)
         */
        float distance(float x, float y);
    }

    /**
     * Ergebnis eines Strahlschusses.
     *
     * @param hit {@code true}, wenn der Strahl auf ein Hindernis trifft
     * @param x X-Koordinate des Endpunkts
     * @param y Y-Koordinate des Endpunkts
     * @param length zurückgelegte Länge bis zum Endpunkt
     */
    public record Hit(boolean hit, float x, float y, float length) {
    }

    /**
     * Funke mit Position, Geschwindigkeit und Alter.
     *
     * @param x X-Position
     * @param y Y-Position (Y wächst nach unten, Schwerkraft zeigt in +Y)
     * @param vx Geschwindigkeit in X
     * @param vy Geschwindigkeit in Y
     * @param age Alter in Sekunden
     */
    public record Spark(float x, float y, float vx, float vy, float age) {
    }

    private final Sdf field;
    private final float maxLength;
    private final int sparkCount;
    private final List<Spark> sparks = new ArrayList<>();

    /**
     * Erstellt den Laser.
     *
     * @param field Distanzfeld der Hindernisse
     * @param maxLength größte Strahllänge ({@code > 0})
     * @param sparkCount Funken je Treffer ({@code >= 0})
     * @throws NullPointerException bei {@code field == null}
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public SdfRayLaser(Sdf field, float maxLength, int sparkCount) {
        this.field = Objects.requireNonNull(field, "field");
        if (!(maxLength > 0f) || sparkCount < 0) {
            throw new IllegalArgumentException("maxLength > 0 und sparkCount >= 0 verlangt");
        }
        this.maxLength = maxLength;
        this.sparkCount = sparkCount;
    }

    /**
     * Schießt den Strahl von einem Ursprung in eine Richtung und erzeugt bei Treffer Funken.
     *
     * @param originX Ursprung X
     * @param originY Ursprung Y
     * @param dirX Richtung X (wird normiert)
     * @param dirY Richtung Y (wird normiert)
     * @return Trefferinformation
     * @throws IllegalArgumentException bei Nullrichtung
     */
    public Hit fire(float originX, float originY, float dirX, float dirY) {
        float len = (float) Math.hypot(dirX, dirY);
        if (!(len > 0f)) {
            throw new IllegalArgumentException("Richtung darf nicht null sein");
        }
        float ux = dirX / len;
        float uy = dirY / len;
        float travelled = 0f;
        for (int step = 0; step < MAX_STEPS && travelled < maxLength; step++) {
            float x = originX + ux * travelled;
            float y = originY + uy * travelled;
            float d = field.distance(x, y);
            if (d <= HIT_EPSILON) {
                Hit hit = new Hit(true, x, y, travelled);
                spawnSparks(hit, ux, uy);
                return hit;
            }
            travelled += Math.max(d, HIT_EPSILON);
        }
        float end = Math.min(travelled, maxLength);
        return new Hit(false, originX + ux * end, originY + uy * end, end);
    }

    /**
     * Die aktuellen Funken.
     *
     * @return unveränderliche Kopie der Funkenliste
     */
    public List<Spark> sparks() {
        return List.copyOf(sparks);
    }

    /**
     * Bewegt die Funken um einen Zeitschritt; Funken erlöschen nach {@link #SPARK_LIFETIME} Sekunden.
     *
     * @param dt Sekunden ({@code > 0})
     * @throws IllegalArgumentException bei {@code dt <= 0}
     */
    public void updateSparks(float dt) {
        if (!(dt > 0f)) {
            throw new IllegalArgumentException("dt muss > 0 sein");
        }
        List<Spark> alive = new ArrayList<>(sparks.size());
        for (Spark s : sparks) {
            float age = s.age() + dt;
            if (age >= SPARK_LIFETIME) {
                continue;
            }
            float vy = s.vy() + GRAVITY * dt;
            alive.add(new Spark(s.x() + s.vx() * dt, s.y() + vy * dt, s.vx(), vy, age));
        }
        sparks.clear();
        sparks.addAll(alive);
    }

    private void spawnSparks(Hit hit, float ux, float uy) {
        float nx = (field.distance(hit.x() + 1e-2f, hit.y()) - field.distance(hit.x() - 1e-2f, hit.y())) * 50f;
        float ny = (field.distance(hit.x(), hit.y() + 1e-2f) - field.distance(hit.x(), hit.y() - 1e-2f)) * 50f;
        float nl = (float) Math.hypot(nx, ny);
        if (nl > 0f) {
            nx /= nl;
            ny /= nl;
        }
        float dot = ux * nx + uy * ny;
        float rx = ux - 2f * dot * nx;
        float ry = uy - 2f * dot * ny;
        for (int i = 0; i < sparkCount; i++) {
            float spread = (i - (sparkCount - 1) / 2f) * 0.3f;
            float sx = rx * 4f - ry * spread;
            float sy = ry * 4f + rx * spread - 2f;
            sparks.add(new Spark(hit.x(), hit.y(), sx, sy, 0f));
        }
    }
}
