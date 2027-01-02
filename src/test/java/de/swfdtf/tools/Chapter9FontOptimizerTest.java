package de.swfdtf.tools;

import de.swfdtf.graphics.OpenTypeFontFile;
import de.swfdtf.graphics.OpenTypeShaper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** {@code #2695}: kleinere Schrift, gleiche Glyph-Positionen. */
class Chapter9FontOptimizerTest {

    @TempDir
    Path dir;

    private static final String[][] FONTS = {
        {"NotoSansThai.ttf", "ที่ปั้น ก่ก้ิ"}, {"NotoSansKhmer.ttf", "ខ្មែរស្ត្រី"}, {"NotoSansLao.ttf", "ຂ້ອຍຊື່"},
        {"Inter.ttf", "AVATAR fi To."}, {"NotoSerifTibetan.ttf", "བསྒྲུབས"}
    };

    private static byte[] load(String name) throws IOException {
        return Files.readAllBytes(Path.of("src/test/resources/fonts/intl/" + name));
    }

    @Test
    void shapingStaysIdenticalAndTheFontShrinks() throws IOException {
        for (String[] font : FONTS) {
            byte[] original = load(font[0]);
            byte[] small = FontOptimizer.optimize(original, false);
            assertTrue(small.length <= original.length * 0.8, font[0] + " " + small.length + "/" + original.length);
            OpenTypeFontFile before = OpenTypeFontFile.parse(original);
            OpenTypeFontFile after = OpenTypeFontFile.parse(small);
            assertEquals(new OpenTypeShaper(before).shape(font[1], null, null),
                    new OpenTypeShaper(after).shape(font[1], null, null), font[0]);
            for (int glyph = 0; glyph < before.numGlyphs(); glyph++) {
                assertEquals(before.outline(glyph), after.outline(glyph), font[0] + " Glyphe " + glyph);
            }
        }
    }

    @Test
    void hintedStaticFontLosesItsProgramsButKeepsItsShapes() throws IOException {
        byte[] original = load("NotoSansMongolian.ttf");
        byte[] small = FontOptimizer.optimize(original, true);
        OpenTypeFontFile after = OpenTypeFontFile.parse(small);
        assertTrue(!after.hasTable("fpgm") && !after.hasTable("prep"));
        assertTrue(small.length < original.length * 0.85, small.length + "/" + original.length);
        assertArrayEquals(OpenTypeFontFile.parse(original).tableBytes("GSUB"), after.tableBytes("GSUB"));
    }

    /** Vergleich mit HarfBuzz selbst, wo sein Programm {@code hb-shape} installiert ist. */
    @Test
    void harfBuzzPlacesTheSameGlyphsAtTheSamePositions() throws Exception {
        assumeTrue(Arrays.stream(System.getenv("PATH").split(File.pathSeparator))
                .anyMatch(p -> Files.isExecutable(Path.of(p, "hb-shape"))), "hb-shape fehlt");
        for (String[] font : FONTS) {
            Path original = Files.write(dir.resolve("a.ttf"), load(font[0]));
            Path small = Files.write(dir.resolve("b.ttf"), FontOptimizer.optimize(load(font[0]), false));
            Path text = Files.writeString(dir.resolve("text.txt"), font[1]);
            assertEquals(harfBuzz(original, text), harfBuzz(small, text), font[0]);
        }
    }

    private static String harfBuzz(Path font, Path text) throws Exception {
        ProcessBuilder builder = new ProcessBuilder("hb-shape", "--no-glyph-names",
                "--text-file=" + text, font.toString());
        builder.environment().put("LC_ALL", "C.UTF-8");
        Process process = builder.start();
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor());
        assertTrue(out.startsWith("["), out);
        return out;
    }
}
