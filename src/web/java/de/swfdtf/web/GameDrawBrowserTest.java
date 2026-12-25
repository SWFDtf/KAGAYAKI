package de.swfdtf.web;

import com.microsoft.playwright.Page;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.build.WebBuild;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code @Draw}, verbrauchte Eingaben und 2D-{@code @OnClick} in den drei Engines. Screenshots nach
 * {@code build/web-shots/draw-*.png}.
 */
class GameDrawBrowserTest {

    private static final String SCRIPT = """
            @Java import {Hud}

            image wappen = "assets/images/wappen.png"
            image tuer = "assets/images/wappen.png"

            screen persistent_hud():
                draw "brett" xpos=1200 ypos=150 xsize=500 ysize=400

            label start:
                show tuer at center
                "eins"
                "zwei"
            """;

    private static final String FAKE_PAD = """
            window.fakePad = { connected: true, id: 'Xbox (Vendor: 045e)', mapping: 'standard', axes: [0, 0, 0, 0],
              buttons: Array.from({ length: 17 }, () => ({ pressed: false })) };
            navigator.getGamepads = () => [window.fakePad];""";

    // Logische Buehnenpunkte in Fensterpunkte.
    private static void click(Page page, double x, double y) {
        double scale = Math.min(1280 / 1920.0, 720 / 1080.0);
        page.mouse().click(x * scale, y * scale);
        page.waitForTimeout(200);
    }

    private static String line(Page page) {
        page.waitForTimeout(150);
        return page.innerText("#app p");
    }

    private static Object data(Page page, String name) {
        return page.getAttribute("body", "data-" + name);
    }

    @Test
    void drawsAndConsumesInput() throws IOException {
        Path root = WebPages.workDir("gamedraw").toAbsolutePath();
        Path source = Files.createDirectories(root.resolve("source"));
        Files.createDirectories(source.resolve("assets/images"));
        byte[] rgba = new byte[64 * 64 * 4];
        for (int i = 0; i < 64 * 64; i++) {
            rgba[i * 4] = (byte) (i % 64 < 32 ? 255 : 0);
            rgba[i * 4 + 2] = (byte) (i / 64 < 32 ? 255 : 0);
            rgba[i * 4 + 3] = (byte) 255;
        }
        TextureManager.writePng(source.resolve("assets/images/wappen.png"), 64, 64, rgba);
        Files.writeString(source.resolve("main.vjava"), SCRIPT);
        Files.writeString(source.resolve("project.vjava.json"), "{\"title\":\"Zeichnen\",\"entryLabel\":\"start\"}");
        WebBuild.main(new String[] {root.toString(), source.toString(), "wasm"});
        Path out = root.resolve("demo-vn");
        TeaVmWebBuilder.build(GameDrawTestPage.class, out, "demo-vn");
        Path shots = Files.createDirectories(WebPages.workDir("../web-shots").toAbsolutePath().normalize());
        try (WebTestServer server = new WebTestServer(out)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.setViewportSize(1280, 720);
                page.addInitScript(FAKE_PAD);
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForSelector("#app button");
                page.waitForSelector("canvas[data-draw=brett]");
                page.waitForTimeout(500);
                assertEquals("eins", line(page), engine);
                page.screenshot(new Page.ScreenshotOptions().setPath(shots.resolve("draw-" + engine + ".png")));

                page.keyboard().press("Space");
                assertEquals("1", data(page, "confirms"), engine);
                page.focus("#app button");
                page.keyboard().press("Enter");
                assertEquals("2", data(page, "confirms"), engine);
                page.evaluate("async () => { window.fakePad.buttons[0].pressed = true;"
                        + " await new Promise(done => setTimeout(done, 200));"
                        + " window.fakePad.buttons[0].pressed = false; }");
                page.waitForTimeout(200);
                assertEquals("3", data(page, "confirms"), engine);
                assertEquals("eins", line(page), engine + ": genommene Tasten blaettern nicht");

                click(page, 100, 70);
                assertEquals("1", data(page, "clicks"), engine);
                click(page, 1250, 210);
                assertEquals("50,60", data(page, "local"), engine);
                page.waitForSelector("[data-tag=tuer]", new Page.WaitForSelectorOptions()
                        .setState(com.microsoft.playwright.options.WaitForSelectorState.ATTACHED));
                double[] door = box(page);
                page.mouse().click(door[0], door[1]);
                page.waitForTimeout(200);
                assertEquals("1", data(page, "doors"), engine);
                assertEquals("eins", line(page), engine);

                page.keyboard().press("Space");
                assertEquals("zwei", line(page), engine + ": danach wieder der Dialog");
            });
        }
    }

    // Unterer Rand: darueber liegt der Weiter-Knopf.
    private static double[] box(Page page) {
        var bounds = page.locator("[data-tag=tuer]").boundingBox();
        return new double[] {bounds.x + bounds.width / 2, bounds.y + bounds.height - 4};
    }
}
