package de.swfdtf.tools;

import de.swfdtf.parser.CldrPluralRules;
import de.swfdtf.parser.VJavaAst;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Bidirektionale XLIFF-2.1-Brücke für {@code .vjava}-Dialoge mit Inline-Tag-Schutz ({@code #2627}).
 *
 * <p>Export: Jede Dialogzeile ({@code say}) und jede Menüoption wird eine {@code <unit>} mit
 * Kontext-{@code <notes>} (Sprecher, Label, Quelldatei:Zeile), {@code <originalData>} und einem
 * {@code <segment state="…">}. VN-Tags werden geschützt: gepaarte Tags ({@code {color=#f00}…{/color}},
 * {@code {b}…{/b}}, verschachtelt) werden zu {@code <pc dataRefStart dataRefEnd>}, eigenständige Tags
 * ({@code {w}}, {@code {w=0.5}}, {@code {p}}, {@code {nw}}, {@code [var]}, ungepaarte Öffner/Schließer) zu
 * {@code <ph dataRef>}; der Originaltext jedes Tags steht bitgenau in {@code <data>}. Escapes {@code [[} und
 * <code>&#123;&#123;</code> bleiben Text.</p>
 *
 * <p>Import: Liest {@code <source>}/{@code <target>} inklusive {@code <ph>}, {@code <pc>}, {@code <sc>}/{@code <ec>}
 * zurück und setzt die Originaldaten wieder ein; unbekannte {@code dataRef}s werden abgelehnt.
 * {@link #validateTags(Unit)} meldet verlorene, hinzugefügte oder veränderte Tags im Ziel.</p>
 */
public final class Xliff21Bridge {

    /** XLIFF-2.x-Kern-Namespace. */
    public static final String NAMESPACE = "urn:oasis:names:tc:xliff:document:2.0";
    /** XLIFF-Version. */
    public static final String VERSION = "2.1";

    private static final Pattern TAG = Pattern.compile("\\{\\{|\\[\\[|\\{(/?)([A-Za-z_][A-Za-z0-9_-]*)([^{}]*)}"
            + "|\\[([^\\[\\]]+)]");

    /** XLIFF-Segmentstatus. */
    public enum SegmentState {
        /** Unübersetzt. */
        INITIAL,
        /** Übersetzt. */
        TRANSLATED,
        /** Geprüft. */
        REVIEWED,
        /** Final. */
        FINAL;

        /**
         * Liefert den XLIFF-Attributwert.
         *
         * @return Attributwert
         */
        public String xmlName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /**
         * Parst einen XLIFF-Attributwert ({@code null} → {@link #INITIAL}).
         *
         * @param value Attributwert
         * @return Status
         */
        public static SegmentState fromXml(String value) {
            return value == null || value.isEmpty() ? INITIAL : valueOf(value.toUpperCase(Locale.ROOT));
        }
    }

    /**
     * Kontextnotiz einer Einheit.
     *
     * @param category Kategorie ({@code speaker}, {@code label}, {@code location}, {@code comment} …)
     * @param text     Inhalt
     */
    public record Note(String category, String text) {
    }

    /**
     * Übersetzungseinheit.
     *
     * @param id     stabile Einheits-ID
     * @param file   Quelldatei relativ zum Projekt (Gruppierung in {@code <file>})
     * @param notes  Kontextnotizen
     * @param source Quelltext im {@code .vjava}-Format (mit Tags)
     * @param target Zieltext im {@code .vjava}-Format (leer, wenn unübersetzt)
     * @param state  Segmentstatus
     */
    public record Unit(String id, String file, List<Note> notes, String source, String target, SegmentState state) {
        /**
         * Validiert und kopiert die Notizen.
         *
         * @param id     ID
         * @param file   Datei
         * @param notes  Notizen
         * @param source Quelltext
         * @param target Zieltext
         * @param state  Status
         */
        public Unit {
            Objects.requireNonNull(id, "id");
            file = file == null ? "" : file;
            notes = List.copyOf(notes);
            Objects.requireNonNull(source, "source");
            target = target == null ? "" : target;
            state = state == null ? SegmentState.INITIAL : state;
        }

        /**
         * Liefert eine Kopie mit neuem Ziel und Status.
         *
         * @param newTarget Zieltext
         * @param newState  Status
         * @return neue Einheit
         */
        public Unit withTarget(String newTarget, SegmentState newState) {
            return new Unit(id, file, notes, source, newTarget, newState);
        }
    }

    /** Geschützter Inline-Code eines Textes. */
    private record Code(String original, boolean opening, boolean closing, String name) {
    }

    /** Token eines zerlegten Textes: entweder Text oder Code. */
    private record Token(String text, Code code) {
    }

    /**
     * Erzeugt die Brücke.
     */
    public Xliff21Bridge() {
    }

    // ------------------------------------------------------------------ Einheiten sammeln

    /**
     * Sammelt alle Dialogzeilen und Menüoptionen eines Projekts in Quellreihenfolge (Datei, Zeile).
     *
     * @param project Projekt-AST
     * @return Einheiten mit Status {@link SegmentState#INITIAL}
     */
    public List<Unit> collectUnits(VJavaAst.ProjectAst project) {
        Objects.requireNonNull(project, "project");
        List<Object[]> raw = new ArrayList<>();
        for (VJavaAst.LabelNode label : project.labels().values()) {
            collect(label.name(), label.statements(), raw);
        }
        raw.sort(Comparator.comparing((Object[] r) -> (String) r[2]).thenComparingInt(r -> (Integer) r[3])
                .thenComparing(r -> (String) r[1]));
        List<Unit> units = new ArrayList<>();
        Map<String, Integer> perLabel = new HashMap<>();
        Path root = project.projectRoot();
        for (Object[] r : raw) {
            String label = (String) r[0];
            int index = perLabel.merge(label, 1, Integer::sum);
            String file = relativeFile(root, (String) r[2]);
            List<Note> notes = new ArrayList<>();
            if (r[4] != null && !((String) r[4]).isBlank()) {
                notes.add(new Note("speaker", ((String) r[4]).trim()));
                VJavaAst.CharacterDef who = project.characters().get(((String) r[4]).trim());
                if (who != null && who.properties().containsKey("reading")) {
                    notes.add(new Note("reading", who.displayName() + " = " + who.properties().get("reading")));
                }
            }
            notes.add(new Note("label", label));
            notes.add(new Note("location", file + ":" + r[3]));
            if ("menu".equals(r[5])) {
                notes.add(new Note("comment", "Menüoption"));
            }
            units.add(new Unit(label + "." + index, file, notes, (String) r[1], "", SegmentState.INITIAL));
        }
        return units;
    }

    private static String relativeFile(Path root, String sourceFile) {
        if (sourceFile == null || sourceFile.isEmpty()) {
            return "";
        }
        Path p = Path.of(sourceFile);
        if (root != null && p.isAbsolute() && p.startsWith(root.toAbsolutePath())) {
            p = root.toAbsolutePath().relativize(p);
        } else if (root != null && p.startsWith(root)) {
            p = root.relativize(p);
        }
        return p.toString().replace('\\', '/');
    }

    private static void collect(String label, List<VJavaAst.Statement> statements, List<Object[]> out) {
        for (VJavaAst.Statement stmt : statements) {
            switch (stmt) {
                case VJavaAst.SayStatement say -> out.add(new Object[] {label, say.text() == null ? "" : say.text(),
                    say.sourceFile() == null ? "" : say.sourceFile(), say.lineNumber(), say.speakerId(), "say"});
                case VJavaAst.MenuStatement menu -> {
                    for (VJavaAst.MenuChoice choice : menu.choices()) {
                        out.add(new Object[] {label, choice.text() == null ? "" : choice.text(),
                            choice.sourceFile() == null ? "" : choice.sourceFile(), choice.lineNumber(), null, "menu"});
                        collect(label, choice.body(), out);
                    }
                }
                case VJavaAst.IfStatement s -> s.branches().forEach(b -> collect(label, b.body(), out));
                case VJavaAst.MatchStatement s -> {
                    s.cases().forEach(c -> collect(label, c.body(), out));
                    if (s.defaultBody() != null) {
                        collect(label, s.defaultBody(), out);
                    }
                }
                case VJavaAst.ParallelStatement s -> collect(label, s.statements(), out);
                case VJavaAst.RepeatStatement s -> collect(label, s.body(), out);
                case VJavaAst.WhileStatement s -> collect(label, s.body(), out);
                case VJavaAst.RandomStatement s -> s.branches().forEach(b -> collect(label, b.body(), out));
                default -> {
                }
            }
        }
    }

    // ------------------------------------------------------------------ Tokenisierung

    private static List<Token> tokenize(String text) {
        List<Token> tokens = new ArrayList<>();
        Matcher m = TAG.matcher(text);
        int last = 0;
        StringBuilder pending = new StringBuilder();
        while (m.find()) {
            pending.append(text, last, m.start());
            String match = m.group();
            if ("{{".equals(match) || "[[".equals(match)) {
                pending.append(match);
            } else {
                if (!pending.isEmpty()) {
                    tokens.add(new Token(pending.toString(), null));
                    pending.setLength(0);
                }
                if (m.group(4) != null) {
                    tokens.add(new Token(null, new Code(match, false, false, "[" + m.group(4) + "]")));
                } else {
                    boolean closing = "/".equals(m.group(1));
                    tokens.add(new Token(null, new Code(match, !closing, closing, m.group(2))));
                }
            }
            last = m.end();
        }
        pending.append(text.substring(last));
        if (!pending.isEmpty()) {
            tokens.add(new Token(pending.toString(), null));
        }
        return tokens;
    }

    /**
     * Liefert alle geschützten Tags eines {@code .vjava}-Textes in Reihenfolge (bitgenauer Originaltext).
     *
     * @param text Text
     * @return Tags wie {@code {color=#ff0000}}, {@code {/color}}, {@code [var]}, {@code {w}}
     */
    public static List<String> extractTags(String text) {
        List<String> tags = new ArrayList<>();
        for (Token t : tokenize(text)) {
            if (t.code() != null) {
                tags.add(t.code().original());
            }
        }
        return tags;
    }

    /**
     * Prüft den Tag-Schutz einer Einheit: Das Ziel muss dieselbe Tag-Multimenge wie die Quelle enthalten.
     *
     * @param unit Einheit
     * @return Verstöße (leer, wenn das Ziel leer ist oder alle Tags erhalten sind)
     */
    public static List<String> validateTags(Unit unit) {
        List<String> problems = new ArrayList<>();
        if (unit.target().isEmpty()) {
            return problems;
        }
        List<String> source = new ArrayList<>(extractTags(unit.source()));
        List<String> target = new ArrayList<>(extractTags(unit.target()));
        for (String tag : new ArrayList<>(source)) {
            if (target.remove(tag)) {
                source.remove(tag);
            }
        }
        source.forEach(tag -> problems.add(unit.id() + ": Tag fehlt im Ziel: " + tag));
        target.forEach(tag -> problems.add(unit.id() + ": unbekannter Tag im Ziel: " + tag));
        return problems;
    }

    // ------------------------------------------------------------------ Export

    /**
     * Serialisiert Einheiten als XLIFF-2.1-Dokument.
     *
     * @param units          Einheiten
     * @param sourceLanguage Quellsprache (Engine-Name oder BCP-47, z. B. {@code deutsch} → {@code de})
     * @param targetLanguage Zielsprache
     * @return XML-Dokument
     */
    public String export(List<Unit> units, String sourceLanguage, String targetLanguage) {
        return export(units, sourceLanguage, targetLanguage, Map.of());
    }

    /**
     * Wie {@link #export(List, String, String)}, mit Kontextbild je Label als {@code mda:metadata} ({@code #2732}).
     *
     * @param units          Einheiten
     * @param sourceLanguage Ausgangssprache
     * @param targetLanguage Zielsprache
     * @param images         Label und Bild-URL
     * @return XLIFF-Dokument
     */
    public String export(List<Unit> units, String sourceLanguage, String targetLanguage, Map<String, String> images) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<xliff xmlns=\"").append(NAMESPACE)
                .append(images.isEmpty() ? "" : "\" xmlns:mda=\"urn:oasis:names:tc:xliff:metadata:2.0")
                .append("\" version=\"").append(VERSION)
                .append("\" srcLang=\"").append(attr(CldrPluralRules.normalizeLanguage(sourceLanguage)))
                .append("\" trgLang=\"").append(attr(CldrPluralRules.normalizeLanguage(targetLanguage)))
                .append("\">\n");
        Map<String, List<Unit>> byFile = new LinkedHashMap<>();
        for (Unit u : units) {
            byFile.computeIfAbsent(u.file(), k -> new ArrayList<>()).add(u);
        }
        int fileIndex = 1;
        for (Map.Entry<String, List<Unit>> file : byFile.entrySet()) {
            sb.append("  <file id=\"f").append(fileIndex++).append("\" original=\"").append(attr(file.getKey()))
                    .append("\">\n");
            int unitIndex = 1;
            for (Unit unit : file.getValue()) {
                appendUnit(sb, unit, unitIndex++, unit.notes().stream().filter(n -> "label".equals(n.category()))
                        .map(n -> images.get(n.text())).filter(Objects::nonNull).findFirst().orElse(null));
            }
            sb.append("  </file>\n");
        }
        sb.append("</xliff>\n");
        return sb.toString();
    }

    private static void appendUnit(StringBuilder sb, Unit unit, int index, String image) {
        sb.append("    <unit id=\"u").append(index).append("\" name=\"").append(attr(unit.id())).append("\">\n");
        if (image != null) {
            sb.append("      <mda:metadata>\n        <mda:metaGroup category=\"context\">\n          ")
                    .append("<mda:meta type=\"image\">").append(text(image))
                    .append("</mda:meta>\n        </mda:metaGroup>\n      </mda:metadata>\n");
        }
        if (!unit.notes().isEmpty()) {
            sb.append("      <notes>\n");
            for (Note note : unit.notes()) {
                sb.append("        <note category=\"").append(attr(note.category())).append("\">")
                        .append(text(note.text())).append("</note>\n");
            }
            sb.append("      </notes>\n");
        }
        Map<String, String> data = new LinkedHashMap<>();
        String source = inline(unit.source(), data, "s");
        String target = unit.target().isEmpty() ? null : inline(unit.target(), data, "t");
        if (!data.isEmpty()) {
            sb.append("      <originalData>\n");
            data.forEach((id, original) -> sb.append("        <data id=\"").append(id).append("\">")
                    .append(text(original)).append("</data>\n"));
            sb.append("      </originalData>\n");
        }
        sb.append("      <segment id=\"s1\" state=\"").append(unit.state().xmlName()).append("\">\n");
        sb.append("        <source xml:space=\"preserve\">").append(source).append("</source>\n");
        if (target != null) {
            sb.append("        <target xml:space=\"preserve\">").append(target).append("</target>\n");
        }
        sb.append("      </segment>\n");
        sb.append("    </unit>\n");
    }

    private static String inline(String vjava, Map<String, String> data, String prefix) {
        List<Token> tokens = tokenize(vjava);
        int[] partner = new int[tokens.size()];
        Arrays.fill(partner, -1);
        List<Integer> stack = new ArrayList<>();
        for (int i = 0; i < tokens.size(); i++) {
            Code c = tokens.get(i).code();
            if (c == null) {
                continue;
            }
            if (c.opening()) {
                stack.add(i);
            } else if (c.closing()) {
                for (int s = stack.size() - 1; s >= 0; s--) {
                    if (tokens.get(stack.get(s)).code().name().equals(c.name())) {
                        partner[stack.get(s)] = i;
                        partner[i] = stack.get(s);
                        stack.subList(s, stack.size()).clear();
                        break;
                    }
                }
            }
        }
        // Paare müssen sauber verschachtelt sein; sonst als Platzhalter exportieren.
        for (int i = 0; i < tokens.size(); i++) {
            if (partner[i] > i) {
                for (int k = i + 1; k < partner[i]; k++) {
                    if (partner[k] >= 0 && (partner[k] < i || partner[k] > partner[i])) {
                        partner[partner[i]] = -1;
                        partner[i] = -1;
                        break;
                    }
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        int[] counter = {data.size()};
        for (int i = 0; i < tokens.size(); i++) {
            Token t = tokens.get(i);
            if (t.code() == null) {
                sb.append(text(t.text()));
                continue;
            }
            String id = prefix + (++counter[0]);
            String dataId = "d" + id;
            if (partner[i] > i) {
                String endData = "d" + prefix + (++counter[0]);
                data.put(dataId, t.code().original());
                data.put(endData, tokens.get(partner[i]).code().original());
                sb.append("<pc id=\"").append(id).append("\" dataRefStart=\"").append(dataId)
                        .append("\" dataRefEnd=\"").append(endData).append("\">");
            } else if (partner[i] >= 0 && partner[i] < i) {
                sb.append("</pc>");
            } else {
                data.put(dataId, t.code().original());
                sb.append("<ph id=\"").append(id).append("\" dataRef=\"").append(dataId).append("\"/>");
            }
        }
        return sb.toString();
    }

    private static String text(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String attr(String value) {
        return text(value).replace("\"", "&quot;");
    }

    // ------------------------------------------------------------------ Import

    /**
     * Liest ein XLIFF-2.x-Dokument zurück in Einheiten (Tags werden aus {@code <originalData>} rekonstruiert).
     *
     * @param xml XLIFF-Dokument
     * @return Einheiten in Dokumentreihenfolge
     * @throws IOException bei XML-Fehlern oder unbekannten Inline-Code-Referenzen
     */
    public List<Unit> importXliff(String xml) throws IOException {
        Document doc = parse(xml);
        Element root = doc.getDocumentElement();
        if (!"xliff".equals(root.getLocalName()) || !NAMESPACE.equals(root.getNamespaceURI())) {
            throw new IOException("Kein XLIFF-2.x-Dokument");
        }
        List<Unit> units = new ArrayList<>();
        for (Element file : children(root, "file")) {
            String original = file.getAttribute("original");
            for (Element unit : children(file, "unit")) {
                String name = unit.hasAttribute("name") ? unit.getAttribute("name") : unit.getAttribute("id");
                List<Note> notes = new ArrayList<>();
                for (Element notesEl : children(unit, "notes")) {
                    for (Element note : children(notesEl, "note")) {
                        notes.add(new Note(note.getAttribute("category"), note.getTextContent()));
                    }
                }
                Map<String, String> data = new HashMap<>();
                for (Element od : children(unit, "originalData")) {
                    for (Element d : children(od, "data")) {
                        data.put(d.getAttribute("id"), d.getTextContent());
                    }
                }
                StringBuilder source = new StringBuilder();
                StringBuilder target = new StringBuilder();
                SegmentState state = SegmentState.INITIAL;
                for (Element segment : children(unit, "segment")) {
                    state = SegmentState.fromXml(segment.getAttribute("state"));
                    for (Element s : children(segment, "source")) {
                        appendInline(s, data, source, name);
                    }
                    for (Element t : children(segment, "target")) {
                        appendInline(t, data, target, name);
                    }
                }
                units.add(new Unit(name, original, notes, source.toString(), target.toString(), state));
            }
        }
        return units;
    }

    private static void appendInline(Element element, Map<String, String> data, StringBuilder out, String unit)
            throws IOException {
        NodeList nodes = element.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node n = nodes.item(i);
            if (n.getNodeType() == Node.TEXT_NODE || n.getNodeType() == Node.CDATA_SECTION_NODE) {
                out.append(n.getNodeValue());
            } else if (n instanceof Element e) {
                switch (e.getLocalName()) {
                    case "ph", "sc", "ec" -> out.append(resolve(data, e.getAttribute("dataRef"), unit));
                    case "pc" -> {
                        out.append(resolve(data, e.getAttribute("dataRefStart"), unit));
                        appendInline(e, data, out, unit);
                        out.append(resolve(data, e.getAttribute("dataRefEnd"), unit));
                    }
                    case "mrk" -> appendInline(e, data, out, unit);
                    default -> throw new IOException(unit + ": nicht unterstütztes Inline-Element <" + e.getLocalName()
                            + ">");
                }
            }
        }
    }

    private static String resolve(Map<String, String> data, String ref, String unit) throws IOException {
        String original = data.get(ref);
        if (original == null) {
            throw new IOException(unit + ": unbekannte Inline-Code-Referenz '" + ref + "'");
        }
        return original;
    }

    private static List<Element> children(Element parent, String localName) {
        List<Element> result = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element e && localName.equals(e.getLocalName())) {
                result.add(e);
            }
        }
        return result;
    }

    private static final int MAX_XML_CHARS = 32 * 1024 * 1024;
    private static final int MAX_XML_DEPTH = 64;

    private static Document parse(String xml) throws IOException {
        if (xml == null || xml.length() > MAX_XML_CHARS) {
            throw new IOException("XLIFF überschreitet Größenlimit");
        }
        precheckXml(xml);
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(new InputSource(new StringReader(xml)));
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("Ungültiges XLIFF: " + e.getMessage(), e);
        }
    }

    private static void precheckXml(String xml) throws IOException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        XMLStreamReader reader = null;
        try {
            reader = factory.createXMLStreamReader(new StringReader(xml));
            int depth = 0;
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.DTD) {
                    throw new IOException("DOCTYPE ist in XLIFF nicht erlaubt");
                }
                if (event == XMLStreamConstants.START_ELEMENT && ++depth > MAX_XML_DEPTH) {
                    throw new IOException("XLIFF zu tief verschachtelt");
                }
                if (event == XMLStreamConstants.END_ELEMENT && depth > 0) {
                    depth--;
                }
            }
        } catch (XMLStreamException e) {
            throw new IOException("Ungültiges XLIFF: " + e.getMessage(), e);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (XMLStreamException ignored) {
                    // Schließen nach Prüfung/Fehler ignorieren.
                }
            }
        }
    }

    // ------------------------------------------------------------------ .vjava-Rückweg

    /**
     * Erzeugt einen {@code translate <sprache> strings:}-Block aus übersetzten Einheiten (leere Ziele werden
     * übersprungen; Duplikate derselben Quelle nur einmal).
     *
     * @param units    Einheiten
     * @param language Zielsprache (Engine-Name, z. B. {@code english})
     * @return {@code .vjava}-Quelltext
     */
    public String toTranslateStringsBlock(List<Unit> units, String language) {
        StringBuilder sb = new StringBuilder();
        sb.append("translate ").append(language).append(" strings:\n");
        Set<String> seen = new HashSet<>();
        for (Unit u : units) {
            if (u.target().isEmpty() || !seen.add(u.source())) {
                continue;
            }
            sb.append("    old \"").append(escapeVjava(u.source())).append("\"\n");
            sb.append("    new \"").append(escapeVjava(u.target())).append("\"\n");
        }
        return sb.toString();
    }

    private static String escapeVjava(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
