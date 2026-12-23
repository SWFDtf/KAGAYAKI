package de.swfdtf.vfx;

import java.nio.ByteBuffer;

/**
 * Persistente Fußabdrücke und Schleifspuren in einer szenenlokalen Displacement-Textur ({@code #1478}).
 *
 * <p>Die Textur speichert je Zelle eine Eindrückung im Bereich {@code [0, 1]}. {@link #stamp} setzt einen
 * gaußförmigen Abdruck, {@link #drag} zeichnet eine Spur entlang einer Strecke. Der Zustand wird mit
 * {@link #save()} als Byte-Array serialisiert und mit {@link #load(byte[])} wiederhergestellt, sodass Spuren
 * beim Speichern und Laden des Szenenzustands erhalten bleiben. Das Format ist big-endian: Magic, Breite, Höhe,
 * danach die Zellen als Floats in Zeilenreihenfolge.</p>
 */
public final class DeformableGroundPass {

    private static final int MAGIC = 0x4B414447;
    private static final int HEADER_BYTES = 12;

    private final int width;
    private final int height;
    private final float[] depth;

    /**
     * Erstellt eine unverformte Bodentextur.
     *
     * @param width Zellen in X ({@code > 0})
     * @param height Zellen in Y ({@code > 0})
     * @throws IllegalArgumentException bei ungültiger Größe
     */
    public DeformableGroundPass(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Ungültige Textur-Größe");
        }
        this.width = width;
        this.height = height;
        this.depth = new float[width * height];
    }

    /**
     * Setzt einen gaußförmigen Abdruck (addiert, begrenzt auf {@code [0, 1]}).
     *
     * @param x Zentrum X in Zellen
     * @param y Zentrum Y in Zellen
     * @param radius Radius (Standardabweichung) in Zellen ({@code > 0})
     * @param amount Tiefe des Abdrucks ({@code 0..1})
     */
    public void stamp(float x, float y, float radius, float amount) {
        if (!(radius > 0f) || !(amount >= 0f && amount <= 1f)) {
            throw new IllegalArgumentException("Ungültiger Abdruck");
        }
        int reach = (int) Math.ceil(3 * radius);
        for (int j = Math.max(0, (int) Math.floor(y) - reach); j <= Math.min(height - 1, (int) Math.ceil(y) + reach);
             j++) {
            for (int i = Math.max(0, (int) Math.floor(x) - reach);
                 i <= Math.min(width - 1, (int) Math.ceil(x) + reach); i++) {
                float dx = i - x;
                float dy = j - y;
                float g = (float) Math.exp(-(dx * dx + dy * dy) / (2 * radius * radius));
                int p = j * width + i;
                depth[p] = Math.min(1f, depth[p] + amount * g);
            }
        }
    }

    /**
     * Zeichnet eine Schleifspur entlang einer Strecke.
     *
     * @param x0 Startpunkt X in Zellen
     * @param y0 Startpunkt Y in Zellen
     * @param x1 Endpunkt X in Zellen
     * @param y1 Endpunkt Y in Zellen
     * @param radius Radius der Spur in Zellen ({@code > 0})
     * @param amount Tiefe je Stempel ({@code 0..1})
     */
    public void drag(float x0, float y0, float x1, float y1, float radius, float amount) {
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(x1 - x0, y1 - y0) * 2));
        for (int k = 0; k <= steps; k++) {
            float t = k / (float) steps;
            stamp(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, radius, amount);
        }
    }

    /**
     * Liefert die Eindrückung einer Zelle.
     *
     * @param x Zelle X
     * @param y Zelle Y
     * @return Tiefe im Bereich {@code [0, 1]}
     */
    public float at(int x, int y) {
        return depth[y * width + x];
    }

    /**
     * Serialisiert den Zustand.
     *
     * @return Byte-Array im Format der Klasse
     */
    public byte[] save() {
        ByteBuffer buf = ByteBuffer.allocate(HEADER_BYTES + depth.length * Float.BYTES);
        buf.putInt(MAGIC).putInt(width).putInt(height);
        for (float v : depth) {
            buf.putFloat(v);
        }
        return buf.array();
    }

    /**
     * Stellt eine Textur aus gespeicherten Daten wieder her.
     *
     * @param data Daten aus {@link #save()}
     * @return die wiederhergestellte Textur
     * @throws IllegalArgumentException bei falschem Format oder falscher Länge
     */
    public static DeformableGroundPass load(byte[] data) {
        if (data == null || data.length < HEADER_BYTES) {
            throw new IllegalArgumentException("Daten zu kurz");
        }
        ByteBuffer buf = ByteBuffer.wrap(data);
        if (buf.getInt() != MAGIC) {
            throw new IllegalArgumentException("Falsche Kennung");
        }
        int w = buf.getInt();
        int h = buf.getInt();
        if (w <= 0 || h <= 0 || (long) w * h * Float.BYTES != data.length - HEADER_BYTES) {
            throw new IllegalArgumentException("Größe passt nicht zu den Daten");
        }
        DeformableGroundPass pass = new DeformableGroundPass(w, h);
        for (int i = 0; i < pass.depth.length; i++) {
            float v = buf.getFloat();
            if (!(v >= 0f && v <= 1f)) {
                throw new IllegalArgumentException("Eindrückung außerhalb [0, 1]");
            }
            pass.depth[i] = v;
        }
        return pass;
    }
}
