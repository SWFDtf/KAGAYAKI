package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.state.LocalizationManager;
import de.swfdtf.ui.ScreenManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2762}, {@code #2763}, {@code #2775}, {@code #2786}. */
class Chapter9StudioExtrasTest {

    @TempDir
    Path dir;

    private Path layer(String name, int from, int to, String word) throws IOException {
        StringBuilder script = new StringBuilder("translate english strings:\n");
        for (int i = from; i < to; i++) {
            script.append("    old \"Zeile ").append(i).append("\"\n    new \"").append(word).append(' ').append(i)
                    .append("\"\n");
        }
        Path folder = Files.createDirectories(dir.resolve(name));
        Files.writeString(folder.resolve("tl.vjava"), script);
        return folder;
    }

    @Test
    void aModOverridesOnlyItsFifteenLines() throws IOException {
        List<ModLocLayering.Layer> layers = List.of(
                new ModLocLayering.Layer("B", ModLocLayering.Kind.MOD, 2, layer("b", 0, 15, "B")),
                new ModLocLayering.Layer("game", ModLocLayering.Kind.BASE, 0, layer("game", 0, 40, "base")),
                new ModLocLayering.Layer("A", ModLocLayering.Kind.MOD, 1, layer("a", 0, 30, "A")));

        Map<String, ModLocLayering.Entry> result = ModLocLayering.resolve(layers, "english");
        LocalizationManager manager = new LocalizationManager("english");
        ModLocLayering.apply(result, "english", manager);

        assertEquals("B 3", manager.translateUi("Zeile 3", ""));
        assertEquals("A 20", manager.translateUi("Zeile 20", ""));
        assertEquals("base 35", manager.translateUi("Zeile 35", ""));
        assertEquals(List.of("game", "A"), result.get("Zeile 3").overridden());
    }

    @Test
    void reviewerCommentsComeBackAsMarkersAndGlyphsInsert() throws IOException {
        Path project = Files.createDirectories(dir.resolve("p"));
        Files.writeString(project.resolve("s.vjava"), "label start:\n    \"Hallo Welt.\"\n");
        LocalizationWorkspace workspace = LocalizationWorkspace.open(project, "english");
        Path html = dir.resolve("pack.html");

        PortableLqaPack.export(workspace, project, html);
        String id = PortableLqaPack.ids(Files.readString(html)).get(0);
        workspace.importComments("[{\"id\": \"" + id + "\", \"comment\": \"Zu steif\"}]");

        assertEquals(List.of("Zu steif"), workspace.rows().get(0).comments());
        assertEquals(List.of("Zu steif"),
                LocalizationWorkspace.open(project, "english").rows().get(0).comments());

        LocReviewWorkspace screen = new LocReviewWorkspace(project, new ScreenManager());
        screen.open("english");
        screen.picker().show(true);
        screen.picker().searchFor("gedanken");
        screen.picker().pick(0);
        assertEquals("—", screen.target().getText());
    }

    @Test
    void theScriptEditorCompletesIcuAndInsertsGlyphsAtTheCaret() throws IOException {
        Path script = dir.resolve("s.vjava");
        Files.writeString(script, "default apples = 2\n\nlabel start:\n    \"Du hast \"\n");
        VJavaEditorScreen editor = new VJavaEditorScreen(dir, new ScreenManager());
        editor.open();
        int caret = editor.code().getText().indexOf("hast ") + 5;
        editor.code().setSelection(caret, caret);

        editor.code().insert("{plur");
        editor.accept(0);
        editor.picker().show(true);
        editor.picker().searchFor("gedanken");
        editor.picker().pick(0);
        editor.save();

        assertTrue(Files.readString(script).contains("\"Du hast {apples, plural, one {# } other {# }}—\""),
                Files.readString(script));
    }

    @Test
    void typingAnIcuPrefixOffersSkeletonsForDeclaredVariables() throws IOException {
        Files.writeString(dir.resolve("s.vjava"), "default apples = 2\ndefault gold = 1\n\nlabel start:\n    return\n");

        List<String> texts = new VJavaAutocompleteEngine()
                .suggest(ProjectScanner.scan(dir), "    e \"Du hast {plur").stream()
                .map(VJavaAutocompleteEngine.Suggestion::text).toList();

        assertEquals(List.of("{apples, plural, one {# } other {# }}", "{gold, plural, one {# } other {# }}"), texts);
        assertTrue(new VJavaAutocompleteEngine().suggest(null, "e \"{col").get(0).text().startsWith("{color="));
    }
}
