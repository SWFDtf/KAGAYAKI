package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1168} (SSA-Seite): der Mermaid-Export enthält jeden Basisblock als Zustand und nur
 * gültige Übergangskanten zwischen existierenden Blöcken. {@code await}-Zustände gibt es im SSA-IR nicht.
 */
class VJavaMermaidExportTest {

    private static final String SOURCE = """
            module sgn
            def sign(x: Int) -> Int:
                if x < 0:
                    return -1
                return 1
            """;

    @Test
    void exportContainsEveryBlockAndOnlyValidTransitions() {
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource("sgn.vjava", SOURCE);
        assertFalse(checked.hasErrors(), checked.diagnostics().toString());
        VJavaSsaIr.Function fn = VJavaBytecodeEmitter.emit(checked, "sgn").functions().get("sign");

        String flow = VJavaMermaidExport.flowchart(fn);
        String states = VJavaMermaidExport.stateDiagram(fn);

        Set<String> nodes = Set.copyOf(fn.reversePostOrder().stream().map(b -> "b" + b.id()).toList());
        for (String node : nodes) {
            assertTrue(flow.contains("    " + node + "[\""), flow);
            assertTrue(states.contains(node), states);
        }
        Matcher edge = Pattern.compile("(?m)^\\s+(b\\d+) --> (?:\\|[a-z]+\\| )?(b\\d+)$").matcher(flow);
        int edges = 0;
        while (edge.find()) {
            edges++;
            assertTrue(nodes.contains(edge.group(1)) && nodes.contains(edge.group(2)), flow);
        }
        int expected = fn.reversePostOrder().stream().mapToInt(b -> b.successors().size()).sum();
        assertEquals(expected, edges, flow);
        assertTrue(states.startsWith("stateDiagram-v2"), states);
    }
}
