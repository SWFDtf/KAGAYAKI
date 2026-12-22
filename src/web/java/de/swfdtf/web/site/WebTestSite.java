package de.swfdtf.web.site;

import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;
import com.sun.net.httpserver.HttpServer;
import org.teavm.diagnostics.Problem;
import org.teavm.tooling.TeaVMTargetType;
import org.teavm.tooling.TeaVMTool;
import org.teavm.tooling.TeaVMToolException;
import org.teavm.vm.TeaVMOptimizationLevel;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kleine TeaVM-Testseite (WebAssembly GC) samt Server auf 127.0.0.1 für die Browser-Messungen {@code #5437} und
 * {@code #5438}.
 */
public final class WebTestSite implements AutoCloseable {

    /** Die drei gemessenen Browser-Engines. */
    public enum Engine {
        /** Chromium. */
        CHROMIUM,
        /** Firefox. */
        FIREFOX,
        /** WebKit (nicht identisch mit Safari). */
        WEBKIT;

        /**
         * Playwright-Browsertyp.
         *
         * @param playwright Instanz
         * @return Typ
         */
        public BrowserType type(Playwright playwright) {
            return switch (this) {
                case CHROMIUM -> playwright.chromium();
                case FIREFOX -> playwright.firefox();
                case WEBKIT -> playwright.webkit();
            };
        }
    }

    private final HttpServer server;

    private WebTestSite(HttpServer server) {
        this.server = server;
    }

    /**
     * Übersetzt die Testseite und startet den Server.
     *
     * @param mainClass Einstieg der Seite; erhält den URL-Anker als Argument
     * @param body      HTML-Körper
     * @param extra     zusätzliche JavaScript-Dateien (Name auf Inhalt)
     * @return laufende Seite
     * @throws IOException bei Build- oder Serverfehlern
     */
    public static WebTestSite start(Class<?> mainClass, String body, Map<String, byte[]> extra) throws IOException {
        Path dir = Files.createDirectories(Path.of(
                "build", "web-test", mainClass.getSimpleName()));
        TeaVMTool tool = new TeaVMTool();
        tool.setTargetType(TeaVMTargetType.WEBASSEMBLY_GC);
        tool.setMainClass(mainClass.getName());
        tool.setTargetDirectory(dir.toFile());
        tool.setTargetFileName("page.wasm");
        tool.setClassLoader(mainClass.getClassLoader());
        tool.setObfuscated(false);
        tool.setOptimizationLevel(TeaVMOptimizationLevel.SIMPLE);
        tool.setIncremental(false);
        // IndexedDB und addModule sind asynchron; die Java-Schnittstellen blockieren per @Async.
        tool.setAsyncEnabled(true);
        try {
            tool.generate();
        } catch (TeaVMToolException ex) {
            throw new IOException("TeaVM-Build", ex);
        }
        List<Problem> severe = tool.getProblemProvider().getSevereProblems();
        assertTrue(severe.isEmpty(), () -> "TeaVM-Fehler: " + severe.stream()
                .map(p -> p.getText() + " " + Arrays.toString(p.getParams()) + " @ " + p.getLocation())
                .toList());
        byte[] wasm = Files.readAllBytes(dir.resolve("page.wasm"));
        byte[] runtime;
        try (InputStream in = TeaVMTool.class.getClassLoader()
                .getResourceAsStream("org/teavm/backend/wasm/wasm-gc-runtime.js")) {
            runtime = in.readAllBytes();
        }
        byte[] html = ("<!doctype html><html lang=\"de\"><head><meta charset=\"utf-8\"><title>KAGAYAKI</title></head>"
                + "<body>" + body + "<pre id=\"result\"></pre><script src=\"runtime.js\"></script><script>"
                + "const fail = e => { const r = document.getElementById('result'); r.textContent = 'error=' + e;"
                + " r.dataset.done = '1'; };"
                + "TeaVM.wasmGC.load('page.wasm').then(t => t.exports.main([location.hash.slice(1)])).catch(fail);"
                + "</script></body></html>").getBytes(StandardCharsets.UTF_8);
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.createContext("/", exchange -> {
            String name = exchange.getRequestURI().getPath().substring(1);
            byte[] content = switch (name) {
                case "" -> html;
                case "page.wasm" -> wasm;
                case "runtime.js" -> runtime;
                default -> extra.get(name);
            };
            try (exchange) {
                if (content == null) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
                exchange.getResponseHeaders().add("Content-Type", name.isEmpty() ? "text/html; charset=utf-8"
                        : name.endsWith(".wasm") ? "application/wasm" : "text/javascript");
                exchange.sendResponseHeaders(200, content.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(content);
                }
            }
        });
        server.start();
        return new WebTestSite(server);
    }

    /**
     * Adresse der Seite.
     *
     * @param scenario Argument für {@code main}
     * @return URL
     */
    public String url(String scenario) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/#" + scenario;
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
