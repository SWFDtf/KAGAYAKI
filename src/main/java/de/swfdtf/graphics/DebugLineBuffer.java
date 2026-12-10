package de.swfdtf.graphics;

import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Fest dimensionierter CPU-Linienpuffer für Physik-Debug-Overlays ({@code #3650}).
 *
 * <p>Jede Linie belegt 24 Byte als zwei Vertices {@code (x, y, RGBA8)} (je zwei {@code float} und eine
 * RGBA8-Farbe mit Rot im niedrigsten Byte), damit sie ohne Instanzierung als {@code GL_LINES} gezeichnet werden
 * kann. Der native Speicher wird genau einmal im Konstruktor angelegt; {@link #clear()} setzt nur den
 * Zähler zurück, es gibt also keine Per-Frame-Allokation. Überzählige Linien werden verworfen und in
 * {@link #droppedLines()} gezählt. Die Geometrie-Helfer erzeugen Collider-Umrisse, AABB-Baum-Knoten und
 * Kontaktpunkte/-normalen in Weltkoordinaten (2D, y beliebig).</p>
 */
public final class DebugLineBuffer implements AutoCloseable {

    /** Bytes je Linie. */
    public static final int LINE_BYTES = 24;

    /** Sleep-/Aktivitätszustand eines Körpers für die Farbcodierung. */
    public enum BodyState {
        /** Aktiv simuliert. */
        ACTIVE,
        /** Ruhetimer läuft, Körper steht kurz vor dem Schlafen. */
        SLEEPY,
        /** Schlafend. */
        ASLEEP,
        /** Statisch (unbewegliche Geometrie). */
        STATIC
    }

    private final int maxLines;
    private final ByteBuffer buffer;
    private int lines;
    private int dropped;

    /**
     * Erzeugt den Puffer.
     *
     * @param maxLines maximale Linienzahl je Frame
     */
    public DebugLineBuffer(int maxLines) {
        if (maxLines < 1) {
            throw new IllegalArgumentException("maxLines < 1");
        }
        this.maxLines = maxLines;
        this.buffer = MemoryUtil.memAlloc(maxLines * LINE_BYTES).order(ByteOrder.nativeOrder());
    }

    /** Verwirft alle Linien des aktuellen Frames (ohne Speicherfreigabe/-allokation). */
    public void clear() {
        lines = 0;
        dropped = 0;
    }

    /**
     * Liefert die Zahl der gespeicherten Linien.
     *
     * @return Linien
     */
    public int lineCount() {
        return lines;
    }

    /**
     * Liefert die Zahl der seit {@link #clear()} verworfenen Linien (Kapazität überschritten).
     *
     * @return verworfene Linien
     */
    public int droppedLines() {
        return dropped;
    }

    /**
     * Liefert die Kapazität in Linien.
     *
     * @return Kapazität
     */
    public int capacity() {
        return maxLines;
    }

    /**
     * Liefert eine Ansicht auf die belegten Bytes ({@code position 0}, {@code limit = lineCount * 24}).
     *
     * @return Ansicht auf den nativen Puffer (nicht freigeben)
     */
    public ByteBuffer data() {
        ByteBuffer view = buffer.duplicate().order(ByteOrder.nativeOrder());
        view.position(0).limit(lines * LINE_BYTES);
        return view;
    }

    /**
     * Fügt eine Linie hinzu.
     *
     * @param x0   Start x
     * @param y0   Start y
     * @param x1   Ende x
     * @param y1   Ende y
     * @param rgba Farbe als RGBA8 (Rot im niedrigsten Byte)
     */
    public void line(float x0, float y0, float x1, float y1, int rgba) {
        if (lines >= maxLines) {
            dropped++;
            return;
        }
        int o = lines * LINE_BYTES;
        buffer.putFloat(o, x0).putFloat(o + 4, y0).putInt(o + 8, rgba)
                .putFloat(o + 12, x1).putFloat(o + 16, y1).putInt(o + 20, rgba);
        lines++;
    }

    /**
     * Zeichnet einen Kreis-Collider als Vieleck samt Radiuslinie, die die Drehung zeigt.
     *
     * @param cx       Mittelpunkt x
     * @param cy       Mittelpunkt y
     * @param radius   Radius
     * @param angle    Drehung in Radiant
     * @param rgba     Farbe
     * @param segments Segmentzahl (mindestens 3)
     */
    public void circle(float cx, float cy, float radius, float angle, int rgba, int segments) {
        int n = Math.max(3, segments);
        float px = cx + radius;
        float py = cy;
        for (int i = 1; i <= n; i++) {
            float a = (float) (2.0 * Math.PI * i / n);
            float x = cx + radius * (float) Math.cos(a);
            float y = cy + radius * (float) Math.sin(a);
            line(px, py, x, y, rgba);
            px = x;
            py = y;
        }
        line(cx, cy, cx + radius * (float) Math.cos(angle), cy + radius * (float) Math.sin(angle), rgba);
    }

    /**
     * Zeichnet einen gedrehten Box-Collider.
     *
     * @param cx    Mittelpunkt x
     * @param cy    Mittelpunkt y
     * @param halfW halbe Breite
     * @param halfH halbe Höhe
     * @param angle Drehung in Radiant
     * @param rgba  Farbe
     */
    public void box(float cx, float cy, float halfW, float halfH, float angle, int rgba) {
        float c = (float) Math.cos(angle);
        float s = (float) Math.sin(angle);
        float ax = cx + c * halfW - s * halfH;
        float ay = cy + s * halfW + c * halfH;
        float bx = cx - c * halfW - s * halfH;
        float by = cy - s * halfW + c * halfH;
        float dx = cx - c * halfW + s * halfH;
        float dy = cy - s * halfW - c * halfH;
        float ex = cx + c * halfW + s * halfH;
        float ey = cy + s * halfW - c * halfH;
        line(ax, ay, bx, by, rgba);
        line(bx, by, dx, dy, rgba);
        line(dx, dy, ex, ey, rgba);
        line(ex, ey, ax, ay, rgba);
    }

    /**
     * Zeichnet ein geschlossenes Vieleck.
     *
     * @param xy    Eckpunkte als {@code x0, y0, x1, y1, …}
     * @param count Zahl der Ecken (mindestens 2)
     * @param rgba  Farbe
     */
    public void polygon(float[] xy, int count, int rgba) {
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
            line(xy[2 * i], xy[2 * i + 1], xy[2 * j], xy[2 * j + 1], rgba);
        }
    }

    /**
     * Zeichnet eine achsenparallele Box (AABB oder AABB-Baum-Knoten).
     *
     * @param minX linke Kante
     * @param minY untere Kante
     * @param maxX rechte Kante
     * @param maxY obere Kante
     * @param rgba Farbe
     */
    public void aabb(float minX, float minY, float maxX, float maxY, int rgba) {
        line(minX, minY, maxX, minY, rgba);
        line(maxX, minY, maxX, maxY, rgba);
        line(maxX, maxY, minX, maxY, rgba);
        line(minX, maxY, minX, minY, rgba);
    }

    /**
     * Zeichnet einen Kontaktpunkt (Kreuz) und seine Normale.
     *
     * @param px          Kontaktpunkt x
     * @param py          Kontaktpunkt y
     * @param nx          Normale x (Einheitsvektor)
     * @param ny          Normale y (Einheitsvektor)
     * @param normalLen   Länge der gezeichneten Normale
     * @param pointRgba   Farbe des Kreuzes
     * @param normalRgba  Farbe der Normale
     */
    public void contact(float px, float py, float nx, float ny, float normalLen, int pointRgba, int normalRgba) {
        float h = normalLen * 0.15f;
        line(px - h, py, px + h, py, pointRgba);
        line(px, py - h, px, py + h, pointRgba);
        line(px, py, px + nx * normalLen, py + ny * normalLen, normalRgba);
    }

    /**
     * Liefert die Farbe eines Körperzustands (Sleep-Statuscodierung).
     *
     * @param state Zustand
     * @return RGBA8-Farbe
     */
    public static int stateColor(BodyState state) {
        return switch (state) {
            case ACTIVE -> rgba(60, 220, 60, 255);
            case SLEEPY -> rgba(240, 210, 50, 255);
            case ASLEEP -> rgba(70, 120, 255, 255);
            case STATIC -> rgba(150, 150, 150, 255);
        };
    }

    /**
     * Liefert eine Farbe für die Tiefe eines AABB-Baum-Knotens (je Ebene ein anderer Farbton).
     *
     * @param depth Baumtiefe (0 = Wurzel)
     * @return RGBA8-Farbe mit Teiltransparenz
     */
    public static int depthColor(int depth) {
        float hue = (depth * 0.13f) % 1f;
        return hsv(hue);
    }

    private static int hsv(float h) {
        float r = clamp01(Math.abs(h * 6f - 3f) - 1f);
        float g = clamp01(2f - Math.abs(h * 6f - 2f));
        float b = clamp01(2f - Math.abs(h * 6f - 4f));
        return rgba((int) (r * 255), (int) (g * 255), (int) (b * 255), 160);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    /**
     * Packt Farbkanäle in das Linienformat.
     *
     * @param r Rot 0..255
     * @param g Grün 0..255
     * @param b Blau 0..255
     * @param a Alpha 0..255
     * @return RGBA8 (Rot im niedrigsten Byte)
     */
    public static int rgba(int r, int g, int b, int a) {
        return r | g << 8 | b << 16 | a << 24;
    }

    @Override
    public void close() {
        MemoryUtil.memFree(buffer);
    }
}
