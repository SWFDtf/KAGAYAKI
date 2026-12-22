package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Syntax-Erweiterungen per Plugin ({@code #5333}). Ein Projekt registriert eine Statement-Form als deklaratives
 * Grammatikfragment, etwa {@code quest start {name:string}}: zwei Literale (Namensraum und Befehl), danach weitere
 * Literale oder Platzhalter {@code {name:typ}} mit den Typen {@code string}, {@code ident}, {@code number}.
 * {@link VJavaParser} erzeugt daraus ein {@link VJavaAst.HostCommandStatement} (Argumente = Platzhalterwerte), das
 * {@link ScriptRuntime} an den Host-Handler des Namensraums übergibt. Highlighter und Formatter fragen dasselbe
 * Register ab. Die Instanz {@link #global()} gilt für Parser und Werkzeuge; Zugriffe sind synchronisiert.
 */
public final class SyntaxExtensionRegistry {

    private static final SyntaxExtensionRegistry GLOBAL = new SyntaxExtensionRegistry();
    private static final Set<String> RESERVED = Set.of("if", "elif", "else", "menu", "jump", "call", "return", "scene",
            "show", "hide", "with", "play", "queue", "stop", "voice", "pause", "label", "pass", "define", "default",
            "screen", "image", "config", "while", "for", "window", "nvl", "input");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z_]\\w*):(string|ident|number)\\}");
    private static final Pattern WORD = Pattern.compile("[A-Za-z_]\\w*");
    private static final Pattern LEXEME =
            Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|[^\\s\"]+");

    /**
     * Treffer einer Zeile.
     *
     * @param namespace erstes Literal
     * @param command   zweites Literal
     * @param arguments Platzhalterwerte im Quelltext (Strings mit Anführungszeichen)
     * @param canonical Zeile mit genau einem Leerzeichen zwischen den Teilen (Zeilenkommentar bleibt erhalten)
     * @param keywords  Spaltenoffsets der Literale innerhalb der Zeile
     */
    public record Match(String namespace, String command, List<String> arguments, String canonical,
                        List<Integer> keywords) {
    }

    private record Fragment(List<String> parts) {
    }

    private final Map<String, Fragment> fragments = new LinkedHashMap<>();

    /** Erzeugt ein leeres Register. */
    public SyntaxExtensionRegistry() {
    }

    /**
     * Das von Parser, Highlighter und Formatter genutzte Register.
     *
     * @return globale Instanz
     */
    public static SyntaxExtensionRegistry global() {
        return GLOBAL;
    }

    /**
     * Registriert ein Grammatikfragment.
     *
     * @param grammar Fragment, z. B. {@code quest start {name:string}}
     * @throws IllegalArgumentException bei ungültigem Fragment, reserviertem Kopfwort oder doppelter Registrierung
     */
    public synchronized void register(String grammar) {
        List<String> parts = List.of(Objects.requireNonNull(grammar, "grammar").strip().split("\\s+"));
        if (parts.size() < 2 || !WORD.matcher(parts.get(0)).matches() || !WORD.matcher(parts.get(1)).matches()) {
            throw new IllegalArgumentException("Fragment braucht zwei führende Literale: " + grammar);
        }
        if (RESERVED.contains(parts.get(0))) {
            throw new IllegalArgumentException("Reserviertes Schlüsselwort: " + parts.get(0));
        }
        for (String part : parts) {
            if (!WORD.matcher(part).matches() && !PLACEHOLDER.matcher(part).matches()) {
                throw new IllegalArgumentException("Ungültiger Teil '" + part + "' in: " + grammar);
            }
        }
        if (fragments.putIfAbsent(key(parts), new Fragment(parts)) != null) {
            throw new IllegalArgumentException("Bereits registriert: " + key(parts));
        }
    }

    /**
     * Entfernt ein Fragment.
     *
     * @param namespace erstes Literal
     * @param command   zweites Literal
     * @return {@code true}, wenn es registriert war
     */
    public synchronized boolean unregister(String namespace, String command) {
        return fragments.remove(namespace + " " + command) != null;
    }

    /**
     * Prüft eine Zeile ohne Einrückung.
     *
     * @param line Zeile
     * @return Treffer oder leer
     */
    public synchronized Optional<Match> match(String line) {
        if (fragments.isEmpty()) {
            return Optional.empty();
        }
        List<String> words = new ArrayList<>();
        List<Integer> offsets = new ArrayList<>();
        Matcher m = LEXEME.matcher(line);
        String comment = "";
        while (m.find()) {
            if (m.group().startsWith("#") || m.group().startsWith("//")) {
                comment = " " + line.substring(m.start()).stripTrailing();
                break;
            }
            words.add(m.group());
            offsets.add(m.start());
        }
        if (words.size() < 2) {
            return Optional.empty();
        }
        Fragment fragment = fragments.get(words.get(0) + " " + words.get(1));
        if (fragment == null || fragment.parts().size() != words.size()) {
            return Optional.empty();
        }
        List<String> arguments = new ArrayList<>();
        List<Integer> keywords = new ArrayList<>();
        for (int i = 0; i < words.size(); i++) {
            String part = fragment.parts().get(i);
            String word = words.get(i);
            Matcher placeholder = PLACEHOLDER.matcher(part);
            if (!placeholder.matches()) {
                if (!part.equals(word)) {
                    return Optional.empty();
                }
                keywords.add(offsets.get(i));
            } else if (accepts(placeholder.group(2), word)) {
                arguments.add(word);
            } else {
                return Optional.empty();
            }
        }
        String canonical = String.join(" ", words) + comment;
        return Optional.of(new Match(words.get(0), words.get(1), List.copyOf(arguments), canonical,
                List.copyOf(keywords)));
    }

    private static boolean accepts(String type, String word) {
        return switch (type) {
            case "string" -> word.length() >= 2 && word.startsWith("\"") && word.endsWith("\"");
            case "ident" -> WORD.matcher(word).matches();
            default -> word.matches("-?\\d+(\\.\\d+)?");
        };
    }

    private static String key(List<String> parts) {
        return parts.get(0) + " " + parts.get(1);
    }
}
