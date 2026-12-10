package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Reiner Java-Interpolator für OpenType-Variable-Fonts ({@code #2637}): liest {@code fvar} (Achsen),
 * {@code avar} (Achsen-Segmentabbildung) und {@code gvar} (Glyph-Deltas) und berechnet Umrisse sowie Vorschübe
 * für beliebige Achsenwerte ({@code wght}, {@code wdth}, {@code opsz}, {@code slnt} …).
 *
 * <p>Unterstützt: Shared-/eingebettete Peak-Tupel, Intermediate-Regionen, Shared-/private Punktnummern,
 * gepackte Deltas, IUP (Interpolation unberührter Punkte) und Phantompunkte (Vorschub, linker Ursprung).
 * Nicht unterstützt: {@code HVAR}/{@code MVAR}, Deltas für Composite-Glyphen (deren Standardumriss wird
 * geliefert), {@code CFF2}-Blend-Operatoren.</p>
 */
public final class VariableFont {

    /**
     * Eine Variationsachse aus der {@code fvar}-Tabelle.
     *
     * @param tag          vierstelliges Achsen-Tag (z. B. {@code wght})
     * @param min          kleinster Benutzerwert
     * @param defaultValue Standardwert (entspricht den Basis-Outlines)
     * @param max          größter Benutzerwert
     */
    public record Axis(String tag, float min, float defaultValue, float max) {
    }

    /**
     * Ergebnis einer Instanz-Berechnung für eine Glyphe.
     *
     * @param outline  interpolierter Umriss in Font-Einheiten (auf ganze Einheiten gerundet)
     * @param advance  interpolierter Vorschub in Font-Einheiten (exakt, ungerundet)
     */
    public record GlyphInstance(OpenTypeFontFile.GlyphOutline outline, double advance) {
    }

    private final OpenTypeFontFile font;
    private final List<Axis> axes;
    private final float[][] avarFrom;
    private final float[][] avarTo;
    private final ByteBuffer gvar;
    private final int axisCount;
    private final int glyphCount;
    private final boolean longOffsets;
    private final int dataArrayOffset;
    private final int offsetsStart;
    private final float[][] sharedTuples;

    private VariableFont(OpenTypeFontFile font) {
        this.font = font;
        ByteBuffer fvar = ByteBuffer.wrap(font.tableBytes("fvar")).order(ByteOrder.BIG_ENDIAN);
        int axesOffset = fvar.getShort(4) & 0xFFFF;
        axisCount = fvar.getShort(8) & 0xFFFF;
        int axisSize = fvar.getShort(10) & 0xFFFF;
        List<Axis> list = new ArrayList<>(axisCount);
        for (int i = 0; i < axisCount; i++) {
            int p = axesOffset + i * axisSize;
            byte[] tagBytes = new byte[4];
            fvar.get(p, tagBytes);
            list.add(new Axis(new String(tagBytes, java.nio.charset.StandardCharsets.ISO_8859_1),
                    fvar.getInt(p + 4) / 65536f, fvar.getInt(p + 8) / 65536f, fvar.getInt(p + 12) / 65536f));
        }
        axes = List.copyOf(list);
        avarFrom = new float[axisCount][];
        avarTo = new float[axisCount][];
        if (font.hasTable("avar")) {
            ByteBuffer avar = ByteBuffer.wrap(font.tableBytes("avar")).order(ByteOrder.BIG_ENDIAN);
            int p = 8;
            int n = Math.min(axisCount, avar.getShort(6) & 0xFFFF);
            for (int a = 0; a < n; a++) {
                int maps = avar.getShort(p) & 0xFFFF;
                p += 2;
                avarFrom[a] = new float[maps];
                avarTo[a] = new float[maps];
                for (int m = 0; m < maps; m++) {
                    avarFrom[a][m] = avar.getShort(p) / 16384f;
                    avarTo[a][m] = avar.getShort(p + 2) / 16384f;
                    p += 4;
                }
            }
        }
        if (font.hasTable("gvar")) {
            gvar = ByteBuffer.wrap(font.tableBytes("gvar")).order(ByteOrder.BIG_ENDIAN);
            int sharedCount = gvar.getShort(6) & 0xFFFF;
            int sharedOffset = gvar.getInt(8);
            glyphCount = gvar.getShort(12) & 0xFFFF;
            longOffsets = (gvar.getShort(14) & 1) != 0;
            dataArrayOffset = gvar.getInt(16);
            offsetsStart = 20;
            sharedTuples = new float[sharedCount][axisCount];
            for (int t = 0; t < sharedCount; t++) {
                for (int a = 0; a < axisCount; a++) {
                    sharedTuples[t][a] = gvar.getShort(sharedOffset + (t * axisCount + a) * 2) / 16384f;
                }
            }
        } else {
            gvar = null;
            glyphCount = 0;
            longOffsets = false;
            dataArrayOffset = 0;
            offsetsStart = 0;
            sharedTuples = new float[0][];
        }
    }

    /**
     * Prüft, ob eine Schrift eine {@code fvar}-Tabelle besitzt.
     *
     * @param font geparste Schrift
     * @return {@code true} bei Variable Font
     */
    public static boolean isVariable(OpenTypeFontFile font) {
        return font.hasTable("fvar");
    }

    /**
     * Öffnet die Variationsdaten einer Schrift.
     *
     * @param font geparste Schrift mit {@code fvar}
     * @return Variable-Font-Sicht
     * @throws IllegalArgumentException wenn die Schrift keine {@code fvar}-Tabelle hat
     */
    public static VariableFont of(OpenTypeFontFile font) {
        Objects.requireNonNull(font, "font");
        if (!isVariable(font)) {
            throw new IllegalArgumentException("Schrift ist kein Variable Font (fvar fehlt)");
        }
        return new VariableFont(font);
    }

    /**
     * Liefert die zugrunde liegende Schrift.
     *
     * @return Schrift
     */
    public OpenTypeFontFile font() {
        return font;
    }

    /**
     * Liefert die Achsen in {@code fvar}-Reihenfolge.
     *
     * @return unveränderliche Achsenliste
     */
    public List<Axis> axes() {
        return axes;
    }

    /**
     * Rechnet Benutzerwerte in normalisierte Koordinaten (−1..1) um, inklusive {@code avar}-Abbildung.
     * Werte außerhalb von {@code min}/{@code max} werden begrenzt; fehlende Achsen stehen auf dem Standard.
     *
     * @param settings Achsenwerte im Benutzerraum
     * @return normalisierte Koordinaten je Achse
     */
    public float[] normalize(VariationAxisSettings settings) {
        float[] out = new float[axisCount];
        for (int i = 0; i < axisCount; i++) {
            Axis axis = axes.get(i);
            float v = Math.max(axis.min(), Math.min(axis.max(), settings.get(axis.tag(), axis.defaultValue())));
            float n;
            if (v < axis.defaultValue()) {
                n = (v - axis.defaultValue()) / (axis.defaultValue() - axis.min());
            } else if (v > axis.defaultValue()) {
                n = (v - axis.defaultValue()) / (axis.max() - axis.defaultValue());
            } else {
                n = 0f;
            }
            out[i] = applyAvar(i, n);
        }
        return out;
    }

    private float applyAvar(int axis, float n) {
        float[] from = avarFrom[axis];
        if (from == null || from.length < 2) {
            return n;
        }
        float[] to = avarTo[axis];
        if (n <= from[0]) {
            return to[0] + (n - from[0]);
        }
        for (int i = 1; i < from.length; i++) {
            if (n <= from[i]) {
                if (from[i] == from[i - 1]) {
                    return to[i];
                }
                return to[i - 1] + (to[i] - to[i - 1]) * (n - from[i - 1]) / (from[i] - from[i - 1]);
            }
        }
        int last = from.length - 1;
        return to[last] + (n - from[last]);
    }

    /**
     * Berechnet Umriss und Vorschub einer Glyphe für Achsenwerte.
     *
     * @param glyphId  Glyph-ID
     * @param settings Achsenwerte im Benutzerraum
     * @return interpolierte Instanz
     */
    public GlyphInstance instance(int glyphId, VariationAxisSettings settings) {
        OpenTypeFontFile.GlyphOutline base = font.outline(glyphId);
        double baseAdvance = font.advanceWidth(glyphId);
        if (gvar == null || glyphId < 0 || glyphId >= glyphCount
                || !font.compositeComponents(glyphId).isEmpty()) {
            return new GlyphInstance(base, baseAdvance);
        }
        float[] coords = normalize(settings);
        int points = 0;
        for (OpenTypeFontFile.Contour c : base.contours()) {
            points += c.size();
        }
        double[][] delta = accumulate(glyphId, coords, base, points + 4);
        if (delta == null) {
            return new GlyphInstance(base, baseAdvance);
        }
        double[] dx = delta[0];
        double[] dy = delta[1];
        double pp1 = (base.isEmpty() ? 0 : base.xMin() - font.leftSideBearing(glyphId)) + dx[points];
        double pp2 = (base.isEmpty() ? 0 : base.xMin() - font.leftSideBearing(glyphId)) + baseAdvance
                + dx[points + 1];
        List<OpenTypeFontFile.Contour> contours = new ArrayList<>();
        int xMin = Integer.MAX_VALUE;
        int yMin = Integer.MAX_VALUE;
        int xMax = Integer.MIN_VALUE;
        int yMax = Integer.MIN_VALUE;
        int index = 0;
        for (OpenTypeFontFile.Contour c : base.contours()) {
            int[] x = new int[c.size()];
            int[] y = new int[c.size()];
            for (int i = 0; i < c.size(); i++, index++) {
                x[i] = (int) Math.round(c.x()[i] + dx[index] - pp1);
                y[i] = (int) Math.round(c.y()[i] + dy[index]);
                xMin = Math.min(xMin, x[i]);
                xMax = Math.max(xMax, x[i]);
                yMin = Math.min(yMin, y[i]);
                yMax = Math.max(yMax, y[i]);
            }
            contours.add(new OpenTypeFontFile.Contour(x, y, c.onCurve()));
        }
        if (contours.isEmpty()) {
            return new GlyphInstance(base, pp2 - pp1);
        }
        return new GlyphInstance(new OpenTypeFontFile.GlyphOutline(contours, xMin, yMin, xMax, yMax), pp2 - pp1);
    }

    /**
     * Berechnet nur den Vorschub einer Glyphe (Font-Einheiten, ungerundet).
     *
     * @param glyphId  Glyph-ID
     * @param settings Achsenwerte im Benutzerraum
     * @return Vorschub
     */
    public double advance(int glyphId, VariationAxisSettings settings) {
        return instance(glyphId, settings).advance();
    }

    // ------------------------------------------------------------------ gvar

    private double[][] accumulate(int glyphId, float[] coords, OpenTypeFontFile.GlyphOutline base, int pointCount) {
        int start = dataStart(glyphId);
        int end = dataStart(glyphId + 1);
        if (end <= start) {
            return null;
        }
        int tvc = gvar.getShort(start) & 0xFFFF;
        boolean sharedPoints = (tvc & 0x8000) != 0;
        int tupleCount = tvc & 0x0FFF;
        int dataPos = start + (gvar.getShort(start + 2) & 0xFFFF);
        int header = start + 4;
        int[] sizes = new int[tupleCount];
        float[][] peaks = new float[tupleCount][];
        float[][] starts = new float[tupleCount][];
        float[][] ends = new float[tupleCount][];
        boolean[] priv = new boolean[tupleCount];
        for (int t = 0; t < tupleCount; t++) {
            sizes[t] = gvar.getShort(header) & 0xFFFF;
            int index = gvar.getShort(header + 2) & 0xFFFF;
            header += 4;
            if ((index & 0x8000) != 0) {
                peaks[t] = readTuple(header);
                header += axisCount * 2;
            } else {
                peaks[t] = sharedTuples[index & 0x0FFF];
            }
            if ((index & 0x4000) != 0) {
                starts[t] = readTuple(header);
                ends[t] = readTuple(header + axisCount * 2);
                header += axisCount * 4;
            }
            priv[t] = (index & 0x2000) != 0;
        }
        int[] shared = null;
        int[] cursor = {dataPos};
        if (sharedPoints) {
            shared = readPoints(cursor);
        }
        double[] totalX = new double[pointCount];
        double[] totalY = new double[pointCount];
        boolean any = false;
        for (int t = 0; t < tupleCount; t++) {
            int tupleStart = cursor[0];
            int[] cur = {tupleStart};
            int[] points = priv[t] ? readPoints(cur) : shared;
            double scalar = scalar(coords, peaks[t], starts[t], ends[t]);
            int deltaCount = points == null ? pointCount : points.length;
            if (scalar != 0) {
                double[] px = readDeltas(cur, deltaCount);
                double[] py = readDeltas(cur, deltaCount);
                any = true;
                applyTuple(points, px, py, scalar, base, totalX, totalY, pointCount);
            }
            cursor[0] = tupleStart + sizes[t];
        }
        return any ? new double[][] {totalX, totalY} : null;
    }

    private int dataStart(int glyph) {
        int off = longOffsets ? gvar.getInt(offsetsStart + glyph * 4)
                : (gvar.getShort(offsetsStart + glyph * 2) & 0xFFFF) * 2;
        return dataArrayOffset + off;
    }

    private float[] readTuple(int pos) {
        float[] t = new float[axisCount];
        for (int a = 0; a < axisCount; a++) {
            t[a] = gvar.getShort(pos + a * 2) / 16384f;
        }
        return t;
    }

    private static double scalar(float[] coords, float[] peak, float[] start, float[] end) {
        double s = 1.0;
        for (int a = 0; a < peak.length; a++) {
            float p = peak[a];
            if (p == 0) {
                continue;
            }
            float c = coords[a];
            if (c == p) {
                continue;
            }
            float lo = start != null ? start[a] : Math.min(0f, p);
            float hi = end != null ? end[a] : Math.max(0f, p);
            if (c <= lo || c >= hi) {
                return 0.0;
            }
            s *= c < p ? (double) (c - lo) / (p - lo) : (double) (hi - c) / (hi - p);
        }
        return s;
    }

    /** Liest gepackte Punktnummern; {@code null} bedeutet „alle Punkte“. */
    private int[] readPoints(int[] cursor) {
        int pos = cursor[0];
        int first = gvar.get(pos++) & 0xFF;
        if (first == 0) {
            cursor[0] = pos;
            return null;
        }
        int count = first;
        if ((first & 0x80) != 0) {
            count = ((first & 0x7F) << 8) | (gvar.get(pos++) & 0xFF);
        }
        int[] points = new int[count];
        int i = 0;
        int value = 0;
        while (i < count) {
            int control = gvar.get(pos++) & 0xFF;
            int run = (control & 0x7F) + 1;
            boolean words = (control & 0x80) != 0;
            for (int k = 0; k < run && i < count; k++) {
                if (words) {
                    value += gvar.getShort(pos) & 0xFFFF;
                    pos += 2;
                } else {
                    value += gvar.get(pos++) & 0xFF;
                }
                points[i++] = value;
            }
        }
        cursor[0] = pos;
        return points;
    }

    private double[] readDeltas(int[] cursor, int count) {
        int pos = cursor[0];
        double[] out = new double[count];
        int i = 0;
        while (i < count) {
            int control = gvar.get(pos++) & 0xFF;
            int run = (control & 0x3F) + 1;
            for (int k = 0; k < run && i < count; k++) {
                if ((control & 0x80) != 0) {
                    out[i++] = 0;
                } else if ((control & 0x40) != 0) {
                    out[i++] = gvar.getShort(pos);
                    pos += 2;
                } else {
                    out[i++] = gvar.get(pos++);
                }
            }
        }
        cursor[0] = pos;
        return out;
    }

    private static void applyTuple(int[] points, double[] px, double[] py, double scalar,
                                   OpenTypeFontFile.GlyphOutline base, double[] totalX, double[] totalY,
                                   int pointCount) {
        double[] dx = new double[pointCount];
        double[] dy = new double[pointCount];
        if (points == null) {
            System.arraycopy(px, 0, dx, 0, pointCount);
            System.arraycopy(py, 0, dy, 0, pointCount);
        } else {
            boolean[] touched = new boolean[pointCount];
            for (int i = 0; i < points.length; i++) {
                if (points[i] < pointCount) {
                    touched[points[i]] = true;
                    dx[points[i]] = px[i];
                    dy[points[i]] = py[i];
                }
            }
            int index = 0;
            for (OpenTypeFontFile.Contour c : base.contours()) {
                double[] ox = new double[c.size()];
                double[] oy = new double[c.size()];
                for (int i = 0; i < c.size(); i++) {
                    ox[i] = c.x()[i];
                    oy[i] = c.y()[i];
                }
                interpolateUntouched(index, c.size(), touched, ox, dx);
                interpolateUntouched(index, c.size(), touched, oy, dy);
                index += c.size();
            }
        }
        for (int i = 0; i < pointCount; i++) {
            totalX[i] += dx[i] * scalar;
            totalY[i] += dy[i] * scalar;
        }
    }

    /** IUP für eine Kontur und eine Achse (Algorithmus nach der OpenType-Spezifikation / fontTools). */
    private static void interpolateUntouched(int offset, int size, boolean[] touched, double[] orig, double[] delta) {
        List<Integer> touchedIdx = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            if (touched[offset + i]) {
                touchedIdx.add(i);
            }
        }
        if (touchedIdx.isEmpty()) {
            return;
        }
        if (touchedIdx.size() == 1) {
            double d = delta[offset + touchedIdx.get(0)];
            for (int i = 0; i < size; i++) {
                delta[offset + i] = d;
            }
            return;
        }
        for (int k = 0; k < touchedIdx.size(); k++) {
            int a = touchedIdx.get(k);
            int b = touchedIdx.get((k + 1) % touchedIdx.size());
            double rc1 = orig[a];
            double rc2 = orig[b];
            double rd1 = delta[offset + a];
            double rd2 = delta[offset + b];
            for (int p = (a + 1) % size; p != b; p = (p + 1) % size) {
                double x = orig[p];
                double d;
                if (rc1 == rc2) {
                    d = rd1 == rd2 ? rd1 : 0;
                } else if (x <= Math.min(rc1, rc2)) {
                    d = rc1 < rc2 ? rd1 : rd2;
                } else if (x >= Math.max(rc1, rc2)) {
                    d = rc1 < rc2 ? rd2 : rd1;
                } else {
                    d = rd1 + (x - rc1) * (rd2 - rd1) / (rc2 - rc1);
                }
                delta[offset + p] = d;
            }
        }
    }
}
