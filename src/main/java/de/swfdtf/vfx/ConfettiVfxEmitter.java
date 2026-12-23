package de.swfdtf.vfx;

import java.util.Random;

/**
 * Flache, drehende Konfetti-Rechtecke mit zweiseitiger Beleuchtung, Luftwiderstand und Flattern ({@code #1575}).
 *
 * <p>Jedes Stück ist ein Rechteck, dessen Normale über den Neigungswinkel {@code tilt} gegen den Betrachter zeigt.
 * Die Helligkeit folgt {@code max(0, cos tilt)}; zeigt die Normale vom Betrachter weg, wird die Sekundärfarbe
 * (Grundfarbe · {@value #SECONDARY_DARKEN}) verwendet. Es gibt kein Backface-Culling: jedes Stück wird gezählt und
 * gezeichnet. Der Luftwiderstand ist quadratisch ({@code a = −k·|v|·v}), das Flattern ist eine Sinusschwingung des
 * Neigungswinkels. Dies ist die CPU-Referenz; der Zeichenpfad ist nicht enthalten.</p>
 */
public final class ConfettiVfxEmitter {

    /** Faktor der abgedunkelten Sekundärfarbe auf der Rückseite. */
    public static final float SECONDARY_DARKEN = 0.5f;

    private static final float GRAVITY = 9.8f;
    private static final float DRAG = 0.4f;
    private static final float AMBIENT = 0.2f;
    private static final float[][] PALETTE = {
        {1f, 0.3f, 0.3f}, {1f, 0.85f, 0.2f}, {0.3f, 0.8f, 0.4f}, {0.3f, 0.6f, 1f}};

    private final int capacity;
    private final Random random;
    private final float[] x;
    private final float[] y;
    private final float[] vx;
    private final float[] vy;
    private final float[] tilt;
    private final float[] spin;
    private final float[] flutterPhase;
    private final float[] color;
    private int count;

    /**
     * Erstellt den Emitter.
     *
     * @param capacity größte Stückzahl ({@code >= 1})
     * @param seed Startwert der Zufallsfolge
     * @throws IllegalArgumentException bei {@code capacity < 1}
     */
    public ConfettiVfxEmitter(int capacity, long seed) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity muss >= 1 sein");
        }
        this.capacity = capacity;
        this.random = new Random(seed);
        x = new float[capacity];
        y = new float[capacity];
        vx = new float[capacity];
        vy = new float[capacity];
        tilt = new float[capacity];
        spin = new float[capacity];
        flutterPhase = new float[capacity];
        color = new float[capacity * 3];
    }

    /**
     * Erzeugt Stücke an einer Stelle mit zufälliger Streuung.
     *
     * @param n Anzahl; wird auf die freie Kapazität begrenzt
     * @param originX Ursprung X
     * @param originY Ursprung Y
     * @return tatsächlich erzeugte Anzahl
     */
    public int emit(int n, float originX, float originY) {
        int spawn = Math.min(Math.max(0, n), capacity - count);
        for (int k = 0; k < spawn; k++) {
            int i = count++;
            x[i] = originX;
            y[i] = originY;
            vx[i] = (random.nextFloat() - 0.5f) * 6f;
            vy[i] = -2f - random.nextFloat() * 4f;
            tilt[i] = random.nextFloat() * (float) (2 * Math.PI);
            spin[i] = (random.nextFloat() - 0.5f) * 8f;
            flutterPhase[i] = random.nextFloat() * (float) (2 * Math.PI);
            float[] c = PALETTE[random.nextInt(PALETTE.length)];
            System.arraycopy(c, 0, color, 3 * i, 3);
        }
        return spawn;
    }

    /**
     * Integriert alle Stücke um einen Zeitschritt.
     *
     * @param dt Sekunden ({@code > 0})
     * @throws IllegalArgumentException bei {@code dt <= 0}
     */
    public void update(float dt) {
        if (!(dt > 0f)) {
            throw new IllegalArgumentException("dt muss > 0 sein");
        }
        for (int i = 0; i < count; i++) {
            float speed = (float) Math.hypot(vx[i], vy[i]);
            float ax = -DRAG * speed * vx[i];
            float ay = GRAVITY - DRAG * speed * vy[i];
            vx[i] += ax * dt;
            vy[i] += ay * dt;
            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;
            flutterPhase[i] += 6f * dt;
            tilt[i] += spin[i] * dt;
        }
    }

    /**
     * Setzt die Neigung eines Stücks direkt (für Vorschau und Tests).
     *
     * @param index Index von {@code 0} bis {@code count() - 1}
     * @param angle Neigung in Radiant
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public void setTilt(int index, float angle) {
        if (index < 0 || index >= count) {
            throw new IndexOutOfBoundsException("Index außerhalb der Stücke");
        }
        tilt[index] = angle;
    }

    /**
     * Berechnet die Farbe eines Stücks mit zweiseitiger Beleuchtung.
     *
     * @param index Index von {@code 0} bis {@code count() - 1}
     * @param rgbOut Ziel mit drei Werten
     * @return {@code true}, wenn die Rückseite sichtbar ist
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public boolean shade(int index, float[] rgbOut) {
        float facing = (float) Math.cos(tilt[index] + 0.3f * (float) Math.sin(flutterPhase[index]));
        boolean back = facing < 0f;
        float lit = AMBIENT + (1f - AMBIENT) * Math.abs(facing);
        float base = back ? SECONDARY_DARKEN : 1f;
        for (int c = 0; c < 3; c++) {
            rgbOut[c] = color[3 * index + c] * lit * base;
        }
        return back;
    }

    /**
     * Anzahl der Stücke, die gezeichnet werden. Rückseiten werden nicht ausgeschlossen.
     *
     * @return Anzahl der lebenden Stücke
     */
    public int drawnCount() {
        return count;
    }

    /**
     * Anzahl der Stücke, deren Rückseite gerade sichtbar ist.
     *
     * @return Anzahl der Rückseiten
     */
    public int backFaceCount() {
        int back = 0;
        float[] scratch = new float[3];
        for (int i = 0; i < count; i++) {
            if (shade(i, scratch)) {
                back++;
            }
        }
        return back;
    }
}
