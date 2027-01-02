package de.swfdtf.state;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Renders a save tree as Mermaid flowchart or Graphviz graph with node statistics ({@code #2271}).
 *
 * <p>Command line: {@code <input.tsv> <output.mmd|output.dot>}; each input line is
 * {@code id<TAB>parentId<TAB>label}, with an empty parent for a root.</p>
 */
public final class DotGraphTimelineExporter {

    /**
     * One node of the tree.
     *
     * @param id     unique id
     * @param parent parent id, empty for a root
     * @param label  text
     */
    public record Node(String id, String parent, String label) {
    }

    private DotGraphTimelineExporter() {
    }

    /**
     * Builds a Mermaid flowchart.
     *
     * @param nodes tree
     * @return {@code .mmd} content
     */
    public static String mermaid(List<Node> nodes) {
        Map<String, Integer> index = index(nodes);
        StringBuilder out = new StringBuilder("flowchart TD\n    %% ").append(statistics(nodes)).append('\n');
        for (int i = 0; i < nodes.size(); i++) {
            out.append("    n").append(i).append("[\"").append(escape(nodes.get(i).label(), "#quot;")).append("\"]\n");
        }
        for (int i = 0; i < nodes.size(); i++) {
            Integer parent = index.get(nodes.get(i).parent());
            if (parent != null) {
                out.append("    n").append(parent).append(" --> n").append(i).append('\n');
            }
        }
        return out.toString();
    }

    /**
     * Builds a Graphviz graph.
     *
     * @param nodes tree
     * @return {@code .dot} content
     */
    public static String dot(List<Node> nodes) {
        Map<String, Integer> index = index(nodes);
        StringBuilder out = new StringBuilder("digraph timeline {\n    // ").append(statistics(nodes)).append('\n');
        for (int i = 0; i < nodes.size(); i++) {
            out.append("    n").append(i).append(" [label=\"").append(escape(nodes.get(i).label(), "\\\""))
                    .append("\"];\n");
        }
        for (int i = 0; i < nodes.size(); i++) {
            Integer parent = index.get(nodes.get(i).parent());
            if (parent != null) {
                out.append("    n").append(parent).append(" -> n").append(i).append(";\n");
            }
        }
        return out.append("}\n").toString();
    }

    /**
     * Graphviz graph whose node colours show how often the community took a path ({@code #2383}).
     *
     * @param nodes   tree
     * @param counts  visits per node id from opt-in telemetry, missing means none
     * @param rare    colour for the least visited, {@code #rrggbb}
     * @param popular colour for the most visited
     * @return {@code .dot} content
     */
    public static String dot(List<Node> nodes, Map<String, Long> counts, String rare, String popular) {
        long max = Math.max(1, counts.values().stream().mapToLong(Long::longValue).max().orElse(1));
        StringBuilder out = new StringBuilder(dot(nodes));
        out.setLength(out.length() - 2);
        for (int i = 0; i < nodes.size(); i++) {
            double weight = counts.getOrDefault(nodes.get(i).id(), 0L) / (double) max;
            out.append("    n").append(i).append(" [style=filled, fillcolor=\"").append(mix(rare, popular, weight))
                    .append("\"];\n");
        }
        return out.append("}\n").toString();
    }

    private static String mix(String from, String to, double weight) {
        StringBuilder colour = new StringBuilder("#");
        for (int at = 1; at < 7; at += 2) {
            int a = Integer.parseInt(from.substring(at, at + 2), 16);
            int b = Integer.parseInt(to.substring(at, at + 2), 16);
            int mixed = (int) Math.round(a + (b - a) * weight);
            colour.append(Character.forDigit(mixed / 16, 16)).append(Character.forDigit(mixed % 16, 16));
        }
        return colour.toString();
    }

    /**
     * Command line entry without {@code System.exit}.
     *
     * @param args input and output path
     * @param out  normal output
     * @param err  error output
     * @return exit code: 0 done, 1 file error, 2 wrong usage
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length != 2 || !(args[1].endsWith(".mmd") || args[1].endsWith(".dot"))) {
            err.println("usage: <input.tsv> <output.mmd|output.dot>");
            return 2;
        }
        try {
            List<Node> nodes = new ArrayList<>();
            for (String line : Files.readAllLines(Path.of(args[0]), StandardCharsets.UTF_8)) {
                String[] parts = line.split("\t", 3);
                if (parts.length == 3) {
                    nodes.add(new Node(parts[0], parts[1], parts[2]));
                }
            }
            Files.writeString(Path.of(args[1]), args[1].endsWith(".mmd") ? mermaid(nodes) : dot(nodes),
                    StandardCharsets.UTF_8);
            out.println(statistics(nodes));
            return 0;
        } catch (IOException e) {
            err.println("export failed: " + e.getMessage());
            return 1;
        }
    }

    /**
     * Process entry.
     *
     * @param args see {@link #run}
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    private static Map<String, Integer> index(List<Node> nodes) {
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < nodes.size(); i++) {
            // An empty id would swallow every root, whose parent is empty.
            if (!nodes.get(i).id().isEmpty()) {
                index.put(nodes.get(i).id(), i);
            }
        }
        return index;
    }

    private static String statistics(List<Node> nodes) {
        Map<String, Integer> index = index(nodes);
        boolean[] hasChild = new boolean[nodes.size()];
        int edges = 0;
        for (Node node : nodes) {
            Integer parent = index.get(node.parent());
            if (parent != null) {
                hasChild[parent] = true;
                edges++;
            }
        }
        int leaves = 0;
        for (boolean child : hasChild) {
            leaves += child ? 0 : 1;
        }
        return "nodes=" + nodes.size() + " edges=" + edges + " leaves=" + leaves;
    }

    private static String escape(String label, String quote) {
        return label.replace("\\", "/").replace("\"", quote).replace('\n', ' ').replace('\r', ' ');
    }
}
