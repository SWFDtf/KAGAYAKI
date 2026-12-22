package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Offside-Regel und Diagnose gemischter Einrückung ({@code #5332}). */
class LayoutResolverTest {

    private static String kinds(LayoutResolver.Result result) {
        return String.join(" ", result.tokens().stream().map(t -> t.kind().name().substring(0, 1)
                + (t.kind() == LayoutResolver.Kind.LINE ? "" : "" + t.line())).toList());
    }

    @Test
    void blocksProduceBalancedVirtualTokens() {
        LayoutResolver.Result r = LayoutResolver.resolve(
                "label a:\n    menu:\n        \"x\":\n            jump a\n\n# c\n    pass\nlabel b:\n\tpass\n", "s");
        assertEquals("L I2 L I3 L I4 L D7 D7 L D8 L I9 L D10", kinds(r));
    }

    @Test
    void mixedTabsAndSpacesGiveExactlyOneDiagnostic() {
        List<String> sources = List.of(
                "label a:\n    \"eins\"\n\t\"zwei\"\n\t\"drei\"\n    \t\"vier\"\n",
                "label a:\n \t\"eins\"\n \t\"zwei\"\n",
                "label a:\n\t\"eins\"\nlabel b:\n    \"zwei\"\n");
        for (String source : sources) {
            List<VJavaDiagnostic> diagnostics = LayoutResolver.resolve(source, "s.vjava").diagnostics();
            assertEquals(1, diagnostics.size(), source);
            assertEquals(VJavaDiagnostic.Code.MIXED_INDENTATION, diagnostics.get(0).code());
        }
        VJavaDiagnostic d = LayoutResolver.resolve("label a:\n    \"eins\"\n\t\"zwei\"\n", "s").diagnostics().get(0);
        assertEquals(3, d.line());
        assertEquals(1, d.column());
    }

    @Test
    void consistentFilesBracketsAndJavaBlocksAreClean() {
        assertEquals(List.of(), LayoutResolver.resolve("label a:\n\t\"x\"\n", "s").diagnostics());
        assertEquals(List.of(), LayoutResolver.resolve(
                "label a:\n    $ x = [1,\n\t 2]\n    @->{\n\tint i;\n}<<\n    pass\n", "s").diagnostics());
        assertEquals(VJavaDiagnostic.Code.INCONSISTENT_DEDENT, LayoutResolver.resolve(
                "label a:\n        pass\n    pass\n", "s").diagnostics().get(0).code());
    }
}
