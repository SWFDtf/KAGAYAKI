package de.swfdtf.tools;

import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.XMLReader;
import org.xml.sax.ext.DefaultHandler2;

import java.io.BufferedInputStream;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javax.xml.XMLConstants;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Translation Memory im TMX-1.4b-Format: verlustfreies Laden und Speichern von Translation Units samt
 * Sprachcodes, Zeitstempeln, Kontext-Properties, Notizen und Inline-Codes ({@code #2638}).
 *
 * <p>Der Import liest streamend (StAX) ohne DTD- und Entity-Auflösung und prüft die tragende Struktur; die volle
 * Prüfung gegen die mitgelieferte {@code tmx14.dtd} leistet {@link #validate(Path)}. Nicht thread-sicher.</p>
 */
public final class TmxMemoryStore {

    /** Obergrenze der Dateigröße beim Laden. */
    public static final long MAX_BYTES = 256L * 1024 * 1024;
    private static final int MAX_DEPTH = 32;
    private static final DateTimeFormatter TMX_DATE =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    /** Inhalt eines Segments oder Metadaten-Elements: Text oder verschachteltes Element. */
    public sealed interface Part permits Text, Element {
    }

    /**
     * Reiner Text.
     *
     * @param value Text
     */
    public record Text(String value) implements Part {
    }

    /**
     * Element (Inline-Code wie {@code bpt}/{@code ph} oder Metadatum wie {@code prop}/{@code note}).
     *
     * @param name       Elementname
     * @param attributes Attribute in Dateireihenfolge
     * @param content    Kinder
     */
    public record Element(String name, Map<String, String> attributes, List<Part> content) implements Part {

        /**
         * Liefert den gesamten Textinhalt.
         *
         * @return Text aller Nachfahren
         */
        public String text() {
            return plain(content);
        }
    }

    /**
     * Sprachvariante ({@code tuv}).
     *
     * @param attributes Attribute inklusive {@code xml:lang}
     * @param metadata   {@code prop}/{@code note}-Elemente
     * @param segment    Inhalt von {@code seg}
     */
    public record Variant(Map<String, String> attributes, List<Element> metadata, List<Part> segment) {

        /**
         * Liefert den Sprachcode.
         *
         * @return Wert von {@code xml:lang}
         */
        public String language() {
            return attributes.get("xml:lang");
        }

        /**
         * Liefert den Segmenttext ohne Markup.
         *
         * @return Text
         */
        public String text() {
            return plain(segment);
        }
    }

    /**
     * Translation Unit ({@code tu}).
     *
     * @param attributes Attribute (z. B. {@code tuid}, {@code creationdate}, {@code segtype}, {@code usagecount})
     * @param metadata   {@code prop}/{@code note}-Elemente, z. B. Kontext-Properties
     * @param variants   Sprachvarianten
     */
    public record Unit(Map<String, String> attributes, List<Element> metadata, List<Variant> variants) {

        /**
         * Erzeugt eine einfache Unit.
         *
         * @param tuid       Kennung
         * @param created    Erstellungszeit
         * @param properties Kontext-Properties (Typ → Wert)
         * @param texts      Segmenttexte je Sprachcode
         * @return Unit
         */
        public static Unit of(String tuid, Instant created, Map<String, String> properties,
                Map<String, String> texts) {
            Map<String, String> attributes = new LinkedHashMap<>();
            attributes.put("tuid", tuid);
            attributes.put("creationdate", TMX_DATE.format(created));
            List<Element> metadata = new ArrayList<>();
            properties.forEach((type, value) -> metadata.add(
                    new Element("prop", Map.of("type", type), List.of(new Text(value)))));
            List<Variant> variants = new ArrayList<>();
            texts.forEach((language, text) -> variants.add(
                    new Variant(Map.of("xml:lang", language), List.of(), List.of(new Text(text)))));
            return new Unit(attributes, metadata, variants);
        }

        /**
         * Liefert die Erstellungszeit.
         *
         * @return Zeitpunkt, leer ohne oder mit unlesbarem {@code creationdate}
         */
        public Optional<Instant> created() {
            String value = attributes.get("creationdate");
            if (value == null) {
                return Optional.empty();
            }
            try {
                return Optional.of(Instant.from(TMX_DATE.parse(value)));
            } catch (DateTimeParseException e) {
                return Optional.empty();
            }
        }

        /**
         * Liefert den Wert einer Kontext-Property.
         *
         * @param type Property-Typ
         * @return Wert
         */
        public Optional<String> property(String type) {
            return metadata.stream()
                    .filter(e -> e.name().equals("prop") && type.equals(e.attributes().get("type")))
                    .map(Element::text)
                    .findFirst();
        }

        /**
         * Liefert den Text einer Sprache.
         *
         * @param language Sprachcode (Groß-/Kleinschreibung egal)
         * @return Segmenttext
         */
        public Optional<String> text(String language) {
            return variants.stream().filter(v -> v.language().equalsIgnoreCase(language))
                    .map(Variant::text).findFirst();
        }
    }

    private final Map<String, String> header;
    private final List<Element> headerMetadata = new ArrayList<>();
    private final List<Unit> units = new ArrayList<>();

    /**
     * Erzeugt einen leeren Speicher.
     *
     * @param sourceLanguage Quellsprache ({@code srclang})
     */
    public TmxMemoryStore(String sourceLanguage) {
        header = new LinkedHashMap<>();
        header.put("creationtool", "KAGAYAKI");
        header.put("creationtoolversion", "1.0.0");
        header.put("segtype", "sentence");
        header.put("o-tmf", "KAGAYAKI");
        header.put("adminlang", "de-DE");
        header.put("srclang", Objects.requireNonNull(sourceLanguage, "sourceLanguage"));
        header.put("datatype", "plaintext");
    }

    /**
     * Fügt eine Unit hinzu.
     *
     * @param unit Unit mit mindestens einer Variante
     */
    public void add(Unit unit) {
        if (unit.variants().isEmpty() || unit.variants().stream().anyMatch(v -> v.language() == null)) {
            throw new IllegalArgumentException("Unit braucht Varianten mit xml:lang");
        }
        units.add(unit);
    }

    /**
     * Liefert alle Units.
     *
     * @return unveränderliche Sicht
     */
    public List<Unit> units() {
        return Collections.unmodifiableList(units);
    }

    /**
     * Liefert die Header-Attribute.
     *
     * @return veränderbare Attribute
     */
    public Map<String, String> header() {
        return header;
    }

    /**
     * Lädt eine TMX-Datei.
     *
     * @param file Datei
     * @return Speicher
     * @throws IOException bei Lesefehlern, Überschreitung der Grenzen oder ungültiger Struktur
     */
    public static TmxMemoryStore load(Path file) throws IOException {
        if (Files.size(file) > MAX_BYTES) {
            throw new IOException("TMX-Datei größer als " + MAX_BYTES + " Bytes");
        }
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        try (InputStream in = new BufferedInputStream(Files.newInputStream(file), 1 << 16)) {
            XMLStreamReader reader = factory.createXMLStreamReader(in);
            try {
                return read(reader);
            } finally {
                reader.close();
            }
        } catch (XMLStreamException e) {
            throw new IOException("Ungültiges TMX: " + e.getMessage(), e);
        }
    }

    private static TmxMemoryStore read(XMLStreamReader reader) throws XMLStreamException, IOException {
        nextStart(reader, "tmx");
        if (reader.getAttributeValue(null, "version") == null) {
            throw new IOException("tmx ohne version");
        }
        nextStart(reader, "header");
        Element head = element(reader, 0);
        String sourceLanguage = head.attributes().get("srclang");
        if (sourceLanguage == null) {
            throw new IOException("header ohne srclang");
        }
        TmxMemoryStore store = new TmxMemoryStore(sourceLanguage);
        store.header.clear();
        store.header.putAll(head.attributes());
        head.content().forEach(p -> {
            if (p instanceof Element e) {
                store.headerMetadata.add(e);
            }
        });
        nextStart(reader, "body");
        while (reader.nextTag() == XMLStreamConstants.START_ELEMENT) {
            if (!reader.getLocalName().equals("tu")) {
                throw new IOException("Unerwartetes Element in body: " + reader.getLocalName());
            }
            store.units.add(unit(reader));
        }
        while (reader.hasNext()) {
            reader.next();
        }
        return store;
    }

    private static Unit unit(XMLStreamReader reader) throws XMLStreamException, IOException {
        Map<String, String> attributes = attributes(reader);
        List<Element> metadata = new ArrayList<>(2);
        List<Variant> variants = new ArrayList<>(2);
        while (reader.nextTag() == XMLStreamConstants.START_ELEMENT) {
            if (!reader.getLocalName().equals("tuv")) {
                metadata.add(element(reader, 0));
                continue;
            }
            Map<String, String> variantAttributes = attributes(reader);
            List<Element> variantMetadata = new ArrayList<>(0);
            List<Part> segment = null;
            while (reader.nextTag() == XMLStreamConstants.START_ELEMENT) {
                boolean isSegment = reader.getLocalName().equals("seg");
                Element child = element(reader, 0);
                if (isSegment) {
                    segment = child.content();
                } else {
                    variantMetadata.add(child);
                }
            }
            if (segment == null || !variantAttributes.containsKey("xml:lang")) {
                throw new IOException("tuv ohne seg oder xml:lang");
            }
            variants.add(new Variant(variantAttributes, variantMetadata, segment));
        }
        if (variants.isEmpty()) {
            throw new IOException("tu ohne tuv");
        }
        return new Unit(attributes, metadata, variants);
    }

    private static void nextStart(XMLStreamReader reader, String name) throws XMLStreamException, IOException {
        while (reader.hasNext()) {
            if (reader.next() == XMLStreamConstants.START_ELEMENT) {
                if (!reader.getLocalName().equals(name)) {
                    throw new IOException("Erwartet <" + name + ">, gefunden <" + reader.getLocalName() + ">");
                }
                return;
            }
        }
        throw new IOException("Element <" + name + "> fehlt");
    }

    private static Map<String, String> attributes(XMLStreamReader reader) {
        int count = reader.getAttributeCount();
        Map<String, String> out = new LinkedHashMap<>(4);
        for (int i = 0; i < count; i++) {
            String prefix = reader.getAttributePrefix(i);
            String local = reader.getAttributeLocalName(i);
            out.put(prefix == null || prefix.isEmpty() ? local : prefix + ":" + local, reader.getAttributeValue(i));
        }
        return out;
    }

    private static Element element(XMLStreamReader reader, int depth) throws XMLStreamException, IOException {
        if (depth > MAX_DEPTH) {
            throw new IOException("TMX zu tief verschachtelt");
        }
        String name = reader.getLocalName();
        Map<String, String> attributes = attributes(reader);
        List<Part> content = new ArrayList<>(1);
        StringBuilder text = new StringBuilder();
        while (true) {
            int event = reader.next();
            if (event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.CDATA
                    || event == XMLStreamConstants.SPACE) {
                text.append(reader.getTextCharacters(), reader.getTextStart(), reader.getTextLength());
            } else if (event == XMLStreamConstants.START_ELEMENT) {
                flush(content, text);
                content.add(element(reader, depth + 1));
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                flush(content, text);
                return new Element(name, attributes, content);
            } else if (event == XMLStreamConstants.END_DOCUMENT) {
                throw new IOException("TMX abgeschnitten");
            }
        }
    }

    private static void flush(List<Part> content, StringBuilder text) {
        if (text.length() > 0) {
            content.add(new Text(text.toString()));
            text.setLength(0);
        }
    }

    /**
     * Speichert als UTF-8-TMX 1.4b mit DOCTYPE.
     *
     * @param file Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public void save(Path file) throws IOException {
        try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            out.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            out.write("<!DOCTYPE tmx SYSTEM \"tmx14.dtd\">\n<tmx version=\"1.4\">\n<header");
            writeAttributes(out, header);
            out.write('>');
            for (Element e : headerMetadata) {
                write(out, e);
            }
            out.write("</header>\n<body>\n");
            for (Unit unit : units) {
                out.write("<tu");
                writeAttributes(out, unit.attributes());
                out.write('>');
                for (Element e : unit.metadata()) {
                    write(out, e);
                }
                for (Variant variant : unit.variants()) {
                    out.write("<tuv");
                    writeAttributes(out, variant.attributes());
                    out.write('>');
                    for (Element e : variant.metadata()) {
                        write(out, e);
                    }
                    out.write("<seg>");
                    for (Part part : variant.segment()) {
                        write(out, part);
                    }
                    out.write("</seg></tuv>");
                }
                out.write("</tu>\n");
            }
            out.write("</body>\n</tmx>\n");
        }
    }

    private static void write(Writer out, Part part) throws IOException {
        if (part instanceof Text text) {
            escape(out, text.value(), false);
            return;
        }
        Element e = (Element) part;
        out.write('<');
        out.write(e.name());
        writeAttributes(out, e.attributes());
        out.write('>');
        for (Part child : e.content()) {
            write(out, child);
        }
        out.write("</");
        out.write(e.name());
        out.write('>');
    }

    private static void writeAttributes(Writer out, Map<String, String> attributes) throws IOException {
        for (Map.Entry<String, String> e : attributes.entrySet()) {
            out.write(' ');
            out.write(e.getKey());
            out.write("=\"");
            escape(out, e.getValue(), true);
            out.write('"');
        }
    }

    private static void escape(Writer out, String value, boolean attribute) throws IOException {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '&' -> out.write("&amp;");
                case '<' -> out.write("&lt;");
                case '>' -> out.write("&gt;");
                case '"' -> out.write("&quot;");
                case '\r' -> out.write("&#13;");
                case '\n', '\t' -> out.write(attribute ? "&#" + (int) c + ";" : String.valueOf(c));
                default -> {
                    if (c < 0x20 || c == 0xFFFE || c == 0xFFFF) {
                        throw new IOException("In XML nicht darstellbares Zeichen U+" + Integer.toHexString(c));
                    }
                    out.write(c);
                }
            }
        }
    }

    private static String plain(List<Part> parts) {
        if (parts.size() == 1 && parts.get(0) instanceof Text text) {
            return text.value();
        }
        StringBuilder sb = new StringBuilder();
        for (Part part : parts) {
            sb.append(part instanceof Text text ? text.value() : ((Element) part).text());
        }
        return sb.toString();
    }

    /**
     * Prüft eine Datei validierend gegen die mitgelieferte TMX-1.4b-DTD. Fremde externe Entities und eigene
     * Deklarationen im internen DTD-Teil werden abgelehnt.
     *
     * @param file TMX-Datei
     * @return Fehlermeldungen; leer, wenn die Datei gültig ist
     * @throws IOException bei Lesefehlern
     */
    public static List<String> validate(Path file) throws IOException {
        if (Files.size(file) > MAX_BYTES) {
            throw new IOException("TMX-Datei größer als " + MAX_BYTES + " Bytes");
        }
        byte[] dtd;
        try (InputStream in = TmxMemoryStore.class.getResourceAsStream("tmx14.dtd")) {
            if (in == null) {
                throw new IOException("tmx14.dtd fehlt im Klassenpfad");
            }
            dtd = in.readAllBytes();
        }
        List<String> errors = new ArrayList<>();
        DtdHandler handler = new DtdHandler(dtd, errors);
        try (InputStream in = new BufferedInputStream(Files.newInputStream(file), 1 << 16)) {
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setValidating(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            XMLReader reader = factory.newSAXParser().getXMLReader();
            reader.setContentHandler(handler);
            reader.setErrorHandler(handler);
            reader.setEntityResolver(handler);
            reader.setProperty("http://xml.org/sax/properties/lexical-handler", handler);
            reader.setProperty("http://xml.org/sax/properties/declaration-handler", handler);
            reader.parse(new InputSource(in));
        } catch (ParserConfigurationException | SAXException e) {
            errors.add(String.valueOf(e.getMessage()));
        }
        if (!handler.sawDtd) {
            errors.add("Kein DOCTYPE tmx SYSTEM \"tmx14.dtd\"");
        }
        return errors;
    }

    /** Liefert die eigene DTD aus und sammelt alle Gültigkeitsfehler. */
    private static final class DtdHandler extends DefaultHandler2 {
        private static final int MAX_ERRORS = 100;
        private final byte[] dtd;
        private final List<String> errors;
        private boolean inExternalSubset;
        private boolean sawDtd;
        private int depth;

        DtdHandler(byte[] dtd, List<String> errors) {
            this.dtd = dtd;
            this.errors = errors;
        }

        @Override
        public void startElement(String uri, String localName, String qName, Attributes attributes)
                throws SAXException {
            if (++depth > MAX_DEPTH) {
                throw new SAXException("TMX zu tief verschachtelt");
            }
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            if (depth > 0) {
                depth--;
            }
        }

        @Override
        public InputSource resolveEntity(String name, String publicId, String baseUri, String systemId)
                throws SAXException {
            if (systemId == null || !systemId.equals("tmx14.dtd") && !systemId.endsWith("/tmx14.dtd")) {
                throw new SAXException("Externe Entity abgelehnt: " + systemId);
            }
            sawDtd = true;
            return new InputSource(new java.io.ByteArrayInputStream(dtd));
        }

        @Override
        public void startEntity(String name) {
            if (name.equals("[dtd]")) {
                inExternalSubset = true;
            }
        }

        @Override
        public void endEntity(String name) {
            if (name.equals("[dtd]")) {
                inExternalSubset = false;
            }
        }

        @Override
        public void internalEntityDecl(String name, String value) throws SAXException {
            rejectOwnDeclaration();
        }

        @Override
        public void elementDecl(String name, String model) throws SAXException {
            rejectOwnDeclaration();
        }

        @Override
        public void attributeDecl(String element, String name, String type, String mode, String value)
                throws SAXException {
            rejectOwnDeclaration();
        }

        private void rejectOwnDeclaration() throws SAXException {
            if (!inExternalSubset) {
                throw new SAXException("Eigene DTD-Deklarationen sind nicht erlaubt");
            }
        }

        @Override
        public void error(SAXParseException e) throws SAXException {
            errors.add("Zeile " + e.getLineNumber() + ": " + e.getMessage());
            if (errors.size() >= MAX_ERRORS) {
                throw new SAXException("Zu viele Fehler");
            }
        }

        @Override
        public void fatalError(SAXParseException e) throws SAXException {
            throw e;
        }
    }
}
