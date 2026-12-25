package de.swfdtf.web.stage3d;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.CDPSession;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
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
import java.util.function.BiConsumer;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 3D-Buehne im Browser: Bild, Tastatur, Gamepad, Finger, Speichern, Laden, Rollback, Kontextverlust. */
class Stage3DBrowserTest {

    private static final Path SHOTS = Path.of("build/web-shots");

    // Gamepad der Tests: window.pad.buttons[i] / axes[i] setzen.
    private static final String PAD = """
            window.pad = { connected: false, id: 'Test Pad', axes: [0, 0, 0, 0],
              buttons: Array.from({ length: 17 }, () => ({ pressed: false })) };
            navigator.getGamepads = () => [window.pad];""";

    @Test
    void keyboardAndMouse() throws IOException {
        Path site = Stage3DTestProject.build("stage3d-keys", "wasm");
        try (WebTestServer server = new WebTestServer(site)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.setViewportSize(960, 540);
                open(page, server);
                fps(engine, page);
                BufferedImage start = shot(page, engine + "-start");
                assertColor(start, 480, 270, 'r', "Kiste in der Mitte");
                assertColor(start, 480, 30, 'b', "Himmel oben");
                assertColor(start, 480, 520, 'g', "Boden unten");
                assertTrue(yellow(start) > 500, "Billboard mit Textur fehlt: " + yellow(start));

                page.keyboard().press("KeyT");
                page.waitForTimeout(500);
                BufferedImage third = shot(page, engine + "-third");
                assertTrue(difference(start, third) > 0.02, "Third-Person unveraendert");
                page.keyboard().press("KeyT");
                page.waitForTimeout(500);

                // Zur Kiste: E wirkt wie am Desktop nur in der Naehe.
                page.keyboard().down("KeyW");
                page.waitForTimeout(3000);
                page.keyboard().up("KeyW");
                page.waitForTimeout(300);
                BufferedImage near = shot(page, engine + "-near");
                assertTrue(difference(start, near) > 0.02, "W bewegt nicht");
                page.click("text=Speichern");
                page.waitForSelector("body[data-saved]");

                page.keyboard().press("KeyE");
                say(page, "Die Kiste ist offen [E].");
                page.click("[aria-label='Schritt zurück']");
                page.waitForSelector("body[data-status=EXPLORING]");

                page.keyboard().down("KeyD");
                say(page, "Durch das Tor.");
                page.keyboard().up("KeyD");
                page.click("#app button");

                page.keyboard().down("KeyA");
                page.waitForTimeout(500);
                page.keyboard().up("KeyA");
                page.waitForTimeout(300);
                assertTrue(difference(near, shot(page, engine + "-moved")) > 0.02, "A bewegt nicht");
                page.click("text=Laden");
                page.waitForSelector("body[data-loaded]");
                page.waitForTimeout(500);
                double back = difference(near, shot(page, engine + "-loaded"));
                assertTrue(back < 0.01, "Geladenes Bild weicht ab: " + back);
            });
        }
    }

    @Test
    void contextLossAndPointerLock() throws IOException {
        Path site = Stage3DTestProject.build("stage3d-lock", "wasm");
        try (WebTestServer server = new WebTestServer(site)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.setViewportSize(960, 540);
                open(page, server);
                page.keyboard().down("KeyW");
                page.waitForTimeout(3000);
                page.keyboard().up("KeyW");
                page.mouse().click(480, 400);
                page.waitForTimeout(500);
                boolean locked = (Boolean) page.evaluate("!!document.pointerLockElement");
                System.out.println("[" + engine + "] Pointer-Lock: " + locked);
                if (locked) {
                    assertEquals("EXPLORING", page.getAttribute("body", "data-status"), "Fangklick interagiert nicht");
                    assertTrue(page.isVisible(".kg3-cross"), "Fadenkreuz fehlt");
                    page.mouse().down();
                    page.mouse().up();
                    say(page, "Die Kiste ist offen [E].");
                    page.click("#app button");
                }
                page.waitForTimeout(500);
                BufferedImage before = shot(page, engine + "-before-loss");
                page.evaluate("window.lose = document.getElementById('stage3d').getContext('webgl2')"
                        + ".getExtension('WEBGL_lose_context'); window.lose.loseContext();");
                page.waitForTimeout(300);
                page.evaluate("window.lose.restoreContext()");
                page.waitForTimeout(800);
                double diff = difference(before, shot(page, engine + "-restored"));
                assertTrue(diff < 0.01, "Bild nach Kontextverlust weicht ab: " + diff);
            });
        }
    }

    @Test
    void demoProject() throws IOException {
        Path out = WebPages.workDir("stage3d-demo");
        WebBuild.main(new String[] {out.toString(), "3d-dem", "wasm"});
        try (WebTestServer server = new WebTestServer(out.resolve("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.setViewportSize(1280, 720);
                startDemo(page, server);
                fps(engine, page);
                BufferedImage start = shot(page, engine + "-demo");
                page.keyboard().down("KeyW");
                page.waitForTimeout(2000);
                page.keyboard().up("KeyW");
                page.keyboard().press("KeyT");
                page.waitForTimeout(800);
                assertTrue(difference(start, shot(page, engine + "-demo-walked")) > 0.02, "Demo laeuft nicht");
            });
            forPhones((engine, page) -> {
                startDemo(page, server);
                fps(engine + " Handy", page);
                shot(page, engine + "-demo-phone");
            });
        }
    }

    private static void startDemo(Page page, WebTestServer server) {
        page.navigate(server.url("index.html"));
        BrowserHarness.newGame(page);
        page.waitForSelector("#app button");
        page.waitForFunction("window.kagayakiStage3d && window.kagayakiStage3d.frames > 10");
        page.click("#app button");
        page.waitForSelector("body[data-status=EXPLORING]");
    }

    @Test
    void gamepad() throws IOException {
        Path site = Stage3DTestProject.build("stage3d-pad", "wasm");
        try (WebTestServer server = new WebTestServer(site)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.setViewportSize(960, 540);
                page.addInitScript(PAD);
                open(page, server);
                page.evaluate("window.pad.connected = true");
                page.evaluate("window.pad.axes[1] = -1");
                page.waitForTimeout(3000);
                page.evaluate("window.pad.axes[1] = 0");
                page.waitForTimeout(300);
                BufferedImage start = shot(page, engine + "-pad-start");

                tap(page, 10);
                page.waitForSelector("body[data-stage=menu]");
                page.evaluate("window.pad.axes[0] = 1");
                page.waitForTimeout(600);
                page.evaluate("window.pad.axes[0] = 0");
                assertEquals("EXPLORING", page.getAttribute("body", "data-status"), "Menuemodus laeuft nicht");
                assertEquals("BUTTON", page.evaluate("document.activeElement.tagName"), "kein Knopf-Fokus");
                shot(page, engine + "-pad-menu");
                tap(page, 1);
                page.waitForSelector("body[data-stage=walk]");
                page.waitForTimeout(300);
                assertTrue(difference(start, shot(page, engine + "-pad-walk")) < 0.05, "Figur lief im Menuemodus");

                tap(page, 2);
                say(page, "Die Kiste ist offen [A].");
                tap(page, 0);
                page.waitForSelector("body[data-status=EXPLORING]");
                page.waitForTimeout(300);
                assertEquals("EXPLORING", page.getAttribute("body", "data-status"),
                        "A blaettert nur, interagiert nicht");
                page.evaluate("window.pad.axes[0] = 1");
                say(page, "Durch das Tor.");
                page.evaluate("window.pad.axes[0] = 0");
            });
        }
    }

    @Test
    void touchInWasmAndJavaScript() throws IOException {
        for (String mode : List.of("wasm", "js")) {
            Path site = Stage3DTestProject.build("stage3d-touch-" + mode, mode);
            try (WebTestServer server = new WebTestServer(site)) {
                forPhones((engine, page) -> {
                    open(page, server);
                    String name = engine + "-phone-" + mode;
                    BufferedImage start = shot(page, name);
                    assertColor(start, 195, 380, 'r', "Kiste in der Mitte");
                    // Antippen der Kiste
                    pointer(page, "pointerdown", 1, 195, 450);
                    pointer(page, "pointerup", 1, 195, 450);
                    say(page, "Die Kiste ist offen [E].");
                    page.click("#app button");
                    page.waitForSelector("body[data-stage=walk]");
                    // Wischen dreht, ohne den Verlauf zu oeffnen
                    pointer(page, "pointerdown", 2, 300, 300);
                    pointer(page, "pointermove", 2, 300, 200);
                    pointer(page, "pointermove", 2, 200, 200);
                    pointer(page, "pointerup", 2, 200, 200);
                    page.waitForTimeout(400);
                    assertTrue(difference(start, shot(page, name + "-look")) > 0.02, "Wischen dreht nicht");
                    assertEquals(0, page.locator(".kg-overlay").count());
                    assertTrue(page.isVisible("text=Aktion"));
                    page.click("text=Kamera");
                    page.waitForTimeout(400);
                    // Stick unten links, gehalten
                    pointer(page, "pointerdown", 3, 80, 700);
                    pointer(page, "pointermove", 3, 80, 600);
                    page.waitForTimeout(900);
                    shot(page, name + "-stick");
                    assertTrue(page.isVisible(".kg3-knob"), "Stick unsichtbar");
                    assertEquals(0, page.locator(".kg-overlay").count(), "langer Druck oeffnet kein Menue");
                    pointer(page, "pointerup", 3, 80, 600);
                    page.click(".kg3-buttons button:text-is('Menü')");
                    assertEquals(1, page.locator("[data-overlay=menu]").count());
                });
            }
        }
    }

    /** Echte Finger (CDP, nur Chromium): zwei zugleich, und Loslassen hinter dem Menue. */
    @Test
    void twoRealFingers() throws IOException {
        Path site = Stage3DTestProject.build("stage3d-fingers", "wasm");
        try (WebTestServer server = new WebTestServer(site); Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch()) {
            Page page = browser.newContext(new Browser.NewContextOptions().setViewportSize(390, 844)
                    .setHasTouch(true).setIsMobile(true).setDeviceScaleFactor(1)).newPage();
            BrowserHarness.mute(page);
            List<String> errors = new ArrayList<>();
            page.onPageError(errors::add);
            open(page, server);
            CDPSession touch = page.context().newCDPSession(page);
            fingers(touch, "touchStart", new int[] {1, 80, 700});
            fingers(touch, "touchMove", new int[] {1, 80, 600});
            page.waitForTimeout(200);
            page.evaluate("window.kagayakiMenu()");
            page.waitForTimeout(200);
            fingers(touch, "touchEnd");
            page.evaluate("window.kagayakiBack()");
            page.waitForTimeout(300);
            BufferedImage stopped = shot(page, "fingers-stopped");
            page.waitForTimeout(700);
            double drift = difference(stopped, shot(page, "fingers-later"));
            assertTrue(drift < 0.005, "Stick haengt nach dem Menue: " + drift);

            fingers(touch, "touchStart", new int[] {2, 80, 700});
            fingers(touch, "touchMove", new int[] {2, 80, 600});
            page.waitForTimeout(3000);
            var action = page.locator("text=Aktion").boundingBox();
            int[] second = {3, (int) (action.x + action.width / 2), (int) (action.y + action.height / 2)};
            fingers(touch, "touchStart", new int[] {2, 80, 600}, second);
            fingers(touch, "touchMove", new int[] {2, 80, 600});
            say(page, "Die Kiste ist offen [E].");
            assertEquals(List.of(), errors);
        }
    }

    private static void fingers(CDPSession session, String type, int[]... points) {
        JsonArray list = new JsonArray();
        for (int[] point : points) {
            JsonObject finger = new JsonObject();
            finger.addProperty("id", point[0]);
            finger.addProperty("x", point[1]);
            finger.addProperty("y", point[2]);
            list.add(finger);
        }
        JsonObject event = new JsonObject();
        event.addProperty("type", type);
        event.add("touchPoints", list);
        session.send("Input.dispatchTouchEvent", event);
    }

    private static void forPhones(BiConsumer<String, Page> check) {
        try (Playwright playwright = Playwright.create()) {
            for (BrowserType type : List.of(playwright.chromium(), playwright.webkit())) {
                try (Browser browser = type.launch()) {
                    Page page = browser.newContext(new Browser.NewContextOptions().setViewportSize(390, 844)
                            .setHasTouch(true).setIsMobile(true).setDeviceScaleFactor(1)).newPage();
                    BrowserHarness.mute(page);
                    List<String> errors = new ArrayList<>();
                    page.onPageError(errors::add);
                    page.onConsoleMessage(m -> System.out.println("[" + type.name() + "] " + m.text()));
                    check.accept(type.name(), page);
                    assertEquals(List.of(), errors);
                }
            }
        }
    }

    private static void open(Page page, WebTestServer server) {
        page.navigate(server.url("index.html"));
        BrowserHarness.newGame(page);
        page.waitForSelector("body[data-status=EXPLORING]");
        page.waitForFunction("window.kagayakiStage3d && window.kagayakiStage3d.frames > 10");
    }

    private static void fps(String engine, Page page) {
        Object result = page.evaluate("new Promise(done => { const s = window.kagayakiStage3d, from = s.frames;"
                + "const t = performance.now(); setTimeout(() => done(((s.frames - from) * 1000"
                + " / (performance.now() - t)).toFixed(1) + ' fps, Stufe ' + s.scale + ', ' + s.canvas.width + 'x'"
                + " + s.canvas.height + ', ' + s.renderer), 3000); })");
        System.out.println("[" + engine + "] FPS: " + result);
    }

    private static void say(Page page, String text) {
        page.waitForSelector("#app p:text-is(\"" + text + "\")");
    }

    private static void tap(Page page, int button) {
        page.evaluate("window.pad.buttons[" + button + "].pressed = true");
        page.waitForTimeout(120);
        page.evaluate("window.pad.buttons[" + button + "].pressed = false");
        page.waitForTimeout(120);
    }

    private static void pointer(Page page, String type, int id, int x, int y) {
        page.evaluate("document.elementFromPoint(" + x + "," + y + ").dispatchEvent(new PointerEvent('" + type
                + "', { bubbles: true, pointerType: 'touch', pointerId: " + id + ", isPrimary: true, clientX: " + x
                + ", clientY: " + y + " }))");
        page.waitForTimeout(60);
    }

    private static BufferedImage shot(Page page, String name) {
        try {
            Files.createDirectories(SHOTS);
            byte[] png = page.screenshot(new Page.ScreenshotOptions().setPath(SHOTS.resolve("3d-" + name + ".png"))
                    .setScale(com.microsoft.playwright.options.ScreenshotScale.CSS));
            return ImageIO.read(new ByteArrayInputStream(png));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static void assertColor(BufferedImage image, int x, int y, char channel, String what) {
        int rgb = image.getRGB(x, y);
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        int wanted = channel == 'r' ? r : channel == 'g' ? g : b;
        int other = Math.max(channel == 'r' ? g : r, channel == 'b' ? g : b);
        assertTrue(wanted > other + 25, what + ": " + r + "," + g + "," + b);
    }

    private static int yellow(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                if ((rgb >> 16 & 0xFF) > 90 && (rgb >> 8 & 0xFF) > 90 && (rgb & 0xFF) < 60) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Anteil deutlich verschiedener Bildpunkte unterhalb der Knopfleiste. */
    private static double difference(BufferedImage a, BufferedImage b) {
        int changed = 0;
        int total = 0;
        for (int y = a.getHeight() / 6; y < a.getHeight() * 5 / 6; y += 2) {
            for (int x = 0; x < a.getWidth(); x += 2) {
                int p = a.getRGB(x, y);
                int q = b.getRGB(x, y);
                int delta = Math.abs((p >> 16 & 0xFF) - (q >> 16 & 0xFF)) + Math.abs((p >> 8 & 0xFF) - (q >> 8 & 0xFF))
                        + Math.abs((p & 0xFF) - (q & 0xFF));
                changed += delta > 30 ? 1 : 0;
                total++;
            }
        }
        return (double) changed / total;
    }
}
