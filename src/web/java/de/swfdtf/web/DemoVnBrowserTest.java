package de.swfdtf.web;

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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5435}: Die demo-vn ({@code demo/project}) läuft in Chromium, Firefox und WebKit bis zum ersten
 * Auswahlmenü. Setzt {@code ./gradlew webBuild} voraus.
 */
class DemoVnBrowserTest {

    private static final int MAX_STEPS = 400;
    private static final String FIRST_MENU = "Wie reagiert Schneewittchen auf die Warnung der Zwerge?";

    @Test
    void demoVnRunsToFirstChoiceMenuInAllEngines() throws IOException {
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(WebPages.workDir("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                List<String> scriptErrors = new ArrayList<>();
                page.onConsoleMessage(message -> {
                    if ("error".equals(message.type()) || message.text().contains("[ERROR]")) {
                        scriptErrors.add(message.text());
                    }
                });
                long start = System.nanoTime();
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForSelector("body[data-status]");
                double bootMillis = (System.nanoTime() - start) / 1e6;
                int clicks = playToFirstMenu(page);
                String menu = page.innerText("#app");
                assertTrue(menu.contains(FIRST_MENU), engine + ": " + menu);
                int choices = page.querySelectorAll("button[data-choice]").size();
                assertTrue(choices >= 2, engine + ": " + choices + " Optionen");
                double menuMillis = (System.nanoTime() - start) / 1e6;
                page.screenshot(new Page.ScreenshotOptions()
                        .setPath(WebPages.workDir("demo-vn-work").resolve(engine + "-menu.png")));
                page.click("button[data-choice]:not([disabled])");
                page.waitForFunction("() => document.body.dataset.status !== 'WAITING_MENU'");
                assertEquals(null, page.getAttribute("body", "data-error"), engine);
                assertEquals(List.of(), scriptErrors, engine);
                System.out.printf(Locale.ROOT,
                        "WEB #5435 %s: Start %.0f ms, Menü nach %d Klicks / %.0f ms, %d Optionen%n",
                        engine, bootMillis, clicks, menuMillis, choices);
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    private static int playToFirstMenu(Page page) {
        for (int clicks = 0; clicks < MAX_STEPS; clicks++) {
            page.waitForFunction("() => document.body.dataset.error || ['WAITING_DIALOGUE', 'WAITING_INPUT',"
                    + " 'WAITING_MENU', 'ENDED'].includes(document.body.dataset.status)");
            String status = page.getAttribute("body", "data-status");
            if ("WAITING_MENU".equals(status)) {
                return clicks;
            }
            assertEquals(null, page.getAttribute("body", "data-error"));
            assertTrue(!"ENDED".equals(status), "Skript endete vor dem ersten Menü");
            page.click("#app button");
        }
        throw new AssertionError("Kein Menü nach " + MAX_STEPS + " Schritten: " + page.innerText("#app"));
    }
}
