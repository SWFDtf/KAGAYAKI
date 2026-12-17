package de.swfdtf.tools;

import de.swfdtf.tools.PoPotBridge.PoEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Tests für {@link PoPotBridge} ({@code #2645}); {@code msgfmt --check} läuft, sofern installiert. */
class PoPotBridgeTest {

    private static final List<String> LANGUAGES = List.of("de", "en", "pl", "ru", "ar");

    private static List<PoEntry> sampleEntries(String language) {
        int forms = PoPotBridge.pluralFormCount(language);
        List<String> plural = new java.util.ArrayList<>();
        for (int i = 0; i < forms; i++) {
            plural.add(i == 0 ? "%d Münze" : "%d Münzen [" + i + "]");
        }
        return List.of(
                new PoEntry("noun", "Menü", null, List.of("Menü-" + language), "Hauptmenü\nbitte prüfen"),
                new PoEntry("verb", "Menü", null, List.of("menü " + language), ""),
                new PoEntry(null, "Quote \" und \\ Backslash\tTab\n", null, List.of("Zeile 1\nZeile 2\n"), ""),
                new PoEntry(null, "Zeile 1\nZeile 2", null, List.of("Zeile 1\nZeile 2"), ""),
                new PoEntry("coin", "{count} Münze", "{count} Münzen", plural, "Plural-Test"),
                new PoEntry(null, "Leer", null, List.of(""), ""));
    }

    @Test
    void pluralFormsMatchGettextFormulas() {
        assertEquals(2, PoPotBridge.pluralFormCount("de"));
        assertEquals(2, PoPotBridge.pluralFormCount("en"));
        assertEquals(3, PoPotBridge.pluralFormCount("pl"));
        assertEquals(3, PoPotBridge.pluralFormCount("ru"));
        assertEquals(6, PoPotBridge.pluralFormCount("ar"));
        assertEquals("nplurals=2; plural=(n != 1);", PoPotBridge.pluralFormsHeader("de"));
        assertEquals("nplurals=3; plural=(n%10==1 && n%100!=11 ? 0 : n%10>=2 && n%10<=4 "
                + "&& (n%100<10 || n%100>=20) ? 1 : 2);", PoPotBridge.pluralFormsHeader("ru"));
    }

    @Test
    void roundTripIsLosslessForAllLanguagesAndMsgctxtDuplicates() {
        for (String lang : LANGUAGES) {
            List<PoEntry> entries = sampleEntries(lang);
            String text = PoPotBridge.write(entries, lang);
            List<PoEntry> back = PoPotBridge.parse(text);
            assertEquals(entries, back, "Round-Trip muss verlustfrei sein für " + lang);
            assertEquals(text, PoPotBridge.write(back, lang), "Export → Import → Export muss identisch sein: " + lang);
        }
    }

    @Test
    void pluralEntryNeedsNpluralsForms() {
        PoEntry wrong = new PoEntry(null, "a", "as", List.of("x"), "");
        assertThrows(IllegalArgumentException.class, () -> PoPotBridge.write(List.of(wrong), "ar"));
    }

    @Test
    void msgfmtCheckAcceptsEveryLanguage(@TempDir Path dir) throws Exception {
        Path msgfmt = Path.of("/opt/homebrew/bin/msgfmt");
        if (!Files.isExecutable(msgfmt)) {
            msgfmt = Path.of("/usr/bin/msgfmt");
        }
        assumeTrue(Files.isExecutable(msgfmt), "msgfmt nicht installiert, Prüfung übersprungen");
        for (String lang : LANGUAGES) {
            Path po = dir.resolve(lang + ".po");
            Files.writeString(po, PoPotBridge.write(sampleEntries(lang), lang), StandardCharsets.UTF_8);
            Process process = new ProcessBuilder(msgfmt.toString(), "--check", "--output-file=/dev/null",
                    po.toString()).start();
            String stderr = readAll(process.getErrorStream());
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "msgfmt hängt");
            assertEquals(0, process.exitValue(), "msgfmt --check Fehler für " + lang + ": " + stderr);
            assertEquals("", stderr.strip(), "msgfmt --check darf keine Meldungen für " + lang + " ausgeben");
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        in.transferTo(out);
        return out.toString(StandardCharsets.UTF_8);
    }
}
