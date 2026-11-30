package de.swfdtf.tools;

import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Headless Frame-Capture und SSIM-Bildregression gegen Golden-PNGs ({@code #3226}).
 *
 * <p>Rendert definierte {@link ReferenceScene Referenzszenen} offscreen über ein {@link RenderDevice} in ein
 * Render-Target (Framebuffer), liest es wie {@code glReadPixels} als RGBA8 aus und vergleicht es per SSIM
 * (Wang et al. 2004: Gauß-Fenster 11×11, σ = 1,5, {@code C1 = (0,01·255)²}, {@code C2 = (0,03·255)²}, Mittel über
 * R, G, B und Alpha) mit einem Golden-PNG. Bei Unterschreitung der Schwelle (Standard {@code 0.995}) schreibt der
 * Harness das Ist-Bild und eine Diff-Heatmap (1 − SSIM je Pixel, schwarz → rot → gelb → weiß) in das
 * Ausgabeverzeichnis und meldet einen Fehlschlag. Die mitgelieferten {@code RenderDevice}s rasterisieren headless
 * und deterministisch; ein natives GPU-Backend wird über dieselbe Schnittstelle angebunden.</p>
 */
public final class ImageRegressionHarness {

    /** Standard-Schwelle: darunter gilt ein Frame als Regression. */
    public static final double DEFAULT_SSIM_THRESHOLD = 0.995;

    private static final int WINDOW_RADIUS = 5;
    private static final double SIGMA = 1.5;
    private static final double C1 = Math.pow(0.01 * 255, 2);
    private static final double C2 = Math.pow(0.03 * 255, 2);
    private static final double[] KERNEL = gaussianKernel();

    private final RenderDevice device;
    private final Path goldenDir;
    private final Path outputDir;
    private final boolean updateGoldens;
    private final double threshold;

    /**
     * Eine Referenzszene.
     *
     * @param name     Name (Dateiname des Golden-PNGs ohne Endung)
     * @param width    Breite in Pixeln
     * @param height   Höhe in Pixeln
     * @param commands Befehlspuffer der Szene
     */
    public record ReferenceScene(String name, int width, int height, RenderCommandBuffer commands) {

        /**
         * Validiert die Szene.
         *
         * @param name     Name
         * @param width    Breite
         * @param height   Höhe
         * @param commands Befehle
         */
        public ReferenceScene {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(commands, "commands");
            if (!name.matches("[a-z0-9-]+")) {
                throw new IllegalArgumentException("Szenenname nur [a-z0-9-]: " + name);
            }
        }
    }

    /**
     * Ergebnis eines Vergleichs.
     *
     * @param scene      Szenenname
     * @param ssim       mittlerer SSIM-Index (1 = identisch)
     * @param threshold  Schwelle
     * @param passed     ob {@code ssim >= threshold}
     * @param heatmap    Diff-Heatmap
     * @param actualFile geschriebenes Ist-Bild bei Fehlschlag, sonst {@code null}
     * @param heatmapFile geschriebene Heatmap bei Fehlschlag, sonst {@code null}
     */
    public record Comparison(String scene, double ssim, double threshold, boolean passed,
                             PngImageCodec.Image heatmap, Path actualFile, Path heatmapFile) {
    }

    /**
     * Erzeugt einen Harness.
     *
     * @param device        Render-Gerät für die Offscreen-Captures
     * @param goldenDir     Verzeichnis der Golden-PNGs
     * @param outputDir     Verzeichnis für Ist-Bilder und Heatmaps bei Fehlschlägen
     * @param updateGoldens {@code true}: fehlende oder abweichende Goldens werden (neu) geschrieben
     * @param threshold     SSIM-Schwelle
     */
    public ImageRegressionHarness(RenderDevice device, Path goldenDir, Path outputDir, boolean updateGoldens,
                                  double threshold) {
        this.device = Objects.requireNonNull(device, "device");
        this.goldenDir = Objects.requireNonNull(goldenDir, "goldenDir");
        this.outputDir = Objects.requireNonNull(outputDir, "outputDir");
        this.updateGoldens = updateGoldens;
        if (!(threshold > 0 && threshold <= 1)) {
            throw new IllegalArgumentException("Schwelle muss in (0, 1] liegen");
        }
        this.threshold = threshold;
    }

    /**
     * Rendert eine Szene offscreen und liest den Framebuffer aus.
     *
     * @param scene Szene
     * @return Bild (Zeile 0 = oben)
     */
    public PngImageCodec.Image capture(ReferenceScene scene) {
        RenderTarget target = device.createRenderTarget(scene.width(), scene.height(), RenderTargetFormat.RGBA8);
        device.submit(scene.commands(), target);
        byte[] bottomUp = target.toRgba8();
        byte[] topDown = new byte[bottomUp.length];
        int stride = scene.width() * 4;
        for (int y = 0; y < scene.height(); y++) {
            System.arraycopy(bottomUp, (scene.height() - 1 - y) * stride, topDown, y * stride, stride);
        }
        return new PngImageCodec.Image(scene.width(), scene.height(), topDown);
    }

    /**
     * Rendert eine Szene und vergleicht sie mit ihrem Golden-PNG.
     *
     * @param scene Szene
     * @return Vergleichsergebnis
     * @throws IOException wenn Golden fehlt (ohne Update-Modus) oder Dateien nicht lesbar/schreibbar sind
     */
    public Comparison check(ReferenceScene scene) throws IOException {
        return compare(scene.name(), capture(scene));
    }

    /**
     * Vergleicht ein Ist-Bild mit dem Golden-PNG eines Namens.
     *
     * @param name   Szenenname
     * @param actual Ist-Bild
     * @return Vergleichsergebnis
     * @throws IOException wenn Golden fehlt (ohne Update-Modus) oder Dateien nicht lesbar/schreibbar sind
     */
    public Comparison compare(String name, PngImageCodec.Image actual) throws IOException {
        Path golden = goldenDir.resolve(name + ".png");
        if (!Files.isRegularFile(golden)) {
            if (!updateGoldens) {
                throw new IOException("Golden-Image fehlt: " + golden);
            }
            Files.createDirectories(goldenDir);
            Files.write(golden, PngImageCodec.encode(actual));
        }
        PngImageCodec.Image expected = PngImageCodec.decode(Files.readAllBytes(golden));
        if (expected.width() != actual.width() || expected.height() != actual.height()) {
            throw new IOException("Golden " + golden.getFileName() + " hat abweichende Größe");
        }
        float[] map = ssimMap(expected, actual);
        double ssim = mean(map);
        PngImageCodec.Image heatmap = heatmap(map, actual.width(), actual.height());
        boolean passed = ssim >= threshold;
        Path actualFile = null;
        Path heatmapFile = null;
        if (!passed) {
            if (updateGoldens) {
                Files.write(golden, PngImageCodec.encode(actual));
            } else {
                Files.createDirectories(outputDir);
                actualFile = outputDir.resolve(name + ".actual.png");
                heatmapFile = outputDir.resolve(name + ".ssim-diff.png");
                Files.write(actualFile, PngImageCodec.encode(actual));
                Files.write(heatmapFile, PngImageCodec.encode(heatmap));
            }
        }
        return new Comparison(name, ssim, threshold, passed || updateGoldens, heatmap, actualFile, heatmapFile);
    }

    /**
     * Prüft eine Szene und wirft bei Regression.
     *
     * @param scene Szene
     * @return Vergleichsergebnis (bestanden)
     * @throws IOException    bei Dateifehlern
     * @throws AssertionError wenn {@code SSIM < threshold}
     */
    public Comparison verify(ReferenceScene scene) throws IOException {
        Comparison result = check(scene);
        if (!result.passed()) {
            throw new AssertionError(String.format(Locale.ROOT,
                    "Bildregression in '%s': SSIM %.5f < %.3f (Heatmap: %s)", scene.name(), result.ssim(),
                    result.threshold(), result.heatmapFile()));
        }
        return result;
    }

    /**
     * Mittlerer SSIM-Index zweier gleich großer Bilder.
     *
     * @param a Bild A
     * @param b Bild B
     * @return SSIM in {@code [-1, 1]}
     */
    public static double ssim(PngImageCodec.Image a, PngImageCodec.Image b) {
        return mean(ssimMap(a, b));
    }

    /**
     * SSIM-Karte (Mittel über die vier Kanäle) je Pixel.
     *
     * @param a Bild A
     * @param b Bild B
     * @return {@code width · height} Werte, Zeile 0 = oben
     */
    public static float[] ssimMap(PngImageCodec.Image a, PngImageCodec.Image b) {
        if (a.width() != b.width() || a.height() != b.height()) {
            throw new IllegalArgumentException("Bildgrößen unterscheiden sich");
        }
        int w = a.width();
        int h = a.height();
        int n = w * h;
        float[] result = new float[n];
        byte[] pa = a.rgba();
        byte[] pb = b.rgba();
        double[] x = new double[n];
        double[] y = new double[n];
        double[] xx = new double[n];
        double[] yy = new double[n];
        double[] xy = new double[n];
        for (int channel = 0; channel < 4; channel++) {
            for (int i = 0; i < n; i++) {
                double vx = pa[i * 4 + channel] & 0xFF;
                double vy = pb[i * 4 + channel] & 0xFF;
                x[i] = vx;
                y[i] = vy;
                xx[i] = vx * vx;
                yy[i] = vy * vy;
                xy[i] = vx * vy;
            }
            double[] mx = blur(x, w, h);
            double[] my = blur(y, w, h);
            double[] sxx = blur(xx, w, h);
            double[] syy = blur(yy, w, h);
            double[] sxy = blur(xy, w, h);
            for (int i = 0; i < n; i++) {
                double varX = sxx[i] - mx[i] * mx[i];
                double varY = syy[i] - my[i] * my[i];
                double cov = sxy[i] - mx[i] * my[i];
                double value = ((2 * mx[i] * my[i] + C1) * (2 * cov + C2))
                        / ((mx[i] * mx[i] + my[i] * my[i] + C1) * (varX + varY + C2));
                result[i] += (float) (value / 4.0);
            }
        }
        return result;
    }

    /**
     * Diff-Heatmap aus einer SSIM-Karte: {@code 1 − SSIM} auf einer Schwarz-Rot-Gelb-Weiß-Rampe
     * (volle Sättigung ab {@code 1 − SSIM = 0,2}).
     *
     * @param ssimMap SSIM-Karte
     * @param width   Breite
     * @param height  Höhe
     * @return Heatmap-Bild
     */
    public static PngImageCodec.Image heatmap(float[] ssimMap, int width, int height) {
        byte[] rgba = new byte[width * height * 4];
        for (int i = 0; i < width * height; i++) {
            double t = Math.min(1.0, Math.max(0.0, (1.0 - ssimMap[i]) / 0.2));
            rgba[i * 4] = (byte) Math.round(255 * Math.min(1.0, t * 3));
            rgba[i * 4 + 1] = (byte) Math.round(255 * Math.min(1.0, Math.max(0.0, t * 3 - 1)));
            rgba[i * 4 + 2] = (byte) Math.round(255 * Math.max(0.0, t * 3 - 2));
            rgba[i * 4 + 3] = (byte) 0xFF;
        }
        return new PngImageCodec.Image(width, height, rgba);
    }

    /**
     * Die definierten Referenzszenen (deckende Dreiecke mit Farbverlauf, vormultiplizierte Alpha-Mischung,
     * additive Mischung mit Viewport und Scissor).
     *
     * @return Szenen
     */
    public static List<ReferenceScene> referenceScenes() {
        return List.of(sceneOpaque(0f), sceneBlend(), sceneViewportScissor());
    }

    /**
     * Deckende Referenzszene; {@code shiftNdc} verschiebt die Geometrie (für Regressionsproben).
     *
     * @param shiftNdc horizontale Verschiebung in NDC
     * @return Szene
     */
    public static ReferenceScene sceneOpaque(float shiftNdc) {
        float s = shiftNdc;
        RenderCommandBuffer cb = new RenderCommandBuffer()
                .clear(0.08f, 0.09f, 0.12f, 1f)
                .blend(RenderBlendMode.REPLACE)
                .drawTriangles(
                        -0.8f + s, -0.7f, 1f, 0.2f, 0.2f, 1f,
                        0.1f + s, -0.7f, 0.2f, 1f, 0.2f, 1f,
                        -0.35f + s, 0.75f, 0.2f, 0.3f, 1f, 1f,
                        0.2f + s, 0.6f, 0.9f, 0.8f, 0.1f, 1f,
                        0.85f + s, 0.6f, 0.9f, 0.4f, 0.1f, 1f,
                        0.5f + s, -0.5f, 0.3f, 0.9f, 0.9f, 1f);
        return new ReferenceScene("opaque-gradients", 128, 96, cb);
    }

    private static ReferenceScene sceneBlend() {
        RenderCommandBuffer cb = new RenderCommandBuffer()
                .clear(0.95f, 0.95f, 0.95f, 1f)
                .blend(RenderBlendMode.PREMULTIPLIED_ALPHA)
                .drawTriangles(
                        -0.9f, -0.8f, 0.5f, 0f, 0f, 0.5f,
                        0.6f, -0.8f, 0.5f, 0f, 0f, 0.5f,
                        -0.2f, 0.9f, 0.5f, 0f, 0f, 0.5f,
                        -0.6f, 0.8f, 0f, 0f, 0.35f, 0.35f,
                        0.9f, 0.8f, 0f, 0.35f, 0f, 0.35f,
                        0.2f, -0.9f, 0f, 0f, 0.35f, 0.35f);
        return new ReferenceScene("premultiplied-blend", 96, 96, cb);
    }

    private static ReferenceScene sceneViewportScissor() {
        RenderCommandBuffer cb = new RenderCommandBuffer()
                .clear(0f, 0f, 0f, 1f)
                .viewport(16, 8, 96, 64)
                .scissor(24, 16, 64, 40)
                .blend(RenderBlendMode.ADDITIVE)
                .drawTriangles(
                        -1f, -1f, 0.6f, 0.1f, 0.1f, 1f,
                        1f, -1f, 0.1f, 0.6f, 0.1f, 1f,
                        0f, 1f, 0.1f, 0.1f, 0.6f, 1f,
                        -1f, 1f, 0.3f, 0.3f, 0.3f, 1f,
                        1f, 1f, 0.3f, 0.3f, 0.3f, 1f,
                        0f, -1f, 0.3f, 0.3f, 0.3f, 1f)
                .disableScissor();
        return new ReferenceScene("viewport-scissor-additive", 128, 80, cb);
    }

    private static double[] gaussianKernel() {
        double[] k = new double[2 * WINDOW_RADIUS + 1];
        double sum = 0;
        for (int i = -WINDOW_RADIUS; i <= WINDOW_RADIUS; i++) {
            k[i + WINDOW_RADIUS] = Math.exp(-(i * i) / (2 * SIGMA * SIGMA));
            sum += k[i + WINDOW_RADIUS];
        }
        for (int i = 0; i < k.length; i++) {
            k[i] /= sum;
        }
        return k;
    }

    private static double[] blur(double[] src, int w, int h) {
        double[] tmp = new double[src.length];
        double[] out = new double[src.length];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double acc = 0;
                for (int k = -WINDOW_RADIUS; k <= WINDOW_RADIUS; k++) {
                    int xx = Math.min(w - 1, Math.max(0, x + k));
                    acc += KERNEL[k + WINDOW_RADIUS] * src[y * w + xx];
                }
                tmp[y * w + x] = acc;
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double acc = 0;
                for (int k = -WINDOW_RADIUS; k <= WINDOW_RADIUS; k++) {
                    int yy = Math.min(h - 1, Math.max(0, y + k));
                    acc += KERNEL[k + WINDOW_RADIUS] * tmp[yy * w + x];
                }
                out[y * w + x] = acc;
            }
        }
        return out;
    }

    private static double mean(float[] values) {
        double sum = 0;
        for (float v : values) {
            sum += v;
        }
        return sum / values.length;
    }
}
