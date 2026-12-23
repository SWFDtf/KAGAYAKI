package de.swfdtf.vfx;

/**
 * Lässt Punktpartikel an einem signierten Distanzfeld (SDF) abprallen ({@code #1475}).
 *
 * <p>Die Oberflächennormale ist der Gradient des Feldes, numerisch mit zentralen Differenzen bestimmt. Liegt ein
 * Partikel im Inneren ({@code d < 0}), wird es entlang der Normale an die Oberfläche geschoben. Nähert es sich
 * der Oberfläche ({@code v·n < 0}), wird die Geschwindigkeit reflektiert: Die Normalkomponente wird mit der
 * Restitution {@code e} umgekehrt, die Tangentialkomponente bleibt erhalten. Das Feld liefert der Aufrufer als
 * {@link Field}; eine Rasterung von Plattformen, Dächern oder Schirmen ist damit beliebig möglich. Die Klasse ist
 * zustandslos bis auf das Feld.</p>
 */
public final class SdfParticleCollider {

    /** Schrittweite der zentralen Differenzen für die Normale. */
    private static final float NORMAL_STEP = 1e-3f;

    /** Signiertes Distanzfeld: negativ im Inneren, positiv außen. */
    @FunctionalInterface
    public interface Field {
        /**
         * Liefert die signierte Distanz zur Oberfläche.
         *
         * @param x Position X
         * @param y Position Y
         * @return Distanz, negativ im Inneren
         */
        float distance(float x, float y);
    }

    private final Field field;

    /**
     * Erstellt den Kollider.
     *
     * @param field Distanzfeld, darf nicht {@code null} sein
     * @throws NullPointerException bei {@code null}
     */
    public SdfParticleCollider(Field field) {
        this.field = java.util.Objects.requireNonNull(field, "field");
    }

    /**
     * Berechnet die normierte Oberflächennormale an einer Stelle.
     *
     * @param x Position X
     * @param y Position Y
     * @param out Ziel mit zwei Elementen {@code (nx, ny)}
     */
    public void normal(float x, float y, float[] out) {
        double gx = (field.distance(x + NORMAL_STEP, y) - field.distance(x - NORMAL_STEP, y)) / (2 * NORMAL_STEP);
        double gy = (field.distance(x, y + NORMAL_STEP) - field.distance(x, y - NORMAL_STEP)) / (2 * NORMAL_STEP);
        double len = Math.sqrt(gx * gx + gy * gy);
        if (len == 0.0) {
            out[0] = 0f;
            out[1] = 1f;
            return;
        }
        out[0] = (float) (gx / len);
        out[1] = (float) (gy / len);
    }

    /**
     * Prüft einen Partikel gegen das Feld und löst gegebenenfalls Position und Geschwindigkeit auf.
     *
     * @param pos Positionen als Paare {@code (x, y)}, wird in place verändert
     * @param vel Geschwindigkeiten als Paare {@code (vx, vy)}, wird in place verändert
     * @param index Partikelindex
     * @param restitution Restitution {@code 0 <= e <= 1}
     * @return {@code true}, wenn eine Kollision aufgelöst wurde
     * @throws IllegalArgumentException bei ungültiger Restitution
     */
    public boolean collide(float[] pos, float[] vel, int index, float restitution) {
        if (!(restitution >= 0f && restitution <= 1f)) {
            throw new IllegalArgumentException("Restitution muss in [0, 1] liegen");
        }
        int i = 2 * index;
        float px = pos[i];
        float py = pos[i + 1];
        float d = field.distance(px, py);
        if (d >= 0f) {
            return false;
        }
        float[] n = new float[2];
        normal(px, py, n);
        pos[i] = px - d * n[0];
        pos[i + 1] = py - d * n[1];
        float vn = vel[i] * n[0] + vel[i + 1] * n[1];
        if (vn < 0f) {
            float k = (1f + restitution) * vn;
            vel[i] -= k * n[0];
            vel[i + 1] -= k * n[1];
        }
        return true;
    }
}
