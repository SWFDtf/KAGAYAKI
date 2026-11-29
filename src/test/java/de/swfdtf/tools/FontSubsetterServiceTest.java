package de.swfdtf.tools;

import de.swfdtf.graphics.FontAtlas;
import de.swfdtf.graphics.OpenTypeFontBuilder;
import de.swfdtf.graphics.OpenTypeFontFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.SplittableRandom;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 10, Ziel {@code #2626}: deterministisches Font-Subsetting. Da das Repository keine echte CJK-Schrift
 * enthält (und keine heruntergeladen wird), wird eine prozedurale CJK-Schrift (6.000 Ideogramme U+4E00 ff., Hiragana,
 * Latein/Satzzeichen inklusive aller Zeichen des Demo-Projekts) erzeugt und auf die tatsächlich im Demo-Projekt
 * ({@code demo/project}, Skripte und {@code tl/}) verwendeten Codepoints plus UI-Zeichensatz reduziert.
 */
class FontSubsetterServiceTest {

    private static final Path DEMO_PROJECT = Path.of("demo/project");

    private static byte[] syntheticCjkFont(Set<Integer> extraCodepoints) {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("KagayakiSynthCJK", 1000, 880, -120);
        SortedSet<Integer> cps = new TreeSet<>(extraCodepoints);
        FontSubsetterService.DEFAULT_UI_CHARSET.codePoints().forEach(cps::add);
        for (int cp = 0x3041; cp <= 0x3096; cp++) {
            cps.add(cp);
        }
        for (int cp = 0x4E00; cp < 0x4E00 + 6000; cp++) {
            cps.add(cp);
        }
        for (int cp : cps) {
            if (Character.isISOControl(cp)) {
                continue;
            }
            SplittableRandom random = new SplittableRandom(cp);
            List<OpenTypeFontFile.Contour> strokes = new ArrayList<>();
            int count = cp == ' ' || cp == 0x00A0 ? 0 : 3 + random.nextInt(5);
            for (int s = 0; s < count; s++) {
                int x0 = 40 + random.nextInt(700);
                int y0 = -80 + random.nextInt(700);
                boolean horizontal = random.nextBoolean();
                int w = horizontal ? 150 + random.nextInt(250) : 50 + random.nextInt(40);
                int h = horizontal ? 50 + random.nextInt(40) : 150 + random.nextInt(250);
                strokes.add(OpenTypeFontBuilder.rectangle(x0, y0, x0 + w, y0 + h));
            }
            if (cp >= 0x3041 && cp <= 0x3096) {
                strokes.add(OpenTypeFontBuilder.ellipse(500, 300, 200 + random.nextInt(100), 220));
            }
            int gid = b.addGlyph("u" + Integer.toHexString(cp), cp >= 0x3000 ? 1000 : 600, strokes);
            b.mapCodepoint(cp, gid);
        }
        return b.build();
    }

    @Test
    void subsetsDemoBuildCjkFontByMoreThanSeventyFivePercentWithFullCoverage() throws IOException {
        FontSubsetterService service = new FontSubsetterService();
        SortedSet<Integer> demoCodepoints = service.collectProjectCodepoints(DEMO_PROJECT);
        assertTrue(demoCodepoints.size() > 60, "Demo-Projekt liefert zu wenige Codepoints: " + demoCodepoints.size());
        byte[] source = syntheticCjkFont(demoCodepoints);
        OpenTypeFontFile original = OpenTypeFontFile.parse(source);
        assertTrue(original.numGlyphs() > 6000);

        SortedSet<Integer> requested = new TreeSet<>(demoCodepoints);
        FontSubsetterService.DEFAULT_UI_CHARSET.codePoints().forEach(requested::add);
        FontSubsetterService.SubsetFont subset = service.subset(source, requested);
        FontSubsetterService.SubsetResult result = subset.result();

        System.out.println("[#2626] " + result.originalBytes() + " -> " + result.subsetBytes() + " Byte, Glyphen "
                + result.originalGlyphs() + " -> " + result.subsetGlyphs() + ", Reduktion " + result.reduction());
        assertTrue(result.subsetApplied());
        assertTrue(result.reduction() >= 0.75, "Reduktion nur " + result.reduction());
        assertTrue(result.missing().isEmpty(), "Fehlende Glyphen: " + result.missing());
        assertEquals(requested.stream().filter(cp -> !Character.isISOControl(cp)).count(), result.covered().size());

        OpenTypeFontFile reduced = OpenTypeFontFile.parse(subset.fontBytes());
        assertEquals(result.subsetGlyphs(), reduced.numGlyphs());
        for (int cp : result.covered()) {
            int oldGid = original.glyphForCodepoint(cp);
            int newGid = reduced.glyphForCodepoint(cp);
            assertNotEquals(0, newGid, "Codepoint U+" + Integer.toHexString(cp) + " fehlt im Subset");
            assertEquals(original.outline(oldGid), reduced.outline(newGid), "Umriss U+" + Integer.toHexString(cp));
            assertEquals(original.advanceWidth(oldGid), reduced.advanceWidth(newGid));
        }
        assertEquals(0, reduced.glyphForCodepoint(0x5000), "Ungenutzte Ideogramme müssen entfernt sein");
        assertEquals(0xB1B0AFBAL, OpenTypeFontBuilder.checksum(subset.fontBytes()));
    }

    @Test
    void subsetIsDeterministicAndReadableByStbTruetype() {
        Set<Integer> codepoints = new TreeSet<>();
        "Spieglein 世界 こんにちは".codePoints().forEach(codepoints::add);
        byte[] source = syntheticCjkFont(codepoints);
        FontSubsetterService service = new FontSubsetterService();
        byte[] first = service.subset(source, codepoints).fontBytes();
        byte[] second = service.subset(source.clone(), new TreeSet<>(codepoints)).fontBytes();
        assertArrayEquals(first, second);

        try (FontAtlas atlas = FontAtlas.fromTrueTypeBytes(first, 32f, false)) {
            assertFalse(atlas.isBuiltinFallback());
            atlas.ensureCodepoints("世界S");
            assertTrue(atlas.hasGlyph(0x4E16));
            assertTrue(atlas.getGlyph(0x4E16).advanceWidth() > 0f);
        }
    }

    @Test
    void subsetsAllProjectFontsIntoStagingDirectory(@TempDir Path temp) throws IOException {
        Path project = temp.resolve("project");
        Files.createDirectories(project.resolve("assets/fonts"));
        Files.createDirectories(project.resolve("kapitel"));
        Files.createDirectories(project.resolve("tl/japanese"));
        Files.createDirectories(project.resolve("saves"));
        Files.writeString(project.resolve("kapitel/a.vjava"), "label start:\n    \"Spieglein, 世丈!\"\n",
                StandardCharsets.UTF_8);
        Files.writeString(project.resolve("tl/japanese/t.vjava"), "translate japanese strings:\n"
                + "    old \"Spieglein\"\n    new \"こんにちは\"\n", StandardCharsets.UTF_8);
        Files.writeString(project.resolve("saves/x.json"), "{\"name\":\"龍\"}", StandardCharsets.UTF_8);
        Files.write(project.resolve("assets/fonts/SynthCJK.ttf"), syntheticCjkFont(Set.of()));

        FontSubsetterService service = new FontSubsetterService();
        SortedSet<Integer> collected = service.collectProjectCodepoints(project);
        assertTrue(collected.contains(0x4E16) && collected.contains(0x3053));
        assertFalse(collected.contains(0x9F8D), "saves/ darf nicht gescannt werden");

        List<FontSubsetterService.SubsetResult> results =
                service.subsetProjectFonts(project, temp.resolve("staging"), "龍");
        assertEquals(1, results.size());
        FontSubsetterService.SubsetResult r = results.get(0);
        assertTrue(Files.isRegularFile(temp.resolve("staging/assets/fonts/SynthCJK.ttf")));
        assertEquals(Files.size(r.target()), r.subsetBytes());
        assertTrue(r.reduction() >= 0.75);
        assertEquals(Set.of(0x9F8D), r.missing(), "nur das nicht in der Schrift enthaltene Extra-Zeichen fehlt");
    }
}
