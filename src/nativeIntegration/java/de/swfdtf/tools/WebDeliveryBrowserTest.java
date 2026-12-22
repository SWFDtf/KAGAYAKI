package de.swfdtf.tools;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.platform.PrecacheManifest;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Messung der Auslieferung ({@code #5490}, {@code #5466}, {@code #5467}) in echten Browser-Engines.
 *
 * <p>Die Testseite ist eine statische Seite, kein TeaVM-Build. Der Server ist {@link WebPreviewServer}, das
 * Manifest kommt aus {@link WebManifestGenerator}, das Precache-Manifest und der Service Worker aus
 * {@link PrecacheManifest}. Gemessen wird in Chromium, Firefox und WebKit. WebKit ist nicht Safari. Lighthouse
 * wird nicht ausgeführt, die Installierbarkeit wird nur über Manifest-Felder und Icons geprüft.</p>
 */
class WebDeliveryBrowserTest {

    private static final String INDEX = """
            <!DOCTYPE html>
            <html lang="de">
            <head>
            <meta charset="utf-8">
            <title>KAGAYAKI</title>
            <link rel="manifest" href="manifest.webmanifest">
            </head>
            <body><script src="app.js"></script></body>
            </html>
            """;

    private static final String APP = """
            navigator.serviceWorker.register('sw.js');
            fetch('chapters/chapter1/scene.txt')
              .then(r => r.text())
              .then(t => { document.body.dataset.chapter = t.trim(); })
              .catch(() => { document.body.dataset.chapter = 'fehler'; });
            """;

    private static final String CHAPTER = "kapitel-1-geladen";

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"chromium", "firefox", "webkit"})
    void deliveryIsIsolatedInstallableAndOfflineCapable(String engine, @TempDir Path tmp) throws Exception {
        Path site = tmp.resolve("site");
        buildSite(site, tmp);
        try (WebPreviewServer server = WebPreviewServer.start(site, 0);
             Playwright playwright = Playwright.create();
             Browser browser = launch(playwright, engine)) {
            BrowserContext context = browser.newContext();
            Page page = context.newPage();
            List<String> errors = new ArrayList<>();
            page.onPageError(errors::add);
            page.onConsoleMessage(message -> {
                if ("error".equals(message.type())) {
                    errors.add(message.text());
                }
            });
            page.navigate("http://127.0.0.1:" + server.port() + "/index.html");

            boolean isolated = Boolean.TRUE.equals(page.evaluate("() => self.crossOriginIsolated === true"));
            page.evaluate("async () => { await navigator.serviceWorker.ready; return true; }");
            page.reload();
            page.waitForFunction("() => navigator.serviceWorker.controller !== null");

            @SuppressWarnings("unchecked")
            Map<String, Object> manifest = (Map<String, Object>) page.evaluate("""
                    async () => {
                      const m = await (await fetch('manifest.webmanifest')).json();
                      const icons = [];
                      for (const i of m.icons) {
                        const r = await fetch(i.src);
                        icons.push(r.ok && r.headers.get('content-type') === 'image/png' ? i.sizes : 'defekt');
                      }
                      return { name: m.name, display: m.display, theme: m.theme_color, icons: icons,
                               linked: !!document.querySelector('link[rel=manifest]') };
                    }""");

            page.evaluate("async () => { await fetch('chapters/chapter1/scene.txt'); return true; }");
            context.setOffline(true);
            page.reload();
            page.waitForFunction("() => document.body && document.body.dataset.chapter === '" + CHAPTER + "'");
            String chapter = (String) page.evaluate("() => document.body.dataset.chapter");

            System.out.println("#5490/#5466/#5467 " + engine + ": crossOriginIsolated=" + isolated
                    + " manifest.name=" + manifest.get("name") + " display=" + manifest.get("display")
                    + " theme=" + manifest.get("theme") + " icons=" + manifest.get("icons")
                    + " linked=" + manifest.get("linked") + " offline-kapitel=" + chapter
                    + " fehler=" + errors.size());

            assertTrue(isolated, "crossOriginIsolated ist in " + engine + " nicht true");
            assertEquals("standalone", manifest.get("display"));
            assertTrue(Boolean.TRUE.equals(manifest.get("linked")), "Manifest-Link fehlt");
            assertEquals(List.of("192x192", "512x512"), manifest.get("icons"));
            assertEquals(CHAPTER, chapter, "Kapitel 1 lädt offline nicht");
            assertTrue(errors.isEmpty(), "Fehler im Offline-Lauf: " + errors);
            context.close();
        }
    }

    private static void buildSite(Path site, Path tmp) throws IOException {
        Files.createDirectories(site.resolve("chapters/chapter1"));
        Files.createDirectories(site.resolve("assets/chapter1"));
        Files.writeString(site.resolve("index.html"), INDEX, StandardCharsets.UTF_8);
        Files.writeString(site.resolve("app.js"), APP, StandardCharsets.UTF_8);
        Files.writeString(site.resolve("chapters/chapter1/scene.txt"), CHAPTER, StandardCharsets.UTF_8);
        byte[] background = new byte[64 * 1024];
        new Random(5466).nextBytes(background);
        Files.write(site.resolve("assets/chapter1/bg.bin"), background);
        WebManifestGenerator.generate(ProjectDescriptor.createDefault("KAGAYAKI"), tmp, site);
        PrecacheManifest.scan(site).writeTo(site);
    }

    private static Browser launch(Playwright playwright, String engine) {
        BrowserType type = switch (engine) {
            case "firefox" -> playwright.firefox();
            case "webkit" -> playwright.webkit();
            default -> playwright.chromium();
        };
        return type.launch(new BrowserType.LaunchOptions().setHeadless(true));
    }
}
