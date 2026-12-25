package de.swfdtf.web.stage3d;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.ScreenshotScale;
import com.microsoft.playwright.options.WaitForSelectorState;
import de.swfdtf.web.build.WebBuild;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code 3d-dem} mit Startmenue, HUD, Sprechblase, Karte und Spielstaenden ueber der 3D-Buehne. */
class Stage3DIntegrationBrowserTest {

    private static final Path SHOTS = Path.of("build/web-shots");

    @Test
    void menusAndScreensLieAboveTheStage() throws IOException {
        Path out = WebPages.workDir("stage3d-int");
        WebBuild.main(new String[] {out.toString(), "3d-dem", "wasm"});
        Files.createDirectories(SHOTS);
        try (WebTestServer server = new WebTestServer(out.resolve("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.setViewportSize(1280, 720);
                play(page, server, engine);
            });
            try (Playwright playwright = Playwright.create()) {
                for (BrowserType type : List.of(playwright.chromium(), playwright.webkit())) {
                    try (Browser browser = type.launch()) {
                        Page page = browser.newContext(new Browser.NewContextOptions().setViewportSize(390, 844)
                                .setHasTouch(true).setIsMobile(true)).newPage();
                        BrowserHarness.mute(page);
                        List<String> errors = new ArrayList<>();
                        page.onPageError(errors::add);
                        play(page, server, type.name() + "-phone");
                        assertEquals(List.of(), errors, type.name());
                    }
                }
            }
        }
    }

    private static void play(Page page, WebTestServer server, String name) {
        page.navigate(server.url("index.html"));
        page.waitForSelector("[data-overlay=start]");
        shot(page, name + "-1-start");
        BrowserHarness.newGame(page);
        page.waitForSelector("#app.kg-bubble button");
        page.waitForFunction("window.kagayakiStage3d && window.kagayakiStage3d.frames > 10");
        page.waitForSelector("[data-screen=welt_hud]");
        page.waitForTimeout(500);
        shot(page, name + "-2-bubble");
        assertOnTop(page, "#app button", name);
        page.click("#app button");
        page.waitForSelector("body[data-status=EXPLORING]");
        page.waitForSelector("body[data-stage=walk]");
        page.waitForTimeout(400);
        shot(page, name + "-3-hud");
        assertOnTop(page, "[data-screen=welt_hud] button", name);
        // 2D-Lauf-Eingaben bleiben bei 3D aus.
        assertEquals("false", page.getAttribute("body", "data-walk"), name);
        assertTrue(!page.isVisible("#kg-touch"), name + ": 2D-Joystick sichtbar");

        page.click("nav button:text-is('Speichern')");
        page.waitForSelector("body[data-saved]");

        page.click("[data-screen=welt_hud] button:has-text('Karte')");
        page.waitForSelector("[data-screen=welt_karte]");
        page.waitForSelector("body[data-stage=stage]");
        shot(page, name + "-4-map");
        assertOnTop(page, "[data-screen=welt_karte] button", name);
        page.keyboard().press("KeyM");
        page.waitForSelector("[data-screen=welt_karte]", new Page.WaitForSelectorOptions()
                .setState(WaitForSelectorState.DETACHED));
        page.waitForSelector("body[data-stage=walk]");
        // Nach der Karte: Leertaste darf keinen Knopf ausloesen, W bewegt die Figur.
        BufferedImage start = view(page);
        page.keyboard().press("Space");
        page.keyboard().down("KeyW");
        page.waitForTimeout(1500);
        page.keyboard().up("KeyW");
        page.waitForTimeout(1000);
        assertEquals(0, page.locator("[data-screen=welt_karte]").count(), name);
        BufferedImage walked = view(page);
        assertTrue(difference(start, walked) > 0.02, name + ": W bewegt nicht");
        page.evaluate("() => delete document.body.dataset.saved");
        page.click("nav button:text-is('Speichern')");
        page.waitForSelector("body[data-saved]");

        // Kaltstart: neu laden und im Startmenue fortsetzen.
        page.reload();
        page.click("[data-overlay=start] button:text-is('Fortsetzen'):not([disabled])");
        page.waitForSelector("body[data-loaded]");
        page.waitForSelector("body[data-stage=walk]");
        page.waitForSelector("[data-screen=welt_hud]");
        page.waitForFunction("window.kagayakiStage3d && window.kagayakiStage3d.frames > 10");
        page.waitForTimeout(800);
        BufferedImage now = view(page);
        double restored = difference(walked, now);
        // Toleranz fuer Kanten und Schattenkanten der nahen Figur; der Startpunkt laege weit darueber.
        assertTrue(restored < 0.05, name + ": Fortsetzen weicht ab: " + restored);
        assertTrue(difference(start, now) > 0.2, name + ": Fortsetzen steht wieder am Start");
        page.click("[aria-label='Schritt zurück']");
        page.waitForTimeout(500);
        assertTrue(difference(walked, view(page)) < 0.05, name + ": Rueckschritt springt vor das Laden");

        page.click("nav button:text-is('Menü')");
        page.waitForSelector("[data-overlay=pause]");
        page.waitForSelector("body[data-stage=stage]");
        shot(page, name + "-5-pause");
        assertOnTop(page, "[data-overlay=pause] button", name);
        page.click("[data-overlay=pause] button:text-is('Laden')");
        page.waitForSelector("[data-slot=quick]:not([disabled])");
        shot(page, name + "-6-slots");
        page.click("[data-slot=quick]");
        page.waitForSelector("body[data-loaded]");
        page.waitForSelector("body[data-stage=walk]");
        page.waitForSelector("[data-screen=welt_hud]");
        page.waitForTimeout(400);
        shot(page, name + "-7-loaded");
    }

    // Mittlerer Ausschnitt: nur die Buehne, ohne Leiste, HUD und Meldungen.
    private static BufferedImage view(Page page) {
        int width = page.viewportSize().width;
        int height = page.viewportSize().height;
        byte[] png = page.screenshot(new Page.ScreenshotOptions().setScale(ScreenshotScale.CSS)
                .setClip(width * 0.2, height * 0.45, width * 0.6, height * 0.25));
        try {
            return ImageIO.read(new ByteArrayInputStream(png));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Anteil deutlich abweichender Pixel.
    private static double difference(BufferedImage a, BufferedImage b) {
        int changed = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                int p = a.getRGB(x, y);
                int q = b.getRGB(x, y);
                if (Math.abs((p >> 16 & 255) - (q >> 16 & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255))
                        + Math.abs((p & 255) - (q & 255)) > 40) {
                    changed++;
                }
            }
        }
        return (double) changed / (a.getWidth() * a.getHeight());
    }

    private static void assertOnTop(Page page, String selector, String name) {
        Object top = page.evaluate("s => { const e = document.querySelector(s); const b = e.getBoundingClientRect();"
                + "return e.contains(document.elementFromPoint(b.x + b.width / 2, b.y + b.height / 2)); }", selector);
        assertTrue((Boolean) top, name + ": verdeckt: " + selector);
    }

    private static void shot(Page page, String name) {
        page.screenshot(new Page.ScreenshotOptions().setPath(SHOTS.resolve("int-" + name + ".png"))
                .setScale(ScreenshotScale.CSS));
    }
}
