package de.swfdtf.parser;

import java.util.List;

/**
 * Mermaid-Export des SSA-IR ({@code #1168}): erzeugt {@code flowchart TD} und {@code stateDiagram-v2} aus den
 * Basisblöcken einer Funktion. Zustände sind die Blöcke, Übergänge die Sprungkanten.
 */
public final class VJavaMermaidExport {

    private VJavaMermaidExport() {
    }

    /**
     * Liefert den Flussdiagramm-Export einer Funktion.
     *
     * @param fn Funktion im SSA-IR
     * @return Mermaid-Dokument mit {@code flowchart TD}
     */
    public static String flowchart(VJavaSsaIr.Function fn) {
        StringBuilder sb = new StringBuilder("flowchart TD\n");
        for (VJavaSsaIr.Block b : fn.reversePostOrder()) {
            sb.append("    b").append(b.id()).append("[\"b").append(b.id()).append(" ").append(b.terminator())
                    .append("\"]\n");
        }
        for (VJavaSsaIr.Block b : fn.reversePostOrder()) {
            appendEdges(sb, b, "    b", " --> ", true);
        }
        return sb.toString();
    }

    /**
     * Liefert den Zustandsdiagramm-Export einer Funktion.
     *
     * @param fn Funktion im SSA-IR
     * @return Mermaid-Dokument mit {@code stateDiagram-v2}
     */
    public static String stateDiagram(VJavaSsaIr.Function fn) {
        StringBuilder sb = new StringBuilder("stateDiagram-v2\n");
        sb.append("    [*] --> b").append(fn.entry().id()).append('\n');
        for (VJavaSsaIr.Block b : fn.reversePostOrder()) {
            appendEdges(sb, b, "    b", " --> ", false);
            if (b.terminator() == VJavaSsaIr.TerminatorKind.RETURN) {
                sb.append("    b").append(b.id()).append(" --> [*]\n");
            }
        }
        return sb.toString();
    }

    private static void appendEdges(StringBuilder sb, VJavaSsaIr.Block b, String prefix, String arrow,
                                    boolean labelled) {
        List<VJavaSsaIr.Block> targets = b.successors();
        for (int i = 0; i < targets.size(); i++) {
            sb.append(prefix).append(b.id()).append(arrow);
            if (labelled && b.terminator() == VJavaSsaIr.TerminatorKind.BRANCH) {
                sb.append("|").append(i == 0 ? "true" : "false").append("| ");
            }
            sb.append('b').append(targets.get(i).id()).append('\n');
        }
    }
}
