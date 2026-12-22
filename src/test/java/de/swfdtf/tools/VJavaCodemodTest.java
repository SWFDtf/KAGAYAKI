package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Belegt das Akzeptanzkriterium von {@code #5337}: eine Umbau-Regel ändert 500 Aufrufstellen ohne
 * Formatierungsverlust, Kommentare und Zeichenketten bleiben unberührt.
 */
class VJavaCodemodTest {

    private static final List<VJavaCodemod.CallRule> OLD_TO_NEW = List.of(
            new VJavaCodemod.CallRule("oldApi", "newApi"));

    @Test
    void rewritesFiveHundredCallSitesWithoutLosingFormattingOrComments() {
        StringBuilder source = new StringBuilder("// Kopfkommentar mit oldApi( bleibt\r\n");
        StringBuilder expected = new StringBuilder("// Kopfkommentar mit oldApi( bleibt\r\n");
        for (int i = 0; i < 500; i++) {
            String n = String.valueOf(i);
            String src;
            String exp;
            switch (i % 4) {
                case 0 -> {
                    src = "    oldApi(" + n + ");  # oldApi(" + n + ") im Kommentar\n";
                    exp = "    newApi(" + n + ");  # oldApi(" + n + ") im Kommentar\n";
                }
                case 1 -> {
                    src = "\toldApi (" + n + ")\n";
                    exp = "\tnewApi (" + n + ")\n";
                }
                case 2 -> {
                    src = "  obj.oldApi(" + n + "); // Zeile mit Leerraum\r\n";
                    exp = "  obj.newApi(" + n + "); // Zeile mit Leerraum\r\n";
                }
                default -> {
                    src = "  oldApi(' ', \"oldApi(x)\", " + n + ");\n";
                    exp = "  newApi(' ', \"oldApi(x)\", " + n + ");\n";
                }
            }
            source.append(src);
            expected.append(exp);
            if (i % 10 == 0) {
                String keep = "    oldApiExtra(" + n + "); myoldApi(" + n + "); /* oldApi(" + n + ") */\n\n";
                source.append(keep);
                expected.append(keep);
            }
        }

        VJavaCodemod.Result result = VJavaCodemod.apply(source.toString(), OLD_TO_NEW);

        assertEquals(500, result.replacements());
        assertEquals(expected.toString(), result.text());
    }

    @Test
    void unterminatedStringEndsAtLineBreakAndDoesNotSwallowNextLine() {
        VJavaCodemod.Result result = VJavaCodemod.apply("x = \"abc\noldApi(1)\n", OLD_TO_NEW);

        assertEquals(1, result.replacements());
        assertEquals("x = \"abc\nnewApi(1)\n", result.text());
    }

    @Test
    void escapedQuoteInsideStringDoesNotEndTheString() {
        VJavaCodemod.Result result = VJavaCodemod.apply("\"a\\\"oldApi(\" oldApi(1)", OLD_TO_NEW);

        assertEquals(1, result.replacements());
        assertEquals("\"a\\\"oldApi(\" newApi(1)", result.text());
    }

    @Test
    void blockCommentIsSkippedAndRulesDoNotChain() {
        VJavaCodemod.Result block = VJavaCodemod.apply("/* oldApi(1) */ oldApi(2)", OLD_TO_NEW);
        assertEquals(1, block.replacements());
        assertEquals("/* oldApi(1) */ newApi(2)", block.text());

        List<VJavaCodemod.CallRule> chained = List.of(
                new VJavaCodemod.CallRule("a", "b"), new VJavaCodemod.CallRule("b", "c"));
        assertEquals("b(); c();", VJavaCodemod.apply("a(); b();", chained).text());
    }

    @Test
    void emptyRuleSetLeavesSourceUnchangedAndInvalidInputIsRejected() {
        String source = "oldApi(1)";
        assertEquals(new VJavaCodemod.Result(source, 0), VJavaCodemod.apply(source, List.of()));
        assertThrows(IllegalArgumentException.class, () -> VJavaCodemod.apply(source, List.of(
                new VJavaCodemod.CallRule("oldApi", "a"), new VJavaCodemod.CallRule("oldApi", "b"))));
        assertThrows(IllegalArgumentException.class, () -> new VJavaCodemod.CallRule("1x", "y"));
    }
}
