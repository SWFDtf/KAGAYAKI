package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft den RFC-Prozess unter {@code docs/rfcs/} ({@code #6027}): Vorlage, Format, Status und
 * Entscheidungsprotokoll aller RFCs sowie mindestens drei 3.0-RFCs.
 */
class RfcProcessTest {

    private static final Set<String> STATUS = Set.of(
            "Entwurf", "In Diskussion", "Angenommen", "Abgelehnt", "Zurückgezogen", "Umgesetzt");
    private static final Pattern FILE_NAME = Pattern.compile("(\\d{4})-[a-z0-9-]+\\.md");
    private static final Pattern FIELD = Pattern.compile("^\\| (Nummer|Status|Zielversion|Erstellt) \\| (.+?) \\|$",
            Pattern.MULTILINE);
    private static final Pattern LOG_ROW = Pattern.compile("^\\| (\\d{4}-\\d{2}-\\d{2}) \\| `([^`]+)` \\| .+ \\|$",
            Pattern.MULTILINE);

    private static Path rfcDir() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null && !Files.isDirectory(current.resolve("docs/rfcs"))) {
            current = current.getParent();
        }
        assertTrue(current != null, "docs/rfcs nicht gefunden");
        return current.resolve("docs/rfcs");
    }

    private static List<String> headings(String markdown) {
        List<String> result = new ArrayList<>();
        for (String line : markdown.split("\n")) {
            if (line.startsWith("## ")) {
                result.add(line.substring(3).strip());
            }
        }
        return result;
    }

    @Test
    void atLeastThreeVersionThreeRfcsFollowTheTemplateWithStatusAndDecisionLog() throws IOException {
        Path dir = rfcDir();
        String template = Files.readString(dir.resolve("0000-vorlage.md"), StandardCharsets.UTF_8);
        List<String> templateHeadings = headings(template);
        assertEquals(List.of("Zusammenfassung", "Motivation", "Detailentwurf", "Alternativen",
                "Kompatibilität und Migration", "Offene Fragen", "Entscheidungsprotokoll"), templateHeadings);
        String readme = Files.readString(dir.resolve("README.md"), StandardCharsets.UTF_8);

        List<Path> rfcs;
        try (Stream<Path> files = Files.list(dir)) {
            rfcs = files.filter(p -> FILE_NAME.matcher(p.getFileName().toString()).matches())
                    .filter(p -> !p.getFileName().toString().startsWith("0000-"))
                    .sorted()
                    .toList();
        }
        int versionThree = 0;
        for (Path rfc : rfcs) {
            String name = rfc.getFileName().toString();
            Matcher fileMatcher = FILE_NAME.matcher(name);
            assertTrue(fileMatcher.matches());
            String number = "RFC-" + fileMatcher.group(1);
            String text = Files.readString(rfc, StandardCharsets.UTF_8);

            assertTrue(text.startsWith("# " + number + ": "), name + ": Titelzeile");
            assertEquals(templateHeadings, headings(text), name + ": Abschnitte der Vorlage");
            String status = null;
            String target = null;
            String num = null;
            Matcher field = FIELD.matcher(text);
            while (field.find()) {
                switch (field.group(1)) {
                    case "Nummer" -> num = field.group(2);
                    case "Status" -> status = field.group(2).replace("`", "");
                    case "Zielversion" -> target = field.group(2);
                    default -> assertTrue(field.group(2).matches("\\d{4}-\\d{2}-\\d{2}"), name + ": Erstellt");
                }
            }
            assertEquals(number, num, name + ": Nummer");
            assertTrue(STATUS.contains(status), name + ": unbekannter Status " + status);

            String log = text.substring(text.indexOf("## Entscheidungsprotokoll"));
            Matcher row = LOG_ROW.matcher(log);
            String lastStatus = null;
            String lastDate = "";
            int rows = 0;
            while (row.find()) {
                assertTrue(STATUS.contains(row.group(2)), name + ": Protokollstatus " + row.group(2));
                assertTrue(row.group(1).compareTo(lastDate) >= 0, name + ": Protokoll nicht chronologisch");
                lastDate = row.group(1);
                lastStatus = row.group(2);
                rows++;
            }
            assertTrue(rows >= 1, name + ": Entscheidungsprotokoll leer");
            assertEquals(status, lastStatus, name + ": Status entspricht nicht dem letzten Protokolleintrag");
            assertTrue(readme.contains("[" + number + "](" + name + ")"), name + ": fehlt im RFC-Verzeichnis");
            assertTrue(readme.contains("`" + status + "`"), name + ": Status im Verzeichnis");
            if ("3.0".equals(target)) {
                versionThree++;
            }
        }
        assertFalse(rfcs.isEmpty());
        assertTrue(versionThree >= 3, "mindestens drei 3.0-RFCs erwartet, gefunden: " + versionThree);
    }
}
