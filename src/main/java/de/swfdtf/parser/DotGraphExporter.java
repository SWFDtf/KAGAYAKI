package de.swfdtf.parser;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Exportiert Modul-Importgraphen und SSA-Kontrollflussgraphen im Graphviz-DOT-Format (Ziel {@code #1173}).
 *
 * <p>Der Modulgraph enthält jede Modulabhängigkeit als gerichtete Kante. Der Blockgraph zeigt die Basic-Blocks einer
 * {@link VJavaSsaIr.Function} in Reverse-Postorder mit ihren Nachfolgerkanten. Dominator-Bäume sind nicht enthalten.
 */
final class DotGraphExporter {

    private DotGraphExporter() {
    }

    /**
     * Erzeugt den Importgraphen aller Module. Jedes Modul und jede Abhängigkeit wird als Knoten geführt.
     *
     * @param units Moduleinheiten
     * @return DOT-Quelltext
     */
    static String moduleGraph(List<VJavaCoreAst.ModuleUnit> units) {
        Set<String> nodes = new LinkedHashSet<>();
        StringBuilder edges = new StringBuilder();
        for (VJavaCoreAst.ModuleUnit unit : units) {
            nodes.add(unit.name());
            for (String dep : VJavaModuleSystem.dependenciesOf(unit)) {
                nodes.add(dep);
                edges.append("    ").append(quote(unit.name())).append(" -> ").append(quote(dep)).append(";\n");
            }
        }
        StringBuilder out = new StringBuilder("digraph modules {\n    node [shape=box];\n");
        for (String node : nodes) {
            out.append("    ").append(quote(node)).append(";\n");
        }
        return out.append(edges).append("}\n").toString();
    }

    /**
     * Erzeugt den Kontrollflussgraphen einer SSA-Funktion.
     *
     * @param fn Funktion
     * @return DOT-Quelltext
     */
    static String blockGraph(VJavaSsaIr.Function fn) {
        StringBuilder nodes = new StringBuilder();
        StringBuilder edges = new StringBuilder();
        for (VJavaSsaIr.Block block : fn.reversePostOrder()) {
            String name = "B" + block.id();
            int instructions = block.phis().size() + block.instructions().size();
            nodes.append("    ").append(quote(name)).append(" [label=\"").append(name).append(" (")
                    .append(instructions).append(" Instr.)\"];\n");
            for (VJavaSsaIr.Block successor : block.successors()) {
                edges.append("    ").append(quote(name)).append(" -> ")
                        .append(quote("B" + successor.id())).append(";\n");
            }
        }
        return "digraph " + quote(fn.name()) + " {\n    node [shape=box];\n" + nodes + edges + "}\n";
    }

    private static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
