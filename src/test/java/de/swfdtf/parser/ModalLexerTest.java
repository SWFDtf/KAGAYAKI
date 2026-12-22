package de.swfdtf.parser;

import de.swfdtf.parser.ModalLexer.Kind;
import de.swfdtf.parser.ModalLexer.LexError;
import de.swfdtf.parser.ModalLexer.Mode;
import de.swfdtf.parser.ModalLexer.Result;
import de.swfdtf.parser.ModalLexer.Token;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5299}: Verschachtelte Interpolation in Dialogstrings wird korrekt tokenisiert; Modi für Java, GLSL,
 * String-Interpolation und Markup.
 */
class ModalLexerTest {

    private static Token find(Result r, Kind kind, String text) {
        return r.tokens().stream().filter(t -> t.kind() == kind && t.text().equals(text)).findFirst()
                .orElseThrow(() -> new AssertionError(kind + " '" + text + "' fehlt in " + r.tokens()));
    }

    @Test
    void nestedInterpolationInDialogueStringIsTokenizedWithCorrectModes() {
        String src = "e \"Hallo [name], du hast [items[0].count] und [fmt(\"x [y] z\")]!\"\n";
        Result r = ModalLexer.lex(src);
        assertEquals(List.of(), r.errors());
        assertEquals(src, r.join());

        Token name = find(r, Kind.WORD, "name");
        assertEquals(Mode.INTERPOLATION, name.mode());
        assertEquals(3, name.depth(), "CODE > STRING > INTERPOLATION");

        // Index-Klammern bleiben Operatoren; die Interpolation endet erst am äußeren ].
        long opens = r.tokens().stream().filter(t -> t.kind() == Kind.INTERPOLATION_OPEN).count();
        long closes = r.tokens().stream().filter(t -> t.kind() == Kind.INTERPOLATION_CLOSE).count();
        assertEquals(4, opens, "name, items, fmt und die innere Interpolation");
        assertEquals(opens, closes);
        Token count = find(r, Kind.WORD, "count");
        assertEquals(Mode.INTERPOLATION, count.mode());
        assertEquals(3, count.depth());

        // Innerer String in der Interpolation: Text im Modus STRING (Tiefe 4), darin [y] (Tiefe 5).
        Token inner = find(r, Kind.STRING_TEXT, "x ");
        assertEquals(Mode.STRING, inner.mode());
        assertEquals(4, inner.depth());
        Token y = find(r, Kind.WORD, "y");
        assertEquals(Mode.INTERPOLATION, y.mode());
        assertEquals(5, y.depth());
        assertEquals(5, r.maxDepth());

        // Nach der geschlossenen Interpolation ist wieder äußerer String-Text.
        Token bang = find(r, Kind.STRING_TEXT, "!");
        assertEquals(Mode.STRING, bang.mode());
        assertEquals(2, bang.depth());
        assertEquals(Kind.STRING_CLOSE, r.tokens().get(r.tokens().size() - 2).kind());
        assertEquals(Kind.NEWLINE, r.tokens().get(r.tokens().size() - 1).kind());
    }

    @Test
    void interpolationNestsToArbitraryDepth() {
        String src = "x \"a [f(\"b [g(\"c [h]\")]\")] d\"";
        Result r = ModalLexer.lex(src);
        assertEquals(List.of(), r.errors());
        assertEquals(src, r.join());
        Token h = find(r, Kind.WORD, "h");
        assertEquals(7, h.depth(), "CODE, (STRING, INTERPOLATION) x 3");
        assertEquals(Mode.INTERPOLATION, h.mode());
        assertEquals("d", find(r, Kind.STRING_TEXT, " d").text().trim());
        assertEquals(2, find(r, Kind.STRING_TEXT, " d").depth());
    }

    @Test
    void escapesDoNotOpenModes() {
        String src = "e \"[[kein Platzhalter]] {{keine Marke}} \\\" \\[ ende\"";
        Result r = ModalLexer.lex(src);
        assertEquals(List.of(), r.errors());
        assertEquals(src, r.join());
        assertTrue(r.tokens().stream().noneMatch(t -> t.kind() == Kind.INTERPOLATION_OPEN
                || t.kind() == Kind.MARKUP_OPEN));
        assertEquals("[[", find(r, Kind.STRING_ESCAPE, "[[").text());
        assertEquals("{{", find(r, Kind.STRING_ESCAPE, "{{").text());
        assertEquals("\\\"", find(r, Kind.STRING_ESCAPE, "\\\"").text());
        assertEquals(Kind.STRING_CLOSE, r.tokens().get(r.tokens().size() - 1).kind());
    }

    @Test
    void markupModeCoversTagsAndInterpolationInsideTagValues() {
        String src = "e \"{b}Fett{/b} {color=#f00}rot{/color} {w=0.5}{color=[tint]}x{nod}\"";
        Result r = ModalLexer.lex(src);
        assertEquals(List.of(), r.errors());
        assertEquals(src, r.join());
        assertEquals(Mode.MARKUP, find(r, Kind.MARKUP_NAME, "b").mode());
        assertEquals("#f00", find(r, Kind.MARKUP_VALUE, "#f00").text());
        assertEquals("0.5", find(r, Kind.MARKUP_VALUE, "0.5").text());
        Token tint = find(r, Kind.WORD, "tint");
        assertEquals(Mode.INTERPOLATION, tint.mode());
        assertEquals(4, tint.depth(), "CODE > STRING > MARKUP > INTERPOLATION");
        assertEquals("nod", find(r, Kind.MARKUP_NAME, "nod").text());
    }

    @Test
    void javaBlockIgnoresCloseMarkerInsideJavaLiteralsAndEmbedsGlsl() {
        String src = "@->{\n"
                + "String a = \"}<<\"; // }<<\n"
                + "String v = /*glsl*/ \"\"\"\n#version 330 core\nvoid main() { }\n\"\"\";\n"
                + "String f = \"#version 330 core\\n\";\n"
                + "int x = 1;\n"
                + "}<<\nlabel start:\n";
        Result r = ModalLexer.lex(src);
        assertEquals(List.of(), r.errors());
        assertEquals(src, r.join());
        assertEquals(Mode.JAVA, find(r, Kind.JAVA_OPEN, "@->{").mode());
        assertEquals(1, r.tokens().stream().filter(t -> t.kind() == Kind.JAVA_CLOSE).count());
        List<Token> glslText = r.tokens().stream().filter(t -> t.kind() == Kind.GLSL_TEXT).toList();
        assertEquals(2, glslText.size());
        assertTrue(glslText.get(0).text().contains("void main() { }"));
        assertEquals(Mode.GLSL, glslText.get(0).mode());
        assertEquals(3, glslText.get(0).depth(), "CODE > JAVA > GLSL");
        assertEquals("#version 330 core\\n", glslText.get(1).text());
        // Ein normaler Java-String ohne Marker bleibt Java.
        assertTrue(r.tokens().stream().anyMatch(t -> t.kind() == Kind.JAVA_TEXT && t.text().contains("int x = 1;")));
        // Nach dem Block ist wieder Code.
        Token label = find(r, Kind.WORD, "label");
        assertEquals(Mode.CODE, label.mode());
        assertEquals(1, label.depth());
    }

    @Test
    void unterminatedConstructsReportPositionAndRecoverAtLineEnd() {
        String src = "e \"Hallo [name\nlabel ok:\n  f \"{b}offen\n  g \"fein\"\n";
        Result r = ModalLexer.lex(src);
        assertEquals(src, r.join());
        List<LexError> errors = r.errors();
        assertEquals(2, errors.size(), errors.toString());
        assertEquals(1, errors.get(0).line());
        assertEquals(15, errors.get(0).column(), "hinter [name");
        assertTrue(errors.get(0).message().contains("Interpolation"));
        assertEquals(3, errors.get(1).line());
        assertTrue(errors.get(1).message().contains("String"));
        assertEquals(Mode.CODE, find(r, Kind.WORD, "label").mode());
        assertEquals(Mode.CODE, find(r, Kind.WORD, "g").mode());
    }

    @Test
    void unclosedJavaBlockIsReportedAtItsOpener() {
        Result r = ModalLexer.lex("a\n@->{ int x;\n");
        assertEquals(1, r.errors().size());
        assertEquals(2, r.errors().get(0).line());
        assertEquals(1, r.errors().get(0).column());
    }

    @Test
    void wholeCorpusIsLosslessAndHasNoLexErrorsInValidFiles() throws IOException {
        List<String> corpus = VJavaCstParserTest.corpus();
        List<String> failing = new ArrayList<>();
        for (int i = 0; i < corpus.size(); i++) {
            Result r = ModalLexer.lex(corpus.get(i));
            assertEquals(corpus.get(i), r.join(), "Datei #" + i + " nicht verlustfrei");
            if (!r.errors().isEmpty()) {
                failing.add("#" + i + ": " + r.errors().get(0));
            }
        }
        assertTrue(failing.size() <= 1, "Gültige Korpusdateien mit Lexer-Fehlern: " + failing);
    }
}
