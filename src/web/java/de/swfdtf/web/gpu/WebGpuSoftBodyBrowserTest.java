package de.swfdtf.web.gpu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Page;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #3819}: exportierte WebGPU-Demo mit 10 000 Softbody-Partikeln bei mindestens 60 FPS. */
class WebGpuSoftBodyBrowserTest {

    @Test
    void tenThousandParticlesRunAtSixtyFramesPerSecond() throws IOException {
        Path dir = WebPages.workDir("webgpu-softbody");
        WebGpuPhysicsExport.export(new WebGpuPhysicsExport.Scene(100, 100, 8, 4, 1e-7), dir);
        try (WebTestServer server = new WebTestServer(dir)) {
            WebGpuSupport.forEachWebGpuEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                page.waitForFunction("() => document.body.dataset.result || document.body.dataset.error",
                        null, new Page.WaitForFunctionOptions().setTimeout(120_000));
                assertEquals(null, page.getAttribute("body", "data-error"), engine);
                String result = page.getAttribute("body", "data-result");
                System.out.println("[#3819 " + engine + "] " + result);
                JsonObject json = JsonParser.parseString(result).getAsJsonObject();
                assertEquals(10_000, json.get("particles").getAsInt());
                assertTrue(json.get("finite").getAsBoolean(), result);
                assertTrue(json.get("lowest").getAsDouble() < 0.9, "Tuch bewegt sich nicht: " + result);
                assertTrue(json.get("strain").getAsDouble() < 0.25, "Tuch zerreißt: " + result);
                // 59,5: rAF taktet mit 60 Hz, die Messung streut um Bruchteile.
                assertTrue(json.get("fps").getAsDouble() >= 59.5, engine + ": " + result);
            });
        }
    }
}
