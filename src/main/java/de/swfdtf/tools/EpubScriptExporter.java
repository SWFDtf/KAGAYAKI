package de.swfdtf.tools;

import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Skriptbuch als EPUB3 zum Korrekturlesen auf E-Readern ({@code #2771}): je Label ein Kapitel mit
 * Sprechernamen und Ruby; japanische Ausgaben stehen senkrecht.
 */
public final class EpubScriptExporter {

    private static final String XHTML_HEAD = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<!DOCTYPE html>\n"
            + "<html xmlns=\"http://www.w3.org/1999/xhtml\" xmlns:epub=\"http://www.idpf.org/2007/ops\" "
            + "xml:lang=\"%1$s\" lang=\"%1$s\">\n<head><meta charset=\"UTF-8\"/><title>%2$s</title>"
            + "<link rel=\"stylesheet\" type=\"text/css\" href=\"style.css\"/></head>\n<body>\n";

    private EpubScriptExporter() {
    }

    /**
     * Schreibt das Buch.
     *
     * @param project     Projekt
     * @param translation Name des {@code translate}-Blocks oder {@code null} für die Originalsprache
     * @param languageTag Sprache des Buchs, z. B. {@code de} oder {@code ja}
     * @param title       Buchtitel
     * @param target      Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public static void export(VJavaAst.ProjectAst project, String translation, String languageTag, String title,
            Path target) throws IOException {
        Objects.requireNonNull(project, "project");
        Map<String, String> translated = new LinkedHashMap<>();
        project.translations().stream().filter(b -> b.language().equals(translation))
                .forEach(b -> b.entries().forEach(e -> {
                    if (e.translatedText() != null) {
                        translated.put(e.originalText(), e.translatedText());
                    }
                }));
        boolean vertical = languageTag.startsWith("ja");
        List<String> chapters = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (VJavaAst.LabelNode label : project.labels().values()) {
            StringBuilder body = new StringBuilder();
            SayStatements.walk(label.statements(), statement -> {
                if (statement instanceof VJavaAst.SayStatement say) {
                    body.append(paragraph(project, say, translated));
                }
            });
            if (body.length() > 0) {
                names.add(label.name());
                chapters.add(XHTML_HEAD.formatted(languageTag, escape(label.name())) + "<h1>"
                        + escape(label.name()) + "</h1>\n" + body + "</body></html>\n");
            }
        }
        if (chapters.isEmpty()) {
            throw new IllegalArgumentException("Keine Dialogzeilen im Projekt");
        }
        try (OutputStream out = Files.newOutputStream(target); ZipOutputStream zip = new ZipOutputStream(out)) {
            mimetype(zip);
            entry(zip, "META-INF/container.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                    + "<container version=\"1.0\" xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\">\n"
                    + "<rootfiles><rootfile full-path=\"OEBPS/content.opf\" "
                    + "media-type=\"application/oebps-package+xml\"/></rootfiles></container>\n");
            entry(zip, "OEBPS/content.opf", packageDocument(languageTag, title, chapters.size(), vertical));
            entry(zip, "OEBPS/nav.xhtml", navigation(languageTag, title, names));
            entry(zip, "OEBPS/style.css", (vertical
                    ? "html{writing-mode:vertical-rl;-epub-writing-mode:vertical-rl;}\n" : "")
                    + ".speaker{font-weight:bold;margin-right:0.5em;}\np{line-height:1.8;}\n");
            for (int i = 0; i < chapters.size(); i++) {
                entry(zip, "OEBPS/chapter" + (i + 1) + ".xhtml", chapters.get(i));
            }
        }
    }

    private static String paragraph(VJavaAst.ProjectAst project, VJavaAst.SayStatement say,
            Map<String, String> translated) {
        StringBuilder p = new StringBuilder("<p>");
        String id = say.speakerId();
        if (id != null && !id.isBlank()) {
            VJavaAst.CharacterDef character = project.characters().get(id);
            String name = character != null ? character.displayName() : id;
            p.append("<span class=\"speaker\">").append(escape(translated.getOrDefault(name, name)))
                    .append("</span> ");
        }
        for (TextTagParser.TextSpan span : TextTagParser.parse(translated.getOrDefault(say.text(), say.text()))
                .spans()) {
            if (span.inlineImagePath() != null) {
                continue;
            }
            String reading = span.rubyReading();
            if (reading == null || reading.startsWith(TextTagParser.KUNTEN_MARK)) {
                p.append(escape(span.text()));
            } else {
                int bar = reading.indexOf('|');
                p.append("<ruby>").append(escape(span.text())).append("<rt>")
                        .append(escape(bar < 0 ? reading : reading.substring(0, bar))).append("</rt></ruby>");
            }
        }
        return p.append("</p>\n").toString();
    }

    private static String packageDocument(String language, String title, int chapters, boolean vertical) {
        StringBuilder items = new StringBuilder();
        StringBuilder spine = new StringBuilder();
        for (int i = 1; i <= chapters; i++) {
            items.append("<item id=\"c").append(i).append("\" href=\"chapter").append(i)
                    .append(".xhtml\" media-type=\"application/xhtml+xml\"/>\n");
            spine.append("<itemref idref=\"c").append(i).append("\"/>\n");
        }
        String id = UUID.nameUUIDFromBytes((title + '\n' + language).getBytes(StandardCharsets.UTF_8)).toString();
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<package xmlns=\"http://www.idpf.org/2007/opf\" version=\"3.0\" unique-identifier=\"id\">\n"
                + "<metadata xmlns:dc=\"http://purl.org/dc/elements/1.1/\">\n"
                + "<dc:identifier id=\"id\">urn:uuid:" + id + "</dc:identifier>\n"
                + "<dc:title>" + escape(title) + "</dc:title>\n<dc:language>" + language + "</dc:language>\n"
                + "<meta property=\"dcterms:modified\">" + Instant.now().truncatedTo(ChronoUnit.SECONDS)
                + "</meta>\n</metadata>\n<manifest>\n"
                + "<item id=\"nav\" href=\"nav.xhtml\" media-type=\"application/xhtml+xml\" properties=\"nav\"/>\n"
                + "<item id=\"css\" href=\"style.css\" media-type=\"text/css\"/>\n" + items
                + "</manifest>\n<spine" + (vertical ? " page-progression-direction=\"rtl\"" : "") + ">\n" + spine
                + "</spine>\n</package>\n";
    }

    private static String navigation(String language, String title, List<String> names) {
        StringBuilder list = new StringBuilder(XHTML_HEAD.formatted(language, escape(title)))
                .append("<nav epub:type=\"toc\"><h1>").append(escape(title)).append("</h1><ol>\n");
        for (int i = 0; i < names.size(); i++) {
            list.append("<li><a href=\"chapter").append(i + 1).append(".xhtml\">").append(escape(names.get(i)))
                    .append("</a></li>\n");
        }
        return list.append("</ol></nav>\n</body></html>\n").toString();
    }

    /** Muss als erster Eintrag und unkomprimiert im Archiv stehen. */
    private static void mimetype(ZipOutputStream zip) throws IOException {
        byte[] bytes = "application/epub+zip".getBytes(StandardCharsets.US_ASCII);
        ZipEntry entry = new ZipEntry("mimetype");
        entry.setMethod(ZipEntry.STORED);
        entry.setSize(bytes.length);
        CRC32 crc = new CRC32();
        crc.update(bytes);
        entry.setCrc(crc.getValue());
        zip.putNextEntry(entry);
        zip.write(bytes);
        zip.closeEntry();
    }

    private static void entry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String escape(String text) {
        return ScriptMetricsReport.escape(text);
    }
}
