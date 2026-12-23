package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1167}: Funktionen mit kognitiver Komplexität über 15 erzeugen
 * {@code HIGH_COGNITIVE_COMPLEXITY} mit dem exakten Score; Funktionen bis 15 bleiben ohne Hinweis.
 */
class VJavaCognitiveComplexityTest {

    private static String source(int ifs) {
        StringBuilder sb = new StringBuilder("module hot\ndef hot(n: Int) -> Int:\n    var acc = 0\n");
        for (int k = 0; k < ifs; k++) {
            sb.append("    if n > ").append(k).append(":\n        acc = acc + 1\n");
        }
        return sb.append("    return acc\n").toString();
    }

    private static ModuleUnit parse(String src) {
        return VJavaCoreParser.parse("hot.vjava", src);
    }

    @Test
    void functionAboveThresholdGetsHintWithExactScore() {
        List<VJavaDiagnostic> hints = VJavaCognitiveComplexity.analyze(parse(source(16)));

        assertEquals(1, hints.size(), hints.toString());
        VJavaDiagnostic hint = hints.get(0);
        assertEquals(VJavaDiagnostic.Code.HIGH_COGNITIVE_COMPLEXITY, hint.code());
        assertTrue(hint.message().contains("16"), hint.message());
        assertTrue(hint.message().contains("'hot'"), hint.message());
    }

    @Test
    void functionAtThresholdGetsNoHint() {
        ModuleUnit unit = parse(source(15));

        assertTrue(VJavaCognitiveComplexity.analyze(unit).isEmpty());
        FunctionDecl fd = (FunctionDecl) unit.decls().get(0);
        assertEquals(15, VJavaCognitiveComplexity.score(fd));
    }

    @Test
    void nestingAndLogicalChainsAddToScore() {
        String src = """
                module nest
                def nest(n: Int) -> Int:
                    if n > 0 && n < 5:
                        if n > 1:
                            return 2
                    return 0
                """;
        FunctionDecl fd = (FunctionDecl) parse(src).decls().get(0);

        // äußeres if +1, && +1, inneres if +1 + Tiefe 1
        assertEquals(4, VJavaCognitiveComplexity.score(fd));
    }
}
