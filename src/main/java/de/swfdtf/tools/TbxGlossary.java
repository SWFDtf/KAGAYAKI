package de.swfdtf.tools;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Terminologiedatenbank im TBX-Basic-Format (ISO 30042, {@code termEntry}/{@code langSet}/{@code tig}) für den
 * {@link GlossaryVerifier} ({@code #2640}). Gelesen werden {@code term}, {@code descrip} und die
 * {@code termNote}-Typen {@code administrativeStatus}/{@code normativeAuthorization}, {@code grammaticalGender},
 * {@code grammaticalNumber} und {@code partOfSpeech}. DTD und externe Entities werden nicht aufgelöst.
 *
 * <p>Ein {@code tig} mit {@code grammaticalNumber=plural} nennt die Pluralform des unmittelbar vorangehenden
 * Singular-{@code tig} desselben {@code langSet}.</p>
 *
 * @param entries Begriffseinträge
 */
public record TbxGlossary(List<Entry> entries) {

    private static final long MAX_BYTES = 64L * 1024 * 1024;
    private static final int MAX_DEPTH = 64;

    /**
     * Eine Benennung.
     *
     * @param text         Benennung in Grundform
     * @param plural       Pluralform oder {@code null}
     * @param gender       {@code masculine}, {@code feminine}, {@code neuter} oder {@code null}
     * @param partOfSpeech Wortart oder {@code null}
     * @param forbidden    {@code true} bei Status „deprecated“, „superseded“, „notRecommended“ oder „forbidden“
     */
    public record Term(String text, String plural, String gender, String partOfSpeech, boolean forbidden) {
    }

    /**
     * Benennungen einer Sprache.
     *
     * @param language Sprachcode
     * @param terms    Benennungen
     */
    public record LangSet(String language, List<Term> terms) {
    }

    /**
     * Ein {@code termEntry}.
     *
     * @param id          Kennung oder leerer Text
     * @param description erster {@code descrip}-Text oder leerer Text
     * @param languages   Sprachblöcke
     */
    public record Entry(String id, String description, List<LangSet> languages) {
    }

    /**
     * Lädt eine TBX-Datei.
     *
     * @param file Datei
     * @return Glossar
     * @throws IOException bei Lesefehlern oder ungültigem XML
     */
    public static TbxGlossary load(Path file) throws IOException {
        if (Files.size(file) > MAX_BYTES) {
            throw new IOException("TBX-Datei größer als " + MAX_BYTES + " Bytes");
        }
        try (InputStream in = new BufferedInputStream(Files.newInputStream(file))) {
            return parse(in);
        }
    }

    /**
     * Liest TBX aus einem Stream.
     *
     * @param in Quelle
     * @return Glossar
     * @throws IOException bei ungültigem XML oder ohne {@code termEntry}-fähige Wurzel
     */
    public static TbxGlossary parse(InputStream in) throws IOException {
        Objects.requireNonNull(in, "in");
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        XMLStreamReader reader = null;
        try {
            reader = factory.createXMLStreamReader(in);
            List<Entry> entries = new ArrayList<>();
            boolean rootSeen = false;
            int[] depth = {0};
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.DTD) {
                    String dtdText = reader.getText();
                    if (dtdText != null && dtdText.toUpperCase(Locale.ROOT).contains("<!ENTITY")) {
                        throw new IOException("DTD-Entity-Deklaration ist in TBX nicht erlaubt");
                    }
                    continue;
                }
                if (event == XMLStreamConstants.END_ELEMENT && depth[0] > 0) {
                    depth[0]--;
                    continue;
                }
                if (event != XMLStreamConstants.START_ELEMENT) {
                    continue;
                }
                if (++depth[0] > MAX_DEPTH) {
                    throw new IOException("TBX zu tief verschachtelt");
                }
                if (!rootSeen) {
                    String root = reader.getLocalName();
                    if (!root.equals("martif") && !root.equals("tbx")) {
                        throw new IOException("Keine TBX-Datei: <" + root + ">");
                    }
                    rootSeen = true;
                } else if (reader.getLocalName().equals("termEntry")) {
                    entries.add(entry(reader, depth));
                }
            }
            return new TbxGlossary(List.copyOf(entries));
        } catch (XMLStreamException e) {
            throw new IOException("Ungültiges TBX: " + e.getMessage(), e);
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

    private static Entry entry(XMLStreamReader reader, int[] depth) throws XMLStreamException, IOException {
        String id = Objects.requireNonNullElse(reader.getAttributeValue(null, "id"), "");
        String description = "";
        List<LangSet> languages = new ArrayList<>();
        List<Term> terms = null;
        String language = null;
        TermBuilder term = null;
        while (reader.hasNext()) {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                if (++depth[0] > MAX_DEPTH) {
                    throw new IOException("TBX zu tief verschachtelt");
                }
                switch (reader.getLocalName()) {
                    case "langSet" -> {
                        language = reader.getAttributeValue("http://www.w3.org/XML/1998/namespace", "lang");
                        terms = new ArrayList<>();
                    }
                    case "tig", "ntig" -> term = new TermBuilder();
                    case "term" -> {
                        String text = reader.getElementText().strip();
                        depth[0]--;
                        if (term != null) {
                            term.text = text;
                        }
                    }
                    case "termNote" -> {
                        String type = reader.getAttributeValue(null, "type");
                        String value = reader.getElementText().strip();
                        depth[0]--;
                        if (term != null && type != null) {
                            term.note(type, value);
                        }
                    }
                    case "descrip" -> {
                        String value = reader.getElementText().strip();
                        depth[0]--;
                        if (description.isEmpty()) {
                            description = value;
                        }
                    }
                    default -> {
                        // weitere TBX-Elemente sind für die Prüfung ohne Bedeutung
                    }
                }
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                if (depth[0] > 0) {
                    depth[0]--;
                }
                String name = reader.getLocalName();
                if ((name.equals("tig") || name.equals("ntig")) && term != null && terms != null) {
                    term.addTo(terms);
                    term = null;
                } else if (name.equals("langSet") && terms != null) {
                    if (language != null) {
                        languages.add(new LangSet(language, List.copyOf(terms)));
                    }
                    terms = null;
                } else if (name.equals("termEntry")) {
                    break;
                }
            }
        }
        return new Entry(id, description, List.copyOf(languages));
    }

    private static final class TermBuilder {
        private String text;
        private String gender;
        private String number;
        private String partOfSpeech;
        private boolean forbidden;

        void note(String type, String value) {
            switch (type) {
                case "administrativeStatus", "normativeAuthorization" -> {
                    String status = value.toLowerCase(Locale.ROOT);
                    forbidden |= status.startsWith("deprecated") || status.startsWith("superseded")
                            || status.startsWith("notrecommended") || status.startsWith("forbidden");
                }
                case "grammaticalGender" -> gender = value.toLowerCase(Locale.ROOT);
                case "grammaticalNumber" -> number = value.toLowerCase(Locale.ROOT);
                case "partOfSpeech" -> partOfSpeech = value;
                default -> {
                    // nicht prüfungsrelevant
                }
            }
        }

        void addTo(List<Term> terms) {
            if (text == null || text.isEmpty()) {
                return;
            }
            if ("plural".equals(number) && !terms.isEmpty()) {
                Term singular = terms.remove(terms.size() - 1);
                terms.add(new Term(singular.text(), text, singular.gender(), singular.partOfSpeech(),
                        singular.forbidden()));
                return;
            }
            terms.add(new Term(text, null, gender, partOfSpeech, forbidden));
        }
    }
}
