package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.game.GameCanvas;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaCompileException;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Eigene {@code .java}-Dateien in vpak-, Stream- und JAR-Export; gespielt wird ohne {@code jdk.compiler}. */
class OwnJavaExportTest {

    @TempDir
    Path dir;

    private static final String SCRIPT = """
            @Java import {Kampf, werte.Gegner, werte.Beute, werte.Art}

            label start:
                $ x = Kampf.angriff(5)
                $ wolf = Gegner("Wolf", 30, Art.BOSS)
                $ beute = Beute("Gold", 3)
                @->{
                    state.set("block", 40 + 2);
                }<<
                "Eins [x] [wolf.info()] [beute.text()] [Kampf.siege()] [block]"
                $ y = Kampf.angriff(1)
                "Zwei [wolf.info()] [beute.text()] [Kampf.siege()] [y]"
                $ z = Kampf.angriff(2)
                "Drei [wolf.info()] [beute.text()] [Kampf.siege()] [z]"
                return
            """;

    private static final String KAMPF = """
            import de.swfdtf.game.*;
            import java.util.function.IntUnaryOperator;

            public class Kampf {
                @Save private int siege;
                private final IntUnaryOperator doppelt = this::verdoppeln;

                @VJava public int angriff(int wert) { siege++; return doppelt.applyAsInt(wert); }
                @VJava public int siege() { return siege; }
                private int verdoppeln(int wert) { return wert * 2; }
            }
            """;

    private static final String GEGNER = """
            package werte;

            import de.swfdtf.game.*;

            public class Gegner {
                public final String name;
                int leben;
                Art art;

                public Gegner(String name, int leben, Art art) {
                    this.name = name;
                    this.leben = leben;
                    this.art = art;
                }

                @VJava public String info() { return name + " " + leben + " " + art; }
            }
            """;

    private static final String BEUTE = """
            package werte;

            import de.swfdtf.game.*;

            public record Beute(String ding, int anzahl) {
                @VJava public String text() { return anzahl + "x " + ding; }
            }
            """;

    private static final String ART = """
            package werte;

            public enum Art { NORMAL, BOSS }
            """;

    private Path project() throws IOException {
        Path project = dir.resolve("projekt");
        write(project, "project.vjava.json", "{\"title\": \"Test\", \"entryLabel\": \"start\"}");
        write(project, "main.vjava", SCRIPT);
        write(project, "Kampf.java", KAMPF);
        write(project, "werte/Gegner.java", GEGNER);
        write(project, "werte/Beute.java", BEUTE);
        write(project, "werte/Art.java", ART);
        // Auch in mitgelieferten Ordnern darf kein Quelltext liegen bleiben.
        write(project, "assets/Notiz.java", "class Notiz { }");
        return project;
    }

    private static void write(Path root, String path, String content) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private static final List<String> EXPECTED = List.of(
            "Eins 10 Wolf 30 BOSS 3x Gold 1 42",
            "Zwei Wolf 30 BOSS 3x Gold 2 2",
            "Drei Wolf 30 BOSS 3x Gold 3 4",
            "geladen",
            "Zwei Wolf 30 BOSS 3x Gold 2 2",
            "Drei Wolf 30 BOSS 3x Gold 3 4");

    @Test
    void vpakLaeuftOhneCompilerUndOhneQuelltext() throws Exception {
        Path out = dir.resolve("vpak");
        StandaloneBuilder.build(project(), out, null);
        try (var vpak = VpakResourceProvider.open(out.resolve("game.vpak"), "")) {
            assertNoSource(vpak.listPaths());
        }
        assertEquals(EXPECTED, playWithoutCompiler(out));
    }

    @Test
    void jarMitUndOhneObfuskierenLaeuftOhneCompiler() throws Exception {
        for (boolean obfuscate : new boolean[] {false, true}) {
            Path out = dir.resolve("jar" + obfuscate);
            StandaloneBuilder.build(project(), out, null, StandaloneBuilder.ExportProfile.RELEASE, 0,
                    new StandaloneBuilder.JarOptions(obfuscate, false));
            try (JarFile jar = new JarFile(out.resolve("game.jar").toFile())) {
                assertNoSource(jar.stream().map(e -> e.getName()).toList());
            }
            assertEquals(EXPECTED, playWithoutCompiler(out), "obfuscate=" + obfuscate);
        }
    }

    @Test
    void streamingPaketEnthaeltKlassenStattQuelltext() throws Exception {
        Path out = dir.resolve("stream");
        VpakStreamPackager.build(project(), out, "https://example.invalid/x", List.of());
        // Wie beim Spieler: der Installer packt die Gruppe in einen Ordner aus, der ohne Quelltext startet.
        Path installed = Files.createDirectories(dir.resolve("installiert"));
        try (VpakV3Archive archive = VpakV3Archive.open(out.resolve("bootstrap.vpak"))) {
            for (VpakV3Writer.EntryInfo entry : archive.entries()) {
                write(installed, entry.path(), "");
                Files.write(installed.resolve(entry.path()), archive.read(entry.path()));
            }
        }
        try (Stream<Path> files = Files.walk(installed)) {
            assertNoSource(files.map(Path::toString).toList());
        }
        assertEquals(EXPECTED, playWithoutCompiler(installed));
    }

    @Test
    void bibliothekenNurMitFreischaltung() throws Exception {
        Path project = project();
        Path classes = Files.createDirectories(dir.resolve("libsrc"));
        write(classes, "extern/Gruss.java",
                "package extern; public class Gruss { public static String hallo() { return \"Hallo\"; } }");
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "21", "-d",
                classes.toString(), classes.resolve("extern/Gruss.java").toString()));
        Files.createDirectories(project.resolve("lib"));
        try (var jar = new java.util.jar.JarOutputStream(Files.newOutputStream(project.resolve("lib/gruss.jar")))) {
            jar.putNextEntry(new java.util.jar.JarEntry("extern/Gruss.class"));
            jar.write(Files.readAllBytes(classes.resolve("extern/Gruss.class")));
        }
        Path closed = dir.resolve("zu");
        StandaloneBuilder.build(project, closed, null);
        assertFalse(Files.exists(closed.resolve("lib")));

        write(project, "project.vjava.json",
                "{\"title\": \"Test\", \"entryLabel\": \"start\", \"java\": {\"fullAccess\": true}}");
        write(project, "Kampf.java", KAMPF.replace("return doppelt.applyAsInt(wert);",
                "extern.Gruss.hallo(); return doppelt.applyAsInt(wert);"));
        for (boolean jarExport : new boolean[] {false, true}) {
            Path out = dir.resolve("offen" + jarExport);
            StandaloneBuilder.build(project, out, null, StandaloneBuilder.ExportProfile.RELEASE, 0,
                    jarExport ? new StandaloneBuilder.JarOptions(true, false) : null);
            assertEquals(-1, Files.mismatch(project.resolve("lib/gruss.jar"), out.resolve("lib/gruss.jar")));
            assertEquals(EXPECTED, playWithoutCompiler(out), "jar=" + jarExport);
        }
    }

    @Test
    void verboteneUndFehlerhafteKlassenBrechenDenExportAb() throws Exception {
        Path project = project();
        write(project, "Kampf.java", KAMPF.replace("siege++;", "siege++; new java.io.File(\"x\").delete();"));
        VJavaCompileException forbidden = assertThrows(VJavaCompileException.class,
                () -> StandaloneBuilder.build(project, dir.resolve("a"), null));
        assertTrue(forbidden.getMessage().contains("Kampf.java"), forbidden.getMessage());
        write(project, "Kampf.java", KAMPF.replace("siege++;", "siege++ kaputt"));
        VJavaCompileException broken = assertThrows(VJavaCompileException.class,
                () -> StandaloneBuilder.build(project, dir.resolve("b"), null));
        assertTrue(broken.getMessage().contains("Kampf.java:8"), broken.getMessage());
    }

    @Test
    void projektOhneImportBekommtKeinenZusatzEintrag() throws Exception {
        Path project = dir.resolve("ohne");
        write(project, "project.vjava.json", "{\"title\": \"Test\"}");
        write(project, "main.vjava", "label start:\n    \"Hallo\"\n    return\n");
        // Eine liegengebliebene Datei ohne @Java import wird weder uebersetzt noch gepackt.
        write(project, "Kaputt.java", "class {");
        Path out = dir.resolve("o");
        StandaloneBuilder.build(project, out, null);
        try (var vpak = VpakResourceProvider.open(out.resolve("game.vpak"), "")) {
            assertEquals(List.of("main.vjava", "project.vjava.json"), vpak.listPaths().stream().sorted().toList());
        }
    }

    /** Das mitgelieferte Beispiel samt IDE-Dateien und Test-Ordner, in allen Desktop-Exporten durchgespielt. */
    @Test
    void beispielprojektLaeuftAlsVpakUndJar() throws Exception {
        Path project = dir.resolve("beispiel");
        try (Stream<Path> files = Files.walk(Path.of("demo", "java-beispiel"))) {
            for (Path from : files.filter(Files::isRegularFile).toList()) {
                Path to = project.resolve(Path.of("demo", "java-beispiel").relativize(from).toString());
                Files.createDirectories(to.getParent());
                Files.copy(from, to);
            }
        }
        IdeSetup.run(project, new java.io.PrintStream(java.io.OutputStream.nullOutputStream()));
        write(project, "test/KampfTest.java", "import org.junit.jupiter.api.Test;\nclass KampfTest { }\n");

        List<StandaloneBuilder.JarOptions> formats = new ArrayList<>();
        formats.add(null);
        formats.add(new StandaloneBuilder.JarOptions(false, false));
        formats.add(new StandaloneBuilder.JarOptions(true, true));
        for (StandaloneBuilder.JarOptions format : formats) {
            Path out = dir.resolve("export" + formats.indexOf(format));
            StandaloneBuilder.build(project, out, null, StandaloneBuilder.ExportProfile.RELEASE, 0, format);
            List<String> packed;
            if (format == null) {
                try (var vpak = VpakResourceProvider.open(out.resolve("game.vpak"), "")) {
                    packed = vpak.listPaths();
                }
            } else {
                try (JarFile jar = new JarFile(out.resolve("game.jar").toFile())) {
                    packed = jar.stream().map(e -> e.getName()).toList();
                }
            }
            assertNoSource(packed);
            assertTrue(packed.stream().noneMatch(p -> p.contains("gradle") || p.startsWith("test/")),
                    packed.toString());
            assertTrue(Files.readString(out.resolve("run_game.sh"))
                    .contains("-cp \"$JAR_FILE\" de.swfdtf.StandaloneMain --standalone ."));
            assertEquals(List.of("Ein Wolf springt aus dem Gebuesch.",
                    "Du triffst den Wolf. Er hat noch 25 Lebenspunkte.", "Im Rucksack liegen 1 Dinge.",
                    "Vor dir ist ein verschlossenes Tor. Ein Minispiel oeffnet es.",
                    "Du hast 3 Treffer. Das Tor springt auf.", "Ende der Demo. Deine Lebenspunkte: 95."),
                    playWithoutCompiler(out), String.valueOf(format));
        }
        Path stream = dir.resolve("beispiel-stream");
        VpakStreamPackager.build(project, stream, "https://example.invalid/x", List.of());
        try (VpakV3Archive archive = VpakV3Archive.open(stream.resolve("bootstrap.vpak"))) {
            List<String> packed = archive.entries().stream().map(VpakV3Writer.EntryInfo::path).toList();
            assertNoSource(packed);
            assertTrue(packed.stream().noneMatch(p -> p.contains("gradle") || p.startsWith("test/")),
                    packed.toString());
        }
    }

    private static void assertNoSource(List<String> paths) {
        assertTrue(paths.stream().noneMatch(p -> p.endsWith(".java")), paths.toString());
    }

    private List<String> playWithoutCompiler(Path out) throws Exception {
        Path result = Files.createTempFile(dir, "lauf", ".txt");
        Path log = Files.createTempFile(dir, "lauf", ".log");
        List<String> command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "--limit-modules", "java.base,java.logging,java.desktop,java.sql,java.naming,java.management,"
                        + "java.net.http,java.compiler,jdk.unsupported",
                "-cp", System.getProperty("java.class.path"), Player.class.getName(),
                out.toString(), result.toString()));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        assertTrue(process.waitFor(120, TimeUnit.SECONDS), "haengt");
        assertEquals(0, process.exitValue(), Files.readString(log));
        return Files.readAllLines(result);
    }

    /** Spielt ein exportiertes Spiel wie der Standalone-Start: Engine, Archiv, Coordinator. */
    public static final class Player {
        private Player() {
        }

        public static void main(String[] args) throws Exception {
            if (ToolProvider.getSystemJavaCompiler() != null) {
                throw new IllegalStateException("jdk.compiler ist noch da");
            }
            Path game = Path.of(args[0]);
            GameRuntimeCoordinator coordinator = new GameRuntimeCoordinator();
            List<String> lines = new ArrayList<>();
            try (EngineApplication app = new EngineApplication(
                    EngineConfig.builder().projectDir(game).headless(true).build(), null, coordinator)) {
                coordinator.init(app, true);
                ScriptSession session = coordinator.getSession();
                ScriptRuntime runtime = session.getRuntime();
                EngineAPI api = app.getApi();
                session.start();
                lines.add(runtime.getActiveDialogue().interpolatedText());
                if (lines.get(0).startsWith("Ein Wolf")) {
                    playSample(session, lines);
                    Files.write(Path.of(args[1]), lines);
                    System.exit(0);
                }
                session.advance();
                lines.add(runtime.getActiveDialogue().interpolatedText());
                session.quickSave();
                session.advance();
                lines.add(runtime.getActiveDialogue().interpolatedText());
                session.quickLoad();
                lines.add("geladen");
                lines.add(runtime.getActiveDialogue().interpolatedText());
                session.advance();
                lines.add(runtime.getActiveDialogue().interpolatedText());
                api.requestQuit();
            }
            Files.write(Path.of(args[1]), lines);
            System.exit(0);
        }

        /** Alle Zeilen; beim Warten auf das Minispiel wird ueber {@code @Draw} dreimal geklickt. */
        private static void playSample(ScriptSession session, List<String> lines) {
            ScriptRuntime runtime = session.getRuntime();
            for (int step = 0; step < 50 && runtime.getStatus() != ScriptRuntime.Status.ENDED; step++) {
                if (runtime.getStatus() == ScriptRuntime.Status.PAUSING) {
                    runtime.gameDrawers().forEach(drawer -> drawer.draw().accept(click()));
                    session.update(0.1);
                } else {
                    session.advance();
                }
                if (runtime.getActiveDialogue() != null) {
                    String line = runtime.getActiveDialogue().interpolatedText();
                    if (!lines.get(lines.size() - 1).equals(line)) {
                        lines.add(line);
                    }
                }
            }
        }

        private static GameCanvas click() {
            return (GameCanvas) Proxy.newProxyInstance(GameCanvas.class.getClassLoader(),
                    new Class<?>[] {GameCanvas.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "width" -> 1920.0;
                        case "height" -> 1080.0;
                        case "clicked" -> true;
                        case "pressed" -> false;
                        case "mouseX", "mouseY" -> 0.0;
                        default -> null;
                    });
        }
    }
}
