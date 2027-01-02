package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2732} Kontextbilder im XLIFF-Paket, {@code #2761} Titelkarten je Sprache. */
class Chapter9LocArtTest {

    @Test
    void everyLabelGetsALinkedContextImage(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    scene classroom\n    \"Hello.\"\n"
                + "    jump next\n\nlabel next:\n    \"Still here.\"\n    return\n");

        Map<String, String> cards = ContextCardBuilder.exportPackage(dir, dir.resolve("pack"), "en", "de");

        assertEquals(List.of("start", "next"), List.copyOf(cards.keySet()));
        String xliff = Files.readString(dir.resolve("pack/de.xlf"));
        for (String file : cards.values()) {
            byte[] jpeg = Files.readAllBytes(dir.resolve("pack").resolve(file));
            assertEquals((byte) 0xFF, jpeg[0]);
            assertEquals((byte) 0xD8, jpeg[1]);
            assertTrue(xliff.contains("<mda:meta type=\"image\">" + file + "</mda:meta>"), file);
        }
        assertEquals(2, new Xliff21Bridge().importXliff(xliff).size());
    }

    @Test
    void titleCardsAreBuiltForEveryLanguage(@TempDir Path dir) throws IOException {
        Path fonts = Files.createDirectories(dir.resolve("assets/fonts"));
        Path japanese = Path.of("/usr/share/fonts/opentype/ipafont-gothic/ipag.ttf");
        Path arabic = Path.of("src/test/resources/fonts/arabic/NotoNaskhArabic.ttf");
        for (String language : List.of("de", "en", "ar")) {
            Files.copy(arabic, fonts.resolve("title-" + language + ".ttf"));
        }
        // Ohne japanische Schrift auf dem Rechner bleibt Japanisch außen vor (keine Schrift im Repository).
        boolean hasJapanese = Files.isRegularFile(japanese);
        if (hasJapanese) {
            Files.copy(japanese, fonts.resolve("title-ja.ttf"));
        }
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    return\n\n"
                + "translate de strings:\n    old \"Chapter One\"\n    new \"Kapitel Eins mit sehr langem Namen\"\n\n"
                + "translate ja strings:\n    old \"Chapter One\"\n    new \"第一章\"\n\n"
                + "translate ar strings:\n    old \"Chapter One\"\n    new \"الفصل الأول\"\n");
        Path svg = Files.writeString(dir.resolve("chapter.svg"), "<svg viewBox=\"0 0 320 120\">"
                + "<rect width=\"320\" height=\"120\" fill=\"#102040\"/>"
                + "<text x=\"160\" y=\"75\" font-size=\"40\" fill=\"#ffffff\" text-anchor=\"middle\" "
                + "textLength=\"280\" font-family=\"title-{lang}.ttf\">Chapter One</text></svg>");
        List<String> languages = hasJapanese ? List.of("de", "en", "ja", "ar") : List.of("de", "en", "ar");

        List<Path> files = TitleCardBatch.build(dir, svg, dir.resolve("out"), languages);

        assertEquals(languages.size(), files.size());
        for (int i = 1; i < files.size(); i++) {
            assertFalse(java.util.Arrays.equals(Files.readAllBytes(files.get(0)), Files.readAllBytes(files.get(i))));
        }
        Files.copy(arabic, fonts.resolve("title-ja.ttf"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        assertThrows(IOException.class, () -> TitleCardBatch.build(dir, svg, dir.resolve("out"), List.of("ja")),
                "fehlende Zeichen werden gemeldet statt als Kästchen gebacken");
    }
}
