package de.swfdtf.tools;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Plugin-Kompatibilitätsmatrix ({@code #5395}): erzeugt aus JUnit-XML-Testberichten (Ausgabe der CI-Läufe) eine
 * Tabelle, welche Features in welchen Editor-Versionen unterstützt werden.
 *
 * <p>Ein Testfall gehört zur Matrix, wenn sein Name dem Muster {@code support[<Editor>|<Version>|<Feature>]} folgt.
 * Ein Feature gilt als unterstützt, wenn alle Testfälle dieser Zelle bestanden haben. Übersprungene Testfälle
 * erzeugen keinen Eintrag. Die Matrix ist eine Ableitung der Testergebnisse und wird nicht von Hand gepflegt.</p>
 */
public final class EditorSupportMatrix {

    private static final Pattern CASE_NAME =
            Pattern.compile("support\\[([^|\\]]+)\\|([^|\\]]+)\\|([^|\\]]+)\\]");

    private EditorSupportMatrix() {
    }

    /**
     * Ein Ergebnis einer Zelle aus einem Testfall.
     *
     * @param editor  Editorname
     * @param version Editor-Version
     * @param feature Feature
     * @param passed  {@code true}, wenn der Testfall bestanden hat
     */
    public record Entry(String editor, String version, String feature, boolean passed) {
    }

    /**
     * Liest alle {@code *.xml}-Berichte eines Verzeichnisses (nicht rekursiv) und extrahiert die Matrixeinträge.
     *
     * @param reportDir Verzeichnis mit JUnit-XML-Berichten
     * @return Einträge in Dateinamen- und Dokumentreihenfolge
     * @throws IOException bei Lese- oder XML-Fehlern
     */
    public static List<Entry> readJUnitReports(Path reportDir) throws IOException {
        Objects.requireNonNull(reportDir, "reportDir");
        List<Path> files;
        try (Stream<Path> listing = Files.list(reportDir)) {
            files = listing.filter(p -> p.getFileName().toString().endsWith(".xml")).sorted().toList();
        }
        List<Entry> entries = new ArrayList<>();
        for (Path file : files) {
            entries.addAll(readReport(file));
        }
        return entries;
    }

    /**
     * Erzeugt die Markdown-Matrix: je Editor eine Tabelle mit Features als Zeilen und Versionen als Spalten.
     *
     * @param entries Matrixeinträge
     * @return Markdown-Text; {@code ja} = unterstützt, {@code nein} = Test fehlgeschlagen, {@code –} = nicht geprüft
     */
    public static String markdown(List<Entry> entries) {
        Objects.requireNonNull(entries, "entries");
        Map<String, Map<String, Map<String, Boolean>>> cells = new TreeMap<>();
        for (Entry e : entries) {
            cells.computeIfAbsent(e.editor(), k -> new TreeMap<>())
                    .computeIfAbsent(e.feature(), k -> new TreeMap<>())
                    .merge(e.version(), e.passed(), Boolean::logicalAnd);
        }
        List<String> lines = new ArrayList<>();
        lines.add("# Plugin-Kompatibilitätsmatrix");
        lines.add("");
        for (Map.Entry<String, Map<String, Map<String, Boolean>>> editor : cells.entrySet()) {
            appendEditor(lines, editor.getKey(), editor.getValue());
        }
        return String.join("\n", lines) + "\n";
    }

    private static void appendEditor(List<String> lines, String editor, Map<String, Map<String, Boolean>> features) {
        TreeSet<String> versions = new TreeSet<>();
        features.values().forEach(v -> versions.addAll(v.keySet()));
        lines.add("## " + editor);
        lines.add("");
        lines.add("| Feature | " + String.join(" | ", versions) + " |");
        lines.add("|---|" + "---|".repeat(versions.size()));
        for (Map.Entry<String, Map<String, Boolean>> feature : features.entrySet()) {
            List<String> row = new ArrayList<>();
            row.add(feature.getKey());
            for (String version : versions) {
                Boolean passed = feature.getValue().get(version);
                row.add(passed == null ? "–" : passed ? "ja" : "nein");
            }
            lines.add("| " + String.join(" | ", row) + " |");
        }
        lines.add("");
    }

    private static List<Entry> readReport(Path file) throws IOException {
        Document doc;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            doc = factory.newDocumentBuilder().parse(file.toFile());
        } catch (SAXException | ParserConfigurationException e) {
            throw new IOException("Testbericht nicht lesbar: " + file, e);
        }
        List<Entry> entries = new ArrayList<>();
        NodeList cases = doc.getElementsByTagName("testcase");
        for (int i = 0; i < cases.getLength(); i++) {
            Element testCase = (Element) cases.item(i);
            Matcher m = CASE_NAME.matcher(testCase.getAttribute("name"));
            if (!m.matches() || hasChild(testCase, "skipped")) {
                continue;
            }
            boolean passed = !hasChild(testCase, "failure") && !hasChild(testCase, "error");
            entries.add(new Entry(m.group(1), m.group(2), m.group(3), passed));
        }
        return entries;
    }

    private static boolean hasChild(Element parent, String name) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element el && name.equals(el.getTagName())) {
                return true;
            }
        }
        return false;
    }
}
