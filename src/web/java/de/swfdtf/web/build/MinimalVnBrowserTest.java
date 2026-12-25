package de.swfdtf.web.build;

import com.microsoft.playwright.Page;
import de.swfdtf.tools.WasmSizeProfiler;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5547} (Minimalprojekt unter 4 MB gzip, Keep-Regeln aus den Skriptblöcken) und {@code #5546}
 * (Bericht nennt die zehn größten Klassen mit Byte-Anteil und zeigt eine Treemap) in drei Engines.
 */
class MinimalVnBrowserTest {

    private static final String SCRIPT = """
            define e = Character("Erzähler")

            @->{
                public static class Held implements java.io.Serializable {
                    public String ort = "Zwergenhaus";
                    public int tage = 7;
                }
            }<<

            label start:
                @->{
                    state.set("held", new Held());
                }<<
                e "Ort: [held.ort], Tage: [held.tage]"
                return
            """;

    private static Path root;

    @BeforeAll
    static void buildMinimalProject() throws IOException {
        root = WebPages.workDir("minimal-vn").toAbsolutePath();
        Path project = Files.createDirectories(root.resolve("source"));
        Files.writeString(project.resolve("main.vjava"), SCRIPT, StandardCharsets.UTF_8);
        Files.writeString(project.resolve("project.vjava.json"),
                "{\"title\":\"Mini\",\"entryLabel\":\"start\"}", StandardCharsets.UTF_8);
        WebBuild.main(new String[] {root.toString(), project.toString()});
    }

    @Test
    void minimalBundleStaysUnderFourMegabytesAndRuns() throws IOException {
        Path wasm = root.resolve("demo-vn/demo-vn.wasm");
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(packed)) {
            gzip.write(Files.readAllBytes(wasm));
        }
        System.out.printf(Locale.ROOT, "WEB #5547 minimal: %d B roh, %d B gzip%n", Files.size(wasm), packed.size());
        assertTrue(packed.size() < 4 * 1024 * 1024, packed.size() + " B");
        // Ungenutzter Engine-Code fehlt: kein Studio, keine Werkzeuge.
        List<String> classes = WasmSizeProfiler.analyze(Files.readAllBytes(wasm)).classes().stream()
                .map(WasmSizeProfiler.Entry::name).toList();
        assertEquals(List.of(), classes.stream().filter(c -> c.startsWith("de.swfdtf.tools.")).toList());

        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(root.resolve("demo-vn"))) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                page.waitForFunction("() => document.body.dataset.error"
                        + " || document.body.dataset.status === 'WAITING_DIALOGUE'");
                String text = page.innerText("#app");
                assertTrue(text.contains("Ort: Zwergenhaus, Tage: 7"), engine + ": " + text);
                System.out.println("WEB #5547 " + engine + ": " + text.replace('\n', ' '));
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    @Test
    void sizeReportNamesTenLargestClassesWithShare() throws IOException {
        WasmSizeProfiler.Report report =
                WasmSizeProfiler.analyze(Files.readAllBytes(root.resolve("demo-vn/demo-vn.wasm")));
        assertEquals(10, report.largestClasses(10).size());
        assertTrue(report.largestClasses(10).stream().allMatch(e -> e.bytes() > 0 && e.share() > 0));
        assertEquals(report.codeBytes(), report.classes().stream().mapToLong(WasmSizeProfiler.Entry::bytes).sum());
        report.largestClasses(10).forEach(e -> System.out.printf(Locale.ROOT, "WEB #5546 %s %d B %.2f %%%n",
                e.name(), e.bytes(), e.share()));
        Path html = root.resolve("demo-vn-work");
        assertTrue(Files.exists(html.resolve("size-report.html")));
        try (WebTestServer server = new WebTestServer(html)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("size-report.html"));
                assertEquals(10, page.querySelectorAll("#top tr.row").size(), engine);
                assertTrue(page.querySelectorAll("svg rect").size() > 10, engine);
                page.screenshot(new Page.ScreenshotOptions().setPath(html.resolve(engine + "-treemap.png")));
                System.out.println("WEB #5546 " + engine + ": " + page.querySelectorAll("svg rect").size()
                        + " Treemap-Flächen");
            });
        }
    }
}
