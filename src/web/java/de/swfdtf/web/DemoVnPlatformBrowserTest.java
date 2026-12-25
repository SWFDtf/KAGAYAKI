package de.swfdtf.web;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5580} in der demo-vn samt Speicherstand (IndexedDB). Der Tab-Wechsel wird ausgelöst, indem ein
 * zweiter Tab nach vorn kommt; meldet die Headless-Engine dabei keinen Sichtbarkeitswechsel, wird
 * {@code document.hidden} samt {@code visibilitychange} nachgebildet (im Protokoll vermerkt). Setzt
 * {@code webBuild} voraus.
 */
class DemoVnPlatformBrowserTest {

    // Effektivwert am Ausgang des Mixers, gemessen über 150 ms.
    private static final String LEVEL = """
            async () => {
              const { context, node } = window.kagayakiAudio;
              if (!window.analyser) {
                window.analyser = context.createAnalyser();
                node.connect(window.analyser);
              }
              await new Promise(done => setTimeout(done, 150));
              const data = new Float32Array(window.analyser.fftSize);
              window.analyser.getFloatTimeDomainData(data);
              return Math.sqrt(data.reduce((sum, v) => sum + v * v, 0) / data.length);
            }""";

    private static final String CLOCK = """
            async () => {
              const context = window.kagayakiAudio.context;
              const start = context.currentTime;
              await new Promise(done => setTimeout(done, 1000));
              return context.currentTime - start;
            }""";

    private static final String EMULATE = """
            hidden => {
              Object.defineProperty(document, 'hidden', { configurable: true, get: () => hidden });
              Object.defineProperty(document, 'visibilityState',
                { configurable: true, get: () => hidden ? 'hidden' : 'visible' });
              document.dispatchEvent(new Event('visibilitychange'));
            }""";

    @Test
    void hiddenTabPausesMusicAndAutoMode() throws IOException {
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(WebPages.workDir("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, unused) -> {
                // Zwei Tabs brauchen einen gemeinsamen, eigenen Kontext.
                BrowserContext context = unused.context().browser().newContext();
                Page page = context.newPage();
                BrowserHarness.mute(page);
                List<String> errors = new ArrayList<>();
                page.onPageError(errors::add);
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                advanceUntilMusic(page, engine);
                double playing = number(page, LEVEL);
                page.click("button:text-is('Auto')");
                // Gegenprobe: sichtbar schaltet der Auto-Modus selbst weiter.
                String first = page.innerText("#app");
                page.waitForFunction("text => document.getElementById('app').innerText !== text", first);

                Page other = page.context().newPage();
                other.bringToFront();
                page.waitForTimeout(300);
                boolean real = (boolean) page.evaluate("() => document.hidden");
                if (!real) {
                    page.evaluate(EMULATE, true);
                }
                page.waitForFunction("() => window.kagayakiAudio.context.state !== 'running'");
                double pausedClock = number(page, CLOCK);
                String before = page.innerText("#app");
                assertEquals("WAITING_DIALOGUE", page.getAttribute("body", "data-status"), engine);
                page.waitForTimeout(4000);
                assertEquals(before, page.innerText("#app"), engine + ": Auto-Modus lief weiter");

                if (real) {
                    page.bringToFront();
                } else {
                    page.evaluate(EMULATE, false);
                }
                other.close();
                page.waitForFunction("() => window.kagayakiAudio.context.state === 'running'");
                // Nach resume() läuft die Uhr mit kurzer Verzögerung an (WebKit unter Last).
                page.waitForTimeout(1000);
                double resumedClock = number(page, CLOCK);
                double resumed = number(page, LEVEL);
                page.waitForFunction("text => document.getElementById('app').innerText !== text", before);
                System.out.printf(Locale.ROOT, "WEB #5580 %s: Wechsel %s, Pegel %.4f -> %.4f, Audiouhr in 1 s"
                        + " verborgen %.3f s, sichtbar %.3f s, Auto in 4 s verborgen ohne Fortschritt%n",
                        engine, real ? "echt" : "nachgebildet", playing, resumed, pausedClock, resumedClock);
                assertTrue(pausedClock < 0.05, engine + ": " + pausedClock);
                assertTrue(resumedClock > 0.5, engine + ": " + resumedClock);
                assertTrue(resumed > 0.005, engine + ": " + resumed);
                assertEquals(List.of(), errors, engine);
                context.close();
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    @Test
    void quickSaveSurvivesReload() throws IOException {
        try (WebTestServer server = new WebTestServer(WebPages.workDir("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                for (int i = 0; i < 4; i++) {
                    next(page);
                }
                String saved = page.innerText("#app");
                page.click("button:text-is('Speichern')");
                page.waitForSelector("body[data-saved='SAVED']");
                page.reload();
                BrowserHarness.newGame(page);
                page.waitForSelector("body[data-status]");
                assertNotEquals(saved, page.innerText("#app"), engine);
                page.click("button:text-is('Laden')");
                page.waitForSelector("body[data-loaded]");
                assertEquals(saved, page.innerText("#app"), engine);
                next(page);
                assertNotEquals(saved, page.innerText("#app"), engine);
                System.out.println("WEB Speicherstand " + engine + ": nach Neuladen wiederhergestellt");
            });
        }
    }

    @Test
    void trimmedAudioIsLoadedAgainOnNextUse() throws IOException {
        try (WebTestServer server = new WebTestServer(WebPages.workDir("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                List<String> fetched = new ArrayList<>();
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                advanceUntilMusic(page, engine);
                page.evaluate("() => window.kagayakiTrim(15)");
                String[] trim = page.getAttribute("body", "data-trim").split(" ");
                assertEquals("CRITICAL", trim[0], engine);
                assertTrue(Long.parseLong(trim[2]) < Long.parseLong(trim[1]) * 6 / 10, engine + ": " + trim[2]);
                page.onRequest(request -> {
                    if (request.url().endsWith(".wav")) {
                        fetched.add(request.url());
                    }
                });
                for (int i = 0; i < 60 && fetched.isEmpty(); i++) {
                    if (page.querySelector("#app button") == null) {
                        break;
                    }
                    next(page);
                    page.waitForTimeout(100);
                }
                assertTrue(!fetched.isEmpty(), engine + ": nichts nachgeladen");
                System.out.printf(Locale.ROOT, "WEB #5478 %s: Audio-Cache %s -> %s Bytes, nachgeladen %d%n",
                        engine, trim[1], trim[2], fetched.size());
            });
        }
    }

    private static void advanceUntilMusic(Page page, String engine) {
        page.waitForFunction("() => window.kagayakiAudio && document.body.dataset.status");
        for (int i = 0; i < 40; i++) {
            next(page);
            page.waitForFunction("() => window.kagayakiAudio.context.state === 'running'");
            if (number(page, LEVEL) > 0.005
                    && "WAITING_DIALOGUE".equals(page.getAttribute("body", "data-status"))) {
                return;
            }
        }
        throw new AssertionError(engine + ": keine Musik");
    }

    private static void next(Page page) {
        page.waitForSelector("#app button");
        page.click("#app button");
    }

    private static double number(Page page, String script) {
        return ((Number) page.evaluate(script)).doubleValue();
    }
}
