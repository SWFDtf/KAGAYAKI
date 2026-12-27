package de.swfdtf.gpu;

import de.swfdtf.tools.ImageRegressionHarness.Comparison;
import de.swfdtf.tools.UiGoldenImageDiffRunner;
import de.swfdtf.tools.UiGoldenImageDiffRunner.Resolution;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.VBox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #1924}: UI-Screen gegen die eingecheckten Referenzbilder (CI-Task {@code uiGoldenTest}). Neu erzeugen mit
 * {@code KAGAYAKI_UPDATE_GOLDENS=true}.
 */
class UiGoldenImageDiffGpuTest {

    private static final Path GOLDENS = Path.of("src/gpuTest/resources/golden/ui");
    private static final Path REPORT = Path.of("build/reports/ui-golden");
    private static final List<Resolution> RESOLUTIONS = List.of(new Resolution(640, 360), new Resolution(320, 480));

    private static Screen screen(String buttonColor) {
        VBox box = new VBox();
        box.setBackgroundColorHex("#1b1e2b");
        box.addChild(new TextWidget("Kagayaki 0123"));
        TextButton button = new TextButton("Start", () -> { });
        button.setBackgroundColorHex(buttonColor);
        box.addChild(button);
        return new Screen("golden-menu").setRoot(box);
    }

    @Test
    void matchesReferencesAndReportsDeviationWithHeatmap(@TempDir Path out) throws IOException {
        boolean update = Boolean.parseBoolean(System.getenv("KAGAYAKI_UPDATE_GOLDENS"));
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            List<Comparison> same = new UiGoldenImageDiffRunner(GOLDENS, REPORT, update)
                    .run(List.of(screen("#3355aa")), RESOLUTIONS);
            for (Comparison c : same) {
                assertTrue(c.passed(), c.scene() + " SSIM " + c.ssim() + ", siehe " + c.heatmapFile());
            }
            if (update) {
                return;
            }
            List<Comparison> changed = new UiGoldenImageDiffRunner(GOLDENS, out, false)
                    .run(List.of(screen("#aa5533")), RESOLUTIONS);
            for (Comparison c : changed) {
                assertFalse(c.passed(), c.scene() + " SSIM " + c.ssim());
                assertTrue(Files.size(c.heatmapFile()) > 0 && Files.size(c.actualFile()) > 0);
            }
            gl.assertNoGlError();
        }
    }
}
