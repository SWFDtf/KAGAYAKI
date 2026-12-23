package de.swfdtf.web.online;

import com.microsoft.playwright.Page;
import de.swfdtf.tools.VJavaLinter;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Abnahme von {@code #3323}, {@code #5362} und {@code #6197} in drei Engines. */
@DisabledIfEnvironmentVariable(named = "CI", matches = "true")
class PlaygroundBrowserTest {

    private static final List<String> CASES = List.of(
            "label start:\n    \"Hallo.\"\n",
            "label start:\n    jump nirgends\n",
            "label start:\n    \"a\"\n\nlabel verwaist:\n    \"b\"\n",
            "label start:\n    x \"Wer bin ich?\"\n",
            "label anders:\n    \"Kein Einstieg.\"\n",
            "label start:\n    scene bg wald\n    play music \"fehlt.ogg\"\n    \"a\"\n",
            "label start:\n    \"a\"\n\nlabel start:\n    \"b\"\n",
            "label start\n    \"Doppelpunkt fehlt\"\n",
            "label start:\n    menu:\n        \"Ja\":\n            call weg\n        \"Nein\":\n            \"ok\"\n",
            "default punkte = 0\n\nlabel start:\n    $ punkte += 2\n    \"Stand: [punkte] Äöü\"\n");

    private static final String SHARED = "default n = 41\n\nlabel start:\n    $ n += 1\n"
                    + "    \"Antwort: [n] – grüße 🌸\"\n"
            + "    jump nirgends\n";

    @Test
    void diagnosticsAndSharedLinksMatchDesktop() throws IOException {
        List<String> corpus = new ArrayList<>(CASES);
        try (Stream<Path> walk = Files.walk(Path.of("demo/project"))) {
            for (Path file : walk.filter(f -> f.toString().endsWith(".vjava")
                    && !f.toString().contains("/build/") && !f.toString().contains("/dist/")).sorted().toList()) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                if (!text.contains("@->{")) {
                    corpus.add(text);
                }
            }
        }
        List<String> desktop = new ArrayList<>();
        for (String source : corpus) {
            desktop.add(desktop(source));
        }
        try (WebTestServer server = new WebTestServer(OnlineSite.playground())) {
            BrowserHarness.forEachEngine((engine, page) -> {
                open(page, server.url("playground.html"));
                long findings = 0;
                for (int i = 0; i < corpus.size(); i++) {
                    Object web = page.evaluate("s => window.kagayaki.lint(s)", corpus.get(i));
                    assertEquals(desktop.get(i), web, engine + " Fall " + i);
                    findings += desktop.get(i).lines().count();
                }
                report(engine, "#3323 " + corpus.size() + " Skripte, " + findings + " Diagnosen identisch");
                share(engine, page);
                liveExamples(engine, page, server.url("live-beispiele.html"));
            });
        }
    }

    // #5362: Der geteilte Link öffnet in einem frischen Tab denselben Code mit identischer Ausgabe.
    private static void share(String engine, Page page) {
        page.fill("textarea", SHARED);
        page.click(".run");
        String output = page.textContent(".output");
        String diagnostics = page.textContent(".diagnostics");
        page.click(".share");
        String link = page.inputValue(".link");
        try (Page other = page.context().browser().newPage()) {
            open(other, link);
            other.waitForSelector("[data-done]");
            assertEquals(SHARED, other.inputValue("textarea"), engine);
            assertEquals(output, other.textContent(".output"), engine);
            assertEquals(diagnostics, other.textContent(".diagnostics"), engine);
        }
        assertEquals(PlaygroundCore.run(SHARED), output, engine);
        assertFalse(output.isBlank(), engine);
        report(engine, "#5362 Link " + link.length() + " Zeichen, Ausgabe: " + output.strip());
    }

    // #6197: Alle Beispiele der Doku-Seite laufen und liefern dieselbe Ausgabe wie auf der JVM.
    private static void liveExamples(String engine, Page page, String url) {
        open(page, url);
        int examples = page.locator("[data-example]").count();
        for (int i = 0; i < examples; i++) {
            var block = page.locator("[data-example]").nth(i);
            String source = block.locator("textarea").inputValue();
            block.locator(".run").click();
            String output = block.locator(".output").textContent();
            assertEquals(PlaygroundCore.run(source), output, engine + " Beispiel " + i);
            assertFalse(output.isBlank() || output.contains("Fehler:"), engine + " Beispiel " + i + ": " + output);
        }
        report(engine, "#6197 " + examples + " Beispiele ausgeführt");
    }

    private static void open(Page page, String url) {
        page.navigate(url);
        page.waitForSelector("body[data-ready]");
    }

    private static String desktop(String source) throws IOException {
        Path temp = Files.createTempDirectory("playground-ref");
        Path project = Files.createDirectory(temp.resolve("playground"));
        Path script = project.resolve(PlaygroundCore.SCRIPT);
        try {
            Files.writeString(script, source, StandardCharsets.UTF_8);
            return PlaygroundCore.format(VJavaLinter.lint(project).issues());
        } finally {
            try (Stream<Path> walk = Files.walk(temp)) {
                walk.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    private static void report(String engine, String text) {
        System.out.println("[" + engine + "] " + text);
    }
}
