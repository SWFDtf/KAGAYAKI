package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #1173}: gültiges DOT für ein 3-Modul-Projekt mit allen Kanten sowie für einen
 * SSA-Blockgraphen mit allen Nachfolgerkanten.
 */
class DotGraphExporterTest {

    private static final Pattern EDGE = Pattern.compile("^\\s*\"([^\"]+)\" -> \"([^\"]+)\";$");

    private static final String LIVE_LOOP = """
            module opt
            def liveLoop(n: Int) -> Int:
                var acc = 0
                var i = 0
                while i < n:
                    acc = acc + i
                    i = i + 1
                return acc
            """;

    private static Set<String> edges(String dot) {
        Set<String> result = new TreeSet<>();
        for (String line : dot.split("\n")) {
            Matcher m = EDGE.matcher(line);
            if (m.matches()) {
                result.add(m.group(1) + " -> " + m.group(2));
            }
        }
        return result;
    }

    private static File findTool(String name) {
        List<String> dirs = new ArrayList<>(List.of("/opt/homebrew/bin", "/usr/local/bin", "/usr/bin"));
        String path = System.getenv("PATH");
        if (path != null) {
            dirs.addAll(List.of(path.split(File.pathSeparator)));
        }
        for (String dir : dirs) {
            File candidate = new File(dir, name);
            if (candidate.canExecute()) {
                return candidate;
            }
        }
        return null;
    }

    /** Lässt Graphviz den Quelltext parsen; liefert die Ausgabe im Plain-Format. */
    private static String runDot(File dot, String source) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(dot.getAbsolutePath(), "-Tplain")
                .redirectErrorStream(true).start();
        process.getOutputStream().write(source.getBytes(StandardCharsets.UTF_8));
        process.getOutputStream().close();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(30, TimeUnit.SECONDS), "dot antwortet nicht");
        assertEquals(0, process.exitValue(), output);
        return output;
    }

    @Test
    void threeModuleProjectExportsAllImportEdgesAsValidDot() throws Exception {
        List<VJavaCoreAst.ModuleUnit> units = List.of(
                VJavaCoreParser.parse("a.vjava", "module a\nimport b\nimport c\npub def fa() = 1\n"),
                VJavaCoreParser.parse("b.vjava", "module b\nimport c\npub def fb() = 2\n"),
                VJavaCoreParser.parse("c.vjava", "module c\npub def fc() = 3\n"));

        String dot = DotGraphExporter.moduleGraph(units);

        assertTrue(dot.startsWith("digraph modules {"), dot);
        assertTrue(dot.trim().endsWith("}"), dot);
        assertEquals(Set.of("a -> b", "a -> c", "b -> c"), edges(dot), dot);
        File tool = findTool("dot");
        assumeTrue(tool != null, "graphviz 'dot' nicht installiert");
        String plain = runDot(tool, dot);
        assertEquals(3, plain.lines().filter(line -> line.startsWith("edge ")).count(), plain);
        assertEquals(3, plain.lines().filter(line -> line.startsWith("node ")).count(), plain);
    }

    @Test
    void blockGraphExportsEverySuccessorEdgeOfTheFunction() throws Exception {
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource("opt.vjava", LIVE_LOOP);
        assertFalse(checked.hasErrors(), checked.diagnostics().toString());
        VJavaSsaIr.Function fn = VJavaBytecodeEmitter.emit(checked, "opt").functions().get("liveLoop");

        String dot = DotGraphExporter.blockGraph(fn);

        int expected = 0;
        Set<String> expectedEdges = new TreeSet<>();
        for (VJavaSsaIr.Block block : fn.reversePostOrder()) {
            for (VJavaSsaIr.Block successor : block.successors()) {
                expected++;
                expectedEdges.add("B" + block.id() + " -> B" + successor.id());
            }
        }
        assertTrue(expected >= 3, "Schleife erwartet mehrere Kanten: " + dot);
        assertEquals(expectedEdges, edges(dot), dot);
        File tool = findTool("dot");
        assumeTrue(tool != null, "graphviz 'dot' nicht installiert");
        String plain = runDot(tool, dot);
        assertEquals(expected, plain.lines().filter(line -> line.startsWith("edge ")).count(), plain);
    }
}
