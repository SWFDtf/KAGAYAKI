package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaCstParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SymbolIndex} ({@code #5235}). */
@Timeout(value = 120, unit = TimeUnit.SECONDS)
class SymbolIndexTest {

    @Test
    void documentSymbolsAreHierarchical() {
        String src = "label wald(x):\n    let baum = 1\n    menu wahl:\n        \"a\" -> jump wald\n"
                + "record Punkt(x: int, y: int)\nenum Farbe:\n    Rot\n    Gelb(x: int)\n";
        List<SymbolIndex.DocSymbol> roots = SymbolIndex.documentSymbols(VJavaCstParser.parse(src));
        assertEquals(List.of("wald", "Punkt", "Farbe"), roots.stream().map(SymbolIndex.DocSymbol::name).toList());
        assertEquals(List.of("baum", "wahl"),
                roots.get(0).children().stream().map(SymbolIndex.DocSymbol::name).toList());
        assertEquals(List.of("x", "y"),
                roots.get(1).children().stream().map(SymbolIndex.DocSymbol::name).toList());
        assertEquals(List.of("Rot", "Gelb"),
                roots.get(2).children().stream().map(SymbolIndex.DocSymbol::name).toList());
    }

    @Test
    void workspaceSearchOver50000SymbolsAnswersInUnder30Ms(@TempDir Path dir) throws IOException {
        SymbolIndex index = new SymbolIndex();
        for (int f = 0; f < 500; f++) {
            StringBuilder src = new StringBuilder();
            for (int i = 0; i < 100; i++) {
                src.append("label szene_").append(f).append('_').append(i).append(":\n    return\n");
            }
            index.update("/p/f" + f + ".vjava", VJavaCstParser.parse(src.toString()));
        }
        assertEquals(50_000, index.size());
        index.update("/p/extra.vjava", VJavaCstParser.parse("label drachenhoehle:\n    return\n"));

        for (String query : List.of("szene_123_45", "drachenhoehle", "drachnhoehle", "dhl", "sz", "szene", "")) {
            long best = Long.MAX_VALUE;
            List<SymbolIndex.WorkspaceSymbol> hits = List.of();
            for (int run = 0; run < 7; run++) {
                long t0 = System.nanoTime();
                hits = index.search(query, 100);
                best = Math.min(best, System.nanoTime() - t0);
            }
            System.out.println("workspace/symbol '" + query + "': " + best / 1_000_000.0 + " ms");
            assertFalse(hits.isEmpty(), query);
            double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            int cores = Runtime.getRuntime().availableProcessors();
            if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
                assertTrue(best < 30_000_000L, query + ": " + best + " ns");
            }
        }
        long edit = Long.MAX_VALUE;
        for (int run = 0; run < 7; run++) {
            var tree = VJavaCstParser.parse("label geaendert_" + run + ":\n    return\n");
            long t0 = System.nanoTime();
            index.update("/p/f7.vjava", tree);
            List<SymbolIndex.WorkspaceSymbol> hits = index.search("geaendert_" + run, 5);
            edit = Math.min(edit, System.nanoTime() - t0);
            assertEquals("geaendert_" + run, hits.get(0).name());
        }
        System.out.println("workspace/symbol nach Edit: " + edit / 1_000_000.0 + " ms");
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
            assertTrue(edit < 30_000_000L, edit + " ns");
        }
        assertTrue(index.search("szene_7_1", 100).stream().noneMatch(h -> h.file().equals("/p/f7.vjava")));
        assertEquals("szene_123_45", index.search("szene_123_45", 5).get(0).name());
        assertEquals("drachenhoehle", index.search("drachnhoehle", 5).get(0).name());

        Path file = dir.resolve("symbols.idx");
        index.save(file);
        SymbolIndex loaded = SymbolIndex.load(file);
        assertEquals(index.size(), loaded.size());
        assertEquals(index.search("drachen", 3), loaded.search("drachen", 3));
        assertFalse(loaded.update("/p/extra.vjava", VJavaCstParser.parse("label drachenhoehle:\n    return\n")));
        loaded.update("/p/extra.vjava", VJavaCstParser.parse("label zwergenmine:\n    return\n"));
        assertTrue(loaded.search("drachenhoehle", 5).isEmpty());
        loaded.remove("/p/extra.vjava");
        assertTrue(loaded.search("zwergenmine", 5).isEmpty());
    }
}
