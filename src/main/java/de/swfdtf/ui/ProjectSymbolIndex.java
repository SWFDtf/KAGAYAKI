package de.swfdtf.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Projektweiter Index von Definitionen und Verweisen auf Labels, Charaktere, Screens, Transforms und Assets
 * ({@code #1249}).
 *
 * <p>Gescannt wird zeilenweise und ohne vollständiges Parsen, damit auch Dateien mit Syntaxfehlern auffindbar
 * bleiben. Kommentare, Zeichenketteninhalte und Java-Blöcke zählen nicht als Code; Ausnahmen sind
 * Screen-Aktionen ({@code action "Jump(…)"}, {@code "jump:…"}) und Asset-Pfade. Dynamische Ziele
 * ({@code jump expression …}) und Aufrufe aus Java-Code sind nicht erfasst.</p>
 */
public final class ProjectSymbolIndex {

    /** Symbolart. */
    public enum Kind {
        /** {@code label}. */
        LABEL,
        /** {@code define x = Character(…)}. */
        CHARACTER,
        /** {@code screen}. */
        SCREEN,
        /** {@code transform}. */
        TRANSFORM,
        /** {@code image}/{@code layeredimage}-Alias oder Asset-Datei. */
        ASSET
    }

    /**
     * Eine Fundstelle.
     *
     * @param kind       Symbolart
     * @param name       Symbolname
     * @param file       Datei
     * @param line       1-basierte Zeile
     * @param column     0-basierte Spalte des Namens
     * @param definition {@code true} für Definitionen
     * @param via        Konstrukt ({@code jump}, {@code call}, {@code menu}, {@code action}, …)
     */
    public record Occurrence(Kind kind, String name, Path file, int line, int column, boolean definition,
            String via) {
    }

    private static final String ID = "([A-Za-z_]\\w*(?:\\.\\w+)*)";
    private static final Pattern DEFINITION = Pattern.compile("^\\s*(label|screen|transform)\\s+" + ID);
    private static final Pattern CHARACTER = Pattern.compile("^\\s*define\\s+(\\w+)\\s*=\\s*Character\\b");
    private static final Pattern IMAGE = Pattern.compile(
            "^\\s*(?:image|layeredimage)\\s+([A-Za-z_]\\w*(?:[ \\t]+\\w+)*)\\s*[=:]");
    private static final Pattern SCREEN_REF = Pattern.compile("\\b(show|call|hide)\\s+screen\\s+" + ID);
    private static final Pattern JUMP_CALL = Pattern.compile(
            "\\b(jump|call)\\s+(?!(?:screen|expression)\\b)(\\.?[A-Za-z_]\\w*(?:\\.\\w+)*)");
    private static final Pattern MENU_ARROW = Pattern.compile("->\\s*(?!jump\\b)" + ID);
    private static final Pattern CUTSCENE = Pattern.compile("^\\s*(spawn_cutscene)\\s+" + ID);
    private static final Pattern OVERLAP = Pattern.compile("^\\s*(on_overlap)\\s+\\S+\\s+\\S+\\s+\\S+\\s+" + ID);
    private static final Pattern USE = Pattern.compile("^\\s*(use)\\s+" + ID);
    private static final Pattern ACTION_LABEL = Pattern.compile("(?:\\b(?:Jump|Call)\\(\\\\?[\"']|[\"']jump:)" + ID);
    private static final Pattern ACTION_SCREEN = Pattern.compile(
            "(?:\\b(?:ShowMenu|Show|Hide)\\(\\\\?[\"']|[\"'](?:show|hide)_screen:)" + ID);
    private static final Pattern AT = Pattern.compile("\\bat\\s+(\\w+(?:\\s*,\\s*\\w+)*)");
    private static final Pattern IMAGE_USE = Pattern.compile("^\\s*(?:show|scene|hide)\\s+(?!screen\\b)(.+)$");
    private static final Pattern SAY = Pattern.compile("^\\s*([A-Za-z_]\\w*)(?:\\s+[A-Za-z_]\\w*)*\\s+\"");
    private static final Pattern ASSET_PATH = Pattern.compile(
            "[\"']([^\"'\\\\]+\\.(?:png|jpe?g|webp|ogg|wav|mp3|flac|mp4|webm|glb|gltf|ttf|otf))[\"']");
    private static final Pattern WORD = Pattern.compile("\\w+");

    private final Map<Path, List<Occurrence>> byFile = new TreeMap<>();
    private List<Occurrence> resolved;

    /** Erzeugt einen leeren Index. */
    public ProjectSymbolIndex() {
    }

    /**
     * Indiziert alle {@code .vjava}-Dateien unterhalb eines Ordners.
     *
     * @param root Projektordner
     * @return Index
     * @throws IOException bei Lesefehlern
     */
    public static ProjectSymbolIndex scan(Path root) throws IOException {
        ProjectSymbolIndex index = new ProjectSymbolIndex();
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(p -> p.toString().endsWith(".vjava")).sorted().forEach(p -> {
                try {
                    index.putFile(p, Files.readString(p, StandardCharsets.UTF_8));
                } catch (IOException ex) {
                    throw new UncheckedIOException(ex);
                }
            });
        }
        return index;
    }

    /**
     * (Neu-)Indiziert eine Datei.
     *
     * @param file Datei
     * @param text Inhalt
     */
    public void putFile(Path file, String text) {
        List<Occurrence> found = new ArrayList<>();
        boolean inJava = false;
        String currentLabel = "";
        String[] lines = text.split("\r?\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String raw = stripComment(lines[i]);
            if (inJava) {
                inJava = !raw.contains("}<<");
                continue;
            }
            String code = blankStrings(raw);
            if (code.contains("@->{")) {
                inJava = !code.contains("}<<");
                continue;
            }
            Matcher def = DEFINITION.matcher(code);
            if (def.find()) {
                Kind kind = switch (def.group(1)) {
                    case "label" -> Kind.LABEL;
                    case "screen" -> Kind.SCREEN;
                    default -> Kind.TRANSFORM;
                };
                if (kind == Kind.LABEL) {
                    currentLabel = def.group(2);
                }
                found.add(new Occurrence(kind, def.group(2), file, i + 1, def.start(2), true, def.group(1)));
                continue;
            }
            scanLine(file, i + 1, raw, code, currentLabel, found);
        }
        byFile.put(file, found);
        resolved = null;
    }

    private static void scanLine(Path file, int line, String raw, String code, String currentLabel,
            List<Occurrence> out) {
        Matcher m = CHARACTER.matcher(code);
        if (m.find()) {
            out.add(new Occurrence(Kind.CHARACTER, m.group(1), file, line, m.start(1), true, "define"));
        }
        m = IMAGE.matcher(code);
        if (m.find()) {
            out.add(new Occurrence(Kind.ASSET, m.group(1).strip().replaceAll("\\s+", " "), file, line,
                    m.start(1), true, "image"));
        }
        String head = code.strip();
        if (!head.startsWith("anim_state")) {
            m = JUMP_CALL.matcher(code);
            while (m.find()) {
                out.add(new Occurrence(Kind.LABEL, qualify(m.group(2), currentLabel), file, line, m.start(2), false,
                        m.group(1)));
            }
        }
        if (raw.strip().startsWith("\"") || head.startsWith("timeout")) {
            m = MENU_ARROW.matcher(code);
            while (m.find()) {
                out.add(new Occurrence(Kind.LABEL, qualify(m.group(1), currentLabel), file, line, m.start(1), false,
                        "menu"));
            }
        }
        for (Pattern pattern : List.of(CUTSCENE, OVERLAP)) {
            m = pattern.matcher(code);
            if (m.find()) {
                out.add(new Occurrence(Kind.LABEL, qualify(m.group(2), currentLabel), file, line, m.start(2), false,
                        m.group(1)));
            }
        }
        for (Pattern pattern : List.of(SCREEN_REF, USE)) {
            m = pattern.matcher(code);
            while (m.find()) {
                out.add(new Occurrence(Kind.SCREEN, m.group(2), file, line, m.start(2), false, m.group(1)));
            }
        }
        if (code.matches(".*\\b(action|clicked|key|timer)\\b.*")) {
            m = ACTION_LABEL.matcher(raw);
            while (m.find()) {
                out.add(new Occurrence(Kind.LABEL, m.group(1), file, line, m.start(1), false, "action"));
            }
            m = ACTION_SCREEN.matcher(raw);
            while (m.find()) {
                out.add(new Occurrence(Kind.SCREEN, m.group(1), file, line, m.start(1), false, "action"));
            }
        }
        m = IMAGE_USE.matcher(code);
        if (m.find()) {
            Matcher at = AT.matcher(code);
            while (at.find()) {
                Matcher word = WORD.matcher(code).region(at.start(1), at.end(1));
                while (word.find()) {
                    out.add(new Occurrence(Kind.TRANSFORM, word.group(), file, line, word.start(), false, "at"));
                }
            }
            String tags = m.group(1).split("\\s+(?:at|with|as|behind|onlayer|zorder)\\b|:", 2)[0].strip();
            if (!tags.isEmpty()) {
                out.add(new Occurrence(Kind.ASSET, tags.replaceAll("\\s+", " "), file, line, m.start(1), false,
                        "show"));
            }
        }
        m = SAY.matcher(code);
        if (m.find()) {
            out.add(new Occurrence(Kind.CHARACTER, m.group(1), file, line, m.start(1), false, "say"));
        }
        m = ASSET_PATH.matcher(raw);
        while (m.find()) {
            out.add(new Occurrence(Kind.ASSET, m.group(1), file, line, m.start(1), false, "path"));
        }
    }

    private static String qualify(String target, String currentLabel) {
        return target.startsWith(".") && currentLabel.contains(".")
                ? currentLabel.substring(0, currentLabel.lastIndexOf('.')) + target
                : target.startsWith(".") ? currentLabel + target : target;
    }

    private static String stripComment(String line) {
        char quote = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quote != 0) {
                if (c == '\\') {
                    i++;
                } else if (c == quote) {
                    quote = 0;
                }
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '#' || c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') {
                return line.substring(0, i);
            }
        }
        return line;
    }

    /** Ersetzt Zeichenketteninhalte durch Leerzeichen (Anführungszeichen und Spalten bleiben erhalten). */
    private static String blankStrings(String line) {
        char[] out = line.toCharArray();
        char quote = 0;
        for (int i = 0; i < out.length; i++) {
            char c = out[i];
            if (quote == 0) {
                quote = c == '"' || c == '\'' ? c : 0;
            } else if (c == quote) {
                quote = 0;
            } else {
                out[i] = ' ';
                if (c == '\\' && i + 1 < out.length) {
                    out[++i] = ' ';
                }
            }
        }
        return new String(out);
    }

    /** Alle Fundstellen; Verweise auf Charaktere, Transforms und Bild-Aliasse nur, wenn diese definiert sind. */
    private List<Occurrence> all() {
        if (resolved != null) {
            return resolved;
        }
        Map<Kind, Set<String>> defined = new LinkedHashMap<>();
        for (Kind kind : Kind.values()) {
            defined.put(kind, new HashSet<>());
        }
        byFile.values().forEach(list -> list.stream().filter(Occurrence::definition)
                .forEach(o -> defined.get(o.kind()).add(o.name())));
        List<Occurrence> result = new ArrayList<>();
        for (List<Occurrence> list : byFile.values()) {
            String namespace = "";
            for (Occurrence o : list) {
                if (o.kind() == Kind.LABEL && o.definition()) {
                    int dot = o.name().lastIndexOf('.');
                    namespace = dot > 0 ? o.name().substring(0, dot + 1) : "";
                }
                if (o.definition() || o.via().equals("path")) {
                    result.add(o);
                } else if (o.kind() == Kind.LABEL && !defined.get(Kind.LABEL).contains(o.name())
                        && defined.get(Kind.LABEL).contains(namespace + o.name())) {
                    result.add(new Occurrence(o.kind(), namespace + o.name(), o.file(), o.line(), o.column(), false,
                            o.via()));
                } else if (o.kind() == Kind.LABEL || o.kind() == Kind.SCREEN) {
                    result.add(o);
                } else if (o.kind() == Kind.ASSET) {
                    imageName(o.name(), defined.get(Kind.ASSET)).ifPresent(name -> result.add(
                            new Occurrence(o.kind(), name, o.file(), o.line(), o.column(), false, o.via())));
                } else if (defined.get(o.kind()).contains(o.name())) {
                    result.add(o);
                }
            }
        }
        resolved = result;
        return result;
    }

    /** Längster definierter Bild-Alias, der ein Anfang der Tag-Folge ist. */
    private static Optional<String> imageName(String tags, Set<String> defined) {
        String candidate = tags;
        while (!candidate.isEmpty()) {
            if (defined.contains(candidate)) {
                return Optional.of(candidate);
            }
            candidate = candidate.substring(0, Math.max(0, candidate.lastIndexOf(' ')));
        }
        return Optional.empty();
    }

    /**
     * Alle Definitionen; Asset-Pfade ohne {@code image}-Deklaration erscheinen mit ihrer ersten Verwendung.
     *
     * @return Definitionen nach Datei und Zeile
     */
    public List<Occurrence> definitions() {
        Map<String, Occurrence> result = new LinkedHashMap<>();
        all().stream().filter(Occurrence::definition)
                .forEach(o -> result.putIfAbsent(o.kind() + ":" + o.name(), o));
        all().stream().filter(o -> o.via().equals("path"))
                .forEach(o -> result.putIfAbsent(o.kind() + ":" + o.name(), o));
        return List.copyOf(result.values());
    }

    /**
     * Definition eines Symbols. Für Asset-Pfade ist dies die Zeile, die den Pfad als {@code image} deklariert,
     * sonst die erste Verwendung.
     *
     * @param kind Art
     * @param name Name
     * @return Definition, falls bekannt
     */
    public Optional<Occurrence> definition(Kind kind, String name) {
        Optional<Occurrence> direct = all().stream()
                .filter(o -> o.definition() && o.kind() == kind && o.name().equals(name))
                .findFirst();
        if (direct.isPresent() || kind != Kind.ASSET) {
            return direct;
        }
        List<Occurrence> uses = references(kind, name);
        return uses.stream()
                .filter(u -> all().stream().anyMatch(d -> d.definition() && d.via().equals("image")
                        && d.file().equals(u.file()) && d.line() == u.line()))
                .findFirst()
                .or(() -> uses.stream().findFirst());
    }

    /**
     * Alle Verweise (ohne die Definition).
     *
     * @param kind Art
     * @param name Name
     * @return Verweise nach Datei und Zeile
     */
    public List<Occurrence> references(Kind kind, String name) {
        return all().stream()
                .filter(o -> !o.definition() && o.kind() == kind && o.name().equals(name))
                .sorted(Comparator.comparing(Occurrence::file).thenComparingInt(Occurrence::line)
                        .thenComparingInt(Occurrence::column))
                .toList();
    }

    /**
     * Verweise gruppiert nach Datei.
     *
     * @param kind Art
     * @param name Name
     * @return Datei → Verweise
     */
    public Map<Path, List<Occurrence>> referencesByFile(Kind kind, String name) {
        Map<Path, List<Occurrence>> grouped = new LinkedHashMap<>();
        references(kind, name).forEach(o -> grouped.computeIfAbsent(o.file(), f -> new ArrayList<>()).add(o));
        return grouped;
    }

    /**
     * Symbol an einer Textposition.
     *
     * @param file   Datei
     * @param line   1-basierte Zeile
     * @param column 0-basierte Spalte
     * @return Fundstelle, deren Name die Spalte überdeckt
     */
    public Optional<Occurrence> occurrenceAt(Path file, int line, int column) {
        return all().stream()
                .filter(o -> o.line() == line && o.file().equals(file)
                        && column >= o.column() && column <= o.column() + o.name().length())
                .findFirst();
    }
}
