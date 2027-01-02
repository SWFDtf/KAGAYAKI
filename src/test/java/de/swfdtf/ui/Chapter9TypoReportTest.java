package de.swfdtf.ui;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2772}: Tippfehler melden. */
class Chapter9TypoReportTest {

    @TempDir
    Path dir;

    @Test
    void submittingAppendsACompleteEntryAndCloses() throws IOException {
        ScreenManager screens = new ScreenManager();
        QuickTypoReport report = new QuickTypoReport(screens, dir);
        screens.registerScreen(report);

        report.open("start_3", "deutsch", "Ein Felher.", new byte[] {1, 2, 3});
        report.suggestion().setText("Ein Fehler.");
        Path queue = report.submit();
        report.open("start_4", "english", "Fine.", new byte[0]);
        report.submit();

        List<String> lines = Files.readAllLines(queue);
        assertEquals(2, lines.size());
        var first = JsonParser.parseString(lines.get(0)).getAsJsonObject();
        assertEquals("start_3", first.get("lineId").getAsString());
        assertEquals("deutsch", first.get("language").getAsString());
        assertEquals("Ein Fehler.", first.get("suggestion").getAsString());
        assertTrue(Files.exists(dir.resolve(first.get("screenshot").getAsString())));
        assertFalse(report.isVisible());
    }
}
