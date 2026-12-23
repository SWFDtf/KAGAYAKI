package de.swfdtf.graphics;

/**
 * Morphing zweier Distanzfelder ({@code #1466}); negative Werte liegen innen. Beide Felder werden auf den linear
 * wandernden Schwerpunkt ausgerichtet und gemischt. Zerfiele die Form dabei in mehr Teile als die Quellen, wird das
 * Feld so weit aufgeweitet, bis sie wieder zusammenhängt; Löcher, die in keiner Quelle vorkommen, werden gefüllt.
 * Das Ergebnis lässt sich mit {@link SdfStylePass} zeichnen.
 */
public final class SdfShapeMorph {

    private SdfShapeMorph() {
    }

    /**
     * Zwischenfeld.
     *
     * @param a      Startfeld, zeilenweise
     * @param b      Zielfeld gleicher Größe
     * @param width  Breite
     * @param height Höhe
     * @param t      Anteil in {@code [0, 1]}
     * @return Distanzfeld; bei {@code t = 0} und {@code t = 1} die Quelle selbst
     */
    public static float[] morph(float[] a, float[] b, int width, int height, double t) {
        if (a.length != width * height || b.length != width * height) {
            throw new IllegalArgumentException("Feldgröße passt nicht zu " + width + "x" + height);
        }
        if (t <= 0.0) {
            return a.clone();
        }
        if (t >= 1.0) {
            return b.clone();
        }
        double[] ca = centroid(a, width);
        double[] cb = centroid(b, width);
        double cx = ca[0] + (cb[0] - ca[0]) * t;
        double cy = ca[1] + (cb[1] - ca[1]) * t;
        float[] out = new float[width * height];
        float[] holesA = new float[width * height];
        float[] holesB = new float[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float va = sample(a, width, height, x - cx + ca[0], y - cy + ca[1]);
                float vb = sample(b, width, height, x - cx + cb[0], y - cy + cb[1]);
                out[y * width + x] = (float) (va + (vb - va) * t);
                holesA[y * width + x] = va;
                holesB[y * width + x] = vb;
            }
        }
        int allowed = Math.max(1, Math.max(components(a, width, height), components(b, width, height)));
        float offset = 0f;
        while (components(shifted(out, offset), width, height) > allowed && offset < width + height) {
            offset += 0.5f;
        }
        out = shifted(out, offset);
        int[] holes = label(out, width, height, false);
        int[] inA = label(holesA, width, height, false);
        int[] inB = label(holesB, width, height, false);
        boolean[] keep = new boolean[out.length + 1];
        for (int i = 0; i < out.length; i++) {
            if (holes[i] > 1 && (inA[i] > 1 || inB[i] > 1)) {
                keep[holes[i]] = true;
            }
        }
        for (int i = 0; i < out.length; i++) {
            if (holes[i] > 1 && !keep[holes[i]]) {
                out[i] = -0.5f;
            }
        }
        return out;
    }

    /**
     * Anzahl zusammenhängender Innenflächen (8er-Nachbarschaft).
     *
     * @param field  Distanzfeld
     * @param width  Breite
     * @param height Höhe
     * @return Anzahl
     */
    public static int components(float[] field, int width, int height) {
        return max(label(field, width, height, true));
    }

    /**
     * Anzahl Löcher: Außenflächen (4er-Nachbarschaft), die den Feldrand nicht erreichen.
     *
     * @param field  Distanzfeld
     * @param width  Breite
     * @param height Höhe
     * @return Anzahl
     */
    public static int holes(float[] field, int width, int height) {
        return Math.max(0, max(label(field, width, height, false)) - 1);
    }

    private static int max(int[] values) {
        int m = 0;
        for (int v : values) {
            m = Math.max(m, v);
        }
        return m;
    }

    private static float[] shifted(float[] field, float offset) {
        float[] out = field.clone();
        for (int i = 0; i < out.length; i++) {
            out[i] -= offset;
        }
        return out;
    }

    /** Flutfüllung; außen erhält der Rand gemeinsam das Label 1. */
    private static int[] label(float[] field, int w, int h, boolean inside) {
        int[] labels = new int[w * h];
        int[] stack = new int[w * h];
        int next = 0;
        if (!inside) {
            next = 1;
            for (int i = 0; i < w * h; i++) {
                boolean border = i % w == 0 || i % w == w - 1 || i < w || i >= w * (h - 1);
                if (border && labels[i] == 0 && !(field[i] < 0f)) {
                    flood(field, w, h, false, labels, stack, i, 1);
                }
            }
        }
        for (int i = 0; i < w * h; i++) {
            if (labels[i] == 0 && (field[i] < 0f) == inside) {
                flood(field, w, h, inside, labels, stack, i, ++next);
            }
        }
        return labels;
    }

    private static void flood(float[] field, int w, int h, boolean inside, int[] labels, int[] stack, int seed,
                              int id) {
        int size = 0;
        stack[size++] = seed;
        labels[seed] = id;
        while (size > 0) {
            int i = stack[--size];
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int x = i % w + dx;
                    int y = i / w + dy;
                    if ((!inside && dx != 0 && dy != 0) || x < 0 || y < 0 || x >= w || y >= h) {
                        continue;
                    }
                    int n = y * w + x;
                    if (labels[n] == 0 && (field[n] < 0f) == inside) {
                        labels[n] = id;
                        stack[size++] = n;
                    }
                }
            }
        }
    }

    private static double[] centroid(float[] field, int width) {
        double x = 0.0;
        double y = 0.0;
        int count = 0;
        for (int i = 0; i < field.length; i++) {
            if (field[i] < 0f) {
                x += i % width;
                y += i / width;
                count++;
            }
        }
        return count == 0 ? new double[] {(width - 1) / 2.0, (field.length / width - 1) / 2.0}
                : new double[] {x / count, y / count};
    }

    private static float sample(float[] field, int w, int h, double x, double y) {
        double cx = Math.max(0.0, Math.min(w - 1.0, x));
        double cy = Math.max(0.0, Math.min(h - 1.0, y));
        int x0 = (int) cx;
        int y0 = (int) cy;
        int x1 = Math.min(w - 1, x0 + 1);
        int y1 = Math.min(h - 1, y0 + 1);
        double fx = cx - x0;
        double fy = cy - y0;
        double top = field[y0 * w + x0] * (1 - fx) + field[y0 * w + x1] * fx;
        double bottom = field[y1 * w + x0] * (1 - fx) + field[y1 * w + x1] * fx;
        return (float) (top * (1 - fy) + bottom * fy + Math.hypot(x - cx, y - cy));
    }
}
