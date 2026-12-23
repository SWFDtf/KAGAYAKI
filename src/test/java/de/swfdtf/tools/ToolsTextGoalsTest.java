package de.swfdtf.tools;

import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 2: textbasierte Werkzeuge (#1292, #1293, #1300, #1302, #1307, #1314). */
class ToolsTextGoalsTest {

    @TempDir
    private Path dir;

    private Path script(String name, String content) throws IOException {
        return Files.writeString(dir.resolve(name), content, StandardCharsets.UTF_8);
    }

    @Test
    void addingAndRemovingFixmeUpdatesCountQuickly() throws IOException {
        ReviewTaskIndex index = new ReviewTaskIndex();
        for (int i = 0; i < 100; i++) {
            script("s" + i + ".vjava", "label l" + i + ":\n    # TODO(@anna, P2): x\n    \"# FIXME in Text\"\n");
        }
        index.indexProject(dir);
        assertEquals(100, index.count());
        Path file = dir.resolve("s5.vjava");
        String original = Files.readString(file);
        long t0 = System.nanoTime();
        index.update(file, original + "    # FIXME: kaputt\n");
        int added = index.count();
        index.update(file, original);
        long nanos = System.nanoTime() - t0;
        assertEquals(101, added);
        assertEquals(100, index.count());
        assertEquals(100, index.filter("anna", "P2", "").size());
        assertEquals(1, index.filter(null, null, "s5.vjava").size());
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.75) {
            assertTrue(nanos < 50_000_000L, "Aktualisierung dauerte " + nanos / 1e6 + " ms");
        }
    }

    @Test
    void sortingByChoiceDistanceRevealsLongDialogueStretches() throws IOException {
        script("a.vjava", "label a:\n    \"eins zwei\"\n    menu:\n        \"x\":\n            \"drei\"\n");
        script("b.vjava", "label b:\n    voice \"v.ogg\"\n    \"eins zwei drei\"\n    \"vier fünf sechs sieben\"\n");
        Files.write(dir.resolve("v.ogg"), new byte[2048]);
        List<ScenePacingDashboard.Row> rows = ScenePacingDashboard.sort(new ScenePacingDashboard().analyze(dir),
                ScenePacingDashboard.Column.CHOICE_DISTANCE);
        assertEquals("b.vjava", rows.get(0).script());
        assertEquals(7, rows.get(0).choiceDistance());
        assertEquals(3, rows.get(0).distanceLine());
        assertEquals(0.5, rows.get(0).voiceCoverage());
        assertEquals(2048, rows.get(0).assetBytes());
        assertEquals(1, rows.get(1).choices());
        assertEquals(2, rows.get(1).choiceDistance());
        assertTrue(ScenePacingDashboard.render(rows).contains("Choice-Abstand"));
    }

    @Test
    void importNormalizesNameAndDeclarationParses() throws IOException {
        Path dropped = Files.write(dir.resolve("Hero Happy (Final).PNG"), new byte[] {1});
        AssetImportAssistant.ImportedAsset asset = new AssetImportAssistant()
                .importFile(dropped, "Characters", dir.resolve("p"));
        assertEquals("hero_happy_final.png", asset.file().getFileName().toString());
        assertEquals(List.of("characters"), asset.tags());
        var ast = VJavaParser.parse(Path.of("x.vjava"), asset.declaration() + "\n");
        assertEquals("images/characters/hero_happy_final.png", ast.images().get(0).assetPath());
    }

    @Test
    void choosingVector3fAddsHeaderImportAndCompiles() {
        String source = "# Kopf\nlabel start:\n    @->{\n        Vec\n    }<<\n";
        JavaBlockImportAssistant assistant = new JavaBlockImportAssistant();
        int caret = source.indexOf("Vec") + 3;
        var choice = assistant.suggest(source, caret).stream()
                .filter(c -> c.simpleName().equals("Vector3f")).findFirst().orElseThrow();
        String result = assistant.apply(source, caret, choice);
        assertTrue(result.startsWith("# Kopf\n@->{\n    import org.joml.Vector3f;\n}<<\n"));
        assertTrue(assistant.suggest(source, 0).isEmpty());
        String done = result.replace("Vector3f\n    }", "Vector3f v = new Vector3f();\n    }");
        String again = assistant.apply(done, done.indexOf("new Vector3f") + 12, choice);
        assertEquals(done, again);
        var ast = VJavaParser.parse(Path.of("x.vjava"), done);
        new JavaBlockCompiler().compile(JavaBlockCompiler.collectJavaBlocks(ast.labels().isEmpty() ? null
                : new de.swfdtf.parser.VJavaAst.ProjectAst(dir, de.swfdtf.core.ProjectDescriptor.createDefault("t"),
                List.of(), java.util.Map.of(), java.util.Map.of(), java.util.Map.of(), java.util.Map.of(),
                java.util.Map.of("start", ast.labels().get(0)), java.util.Map.of(), List.of(),
                ast.topLevelJavaBlocks(), List.of(), List.of(), List.of(), java.util.Map.of(), List.of())));
    }

    @Test
    void dialogueOnlyReplaceLeavesIdentifiersUntouched() throws IOException {
        String source = "label hero:\n    $ hero = \"hero\"\n    \"The hero [hero] waits\"  # hero\n"
                + "    menu:\n        \"Call hero\":\n            jump hero\n";
        Path file = script("s.vjava", source);
        ScopedSearchReplace service = new ScopedSearchReplace();
        var preview = service.preview(dir, "hero", "knight", ScopedSearchReplace.Mode.DIALOGUE_ONLY, null);
        assertTrue(preview.render().contains("[x]"));
        assertEquals(2, service.apply(preview));
        assertEquals(source.replace("The hero", "The knight").replace("Call hero", "Call knight"),
                Files.readString(file));
        var comments = service.preview(dir, "hero", "x", ScopedSearchReplace.Mode.COMMENTS, null);
        comments.setSelected(comments.tree().get(file).get(0), false);
        assertEquals(0, service.apply(comments));
        var label = service.preview(dir, "jump", "call", ScopedSearchReplace.Mode.LABEL, "hero");
        assertEquals(1, label.tree().get(file).size());
        var code = service.preview(dir, "hero", "x", ScopedSearchReplace.Mode.CODE_ONLY, null);
        assertEquals(3, code.tree().get(file).size());
    }

    @Test
    void structuralReplaceOverTwoHundredHitsKeepsFormattingAndValidity() {
        StringBuilder source = new StringBuilder("label start:\n");
        StringBuilder expected = new StringBuilder("label start:\n");
        for (int i = 0; i < 200; i++) {
            source.append("    show  eileen   at  left   # ").append(i).append('\n');
            expected.append("    show  eileen   at  left with dissolve   # ").append(i).append('\n');
        }
        source.append("    \"show eileen at left\"\n");
        expected.append("    \"show eileen at left\"\n");
        StructuralAstReplace service = new StructuralAstReplace();
        var result = service.replace(Path.of("x.vjava"), source.toString(), "show $c at $pos",
                "show $c at $pos with dissolve");
        assertNull(result.error());
        assertEquals(200, result.matches());
        assertEquals(expected.toString(), result.source());
        var broken = service.replace(Path.of("x.vjava"), source.toString(), "show $c at $pos", "frobnicate $c $pos");
        assertFalse(broken.error() == null);
        assertEquals(source.toString(), broken.source());
    }
}
