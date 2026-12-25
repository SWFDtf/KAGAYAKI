package de.swfdtf.web.platform;

import de.swfdtf.tools.WebPreviewServer;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanz {@code #5490}: Der echte TeaVM-Build der demo-vn ({@code ./gradlew webBuild}) wird über
 * {@link WebPreviewServer} mit Isolations-Headern ausgeliefert, und {@code crossOriginIsolated} ist in Chromium,
 * Firefox und WebKit {@code true}. WebKit ist nicht Safari.
 */
class WebIsolationBrowserTest {

    @Test
    void demoBuildIsCrossOriginIsolatedInAllEngines() throws IOException {
        Path site = WebPages.workDir("demo-vn");
        assumeTrue(Files.isRegularFile(site.resolve("index.html")), "webBuild fehlt: " + site);
        try (WebPreviewServer server = WebPreviewServer.start(site, 0)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate("http://127.0.0.1:" + server.port() + "/index.html");
                BrowserHarness.newGame(page);
                page.waitForSelector("body[data-status]");
                boolean isolated = Boolean.TRUE.equals(page.evaluate("() => self.crossOriginIsolated === true"));
                String sharedBuffer = String.valueOf(page.evaluate("() => typeof SharedArrayBuffer"));
                System.out.printf(Locale.ROOT, "WEB #5490 %s: crossOriginIsolated=%s SharedArrayBuffer=%s%n",
                        engine, isolated, sharedBuffer);
                assertTrue(isolated, engine + ": crossOriginIsolated ist nicht true");
                assertEquals(null, page.getAttribute("body", "data-error"), engine);
                page.close();
            });
        }
    }
}
