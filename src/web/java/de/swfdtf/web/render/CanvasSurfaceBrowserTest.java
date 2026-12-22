package de.swfdtf.web.render;

import com.google.gson.JsonObject;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.CDPSession;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.ScreenshotScale;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5464}: Zoom 200 % wird wie im Browser nachgebildet (halbe CSS-Größe, doppeltes
 * {@code devicePixelRatio}); gemessen werden Puffergröße und der Bildschirmabzug in Gerätepixeln.
 */
class CanvasSurfaceBrowserTest {

    // Vermisst den Bildschirmabzug im Browser (ohne java.awt).
    private static final String MEASURE = """
            async png => {
              const image = new Image();
              image.src = 'data:image/png;base64,' + png;
              await image.decode();
              const c = document.createElement('canvas');
              c.width = image.width; c.height = image.height;
              const g = c.getContext('2d');
              g.drawImage(image, 0, 0);
              const data = g.getImageData(0, 0, c.width, c.height).data;
              const lum = (x, y) => data[(y * c.width + x) * 4];
              const boxW = Math.min(c.width, Math.floor(c.height * 16 / 9));
              const boxH = Math.min(c.height, Math.floor(c.width * 9 / 16));
              const x0 = Math.floor((c.width - boxW) / 2);
              const bottom = c.height - Math.floor((c.height - boxH) / 2);
              let minX = c.width, maxX = -1, minY = c.height, maxY = -1, gray = 0;
              for (let y = 0; y < c.height; y++) {
                for (let x = 0; x < c.width; x++) {
                  const v = lum(x, y);
                  if (v > 8 && v < 247) { gray++; }
                  if (v >= 247 && x > x0 + 100) {
                    minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y); maxY = Math.max(maxY, y);
                  }
                }
              }
              let stripes = 0;
              const row = bottom - 16;
              for (let i = 0; i < 32; i++) {
                if (lum(x0 + 8 + 2 * i, row) >= 247 && lum(x0 + 9 + 2 * i, row) <= 8) { stripes++; }
              }
              return [c.width, c.height, maxX - minX + 1, maxY - minY + 1, gray, stripes].join(',');
            }""";

    @Test
    void zoom200PercentStaysSharpAndUndistorted() throws IOException {
        Path dir = WebPages.workDir("canvas-dpr");
        TeaVmWebBuilder.build(CanvasTestPage.class, dir, "app");
        WebPages.writeIndex(dir, "app", "Canvas");
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(dir)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                Browser browser = page.context().browser();
                // 100 % und 200 % Zoom eines 1280x720-Fensters sowie ein gebrochener Faktor mit anderem Seitenformat.
                for (double[] zoom : new double[][] {{1280, 720, 1}, {640, 360, 2}, {500, 400, 1.5}}) {
                    try (BrowserContext context = browser.newContext(new Browser.NewContextOptions()
                            .setViewportSize((int) zoom[0], (int) zoom[1]).setDeviceScaleFactor(zoom[2]))) {
                        Page view = context.newPage();
                        view.navigate(server.url("index.html"));
                        check(engine + " " + zoom[0] + "x" + zoom[1] + "@" + zoom[2], view,
                                (int) Math.round(zoom[0] * zoom[2]), (int) Math.round(zoom[1] * zoom[2]));
                        view.setViewportSize((int) zoom[1], (int) zoom[0]);
                        check(engine + " gedreht @" + zoom[2], view,
                                (int) Math.round(zoom[1] * zoom[2]), (int) Math.round(zoom[0] * zoom[2]));
                    }
                }
                if ("chromium".equals(engine)) {
                    liveZoom(page, server);
                }
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    // Nur Chromium kann das DPR einer offenen Seite ändern (CDP): Wechsel 100 % -> 200 % ohne Neuladen.
    private static void liveZoom(Page page, WebTestServer server) {
        page.setViewportSize(1280, 720);
        page.navigate(server.url("index.html"));
        check("chromium live 100 %", page, 1280, 720);
        CDPSession session = page.context().newCDPSession(page);
        JsonObject metrics = new JsonObject();
        metrics.addProperty("width", 640);
        metrics.addProperty("height", 360);
        metrics.addProperty("deviceScaleFactor", 2);
        metrics.addProperty("mobile", false);
        session.send("Emulation.setDeviceMetricsOverride", metrics);
        check("chromium live 200 %", page, 1280, 720);
    }

    private static void check(String label, Page page, int width, int height) {
        page.waitForFunction("size => { const c = document.getElementById('stage');"
                + " return c && c.width === size.w && c.height === size.h; }", Map.of("w", width, "h", height));
        page.evaluate("() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(done)))");
        String png = Base64.getEncoder().encodeToString(
                page.screenshot(new Page.ScreenshotOptions().setScale(ScreenshotScale.DEVICE)));
        String[] m = ((String) page.evaluate(MEASURE, png)).split(",");
        System.out.println("WEB #5464 " + label + ": Puffer " + width + "x" + height + ", Abzug " + m[0] + "x" + m[1]
                + ", Quadrat " + m[2] + "x" + m[3] + " px, Grauwerte " + m[4] + ", 1-px-Streifen " + m[5] + "/32");
        assertEquals(width + "x" + height, m[0] + "x" + m[1], label);
        int side = Math.min(height, width * 9 / 16) / 2;
        assertEquals(side + "x" + side, m[2] + "x" + m[3], label);
        assertEquals("0", m[4], label + ": unscharfe Pixel");
        assertTrue("32".equals(m[5]), label + ": Streifen " + m[5]);
    }
}
