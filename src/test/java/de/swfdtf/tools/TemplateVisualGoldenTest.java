package de.swfdtf.tools;

import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.tools.ProjectTemplateGenerator.TemplateType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Vorlagen-Regressionstest mit goldenen Screenshots ({@code #3050}): Startscreen und erste Gameplay-Szene jedes
 * offiziellen Genre-Templates werden offscreen gerendert ({@link TemplateFrameRenderer}) und per SSIM gegen die
 * Referenz-PNGs unter {@code src/test/resources/golden/templates} verglichen (Schwelle 0,995, Software-Renderer, läuft
 * unverändert auf CI). Neue Referenzen: Umgebungsvariable {@code KAGAYAKI_UPDATE_GOLDENS=1} oder
 * {@code -Dkagayaki.updateGoldens=true} im Test-JVM, anschließend Diff prüfen und freigeben.
 */
class TemplateVisualGoldenTest {

    private static final Path GOLDENS = Path.of("src/test/resources/golden/templates");
    private static final double THRESHOLD = 0.995;

    private static boolean updateGoldens() {
        return Boolean.getBoolean("kagayaki.updateGoldens") || "1".equals(System.getenv("KAGAYAKI_UPDATE_GOLDENS"));
    }

    private static String name(TemplateType type, String scene) {
        return type.name().toLowerCase(Locale.ROOT).replace('_', '-') + "-" + scene;
    }

    private ImageRegressionHarness harness(Path out) {
        return new ImageRegressionHarness(new Gl33RenderDevice(), GOLDENS, out, updateGoldens(), THRESHOLD);
    }

    private static Path materialize(Path dir, TemplateType type) throws IOException {
        Path root = OfficialTemplateCatalog.materialize(type, dir.resolve(type.name()));
        // Die Goldens duerfen nicht mit jeder neuen Engine-Version brechen: Banner fuer das Bild festschreiben.
        try (Stream<Path> files = Files.walk(root)) {
            for (Path script : files.filter(f -> f.toString().endsWith(".vjava")).toList()) {
                Files.writeString(script, Files.readString(script).replace("[engine.version]", "1.0.0"));
            }
        }
        return root;
    }

    private static int distinctColors(PngImageCodec.Image image) {
        Set<Integer> colors = new HashSet<>();
        byte[] rgba = image.rgba();
        for (int i = 0; i < rgba.length; i += 4) {
            colors.add((rgba[i] & 0xFF) << 16 | (rgba[i + 1] & 0xFF) << 8 | rgba[i + 2] & 0xFF);
        }
        return colors.size();
    }

    @Test
    void startScreenAndFirstSceneOfEveryTemplateMatchTheGoldens(@TempDir Path dir, @TempDir Path out)
            throws IOException {
        ImageRegressionHarness harness = harness(out);
        for (TemplateType type : TemplateType.values()) {
            TemplateFrameRenderer.Frames frames = TemplateFrameRenderer.render(materialize(dir, type));
            for (var entry : java.util.Map.of("start", frames.startScreen(), "gameplay", frames.gameplayScene())
                    .entrySet()) {
                String name = name(type, entry.getKey());
                if (!updateGoldens()) {
                    assertTrue(Files.isRegularFile(GOLDENS.resolve(name + ".png")), "Golden fehlt: " + name);
                }
                ImageRegressionHarness.Comparison result = harness.compare(name, entry.getValue());
                assertTrue(result.passed(), name + ": SSIM " + result.ssim() + " < " + THRESHOLD + " (Ist-Bild und "
                        + "Heatmap: " + result.actualFile() + ", " + result.heatmapFile() + ")");
                assertEquals(TemplateFrameRenderer.WIDTH, entry.getValue().width());
                assertEquals(TemplateFrameRenderer.HEIGHT, entry.getValue().height());
            }
        }
    }

    @Test
    void framesAreDeterministicAndShowRealContent(@TempDir Path dir) throws IOException {
        for (TemplateType type : TemplateType.values()) {
            Path project = materialize(dir, type);
            TemplateFrameRenderer.Frames first = TemplateFrameRenderer.render(project);
            TemplateFrameRenderer.Frames second = TemplateFrameRenderer.render(project);
            assertArrayEquals(first.startScreen().rgba(), second.startScreen().rgba(), type + " Startscreen");
            assertArrayEquals(first.gameplayScene().rgba(), second.gameplayScene().rgba(), type + " Gameplay");
            assertTrue(distinctColors(first.startScreen()) >= 3, type + ": Startscreen ist leer");
            assertTrue(distinctColors(first.gameplayScene()) >= 6, type + ": Gameplay-Szene ist leer");
        }
    }

    @Test
    void fullDemoUsesItsOwnMainMenuAndOthersTheBuiltInOne(@TempDir Path dir) throws IOException {
        assertEquals("template_main_menu",
                TemplateFrameRenderer.render(materialize(dir, TemplateType.FULL_DEMO)).startSource());
        assertEquals("builtin_main_menu",
                TemplateFrameRenderer.render(materialize(dir, TemplateType.MINIMAL)).startSource());
    }

    @Test
    void unapprovedPixelDeviationFailsTheGate(@TempDir Path dir, @TempDir Path out) throws IOException {
        Path project = materialize(dir, TemplateType.MINIMAL);
        ImageRegressionHarness harness = new ImageRegressionHarness(new Gl33RenderDevice(), GOLDENS, out, false,
                THRESHOLD);
        TemplateFrameRenderer.Frames approved = TemplateFrameRenderer.render(project);
        assertTrue(harness.compare(name(TemplateType.MINIMAL, "gameplay"), approved.gameplayScene()).passed());

        // Visuelle Regression: ein anderer Hintergrund (Farben der Hintergrunddatei invertiert).
        Path background = project.resolve("assets/images/bg/bg_akademie_nacht.png");
        PngImageCodec.Image original = PngImageCodec.decode(Files.readAllBytes(background));
        byte[] inverted = original.rgba().clone();
        for (int i = 0; i < inverted.length; i += 4) {
            inverted[i] = (byte) (255 - (inverted[i] & 0xFF));
            inverted[i + 1] = (byte) (255 - (inverted[i + 1] & 0xFF));
            inverted[i + 2] = (byte) (255 - (inverted[i + 2] & 0xFF));
        }
        Files.write(background, PngImageCodec.encode(new PngImageCodec.Image(original.width(), original.height(),
                inverted)));
        ImageRegressionHarness.Comparison changed = harness.compare(name(TemplateType.MINIMAL, "gameplay"),
                TemplateFrameRenderer.render(project).gameplayScene());
        assertFalse(changed.passed(), "SSIM " + changed.ssim());
        assertTrue(changed.ssim() < THRESHOLD);
        assertTrue(Files.isRegularFile(changed.heatmapFile()), "Diff-Heatmap wird geschrieben");
    }

    @Test
    void changedDialogTextIsNoLongerIdenticalToTheApprovedFrame(@TempDir Path dir) throws IOException {
        Path project = materialize(dir, TemplateType.MINIMAL);
        PngImageCodec.Image approved = TemplateFrameRenderer.render(project).gameplayScene();
        Path script = project.resolve("main.vjava");
        Files.writeString(script, Files.readString(script, StandardCharsets.UTF_8)
                .replace("Minimal-Projekt bereit.", "Voellig anderer Text im Dialog."), StandardCharsets.UTF_8);
        PngImageCodec.Image changed = TemplateFrameRenderer.render(project).gameplayScene();
        double ssim = ImageRegressionHarness.ssim(approved, changed);
        System.out.println("SSIM nach Textänderung im Dialog: " + ssim);
        assertTrue(ssim < 1.0, "Textänderung muss das Bild verändern");
    }
}
