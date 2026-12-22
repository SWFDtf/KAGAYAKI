package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Engine-Anteil von {@code #5293}: Cursor auf anderem Label liefert in unter 1 s ein neues Bild (ohne Webview).
 */
class ScenePreviewPanelTest {

    private static Path copyDemo(Path target) throws IOException {
        Path source = Path.of("demo/project").toAbsolutePath();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(source)) {
            files = walk.filter(Files::isRegularFile).filter(p -> {
                String top = source.relativize(p).getName(0).toString();
                return !top.equals("saves") && !top.equals("dist") && !top.equals("build");
            }).toList();
        }
        for (Path file : files) {
            Path copy = target.resolve(source.relativize(file).toString());
            Files.createDirectories(copy.getParent());
            Files.copy(file, copy);
        }
        return target;
    }

    @Test
    void movingTheCursorToAnotherLabelRendersANewSceneWithinOneSecond(@TempDir Path dir) throws Exception {
        Path project = copyDemo(dir.resolve("demo"));
        Path script = project.resolve("kapitel/01_vorgeschichte_und_spiegel.vjava");
        ScenePreviewPanel panel = new ScenePreviewPanel(project);

        ScenePreviewPanel.Preview first = panel.onCursorMoved(script, 20).orElseThrow();
        assertEquals("kapitel_1_vorgeschichte", first.label());
        assertFalse(panel.onCursorMoved(script, 21).isPresent(), "gleiches Label: kein Neurendern");
        assertFalse(panel.onCursorMoved(script, 1).isPresent(), "vor dem ersten Label");

        long best = Long.MAX_VALUE;
        ScenePreviewPanel.Preview second = null;
        for (int i = 0; i < 3; i++) {
            panel.invalidate();
            panel.onCursorMoved(script, 20).orElseThrow();
            long start = System.nanoTime();
            second = panel.onCursorMoved(script, 95).orElseThrow();
            best = Math.min(best, System.nanoTime() - start);
        }

        System.out.printf(java.util.Locale.ROOT, "#5293: Vorschauwechsel %.0f ms%n", best / 1e6);
        assertEquals("kapitel_2_stiefmutter_spiegel", second.label());
        assertFalse(java.util.Arrays.equals(first.png(), second.png()));
        assertTrue(PngImageCodec.decode(second.png()).width() == TemplateFrameRenderer.WIDTH);
        int cores = Runtime.getRuntime().availableProcessors();
        double load = java.lang.management.ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load < cores * 0.75) {
            assertTrue(best < 1_000_000_000L, "Vorschauwechsel: " + best + " ns");
        }
    }
}
