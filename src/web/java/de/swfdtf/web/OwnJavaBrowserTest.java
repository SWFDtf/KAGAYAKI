package de.swfdtf.web;

import com.microsoft.playwright.Page;
import de.swfdtf.web.build.WebBuild;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Eigene {@code .java}-Dateien im Web-Build: Aufruf, Objekte, {@code await}, {@code @Save}, Rollback, Fehler. */
class OwnJavaBrowserTest {

    private static final String SCRIPT = """
            @Java import {Kampf, werte.Gegner, werte.Beute, werte.Art}

            label start:
                $ x = Kampf.angriff(5)
                $ wolf = Gegner("Wolf", 30, Art.BOSS)
                $ beute = Beute("Gold", 3)
                $ liste = [wolf]
                "Eins [x] [wolf.info()] [beute.text()] [Kampf.siege()] [Kampf.summe(1, 2, 3)] [Gegner.art('a')]"
                $ y = Kampf.angriff(1)
                wolf.treffer(10)
                "Zwei [wolf.info()] [wolf.name] [Kampf.siege()] [y]"
                $ z = await Kampf.warten()
                "Drei [z] [wolf.info()] [Kampf.siege()]"
                $ q = Kampf.angriff(2)
                "Vier [Kampf.siege()] [q] [Kampf.geladen()] [beute.text()]"
                return
            """;

    private static final String KAMPF = """
            import de.swfdtf.game.*;
            import java.util.*;

            public class Kampf {
                Game game;
                @Save private int siege;
                @Save private final List<String> verlauf = new ArrayList<>();
                private Await<String> offen;
                private int bilder;
                private int geladen;

                @VJava public int angriff(int wert) { siege++; verlauf.add("+" + wert); return wert * 2; }
                @VJava public int siege() { return siege == verlauf.size() ? siege : -1; }
                @VJava public int geladen() { return geladen; }
                @VJava public int summe(int... werte) { return Arrays.stream(werte).sum(); }
                @VJava public Await<String> warten() { bilder = 0; offen = new Await<>(); return offen; }

                @EveryFrame private void tick() {
                    if (offen != null && ++bilder > 3) {
                        offen.complete("fertig");
                    }
                }

                @OnLoad private void nachLaden() { geladen = 1; }
            }
            """;

    private static final String GEGNER = """
            package werte;

            import de.swfdtf.game.*;

            public class Gegner {
                public final String name;
                private int leben;
                private Art art;

                public Gegner(String name, int leben, Art art) {
                    this.name = name;
                    this.leben = leben;
                    this.art = art;
                }

                @VJava public void treffer(int n) { leben -= n; }
                @VJava public String info() { return name + " " + leben + " " + art; }
                @VJava public static String art(String a) { return "Art " + a; }
            }
            """;

    private static final String BEUTE = """
            package werte;

            import de.swfdtf.game.*;

            public record Beute(String ding, int anzahl) {
                @VJava public String text() { return anzahl + "x " + ding; }
            }
            """;

    private static Path project(String name, String script, String kampf, boolean fullAccess) throws IOException {
        Path project = WebPages.workDir(name).toAbsolutePath().resolve("source");
        write(project, "project.vjava.json", "{\"title\": \"Java " + name + "\", \"entryLabel\": \"start\""
                + (fullAccess ? ", \"java\": {\"fullAccess\": true}" : "") + "}");
        write(project, "main.vjava", script);
        write(project, "Kampf.java", kampf);
        write(project, "werte/Gegner.java", GEGNER);
        write(project, "werte/Beute.java", BEUTE);
        write(project, "werte/Art.java", "package werte;\npublic enum Art { NORMAL, BOSS }\n");
        write(project, "assets/Notiz.java", "class Notiz { }");
        return project;
    }

    private static void write(Path root, String path, String content) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private static Path build(Path project) throws IOException {
        Path out = project.resolveSibling("web");
        WebBuild.main(new String[] {out.toString(), project.toString()});
        return out.resolve("demo-vn");
    }

    private static void expect(Page page, String text) {
        page.waitForFunction("t => document.querySelector('#app p')?.textContent === t", text);
    }

    private static void next(Page page) {
        page.click("#app button:has-text('Weiter')");
    }

    @Test
    void callsAwaitSavesAndRollbackInTheBrowser() throws IOException {
        Path site = build(project("own-java", SCRIPT, KAMPF, false));
        try (var walk = Files.walk(site)) {
            assertFalse(walk.anyMatch(p -> p.toString().endsWith(".java")), "Quelltext ausgeliefert");
        }
        String eins = "Eins 10 Wolf 30 BOSS 3x Gold 1 6 Art a";
        String zwei = "Zwei Wolf 20 BOSS Wolf 2 2";
        String drei = "Drei fertig Wolf 20 BOSS 2";
        try (WebTestServer server = new WebTestServer(site)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                expect(page, eins);
                next(page);
                expect(page, zwei);
                page.click("nav button:has-text('Speichern')");
                page.waitForSelector("body[data-saved=SAVED]");
                next(page);
                expect(page, drei);
                next(page);
                expect(page, "Vier 3 4 0 3x Gold");

                // Zurueck: @Save-Werte und Objekte gehen mit, der naechste Angriff zaehlt nicht doppelt.
                page.click("button[aria-label='Schritt zurück']");
                expect(page, drei);
                page.click("button[aria-label='Schritt zurück']");
                expect(page, zwei);
                page.click("button[aria-label='Schritt zurück']");
                expect(page, eins);
                next(page);
                expect(page, zwei);

                page.reload();
                BrowserHarness.newGame(page);
                expect(page, eins);
                page.click("nav button:has-text('Laden')");
                page.waitForSelector("body[data-loaded=true]");
                expect(page, zwei);
                next(page);
                expect(page, drei);
                next(page);
                expect(page, "Vier 3 4 1 3x Gold");
                assertEquals(null, page.getAttribute("body", "data-error"), engine);
            });
        }
    }

    /** {@code demo/java-beispiel} samt Test-Ordner, einschliesslich {@code @Draw}-Minispiel. */
    @Test
    void sampleProjectRunsInTheBrowser() throws IOException {
        Path root = WebPages.workDir("own-java-beispiel").toAbsolutePath();
        Path sample = Path.of("demo", "java-beispiel");
        try (var walk = Files.walk(sample)) {
            for (Path from : walk.filter(Files::isRegularFile).toList()) {
                write(root.resolve("source"), sample.relativize(from).toString(), Files.readString(from));
            }
        }
        write(root.resolve("source"), "test/DateiTest.java", "class DateiTest { java.io.File f; }");
        Path site = build(root.resolve("source"));
        Path shots = Files.createDirectories(WebPages.workDir("../web-shots").toAbsolutePath().normalize());
        try (WebTestServer server = new WebTestServer(site)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.setViewportSize(1280, 720);
                page.navigate(server.url("index.html"));
                BrowserHarness.newGame(page);
                expect(page, "Ein Wolf springt aus dem Gebuesch.");
                next(page);
                expect(page, "Du triffst den Wolf. Er hat noch 25 Lebenspunkte.");
                next(page);
                expect(page, "Im Rucksack liegen 1 Dinge.");
                next(page);
                expect(page, "Vor dir ist ein verschlossenes Tor. Ein Minispiel oeffnet es.");
                next(page);
                page.waitForFunction("() => document.body.dataset.status === 'PAUSING'");
                page.waitForTimeout(500);
                page.screenshot(new Page.ScreenshotOptions().setPath(shots.resolve("beispiel-" + engine + ".png")));
                for (int i = 0; i < 3; i++) {
                    page.mouse().click(640, 360);
                    page.waitForTimeout(300);
                }
                expect(page, "Du hast 3 Treffer. Das Tor springt auf.");
                next(page);
                expect(page, "Ende der Demo. Deine Lebenspunkte: 95.");
            });
        }
    }

    @Test
    void untranslatableJavaStopsTheBuildWithFileAndLine() throws IOException {
        String script = "@Java import {Kampf}\nlabel start:\n    \"[Kampf.geladen()]\"\n    return\n";
        String header = "import de.swfdtf.game.*;\n\npublic class Kampf {\n";
        Path broken = project("own-java-syntax", script, header + "    @VJava public int geladen() { return x; }\n}\n",
                false);
        RuntimeException compile = assertThrows(RuntimeException.class, () -> build(broken));
        assertTrue(compile.getMessage().contains("Kampf.java:4"), compile.getMessage());

        Path file = project("own-java-datei", script,
                header + "    @VJava public int geladen() { new java.io.File(\"x\"); return 0; }\n}\n", true);
        RuntimeException forbidden = assertThrows(RuntimeException.class, () -> build(file));
        assertTrue(forbidden.getMessage().contains("Kampf.java:4"), forbidden.getMessage());

        Path missing = project("own-java-netz", script, header
                + "    @VJava public int geladen() {\n"
                + "        return java.net.http.HttpClient.newHttpClient().hashCode();\n    }\n}\n", true);
        RuntimeException teavm = assertThrows(RuntimeException.class, () -> build(missing));
        assertTrue(teavm.getMessage().startsWith("Diese eigenen Java-Dateien lassen sich nicht")
                && teavm.getMessage().contains("Kampf.java:5"), teavm.getMessage());
    }
}
