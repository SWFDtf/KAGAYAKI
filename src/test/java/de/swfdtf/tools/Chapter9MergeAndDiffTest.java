package de.swfdtf.tools;

import de.swfdtf.graphics.OpenTypeFontBuilder;
import de.swfdtf.graphics.OpenTypeFontFile;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.parser.ProjectScanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 9: Merge-Treiber, Schnappschüsse, Bildvergleich. */
class Chapter9MergeAndDiffTest {

    @TempDir
    Path dir;

    private static final String BASE = """
            translate english strings:
                old "Ja"
                new "Yes"
                old "Nein"
                new "No"

            translate english gruss_01:
                # e "Hallo"
                e "Hello"
            """;

    private int merge(String ours, String theirs) throws IOException {
        Files.writeString(dir.resolve("base"), BASE, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("ours"), ours, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("theirs"), theirs, StandardCharsets.UTF_8);
        return VJavaLocMergeDriver.merge(dir.resolve("base"), dir.resolve("ours"), dir.resolve("theirs"));
    }

    @Test
    void disjointChangesMergeWithoutMarkers() throws IOException {
        int code = merge(BASE.replace("\"Yes\"", "\"Yeah\""),
                BASE.replace("\"No\"", "\"Nope\"").replace("e \"Hello\"", "e \"Hi\"")
                        + "\ntranslate english neu_01:\n    e \"New\"\n");
        String merged = Files.readString(dir.resolve("ours"));
        assertEquals(0, code, merged);
        assertTrue(merged.contains("\"Yeah\"") && merged.contains("\"Nope\"") && merged.contains("e \"Hi\"")
                && merged.contains("neu_01") && !merged.contains("<<<<<<<"), merged);
        assertEquals(1, merged.split("translate english strings:", -1).length - 1, merged);
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"x\"\n");
        Files.writeString(dir.resolve("t.vjava"), merged);
        assertEquals(3, ProjectScanner.scan(dir).translations().size(), merged);
    }

    @Test
    void conflictingChangeOfTheSameEntryExitsWithOne() throws IOException {
        assertEquals(1, merge(BASE.replace("\"Yes\"", "\"Yeah\""), BASE.replace("\"Yes\"", "\"Yep\"")));
        assertTrue(Files.readString(dir.resolve("ours")).contains("<<<<<<< eigene"));
    }

    @Test
    void snapshotDiffShowsChangedLines() throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"x\"\n");
        Files.writeString(dir.resolve("t.vjava"), "translate english strings:\n    old \"{n} Münzen\"\n"
                + "    new \"{n, plural, one {one coin} other {# coins}} in the old chest\"\n");
        var project = ProjectScanner.scan(dir);
        List<String> wide = LocSnapshotSuite.snapshot(project, 80);
        assertEquals(4, wide.size(), wide.toString());
        assertTrue(LocSnapshotSuite.diff(wide, wide).isEmpty());
        List<String> diff = LocSnapshotSuite.diff(wide, LocSnapshotSuite.snapshot(project, 12));
        assertTrue(diff.stream().anyMatch(l -> l.startsWith("+ ") && l.contains("|")), diff.toString());
    }

    /** Gespeicherter Stand der Demo-Übersetzungen; nach gewollter Regeländerung die Datei neu erzeugen. */
    @Test
    void demoTranslationsMatchTheStoredSnapshot() throws IOException {
        Path stored = Path.of("src/test/resources/de/loc-snapshot-demo.txt");
        List<String> actual = LocSnapshotSuite.snapshot(ProjectScanner.scan(Path.of("demo/project")), 40);
        if (!Files.exists(stored)) {
            Files.write(stored, actual, StandardCharsets.UTF_8);
        }
        assertEquals(List.of(), LocSnapshotSuite.diff(Files.readAllLines(stored, StandardCharsets.UTF_8), actual));
    }

    @Test
    void shiftedButtonFrameIsMarked() throws IOException {
        Path a = dir.resolve("de.png");
        Path b = dir.resolve("fr.png");
        TextureManager.writePng(a, 200, 100, frame(20));
        TextureManager.writePng(b, 200, 100, frame(32));
        assertTrue(VisualLocDiff.diff(a, a, dir.resolve("none.png")).isEmpty());
        assertTrue(!Files.exists(dir.resolve("none.png")));
        List<VisualLocDiff.Region> regions = VisualLocDiff.diff(a, b, dir.resolve("diff.png"));
        assertTrue(!regions.isEmpty() && Files.size(dir.resolve("diff.png")) > 0);
        // Linke Kante 20 → 32 und rechte Kante 80 → 92.
        assertEquals(2, regions.size(), regions.toString());
        assertTrue(regions.get(0).x() <= 20 && regions.get(1).x() + regions.get(1).width() >= 92, regions.toString());
    }

    @Test
    void heatmapCountsCodepointsPerLanguage() {
        OpenTypeFontBuilder builder = new OpenTypeFontBuilder("Test", 1000, 800, -200);
        int used = builder.addGlyph("a", 500, List.of(OpenTypeFontBuilder.rectangle(0, 0, 400, 400)));
        builder.addGlyph("b", 500, List.of(OpenTypeFontBuilder.rectangle(0, 0, 300, 300)));
        builder.mapCodepoint('a', used);
        var font = OpenTypeFontFile.parse(builder.build());
        String csv = GlyphCoverageHeatmap.csv(font, 3000,
                Map.of("de", new TreeSet<>(List.of((int) 'a', (int) 'ß'))));
        // 3 Glyphen (.notdef, a, b), eine genutzt: geschätzt zwei Drittel gespart.
        assertTrue(csv.contains("de,2,1,1,2000") && csv.contains("*,2,1,1,2000"), csv);
    }

    private static byte[] frame(int left) {
        byte[] image = new byte[200 * 100 * 4];
        for (int y = 40; y < 60; y++) {
            for (int x = left; x < left + 60; x++) {
                int i = (y * 200 + x) * 4;
                image[i] = (byte) 200;
                image[i + 3] = (byte) 255;
            }
        }
        return image;
    }
}
