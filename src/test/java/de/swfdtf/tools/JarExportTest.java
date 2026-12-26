package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.CompiledGameJar;
import de.swfdtf.parser.CompiledScripts;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.SaveValueCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** transformJava und JAR-Export: AST-Gleichheit, Autoplay und Spielstände gegen den {@code .vpak}-Export. */
class JarExportTest {

    private static final String BLOCKS = """
            :: Kode für VN
            @->{
                public static class Held {
                    public String name = "Aiko";
                    public int leben = 3;
                    public Held() { }
                    public int verletzt() { leben = leben - 1; return leben; }
                }
                record Paar(String links, int rechts) { }
            }<<

            define e = Character("Eva")

            label start:
                @->{
                    state.set("held", new Held());
                    Runnable r = () -> state.set("lambda", new Paar("x", 2).toString());
                    r.run();
                }<<
                e "Geheimnis Eins"
                @->{
                    Held h = (Held) state.get("held");
                    state.set("leben", h.verletzt());
                }<<
                e "Geheimnis [leben]"
                menu:
                    "Weiter":
                        e "Geheimnis Drei 🎈"
                e "Ende"
                return
            """;

    @ParameterizedTest
    @ValueSource(strings = {"demo/project", "2d-dem", "3d-dem"})
    void astFromClassesEqualsParsedAst(String project, @TempDir Path temp) throws Exception {
        Path copy = copy(Path.of(project), temp.resolve("p"));
        assertSameAst(copy, false);
        assertSameAst(copy, true);
    }

    @Test
    void hugeScriptsAndTextsStayBelowClassFileLimits(@TempDir Path temp) throws Exception {
        StringBuilder script = new StringBuilder("label start:\n");
        for (int i = 0; i < 6000; i++) {
            script.append("    \"Zeile ").append(i).append(" \\\\u \\\"x\\\"\"\n");
        }
        script.append("    \"").append("ä".repeat(70_000)).append("\"\n");
        for (int i = 0; i < 3000; i++) {
            script.append("\nlabel l").append(i).append(":\n    \"t").append(i).append("\"\n");
        }
        Files.writeString(temp.resolve("main.vjava"), script);
        assertSameAst(temp, false);
        assertSameAst(temp, true);
    }

    @Test
    void transformJavaRewritesOnlyChangedFiles(@TempDir Path temp) throws Exception {
        Path project = Files.createDirectory(temp.resolve("p"));
        Files.writeString(project.resolve("a.vjava"), "label start:\n    \"a\"\n");
        Files.writeString(project.resolve("b.vjava"), "label b:\n    \"b\"\n");
        Path out = temp.resolve("out");
        assertEquals(3, VJavaToJava.write(VJavaToJava.generate(project, false, false), out));
        assertEquals(0, VJavaToJava.write(VJavaToJava.generate(project, false, false), out));
        Files.writeString(project.resolve("a.vjava"), "label start:\n    \"A\"\n");
        assertEquals(1, VJavaToJava.write(VJavaToJava.generate(project, false, false), out));
        Files.delete(project.resolve("b.vjava"));
        VJavaToJava.write(VJavaToJava.generate(project, false, false), out);
        try (Stream<Path> files = Files.walk(out)) {
            assertEquals(2, files.filter(Files::isRegularFile).count());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"demo/project", "2d-dem", "3d-dem"})
    void jarPlaysLikeVpak(String project, @TempDir Path temp) throws Exception {
        Path source = copy(Path.of(project), temp.resolve("p"));
        List<String> expected = playVpak(source, temp.resolve("vpak"));
        assertTrue(expected.size() > ProjectScanner.scan(source).labels().size(), expected.toString());
        assertEquals(expected, playJar(source, temp.resolve("jar"), false, false));
        assertEquals(expected, playJar(source, temp.resolve("obf"), true, true));
    }

    @Test
    void javaBlocksAndSavesAreInterchangeable(@TempDir Path temp) throws Exception {
        Path source = Files.createDirectory(temp.resolve("p"));
        Files.writeString(source.resolve("main.vjava"), BLOCKS);
        List<String> expected = playVpak(source, temp.resolve("vpak"));
        assertEquals(expected, playJar(source, temp.resolve("jar"), false, false));
        assertEquals(expected, playJar(source, temp.resolve("obf"), true, true));

        Path exported = temp.resolve("obf");
        try (CompiledGameJar jar = CompiledGameJar.open(exported.resolve("game.jar"));
             VpakResourceProvider vpak = VpakResourceProvider.open(temp.resolve("vpak/game.vpak"), "")) {
            for (boolean toJar : new boolean[] {true, false}) {
                Path saves = temp.resolve("saves-" + toJar);
                ScriptSession first = toJar ? session(vpakAst(vpak, temp.resolve("vpak")), saves)
                        : jarSession(jar, exported, saves);
                first.start();
                first.getRuntime().advance();
                first.quickSave();
                List<String> rest = transcript(first.getRuntime());
                ScriptSession second = toJar ? jarSession(jar, exported, saves)
                        : session(vpakAst(vpak, temp.resolve("vpak")), saves);
                second.quickLoad();
                assertEquals(rest, transcript(second.getRuntime()));
                assertTrue(rest.toString().contains("\"leben\":2"), rest.toString());
            }
        }

        try (JarFile file = new JarFile(exported.resolve("game.jar").toFile())) {
            for (JarEntry entry : file.stream().toList()) {
                assertFalse(entry.getName().endsWith(".vjava") || entry.getName().endsWith(".java"));
                assertFalse(entry.getName().contains("Script_") || entry.getName().contains("VJavaSnippet"),
                        entry.getName());
                String content = new String(file.getInputStream(entry).readAllBytes(), StandardCharsets.ISO_8859_1);
                assertFalse(content.contains("Geheimnis"), entry.getName());
                assertFalse(content.contains("LineNumberTable") || content.contains("LocalVariableTable")
                        || content.contains("SourceFile"), entry.getName());
                assertFalse(content.contains("VJavaSnippet") && entry.getName().endsWith(".class"),
                        entry.getName());
            }
        }
        assertTrue(Files.isRegularFile(temp.resolve("obf-mapping.txt")));
    }

    private static void assertSameAst(Path project, boolean encrypt) throws Exception {
        Path root = project.toAbsolutePath().normalize();
        Map<String, byte[]> classes = JarExporter.compile(VJavaToJava.generate(root, encrypt, false));
        Path dir = Files.createTempDirectory("aot");
        for (Map.Entry<String, byte[]> entry : classes.entrySet()) {
            Path file = dir.resolve(entry.getKey().replace('.', '/') + ".class");
            Files.createDirectories(file.getParent());
            Files.write(file, entry.getValue());
        }
        VJavaAst.ProjectAst parsed = ProjectScanner.scan(root);
        try (URLClassLoader loader = new URLClassLoader(new URL[] {dir.toUri().toURL()})) {
            CompiledScripts scripts = (CompiledScripts) loader.loadClass(VJavaToJava.ENTRY_CLASS)
                    .getDeclaredConstructor().newInstance();
            assertEquals(ProjectScanner.parseScripts(root), scripts.scripts(root));
            VJavaAst.ProjectAst built = ProjectScanner.assemble(root, parsed.descriptor(), scripts.scripts(root),
                    parsed.discoveredAssets());
            assertEquals(parsed, built);
            // equals übersieht die Reihenfolge; bei den zusammengeführten Maps zählt sie.
            assertEquals(List.copyOf(parsed.labels().keySet()), List.copyOf(built.labels().keySet()));
            assertEquals(List.copyOf(parsed.images().keySet()), List.copyOf(built.images().keySet()));
            assertEquals(List.copyOf(parsed.configValues().keySet()), List.copyOf(built.configValues().keySet()));
        }
    }

    private static Path copy(Path from, Path to) throws IOException {
        try (Stream<Path> files = Files.walk(from)) {
            for (Path file : files.toList()) {
                Path relative = from.relativize(file);
                if (relative.startsWith("saves") || relative.startsWith("build") || relative.startsWith("dist")) {
                    continue;
                }
                if (Files.isDirectory(file)) {
                    Files.createDirectories(to.resolve(relative.toString()));
                } else {
                    Files.copy(file, to.resolve(relative.toString()));
                }
            }
        }
        return to;
    }

    private static List<String> playVpak(Path project, Path out) throws Exception {
        StandaloneBuilder.build(project, out, null);
        try (VpakResourceProvider vpak = VpakResourceProvider.open(out.resolve("game.vpak"), "")) {
            VJavaAst.ProjectAst ast = vpakAst(vpak, out);
            return playAll(ast, null);
        }
    }

    private static List<String> playJar(Path project, Path out, boolean obfuscate, boolean encrypt)
            throws Exception {
        StandaloneBuilder.build(project, out, null, StandaloneBuilder.ExportProfile.RELEASE, 0,
                new StandaloneBuilder.JarOptions(obfuscate, encrypt));
        assertFalse(Files.exists(out.resolve("game.vpak")));
        try (CompiledGameJar jar = CompiledGameJar.open(out.resolve("game.jar"));
             JarFile file = new JarFile(out.resolve("game.jar").toFile());
             URLClassLoader loader = new URLClassLoader(new URL[] {out.resolve("game.jar").toUri().toURL()})) {
            jar.verifyIntegrity();
            // Linken erzwingt die Bytecode-Prüfung jeder Klasse.
            for (JarEntry entry : file.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                String name = entry.getName().replace('/', '.');
                Class.forName(name.substring(0, name.length() - 6), true, loader).getDeclaredMethods();
            }
            return playAll(jar.project(out), jar);
        }
    }

    /** Spielt ab dem Start und zusätzlich ab jedem Label, damit auch der Rest der Skripte läuft. */
    private static List<String> playAll(VJavaAst.ProjectAst project, CompiledGameJar jar) {
        List<String> out = new ArrayList<>();
        List<String> starts = new ArrayList<>(List.of(project.descriptor().getEntryLabel()));
        starts.addAll(project.labels().keySet());
        for (String label : starts) {
            ScriptRuntime runtime = runtime(project);
            if (jar != null) {
                runtime.setPrecompiledBlocks(jar.blocks());
            }
            try {
                runtime.start(label);
                out.addAll(transcript(runtime));
            } catch (RuntimeException ex) {
                out.add(label + " " + ex.getClass().getName());
            }
        }
        return out;
    }

    private static VJavaAst.ProjectAst vpakAst(VpakResourceProvider vpak, Path out) {
        return ProjectScanner.scan(out, vpak);
    }

    private static ScriptRuntime runtime(VJavaAst.ProjectAst project) {
        EngineAPI engine = engine(project);
        return new ScriptRuntime(project, engine).setRandomSeed(7);
    }

    private static EngineAPI engine(VJavaAst.ProjectAst project) {
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(project.projectRoot())
                .headless(true).build());
        engine.getLogger().setConsoleOutputEnabled(false);
        return engine;
    }

    private static ScriptSession session(VJavaAst.ProjectAst project, Path saves) throws IOException {
        ScriptSession session = new ScriptSession(project, engine(project),
                new de.swfdtf.graphics.SceneController(new de.swfdtf.graphics.SceneGraph(), null,
                        engine(project).getLogger(), project.projectRoot(), false), saves);
        session.getRuntime().setRandomSeed(7);
        return session;
    }

    private static ScriptSession jarSession(CompiledGameJar jar, Path out, Path saves) throws IOException {
        ScriptSession session = session(jar.project(out), saves);
        session.getRuntime().setPrecompiledBlocks(jar.blocks());
        return session;
    }

    private static List<String> transcript(ScriptRuntime runtime) {
        List<String> out = new ArrayList<>();
        for (int step = 0; step < 400 && runtime.getStatus() != ScriptRuntime.Status.ENDED; step++) {
            switch (runtime.getStatus()) {
                case WAITING_DIALOGUE -> {
                    var line = runtime.getActiveDialogue();
                    out.add(line.speakerName() + ": " + line.interpolatedText());
                    runtime.advance();
                }
                case WAITING_MENU -> {
                    var options = runtime.getActiveMenu().options().stream()
                            .filter(o -> o.visible() && o.enabled()).toList();
                    out.add("menu " + options.stream().map(o -> o.text()).toList());
                    runtime.choose(options.get(step % options.size()).index());
                }
                case WAITING_INPUT -> runtime.submitInput("Test");
                case PAUSING -> runtime.update(runtime.getPauseRemainingSeconds() + 0.01);
                case EXPLORING -> {
                    out.add("explore " + runtime.getCurrentLabel());
                    return out;
                }
                default -> runtime.advance();
            }
        }
        out.add(runtime.getStatus() + " " + runtime.getCurrentLabel());
        out.add(SaveValueCodec.encodeMap(runtime.getStateStore().snapshotMap()).toString());
        return out;
    }
}
