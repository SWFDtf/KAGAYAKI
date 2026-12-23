package de.swfdtf.web.gpu;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import de.swfdtf.tools.WebPreviewServer;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.WebPages;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5514}: Die Referenzszene des {@code RenderDeviceParityTest} besteht auf WebGPU den
 * Paritätstest (weniger als 1 % Pixel mit Abweichung über 1 und mittlerer Fehler unter 1 % gegen GL 3.3).
 * Gemessen wird in Playwright-Chromium (nicht Google Chrome) und WebKit; Firefox liefert headless keinen Adapter.
 */
class WebGpuParityBrowserTest {

    private static final String MAIN = """
            package de.swfdtf.core;

            import de.swfdtf.web.gpu.WebGpuRenderDevice;
            import org.teavm.jso.JSBody;

            public final class WebGpuParityMain {
                private static final StringBuilder OUT = new StringBuilder();

                public static void main(String[] args) {
                    try {
                        run();
                    } catch (Throwable ex) {
                        OUT.append("error=").append(ex.toString().replace('\\n', ' ')).append('\\n');
                    }
                    publish(OUT.toString());
                }

                private static void run() {
                    WebGpuRenderDevice gpu = new WebGpuRenderDevice();
                    line("adapter", gpu.adapterDescription());
                    line("maxTexture", String.valueOf(gpu.maxTextureSize()));
                    byte[] reference = RenderDeviceParityTest.render(new Gl33RenderDevice());
                    byte[] first = RenderDeviceParityTest.render(gpu);
                    int deviating = 0;
                    long sum = 0;
                    int worst = 0;
                    for (int p = 0; p < first.length; p += 4) {
                        int max = 0;
                        for (int c = 0; c < 4; c++) {
                            int diff = Math.abs((reference[p + c] & 0xFF) - (first[p + c] & 0xFF));
                            max = Math.max(max, diff);
                            sum += diff;
                        }
                        deviating += max > 1 ? 1 : 0;
                        worst = Math.max(worst, max);
                    }
                    line("deviatingPercent", String.valueOf(deviating * 400.0 / first.length));
                    line("meanErrorPercent", String.valueOf(sum * 100.0 / (first.length * 255.0)));
                    line("maxDiff", String.valueOf(worst));
                    line("deterministic", String.valueOf(
                            java.util.Arrays.equals(first, RenderDeviceParityTest.render(gpu))));
                    RenderTarget target = gpu.createRenderTarget(16, 16, RenderTargetFormat.RGBA8);
                    gpu.submit(new RenderCommandBuffer().clear(0, 0, 0, 0).blend(RenderBlendMode.ADDITIVE)
                            .drawTriangles(RenderDeviceParityTest.quad(-1, -1, 1, 1, .25f, .25f, .25f, .25f)), target);
                    int wrong = 0;
                    for (byte value : target.toRgba8()) {
                        wrong += (value & 0xFF) == 64 ? 0 : 1;
                    }
                    line("edgeErrors", String.valueOf(wrong));
                }

                private static void line(String key, String value) {
                    OUT.append(key).append('=').append(value).append('\\n');
                }

                @JSBody(params = "text", script = "document.body.dataset.result = text;")
                private static native void publish(String text);
            }
            """;

    @Test
    void referenceScenePassesParityOnWebGpu() throws IOException {
        Path work = WebPages.workDir("webgpu-parity-work");
        Path classes = Files.createDirectories(work.resolve("classes"));
        Path source = Files.writeString(work.resolve("WebGpuParityMain.java"), MAIN, StandardCharsets.UTF_8);
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-d", classes.toString(),
                "-cp", System.getProperty("java.class.path"), source.toString(),
                "src/test/java/de/swfdtf/core/RenderDeviceParityTest.java"));
        Path dir = WebPages.workDir("webgpu-parity");
        try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()},
                getClass().getClassLoader())) {
            TeaVmWebBuilder.build("de.swfdtf.core.WebGpuParityMain", loader, dir, "app");
        }
        WebPages.writeIndex(dir, "app", "WebGPU-Parität");
        try (WebPreviewServer server = WebPreviewServer.start(dir, 0); Playwright playwright = Playwright.create()) {
            String url = "http://127.0.0.1:" + server.port() + "/index.html";
            // Ohne diese Schalter hat das headless Chromium keinen GPU-Adapter.
            check("chromium", playwright.chromium(), new BrowserType.LaunchOptions().setChannel("chromium")
                    .setArgs(List.of("--enable-unsafe-webgpu")), url);
            check("webkit", playwright.webkit(), new BrowserType.LaunchOptions(), url);
        }
    }

    private static void check(String engine, BrowserType type, BrowserType.LaunchOptions options, String url) {
        try (Browser browser = type.launch(options)) {
            Page page = browser.newPage();
            List<String> errors = new ArrayList<>();
            page.onPageError(errors::add);
            page.onConsoleMessage(message -> System.out.println("[" + engine + "] " + message.text()));
            page.navigate(url);
            page.waitForFunction("() => document.body.dataset.result || document.body.dataset.error",
                    null, new Page.WaitForFunctionOptions().setTimeout(120_000));
            assertEquals(null, page.getAttribute("body", "data-error"), engine);
            String result = page.getAttribute("body", "data-result");
            System.out.println("WEB #5514 " + engine + " " + browser.version() + ": " + result.replace('\n', ' '));
            assertEquals(List.of(), errors, engine);
            assertTrue(value(result, "error") == null, engine + ": " + result);
            assertNotNull(value(result, "deviatingPercent"), engine + ": " + result);
            assertTrue(Double.parseDouble(value(result, "deviatingPercent")) < 1.0, engine + ": " + result);
            assertTrue(Double.parseDouble(value(result, "meanErrorPercent")) < 1.0, engine + ": " + result);
            assertEquals("true", value(result, "deterministic"), engine);
            assertEquals("0", value(result, "edgeErrors"), engine);
        }
    }

    private static String value(String result, String key) {
        return result.lines().filter(line -> line.startsWith(key + "=")).map(line -> line.substring(key.length() + 1))
                .findFirst().orElse(null);
    }
}
