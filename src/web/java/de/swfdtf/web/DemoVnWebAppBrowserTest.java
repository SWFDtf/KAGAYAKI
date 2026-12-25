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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Installierbare Web-App der demo-vn: Manifest, Icons, Service Worker (offline) und Mobil-Viewports. */
class DemoVnWebAppBrowserTest {

    @Test
    void manifestIconsAndHeadTagsAreServed() throws IOException {
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(WebPages.workDir("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForSelector("#app button");
                assertTrue((boolean) page.evaluate("() => !!document.querySelector('link[rel=manifest]')"), engine);
                assertTrue((boolean) page.evaluate("() => !!document.querySelector('link[rel=apple-touch-icon]')"),
                        engine);
                assertEquals("yes", page.getAttribute("meta[name=apple-mobile-web-app-capable]", "content"), engine);

                @SuppressWarnings("unchecked")
                Map<String, Object> manifest = (Map<String, Object>) page.evaluate("""
                        async () => {
                          const m = await (await fetch('manifest.webmanifest')).json();
                          const icons = [];
                          for (const i of m.icons) {
                            const r = await fetch(i.src);
                            const png = r.ok && r.headers.get('content-type') === 'image/png';
                            icons.push(i.sizes + ' ' + i.purpose + ' ' + png);
                          }
                          const apple = await fetch('apple-touch-icon.png');
                          return { lang: m.lang, display: m.display, theme: m.theme_color, icons: icons,
                                   apple: apple.ok && apple.headers.get('content-type') === 'image/png' };
                        }""");
                assertEquals("standalone", manifest.get("display"), engine);
                assertEquals("de", manifest.get("lang"), engine);
                assertEquals(List.of("192x192 any maskable true", "512x512 any maskable true"),
                        manifest.get("icons"), engine);
                assertEquals(Boolean.TRUE, manifest.get("apple"), engine + ": apple-touch-icon");
                assertEquals(page.getAttribute("meta[name=theme-color]", "content"), manifest.get("theme"), engine);
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    @Test
    void serviceWorkerKeepsTheGamePlayableOffline() throws IOException {
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(WebPages.workDir("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForSelector("#app button");
                page.evaluate("async () => { await navigator.serviceWorker.ready; return true; }");
                page.reload();
                page.waitForFunction("() => navigator.serviceWorker.controller !== null");
                BrowserHarness.newGame(page);
                page.waitForSelector("#app button");

                page.context().setOffline(true);
                page.reload();
                BrowserHarness.newGame(page);
                page.waitForSelector("#app button");
                String before = page.innerText("#app");
                page.click("#app button");
                page.waitForFunction("(text) => document.getElementById('app').innerText !== text", before);
                assertNotEquals(before, page.innerText("#app"), engine + ": offline weiterspielen");
                page.context().setOffline(false);
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    @Test
    @SuppressWarnings("unchecked")
    void phonePortraitAndLandscapeKeepControlsInsideTheViewport() throws IOException {
        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(WebPages.workDir("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, unused) -> {
                for (int[] size : new int[][] {{320, 568}, {390, 844}, {844, 390}}) {
                    try (BrowserContext context = unused.context().browser().newContext(
                            new Browser.NewContextOptions().setHasTouch(true).setViewportSize(size[0], size[1]))) {
                        Page page = context.newPage();
                        BrowserHarness.mute(page);
                        page.navigate(server.url("index.html"));
                        BrowserHarness.newGame(page);
                        page.waitForSelector("#app button");
                        for (int i = 0; i < 400 && !"WAITING_MENU".equals(page.getAttribute("body", "data-status"));
                             i++) {
                            if ("WAITING_INPUT".equals(page.getAttribute("body", "data-status"))) {
                                tap(page, "#app button");
                            } else {
                                page.touchscreen().tap(size[0] / 2.0, size[1] - 46);
                            }
                            page.waitForSelector("#app button");
                        }
                        page.waitForTimeout(300);
                        String where = engine + " " + size[0] + "x" + size[1];
                        assertEquals("WAITING_MENU", page.getAttribute("body", "data-status"), where);
                        boolean overflow = (boolean) page.evaluate(
                                "() => document.documentElement.scrollWidth > innerWidth + 1");
                        assertFalse(overflow, where + ": kein horizontaler Überlauf");
                        List<String> outside = (List<String>) page.evaluate("""
                                () => Array.from(document.querySelectorAll('#app button, nav button'))
                                  .map(b => ({ b, r: b.getBoundingClientRect() }))
                                  .filter(({ r }) => r.left < 0 || r.top < 0 || r.right > innerWidth
                                    || r.bottom > innerHeight || r.height < 44)
                                  .map(({ b }) => b.textContent)""");
                        assertTrue(outside.isEmpty(), where + ": außerhalb oder zu klein " + outside);
                    }
                }
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    private static void tap(Page page, String selector) {
        BoundingBox box = page.locator(selector).first().boundingBox();
        page.touchscreen().tap(box.x + box.width / 2, box.y + box.height / 2);
    }
}
