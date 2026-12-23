package de.swfdtf.web.online;

import de.swfdtf.lsp.RemoteLspBridge;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;

import java.io.IOException;

/** Messung zu {@code #5326}: ein Editor im Browser erhält Diagnosen über WebSocket (ohne Monaco). */
@DisabledIfEnvironmentVariable(named = "CI", matches = "true")
class RemoteEditorBrowserTest {

    @Test
    void browserEditorReceivesDiagnostics() throws IOException {
        try (RemoteLspBridge bridge = new RemoteLspBridge(0);
             WebTestServer server = new WebTestServer(OnlineSite.playground())) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("remote-editor.html") + "?port=" + bridge.port());
                page.waitForSelector("body[data-count]");
                long start = System.nanoTime();
                page.fill("#source", "label start\n    \"Doppelpunkt fehlt\"\n");
                page.waitForSelector("body[data-count]:not([data-count='0'])");
                long millis = (System.nanoTime() - start) / 1_000_000;
                System.out.println("[" + engine + "] #5326 " + millis + " ms: " + page.textContent("#diagnostics"));
                page.fill("#source", "label start:\n    \"ok\"\n");
                page.waitForSelector("body[data-count='0']");
            });
        }
    }
}
