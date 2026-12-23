package de.swfdtf.vfx;

/**
 * Prozeduraler Nachthimmel mit Nebel, funkelnden Sternen und gelegentlichen Meteoren ({@code #1578}).
 *
 * <p>Alles wird als Funktion der Weltkoordinate berechnet: Sterne liegen in Zellen mit fester Größe und einem
 * Hash je Zelle, der Nebel ist Rauschen über die Welt, Meteore sind an die Weltkoordinate und die Periode der
 * Zeit gebunden. Weil keine Textur gekachelt wird, entstehen beim Endlos-Scroll keine Wiederholungs- oder
 * Nahtartefakte. Der Scroll ist ganzzahlig in Pixeln, damit Verschiebungen exakt sind. Dies ist die
 * CPU-Referenz; der Vollbild-Shader ist nicht enthalten.</p>
 */
public final class NightSkyShader {

    /** Kantenlänge der Sternzellen in Pixeln. */
    public static final int CELL = 16;

    /** Skala des Nebelrauschens in Pixeln; ein Vielfaches davon ist ein exakter Scroll-Schritt. */
    public static final int NEBULA_SCALE = 128;

    private static final float STAR_DENSITY = 0.12f;
    private static final float STAR_RADIUS = 1.2f;
    private static final float METEOR_PERIOD = 6f;
    private static final float METEOR_SPEED = 220f;
    private static final float METEOR_TAIL = 40f;
    private static final float METEOR_VISIBLE = 1.5f;

    private final int seed;

    /**
     * Erstellt den Himmel.
     *
     * @param seed Seed für Sterne, Nebel und Meteore
     */
    public NightSkyShader(int seed) {
        this.seed = seed;
    }

    /**
     * Rendert einen Ausschnitt des Himmels.
     *
     * @param scrollX horizontaler Scroll in Pixeln (ganzzahlig)
     * @param scrollY vertikaler Scroll in Pixeln (ganzzahlig)
     * @param time Zeit in Sekunden ({@code >= 0})
     * @param width Breite in Pixeln ({@code >= 1})
     * @param height Höhe in Pixeln ({@code >= 1})
     * @param rgbOut Ziel mit mindestens {@code 3 · width · height} Werten, zeilenweise
     * @throws IllegalArgumentException bei ungültigen Größen oder Zeit
     */
    public void render(int scrollX, int scrollY, float time, int width, int height, float[] rgbOut) {
        if (width < 1 || height < 1 || !(time >= 0f) || rgbOut.length < 3 * width * height) {
            throw new IllegalArgumentException("ungültige Größe, Zeit oder Ziel");
        }
        int period = (int) Math.floor(time / METEOR_PERIOD);
        float sinceStart = time - period * METEOR_PERIOD;
        boolean meteorActive = VfxNoise.hash(period, 0, seed + 10) < 0.6f && sinceStart < METEOR_VISIBLE;
        float headX = (VfxNoise.hash(period, 1, seed + 11) * 4096f) - 2048f;
        float headY = (VfxNoise.hash(period, 2, seed + 12) * 2048f) - 1024f;
        double angle = VfxNoise.hash(period, 3, seed + 13) * Math.PI * 0.5 + Math.PI * 0.25;
        float dirX = (float) Math.cos(angle);
        float dirY = (float) Math.sin(angle);
        float travel = sinceStart * METEOR_SPEED;
        float hx = headX + dirX * travel;
        float hy = headY + dirY * travel;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int wx = x + scrollX;
                int wy = y + scrollY;
                float nebula = VfxNoise.fbm(wx / (float) NEBULA_SCALE, wy / (float) NEBULA_SCALE, seed);
                float r = 0.10f * nebula * nebula;
                float g = 0.05f * nebula * nebula;
                float b = 0.25f * nebula * nebula;
                float stars = 0f;
                int cellX = Math.floorDiv(wx, CELL);
                int cellY = Math.floorDiv(wy, CELL);
                for (int cy = cellY - 1; cy <= cellY + 1; cy++) {
                    for (int cx = cellX - 1; cx <= cellX + 1; cx++) {
                        stars += starAt(cx, cy, wx, wy, time);
                    }
                }
                float meteor = meteorAt(meteorActive, hx, hy, dirX, dirY, wx, wy);
                int index = 3 * (y * width + x);
                rgbOut[index] = clamp(r + stars + meteor);
                rgbOut[index + 1] = clamp(g + 0.95f * stars + 0.9f * meteor);
                rgbOut[index + 2] = clamp(b + 0.85f * stars + 0.6f * meteor);
            }
        }
    }

    private float starAt(int cx, int cy, float wx, float wy, float time) {
        if (VfxNoise.hash(cx, cy, seed) > STAR_DENSITY) {
            return 0f;
        }
        float sx = cx * CELL + VfxNoise.hash(cx, cy, seed + 1) * CELL;
        float sy = cy * CELL + VfxNoise.hash(cx, cy, seed + 2) * CELL;
        float dx = wx - sx;
        float dy = wy - sy;
        float d2 = dx * dx + dy * dy;
        float r2 = STAR_RADIUS * STAR_RADIUS;
        if (d2 > r2) {
            return 0f;
        }
        float bright = 0.5f + 0.5f * VfxNoise.hash(cx, cy, seed + 3);
        float speed = 2f + 3f * VfxNoise.hash(cx, cy, seed + 4);
        float phase = (float) (2 * Math.PI * VfxNoise.hash(cx, cy, seed + 5));
        float twinkle = 0.6f + 0.4f * (float) Math.sin(time * speed + phase);
        return bright * twinkle * (1f - d2 / r2);
    }

    private static float meteorAt(boolean active, float hx, float hy, float dirX, float dirY, float wx, float wy) {
        if (!active) {
            return 0f;
        }
        float px = wx - hx;
        float py = wy - hy;
        float t = -(px * dirX + py * dirY);
        t = Math.max(0f, Math.min(METEOR_TAIL, t));
        float cx = px + dirX * t;
        float cy = py + dirY * t;
        float dist = (float) Math.sqrt(cx * cx + cy * cy);
        if (dist >= 1f) {
            return 0f;
        }
        return (1f - dist) * (1f - t / METEOR_TAIL);
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
