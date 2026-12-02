package de.swfdtf.parser;

import de.swfdtf.parser.CodexLinkTokenizer.Link;
import de.swfdtf.parser.CodexLinkTokenizer.LinkKind;
import de.swfdtf.parser.CodexLinkTokenizer.Tag;
import de.swfdtf.parser.CodexLinkTokenizer.Text;
import de.swfdtf.parser.CodexLinkTokenizer.Token;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4232}: Round-Trip-Test parst verschachtelte Formatierungen und extrahiert alle
 * Link-Offsets zeichengenau; keine Kollisionen mit {@code [[}-, {@code [var]}-, {@code {{}- und ICU-Markup.
 */
class CodexLinkTokenizerTest {

    private static final String LINE = "{b}Der [[codex:arc.sword|{i}Schwert{/i} von [name]]] glänzt{/b} - siehe "
            + "[[ev:letter_03]] und {color=#ff0}[[codex:moon|Mond]]{/color}.";

    private static String slice(String text, int start, int end) {
        return text.substring(start, end);
    }

    @Test
    void roundTripReproducesTheLineAndExtractsEveryOffsetExactly() {
        List<Token> tokens = CodexLinkTokenizer.tokenize(LINE);
        assertEquals(LINE, CodexLinkTokenizer.render(tokens));

        List<Link> links = CodexLinkTokenizer.links(LINE);
        assertEquals(3, links.size());

        Link sword = links.get(0);
        assertEquals(LinkKind.CODEX, sword.kind());
        assertEquals("arc.sword", sword.id());
        assertEquals(LINE.indexOf("[[codex:arc.sword"), sword.start());
        assertEquals("[[codex:arc.sword|{i}Schwert{/i} von [name]]]", slice(LINE, sword.start(), sword.end()));
        assertEquals("arc.sword", slice(LINE, sword.idStart(), sword.idEnd()));
        assertEquals("{i}Schwert{/i} von [name]", slice(LINE, sword.labelStart(), sword.labelEnd()));
        assertEquals("{i}Schwert{/i} von [name]", sword.labelRaw());
        assertEquals(List.of("{i}", "Schwert", "{/i}", " von [name]"),
                sword.label().stream().map(Token::raw).toList());
        assertInstanceOf(Tag.class, sword.label().get(0));

        Link evidence = links.get(1);
        assertEquals(LinkKind.EVENT, evidence.kind());
        assertEquals("letter_03", evidence.id());
        assertEquals("[[ev:letter_03]]", slice(LINE, evidence.start(), evidence.end()));
        assertEquals(-1, evidence.labelStart());
        assertEquals("", evidence.labelRaw());

        Link moon = links.get(2);
        assertEquals("[[codex:moon|Mond]]", slice(LINE, moon.start(), moon.end()));
        assertEquals("Mond", slice(LINE, moon.labelStart(), moon.labelEnd()));

        String plain = CodexLinkTokenizer.plainText(LINE);
        assertEquals("Der Schwert von [name] glänzt - siehe  und Mond.", plain);
        assertEquals("Schwert von [name]", slice(plain, sword.displayStart(), sword.displayEnd()));
        assertEquals(evidence.displayStart(), evidence.displayEnd());
        assertEquals("Mond", slice(plain, moon.displayStart(), moon.displayEnd()));
    }

    @Test
    void escapesAndOtherMarkupDoNotCollideWithLinks() {
        String line = "Literal [[ bleibt, \\[[codex:nicht|Link]] ebenso, {{Tag}}, [score] Punkte, "
                + "{n, plural, one {[[codex:a|eins]]} other {[[ev:b]] viele}} und [[codex:kaputt|offen";
        List<Token> tokens = CodexLinkTokenizer.tokenize(line);
        assertEquals(line, CodexLinkTokenizer.render(tokens));

        List<Link> links = CodexLinkTokenizer.links(line);
        assertEquals(List.of("a", "b"), links.stream().map(Link::id).toList());
        for (Link l : links) {
            assertEquals(l.raw(), slice(line, l.start(), l.end()));
        }
        boolean escaped = tokens.stream().anyMatch(t -> t instanceof Text x && x.raw().contains("\\[[codex:nicht")
                && x.value().contains("[[codex:nicht"));
        assertTrue(escaped, "\\[[codex: ist ein literales [[codex:");
        assertEquals(List.of(), CodexLinkTokenizer.links("Nur [[ Escape und [var] und [[codex: ohne Ende"));
    }

    @Test
    void linksSurviveTheVJavaParserInDialogueLines() {
        String say = "Das [[codex:arc.sword|{b}Schwert{/b}]] und [[ev:letter_03]].";
        VJavaAst.ScriptFileAst file = VJavaParser.parse(Path.of("codex.vjava"),
                "define lena = Character(\"Lena\")\nlabel start:\n    lena \"" + say + "\"\n    return\n");
        VJavaAst.SayStatement stmt = (VJavaAst.SayStatement) file.labels().get(0).statements().get(0);
        assertEquals(say, stmt.text());
        List<Link> links = CodexLinkTokenizer.links(stmt.text());
        assertEquals(2, links.size());
        assertEquals("[[codex:arc.sword|{b}Schwert{/b}]]",
                slice(stmt.text(), links.get(0).start(), links.get(0).end()));
        assertEquals("[[ev:letter_03]]", slice(stmt.text(), links.get(1).start(), links.get(1).end()));
    }
}
