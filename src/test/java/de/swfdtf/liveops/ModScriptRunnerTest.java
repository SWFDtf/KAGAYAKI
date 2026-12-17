package de.swfdtf.liveops;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Timeout(value = 60, unit = TimeUnit.SECONDS)
class ModScriptRunnerTest {

    @TempDir
    Path tmp;

    private final AtomicInteger requests = new AtomicInteger();
    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            requests.incrementAndGet();
            exchange.sendResponseHeaders(200, 2);
            exchange.getResponseBody().write("ok".getBytes());
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private ModScriptRunner runner(String capabilities, String body) throws Exception {
        Path dir = ModTestSupport.mod(tmp, "netmod" + Math.abs((capabilities + body).hashCode()),
                "capabilities = \"" + capabilities + "\"\n",
                Map.of("mod.vjava", "label start:\n    " + body + "\n    return\n"));
        String toml = java.nio.file.Files.readString(dir.resolve("mod.toml"));
        return new ModScriptRunner(ModManifest.parse("mod.toml", toml), dir, tmp.resolve("data"));
    }

    private String fetchLine() {
        return "$ answer = net.fetch(\"http://127.0.0.1:" + server.getAddress().getPort() + "/\")";
    }

    private static ModCapabilityException capabilityCause(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof ModCapabilityException capability) {
                return capability;
            }
        }
        return null;
    }

    @Test
    void modWithoutNetCapabilityGetsRuntimeErrorOnNetworkAccess() throws Exception {
        ModScriptRunner runner = runner("fs.read", fetchLine());
        RuntimeException error = assertThrows(RuntimeException.class, runner::run);
        ModCapabilityException cause = capabilityCause(error);
        assertNotNull(cause, String.valueOf(error));
        assertEquals(ModCapability.NET, cause.capability());
        assertEquals(0, requests.get());
    }

    @Test
    void modWithNetCapabilityReachesTheServer() throws Exception {
        assertEquals("ok", runner("net", fetchLine()).run().getStateStore().get("answer"));
        assertEquals(1, requests.get());
    }

    @Test
    void fileAccessIsDeniedByDefaultAndConfinedToDataDirectory() throws Exception {
        ModScriptRunner denied = runner("net", "$ x = fs.write(\"a.txt\", \"hi\")");
        assertNotNull(capabilityCause(assertThrows(RuntimeException.class, denied::run)));
        ModScriptRunner escaping = runner("fs.write", "$ x = fs.write(\"../escape.txt\", \"hi\")");
        assertThrows(RuntimeException.class, escaping::run);
        assertEquals(false, java.nio.file.Files.exists(tmp.resolve("escape.txt")));
    }

    @Test
    void embeddedJavaBlocksAreRejected() throws Exception {
        ModScriptRunner runner = runner("", "@->{ int a = 1; }<<");
        assertThrows(SecurityException.class, runner::run);
    }
}
