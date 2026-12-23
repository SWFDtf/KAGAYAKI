package de.swfdtf.tools;

import de.swfdtf.parser.VJavaSyntaxKind;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft, dass generierter Code alle Kommentare behält ({@code #5391}). */
class TriviaPreservingEmitterTest {

    private static final List<VJavaCodemod.CallRule> RULES = List.of(
            new VJavaCodemod.CallRule("Character", "Actor"), new VJavaCodemod.CallRule("println", "log"),
            new VJavaCodemod.CallRule("get", "read"));

    @Test
    void codemodAndRegenerationKeepEveryCommentOfTheRepositoryScripts() throws IOException {
        List<Path> scripts = new ArrayList<>();
        for (String root : List.of("demo", "2d-dem", "3d-dem")) {
            try (Stream<Path> walk = Files.walk(Path.of(root))) {
                walk.filter(p -> p.toString().endsWith(".vjava")).forEach(scripts::add);
            }
        }
        int comments = 0;
        for (Path script : scripts) {
            String source = Files.readString(script, StandardCharsets.UTF_8);
            comments += TriviaPreservingEmitter.comments(source).size();

            String renamed = VJavaCodemod.apply(source, RULES).text();
            assertEquals(List.of(), TriviaPreservingEmitter.missingComments(source, renamed), script.toString());

            // Jeden Anweisungsknoten vom Typ menu/if/Sprechzeile durch generierten Code ohne Kommentare ersetzen.
            for (VJavaSyntaxKind kind : List.of(VJavaSyntaxKind.IF_STMT, VJavaSyntaxKind.SAY_STMT,
                    VJavaSyntaxKind.COMMAND_STMT, VJavaSyntaxKind.JAVA_BLOCK_STMT)) {
                String out = TriviaPreservingEmitter.transform(source,
                        node -> node.kind() == kind ? Optional.of("pass") : Optional.empty());
                assertEquals(List.of(), TriviaPreservingEmitter.missingComments(source, out),
                        script + " " + kind);
            }
        }
        assertTrue(scripts.size() > 10 && comments > 100, scripts.size() + " Skripte, " + comments + " Kommentare");
    }

    @Test
    void randomLineRangesNeverLoseComments() {
        String source = "# Kopf\nlabel start:\n    // vor\n    \"a\" # hinter a\n\n    # zwischen\n\n"
                + "    $ x = 1 // hinter x\n    :: Java @->{\n        // im Block\n        int y = 0; /* zwei\n"
                + "        * Zeilen */\n        String t = \"\"\"\n            // kein Kommentar\n"
                + "            \"\"\";\n    }<<\n    return\n# Ende\n";
        assertEquals(8, TriviaPreservingEmitter.comments(source).size());
        List<Integer> lineStarts = new ArrayList<>(List.of(0));
        for (int i = 0; i < source.length(); i++) {
            if (source.charAt(i) == '\n') {
                lineStarts.add(i + 1);
            }
        }
        Random random = new Random(5391);
        int emitted = 0;
        for (int i = 0; i < 2000; i++) {
            int a = random.nextInt(lineStarts.size() - 1);
            int b = a + 1 + random.nextInt(lineStarts.size() - 1 - a);
            List<TriviaPreservingEmitter.Edit> edits = List.of(new TriviaPreservingEmitter.Edit(
                    lineStarts.get(a), lineStarts.get(b) - 1, "    pass"));
            String out;
            try {
                out = TriviaPreservingEmitter.emit(source, edits);
            } catch (IllegalArgumentException cutsComment) {
                continue;
            }
            emitted++;
            assertEquals(List.of(), TriviaPreservingEmitter.missingComments(source, out), out);
        }
        assertTrue(emitted > 500, String.valueOf(emitted));
    }

    @Test
    void placesCommentsAboveGeneratedCodeWithIndentationAndBlankLines() {
        String source = "label start:\n    menu: # Wahl\n\n        # erste\n        \"A\":\n            return\n";
        int start = source.indexOf("menu");

        String out = TriviaPreservingEmitter.emit(source, List.of(
                new TriviaPreservingEmitter.Edit(start, source.length() - 1, "return")));

        assertEquals("label start:\n    # Wahl\n\n    # erste\n    return\n", out);
    }

    @Test
    void handlesSeveralEditsPerLineAndKeepsGeneratedComments() {
        String source = "a(1) b(2)\n# bleibt\nc()\n";

        String out = TriviaPreservingEmitter.emit(source, List.of(
                new TriviaPreservingEmitter.Edit(0, 4, "x()"),
                new TriviaPreservingEmitter.Edit(5, source.length() - 1, "y() # bleibt")));

        assertEquals("x() y() # bleibt\n", out);
        assertThrows(IllegalArgumentException.class, () -> TriviaPreservingEmitter.emit(source, List.of(
                new TriviaPreservingEmitter.Edit(0, 14, ""))));
    }
}
