package de.swfdtf.web.simd;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Page;
import de.swfdtf.tools.WebPreviewServer;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #5518}: 64 Stimmen in unter 1 ms je 10-ms-Block, Ergebnis gleich der skalaren Referenz. */
class SimdMixerBrowserTest {

    @Test
    void mixes64VoicesInUnderOneMillisecondPerBlock() throws IOException {
        Path dir = WebPages.workDir("simd-mixer");
        TeaVmWebBuilder.build(SimdMixerPage.class, dir, "app");
        WebPages.writeIndex(dir, "app", "SIMD-Mixer");
        List<String> engines = new ArrayList<>();
        try (WebPreviewServer server = WebPreviewServer.start(dir, 0)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate("http://127.0.0.1:" + server.port() + "/index.html");
                page.waitForFunction("() => document.body.dataset.result || document.body.dataset.error",
                        null, new Page.WaitForFunctionOptions().setTimeout(120_000));
                assertEquals(null, page.getAttribute("body", "data-error"), engine);
                JsonObject result = JsonParser.parseString(page.getAttribute("body", "data-result"))
                        .getAsJsonObject();
                System.out.println("WEB #5518 " + engine + ": " + result);
                assertTrue(result.get("peak").getAsDouble() > 0.01, engine + ": Stille");
                assertTrue(result.get("error").getAsDouble() < 1e-3, engine + ": Abweichung " + result);
                assertTrue(result.get("slowest").getAsDouble() < 1.0, engine + ": " + result);
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }
}
