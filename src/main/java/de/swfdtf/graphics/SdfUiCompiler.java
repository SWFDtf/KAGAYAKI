package de.swfdtf.graphics;

/**
 * Wandelt eine pixelige Form in ein auflösungsunabhängiges SDF-Template um ({@code #1590}).
 *
 * <p>Die Form wird binär über den Alpha-Schwellwert ausgewertet. Danach berechnet eine Zwei-Pass-Chamfer-Distanz
 * die Abstände nach innen und außen, und das Ergebnis wird als 8-Bit-Signed-Distance abgelegt. Der Wert {@code 128}
 * liegt genau auf der Kante, Werte darüber sind innen. Das Template ist auf dem Pixelraster des Eingabebildes
 * abgetastet, geteilt durch {@code downscale}. Die Darstellung mit scharfer Kante bei 4K braucht einen SDF-Shader,
 * der hier nicht gebaut ist.
 */
public final class SdfUiCompiler {

    private static final int ALPHA_THRESHOLD = 128;
    private static final double DIAGONAL = Math.sqrt(2.0);
    private static final double INF = 1e9;

    private SdfUiCompiler() {
    }

    /**
     * SDF-Template.
     *
     * @param width Breite in Template-Pixeln
     * @param height Höhe in Template-Pixeln
     * @param distance 8-Bit-Abstand je Pixel, {@code 128} ist die Kante, Länge {@code width * height}
     */
    public record Template(int width, int height, byte[] distance) {

        /**
         * Speicherbedarf des Templates in Bytes.
         *
         * @return Länge des Distanzfeldes
         */
        public long bytes() {
            return distance.length;
        }
    }

    /**
     * Kompiliert eine Form in ein SDF-Template.
     *
     * @param argb Eingabe als {@code ARGB}, zeilenweise
     * @param width Breite der Eingabe in Pixeln, positiv
     * @param height Höhe der Eingabe in Pixeln, positiv
     * @param downscale Teilungsfaktor, mindestens 1
     * @param spread Distanz in Eingabe-Pixeln, die auf den Wertebereich {@code 0..255} abgebildet wird, positiv
     * @return Template
     */
    public static Template compile(int[] argb, int width, int height, int downscale, double spread) {
        if (argb.length != width * height || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Pixelfeld passt nicht zur Größe");
        }
        if (downscale < 1 || spread <= 0.0) {
            throw new IllegalArgumentException("downscale mindestens 1, spread positiv");
        }
        int tw = Math.max(1, width / downscale);
        int th = Math.max(1, height / downscale);
        boolean[] inside = new boolean[tw * th];
        for (int y = 0; y < th; y++) {
            for (int x = 0; x < tw; x++) {
                int sx = Math.min(width - 1, x * downscale);
                int sy = Math.min(height - 1, y * downscale);
                inside[y * tw + x] = (argb[sy * width + sx] >>> 24) >= ALPHA_THRESHOLD;
            }
        }
        double[] dIn = chamfer(inside, tw, th, true);
        double[] dOut = chamfer(inside, tw, th, false);
        byte[] out = new byte[tw * th];
        double scale = 127.0 / (spread / downscale);
        for (int i = 0; i < out.length; i++) {
            double signed = inside[i] ? dIn[i] : -dOut[i];
            double value = 128.0 + signed * scale;
            out[i] = (byte) Math.max(0, Math.min(255, Math.round(value)));
        }
        return new Template(tw, th, out);
    }

    private static double[] chamfer(boolean[] inside, int w, int h, boolean forInside) {
        double[] d = new double[w * h];
        for (int i = 0; i < d.length; i++) {
            boolean target = forInside ? !inside[i] : inside[i];
            d[i] = target ? 0.0 : INF;
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                relax(d, w, h, x, y, x - 1, y, 1.0);
                relax(d, w, h, x, y, x, y - 1, 1.0);
                relax(d, w, h, x, y, x - 1, y - 1, DIAGONAL);
                relax(d, w, h, x, y, x + 1, y - 1, DIAGONAL);
            }
        }
        for (int y = h - 1; y >= 0; y--) {
            for (int x = w - 1; x >= 0; x--) {
                relax(d, w, h, x, y, x + 1, y, 1.0);
                relax(d, w, h, x, y, x, y + 1, 1.0);
                relax(d, w, h, x, y, x + 1, y + 1, DIAGONAL);
                relax(d, w, h, x, y, x - 1, y + 1, DIAGONAL);
            }
        }
        return d;
    }

    private static void relax(double[] d, int w, int h, int x, int y, int nx, int ny, double cost) {
        if (nx < 0 || ny < 0 || nx >= w || ny >= h) {
            return;
        }
        double candidate = d[ny * w + nx] + cost;
        if (candidate < d[y * w + x]) {
            d[y * w + x] = candidate;
        }
    }
}
