package de.swfdtf.web.stage2d;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import de.swfdtf.web.build.WebBuild;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 2D im Web: baut 2d-dem, 3d-dem und demo/project und spielt sie im Browser. Screenshots nach
 * {@code build/web-shots/}.
 */
class Stage2dBrowserTest {

    private static final Path SHOTS = WebPages.workDir("../web-shots").toAbsolutePath().normalize();
    private static Path twoD;
    private static Path threeD;
    private static Path story;

    // Hält Tasten, bis die Spielfigur (linke obere Ecke in logischen Pixeln) die Bedingung erfüllt.
    private static final String WALK = """
            async ([code, axis, limit]) => {
              const at = () => parseFloat(document.querySelector('[data-tag=player]').style[axis]);
              const start = at();
              const sign = limit > start ? 1 : -1;
              window.dispatchEvent(new KeyboardEvent('keydown', { code, key: code }));
              const until = Date.now() + 8000;
              while (Date.now() < until && sign * (at() - limit) < 0) {
                await new Promise(done => requestAnimationFrame(done));
              }
              window.dispatchEvent(new KeyboardEvent('keyup', { code, key: code }));
              return at();
            }""";

    // Hält eine Taste eine feste Zeit und liefert die Lage.
    private static final String HOLD = """
            async ([code, ms]) => {
              window.dispatchEvent(new KeyboardEvent('keydown', { code, key: code }));
              await new Promise(done => setTimeout(done, ms));
              window.dispatchEvent(new KeyboardEvent('keyup', { code, key: code }));
              const style = document.querySelector('[data-tag=player]').style;
              return [parseFloat(style.left), parseFloat(style.top)];
            }""";

    private static final String FAKE_PAD = """
            window.fakePad = { connected: true, id: 'Xbox (Vendor: 045e)', mapping: 'standard', axes: [0, 0, 0, 0],
              buttons: Array.from({ length: 17 }, () => ({ pressed: false })) };
            navigator.getGamepads = () => [window.fakePad];""";

    @BeforeAll
    static void build() throws IOException {
        twoD = project("stage2d-2d", "2d-dem");
        threeD = project("stage2d-3d", "3d-dem");
        story = project("stage2d-vn", "demo/project");
    }

    @Test
    void gamepadWalksOrSelectsButNeverBoth() throws IOException {
        try (WebTestServer server = new WebTestServer(twoD)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.addInitScript(FAKE_PAD);
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForSelector("#app button");
                pad(page, 0);
                page.waitForFunction("() => document.body.dataset.walk === 'true'");

                // Start (920, 540), Bram steht bei (910, 310): nach oben in seine Reichweite.
                walk(page, "KeyW", "top", 420);
                pad(page, 0);
                page.waitForSelector("#app .who:has-text('Bram')");
                page.waitForTimeout(300);
                assertTrue(page.innerText("#app").contains("wie geht es dir"), engine + ": genau ein Gespräch");
                pad(page, 0);
                page.waitForSelector("#app [data-choice]");
                String at = style(page, "[data-tag=player]", "top");
                pad(page, 13);
                assertEquals("1", page.evaluate("() => document.activeElement.dataset.choice"), engine);
                page.evaluate("async () => { window.fakePad.axes[1] = 1;"
                        + " await new Promise(done => setTimeout(done, 400)); window.fakePad.axes[1] = 0; }");
                assertEquals(at, style(page, "[data-tag=player]", "top"), engine + ": Stick in der Auswahl");

                // Mit A bis zum Ende: erste Auswahlen, letzte Option beendet; danach beginnt nichts neu.
                for (int i = 0; i < 30 && !"true".equals(page.getAttribute("body", "data-walk")); i++) {
                    if (page.querySelector("#app [data-choice]") != null) {
                        page.locator("#app [data-choice]").last().focus();
                    }
                    pad(page, 0);
                    page.waitForTimeout(150);
                }
                page.waitForTimeout(500);
                assertEquals("PAUSING", page.getAttribute("body", "data-status"), engine + ": kein Neustart");
            });
        }
    }

    // Ohne "image"-Zeilen: Die Bilder liegen nur unter bg/ und char/.
    @Test
    void imagesWithoutImageDefinitionAreFound() throws IOException {
        Path root = WebPages.workDir("stage2d-bare").toAbsolutePath();
        Path source = Files.createDirectories(root.resolve("source"));
        Files.createDirectories(source.resolve("assets/images/bg"));
        Files.createDirectories(source.resolve("assets/images/char"));
        Path sprite = Path.of("2d-dem/assets/images/sprites/player.png");
        Files.copy(sprite, source.resolve("assets/images/bg/wiese.png"), StandardCopyOption.REPLACE_EXISTING);
        Files.copy(sprite, source.resolve("assets/images/char/held.png"), StandardCopyOption.REPLACE_EXISTING);
        Files.writeString(source.resolve("main.vjava"),
                "label start:\n    scene wiese\n    show held\n    \"Hallo\"\n    return\n");
        Files.writeString(source.resolve("project.vjava.json"), "{\"title\":\"Kahl\",\"entryLabel\":\"start\"}");
        WebBuild.main(new String[] {root.toString(), source.toString()});
        try (WebTestServer server = new WebTestServer(root.resolve("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForFunction("() => [...document.querySelectorAll('#kg-world img')]"
                        + ".filter(i => i.complete && i.naturalWidth === 80).length === 2");
                assertEquals("80px", style(page, "[data-tag=held]", "width"), engine);
            });
        }
    }

    // Die Android- und iOS-Hüllen nutzen den JavaScript-Build.
    @Test
    void javaScriptBuildOfTheShellsWalksToo() throws IOException {
        Path root = WebPages.workDir("stage2d-js").toAbsolutePath();
        WebBuild.main(new String[] {root.toString(), Path.of("2d-dem").toAbsolutePath().toString(), "js"});
        try (WebTestServer server = new WebTestServer(root.resolve("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForSelector("#app button");
                page.click("#app button");
                double[] start = hold(page, "KeyA", 0);
                assertTrue(hold(page, "KeyA", 500)[0] < start[0], engine + ": Laufen");
                page.waitForSelector("[data-screen=welt_hud]");
                shot(page, "2d-" + engine + "-js");
            });
        }
    }

    private static Path project(String name, String source) throws IOException {
        Path root = WebPages.workDir(name).toAbsolutePath();
        WebBuild.main(new String[] {root.toString(), Path.of(source).toAbsolutePath().toString()});
        return root.resolve("demo-vn");
    }

    @Test
    void walksTalksMapsSavesAndLoads() throws IOException {
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(twoD)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.setViewportSize(1280, 720);
                page.navigate(server.url("index.html"));
                page.waitForSelector("[data-overlay=start]");
                shot(page, "2d-" + engine + "-01-startmenue");
                BrowserHarness.newGame(page);
                page.waitForSelector("#app.kg-bubble button");
                page.waitForSelector("[data-screen=welt_hud]");
                page.waitForSelector("[data-tag=player]", new Page.WaitForSelectorOptions()
                        .setState(com.microsoft.playwright.options.WaitForSelectorState.ATTACHED));
                assertTrue(page.innerText("[data-screen=welt_hud]").contains("Zone: Dorfplatz"), engine);
                page.waitForFunction("() => [...document.querySelectorAll('#kg-world img')]"
                        + ".every(i => i.complete && i.naturalWidth > 0)");
                assertEquals("80px", style(page, "[data-tag=player]", "width"), engine);
                assertEquals("920px", style(page, "[data-tag=player]", "left"), engine);
                page.waitForTimeout(400);
                shot(page, "2d-" + engine + "-02-dorfplatz-sprechblase");
                page.click("#app button");

                // Wand oben links: vom Start nach links, dann nach oben; die Figur bleibt unter y=120 stehen.
                walk(page, "KeyA", "left", 560);
                hold(page, "KeyW", 1800);
                double[] wall = hold(page, "KeyW", 300);
                assertTrue(wall[1] > 90 && wall[1] < 130, engine + ": Wand " + wall[1]);
                assertTrue(page.innerText("[data-screen=welt_hud]").contains("Dorfplatz"), engine);

                // Zu Bram (910, 310) und mit E ansprechen.
                walk(page, "KeyS", "top", 420);
                walk(page, "KeyD", "left", 900);
                page.keyboard().press("e");
                page.waitForSelector("#app .who:has-text('Bram')");
                shot(page, "2d-" + engine + "-03-gespraech");
                page.click("#app button");
                page.waitForSelector("#app [data-choice]");
                shot(page, "2d-" + engine + "-04-auswahl");
                page.click("#app [data-choice='1']");
                page.waitForFunction("() => document.querySelector('#app').innerText.includes('Runen-Schalter')");
                for (int i = 0; i < 20 && page.querySelector("#app button") != null; i++) {
                    if (page.querySelector("#app [data-choice]") != null) {
                        page.locator("#app [data-choice]").last().click();
                    } else {
                        page.click("#app button");
                    }
                    page.waitForTimeout(150);
                }
                assertTrue(page.innerText("[data-screen=welt_hud]").contains("Fragen: 1/6"), engine);

                // Karte: M öffnet und schließt.
                page.keyboard().press("m");
                page.waitForSelector("[data-screen=welt_karte]");
                page.waitForTimeout(200);
                shot(page, "2d-" + engine + "-05-karte");
                page.keyboard().press("m");
                page.waitForSelector("[data-screen=welt_karte]", new Page.WaitForSelectorOptions()
                        .setState(com.microsoft.playwright.options.WaitForSelectorState.DETACHED));

                // Nach Norden in die Ruine (Zonenwechsel über die Trigger-Zone).
                walk(page, "KeyS", "top", 540);
                walk(page, "KeyD", "left", 920);
                hold(page, "KeyD", 0);
                walk(page, "KeyA", "left", 760);
                page.evaluate(HOLD, List.of("KeyW", 2600));
                page.waitForFunction("() => document.querySelector('[data-screen=welt_hud]')"
                        + ".innerText.includes('Alte Ruine')");
                double[] ruin = hold(page, "KeyW", 500);
                shot(page, "2d-" + engine + "-06-ruine");

                // Speichern in Slot 1, neu laden, Stand holen: Zone, Figur und Wände sind zurück.
                page.click("nav button:has-text('Menü')");
                page.click("[data-overlay=pause] button:has-text('Speichern')");
                page.click("[data-slot=slot_1]");
                page.waitForSelector("body[data-saved='SAVED']");
                page.reload();
                page.click("[data-overlay=start] button:text-is('Laden')");
                page.waitForSelector("[data-slot=slot_1]:not([disabled])");
                shot(page, "2d-" + engine + "-07-laden");
                page.click("[data-slot=slot_1]");
                page.waitForSelector("body[data-loaded]");
                page.waitForTimeout(500);
                assertTrue(page.innerText("[data-screen=welt_hud]").contains("Alte Ruine"), engine);
                assertEquals(ruin[1], top(page), 4.0, engine + ": Lage nach dem Laden");
                // collider wall fehlt im Motion-Snapshot der Engine (wie am Desktop): keine Wandprüfung.
                shot(page, "2d-" + engine + "-08-geladen");
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    @Test
    void phoneFormatsAndTouchJoystick() throws IOException {
        try (WebTestServer server = new WebTestServer(twoD)) {
            BrowserHarness.forEachEngine((engine, unused) -> {
                for (int[] size : new int[][] {{844, 390}, {390, 844}}) {
                    Browser browser = unused.context().browser();
                    try (BrowserContext context = browser.newContext(new Browser.NewContextOptions()
                            .setHasTouch(true).setViewportSize(size[0], size[1]))) {
                        Page page = context.newPage();
                        BrowserHarness.mute(page);
                        page.navigate(server.url("index.html"));
                        String name = "2d-" + engine + "-handy" + size[0] + "x" + size[1];
                        page.waitForSelector("[data-overlay=start]");
                        shot(page, name + "-1-start");
                        BrowserHarness.newGame(page);
                        page.waitForSelector("#app button");
                        page.waitForTimeout(400);
                        shot(page, name + "-2-dialog");
                        page.click("#app button");
                        page.waitForTimeout(200);
                        // Joystick nach links ziehen.
                        String before = style(page, "[data-tag=player]", "left");
                        page.evaluate("""
                                async () => {
                                  const stick = document.getElementById('kg-stick');
                                  const box = stick.getBoundingClientRect();
                                  const fire = (type, dx) => stick.dispatchEvent(new PointerEvent(type, { bubbles: true,
                                    pointerId: 1, pointerType: 'touch', clientX: box.left + box.width / 2 + dx,
                                    clientY: box.top + box.height / 2 }));
                                  stick.setPointerCapture = () => {};
                                  document.body.dataset.input = 'touch';
                                  fire('pointerdown', -50);
                                  await new Promise(done => setTimeout(done, 600));
                                  fire('pointerup', -50);
                                }""");
                        assertTrue(!before.equals(style(page, "[data-tag=player]", "left")), engine + ": Joystick");
                        assertTrue(page.isVisible("#kg-use"), engine);
                        shot(page, name + "-3-laufen");
                        page.keyboard().press("m");
                        page.waitForSelector("[data-screen=welt_karte]");
                        page.waitForTimeout(200);
                        shot(page, name + "-4-karte");
                    }
                }
            });
        }
    }

    @Test
    void storyShowsBackgroundsAndFigures() throws IOException {
        try (WebTestServer vn = new WebTestServer(story)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.setViewportSize(1280, 720);
                page.navigate(vn.url("index.html"));
                BrowserHarness.newGame(page);
                int shots = 0;
                List<String> seen = new ArrayList<>();
                for (int i = 0; i < 120 && shots < 5; i++) {
                    Object key = page.evaluate("() => [document.querySelector('[data-bg]')?.dataset.bg,"
                            + " ...[...document.querySelectorAll('#kg-world [data-tag]')].map(e => e.dataset.tag)]"
                            + ".join(' ')");
                    if (!seen.contains(key.toString()) && !key.toString().isBlank()) {
                        seen.add(key.toString());
                        page.waitForTimeout(1000);
                        shot(page, "vn-" + engine + "-" + ++shots);
                    }
                    if (page.querySelector("#app [data-choice]") != null) {
                        page.locator("#app [data-choice]").first().click();
                    } else if (page.querySelector("#app button") != null) {
                        page.click("#app button");
                    }
                    page.waitForTimeout(120);
                }
                assertTrue(shots >= 3, engine + ": " + seen);
            });
        }
    }

    @Test
    void threeDimensionalProjectShowsItsHud() throws IOException {
        try (WebTestServer world = new WebTestServer(threeD)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.setViewportSize(1280, 720);
                page.navigate(world.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForSelector("[data-screen=welt_hud]");
                page.waitForSelector("#app button");
                page.waitForTimeout(400);
                assertTrue(page.innerText("[data-screen=welt_hud]").contains("3D-Gebiet"), engine);
                assertEquals("true", page.getAttribute("#kg-stage", "data-stage3d"), engine);
                shot(page, "3d-" + engine + "-hud");
                page.keyboard().press("m");
                page.waitForSelector("[data-screen=welt_karte]");
                shot(page, "3d-" + engine + "-karte");
            });
        }
    }

    private static void pad(Page page, int button) {
        page.evaluate("""
                async button => {
                  const frames = () => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(done)));
                  window.fakePad.buttons[button].pressed = true;
                  await frames();
                  window.fakePad.buttons[button].pressed = false;
                  await frames();
                }""", button);
    }

    private static Object walk(Page page, String code, String axis, int limit) {
        return page.evaluate(WALK, List.of(code, axis, limit));
    }

    @SuppressWarnings("unchecked")
    private static double[] hold(Page page, String code, int millis) {
        List<Object> at = (List<Object>) page.evaluate(HOLD, List.of(code, millis));
        return new double[] {((Number) at.get(0)).doubleValue(), ((Number) at.get(1)).doubleValue()};
    }

    private static double top(Page page) {
        return Double.parseDouble(style(page, "[data-tag=player]", "top").replace("px", ""));
    }

    private static String style(Page page, String selector, String property) {
        return (String) page.evaluate("a => document.querySelector(a.s).style[a.p]",
                Map.of("s", selector, "p", property));
    }

    private static void shot(Page page, String name) {
        page.screenshot(new Page.ScreenshotOptions().setPath(SHOTS.resolve(name + ".png")));
    }
}
