package de.swfdtf.tools;

import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.ui.Screen;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Bildregression für UI-Screens ({@code #1924}): zeichnet jeden Screen in jeder Auflösung in ein Offscreen-Ziel und
 * vergleicht per SSIM mit {@code <name>-<breite>x<höhe>.png} ({@link ImageRegressionHarness}, Schwelle 0,995). Bei
 * Abweichung entstehen Ist-Bild und Diff-Heatmap. Gezeichnet wird mit der Uhr bei 0 und der eingebauten
 * Ersatzschrift, damit das Bild nicht vom Rechner abhängt. Verlangt einen aktuellen GL-Kontext (ohne Grafikkarte
 * genügt Mesa unter Xvfb).
 */
public final class UiGoldenImageDiffRunner {

    /**
     * Auflösung eines Durchlaufs.
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     */
    public record Resolution(int width, int height) {
    }

    private final ImageRegressionHarness harness;

    /**
     * Erzeugt den Runner.
     *
     * @param goldenDir     Verzeichnis der Referenz-PNGs
     * @param outputDir     Verzeichnis für Ist-Bilder und Heatmaps
     * @param updateGoldens {@code true}: Referenzen neu schreiben
     */
    public UiGoldenImageDiffRunner(Path goldenDir, Path outputDir, boolean updateGoldens) {
        // Das Gerät nutzt nur die Szenen-Aufnahme des Harness; hier kommen die Bilder aus der UI-Pipeline.
        this.harness = new ImageRegressionHarness(new Gl33RenderDevice(), goldenDir, outputDir, updateGoldens,
                ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD);
    }

    /**
     * Zeichnet und vergleicht alle Kombinationen.
     *
     * @param screens     Screens; ihr Name ist der Dateiname
     * @param resolutions Auflösungen
     * @return ein Ergebnis je Screen und Auflösung
     * @throws IOException wenn eine Referenz fehlt oder Dateien nicht lesbar oder schreibbar sind
     */
    public List<ImageRegressionHarness.Comparison> run(List<Screen> screens, List<Resolution> resolutions)
            throws IOException {
        Objects.requireNonNull(screens, "screens");
        Objects.requireNonNull(resolutions, "resolutions");
        List<ImageRegressionHarness.Comparison> results = new ArrayList<>();
        try (FontManager fonts = new FontManager()) {
            for (Resolution r : resolutions) {
                RenderPipeline2D pipeline = new RenderPipeline2D();
                pipeline.init(r.width(), r.height());
                try {
                    for (Screen screen : screens) {
                        screen.layout(r.width(), r.height());
                        pipeline.beginFrame(r.width(), r.height());
                        screen.render(pipeline, fonts, null, 0.0);
                        results.add(harness.compare(screen.getName() + "-" + r.width() + "x" + r.height(),
                                new PngImageCodec.Image(r.width(), r.height(),
                                        pipeline.getOffscreenFramebuffer().readPixelsRgba())));
                    }
                } finally {
                    pipeline.dispose();
                }
            }
        }
        return results;
    }
}
