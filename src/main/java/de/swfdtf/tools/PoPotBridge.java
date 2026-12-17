package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * GNU-Gettext-PO/POT-Brücke mit {@code msgctxt}, {@code msgid_plural} und {@code msgstr[n]} ({@code #2645}).
 *
 * <p>Schreibt und liest Einträge verlustfrei im PO-Format (UTF-8, Escapes {@code \\ \" \n \t \r},
 * mehrzeilige Strings als Fortsetzungszeilen). Der Header enthält die gettext-Formel für
 * {@code Plural-Forms} je Sprache. Die Indizes der {@code msgstr[n]} folgen der gettext-Formel
 * und nicht der CLDR-Kategorienreihenfolge. Unterstützt sind {@code de}, {@code en} (2 Formen),
 * {@code pl}, {@code ru} (3 Formen) und {@code ar} (6 Formen).
 */
public final class PoPotBridge {

    /** Gettext-Plural-Formel je Sprache: {@code [nplurals, Ausdruck]}. */
    private static final Map<String, String[]> PLURAL_FORMS = Map.of(
            "de", new String[] {"2", "(n != 1)"},
            "en", new String[] {"2", "(n != 1)"},
            "pl", new String[] {"3",
                "(n==1 ? 0 : n%10>=2 && n%10<=4 && (n%100<10 || n%100>=20) ? 1 : 2)"},
            "ru", new String[] {"3",
                "(n%10==1 && n%100!=11 ? 0 : n%10>=2 && n%10<=4 && (n%100<10 || n%100>=20) ? 1 : 2)"},
            "ar", new String[] {"6",
                "(n==0 ? 0 : n==1 ? 1 : n==2 ? 2 : n%100>=3 && n%100<=10 ? 3 : n%100>=11 ? 4 : 5)"});

    /**
     * Ein PO-Eintrag.
     *
     * @param msgctxt Kontext ({@code msgctxt}) oder {@code null}
     * @param msgid Quelltext
     * @param msgidPlural Pluralquelltext oder {@code null} für Einzelformen
     * @param msgstr Übersetzungen: eine Form oder {@code nplurals} Formen bei Plural
     * @param translatorComment Übersetzerkommentar ({@code # }-Zeilen, {@code \n} getrennt) oder {@code ""}
     */
    public record PoEntry(
            String msgctxt,
            String msgid,
            String msgidPlural,
            List<String> msgstr,
            String translatorComment) {

        /**
         * Prüft Pflichtfelder und kopiert die Übersetzungsliste.
         *
         * @param msgctxt Kontext oder {@code null}
         * @param msgid Quelltext
         * @param msgidPlural Pluralquelltext oder {@code null}
         * @param msgstr Übersetzungen
         * @param translatorComment Kommentar
         * @throws NullPointerException wenn {@code msgid}, {@code msgstr} oder {@code translatorComment}
         *     {@code null} ist
         * @throws IllegalArgumentException wenn {@code msgstr} leer ist
         */
        public PoEntry {
            Objects.requireNonNull(msgid, "msgid");
            Objects.requireNonNull(translatorComment, "translatorComment");
            msgstr = List.copyOf(Objects.requireNonNull(msgstr, "msgstr"));
            if (msgstr.isEmpty()) {
                throw new IllegalArgumentException("msgstr darf nicht leer sein");
            }
        }
    }

    /**
     * Erstellt eine {@code PoPotBridge}; die Klasse besitzt nur statische Methoden.
     */
    public PoPotBridge() {
    }

    /**
     * Liefert die Anzahl der Pluralformen ({@code nplurals}) einer Sprache.
     *
     * @param language Sprachkürzel (z. B. {@code de})
     * @return Anzahl der Pluralformen
     * @throws IllegalArgumentException wenn die Sprache nicht unterstützt wird
     */
    public static int pluralFormCount(String language) {
        return Integer.parseInt(formulaFor(language)[0]);
    }

    /**
     * Liefert die {@code Plural-Forms}-Kopfzeile einer Sprache.
     *
     * @param language Sprachkürzel
     * @return z. B. {@code nplurals=2; plural=(n != 1);}
     * @throws IllegalArgumentException wenn die Sprache nicht unterstützt wird
     */
    public static String pluralFormsHeader(String language) {
        String[] formula = formulaFor(language);
        return "nplurals=" + formula[0] + "; plural=" + formula[1] + ";";
    }

    /**
     * Schreibt eine PO-Datei (oder POT-Vorlage, wenn {@code language} {@code null} ist).
     *
     * @param entries Einträge in Ausgabereihenfolge
     * @param language Sprachkürzel oder {@code null} für POT
     * @return PO-Text mit UTF-8-Header
     * @throws NullPointerException wenn {@code entries} {@code null} ist
     * @throws IllegalArgumentException wenn ein Pluraleintrag nicht {@code nplurals} Formen hat
     */
    public static String write(List<PoEntry> entries, String language) {
        Objects.requireNonNull(entries, "entries");
        StringBuilder out = new StringBuilder();
        out.append("msgid \"\"\nmsgstr \"\"\n");
        appendHeaderLine(out, "Project-Id-Version: KAGAYAKI");
        appendHeaderLine(out, "PO-Revision-Date: 2026-12-17 00:00+0000");
        appendHeaderLine(out, "Last-Translator: KAGAYAKI");
        appendHeaderLine(out, "Language-Team: KAGAYAKI");
        if (language != null) {
            appendHeaderLine(out, "Language: " + language);
        }
        appendHeaderLine(out, "MIME-Version: 1.0");
        appendHeaderLine(out, "Content-Type: text/plain; charset=UTF-8");
        appendHeaderLine(out, "Content-Transfer-Encoding: 8bit");
        appendHeaderLine(out, "Plural-Forms: " + (language == null
                ? "nplurals=INTEGER; plural=EXPRESSION;" : pluralFormsHeader(language)));
        for (PoEntry entry : entries) {
            out.append('\n');
            appendComment(out, entry.translatorComment());
            if (entry.msgctxt() != null) {
                appendField(out, "msgctxt", entry.msgctxt());
            }
            appendField(out, "msgid", entry.msgid());
            if (entry.msgidPlural() == null) {
                if (entry.msgstr().size() != 1) {
                    throw new IllegalArgumentException("Einzelform braucht genau einen msgstr: " + entry.msgid());
                }
                appendField(out, "msgstr", entry.msgstr().get(0));
            } else {
                appendField(out, "msgid_plural", entry.msgidPlural());
                if (language != null && entry.msgstr().size() != pluralFormCount(language)) {
                    throw new IllegalArgumentException("Plural braucht " + pluralFormCount(language)
                            + " msgstr-Formen: " + entry.msgid());
                }
                for (int i = 0; i < entry.msgstr().size(); i++) {
                    appendField(out, "msgstr[" + i + "]", entry.msgstr().get(i));
                }
            }
        }
        return out.toString();
    }

    /**
     * Liest PO-Text in Einträge. Der Header-Eintrag ({@code msgid ""} ohne {@code msgctxt}) wird übersprungen.
     *
     * @param poText PO-Text
     * @return Einträge in Dateireihenfolge
     * @throws NullPointerException wenn {@code poText} {@code null} ist
     * @throws IllegalArgumentException bei Syntaxfehlern mit 1-basierter Zeilennummer
     */
    public static List<PoEntry> parse(String poText) {
        Objects.requireNonNull(poText, "poText");
        List<PoEntry> entries = new ArrayList<>();
        ParseState state = new ParseState();
        String[] lines = poText.replace("\r\n", "\n").split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            int lineNo = i + 1;
            if (line.isEmpty()) {
                state.flush(entries);
            } else if (line.startsWith("#")) {
                if (state.msgid != null) {
                    state.flush(entries);
                }
                if (line.startsWith("#,") || line.startsWith("#.") || line.startsWith("#|")
                        || line.startsWith("#~")) {
                    continue;
                }
                state.comment.append(line.length() > 1 ? line.substring(line.startsWith("# ") ? 2 : 1) : "")
                        .append('\n');
            } else if (line.startsWith("\"")) {
                if (state.lastField == null) {
                    throw new IllegalArgumentException("Zeile " + lineNo + ": Fortsetzung ohne Feld");
                }
                state.current.append(unquote(line, lineNo));
            } else {
                state.startField(line, lineNo);
            }
        }
        state.flush(entries);
        return entries;
    }

    private static String[] formulaFor(String language) {
        Objects.requireNonNull(language, "language");
        String[] formula = PLURAL_FORMS.get(language);
        if (formula == null) {
            throw new IllegalArgumentException("Sprache ohne Plural-Formel: " + language);
        }
        return formula;
    }

    private static void appendHeaderLine(StringBuilder out, String headerLine) {
        out.append('"').append(escape(headerLine + "\n")).append("\"\n");
    }

    private static void appendComment(StringBuilder out, String comment) {
        if (comment.isEmpty()) {
            return;
        }
        for (String line : comment.split("\n", -1)) {
            out.append("# ").append(line).append('\n');
        }
    }

    private static void appendField(StringBuilder out, String keyword, String value) {
        if (value.indexOf('\n') < 0 || value.indexOf('\n') == value.length() - 1) {
            out.append(keyword).append(" \"").append(escape(value)).append("\"\n");
            return;
        }
        out.append(keyword).append(" \"\"\n");
        int start = 0;
        while (start < value.length()) {
            int nl = value.indexOf('\n', start);
            int end = nl < 0 ? value.length() : nl + 1;
            out.append('"').append(escape(value.substring(start, end))).append("\"\n");
            start = end;
        }
    }

    /**
     * Escaped einen Wert für PO-Strings.
     *
     * @param value Rohtext
     * @return escapte Zeichenkette ohne umschließende Anführungszeichen
     */
    static String escape(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\' -> out.append("\\\\");
                case '"' -> out.append("\\\"");
                case '\n' -> out.append("\\n");
                case '\t' -> out.append("\\t");
                case '\r' -> out.append("\\r");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    private static String unquote(String line, int lineNo) {
        if (line.length() < 2 || line.charAt(0) != '"' || line.charAt(line.length() - 1) != '"') {
            throw new IllegalArgumentException("Zeile " + lineNo + ": ungültige Stringzeile");
        }
        String body = line.substring(1, line.length() - 1);
        StringBuilder out = new StringBuilder(body.length());
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (c != '\\') {
                if (c == '"') {
                    throw new IllegalArgumentException("Zeile " + lineNo + ": unescaptes Anführungszeichen");
                }
                out.append(c);
                continue;
            }
            if (++i >= body.length()) {
                throw new IllegalArgumentException("Zeile " + lineNo + ": Escape am Zeilenende");
            }
            switch (body.charAt(i)) {
                case '\\' -> out.append('\\');
                case '"' -> out.append('"');
                case 'n' -> out.append('\n');
                case 't' -> out.append('\t');
                case 'r' -> out.append('\r');
                default -> throw new IllegalArgumentException("Zeile " + lineNo + ": unbekannter Escape");
            }
        }
        return out.toString();
    }

    /** Parser-Zustand für einen laufenden Eintrag. */
    private static final class ParseState {
        private final StringBuilder comment = new StringBuilder();
        private String msgctxt;
        private String msgid;
        private String msgidPlural;
        private final List<String> msgstr = new ArrayList<>();
        private StringBuilder current;
        private String lastField;
        private int lastFieldLine;
        private boolean seenMsgid;

        void startField(String line, int lineNo) {
            commitCurrent();
            int space = line.indexOf(' ');
            if (space < 0) {
                throw new IllegalArgumentException("Zeile " + lineNo + ": Feld ohne Wert");
            }
            String key = line.substring(0, space);
            String value = line.substring(space + 1).strip();
            if (!value.startsWith("\"")) {
                throw new IllegalArgumentException("Zeile " + lineNo + ": Wert muss in Anführungszeichen stehen");
            }
            lastField = key;
            lastFieldLine = lineNo;
            current = new StringBuilder(unquote(value, lineNo));
            if ("msgid".equals(key)) {
                seenMsgid = true;
            }
        }

        private void commitCurrent() {
            if (current == null) {
                return;
            }
            String text = current.toString();
            switch (lastField) {
                case "msgctxt" -> msgctxt = text;
                case "msgid" -> msgid = text;
                case "msgid_plural" -> msgidPlural = text;
                case "msgstr" -> msgstr.add(text);
                default -> {
                    if (lastField.startsWith("msgstr[")) {
                        msgstr.add(text);
                    } else {
                        throw new IllegalArgumentException("Zeile " + lastFieldLine + ": unbekanntes Feld "
                                + lastField);
                    }
                }
            }
            current = null;
        }

        void flush(List<PoEntry> entries) {
            commitCurrent();
            if (msgid == null) {
                resetEntry();
                return;
            }
            boolean header = "".equals(msgid) && msgctxt == null;
            if (!header) {
                String comment = this.comment.toString();
                if (comment.endsWith("\n")) {
                    comment = comment.substring(0, comment.length() - 1);
                }
                entries.add(new PoEntry(msgctxt, msgid, msgidPlural, List.copyOf(msgstr), comment));
            }
            resetEntry();
        }

        private void resetEntry() {
            comment.setLength(0);
            msgctxt = null;
            msgid = null;
            msgidPlural = null;
            msgstr.clear();
            current = null;
            lastField = null;
            seenMsgid = false;
        }
    }
}
