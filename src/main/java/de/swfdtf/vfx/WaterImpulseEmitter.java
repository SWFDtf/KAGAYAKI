package de.swfdtf.vfx;

/**
 * Speist Lauf- und Sprung-Ereignisse von Charakteren als Druckimpulse in eine 2D-Wasseroberfläche ein
 * ({@code #1473}).
 *
 * <p>Die Oberfläche folgt der Wellengleichung mit 5-Punkte-Laplace und einer absorbierenden Randzone (Sponge):
 * Dort werden Höhe und Geschwindigkeit je Schritt gedämpft, sodass auslaufende Wellen den Rand verlassen und
 * nicht reflektiert werden. Ein Impuls ist ein Dipol in Bewegungsrichtung: vorne positiv, hinten halb so stark
 * negativ. Damit folgen Wellen der Bewegungsrichtung. Ein Sprung erzeugt einen stärkeren, ungerichteten Impuls.
 * Längeneinheit ist eine Zelle, Zeiteinheit ein Simulationsschritt. Nicht thread-sicher.</p>
 */
public final class WaterImpulseEmitter {

    /** Größte zulässige Wellengeschwindigkeit in Zellen je Schritt (Stabilität des 5-Punkte-Schemas). */
    public static final float MAX_WAVE_SPEED = 0.7f;

    /** Impulsstärke eines Sprungs. */
    private static final float JUMP_DEPTH = 0.6f;
    /** Impulsstärke je Einheit Geschwindigkeit bei Lauf. */
    private static final float STEP_DEPTH = 0.3f;
    /** Radius des Impulses in Zellen. */
    private static final float IMPULSE_RADIUS = 1.5f;
    /** Abstand des hinteren Dipolanteils in Zellen. */
    private static final float DIPOLE_OFFSET = 2f;
    /** Anteil der Dämpfung am Rand (je Schritt). */
    private static final float SPONGE_STRENGTH = 0.3f;

    private final int width;
    private final int height;
    private final float speedSquared;
    private final int absorbWidth;
    private final float[] sponge;
    private float[] current;
    private float[] previous;

    /**
     * Erstellt die Wasseroberfläche.
     *
     * @param width Zellen in X ({@code >= 8})
     * @param height Zellen in Y ({@code >= 8})
     * @param waveSpeed Wellengeschwindigkeit in Zellen je Schritt ({@code 0 < v <= MAX_WAVE_SPEED})
     * @param absorbWidth Breite der absorbierenden Randzone in Zellen ({@code >= 1}, kleiner als die halbe Größe)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public WaterImpulseEmitter(int width, int height, float waveSpeed, int absorbWidth) {
        if (width < 8 || height < 8 || !(waveSpeed > 0f && waveSpeed <= MAX_WAVE_SPEED)
                || absorbWidth < 1 || 2 * absorbWidth >= Math.min(width, height)) {
            throw new IllegalArgumentException("Ungültige Wasser-Parameter");
        }
        this.width = width;
        this.height = height;
        this.speedSquared = waveSpeed * waveSpeed;
        this.absorbWidth = absorbWidth;
        this.sponge = new float[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int edge = Math.min(Math.min(x, width - 1 - x), Math.min(y, height - 1 - y));
                float depth = edge < absorbWidth ? (absorbWidth - edge) / (float) absorbWidth : 0f;
                sponge[y * width + x] = 1f - SPONGE_STRENGTH * depth * depth;
            }
        }
        current = new float[width * height];
        previous = new float[width * height];
    }

    /**
     * Meldet einen Schritt eines Charakters und speist den passenden Impuls ein.
     *
     * @param x Position X in Zellen
     * @param y Position Y in Zellen
     * @param vx Geschwindigkeit X in Zellen je Schritt
     * @param vy Geschwindigkeit Y in Zellen je Schritt
     * @param jump {@code true} bei einem Sprung (ungerichteter, stärkerer Impuls)
     */
    public void characterStep(float x, float y, float vx, float vy, boolean jump) {
        if (jump) {
            addGaussian(x, y, JUMP_DEPTH);
            return;
        }
        float speed = (float) Math.sqrt(vx * vx + vy * vy);
        if (speed == 0f) {
            return;
        }
        float ux = vx / speed;
        float uy = vy / speed;
        float depth = STEP_DEPTH * speed;
        addGaussian(x, y, depth);
        addGaussian(x - ux * DIPOLE_OFFSET, y - uy * DIPOLE_OFFSET, -0.5f * depth);
    }

    private void addGaussian(float cx, float cy, float depth) {
        int r = (int) Math.ceil(3 * IMPULSE_RADIUS);
        int ix = Math.round(cx);
        int iy = Math.round(cy);
        for (int y = Math.max(1, iy - r); y <= Math.min(height - 2, iy + r); y++) {
            for (int x = Math.max(1, ix - r); x <= Math.min(width - 2, ix + r); x++) {
                float dx = x - cx;
                float dy = y - cy;
                float g = (float) Math.exp(-(dx * dx + dy * dy) / (2 * IMPULSE_RADIUS * IMPULSE_RADIUS));
                // Gleiche Auslenkung in beiden Zeitschichten: der Impuls hat keine Anfangsgeschwindigkeit.
                current[y * width + x] += depth * g;
                previous[y * width + x] += depth * g;
            }
        }
    }

    /** Führt einen Simulationsschritt aus. */
    public void step() {
        float[] next = previous;
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int i = y * width + x;
                float lap = current[i - 1] + current[i + 1] + current[i - width] + current[i + width] - 4f * current[i];
                next[i] = (2f * current[i] - previous[i] + speedSquared * lap) * sponge[i];
            }
        }
        for (int x = 0; x < width; x++) {
            next[x] = 0f;
            next[(height - 1) * width + x] = 0f;
        }
        for (int y = 0; y < height; y++) {
            next[y * width] = 0f;
            next[y * width + width - 1] = 0f;
        }
        previous = current;
        current = next;
    }

    /**
     * Liefert die Höhe einer Zelle.
     *
     * @param x Zelle X
     * @param y Zelle Y
     * @return Höhe der Oberfläche
     */
    public float h(int x, int y) {
        return current[y * width + x];
    }

    /**
     * Liefert die gesamte Wellenenergie (Summe der quadrierten Höhen).
     *
     * @return Energie der Oberfläche
     */
    public double energy() {
        double sum = 0;
        for (float v : current) {
            sum += (double) v * v;
        }
        return sum;
    }

    /**
     * Liefert die Breite der Oberfläche.
     *
     * @return Zellen in X
     */
    public int width() {
        return width;
    }

    /**
     * Liefert die Höhe der Oberfläche.
     *
     * @return Zellen in Y
     */
    public int height() {
        return height;
    }
}
