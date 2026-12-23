package de.swfdtf.vfx;

/**
 * Hitzeflimmern über einer Feuerquelle: aufsteigende Konvektions-Streifen als Verschiebungsfeld ({@code #1592}).
 *
 * <p>Der Wirkbereich ist ein Kegel über dem Emitter: Spitze am Emitter, nach oben geöffnet, Halbwinkel
 * {@code halfAngle}, Höhe {@code height}. Innerhalb des Kegels liefert {@link #displacement} eine Verschiebung aus
 * aufsteigendem Rauschen, das sich mit {@code speed} nach oben bewegt. Außerhalb des Kegels ist die Verschiebung
 * exakt null. Ein Kegelrand liegt scharf auf der Grenze, die Verschiebung wird also nie außerhalb des Kegels
 * aufgetragen. Dies ist die CPU-Referenz; der Verzerrungs-Shader mit Flimmer-Unschärfe ist nicht enthalten.</p>
 */
public final class ThermalConvectionPass {

    private static final float STREAK_SCALE = 0.25f;
    private static final float AMPLITUDE = 1.5f;

    private final float emitterX;
    private final float emitterY;
    private final float halfAngle;
    private final float height;
    private final float speed;
    private final float tanHalf;

    /**
     * Erstellt den Konvektionskegel.
     *
     * @param emitterX X-Position des Emitters (Kegelspitze)
     * @param emitterY Y-Position des Emitters (Kegelspitze, Y nach unten)
     * @param halfAngle Halbwinkel in Radiant ({@code 0 < x < pi/2})
     * @param height Höhe des Kegels in Pixeln ({@code > 0})
     * @param speed Aufstiegsgeschwindigkeit der Streifen in Pixeln je Sekunde
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public ThermalConvectionPass(float emitterX, float emitterY, float halfAngle, float height, float speed) {
        if (!(halfAngle > 0f && halfAngle < Math.PI / 2) || !(height > 0f) || !Float.isFinite(speed)) {
            throw new IllegalArgumentException("ungültige Kegelgeometrie");
        }
        this.emitterX = emitterX;
        this.emitterY = emitterY;
        this.halfAngle = halfAngle;
        this.height = height;
        this.speed = speed;
        this.tanHalf = (float) Math.tan(halfAngle);
    }

    /**
     * Prüft, ob ein Punkt im Konvektionskegel liegt.
     *
     * @param x X-Position
     * @param y Y-Position
     * @return {@code true} im Kegel, auch auf seinem Rand
     */
    public boolean inCone(float x, float y) {
        float up = emitterY - y;
        if (up < 0f || up > height) {
            return false;
        }
        return Math.abs(x - emitterX) <= up * tanHalf;
    }

    /**
     * Verschiebung eines Punktes zur Zeit {@code t}.
     *
     * @param x X-Position
     * @param y Y-Position
     * @param t Zeit in Sekunden
     * @param out Ziel mit zwei Werten: horizontale und vertikale Verschiebung in Pixeln
     */
    public void displacement(float x, float y, float t, float[] out) {
        if (!inCone(x, y)) {
            out[0] = 0f;
            out[1] = 0f;
            return;
        }
        float streakY = y + speed * t;
        float n1 = VfxNoise.value(x * STREAK_SCALE, streakY * STREAK_SCALE, 17) * 2f - 1f;
        float n2 = VfxNoise.value((x + 31f) * STREAK_SCALE, streakY * STREAK_SCALE, 23) * 2f - 1f;
        float fade = 1f - (emitterY - y) / height;
        out[0] = AMPLITUDE * n1 * fade;
        out[1] = AMPLITUDE * 0.5f * n2 * fade;
    }
}
