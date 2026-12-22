package de.swfdtf.web.render;

import com.microsoft.playwright.Page;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5436}: Der unveränderte {@code RenderDeviceParityTest} wird samt Referenzszene nach WebAssembly
 * übersetzt und läuft im Browser; {@code WebGl2RenderDevice} ist dort die GPU-Fassung. Dazu Messwerte, Fülleregel,
 * Determinismus und Kontextverlust auf dem echten Gerät.
 */
class WebGlParityBrowserTest {

    private static final String PARITY_TEST = "src/test/java/de/swfdtf/core/RenderDeviceParityTest.java";

    private static final String MAIN = """
            package de.swfdtf.core;

            import org.teavm.jso.JSBody;

            public final class WebParityMain {
                private static final StringBuilder OUT = new StringBuilder();

                private interface Check {
                    void run() throws Exception;
                }

                public static void main(String[] args) throws Exception {
                    RenderDeviceParityTest test = new RenderDeviceParityTest();
                    check("gl33Gles3", test::referenceSceneMatchesOnGl33AndGles3WithinOnePercent);
                    check("webgl2", test::referenceSceneMatchesOnWebGl2WithinOnePercent);
                    check("deterministic", test::renderingIsDeterministicPerBackend);
                    check("limits", test::backendsExposeTheirDialectAndFormatLimits);
                    check("hdr", test::floatTargetKeepsHdrValuesAboveOne);
                    check("edges", test::sharedEdgesAreRasterizedExactlyOnce);
                    check("webglExtras", WebParityMain::webglExtras);
                    check("contextLoss", WebParityMain::contextLoss);
                    publish(OUT.toString());
                }

                private static void check(String name, Check check) {
                    try {
                        check.run();
                        line(name, "ok");
                    } catch (Throwable ex) {
                        line(name, ex.toString().replace('\\n', ' '));
                    }
                }

                private static void line(String key, String value) {
                    OUT.append(key).append('=').append(value).append('\\n');
                }

                private static void webglExtras() {
                    RenderDevice web = new WebGl2RenderDevice();
                    byte[] reference = RenderDeviceParityTest.render(new Gl33RenderDevice());
                    byte[] first = RenderDeviceParityTest.render(web);
                    int deviating = 0;
                    long sum = 0;
                    for (int p = 0; p < first.length; p += 4) {
                        int max = 0;
                        for (int c = 0; c < 4; c++) {
                            int diff = Math.abs((reference[p + c] & 0xFF) - (first[p + c] & 0xFF));
                            max = Math.max(max, diff);
                            sum += diff;
                        }
                        deviating += max > 1 ? 1 : 0;
                    }
                    line("deviatingPercent", String.valueOf(deviating * 400.0 / first.length));
                    line("meanErrorPercent", String.valueOf(sum * 100.0 / (first.length * 255.0)));
                    line("webglDeterministic", String.valueOf(
                            java.util.Arrays.equals(first, RenderDeviceParityTest.render(web))));
                    RenderTarget target = web.createRenderTarget(16, 16, RenderTargetFormat.RGBA8);
                    web.submit(new RenderCommandBuffer().clear(0, 0, 0, 0).blend(RenderBlendMode.ADDITIVE)
                            .drawTriangles(RenderDeviceParityTest.quad(-1, -1, 1, 1, .25f, .25f, .25f, .25f)), target);
                    int wrong = 0;
                    for (byte value : target.toRgba8()) {
                        wrong += (value & 0xFF) == 64 ? 0 : 1;
                    }
                    line("webglEdgeErrors", String.valueOf(wrong));
                }

                private static void contextLoss() throws InterruptedException {
                    RenderDevice web = new WebGl2RenderDevice();
                    byte[] before = RenderDeviceParityTest.render(web);
                    lose();
                    Thread.sleep(200);
                    try {
                        RenderDeviceParityTest.render(web);
                        line("whileLost", "gezeichnet");
                    } catch (IllegalStateException ex) {
                        line("whileLost", "abgelehnt");
                    }
                    restore();
                    Thread.sleep(500);
                    line("restoredEqual",
                            String.valueOf(java.util.Arrays.equals(before, RenderDeviceParityTest.render(web))));
                }

                @JSBody(script = "window.loser = window.kagayakiGlCanvas.getContext('webgl2')"
                        + ".getExtension('WEBGL_lose_context'); window.loser.loseContext();")
                private static native void lose();

                @JSBody(script = "window.loser.restoreContext();")
                private static native void restore();

                @JSBody(params = "text", script = "const gl = window.kagayakiGlCanvas.getContext('webgl2');"
                        + "const info = gl.getExtension('WEBGL_debug_renderer_info');"
                        + "document.body.dataset.renderer = gl.getParameter(info ? info.UNMASKED_RENDERER_WEBGL"
                        + " : gl.RENDERER); document.body.dataset.result = text;")
                private static native void publish(String text);
            }
            """;

    @Test
    void renderDeviceParityTestPassesOnRealWebGl2() throws IOException {
        Path work = WebPages.workDir("webgl-parity-work");
        Path classes = Files.createDirectories(work.resolve("classes"));
        Path source = Files.writeString(work.resolve("WebParityMain.java"), MAIN, StandardCharsets.UTF_8);
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-d", classes.toString(),
                "-cp", System.getProperty("java.class.path"), source.toString(), PARITY_TEST));
        Path dir = WebPages.workDir("webgl-parity");
        try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()},
                getClass().getClassLoader())) {
            TeaVmWebBuilder.build("de.swfdtf.core.WebParityMain", loader, dir, "app");
        }
        WebPages.writeIndex(dir, "app", "WebGL2-Parität");
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(dir)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                page.waitForFunction("() => document.body.dataset.result || document.body.dataset.error",
                        null, new Page.WaitForFunctionOptions().setTimeout(120_000));
                assertEquals(null, page.getAttribute("body", "data-error"), engine);
                String result = page.getAttribute("body", "data-result");
                System.out.println("WEB #5436 " + engine + " (" + page.getAttribute("body", "data-renderer") + "): "
                        + result.replace('\n', ' '));
                for (String expected : List.of("gl33Gles3=ok", "webgl2=ok", "deterministic=ok", "limits=ok",
                        "hdr=ok", "edges=ok", "webglExtras=ok", "contextLoss=ok", "webglDeterministic=true",
                        "webglEdgeErrors=0", "whileLost=abgelehnt", "restoredEqual=true")) {
                    assertTrue(result.lines().anyMatch(expected::equals), engine + ": " + expected + "\n" + result);
                }
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }
}
