package de.swfdtf.vfx;

import java.util.Arrays;
import java.util.Random;

/**
 * Schwarm-Simulation nach Reynolds mit Separation, Alignment und Cohesion über ein räumliches Gitter ({@code #1548}).
 *
 * <p>Nachbarn werden über ein gleichmäßiges Gitter mit Zellgröße gleich dem Wahrnehmungsradius gesucht, daher
 * nur die 3×3 benachbarten Zellen je Individuum. Der Bereich ist beschränkt; Individuen prallen an den Rändern ab.
 * Die Klasse ist die CPU-Referenz des Schwarm-Schritts. Der Compute-Shader-Pfad mit Spatial-Grid auf der GPU ist
 * nicht enthalten: der Zielwert (20.000 Individuen, unter 1,2 ms je Frame) ist auf GL 4.1 nicht belegbar.</p>
 */
public final class GpuBoidsPass {

    private final float size;
    private final float radius;
    private final float maxSpeed;
    private final int count;
    private final float[] px;
    private final float[] py;
    private final float[] vx;
    private final float[] vy;
    private final int cells;
    private final int[] head;
    private final int[] next;

    /**
     * Erstellt einen Schwarm mit gleichmäßig verteilten Startpositionen und Richtungen.
     *
     * @param count Individuenzahl ({@code >= 1})
     * @param size Kantenlänge des quadratischen Bereichs ({@code > 0})
     * @param radius Wahrnehmungsradius ({@code > 0})
     * @param maxSpeed Höchstgeschwindigkeit ({@code > 0})
     * @param seed Startwert der Anordnung
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public GpuBoidsPass(int count, float size, float radius, float maxSpeed, long seed) {
        if (count < 1 || !(size > 0f) || !(radius > 0f) || !(maxSpeed > 0f)) {
            throw new IllegalArgumentException("Schwarm-Parameter ungültig");
        }
        this.count = count;
        this.size = size;
        this.radius = radius;
        this.maxSpeed = maxSpeed;
        px = new float[count];
        py = new float[count];
        vx = new float[count];
        vy = new float[count];
        Random random = new Random(seed);
        for (int i = 0; i < count; i++) {
            px[i] = random.nextFloat() * size;
            py[i] = random.nextFloat() * size;
            float angle = random.nextFloat() * (float) (2 * Math.PI);
            vx[i] = (float) Math.cos(angle) * maxSpeed * 0.5f;
            vy[i] = (float) Math.sin(angle) * maxSpeed * 0.5f;
        }
        int perAxis = Math.max(1, (int) Math.floor(size / radius));
        cells = perAxis;
        head = new int[cells * cells];
        next = new int[count];
    }

    /**
     * Rechnet einen Schritt mit Standardgewichten (Separation 1.5, Alignment 1.0, Cohesion 1.0).
     *
     * @param dt Sekunden ({@code > 0})
     * @throws IllegalArgumentException bei {@code dt <= 0}
     */
    public void step(float dt) {
        if (!(dt > 0f)) {
            throw new IllegalArgumentException("dt muss > 0 sein");
        }
        buildGrid();
        float[] ax = new float[count];
        float[] ay = new float[count];
        float r2 = radius * radius;
        for (int i = 0; i < count; i++) {
            float sepX = 0f;
            float sepY = 0f;
            float alignX = 0f;
            float alignY = 0f;
            float cohX = 0f;
            float cohY = 0f;
            int n = 0;
            int cx = cellOf(px[i]);
            int cy = cellOf(py[i]);
            for (int gy = Math.max(0, cy - 1); gy <= Math.min(cells - 1, cy + 1); gy++) {
                for (int gx = Math.max(0, cx - 1); gx <= Math.min(cells - 1, cx + 1); gx++) {
                    for (int j = head[gy * cells + gx]; j >= 0; j = next[j]) {
                        if (j == i) {
                            continue;
                        }
                        float dx = px[i] - px[j];
                        float dy = py[i] - py[j];
                        float d2 = dx * dx + dy * dy;
                        if (d2 < r2 && d2 > 1e-12f) {
                            sepX += dx / d2;
                            sepY += dy / d2;
                            alignX += vx[j];
                            alignY += vy[j];
                            cohX += px[j];
                            cohY += py[j];
                            n++;
                        }
                    }
                }
            }
            if (n > 0) {
                ax[i] = 1.5f * sepX + (alignX / n - vx[i]) + (cohX / n - px[i]) * 0.05f;
                ay[i] = 1.5f * sepY + (alignY / n - vy[i]) + (cohY / n - py[i]) * 0.05f;
            }
        }
        for (int i = 0; i < count; i++) {
            vx[i] += ax[i] * dt;
            vy[i] += ay[i] * dt;
            float speed = (float) Math.sqrt(vx[i] * vx[i] + vy[i] * vy[i]);
            if (speed > maxSpeed) {
                vx[i] *= maxSpeed / speed;
                vy[i] *= maxSpeed / speed;
            }
            px[i] += vx[i] * dt;
            py[i] += vy[i] * dt;
            if (px[i] < 0f || px[i] > size) {
                px[i] = Math.max(0f, Math.min(size, px[i]));
                vx[i] = -vx[i];
            }
            if (py[i] < 0f || py[i] > size) {
                py[i] = Math.max(0f, Math.min(size, py[i]));
                vy[i] = -vy[i];
            }
        }
    }

    /**
     * Polarisation des Schwarms: Länge des mittleren Geschwindigkeitsvektors geteilt durch die mittlere
     * Geschwindigkeit.
     *
     * @return Wert in {@code [0, 1]}; {@code 1} heißt vollständig gleich ausgerichtet
     */
    public float polarization() {
        double sx = 0;
        double sy = 0;
        double speedSum = 0;
        for (int i = 0; i < count; i++) {
            sx += vx[i];
            sy += vy[i];
            speedSum += Math.hypot(vx[i], vy[i]);
        }
        return speedSum <= 0 ? 0f : (float) (Math.hypot(sx, sy) / speedSum);
    }

    /**
     * Anzahl der Individuen.
     *
     * @return Individuenzahl
     */
    public int count() {
        return count;
    }

    /**
     * Position eines Individuums.
     *
     * @param index Index von {@code 0} bis {@code count - 1}
     * @param out Ziel mit zwei Werten: X, Y
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public void position(int index, float[] out) {
        out[0] = px[index];
        out[1] = py[index];
    }

    private int cellOf(float coordinate) {
        int c = (int) Math.floor(coordinate / radius);
        return Math.max(0, Math.min(cells - 1, c));
    }

    private void buildGrid() {
        Arrays.fill(head, -1);
        for (int i = 0; i < count; i++) {
            int cell = cellOf(py[i]) * cells + cellOf(px[i]);
            next[i] = head[cell];
            head[cell] = i;
        }
    }
}
