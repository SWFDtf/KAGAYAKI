package de.swfdtf.web;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Gamepad (nachgebildete Gamepad-API) und Touch (synthetische Pointer-Ereignisse) in der demo-vn. */
class DemoVnInputBrowserTest {

    private static final int A = 0;
    private static final int B = 1;
    private static final int Y = 3;
    private static final int LB = 4;
    private static final int RB = 5;
    private static final int START = 9;
    private static final int DOWN = 13;

    private static final String FAKE_PAD = """
            window.fakePad = { connected: true, id: 'Xbox (Vendor: 045e)', mapping: 'standard', axes: [0, 0, 0, 0],
              buttons: Array.from({ length: 17 }, () => ({ pressed: false })) };
            navigator.getGamepads = () => [window.fakePad];""";

    // Taste drücken und loslassen, jeweils über zwei Bilder.
    private static final String PRESS = """
            async button => {
              const frames = () => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(done)));
              window.fakePad.buttons[button].pressed = true;
              await frames();
              window.fakePad.buttons[button].pressed = false;
              await frames();
            }""";

    // Berührung an der freien Stelle von #app: Versatz dy, Haltedauer hold in Millisekunden.
    private static final String TOUCH = """
            async ([dy, hold]) => {
              const target = document.getElementById('app');
              const fire = (type, y) => target.dispatchEvent(new PointerEvent(type,
                { bubbles: true, pointerType: 'touch', pointerId: 7, isPrimary: true, clientX: 100, clientY: y }));
              fire('pointerdown', 300);
              await new Promise(done => setTimeout(done, hold));
              fire('pointermove', 300 + dy);
              fire('pointerup', 300 + dy);
            }""";

    @Test
    void gamepadPlaysSavesLoadsAndUsesMenus() throws IOException {
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(WebPages.workDir("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.addInitScript(FAKE_PAD);
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForSelector("#app button");
                String first = page.innerText("#app");
                String firstLine = page.innerText("#app p");
                press(page, A);
                String second = page.innerText("#app");
                assertNotEquals(first, second, engine);
                assertTrue(page.innerText("#pad-hint").contains("[A] Weiter"), engine);

                press(page, Y);
                assertTrue(page.innerText(".kg-overlay[data-overlay=history]").contains(firstLine), engine);
                press(page, B);
                assertEquals(null, page.querySelector(".kg-overlay"), engine);

                press(page, RB);
                page.waitForSelector("body[data-saved='SAVED']");
                press(page, A);
                assertNotEquals(second, page.innerText("#app"), engine);
                press(page, LB);
                page.waitForSelector("body[data-loaded]");
                assertEquals(second, page.innerText("#app"), engine + ": Laden");

                press(page, START);
                press(page, A);
                assertEquals(null, page.querySelector(".kg-overlay"), engine + ": Weiterspielen");
                assertEquals(second, page.innerText("#app"), engine + ": kein Weiter hinter dem Menü");

                // Bis zur ersten Auswahl und zweite Option wählen.
                for (int i = 0; i < 400 && !"WAITING_MENU".equals(page.getAttribute("body", "data-status")); i++) {
                    press(page, A);
                }
                assertEquals("WAITING_MENU", page.getAttribute("body", "data-status"), engine);
                press(page, DOWN);
                assertEquals("1", page.evaluate("() => document.activeElement.dataset.choice"), engine);
                press(page, A);
                page.waitForFunction("() => document.body.dataset.status !== 'WAITING_MENU'");
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    @Test
    void touchGesturesAndBackFunction() throws IOException {
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(WebPages.workDir("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForSelector("#app button");
                assertFalse(back(page), engine + ": nichts offen");

                String first = page.innerText("#app");
                touch(page, 0, 20);
                page.waitForSelector("#app button");
                String second = page.innerText("#app");
                assertNotEquals(first, second, engine + ": Tippen");

                touch(page, -200, 20);
                assertTrue(page.isVisible(".kg-overlay[data-overlay=history]"), engine + ": Wisch");
                assertEquals("true", page.getAttribute("body", "data-paused"), engine);
                assertTrue(back(page), engine);
                assertEquals(null, page.querySelector(".kg-overlay"), engine);

                touch(page, 0, 800);
                assertTrue(page.isVisible(".kg-overlay[data-overlay=menu]"), engine + ": langes Drücken");
                touch(page, 0, 20);
                assertEquals(second, page.innerText("#app"), engine + ": kein Weiter hinter dem Menü");
                assertTrue(back(page), engine);
                assertFalse(back(page), engine);

                assertTrue(page.getAttribute("meta[name=viewport]", "content").contains("viewport-fit=cover"));
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    // Echtes Tippen: Der Browser liefert nach den Pointer-Ereignissen selbst einen Klick nach.
    @Test
    void realTapsAdvanceOnceAndNeverPickAChoice() throws IOException {
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(WebPages.workDir("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, unused) -> {
                try (BrowserContext context = unused.context().browser().newContext(
                        new Browser.NewContextOptions().setHasTouch(true).setViewportSize(844, 390))) {
                    Page page = context.newPage();
                    BrowserHarness.mute(page);
                    page.navigate(server.url("index.html"));
                    BrowserHarness.newGame(page);
                    page.waitForSelector("#app button");
                    String first = page.innerText("#app");
                    tap(page, "#app button");
                    page.waitForSelector("#app button");
                    String second = page.innerText("#app");
                    assertNotEquals(first, second, engine + ": Knopf");
                    // Mitte unten: dort erscheint später die unterste Option.
                    for (int i = 0; i < 400 && !"WAITING_MENU".equals(page.getAttribute("body", "data-status")); i++) {
                        if ("WAITING_INPUT".equals(page.getAttribute("body", "data-status"))) {
                            tap(page, "#app button");
                        } else {
                            page.touchscreen().tap(422, 390 - 24 - 22);
                        }
                        page.waitForSelector("#app button");
                    }
                    page.waitForTimeout(300);
                    assertEquals("WAITING_MENU", page.getAttribute("body", "data-status"), engine);
                    assertEquals("none", page.evaluate("() => getComputedStyle(document.querySelector('#stage')"
                            + " || document.body).touchAction"), engine);
                    engines.add(engine);
                }
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    private static void tap(Page page, String selector) {
        BoundingBox box = page.locator(selector).first().boundingBox();
        page.touchscreen().tap(box.x + box.width / 2, box.y + box.height / 2);
    }

    private static void press(Page page, int button) {
        page.evaluate(PRESS, button);
    }

    private static void touch(Page page, int dy, int hold) {
        page.evaluate(TOUCH, List.of(dy, hold));
    }

    private static boolean back(Page page) {
        return (boolean) page.evaluate("() => window.kagayakiBack()");
    }
}
