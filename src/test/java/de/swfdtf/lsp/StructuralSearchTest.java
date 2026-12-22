package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Prüft die strukturelle Suche ({@code #5313}): Platzhalter-Muster über ein Projekt mit 1000 Dateien, Trefferzahl
 * und Laufzeit.
 */
class StructuralSearchTest {

    private static final int FILE_COUNT = 1000;
    private static final int LINES_PER_FILE = 40;
    private static final int RUNS = 5;

    @TempDir
    Path tempDir;

    @Test
    void placeholderPatternFindsEveryMatchingStatementAcrossProject() throws IOException {
        int expected = writeProject(tempDir);

        List<StructuralSearch.Match> matches = StructuralSearch.search(List.of(tempDir), "show $c at left");

        assertEquals(expected, matches.size());
        assertTrue(matches.stream().allMatch(m -> m.text().startsWith("show ") && m.text().endsWith(" at left")),
                "Jeder Treffer muss das Muster erfüllen");
    }

    @Test
    void placeholderMatchesExactlyOneWordAndLiteralsMustAgree() throws IOException {
        Path file = tempDir.resolve("one.vjava");
        Files.writeString(file, "label a:\n    show alice at left\n    show alice at left now\n    hide alice\n",
                StandardCharsets.UTF_8);

        assertEquals(1, StructuralSearch.search(List.of(tempDir), "show $c at left").size());
        assertEquals(1, StructuralSearch.search(List.of(tempDir), "show $c at left now").size());
        assertEquals(1, StructuralSearch.search(List.of(tempDir), "show alice at $p").size());
        assertEquals(0, StructuralSearch.search(List.of(tempDir), "show $c").size(),
                "Muster muss die ganze Anweisung abdecken");
    }

    @Test
    void emptyPatternIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> StructuralSearch.search(List.of(tempDir), "   "));
    }

    @Test
    void requestReturnsUriLineAndText() throws IOException {
        Path file = tempDir.resolve("req.vjava");
        Files.writeString(file, "label a:\n    show alice at left\n", StandardCharsets.UTF_8);
        JsonObject params = new JsonObject();
        params.addProperty("pattern", "show $c at left");

        JsonArray result = StructuralSearch.request(params, List.of(tempDir));

        assertEquals(1, result.size());
        JsonObject first = result.get(0).getAsJsonObject();
        assertEquals(2, first.get("line").getAsInt());
        assertEquals(file.toUri().toString(), first.get("uri").getAsString());
    }

    @Test
    void searchOver1000FilesFinishesWithin500MsBestOfFive() throws IOException {
        writeProject(tempDir);
        double cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        assumeTrue(cores >= 8 && load >= 0 && load < 0.75 * cores,
                "Zeitgrenze nur bei >= 8 Kernen und Load < 3/4 der Kerne");

        long best = Long.MAX_VALUE;
        for (int run = 0; run < RUNS; run++) {
            long start = System.nanoTime();
            StructuralSearch.search(List.of(tempDir), "show $c at left");
            best = Math.min(best, System.nanoTime() - start);
        }

        long millis = best / 1_000_000L;
        System.out.println(String.format(Locale.ROOT, "StructuralSearch 1000 Dateien best-of-%d: %d ms",
                RUNS, millis));
        assertTrue(millis < 500, "Suche dauerte " + millis + " ms");
    }

    /** Schreibt 1000 Dateien mit je 40 Zeilen und liefert die erwartete Trefferzahl. */
    private static int writeProject(Path root) throws IOException {
        int expected = 0;
        for (int f = 0; f < FILE_COUNT; f++) {
            StringBuilder body = new StringBuilder("label scene_" + f + ":\n");
            for (int line = 0; line < LINES_PER_FILE; line++) {
                switch (line % 4) {
                    case 0 -> body.append("    show alice at left\n");
                    case 1 -> body.append("    show bob at right\n");
                    case 2 -> body.append("    set counter to ").append(line).append("\n");
                    default -> body.append("    jump scene_").append(f).append("\n");
                }
                if (line % 4 == 0) {
                    expected++;
                }
            }
            Path dir = root.resolve("chapter_" + (f / 100));
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("scene_" + f + ".vjava"), body.toString(), StandardCharsets.UTF_8);
        }
        return expected;
    }
}
