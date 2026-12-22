package de.swfdtf.parser;

import de.swfdtf.parser.DialogueMarkupParser.Cue;
import de.swfdtf.parser.DialogueMarkupParser.Diagnostic;
import de.swfdtf.parser.DialogueMarkupParser.Interpolation;
import de.swfdtf.parser.DialogueMarkupParser.Node;
import de.swfdtf.parser.DialogueMarkupParser.Problem;
import de.swfdtf.parser.DialogueMarkupParser.Result;
import de.swfdtf.parser.DialogueMarkupParser.Tag;
import de.swfdtf.parser.DialogueMarkupParser.Text;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5300}: Inline-Tags werden zu einem Teilbaum geparst; unbalancierte Tags werden mit präziser
 * Position (Offset, Länge, Zeile, Spalte) gemeldet.
 */
class DialogueMarkupParserTest {

    private static void assertDiagnostic(Diagnostic d, Problem problem, int offset, int length, int line, int column) {
        assertEquals(problem, d.problem(), d.toString());
        assertEquals(offset, d.offset(), d.toString());
        assertEquals(length, d.length(), d.toString());
        assertEquals(line, d.line(), d.toString());
        assertEquals(column, d.column(), d.toString());
    }

    @Test
    void parsesPairedTagsCuesAndInterpolationIntoSubtree() {
        String src = "Hallo {b}fett {color=#f00}rot{/color}{/b}{w=0.5} [name]{nod}!";
        Result r = DialogueMarkupParser.parse(src);
        assertTrue(r.balanced(), r.diagnostics().toString());
        List<Node> n = r.nodes();
        assertEquals(7, n.size(), n.toString());
        assertEquals("Hallo ", assertInstanceOf(Text.class, n.get(0)).text());
        Tag bold = assertInstanceOf(Tag.class, n.get(1));
        assertEquals("b", bold.name());
        assertEquals(null, bold.argument());
        assertEquals(6, bold.start());
        assertEquals(41, bold.end());
        assertEquals(9, bold.openEnd());
        assertEquals(37, bold.closeStart());
        assertEquals(2, bold.children().size());
        Tag color = assertInstanceOf(Tag.class, bold.children().get(1));
        assertEquals("color", color.name());
        assertEquals("#f00", color.argument());
        assertEquals("rot", assertInstanceOf(Text.class, color.children().get(0)).text());
        Cue wait = assertInstanceOf(Cue.class, n.get(2));
        assertEquals("w", wait.name());
        assertEquals("0.5", wait.argument());
        assertEquals(" ", assertInstanceOf(Text.class, n.get(3)).text());
        assertEquals("name", assertInstanceOf(Interpolation.class, n.get(4)).expression());
        Cue nod = assertInstanceOf(Cue.class, n.get(5));
        assertEquals("nod", nod.name());
        assertEquals(null, nod.argument());
        assertEquals("!", assertInstanceOf(Text.class, n.get(6)).text());
    }

    @Test
    void unclosedTagIsReportedAtItsOpeningBrace() {
        Result r = DialogueMarkupParser.parse("Hallo {b}fett");
        assertEquals(1, r.diagnostics().size());
        assertDiagnostic(r.diagnostics().get(0), Problem.UNCLOSED_TAG, 6, 3, 1, 7);
        Tag b = assertInstanceOf(Tag.class, r.nodes().get(1));
        assertEquals(false, b.closed());
        assertEquals("fett", assertInstanceOf(Text.class, b.children().get(0)).text());
    }

    @Test
    void closingTagWithoutOpenerIsReportedAtTheClosingBrace() {
        Result r = DialogueMarkupParser.parse("Hallo{/color} Welt");
        assertEquals(1, r.diagnostics().size());
        assertDiagnostic(r.diagnostics().get(0), Problem.UNEXPECTED_CLOSE, 5, 8, 1, 6);
    }

    @Test
    void crossedTagsReportBothProblemsAtTheirOwnPositions() {
        Result r = DialogueMarkupParser.parse("{b}a{i}b{/b}c{/i}");
        List<Diagnostic> d = r.diagnostics();
        assertEquals(2, d.size(), d.toString());
        assertDiagnostic(d.get(0), Problem.UNCLOSED_TAG, 4, 3, 1, 5);
        assertTrue(d.get(0).message().contains("{/b}"), d.get(0).message());
        assertDiagnostic(d.get(1), Problem.UNEXPECTED_CLOSE, 13, 4, 1, 14);
        Tag b = assertInstanceOf(Tag.class, r.nodes().get(0));
        assertTrue(b.closed());
        assertEquals(false, assertInstanceOf(Tag.class, b.children().get(1)).closed());
    }

    @Test
    void positionsAreLineAndColumnAwareWithSourceOffsets() {
        String text = "Zeile eins\nZeile {color=#f00}zwei\n{b}drei";
        Result r = DialogueMarkupParser.parse(text, 10, 5);
        List<Diagnostic> d = r.diagnostics();
        assertEquals(2, d.size(), d.toString());
        assertDiagnostic(d.get(0), Problem.UNCLOSED_TAG, 17, 12, 11, 7);
        assertDiagnostic(d.get(1), Problem.UNCLOSED_TAG, 34, 3, 12, 1);
        Result first = DialogueMarkupParser.parse("ab{b}", 3, 20);
        assertDiagnostic(first.diagnostics().get(0), Problem.UNCLOSED_TAG, 2, 3, 3, 22);
    }

    @Test
    void malformedBracesAreReportedWithPosition() {
        assertDiagnostic(DialogueMarkupParser.parse("a {b").diagnostics().get(0),
                Problem.UNTERMINATED_TAG, 2, 1, 1, 3);
        assertDiagnostic(DialogueMarkupParser.parse("ab {} c").diagnostics().get(0), Problem.EMPTY_TAG, 3, 2, 1, 4);
        assertDiagnostic(DialogueMarkupParser.parse("x {1 + 2}").diagnostics().get(0),
                Problem.INVALID_TAG, 2, 7, 1, 3);
        assertDiagnostic(DialogueMarkupParser.parse("Du hast [items[0]").diagnostics().get(0),
                Problem.UNTERMINATED_INTERPOLATION, 8, 1, 1, 9);
    }

    @Test
    void escapesInterpolationNestingAndIcuPlaceholdersAreNotTags() {
        Result escapes = DialogueMarkupParser.parse("{{b}} [[x]]");
        assertTrue(escapes.balanced(), escapes.diagnostics().toString());
        assertEquals("{b}} [x]]", assertInstanceOf(Text.class, escapes.nodes().get(0)).text());

        Result nested = DialogueMarkupParser.parse("[items[\"}{\"].n] {b}x{/b}");
        assertTrue(nested.balanced(), nested.diagnostics().toString());
        assertEquals("items[\"}{\"].n", assertInstanceOf(Interpolation.class, nested.nodes().get(0)).expression());

        Result icu = DialogueMarkupParser.parse("{n, plural, one {# Apfel} other {# Äpfel}} {b}x{/b}");
        assertTrue(icu.balanced(), icu.diagnostics().toString());
        assertInstanceOf(Tag.class, icu.nodes().get(icu.nodes().size() - 1));

        Result interpolatedValue = DialogueMarkupParser.parse("{color=[tint]}x{/color}");
        assertTrue(interpolatedValue.balanced(), interpolatedValue.diagnostics().toString());
        assertEquals("[tint]", assertInstanceOf(Tag.class, interpolatedValue.nodes().get(0)).argument());
    }

    @Test
    void dialogueStringsOfTheCorpusParseWithValidPositions() throws IOException {
        List<String> strings = new ArrayList<>();
        for (String src : VJavaCstParserTest.corpus()) {
            for (ModalLexer.Token t : ModalLexer.lex(src).tokens()) {
                if (t.kind() == ModalLexer.Kind.STRING_TEXT) {
                    strings.add(t.text());
                }
            }
        }
        assertTrue(strings.size() > 200, "Zu wenige Strings: " + strings.size());
        for (String s : strings) {
            Result r = DialogueMarkupParser.parse(s);
            for (Diagnostic d : r.diagnostics()) {
                assertTrue(d.offset() >= 0 && d.offset() + d.length() <= s.length(), d + " in " + s);
            }
        }
    }
}
