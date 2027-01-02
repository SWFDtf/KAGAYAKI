package de.swfdtf.tools;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Minimaler XLSX-Lese- und Schreibcodec ({@code #2646}) nur mit JDK-Mitteln ({@code java.util.zip} und
 * {@code javax.xml}).
 *
 * <p>Schreiben: ein Arbeitsblatt mit Inline-Strings. Spalten, die nicht bearbeitbar sein sollen, liegen im
 * Blattschutz ({@code sheetProtection}); bearbeitbare Zellen verwenden einen Stil mit {@code locked="0"}.
 * Lesen: {@code xl/worksheets/sheet1.xml} und optional {@code xl/sharedStrings.xml}. Eingaben gelten als nicht
 * vertrauenswürdig: DOCTYPE ist verboten, Eintragsnamen mit Pfad-Traversal werden abgewiesen, und es gelten
 * Grenzen für Eintragszahl und Größe (Zip-Bomben).
 */
final class XlsxSheetCodec {

    /** Maximale Anzahl Zip-Einträge in einer Eingabe. */
    static final int MAX_ENTRIES = 32;
    /** Maximale unkomprimierte Größe je Eintrag in Byte. */
    static final long MAX_ENTRY_BYTES = 8L * 1024 * 1024;
    /** Maximale Gesamtgröße aller gelesenen Einträge in Byte. */
    static final long MAX_TOTAL_BYTES = 16L * 1024 * 1024;
    /** Maximale Spaltenanzahl je Zeile (Excel-XFD-Grenze). */
    static final int MAX_COLUMNS = 16_384;
    private static final int MAX_XML_DEPTH = 64;

    private static final String NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String SHEET = "xl/worksheets/sheet1.xml";
    private static final String SHARED = "xl/sharedStrings.xml";

    private XlsxSheetCodec() {
    }

    /**
     * Ein Zelleninhalt aus einer Tabelle.
     *
     * @param value Text oder Zahl als Text
     * @param formula {@code true} für Formelzellen ({@code <f>} oder Text mit führendem {@code =})
     */
    record Cell(String value, boolean formula) {
    }

    /**
     * Eine gelesene Zeile mit Excel-Zeilennummer (1-basiert).
     *
     * @param rowNumber 1-basierte Zeilennummer des Arbeitsblatts
     * @param cells Zellen ab Spalte A; fehlende Zellen sind nicht enthalten
     */
    record Row(int rowNumber, List<Cell> cells) {
    }

    /**
     * Schreibt eine Tabelle als XLSX-Datei.
     *
     * @param table Zeilen mit Zellwerten; die erste Zeile ist die Kopfzeile
     * @param editable je Spalte, ob sie bearbeitbar ist (sonst gesperrt)
     * @return XLSX-Bytes
     * @throws IOException bei Schreibfehlern im Speicher
     */
    static byte[] write(List<List<String>> table, boolean[] editable) throws IOException {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(editable, "editable");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            put(zip, "[Content_Types].xml", CONTENT_TYPES);
            put(zip, "_rels/.rels", ROOT_RELS);
            put(zip, "xl/workbook.xml", WORKBOOK);
            put(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS);
            put(zip, "xl/styles.xml", STYLES);
            put(zip, SHEET, sheetXml(table, editable));
        }
        return bytes.toByteArray();
    }

    /**
     * Liest das erste Arbeitsblatt einer XLSX-Datei.
     *
     * @param data XLSX-Bytes
     * @return Zeilen des Blatts in Dateireihenfolge
     * @throws IOException bei ungültigem Zip, zu großer Eingabe, DOCTYPE oder fehlendem Blatt
     */
    static List<Row> read(byte[] data) throws IOException {
        Objects.requireNonNull(data, "data");
        Map<String, byte[]> entries = readEntries(data);
        byte[] sheet = entries.get(SHEET);
        if (sheet == null) {
            throw new IOException("XLSX ohne " + SHEET);
        }
        List<String> shared = sharedStrings(entries.get(SHARED));
        return sheetRows(sheet, shared);
    }

    private static Map<String, byte[]> readEntries(byte[] data) throws IOException {
        Map<String, byte[]> entries = new HashMap<>();
        long total = 0;
        int count = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(data), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (++count > MAX_ENTRIES) {
                    throw new IOException("XLSX mit zu vielen Einträgen");
                }
                String name = entry.getName();
                if (name.contains("..") || name.startsWith("/") || name.contains("\\")) {
                    throw new IOException("Unsicherer Eintragsname im XLSX: " + name);
                }
                byte[] content = readLimited(zip);
                total += content.length;
                if (total > MAX_TOTAL_BYTES) {
                    throw new IOException("XLSX zu groß (entpackt)");
                }
                entries.put(name, content);
            }
        }
        return entries;
    }

    private static byte[] readLimited(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long read = 0;
        int n;
        while ((n = in.read(buffer)) > 0) {
            read += n;
            if (read > MAX_ENTRY_BYTES) {
                throw new IOException("XLSX-Eintrag zu groß (entpackt)");
            }
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    private static List<String> sharedStrings(byte[] xml) throws IOException {
        List<String> strings = new ArrayList<>();
        if (xml == null) {
            return strings;
        }
        Document doc = parse(xml);
        NodeList items = doc.getElementsByTagNameNS(NS, "si");
        for (int i = 0; i < items.getLength(); i++) {
            strings.add(textOf((Element) items.item(i)));
        }
        return strings;
    }

    private static List<Row> sheetRows(byte[] xml, List<String> shared) throws IOException {
        Document doc = parse(xml);
        List<Row> rows = new ArrayList<>();
        NodeList rowNodes = doc.getElementsByTagNameNS(NS, "row");
        for (int i = 0; i < rowNodes.getLength(); i++) {
            Element rowEl = (Element) rowNodes.item(i);
            int rowNumber;
            try {
                rowNumber = Integer.parseInt(rowEl.getAttribute("r").isEmpty()
                        ? String.valueOf(i + 1) : rowEl.getAttribute("r"));
            } catch (NumberFormatException e) {
                throw new IOException("Ungültige Zeilennummer im XLSX: " + rowEl.getAttribute("r"), e);
            }
            List<Cell> cells = new ArrayList<>();
            NodeList cellNodes = rowEl.getElementsByTagNameNS(NS, "c");
            for (int j = 0; j < cellNodes.getLength(); j++) {
                Element c = (Element) cellNodes.item(j);
                int col = columnIndex(c.getAttribute("r"));
                if (col >= MAX_COLUMNS) {
                    throw new IOException("XLSX-Spaltenindex außerhalb des erlaubten Bereichs: "
                            + c.getAttribute("r"));
                }
                while (cells.size() < col) {
                    cells.add(new Cell("", false));
                }
                cells.add(cellOf(c, shared));
            }
            rows.add(new Row(rowNumber, cells));
        }
        return rows;
    }

    private static Cell cellOf(Element c, List<String> shared) throws IOException {
        boolean formula = c.getElementsByTagNameNS(NS, "f").getLength() > 0;
        String type = c.getAttribute("t");
        String value;
        if ("inlineStr".equals(type)) {
            value = textOf(c);
        } else if ("s".equals(type)) {
            String idx = valueOf(c);
            int index;
            try {
                index = idx.isEmpty() ? -1 : Integer.parseInt(idx);
            } catch (NumberFormatException e) {
                throw new IOException("Ungültiger Shared-String-Index im XLSX: " + idx, e);
            }
            value = index >= 0 && index < shared.size() ? shared.get(index) : "";
        } else {
            value = valueOf(c);
        }
        return new Cell(value, formula || value.startsWith("="));
    }

    private static String valueOf(Element c) {
        NodeList v = c.getElementsByTagNameNS(NS, "v");
        return v.getLength() == 0 ? "" : v.item(0).getTextContent();
    }

    private static String textOf(Element parent) {
        StringBuilder text = new StringBuilder();
        NodeList ts = parent.getElementsByTagNameNS(NS, "t");
        for (int i = 0; i < ts.getLength(); i++) {
            text.append(ts.item(i).getTextContent());
        }
        return text.toString();
    }

    /**
     * Wandelt einen Spaltenbezug wie {@code AB12} in einen 0-basierten Spaltenindex.
     *
     * @param ref Zellbezug
     * @return 0-basierter Spaltenindex; {@code 0} bei leerem Bezug
     */
    static int columnIndex(String ref) {
        int col = 0;
        for (int i = 0; i < ref.length() && Character.isLetter(ref.charAt(i)); i++) {
            col = col * 26 + (Character.toUpperCase(ref.charAt(i)) - 'A' + 1);
            if (col > MAX_COLUMNS) {
                return MAX_COLUMNS + 1;
            }
        }
        return Math.max(0, col - 1);
    }

    private static Document parse(byte[] xml) throws IOException {
        precheckXml(xml);
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setExpandEntityReferences(false);
            factory.setXIncludeAware(false);
            return factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
        } catch (Exception e) {
            throw new IOException("Ungültiges XML im XLSX: " + e.getMessage(), e);
        }
    }

    private static void precheckXml(byte[] xml) throws IOException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        XMLStreamReader reader = null;
        try {
            reader = factory.createXMLStreamReader(new ByteArrayInputStream(xml));
            int depth = 0;
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.DTD) {
                    throw new IOException("DOCTYPE ist im XLSX nicht erlaubt");
                }
                if (event == XMLStreamConstants.START_ELEMENT && ++depth > MAX_XML_DEPTH) {
                    throw new IOException("XML im XLSX zu tief verschachtelt");
                }
                if (event == XMLStreamConstants.END_ELEMENT && depth > 0) {
                    depth--;
                }
            }
        } catch (XMLStreamException e) {
            throw new IOException("Ungültiges XML im XLSX: " + e.getMessage(), e);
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

    private static void put(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String sheetXml(List<List<String>> table, boolean[] editable) {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n");
        xml.append("<worksheet xmlns=\"").append(NS).append("\"><sheetData>");
        for (int r = 0; r < table.size(); r++) {
            List<String> row = table.get(r);
            xml.append("<row r=\"").append(r + 1).append("\">");
            for (int c = 0; c < row.size(); c++) {
                int style = c < editable.length && editable[c] ? 1 : 0;
                xml.append("<c r=\"").append(columnName(c)).append(r + 1)
                        .append("\" t=\"inlineStr\" s=\"").append(style).append("\"><is><t xml:space=\"preserve\">")
                        .append(escapeXml(row.get(c))).append("</t></is></c>");
            }
            xml.append("</row>");
        }
        xml.append("</sheetData><sheetProtection sheet=\"1\" objects=\"1\" scenarios=\"1\"/></worksheet>");
        return xml.toString();
    }

    /**
     * Liefert den Spaltenbuchstaben (A, B, …, Z, AA, …) zu einem 0-basierten Index.
     *
     * @param index 0-basierter Spaltenindex
     * @return Spaltenname
     */
    static String columnName(int index) {
        StringBuilder name = new StringBuilder();
        int n = index + 1;
        while (n > 0) {
            int rem = (n - 1) % 26;
            name.insert(0, (char) ('A' + rem));
            n = (n - 1) / 26;
        }
        return name.toString();
    }

    private static String escapeXml(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&apos;");
                default -> {
                    if (c == '\t' || c == '\n' || c == '\r' || c >= 0x20) {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }

    private static final String CONTENT_TYPES = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
            + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
            + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
            + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
            + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-"
            + "officedocument.spreadsheetml.sheet.main+xml\"/>"
            + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-"
            + "officedocument.spreadsheetml.worksheet+xml\"/>"
            + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-"
            + "officedocument.spreadsheetml.styles+xml\"/>"
            + "</Types>";
    private static final String ROOT_RELS = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/"
            + "relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>";
    private static final String WORKBOOK = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
            + "<workbook xmlns=\"" + NS + "\" xmlns:r=\"" + REL_NS + "\">"
            + "<sheets><sheet name=\"Lokalisierung\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>";
    private static final String WORKBOOK_RELS = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/"
            + "relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
            + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/"
            + "relationships/styles\" Target=\"styles.xml\"/></Relationships>";
    private static final String STYLES = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
            + "<styleSheet xmlns=\"" + NS + "\">"
            + "<fonts count=\"1\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>"
            + "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill>"
            + "<fill><patternFill patternType=\"gray125\"/></fill></fills>"
            + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
            + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
            + "<cellXfs count=\"2\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
            + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyProtection=\"1\">"
            + "<protection locked=\"0\"/></xf></cellXfs></styleSheet>";
}
