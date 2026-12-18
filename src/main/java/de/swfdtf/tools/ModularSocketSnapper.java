package de.swfdtf.tools;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Präzisions-Snapping für den Level-Editor: Socket-, Grid-, Vertex- und Surface-Ray-Snap sowie Winkel-Inkremente
 * ({@code #3848}).
 *
 * <p>Die Drehung eines Prefabs ist eine Vierteldrehung um die Y-Achse ({@code quarterTurnsY} in {@code 0..3}). Sie
 * wird über Vorzeichenwechsel und Vertauschen von X und Z berechnet, ohne {@code sin}/{@code cos}. Dadurch sind
 * Socket-Positionen mit gerundeten Maßen exakt. Ein Socket-Snap liefert die neue Position des beweglichen Prefabs;
 * die Abweichung wird über {@link #socketDeviation(Prefab, Socket, Prefab, Socket)} unabhängig von der Snap-Rechnung
 * gemessen.</p>
 *
 * <p>Nicht in der Studio-Oberfläche verdrahtet; nur als Rechen- und Prüfkomponente verfügbar.</p>
 */
public final class ModularSocketSnapper {

    /** Erlaubte Winkel-Inkremente in Grad. */
    public static final Set<Integer> ANGLE_INCREMENTS = Set.of(15, 45, 90);

    /**
     * Punkt oder Vektor im Raum.
     *
     * @param x X-Komponente
     * @param y Y-Komponente
     * @param z Z-Komponente
     */
    public record Point(float x, float y, float z) {
    }

    /**
     * Anschlussstelle eines Prefabs in lokalen Koordinaten.
     *
     * @param id    Socket-Name, z. B. {@code east}
     * @param local lokale Position relativ zum Prefab-Ursprung (vor der Drehung)
     */
    public record Socket(String id, Point local) {
        /** Prüft die Komponenten. */
        public Socket {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(local, "local");
        }
    }

    /**
     * Platziertes Prefab.
     *
     * @param position       Weltposition des Ursprungs
     * @param quarterTurnsY  Drehung um die Y-Achse in Vierteldrehungen, {@code 0..3}
     */
    public record Prefab(Point position, int quarterTurnsY) {
        /** Prüft die Komponenten und den Wertebereich der Drehung. */
        public Prefab {
            Objects.requireNonNull(position, "position");
            if (quarterTurnsY < 0 || quarterTurnsY > 3) {
                throw new IllegalArgumentException("quarterTurnsY muss zwischen 0 und 3 liegen: " + quarterTurnsY);
            }
        }
    }

    /** Nicht instanziierbar. */
    private ModularSocketSnapper() {
    }

    /**
     * Dreht einen lokalen Punkt um die Y-Achse in Vierteldrehungen (exakt, ohne Trigonometrie).
     *
     * @param p            lokaler Punkt
     * @param quarterTurns Anzahl der Vierteldrehungen, {@code 0..3}
     * @return gedrehter Punkt
     */
    public static Point rotateY(Point p, int quarterTurns) {
        return switch (quarterTurns) {
            case 0 -> p;
            case 1 -> new Point(p.z(), p.y(), -p.x());
            case 2 -> new Point(-p.x(), p.y(), -p.z());
            case 3 -> new Point(-p.z(), p.y(), p.x());
            default -> throw new IllegalArgumentException("quarterTurns muss zwischen 0 und 3 liegen");
        };
    }

    /**
     * Liefert die Weltposition eines Sockets eines platzierten Prefabs.
     *
     * @param prefab platziertes Prefab
     * @param socket Socket am Prefab
     * @return Weltposition
     */
    public static Point worldSocket(Prefab prefab, Socket socket) {
        Point rotated = rotateY(socket.local(), prefab.quarterTurnsY());
        return new Point(
                prefab.position().x() + rotated.x(),
                prefab.position().y() + rotated.y(),
                prefab.position().z() + rotated.z());
    }

    /**
     * Schnappt das bewegliche Prefab so an ein festes, dass sich die beiden Sockets an derselben Weltposition treffen.
     * Die Drehung des beweglichen Prefabs bleibt erhalten.
     *
     * @param moving       bewegliches Prefab (Position wird ignoriert)
     * @param movingSocket Socket am beweglichen Prefab
     * @param fixed        festes Prefab
     * @param fixedSocket  Socket am festen Prefab
     * @return neu platziertes bewegliches Prefab
     */
    public static Prefab snapSocket(Prefab moving, Socket movingSocket, Prefab fixed, Socket fixedSocket) {
        Point target = worldSocket(fixed, fixedSocket);
        Point offset = rotateY(movingSocket.local(), moving.quarterTurnsY());
        return new Prefab(
                new Point(target.x() - offset.x(), target.y() - offset.y(), target.z() - offset.z()),
                moving.quarterTurnsY());
    }

    /**
     * Misst die Abweichung zweier Sockets unabhängig über die Transformation beider Prefabs.
     *
     * @param a  erstes Prefab
     * @param sa Socket am ersten Prefab
     * @param b  zweites Prefab
     * @param sb Socket am zweiten Prefab
     * @return euklidische Distanz der Weltpositionen (exakt {@code 0.0f} bei Übereinstimmung)
     */
    public static float socketDeviation(Prefab a, Socket sa, Prefab b, Socket sb) {
        Point pa = worldSocket(a, sa);
        Point pb = worldSocket(b, sb);
        float dx = pa.x() - pb.x();
        float dy = pa.y() - pb.y();
        float dz = pa.z() - pb.z();
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /**
     * Rastet einen Wert auf ein Gitter ein.
     *
     * @param value Wert
     * @param step  Rastergröße, muss größer als 0 sein
     * @return nächstes Vielfaches von {@code step}
     */
    public static float snapToGrid(float value, float step) {
        if (!(step > 0f)) {
            throw new IllegalArgumentException("step muss größer als 0 sein");
        }
        return Math.round(value / step) * step;
    }

    /**
     * Rastet einen Winkel auf ein erlaubtes Inkrement ein.
     *
     * @param degrees   Winkel in Grad
     * @param increment Inkrement, einer der Werte in {@link #ANGLE_INCREMENTS}
     * @return nächstes Vielfaches des Inkrements in Grad
     * @throws IllegalArgumentException bei unerlaubtem Inkrement
     */
    public static float snapAngle(float degrees, int increment) {
        if (!ANGLE_INCREMENTS.contains(increment)) {
            throw new IllegalArgumentException("unerlaubtes Winkel-Inkrement: " + increment);
        }
        return Math.round(degrees / increment) * (float) increment;
    }

    /**
     * Rastet auf den nächsten Vertex innerhalb eines Radius ein, sonst bleibt der Punkt unverändert.
     *
     * @param point    Punkt
     * @param vertices Vertices als flaches Array {@code x,y,z,...}
     * @param radius   maximaler Fangradius, nicht negativ
     * @return nächster Vertex im Radius oder der ursprüngliche Punkt
     */
    public static Point snapToVertex(Point point, float[] vertices, float radius) {
        Objects.requireNonNull(vertices, "vertices");
        if (vertices.length % 3 != 0) {
            throw new IllegalArgumentException("Vertex-Array-Länge muss ein Vielfaches von 3 sein");
        }
        if (radius < 0f) {
            throw new IllegalArgumentException("radius darf nicht negativ sein");
        }
        Point best = point;
        float maxDistSq = radius * radius;
        float bestDistSq = Float.POSITIVE_INFINITY;
        for (int i = 0; i + 2 < vertices.length; i += 3) {
            float dx = vertices[i] - point.x();
            float dy = vertices[i + 1] - point.y();
            float dz = vertices[i + 2] - point.z();
            float distSq = dx * dx + dy * dy + dz * dz;
            if (distSq <= maxDistSq && distSq < bestDistSq) {
                best = new Point(vertices[i], vertices[i + 1], vertices[i + 2]);
                bestDistSq = distSq;
            }
        }
        return best;
    }

    /**
     * Schneidet einen Strahl mit der horizontalen Fläche {@code y = surfaceY} (Surface-Ray-Snap).
     *
     * @param origin   Strahlursprung
     * @param dir      Richtung, Y-Komponente darf nicht 0 sein
     * @param surfaceY Höhe der Fläche
     * @return Trefferpunkt, falls der Strahl vorwärts auf die Fläche trifft
     */
    public static Optional<Point> raySurfaceHit(Point origin, Point dir, float surfaceY) {
        if (dir.y() == 0f) {
            return Optional.empty();
        }
        float t = (surfaceY - origin.y()) / dir.y();
        if (t < 0f) {
            return Optional.empty();
        }
        return Optional.of(new Point(
                origin.x() + t * dir.x(),
                surfaceY,
                origin.z() + t * dir.z()));
    }
}
