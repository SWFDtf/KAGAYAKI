package de.swfdtf.web.save;

import com.microsoft.playwright.Page;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2421}: 50 MB in Chromium, Firefox und WebKit; CRC32C-Ersatz gegen das JDK. */
class SaveBridgeBrowserTest {

    @Test
    void crcReplacementMatchesTheJdk() {
        byte[] data = new byte[10_007];
        new Random(1).nextBytes(data);
        for (int length : new int[] {0, 1, 3, 4, 5, 63, 10_000}) {
            var jdk = new java.util.zip.CRC32C();
            var web = new de.swfdtf.web.sub.java.util.zip.CRC32C();
            jdk.update(data, 7, length);
            web.update(data, 7, length);
            jdk.update(200);
            web.update(200);
            assertEquals(jdk.getValue(), web.getValue(), "Länge " + length);
        }
    }

    @Test
    void fiftyMegabytesRoundTripWithoutBlockingTheMainThread() throws IOException {
        Path dir = WebPages.workDir("save-bridge");
        TeaVmWebBuilder.build(SaveBridgePage.class, dir, "app");
        WebPages.writeIndex(dir, "app", "Speicherbrücke");
        try (WebTestServer server = new WebTestServer(dir)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                page.waitForFunction("() => document.body.dataset.result || document.body.dataset.error",
                        null, new Page.WaitForFunctionOptions().setTimeout(300_000));
                assertEquals(null, page.getAttribute("body", "data-error"), engine);
                String result = page.getAttribute("body", "data-result");
                System.out.println("[#2421 " + engine + "]\n" + result);
                assertTrue(result.contains("indexeddb=ok"), engine + ": " + result);
                result.lines().filter(line -> line.contains("Lücke")).forEach(line -> {
                    int gap = Integer.parseInt(line.replaceAll(".*Lücke (\\d+) ms", "$1"));
                    assertTrue(gap < 250, engine + ": " + line);
                });
            });
        }
    }
}
