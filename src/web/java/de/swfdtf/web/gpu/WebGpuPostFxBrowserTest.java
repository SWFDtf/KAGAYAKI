package de.swfdtf.web.gpu;

import com.microsoft.playwright.Page;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1611}: Exportierter WebGPU-Build gegen Desktop-OpenGL, höchstens ±2 LSB je Kanal. */
class WebGpuPostFxBrowserTest {

    private static final int WIDTH = 320;
    private static final int HEIGHT = 180;
    private static final String GRAPH = """
            pass blur_scene in=scene out=soft
            pass combine_bloom in=scene,soft out=bloom
            pass tonemap out=mapped
            pass vignette out=framed
            pass grayscale_side in=scene out=gray
            pass invert_side in=gray out=negative
            pass combine_final in=framed,negative out=result
            present result
            """;

    // Verläufe plus Rauschen, damit Unschärfe und Orientierungsfehler sichtbar werden.
    private static byte[] scene() {
        byte[] data = new byte[WIDTH * HEIGHT * 4];
        Random random = new Random(1611);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int i = (y * WIDTH + x) * 4;
                data[i] = (byte) (x * 255 / WIDTH);
                data[i + 1] = (byte) (y * 255 / HEIGHT);
                data[i + 2] = (byte) random.nextInt(256);
                data[i + 3] = (byte) 255;
            }
        }
        return data;
    }

    @Test
    void exportedBuildMatchesDesktopOpenGlWithinTwoLsb() throws IOException, InterruptedException {
        Path dir = WebPages.workDir("webgpu-postfx");
        WebGpuRenderBackend.export(WebGpuRenderBackend.compile(GRAPH, WIDTH, HEIGHT), scene(), dir);
        List<String> command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString()));
        if (System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("mac")) {
            command.add("-XstartOnFirstThread");
        }
        command.addAll(List.of("-cp", System.getProperty("java.class.path"), GlPostFxReference.class.getName(),
                dir.toString()));
        assertEquals(0, new ProcessBuilder(command).inheritIO().start().waitFor(), "Desktop-GL-Referenz");
        byte[] reference = Files.readAllBytes(dir.resolve("reference.bin"));
        try (WebTestServer server = new WebTestServer(dir)) {
            WebGpuSupport.forEachWebGpuEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                page.waitForFunction("() => document.body.dataset.result || document.body.dataset.error",
                        null, new Page.WaitForFunctionOptions().setTimeout(60_000));
                assertEquals(null, page.getAttribute("body", "data-error"), engine);
                byte[] actual = Base64.getDecoder().decode(page.getAttribute("body", "data-result"));
                int max = 0;
                int differing = 0;
                for (int i = 0; i < reference.length; i++) {
                    int diff = Math.abs((reference[i] & 0xFF) - (actual[i] & 0xFF));
                    max = Math.max(max, diff);
                    differing += diff > 0 ? 1 : 0;
                }
                System.out.println("[#1611 " + engine + "] max. Abweichung " + max + " LSB, abweichende Kanäle "
                        + differing + "/" + reference.length);
                assertTrue(max <= 2, engine + ": " + max + " LSB");
            });
        }
    }
}
