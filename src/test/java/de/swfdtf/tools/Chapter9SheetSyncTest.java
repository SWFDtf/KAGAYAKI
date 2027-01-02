package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2681}: CSV-Blatt in beide Richtungen. */
class Chapter9SheetSyncTest {

    @TempDir
    Path dir;

    @Test
    void fiveThousandRowsWithLineBreaksAndQuotesSurviveBothDirections() throws IOException {
        StringBuilder sheet = new StringBuilder("key,source_de,en,lqa_status,notes\n");
        for (int i = 0; i < 5000; i++) {
            sheet.append("k").append(i).append(",\"Er rief \"\"Halt\"\",\nund ging.\",\"He said \"\"stop\"\", ")
                    .append(i).append("\nand left.\",").append(i == 0 ? "locked" : "translated").append(",Notiz\n");
        }
        Path csv = dir.resolve("blatt.csv");
        Files.writeString(csv, sheet, StandardCharsets.UTF_8);
        Map<String, String> languages = new LinkedHashMap<>(Map.of("en", "english"));

        assertEquals(5000, SheetSyncBridge.importSheet(csv, dir, languages));
        String first = Files.readString(csv);
        SheetSyncBridge.exportSheet(dir, csv, languages);
        assertEquals(first.replace(",translated,", ",TRANSLATED,").replace(",locked,", ",LOCKED,"),
                Files.readString(csv));

        Files.writeString(csv, "key,source_de,en\nk0,neu,changed\nk1,neu,changed\n", StandardCharsets.UTF_8);
        assertEquals(1, SheetSyncBridge.importSheet(csv, dir, languages));
        SheetSyncBridge.exportSheet(dir, csv, languages);
        assertTrue(Files.readString(csv).contains("He said \"\"stop\"\", 0\nand left."));
        assertTrue(Files.readString(csv).contains("k1,neu,changed,TRANSLATED,"));
    }
}
