package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Makro-Rekorder mit parametrisierbaren Editor-Aktionsketten und {@code .kagmacro}-Format ({@code #1332}).
 *
 * <p>Format (UTF-8): je Zeile ein Schritt, Befehl und Argumente durch Tabulatoren getrennt. In Argumenten
 * stehen {@code \\}, {@code \t} und {@code \n} für Backslash, Tabulator und Zeilenumbruch; {@code ${name}} ist
 * ein Parameter. Zeilen mit {@code #} sind Kommentare. Befehle: {@code goto <offset>}, {@code find <text>}
 * (markiert den nächsten Treffer ab Cursor, sonst Fehler), {@code insert <text>} (ersetzt die Markierung),
 * {@code delete}, {@code replaceAll <alt> <neu>}, {@code gotoStart}, {@code gotoEnd}, {@code lineStart},
 * {@code lineEnd}, {@code action <paletten-id>}.</p>
 */
public final class EditorMacro {

    private static final Pattern PARAMETER = Pattern.compile("\\$\\{(\\w+)}");

    private final List<Step> steps = new ArrayList<>();

    /** Editorzustand: Text, Cursor und Markierungsende. */
    public static final class Document {
        private final StringBuilder text;
        private int start;
        private int end;

        /**
         * Erzeugt ein Dokument.
         *
         * @param content Inhalt
         */
        public Document(String content) {
            text = new StringBuilder(Objects.requireNonNull(content, "content"));
        }

        /**
         * Liefert den Inhalt.
         *
         * @return Text
         */
        public String text() {
            return text.toString();
        }
    }

    /**
     * Ein Schritt.
     *
     * @param command Befehl
     * @param args    Argumente
     */
    public record Step(String command, List<String> args) {

        /** Kopiert die Argumente. */
        public Step {
            Objects.requireNonNull(command, "command");
            args = List.copyOf(args);
        }
    }

    /** Erzeugt ein leeres Makro. */
    public EditorMacro() {
    }

    /**
     * Liefert die Schritte (editierbar durch Speichern und Laden).
     *
     * @return unveränderliche Kopie
     */
    public List<Step> steps() {
        return List.copyOf(steps);
    }

    /**
     * Führt einen Schritt aus und zeichnet ihn auf.
     *
     * @param document Dokument
     * @param palette  Command-Palette für {@code action}
     * @param command  Befehl
     * @param args     Argumente
     */
    public void record(Document document, StudioCommandPalette palette, String command, String... args) {
        Step step = new Step(command, List.of(args));
        apply(document, palette, step, Map.of());
        steps.add(step);
    }

    /**
     * Spielt das Makro ab.
     *
     * @param document   Dokument
     * @param palette    Command-Palette
     * @param parameters Werte für {@code ${name}}
     * @throws IllegalArgumentException bei unbekanntem Befehl, fehlendem Parameter oder Treffer
     */
    public void play(Document document, StudioCommandPalette palette, Map<String, String> parameters) {
        steps.forEach(step -> apply(document, palette, step, parameters));
    }

    /**
     * Bindet das Makro als Befehl {@code macro.<name>} an die Palette.
     *
     * @param palette    Palette
     * @param name       Makroname
     * @param target     liefert das aktive Dokument
     * @param parameters Parameterwerte
     */
    public void bind(StudioCommandPalette palette, String name, java.util.function.Supplier<Document> target,
                     Map<String, String> parameters) {
        palette.register(new StudioCommandPalette.PaletteCommand("macro." + name, "Makro: " + name, "Makros", "",
                () -> play(target.get(), palette, parameters)));
    }

    /**
     * Schreibt eine {@code .kagmacro}-Datei.
     *
     * @param file Ziel
     * @throws IOException bei Schreibfehlern
     */
    public void save(Path file) throws IOException {
        StringBuilder out = new StringBuilder("# kagmacro 1\n");
        for (Step step : steps) {
            out.append(step.command());
            for (String arg : step.args()) {
                out.append('\t').append(arg.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "")
                        .replace("\n", "\\n"));
            }
            out.append('\n');
        }
        Files.writeString(file, out, StandardCharsets.UTF_8);
    }

    /**
     * Lädt eine {@code .kagmacro}-Datei.
     *
     * @param file Quelle
     * @return Makro
     * @throws IOException bei Lesefehlern
     */
    public static EditorMacro load(Path file) throws IOException {
        EditorMacro macro = new EditorMacro();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\t", -1);
            List<String> args = new ArrayList<>();
            for (int i = 1; i < parts.length; i++) {
                args.add(unescape(parts[i]));
            }
            macro.steps.add(new Step(parts[0], args));
        }
        return macro;
    }

    private static String unescape(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && i + 1 < value.length()) {
                char next = value.charAt(++i);
                out.append(next == 't' ? '\t' : next == 'n' ? '\n' : next);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static void apply(Document doc, StudioCommandPalette palette, Step step, Map<String, String> params) {
        List<String> args = step.args().stream().map(a -> substitute(a, params)).toList();
        int length = doc.text.length();
        switch (step.command()) {
            case "goto" -> doc.start = doc.end = Math.clamp(Integer.parseInt(args.get(0)), 0, length);
            case "gotoStart" -> doc.start = doc.end = 0;
            case "gotoEnd" -> doc.start = doc.end = length;
            case "lineStart" -> doc.start = doc.end = doc.text.lastIndexOf("\n", doc.start - 1) + 1;
            case "lineEnd" -> {
                int next = doc.text.indexOf("\n", doc.end);
                doc.start = doc.end = next < 0 ? length : next;
            }
            case "find" -> {
                int at = doc.text.indexOf(args.get(0), doc.end);
                if (at < 0) {
                    throw new IllegalArgumentException("Kein Treffer: " + args.get(0));
                }
                doc.start = at;
                doc.end = at + args.get(0).length();
            }
            case "insert" -> {
                doc.text.replace(doc.start, doc.end, args.get(0));
                doc.start = doc.end = doc.start + args.get(0).length();
            }
            case "delete" -> {
                doc.text.delete(doc.start, doc.end);
                doc.end = doc.start;
            }
            case "replaceAll" -> {
                String replaced = doc.text.toString().replace(args.get(0), args.get(1));
                doc.text.setLength(0);
                doc.text.append(replaced);
                doc.start = doc.end = 0;
            }
            case "action" -> {
                if (!palette.executeById(args.get(0))) {
                    throw new IllegalArgumentException("Unbekannte Aktion: " + args.get(0));
                }
            }
            default -> throw new IllegalArgumentException("Unbekannter Befehl: " + step.command());
        }
    }

    private static String substitute(String value, Map<String, String> params) {
        Matcher matcher = PARAMETER.matcher(value);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String replacement = params.get(matcher.group(1));
            if (replacement == null) {
                throw new IllegalArgumentException("Parameter fehlt: " + matcher.group(1));
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return out.toString();
    }
}
