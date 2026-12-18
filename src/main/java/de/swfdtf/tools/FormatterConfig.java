package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Formatter-Einstellungen für {@code .vjava}-Dateien aus {@code .vjavafmt.toml} ({@code #5240}).
 *
 * <p>Unterstützt wird eine kleine TOML-Teilmenge: Zeilen {@code schluessel = wert} mit ganzzahligen Werten,
 * Booleans ({@code true}/{@code false}) und Zeichenketten in doppelten Anführungszeichen, dazu Kommentare
 * ab {@code #} und Leerzeilen. Unbekannte Schlüssel, Tabellen und Syntaxfehler werden abgelehnt.</p>
 *
 * <p>Vererbung: {@link #resolve(Path, Path)} liest alle {@code .vjavafmt.toml} vom Dateiverzeichnis bis zur
 * Wurzel. Die nähere Datei gewinnt je Schlüssel; nicht gesetzte Schlüssel bleiben aus der übergeordneten Datei
 * bzw. aus den Standardwerten erhalten.</p>
 *
 * @param width         maximale Zeilenbreite in Zeichen ({@code 40..240})
 * @param indent        Leerzeichen je Einrückungsebene ({@code 1..8})
 * @param braceStyle    {@code same_line} oder {@code next_line} für die öffnende Klammer am Zeilenende
 * @param dialogueWrap  wenn {@code true}, werden Zeilen mit Dialogtext auch an Leerzeichen umgebrochen
 * @param maxBlankLines maximale Anzahl aufeinanderfolgender Leerzeilen ({@code 0..5})
 */
public record FormatterConfig(int width, int indent, String braceStyle, boolean dialogueWrap, int maxBlankLines) {

    /** Dateiname der Konfiguration. */
    public static final String FILE_NAME = ".vjavafmt.toml";

    /** Maximale Größe einer Konfigurationsdatei in Byte. */
    public static final int MAX_FILE_BYTES = 16 * 1024;

    /** Erlaubte Klammerstile. */
    public static final String BRACE_SAME_LINE = "same_line";

    /** Erlaubte Klammerstile. */
    public static final String BRACE_NEXT_LINE = "next_line";

    /** Standardkonfiguration. */
    public static final FormatterConfig DEFAULTS = new FormatterConfig(100, 4, BRACE_SAME_LINE, false, 2);

    /**
     * Validiert alle Werte.
     *
     * @param width         Zeilenbreite
     * @param indent        Einrückung
     * @param braceStyle    Klammerstil
     * @param dialogueWrap  Dialogumbruch
     * @param maxBlankLines Leerzeilen
     * @throws FormatterConfigException bei ungültigen Werten
     */
    public FormatterConfig {
        Objects.requireNonNull(braceStyle, "braceStyle");
        if (width < 40 || width > 240) {
            throw new FormatterConfigException("width muss zwischen 40 und 240 liegen: " + width);
        }
        if (indent < 1 || indent > 8) {
            throw new FormatterConfigException("indent muss zwischen 1 und 8 liegen: " + indent);
        }
        if (!BRACE_SAME_LINE.equals(braceStyle) && !BRACE_NEXT_LINE.equals(braceStyle)) {
            throw new FormatterConfigException("brace_style unbekannt: " + braceStyle);
        }
        if (maxBlankLines < 0 || maxBlankLines > 5) {
            throw new FormatterConfigException("max_blank_lines muss zwischen 0 und 5 liegen: " + maxBlankLines);
        }
    }

    /** Fehler bei ungültiger Formatter-Konfiguration. */
    public static final class FormatterConfigException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Beschreibung
         */
        public FormatterConfigException(String message) {
            super(message);
        }
    }

    /**
     * Parst den Inhalt einer Konfigurationsdatei auf Basis der Standardwerte.
     *
     * @param text  TOML-Teilmenge
     * @param base  Werte, die nicht gesetzt sind
     * @return neue Konfiguration
     * @throws FormatterConfigException bei Syntax- oder Wertefehlern
     */
    public static FormatterConfig parse(String text, FormatterConfig base) {
        if (text.length() > MAX_FILE_BYTES) {
            throw new FormatterConfigException("Konfiguration zu groß");
        }
        int width = base.width();
        int indent = base.indent();
        String brace = base.braceStyle();
        boolean dialogue = base.dialogueWrap();
        int blanks = base.maxBlankLines();
        int lineNo = 0;
        for (String raw : text.split("\r\n|\n|\r", -1)) {
            lineNo++;
            String line = stripComment(raw).trim();
            if (line.isEmpty()) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                throw new FormatterConfigException("Zeile " + lineNo + ": erwartet schluessel = wert");
            }
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            try {
                switch (key) {
                    case "width" -> width = intValue(value);
                    case "indent" -> indent = intValue(value);
                    case "brace_style" -> brace = stringValue(value);
                    case "dialogue_wrap" -> dialogue = boolValue(value);
                    case "max_blank_lines" -> blanks = intValue(value);
                    default -> throw new FormatterConfigException("Zeile " + lineNo + ": unbekannter Schlüssel " + key);
                }
            } catch (NumberFormatException e) {
                throw new FormatterConfigException("Zeile " + lineNo + ": Zahl erwartet für " + key);
            }
        }
        return new FormatterConfig(width, indent, brace, dialogue, blanks);
    }

    /**
     * Liefert die wirksame Konfiguration für eine Datei: alle {@code .vjavafmt.toml} vom Verzeichnis der Datei
     * bis einschließlich {@code root} werden von der Wurzel zur Datei hin angewendet.
     *
     * @param file Quelldatei
     * @param root Wurzelverzeichnis der Suche (Obergrenze)
     * @return wirksame Konfiguration
     * @throws IOException bei Lesefehlern
     */
    public static FormatterConfig resolve(Path file, Path root) throws IOException {
        Path absFile = file.toAbsolutePath().normalize();
        Path top = root.toAbsolutePath().normalize();
        List<Path> dirs = new ArrayList<>();
        Path dir = absFile.getParent();
        while (dir != null && dir.startsWith(top)) {
            dirs.add(dir);
            if (dir.equals(top)) {
                break;
            }
            dir = dir.getParent();
        }
        FormatterConfig cfg = DEFAULTS;
        for (int i = dirs.size() - 1; i >= 0; i--) {
            Path candidate = dirs.get(i).resolve(FILE_NAME);
            if (Files.isRegularFile(candidate)) {
                if (Files.size(candidate) > MAX_FILE_BYTES) {
                    throw new FormatterConfigException("Konfiguration zu groß: " + candidate);
                }
                cfg = parse(Files.readString(candidate, StandardCharsets.UTF_8), cfg);
            }
        }
        return cfg;
    }

    private static String stripComment(String line) {
        boolean inString = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inString = !inString;
            } else if (c == '#' && !inString) {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private static int intValue(String value) {
        return Integer.parseInt(value);
    }

    private static boolean boolValue(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new FormatterConfigException("Boolean erwartet: " + value);
        };
    }

    private static String stringValue(String value) {
        if (value.length() < 2 || value.charAt(0) != '"' || value.charAt(value.length() - 1) != '"') {
            throw new FormatterConfigException("Zeichenkette in Anführungszeichen erwartet: " + value);
        }
        return value.substring(1, value.length() - 1);
    }
}
