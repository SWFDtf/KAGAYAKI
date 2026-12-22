package de.swfdtf.web.storage;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import de.swfdtf.web.site.WebTestSite;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanz {@code #5438} in Chromium, Firefox und WebKit: {@code IndexedDbSaveStore} läuft als WebAssembly in der
 * Seite; nach {@code reload()} sind 20 Spielstände byte-gleich, ein Quota-Fehler erscheint als Spielmeldung.
 */
class BrowserStorageTest {

    private static final int QUOTA_BYTES = 2_000_000;

    private static WebTestSite site;

    @BeforeAll
    static void build() throws IOException {
        site = WebTestSite.start(StorageTestPage.class, "", Map.of());
    }

    @AfterAll
    static void stop() {
        if (site != null) {
            site.close();
        }
    }

    @ParameterizedTest
    @EnumSource(WebTestSite.Engine.class)
    void reloadRestoresTwentySavesAndQuotaBecomesGameMessage(WebTestSite.Engine engine) {
        BrowserType.LaunchOptions options = new BrowserType.LaunchOptions().setHeadless(true);
        if (engine == WebTestSite.Engine.FIREFOX) {
            // Globales Limit in KB; je Origin-Gruppe gilt ein Fünftel davon.
            options.setFirefoxUserPrefs(Map.of("dom.quotaManager.temporaryStorage.fixedLimit",
                    QUOTA_BYTES * 5 / 1024));
        }
        try (Playwright playwright = Playwright.create();
             Browser browser = engine.type(playwright).launch(options);
             BrowserContext context = browser.newContext()) {
            Page page = context.newPage();
            Map<String, String> saved = run(page, "save");
            for (int slot = 1; slot <= 20; slot++) {
                assertEquals("SAVED", saved.get("save" + slot), saved.toString());
            }
            page.reload();
            // Nach dem Neuladen ist der WASM-Speicher leer; nur die IndexedDB kennt die Stände noch.
            Map<String, String> loaded = run(page, "verify");
            assertEquals("20", loaded.get("slots"), loaded.toString());
            assertEquals("20", loaded.get("intact"), loaded.toString());
            assertEquals("true", loaded.get("settings"), loaded.toString());
            System.out.println("#5438 " + engine + ": nach reload() 20/20 byte-gleich, Einstellungen ok");

            if (engine != WebTestSite.Engine.FIREFOX) {
                // Chromium und WebKit lehnen in Playwright nichts ab (CDP-Override ohne Wirkung auf IndexedDB).
                quota(page, engine, "injected", "nur Früherkennung mit vorgegebener Quota");
                return;
            }
            // Firefox gewährt je Gruppe mindestens 10 MB; die Nutzlast liegt darüber.
            quota(page, engine, "quota:12000000", "Früherkennung, echtes Browser-Kontingent");
            quota(page, engine, "commit:12000000", "QuotaExceededError beim Commit");
        }
    }

    private static void quota(Page page, WebTestSite.Engine engine, String scenario, String label) {
        Map<String, String> result = run(page, scenario);
        assertEquals("QUOTA_EXCEEDED", result.get("result"), result.toString());
        assertEquals("20", result.get("slots"), "kein halb geschriebener Spielstand: " + result);
        String message = page.locator(".kgy-message:not([data-hidden])").textContent();
        assertEquals(true, message.contains("Browser-Speicher voll"), message);
        System.out.println("#5438 " + engine + " " + label + ": " + result.getOrDefault("estimate", "")
                + " Meldung: " + message);
    }

    private static Map<String, String> run(Page page, String scenario) {
        page.navigate(site.url(scenario));
        page.reload();
        page.waitForSelector("#result[data-done]", new Page.WaitForSelectorOptions().setTimeout(60_000));
        Map<String, String> values = new HashMap<>();
        page.locator("#result").textContent().lines().forEach(line -> {
            int split = line.indexOf('=');
            values.put(line.substring(0, split), line.substring(split + 1));
        });
        assertEquals(null, values.get("error"), scenario);
        return values;
    }
}
