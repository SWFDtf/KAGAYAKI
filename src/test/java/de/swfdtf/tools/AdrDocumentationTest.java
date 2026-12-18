package de.swfdtf.tools;

import de.swfdtf.tools.QualityAssuranceAndReleaseServices.RepositoryLinkChecker;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt #3247: Jedes neue Kernpaket unter {@code de.swfdtf} verlinkt mindestens ein geprüftes ADR, und jedes ADR
 * hat Status, Prüfvermerk, die Abschnitte Kontext, Verworfene Alternativen und Konsequenzen sowie gültige Links.
 *
 * <p>Neue Kernpakete werden zur Testzeit aus dem Dateisystem abgeleitet: alle Unterordner von
 * {@code src/main/java/de/swfdtf}, die nicht zu den neun v1-Paketen aus {@code AGENTS.md} gehören.</p>
 */
class AdrDocumentationTest {

    /** Die neun v1-Unterpakete laut AGENTS.md (zusammen mit wurzel {@code de.swfdtf} sind es zehn). */
    private static final Set<String> V1_PACKAGES = Set.of(
            "core", "parser", "graphics", "ui", "audio", "state", "math", "tools", "git");

    /** Namen der Pflicht-ADRs für die Teilsysteme aus #3247. */
    private static final List<String> REQUIRED_ADR_TOPICS = List.of(
            "vulkan-backend-spi", "ecs-archetypen-und-chunks", "netzwerk-sync-udp-und-rollback",
            "mod-skript-sandbox");

    private static final Pattern ADR_LINK = Pattern.compile("\\]\\(([^)\\s]*docs/adr/[^)\\s]+\\.md)\\)");
    private static final Pattern STATUS_ROW = Pattern.compile("\\|\\s*Status\\s*\\|\\s*`([^`]+)`\\s*\\|");
    private static final Pattern CHECKED_ROW = Pattern.compile(
            "\\|\\s*Geprüft am\\s*\\|\\s*(\\d{4}-\\d{2}-\\d{2})\\s*\\|");
    private static final Set<String> ALLOWED_STATUS = Set.of("Vorgeschlagen", "Akzeptiert", "Ersetzt");
    private static final List<String> REQUIRED_SECTIONS = List.of(
            "## Kontext", "## Verworfene Alternativen", "## Konsequenzen");

    @Test
    void everyNewCorePackageLinksAcceptedAdr() throws IOException {
        Path root = Path.of("").toAbsolutePath().normalize();
        Path javaRoot = root.resolve("src/main/java/de/swfdtf");
        List<Path> newPackages;
        try (Stream<Path> dirs = Files.list(javaRoot)) {
            newPackages = dirs
                    .filter(Files::isDirectory)
                    .filter(d -> !V1_PACKAGES.contains(d.getFileName().toString()))
                    .filter(d -> Files.isRegularFile(d.resolve("AGENT_CONTEXT.md")))
                    .sorted()
                    .toList();
        }
        assertTrue(newPackages.size() >= 13, "erwartet mind. 13 neue Kernpakete, gefunden: " + newPackages.size());

        Set<String> acceptedAdrs = acceptedAdrFileNames(root);
        for (Path pkg : newPackages) {
            Path context = pkg.resolve("AGENT_CONTEXT.md");
            String text = Files.readString(context, StandardCharsets.UTF_8);
            Matcher m = ADR_LINK.matcher(text);
            int links = 0;
            while (m.find()) {
                links++;
                String target = m.group(1);
                String fileName = Path.of(target).getFileName().toString();
                assertTrue(acceptedAdrs.contains(fileName),
                        pkg.getFileName() + " verlinkt kein geprüftes ADR: " + target);
            }
            assertTrue(links >= 1, pkg.getFileName() + " verlinkt kein ADR in AGENT_CONTEXT.md");
            assertEquals(List.of(), RepositoryLinkChecker.checkRelativeLinks(root, List.of(context)),
                    "defekte Links in " + context);
        }
    }

    @Test
    void everyAdrHasStatusCheckAndMandatorySections() throws IOException {
        Path root = Path.of("").toAbsolutePath().normalize();
        List<Path> adrs = adrFiles(root);
        assertTrue(adrs.size() >= 5, "erwartet mind. 5 ADR-Dateien, gefunden: " + adrs.size());
        Set<String> names = new TreeSet<>();
        for (Path adr : adrs) {
            String text = Files.readString(adr, StandardCharsets.UTF_8);
            String fileName = adr.getFileName().toString();
            names.add(fileName.replaceFirst("^\\d{4}-", "").replaceFirst("\\.md$", ""));
            Matcher status = STATUS_ROW.matcher(text);
            assertTrue(status.find(), fileName + " hat keine Statuszeile");
            assertTrue(ALLOWED_STATUS.contains(status.group(1)),
                    fileName + " hat unbekannten Status " + status.group(1));
            assertTrue(CHECKED_ROW.matcher(text).find(), fileName + " hat kein Feld 'Geprüft am' mit Datum");
            for (String section : REQUIRED_SECTIONS) {
                assertTrue(text.contains(section), fileName + " fehlt der Abschnitt " + section);
            }
            assertEquals(List.of(), RepositoryLinkChecker.checkRelativeLinks(root, List.of(adr)),
                    "defekte Links in " + fileName);
        }
        for (String topic : REQUIRED_ADR_TOPICS) {
            assertTrue(names.contains(topic), "Pflicht-ADR fehlt: " + topic);
        }
    }

    @Test
    void adrLinkPatternDetectsAdrLinksAndIgnoresOthers() {
        String sample = "[ADR](../../docs/adr/0001-x.md) und [RFC](../../docs/rfcs/0004.md)";
        Matcher m = ADR_LINK.matcher(sample);
        assertTrue(m.find());
        assertEquals("../../docs/adr/0001-x.md", m.group(1));
        assertFalse(m.find(), "RFC-Links dürfen nicht als ADR zählen");
    }

    private static Set<String> acceptedAdrFileNames(Path root) throws IOException {
        Set<String> accepted = new TreeSet<>();
        for (Path adr : adrFiles(root)) {
            String text = Files.readString(adr, StandardCharsets.UTF_8);
            Matcher status = STATUS_ROW.matcher(text);
            if (status.find() && "Akzeptiert".equals(status.group(1)) && CHECKED_ROW.matcher(text).find()) {
                accepted.add(adr.getFileName().toString());
            }
        }
        return accepted;
    }

    private static List<Path> adrFiles(Path root) throws IOException {
        try (Stream<Path> files = Files.list(root.resolve("docs/adr"))) {
            return files
                    .filter(p -> p.getFileName().toString().matches("(?!0000-)\\d{4}-.+\\.md"))
                    .sorted()
                    .toList();
        }
    }
}
