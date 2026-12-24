package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.VJavaGrammarCodegen;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Syntax-Highlighting für Web und Doku ({@code #5369}): Shiki-Sprache und -Theme, Prism-Definition sowie statisches
 * Hervorheben der {@code vjava}-Blöcke in den HTML-Dokumentationsseiten (ohne JavaScript im Browser).
 *
 * <p>Alle Ausgaben teilen sich dieselben Wortlisten: Kernschlüsselwörter aus {@code vjava.ungram} (überall),
 * Anweisungswörter der Story-DSL (nur am Zeilenanfang oder nach {@code ->}) und Klauselwörter.</p>
 */
public final class ShikiVJavaTheme {

    /** Anweisungswörter der Story-DSL, hervorgehoben am Anfang einer Anweisung. */
    static final List<String> STATEMENT_WORDS = List.of(
            "scene", "show", "hide", "jump", "call", "return", "play", "queue", "stop", "voice", "nvl",
            "block_rollback", "input", "menu", "if", "elif", "else", "pause", "with", "window", "move", "move_path",
            "rotate", "scale", "collision_mask", "hitbox", "on_overlap", "solid_platform", "parallel", "wait_move",
            "camera", "trigger_zone", "wasd_init", "wasd_stop", "physics_init", "physics_stop", "on_collide", "match",
            "case", "patrol", "follow", "after", "on_interact", "repeat", "while", "anim_state", "collider", "shake",
            "knockback", "climb_zone", "moving_platform", "attract", "spawn", "despawn", "on_tween_end", "on_event",
            "spawn_cutscene", "random", "set", "local", "time_scale", "attach", "ysort", "point_click_init",
            "surface_friction", "impulse", "scene3d", "spawn3d", "camera3d", "wasd3d_init", "fog3d", "material3d",
            "despawn3d", "set3d", "light3d", "sun3d", "sky3d", "bloom3d", "hide3d", "explore3d", "zone3d",
            "object3d", "room3d",
            "preload", "define", "default", "image", "layeredimage", "transform", "screen", "translate", "label",
            "include", "style", "group", "attribute", "always", "vbox", "hbox", "frame", "text", "textbutton", "bar");

    /** Klauselwörter, die auch mitten in einer Anweisung hervorgehoben werden. */
    static final List<String> CLAUSE_WORDS = List.of(
            "at", "with", "to", "rel", "loop", "fadeout", "behind", "onlayer", "zorder", "collides_with", "between",
            "target", "radius", "rect", "duration", "offset", "one_way", "None", "True", "False");

    private static final String GRAMMAR = "/de/swfdtf/parser/generated/vjava.tmLanguage.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Pattern BLOCK = Pattern.compile(
            "(<pre><code class=\"language-vjava\">)(.*?)(</code></pre>)", Pattern.DOTALL);
    private static final Pattern SPAN = Pattern.compile("</?span[^>]*>");
    private static final Pattern LEXEME = Pattern.compile(
            "(?<java>@->\\{.*?(?:\\}<<|\\z))"
            + "|(?<comment>//[^\\n]*|#[^\\n]*)"
            + "|(?<string>\"\"\"(?s:.*?)\"\"\"|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*')"
            + "|(?<variable>\\$\\s*[\\p{L}_][\\p{L}\\p{N}_]*)"
            + "|(?<number>(?<![\\p{L}\\p{N}_])\\d+(?:\\.\\d+)?)"
            + "|(?<word>[\\p{L}_][\\p{L}\\p{N}_]*)", Pattern.DOTALL);

    private ShikiVJavaTheme() {
    }

    /**
     * Kernschlüsselwörter und Klauselwörter.
     *
     * @return Wörter, die überall hervorgehoben werden
     * @throws IOException wenn die Grammatikressource fehlt
     */
    static Set<String> anywhereWords() throws IOException {
        Set<String> words = new LinkedHashSet<>(VJavaGrammarCodegen
                .parseGrammar(resource("/de/swfdtf/parser/vjava.ungram")).keywords());
        words.addAll(CLAUSE_WORDS);
        return words;
    }

    /**
     * Shiki-Sprachregistrierung: die erzeugte TextMate-Grammatik, ergänzt um die Story-DSL.
     *
     * @return JSON
     * @throws IOException wenn die Grammatikressource fehlt
     */
    public static String shikiLanguage() throws IOException {
        JsonObject language = GSON.fromJson(resource(GRAMMAR), JsonObject.class);
        language.addProperty("name", "vjava");
        language.addProperty("displayName", "vJava");
        JsonArray aliases = new JsonArray();
        aliases.add("kagayaki");
        language.add("aliases", aliases);
        JsonObject story = new JsonObject();
        story.addProperty("match", "(?:^\\s*|(?<=->)\\s*)(" + String.join("|", STATEMENT_WORDS) + ")\\b");
        JsonObject captures = new JsonObject();
        captures.add("1", named("keyword.control.story.vjava"));
        story.add("captures", captures);
        JsonObject clause = named("keyword.other.clause.vjava");
        clause.addProperty("match", "\\b(" + String.join("|", CLAUSE_WORDS) + ")\\b");
        JsonArray patterns = language.getAsJsonArray("patterns");
        JsonArray merged = new JsonArray();
        // Kommentare und Strings behalten Vorrang, weil TextMate die früheste Fundstelle wählt.
        merged.add(story);
        merged.addAll(patterns);
        merged.add(clause);
        language.add("patterns", merged);
        return GSON.toJson(language) + "\n";
    }

    private static JsonObject named(String name) {
        JsonObject o = new JsonObject();
        o.addProperty("name", name);
        return o;
    }

    /**
     * Shiki-Theme in hellem oder dunklem Ton, passend zum Doku-Stylesheet.
     *
     * @param dark dunkle Variante
     * @return JSON
     */
    public static String shikiTheme(boolean dark) {
        JsonObject theme = new JsonObject();
        theme.addProperty("name", dark ? "kagayaki-dark" : "kagayaki-light");
        theme.addProperty("type", dark ? "dark" : "light");
        JsonObject colors = new JsonObject();
        colors.addProperty("editor.background", dark ? "#1d212d" : "#f4f3ef");
        colors.addProperty("editor.foreground", dark ? "#f1f3f7" : "#1a1d24");
        theme.add("colors", colors);
        String[][] rules = {
            {"comment", dark ? "#98a0b0" : "#646c7a"},
            {"string", dark ? "#7ee2a8" : "#17663a"},
            {"constant", dark ? "#ffc777" : "#8a5300"},
            {"keyword", dark ? "#7aa2ff" : "#2558d9"},
            {"variable", dark ? "#d7a6ff" : "#7a2fb0"},
            {"meta.embedded.block.java", dark ? "#a3beff" : "#1b44ad"}};
        JsonArray tokens = new JsonArray();
        for (String[] rule : rules) {
            JsonObject token = new JsonObject();
            token.addProperty("scope", rule[0]);
            JsonObject settings = new JsonObject();
            settings.addProperty("foreground", rule[1]);
            token.add("settings", settings);
            tokens.add(token);
        }
        theme.add("tokenColors", tokens);
        return GSON.toJson(theme) + "\n";
    }

    /**
     * Prism-Sprachdefinition.
     *
     * @return JavaScript
     * @throws IOException wenn die Grammatikressource fehlt
     */
    public static String prismDefinition() throws IOException {
        return """
                /* Erzeugt von ShikiVJavaTheme: Prism-Definition für vJava. */
                Prism.languages.vjava = {
                  'java-block': { pattern: /@->\\{[\\s\\S]*?\\}<</, greedy: true },
                  'comment': { pattern: /(^|[^\\\\:])(?:\\/\\/|#).*/, lookbehind: true, greedy: true },
                  'string': { pattern: /"\""[\\s\\S]*?"\""|(["'])(?:\\\\.|(?!\\1)[^\\\\\\r\\n])*\\1/, greedy: true },
                  'variable': /\\$\\s*[A-Za-z_]\\w*/,
                  'story-keyword': { pattern: /(^[ \\t]*|->[ \\t]*)(?:%s)\\b/m, lookbehind: true, alias: 'keyword' },
                  'keyword': /\\b(?:%s)\\b/,
                  'boolean': /\\b(?:true|false)\\b/,
                  'number': /\\b\\d+(?:\\.\\d+)?\\b/
                };
                Prism.languages.kagayaki = Prism.languages.vjava;
                """.formatted(String.join("|", STATEMENT_WORDS), String.join("|", anywhereWords()));
    }

    /**
     * Hebt einen vJava-Quelltext hervor.
     *
     * @param source Quelltext
     * @return HTML mit {@code span class="tok-…"}; der Textinhalt entspricht dem Quelltext
     * @throws IOException wenn die Grammatikressource fehlt
     */
    public static String highlight(String source) throws IOException {
        return highlight(source, anywhereWords());
    }

    private static String highlight(String source, Set<String> anywhere) {
        StringBuilder out = new StringBuilder();
        Matcher m = LEXEME.matcher(source);
        int last = 0;
        while (m.find()) {
            String kind = null;
            if (m.group("java") != null) {
                kind = "java";
            } else if (m.group("comment") != null) {
                kind = "comment";
            } else if (m.group("string") != null) {
                kind = "string";
            } else if (m.group("variable") != null) {
                kind = "variable";
            } else if (m.group("number") != null) {
                kind = "number";
            } else {
                String word = m.group();
                if (anywhere.contains(word) || STATEMENT_WORDS.contains(word) && startsStatement(source, m.start())) {
                    kind = "keyword";
                }
            }
            if (kind != null) {
                out.append(escape(source.substring(last, m.start()))).append("<span class=\"tok-").append(kind)
                        .append("\">").append(escape(m.group())).append("</span>");
                last = m.end();
            }
        }
        return out.append(escape(source.substring(last))).toString();
    }

    private static boolean startsStatement(String source, int at) {
        int i = at - 1;
        while (i >= 0 && (source.charAt(i) == ' ' || source.charAt(i) == '\t')) {
            i--;
        }
        return i < 0 || source.charAt(i) == '\n' || i > 0 && source.startsWith("->", i - 1);
    }

    /** Escaping wie {@code html.escape} des Generators {@code md2html.py}. */
    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }

    static String unescape(String html) {
        return html.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#x27;", "'")
                .replace("&#39;", "'").replace("&amp;", "&");
    }

    /**
     * Hebt alle {@code language-vjava}-Blöcke einer HTML-Seite hervor (mehrfach anwendbar).
     *
     * @param html Seite
     * @return Seite mit hervorgehobenen Blöcken
     * @throws IOException wenn die Grammatikressource fehlt
     */
    public static String highlightPage(String html) throws IOException {
        Set<String> anywhere = anywhereWords();
        return BLOCK.matcher(html).replaceAll(r -> Matcher.quoteReplacement(r.group(1)
                + highlight(unescape(SPAN.matcher(r.group(2)).replaceAll("")), anywhere) + r.group(3)));
    }

    private static String resource(String path) throws IOException {
        try (InputStream in = ShikiVJavaTheme.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("Ressource fehlt: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    /**
     * Die Highlighting-Definitionen als Dateien (Name auf Inhalt).
     *
     * @return Dateinamen und Inhalte
     * @throws IOException wenn die Grammatikressource fehlt
     */
    static List<String[]> definitionFiles() throws IOException {
        List<String[]> files = new ArrayList<>();
        files.add(new String[] {"vjava.shiki.json", shikiLanguage()});
        files.add(new String[] {"kagayaki-light.json", shikiTheme(false)});
        files.add(new String[] {"kagayaki-dark.json", shikiTheme(true)});
        files.add(new String[] {"prism-vjava.js", prismDefinition()});
        return files;
    }

    /**
     * Schreibt die Definitionen nach {@code editors/highlighting} und hebt die Seiten unter {@code docs} hervor.
     *
     * @param args optional die Repository-Wurzel
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        Path target = Files.createDirectories(root.resolve("editors/highlighting"));
        for (String[] file : definitionFiles()) {
            Files.writeString(target.resolve(file[0]), file[1], StandardCharsets.UTF_8);
        }
        List<Path> pages;
        try (Stream<Path> list = Files.list(root.resolve("docs"))) {
            pages = list.filter(p -> p.toString().endsWith(".html")).sorted().toList();
        }
        for (Path page : pages) {
            String html = Files.readString(page, StandardCharsets.UTF_8);
            String highlighted = highlightPage(html);
            if (!highlighted.equals(html)) {
                Files.writeString(page, highlighted, StandardCharsets.UTF_8);
            }
        }
    }
}
