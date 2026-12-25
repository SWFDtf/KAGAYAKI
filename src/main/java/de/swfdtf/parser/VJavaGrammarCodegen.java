package de.swfdtf.parser;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Codegenerator der formalen vJava-Grammatik {@code vjava.ungram} ({@code #5226}).
 *
 * <p>Die Grammatikdatei ist die einzige Quelle der Wahrheit. Ein Lauf erzeugt deterministisch vier Artefakte:
 * die Token-/Knotenarten {@link VJavaSyntaxKind}, die typisierten AST-Fassaden {@link VJavaCstNodes}, eine
 * TextMate-Grammatik und eine Tree-sitter-Grammatik. {@link #verify(Path)} vergleicht die Artefakte im Repository
 * mit einem frischen Generatorlauf; der Test {@code VJavaGrammarCodegenTest} bricht damit den Build, sobald
 * generierter Code und Grammatik auseinanderlaufen. Neu erzeugt wird mit {@code ./gradlew generateVJavaGrammar}
 * bzw. {@link #main(String[])}.</p>
 *
 * <p>Unterstütztes Format: ungrammar-Regeln {@code Name = ...} mit Sequenzen, Alternativen ({@code |}), Postfix
 * {@code *}/{@code ?}, Gruppen, Labels ({@code label:Regel}) und Token in einfachen Anführungszeichen sowie die
 * KAGAYAKI-Direktiven {@code @literal}, {@code @trivia}, {@code @error} und {@code @punct}.</p>
 */
public final class VJavaGrammarCodegen {

    /** Repository-relativer Pfad der Grammatikdatei. */
    public static final String GRAMMAR_PATH = "src/main/resources/de/swfdtf/parser/vjava.ungram";
    /** Repository-relativer Pfad der generierten Knotenarten. */
    public static final String SYNTAX_KIND_PATH = "src/main/java/de/swfdtf/parser/VJavaSyntaxKind.java";
    /** Repository-relativer Pfad der generierten AST-Fassaden. */
    public static final String CST_NODES_PATH = "src/main/java/de/swfdtf/parser/VJavaCstNodes.java";
    /** Repository-relativer Pfad der generierten TextMate-Grammatik. */
    public static final String TEXTMATE_PATH = "src/main/resources/de/swfdtf/parser/generated/vjava.tmLanguage.json";
    /** Repository-relativer Pfad der generierten Tree-sitter-Grammatik. */
    public static final String TREE_SITTER_PATH =
            "src/main/resources/de/swfdtf/parser/generated/tree-sitter-vjava/grammar.js";

    private static final String GENERATED_NOTE = "GENERIERT aus vjava.ungram durch VJavaGrammarCodegen — nicht von "
            + "Hand bearbeiten (./gradlew generateVJavaGrammar).";
    private static final String GENERATED_NOTE_DOC = " * <p>GENERIERT aus vjava.ungram durch VJavaGrammarCodegen "
            + "— nicht von Hand bearbeiten\n * (./gradlew generateVJavaGrammar).</p>\n";

    private static final Map<String, String> PUNCT_NAMES = Map.ofEntries(
            Map.entry("::", "COLON2"), Map.entry(":", "COLON"), Map.entry("->", "THIN_ARROW"),
            Map.entry("=>", "FAT_ARROW"), Map.entry("==", "EQ2"), Map.entry("!=", "NEQ"), Map.entry("<=", "LTEQ"),
            Map.entry(">=", "GTEQ"), Map.entry("&&", "AMP2"), Map.entry("||", "PIPE2"), Map.entry("(", "L_PAREN"),
            Map.entry(")", "R_PAREN"), Map.entry("[", "L_BRACK"), Map.entry("]", "R_BRACK"),
            Map.entry("{", "L_CURLY"), Map.entry("}", "R_CURLY"), Map.entry(",", "COMMA"), Map.entry(".", "DOT"),
            Map.entry("=", "EQ"), Map.entry("<", "LT"), Map.entry(">", "GT"), Map.entry("+", "PLUS"),
            Map.entry("-", "MINUS"), Map.entry("*", "STAR"), Map.entry("/", "SLASH"), Map.entry("%", "PERCENT"),
            Map.entry("!", "BANG"), Map.entry("$", "DOLLAR"), Map.entry("@", "AT"), Map.entry(";", "SEMICOLON"),
            Map.entry("?", "QUESTION"), Map.entry("|", "PIPE"), Map.entry("&", "AMP"), Map.entry("^", "CARET"),
            Map.entry("~", "TILDE"));

    private static final Set<String> RESERVED_ACCESSORS = Set.of(
            "syntax", "cast", "text", "toString", "hashCode", "equals", "getClass", "notify", "wait",
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const", "continue",
            "default", "do", "double", "else", "enum", "extends", "final", "finally", "float", "for", "goto", "if",
            "implements", "import", "instanceof", "int", "interface", "long", "native", "new", "package", "private",
            "protected", "public", "return", "short", "static", "strictfp", "super", "switch", "synchronized",
            "this", "throw", "throws", "transient", "try", "void", "volatile", "while", "true", "false", "null");

    private static final Map<String, String> DECLARATION_SCOPES = Map.ofEntries(
            Map.entry("def", "entity.name.function.vjava"), Map.entry("label", "entity.name.function.vjava"),
            Map.entry("call", "entity.name.function.vjava"), Map.entry("jump", "entity.name.function.vjava"),
            Map.entry("record", "entity.name.type.vjava"), Map.entry("struct", "entity.name.type.vjava"),
            Map.entry("enum", "entity.name.type.vjava"), Map.entry("let", "variable.other.definition.vjava"),
            Map.entry("var", "variable.other.definition.vjava"),
            Map.entry("define", "variable.other.definition.vjava"),
            Map.entry("default", "variable.other.definition.vjava"),
            Map.entry("module", "entity.name.namespace.vjava"), Map.entry("import", "entity.name.namespace.vjava"),
            Map.entry("from", "entity.name.namespace.vjava"));

    private static final Map<String, String> TREE_SITTER_TOKENS = Map.of(
            "ident", "/[\\p{L}_][\\p{L}\\p{N}_]*/",
            "int_number", "/[0-9][0-9_]*/",
            "float_number", "/[0-9][0-9_]*\\.[0-9]+([eE][+-]?[0-9]+)?/",
            "string", "choice(/\"([^\"\\\\\\r\\n]|\\\\.)*\"/, /'([^'\\\\\\r\\n]|\\\\.)*'/)",
            "comment", "token(choice(seq('#', /[^\\r\\n]*/), seq('//', /[^\\r\\n]*/)))");

    private static final int MAX_LINE = 120;

    private static final Pattern RULE_START = Pattern.compile("^([A-Z][A-Za-z0-9]*)\\s*=(.*)$");

    private static final Gson PRETTY_GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private VJavaGrammarCodegen() {
    }

    /**
     * Zusammenfassung einer geparsten Grammatik.
     *
     * @param tokenKinds Namen aller Token-Arten in Generierungsreihenfolge
     * @param nodeKinds  Namen aller CST-Knotenarten in Generierungsreihenfolge (inklusive {@code ERROR})
     * @param categories Knotenkategorien (Regelname → Mitgliedsregeln)
     * @param keywords   Schlüsselwörter der Sprache
     */
    public record Grammar(List<String> tokenKinds, List<String> nodeKinds, Map<String, List<String>> categories,
                          List<String> keywords) {
        /**
         * Kopiert die Listen.
         *
         * @param tokenKinds Token-Arten
         * @param nodeKinds  Knotenarten
         * @param categories Kategorien
         * @param keywords   Schlüsselwörter
         */
        public Grammar {
            tokenKinds = List.copyOf(tokenKinds);
            nodeKinds = List.copyOf(nodeKinds);
            categories = Map.copyOf(categories);
            keywords = List.copyOf(keywords);
        }
    }

    /**
     * Parst den Grammatiktext und liefert eine Zusammenfassung.
     *
     * @param grammarText Inhalt von {@code vjava.ungram}
     * @return Grammatik-Zusammenfassung
     * @throws IllegalArgumentException bei Syntaxfehlern oder unbekannten Referenzen in der Grammatik
     */
    public static Grammar parseGrammar(String grammarText) {
        Model m = Model.parse(grammarText);
        List<String> tokens = new ArrayList<>();
        for (TokenDef t : m.tokens.values()) {
            tokens.add(t.kind);
        }
        List<String> nodes = new ArrayList<>();
        for (String r : m.nodeRules()) {
            nodes.add(screaming(r));
        }
        nodes.add("ERROR");
        Map<String, List<String>> cats = new LinkedHashMap<>();
        for (String c : m.categories()) {
            cats.put(c, m.members(c));
        }
        List<String> keywords = new ArrayList<>();
        for (TokenDef t : m.tokens.values()) {
            if (t.category.equals("KEYWORD")) {
                keywords.add(t.text);
            }
        }
        return new Grammar(tokens, nodes, cats, keywords);
    }

    /**
     * Erzeugt alle Artefakte aus dem Grammatiktext.
     *
     * @param grammarText Inhalt von {@code vjava.ungram}
     * @return repository-relativer Pfad → Dateiinhalt (geordnet)
     * @throws IllegalArgumentException bei Fehlern in der Grammatik
     */
    public static Map<String, String> generate(String grammarText) {
        Model m = Model.parse(grammarText);
        Map<String, String> out = new LinkedHashMap<>();
        out.put(SYNTAX_KIND_PATH, emitSyntaxKind(m));
        out.put(CST_NODES_PATH, emitCstNodes(m));
        out.put(TEXTMATE_PATH, emitTextMate(m));
        out.put(TREE_SITTER_PATH, emitTreeSitter(m));
        return out;
    }

    /**
     * Vergleicht die Artefakte im Repository mit einem frischen Generatorlauf.
     *
     * @param repoRoot Repository-Wurzel
     * @return Liste abweichender oder fehlender Artefakte (leer, wenn alles aktuell ist)
     * @throws IOException bei Lesefehlern
     */
    public static List<String> verify(Path repoRoot) throws IOException {
        String grammar = Files.readString(repoRoot.resolve(GRAMMAR_PATH), StandardCharsets.UTF_8);
        List<String> mismatches = new ArrayList<>();
        for (Map.Entry<String, String> e : generate(grammar).entrySet()) {
            Path file = repoRoot.resolve(e.getKey());
            if (!Files.isRegularFile(file)) {
                mismatches.add(e.getKey() + " (fehlt)");
            } else if (!Files.readString(file, StandardCharsets.UTF_8).equals(e.getValue())) {
                mismatches.add(e.getKey() + " (veraltet)");
            }
        }
        return mismatches;
    }

    /**
     * Schreibt alle Artefakte, deren Inhalt sich geändert hat.
     *
     * @param repoRoot Repository-Wurzel
     * @return geschriebene repository-relative Pfade
     * @throws IOException bei Schreibfehlern
     */
    public static List<String> write(Path repoRoot) throws IOException {
        String grammar = Files.readString(repoRoot.resolve(GRAMMAR_PATH), StandardCharsets.UTF_8);
        List<String> written = new ArrayList<>();
        for (Map.Entry<String, String> e : generate(grammar).entrySet()) {
            Path file = repoRoot.resolve(e.getKey());
            if (Files.isRegularFile(file) && Files.readString(file, StandardCharsets.UTF_8).equals(e.getValue())) {
                continue;
            }
            Files.createDirectories(file.getParent());
            Files.writeString(file, e.getValue(), StandardCharsets.UTF_8);
            written.add(e.getKey());
        }
        return written;
    }

    /**
     * Kommandozeile: {@code VJavaGrammarCodegen <repoRoot> [--check]}. Ohne {@code --check} werden die Artefakte
     * geschrieben, mit {@code --check} nur verglichen (Exit-Code 1 bei Abweichung).
     *
     * @param args Argumente
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length > 0 ? args[0] : ".").toAbsolutePath().normalize();
        boolean check = args.length > 1 && args[1].equals("--check");
        if (check) {
            List<String> mismatches = verify(root);
            if (!mismatches.isEmpty()) {
                System.err.println("Generierte vJava-Grammatik-Artefakte veraltet: " + mismatches);
                System.exit(1);
            }
            System.out.println("vJava-Grammatik-Artefakte aktuell.");
            return;
        }
        List<String> written = write(root);
        System.out.println(written.isEmpty() ? "vJava-Grammatik-Artefakte bereits aktuell."
                : "Geschrieben: " + written);
    }

    // =================================================================================================================
    // Grammatik-Modell
    // =================================================================================================================

    private sealed interface Rhs permits Alt, Seq, Opt, Rep, Ref, Tok, Labeled {
    }

    private record Alt(List<Rhs> items) implements Rhs {
    }

    private record Seq(List<Rhs> items) implements Rhs {
    }

    private record Opt(Rhs inner) implements Rhs {
    }

    private record Rep(Rhs inner) implements Rhs {
    }

    private record Ref(String name) implements Rhs {
    }

    private record Tok(String text) implements Rhs {
    }

    private record Labeled(String label, Rhs inner) implements Rhs {
    }

    private record TokenDef(String text, String kind, String category) {
    }

    private static final class Model {
        private final List<String> literals = new ArrayList<>();
        private final List<String> trivia = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();
        private final List<String> extraPunct = new ArrayList<>();
        private final Map<String, Rhs> rules = new LinkedHashMap<>();
        private final Map<String, String> ruleTexts = new LinkedHashMap<>();
        private final Map<String, TokenDef> tokens = new LinkedHashMap<>();

        static Model parse(String text) {
            Model m = new Model();
            String current = null;
            Map<String, StringBuilder> buffers = new LinkedHashMap<>();
            for (String raw : text.split("\r?\n", -1)) {
                String line = stripComment(raw);
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (trimmed.startsWith("@")) {
                    m.directive(trimmed);
                    current = null;
                    continue;
                }
                Matcher rm = RULE_START.matcher(line);
                if (rm.matches()) {
                    current = rm.group(1);
                    if (buffers.containsKey(current)) {
                        throw new IllegalArgumentException("Regel doppelt definiert: " + current);
                    }
                    buffers.put(current, new StringBuilder(rm.group(2).trim()));
                } else if (current != null) {
                    buffers.get(current).append(' ').append(trimmed);
                } else {
                    throw new IllegalArgumentException("Zeile außerhalb einer Regel: " + raw);
                }
            }
            for (Map.Entry<String, StringBuilder> e : buffers.entrySet()) {
                String body = e.getValue().toString().trim().replaceAll("\\s+", " ");
                m.ruleTexts.put(e.getKey(), body);
                m.rules.put(e.getKey(), new RhsParser(body).parseAll());
            }
            m.collectTokens();
            m.validate();
            return m;
        }

        private static String stripComment(String raw) {
            boolean quoted = false;
            for (int i = 0; i < raw.length(); i++) {
                char c = raw.charAt(i);
                if (c == '\'') {
                    quoted = !quoted;
                } else if (!quoted && c == '/' && i + 1 < raw.length() && raw.charAt(i + 1) == '/') {
                    return raw.substring(0, i);
                }
            }
            return raw;
        }

        private void directive(String line) {
            String[] parts = line.split("\\s+");
            List<String> values = new ArrayList<>();
            for (int i = 1; i < parts.length; i++) {
                String v = parts[i];
                if (v.length() >= 2 && v.startsWith("'") && v.endsWith("'")) {
                    v = v.substring(1, v.length() - 1);
                }
                values.add(v);
            }
            switch (parts[0]) {
                case "@literal" -> literals.addAll(values);
                case "@trivia" -> trivia.addAll(values);
                case "@error" -> errors.addAll(values);
                case "@punct" -> extraPunct.addAll(values);
                default -> throw new IllegalArgumentException("Unbekannte Direktive: " + parts[0]);
            }
        }

        private void collectTokens() {
            for (String t : trivia) {
                tokens.put(t, new TokenDef(t, t.toUpperCase(Locale.ROOT), "TRIVIA"));
            }
            for (String t : literals) {
                tokens.put(t, new TokenDef(t, t.toUpperCase(Locale.ROOT), "LITERAL"));
            }
            for (String t : errors) {
                tokens.put(t, new TokenDef(t, t.toUpperCase(Locale.ROOT), "ERROR"));
            }
            List<String> keywords = new ArrayList<>();
            List<String> punct = new ArrayList<>();
            for (Rhs r : rules.values()) {
                collectTokTexts(r, keywords, punct);
            }
            for (String p : extraPunct) {
                if (!punct.contains(p)) {
                    punct.add(p);
                }
            }
            for (String k : keywords) {
                tokens.put(k, new TokenDef(k, k.toUpperCase(Locale.ROOT) + "_KW", "KEYWORD"));
            }
            for (String p : punct) {
                String name = PUNCT_NAMES.get(p);
                if (name == null) {
                    throw new IllegalArgumentException("Unbekannte Interpunktion ohne Namen: '" + p + "'");
                }
                tokens.put(p, new TokenDef(p, name, "PUNCT"));
            }
        }

        private void collectTokTexts(Rhs r, List<String> keywords, List<String> punct) {
            switch (r) {
                case Tok t -> {
                    if (isNamedToken(t.text())) {
                        return;
                    }
                    List<String> target = t.text().matches("[a-z_]+") ? keywords : punct;
                    if (!target.contains(t.text())) {
                        target.add(t.text());
                    }
                }
                case Alt a -> a.items().forEach(i -> collectTokTexts(i, keywords, punct));
                case Seq s -> s.items().forEach(i -> collectTokTexts(i, keywords, punct));
                case Opt o -> collectTokTexts(o.inner(), keywords, punct);
                case Rep rep -> collectTokTexts(rep.inner(), keywords, punct);
                case Labeled l -> collectTokTexts(l.inner(), keywords, punct);
                case Ref ignored -> {
                }
            }
        }

        boolean isNamedToken(String text) {
            return literals.contains(text) || trivia.contains(text) || errors.contains(text);
        }

        private void validate() {
            for (Map.Entry<String, Rhs> e : rules.entrySet()) {
                validateRefs(e.getKey(), e.getValue());
            }
            if (!rules.containsKey("SourceFile") || !rules.containsKey("Block")) {
                throw new IllegalArgumentException("Grammatik braucht die Regeln SourceFile und Block");
            }
        }

        private void validateRefs(String rule, Rhs r) {
            switch (r) {
                case Ref ref -> {
                    if (!rules.containsKey(ref.name())) {
                        throw new IllegalArgumentException("Regel " + rule + " referenziert unbekannte Regel "
                                + ref.name());
                    }
                }
                case Alt a -> a.items().forEach(i -> validateRefs(rule, i));
                case Seq s -> s.items().forEach(i -> validateRefs(rule, i));
                case Opt o -> validateRefs(rule, o.inner());
                case Rep rep -> validateRefs(rule, rep.inner());
                case Labeled l -> validateRefs(rule, l.inner());
                case Tok ignored -> {
                }
            }
        }

        boolean isCategory(String rule) {
            Rhs r = rules.get(rule);
            if (!(r instanceof Alt a)) {
                return false;
            }
            for (Rhs i : a.items()) {
                if (!(i instanceof Ref)) {
                    return false;
                }
            }
            return true;
        }

        List<String> categories() {
            List<String> out = new ArrayList<>();
            for (String r : rules.keySet()) {
                if (isCategory(r)) {
                    out.add(r);
                }
            }
            return out;
        }

        List<String> nodeRules() {
            List<String> out = new ArrayList<>();
            for (String r : rules.keySet()) {
                if (!isCategory(r)) {
                    out.add(r);
                }
            }
            return out;
        }

        List<String> members(String category) {
            List<String> out = new ArrayList<>();
            for (Rhs i : ((Alt) rules.get(category)).items()) {
                out.add(((Ref) i).name());
            }
            return out;
        }

        /** Alle konkreten Knotenregeln, die eine Regel bzw. Kategorie abdeckt (transitiv). */
        Set<String> concreteRules(String rule) {
            Set<String> out = new LinkedHashSet<>();
            if (isCategory(rule)) {
                for (String member : members(rule)) {
                    out.addAll(concreteRules(member));
                }
            } else {
                out.add(rule);
            }
            return out;
        }

        List<String> categoriesOf(String rule) {
            List<String> out = new ArrayList<>();
            for (String c : categories()) {
                if (members(c).contains(rule)) {
                    out.add(c);
                }
            }
            return out;
        }

        TokenDef token(String text) {
            TokenDef t = tokens.get(text);
            if (t == null) {
                throw new IllegalStateException("Token ohne Definition: " + text);
            }
            return t;
        }
    }

    private static final class RhsParser {
        private final List<String> toks = new ArrayList<>();
        private int pos;

        RhsParser(String text) {
            int i = 0;
            while (i < text.length()) {
                char c = text.charAt(i);
                if (Character.isWhitespace(c)) {
                    i++;
                } else if (c == '\'') {
                    int end = text.indexOf('\'', i + 1);
                    if (end < 0) {
                        throw new IllegalArgumentException("Offenes Token-Literal in: " + text);
                    }
                    toks.add(text.substring(i, end + 1));
                    i = end + 1;
                } else if ("|*?():".indexOf(c) >= 0) {
                    toks.add(String.valueOf(c));
                    i++;
                } else if (Character.isLetter(c) || c == '_') {
                    int j = i;
                    while (j < text.length() && (Character.isLetterOrDigit(text.charAt(j)) || text.charAt(j) == '_')) {
                        j++;
                    }
                    toks.add(text.substring(i, j));
                    i = j;
                } else {
                    throw new IllegalArgumentException("Unerwartetes Zeichen '" + c + "' in: " + text);
                }
            }
        }

        Rhs parseAll() {
            Rhs r = alt();
            if (pos != toks.size()) {
                throw new IllegalArgumentException("Unerwartetes '" + toks.get(pos) + "' in Regel");
            }
            return r;
        }

        private String peek() {
            return pos < toks.size() ? toks.get(pos) : null;
        }

        private Rhs alt() {
            List<Rhs> items = new ArrayList<>();
            items.add(seq());
            while ("|".equals(peek())) {
                pos++;
                items.add(seq());
            }
            return items.size() == 1 ? items.get(0) : new Alt(items);
        }

        private Rhs seq() {
            List<Rhs> items = new ArrayList<>();
            while (peek() != null && !peek().equals("|") && !peek().equals(")")) {
                items.add(postfix());
            }
            if (items.isEmpty()) {
                throw new IllegalArgumentException("Leere Sequenz in Regel");
            }
            return items.size() == 1 ? items.get(0) : new Seq(items);
        }

        private Rhs postfix() {
            Rhs r = atom();
            while ("*".equals(peek()) || "?".equals(peek())) {
                r = toks.get(pos++).equals("*") ? new Rep(r) : new Opt(r);
            }
            return r;
        }

        private Rhs atom() {
            String t = toks.get(pos++);
            if (t.equals("(")) {
                Rhs inner = alt();
                if (!")".equals(peek())) {
                    throw new IllegalArgumentException("')' erwartet");
                }
                pos++;
                return inner;
            }
            if (t.startsWith("'")) {
                return new Tok(t.substring(1, t.length() - 1));
            }
            if (":".equals(peek()) && Character.isLowerCase(t.charAt(0))) {
                pos++;
                return new Labeled(t, atom());
            }
            if (!Character.isUpperCase(t.charAt(0))) {
                throw new IllegalArgumentException("Regelreferenz erwartet, gefunden '" + t + "'");
            }
            return new Ref(t);
        }
    }

    // =================================================================================================================
    // Hilfen
    // =================================================================================================================

    private static String screaming(String camel) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < camel.length(); i++) {
            char c = camel.charAt(i);
            if (Character.isUpperCase(c) && i > 0) {
                sb.append('_');
            }
            sb.append(Character.toUpperCase(c));
        }
        return sb.toString();
    }

    private static String snake(String camel) {
        return screaming(camel).toLowerCase(Locale.ROOT);
    }

    private static String lowerCamelFromScreaming(String screaming) {
        StringBuilder sb = new StringBuilder();
        boolean upper = false;
        for (char c : screaming.toLowerCase(Locale.ROOT).toCharArray()) {
            if (c == '_') {
                upper = true;
            } else {
                sb.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return sb.toString();
    }

    private static String lowerFirst(String s) {
        return Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }

    private static String plural(String s) {
        return s.endsWith("s") ? s + "es" : s + "s";
    }

    private static String safeAccessor(String name, Set<String> used) {
        String n = RESERVED_ACCESSORS.contains(name) ? name + "Node" : name;
        String candidate = n;
        int i = 2;
        while (used.contains(candidate)) {
            candidate = n + i++;
        }
        used.add(candidate);
        return candidate;
    }

    private static String docText(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("{", "&#123;")
                .replace("}", "&#125;").replace("@", "&#64;").replace("*/", "*&#47;");
    }

    /** Geordnete Map für deterministische JSON-Ausgabe ({@code Map.of} hat keine stabile Iterationsreihenfolge). */
    private static Map<String, Object> ordered(String... keyValues) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            m.put(keyValues[i], keyValues[i + 1]);
        }
        return m;
    }

    private static void appendDoc(StringBuilder sb, String indent, String text) {
        String single = indent + "/** " + text + " */";
        if (single.length() <= MAX_LINE) {
            sb.append(single).append('\n');
            return;
        }
        sb.append(indent).append("/**\n");
        StringBuilder line = new StringBuilder(indent + " *");
        for (String word : text.split(" ")) {
            if (line.length() + 1 + word.length() > MAX_LINE && line.length() > indent.length() + 2) {
                sb.append(line).append('\n');
                line = new StringBuilder(indent + " *");
            }
            line.append(' ').append(word);
        }
        sb.append(line).append('\n');
        sb.append(indent).append(" */\n");
    }

    private static String wrapList(String head, List<String> items, String tail, String contIndent) {
        String single = head + String.join(", ", items) + tail;
        if (single.length() <= MAX_LINE) {
            return single;
        }
        StringBuilder out = new StringBuilder();
        StringBuilder line = new StringBuilder(head);
        for (int i = 0; i < items.size(); i++) {
            String piece = items.get(i) + (i + 1 < items.size() ? "," : tail);
            if (line.length() + piece.length() + 1 > MAX_LINE && !line.toString().equals(head)
                    && !line.toString().isBlank()) {
                out.append(line.toString().stripTrailing()).append('\n');
                line = new StringBuilder(contIndent);
            }
            line.append(piece);
            if (i + 1 < items.size()) {
                line.append(' ');
            }
        }
        out.append(line);
        return out.toString();
    }

    private static String javaString(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static String jsString(String s) {
        return "'" + s.replace("\\", "\\\\").replace("'", "\\'") + "'";
    }

    // =================================================================================================================
    // VJavaSyntaxKind
    // =================================================================================================================

    private static String emitSyntaxKind(Model m) {
        StringBuilder sb = new StringBuilder();
        sb.append("package de.swfdtf.parser;\n\n");
        sb.append("import java.util.ArrayList;\n");
        sb.append("import java.util.Comparator;\n");
        sb.append("import java.util.HashMap;\n");
        sb.append("import java.util.List;\n");
        sb.append("import java.util.Map;\n\n");
        sb.append("/**\n");
        sb.append(" * Token- und CST-Knotenarten der vJava-Grammatik ({@code #5226}).\n");
        sb.append(" *\n");
        sb.append(GENERATED_NOTE_DOC);
        sb.append(" */\n");
        sb.append("public enum VJavaSyntaxKind {\n");
        List<String> constants = new ArrayList<>();
        for (TokenDef t : m.tokens.values()) {
            String doc = switch (t.category) {
                case "TRIVIA" -> "Trivia-Token {@code " + t.text + "}.";
                case "LITERAL" -> "Literal-Token {@code " + t.text + "}.";
                case "ERROR" -> "Fehler-Token {@code " + t.text + "} (unbekanntes Zeichen, offener String/Java-Block).";
                case "KEYWORD" -> "Schlüsselwort {@code " + t.text + "}.";
                default -> "Interpunktion <code>" + docText(t.text) + "</code>.";
            };
            String fixed = t.category.equals("KEYWORD") || t.category.equals("PUNCT") ? javaString(t.text) : "null";
            StringBuilder c = new StringBuilder();
            appendDoc(c, "    ", doc);
            constants.add(c + "    " + t.kind + "(Category." + t.category + ", " + fixed + ")");
        }
        for (String r : m.nodeRules()) {
            StringBuilder c = new StringBuilder();
            appendDoc(c, "    ", "CST-Knoten {@code " + r + "}: <code>" + docText(m.ruleTexts.get(r)) + "</code>.");
            constants.add(c + "    " + screaming(r) + "(Category.NODE, null)");
        }
        constants.add("    /** Fehlerknoten: unerwartete Token bzw. (ohne Kinder) ein fehlendes Element. */\n"
                + "    ERROR(Category.NODE, null)");
        sb.append(String.join(",\n", constants)).append(";\n\n");
        sb.append("""
                    /** Grobe Klasse einer Art. */
                    public enum Category {
                        /** Leerraum, Zeilenumbruch, Kommentar. */
                        TRIVIA,
                        /** Token mit variablem Text (Bezeichner, Zahl, String, Java-Block). */
                        LITERAL,
                        /** Fehler-Token des Lexers. */
                        ERROR,
                        /** Schlüsselwort. */
                        KEYWORD,
                        /** Interpunktion/Operator. */
                        PUNCT,
                        /** CST-Knoten. */
                        NODE
                    }

                    /** Interpunktion, nach absteigender Länge sortiert (längster Treffer zuerst). */
                    public static final List<VJavaSyntaxKind> PUNCTUATION;

                    private static final Map<String, VJavaSyntaxKind> KEYWORDS = new HashMap<>();

                    static {
                        List<VJavaSyntaxKind> punct = new ArrayList<>();
                        for (VJavaSyntaxKind k : values()) {
                            if (k.category == Category.KEYWORD) {
                                KEYWORDS.put(k.text, k);
                            } else if (k.category == Category.PUNCT) {
                                punct.add(k);
                            }
                        }
                        punct.sort(Comparator.comparingInt((VJavaSyntaxKind k) -> -k.text.length())
                                .thenComparing(k -> k.text));
                        PUNCTUATION = List.copyOf(punct);
                    }

                    private final Category category;
                    private final String text;

                    VJavaSyntaxKind(Category category, String text) {
                        this.category = category;
                        this.text = text;
                    }

                    /**
                     * Liefert die Klasse der Art.
                     *
                     * @return Klasse
                     */
                    public Category category() {
                        return category;
                    }

                    /**
                     * Liefert den festen Text von Schlüsselwörtern und Interpunktion.
                     *
                     * @return fester Text oder {@code null}
                     */
                    public String text() {
                        return text;
                    }

                    /**
                     * Prüft, ob die Art ein Token ist.
                     *
                     * @return {@code true} für Token-Arten
                     */
                    public boolean isToken() {
                        return category != Category.NODE;
                    }

                    /**
                     * Prüft, ob die Art Trivia ist.
                     *
                     * @return {@code true} für Leerraum, Zeilenumbruch und Kommentar
                     */
                    public boolean isTrivia() {
                        return category == Category.TRIVIA;
                    }

                    /**
                     * Prüft, ob die Art ein Schlüsselwort ist.
                     *
                     * @return {@code true} für Schlüsselwörter
                     */
                    public boolean isKeyword() {
                        return category == Category.KEYWORD;
                    }

                    /**
                     * Liefert die Schlüsselwort-Art zu einem Bezeichnertext.
                     *
                     * @param text Bezeichnertext
                     * @return Schlüsselwort-Art oder {@code null}
                     */
                    public static VJavaSyntaxKind keyword(String text) {
                        return KEYWORDS.get(text);
                    }
                }
                """);
        return sb.toString();
    }

    // =================================================================================================================
    // VJavaCstNodes
    // =================================================================================================================

    private record NodeField(String label, String target, boolean repeated) {
    }

    private record TokenField(String label, List<String> texts) {
    }

    private static void collectFields(Model m, Rhs r, boolean repeated, List<NodeField> nodes,
                                      List<TokenField> tokens) {
        switch (r) {
            case Ref ref -> nodes.add(new NodeField(null, ref.name(), repeated));
            case Tok t -> tokens.add(new TokenField(null, List.of(t.text())));
            case Labeled l -> {
                if (l.inner() instanceof Ref ref) {
                    nodes.add(new NodeField(l.label(), ref.name(), repeated));
                } else if (l.inner() instanceof Tok t) {
                    tokens.add(new TokenField(l.label(), List.of(t.text())));
                } else if (l.inner() instanceof Alt a && a.items().stream().allMatch(i -> i instanceof Tok)) {
                    List<String> texts = new ArrayList<>();
                    a.items().forEach(i -> texts.add(((Tok) i).text()));
                    tokens.add(new TokenField(l.label(), texts));
                } else {
                    collectFields(m, l.inner(), repeated, nodes, tokens);
                }
            }
            case Alt a -> a.items().forEach(i -> collectFields(m, i, repeated, nodes, tokens));
            case Seq s -> s.items().forEach(i -> collectFields(m, i, repeated, nodes, tokens));
            case Opt o -> collectFields(m, o.inner(), repeated, nodes, tokens);
            case Rep rep -> collectFields(m, rep.inner(), true, nodes, tokens);
        }
    }

    private static String kindsConst(String rule) {
        return "KINDS_" + screaming(rule);
    }

    private static String emitCstNodes(Model m) {
        StringBuilder sb = new StringBuilder();
        sb.append("package de.swfdtf.parser;\n\n");
        sb.append("import java.util.ArrayList;\n");
        sb.append("import java.util.Collections;\n");
        sb.append("import java.util.EnumSet;\n");
        sb.append("import java.util.List;\n");
        sb.append("import java.util.Set;\n\n");
        sb.append("/**\n");
        sb.append(" * Typisierte AST-Fassaden über dem verlustfreien vJava-CST ({@code #5223}, {@code #5226}).\n");
        sb.append(" *\n");
        sb.append(" * <p>Jede Fassade kapselt einen {@link SyntaxNode} und bietet Zugriffsmethoden für die in der\n");
        sb.append(" * Grammatik benannten Kinder. Fehlende (z. B. in halbfertigem Code) Kinder liefern {@code null}\n");
        sb.append(" * bzw. leere Listen. Knotenkategorien sind {@code sealed interface}s mit {@code cast}.</p>\n");
        sb.append(" *\n");
        sb.append(GENERATED_NOTE_DOC);
        sb.append(" */\n");
        sb.append("public final class VJavaCstNodes {\n\n");

        // Kind-Sets
        Set<String> referenced = new LinkedHashSet<>();
        for (String r : m.nodeRules()) {
            List<NodeField> nf = new ArrayList<>();
            collectFields(m, m.rules.get(r), false, nf, new ArrayList<>());
            for (NodeField f : nf) {
                referenced.add(f.target());
            }
        }
        for (String target : referenced) {
            List<String> kinds = new ArrayList<>();
            for (String c : m.concreteRules(target)) {
                kinds.add("VJavaSyntaxKind." + screaming(c));
            }
            sb.append("    private static final Set<VJavaSyntaxKind> ").append(kindsConst(target)).append(" =\n");
            sb.append(wrapList("            Collections.unmodifiableSet(EnumSet.of(", kinds, "));",
                    "                    ")).append('\n');
        }
        sb.append("\n");
        sb.append("""
                    private VJavaCstNodes() {
                    }

                    /** Gemeinsamer Vertrag aller Fassaden. */
                    public interface AstNode {
                        /**
                         * Liefert den gekapselten CST-Knoten.
                         *
                         * @return Knoten
                         */
                        SyntaxNode syntax();

                        /**
                         * Liefert den exakten Quelltext des Knotens inklusive Trivia.
                         *
                         * @return Quelltext
                         */
                        default String text() {
                            return syntax().text();
                        }
                    }

                """);
        // generic cast
        sb.append("    /**\n");
        sb.append("     * Wandelt einen beliebigen Knoten in seine konkrete Fassade um.\n");
        sb.append("     *\n");
        sb.append("     * @param node Knoten oder {@code null}\n");
        sb.append("     * @return Fassade oder {@code null}\n");
        sb.append("     */\n");
        sb.append("    public static AstNode cast(SyntaxNode node) {\n");
        sb.append("        if (node == null) {\n");
        sb.append("            return null;\n");
        sb.append("        }\n");
        sb.append("        return switch (node.kind()) {\n");
        for (String r : m.nodeRules()) {
            sb.append("            case ").append(screaming(r)).append(" -> ").append(r).append(".cast(node);\n");
        }
        sb.append("            case ERROR -> ErrorNode.cast(node);\n");
        sb.append("            default -> null;\n");
        sb.append("        };\n");
        sb.append("    }\n\n");

        // categories
        for (String c : m.categories()) {
            List<String> members = m.members(c);
            appendDoc(sb, "    ", "Knotenkategorie {@code " + c + "}: <code>" + docText(m.ruleTexts.get(c))
                    + "</code>.");
            sb.append(wrapList("    public sealed interface " + c + " extends AstNode permits ", members, " {",
                    "            ")).append('\n');
            sb.append("        /**\n");
            sb.append("         * Wandelt einen Knoten in ein Kategorie-Mitglied um.\n");
            sb.append("         *\n");
            sb.append("         * @param node Knoten oder {@code null}\n");
            sb.append("         * @return Fassade oder {@code null}, wenn die Art nicht zur Kategorie gehört\n");
            sb.append("         */\n");
            sb.append("        static ").append(c).append(" cast(SyntaxNode node) {\n");
            sb.append("            if (node == null) {\n");
            sb.append("                return null;\n");
            sb.append("            }\n");
            sb.append("            return switch (node.kind()) {\n");
            for (String member : members) {
                List<String> cases = new ArrayList<>();
                for (String cr : m.concreteRules(member)) {
                    cases.add(screaming(cr));
                }
                sb.append(wrapList("                case ", cases, " -> " + member + ".cast(node);",
                        "                        ")).append('\n');
            }
            sb.append("                default -> null;\n");
            sb.append("            };\n");
            sb.append("        }\n");
            sb.append("    }\n\n");
        }

        // node classes
        for (String r : m.nodeRules()) {
            emitNodeClass(m, r, sb);
        }
        // error node
        sb.append("""
                    /** Fassade für Fehlerknoten ({@link VJavaSyntaxKind#ERROR}). */
                    public static final class ErrorNode implements AstNode {
                        private final SyntaxNode syntax;

                        private ErrorNode(SyntaxNode syntax) {
                            this.syntax = syntax;
                        }

                        /**
                         * Wandelt einen Fehlerknoten in die Fassade um.
                         *
                         * @param node Knoten oder {@code null}
                         * @return Fassade oder {@code null}, wenn die Art nicht passt
                         */
                        public static ErrorNode cast(SyntaxNode node) {
                            return node != null && node.kind() == VJavaSyntaxKind.ERROR ? new ErrorNode(node) : null;
                        }

                        @Override
                        public SyntaxNode syntax() {
                            return syntax;
                        }

                        /**
                         * Prüft, ob der Fehlerknoten ein fehlendes Element markiert (keine Kinder).
                         *
                         * @return {@code true} bei fehlendem Element
                         */
                        public boolean isMissing() {
                            return syntax.children().isEmpty();
                        }
                    }

                    private static SyntaxNode nth(SyntaxNode parent, Set<VJavaSyntaxKind> kinds, int n) {
                        int seen = 0;
                        for (SyntaxNode child : parent.childNodes()) {
                            if (kinds.contains(child.kind())) {
                                if (seen == n) {
                                    return child;
                                }
                                seen++;
                            }
                        }
                        return null;
                    }

                    private static List<SyntaxNode> all(SyntaxNode parent, Set<VJavaSyntaxKind> kinds) {
                        List<SyntaxNode> out = new ArrayList<>();
                        for (SyntaxNode child : parent.childNodes()) {
                            if (kinds.contains(child.kind())) {
                                out.add(child);
                            }
                        }
                        return out;
                    }

                    private static SyntaxToken token(SyntaxNode parent, VJavaSyntaxKind kind) {
                        for (SyntaxElement child : parent.children()) {
                            if (child instanceof SyntaxToken t && t.kind() == kind) {
                                return t;
                            }
                        }
                        return null;
                    }

                    private static SyntaxToken token(SyntaxNode parent, Set<VJavaSyntaxKind> kinds) {
                        for (SyntaxElement child : parent.children()) {
                            if (child instanceof SyntaxToken t && kinds.contains(t.kind())) {
                                return t;
                            }
                        }
                        return null;
                    }
                }
                """);
        return sb.toString();
    }

    private static void emitNodeClass(Model m, String r, StringBuilder sb) {
        List<NodeField> nodeFields = new ArrayList<>();
        List<TokenField> tokenFields = new ArrayList<>();
        collectFields(m, m.rules.get(r), false, nodeFields, tokenFields);
        List<String> interfaces = new ArrayList<>(m.categoriesOf(r));
        if (interfaces.isEmpty()) {
            interfaces.add("AstNode");
        }
        String kind = screaming(r);
        appendDoc(sb, "    ", "Fassade für {@code " + r + "}: <code>" + docText(m.ruleTexts.get(r)) + "</code>.");
        sb.append(wrapList("    public static final class " + r + " implements ", interfaces, " {", "            "))
                .append('\n');
        sb.append("        private final SyntaxNode syntax;\n\n");
        sb.append("        private ").append(r).append("(SyntaxNode syntax) {\n");
        sb.append("            this.syntax = syntax;\n");
        sb.append("        }\n\n");
        sb.append("        /**\n");
        sb.append("         * Wandelt einen Knoten der Art {@link VJavaSyntaxKind#").append(kind)
                .append("} in die Fassade um.\n");
        sb.append("         *\n");
        sb.append("         * @param node Knoten oder {@code null}\n");
        sb.append("         * @return Fassade oder {@code null}, wenn die Art nicht passt\n");
        sb.append("         */\n");
        sb.append("        public static ").append(r).append(" cast(SyntaxNode node) {\n");
        sb.append("            return node != null && node.kind() == VJavaSyntaxKind.").append(kind).append(" ? new ")
                .append(r).append("(node) : null;\n");
        sb.append("        }\n\n");
        sb.append("        @Override\n");
        sb.append("        public SyntaxNode syntax() {\n");
        sb.append("            return syntax;\n");
        sb.append("        }\n");

        Set<String> used = new LinkedHashSet<>();
        // Knotenfelder nach Zieltyp gruppieren
        Map<String, List<NodeField>> byTarget = new LinkedHashMap<>();
        for (NodeField f : nodeFields) {
            byTarget.computeIfAbsent(f.target(), k -> new ArrayList<>()).add(f);
        }
        for (Map.Entry<String, List<NodeField>> e : byTarget.entrySet()) {
            String target = e.getKey();
            boolean anyRepeated = e.getValue().stream().anyMatch(NodeField::repeated);
            int index = 0;
            for (NodeField f : e.getValue()) {
                if (f.repeated()) {
                    continue;
                }
                String base = f.label() != null ? f.label()
                        : (index == 0 ? lowerFirst(target) : lowerFirst(target) + (index + 1));
                String name = safeAccessor(base, used);
                sb.append("\n");
                sb.append("        /**\n");
                sb.append("         * Liefert das ").append(index + 1).append(". Kind der Art {@code ").append(target)
                        .append("}").append(f.label() != null ? " (Label {@code " + f.label() + "})" : "")
                        .append(".\n");
                sb.append("         *\n");
                sb.append("         * @return Fassade oder {@code null}, wenn das Kind fehlt\n");
                sb.append("         */\n");
                sb.append("        public ").append(target).append(' ').append(name).append("() {\n");
                sb.append("            return ").append(target).append(".cast(nth(syntax, ").append(kindsConst(target))
                        .append(", ").append(index).append("));\n");
                sb.append("        }\n");
                index++;
            }
            if (anyRepeated) {
                String name = safeAccessor(plural(lowerFirst(target)), used);
                sb.append("\n");
                sb.append("        /**\n");
                sb.append("         * Liefert alle direkten Kinder der Art {@code ").append(target).append("}.\n");
                sb.append("         *\n");
                sb.append("         * @return Fassaden in Quellreihenfolge\n");
                sb.append("         */\n");
                sb.append("        public List<").append(target).append("> ").append(name).append("() {\n");
                sb.append("            List<").append(target).append("> out = new ArrayList<>();\n");
                sb.append("            for (SyntaxNode n : all(syntax, ").append(kindsConst(target)).append(")) {\n");
                sb.append("                out.add(").append(target).append(".cast(n));\n");
                sb.append("            }\n");
                sb.append("            return out;\n");
                sb.append("        }\n");
            }
        }
        // Tokenfelder
        Set<String> seenTokens = new LinkedHashSet<>();
        for (TokenField f : tokenFields) {
            String firstKind = m.token(f.texts().get(0)).kind();
            if (!seenTokens.add(f.label() != null ? "label:" + f.label() : firstKind)) {
                continue;
            }
            String base = f.label() != null ? f.label() : lowerCamelFromScreaming(firstKind);
            String name = safeAccessor(base, used);
            List<String> kinds = new ArrayList<>();
            List<String> docs = new ArrayList<>();
            for (String text : f.texts()) {
                kinds.add("VJavaSyntaxKind." + m.token(text).kind());
                docs.add("<code>'" + docText(text) + "'</code>");
            }
            sb.append("\n");
            sb.append("        /**\n");
            StringBuilder doc = new StringBuilder();
            appendDoc(doc, "        ", "Liefert das erste direkte Token " + String.join(", ", docs)
                    + (f.label() != null ? " (Label {@code " + f.label() + "})" : "") + ".");
            String docBody = doc.toString();
            if (docBody.trim().startsWith("/** ")) {
                sb.append("         * ").append(docBody.trim(), 4, docBody.trim().length() - 3).append("\n");
            } else {
                sb.append(docBody, docBody.indexOf('\n') + 1, docBody.lastIndexOf("         */"));
            }
            sb.append("         *\n");
            sb.append("         * @return Token oder {@code null}\n");
            sb.append("         */\n");
            sb.append("        public SyntaxToken ").append(name).append("() {\n");
            if (kinds.size() == 1) {
                sb.append("            return token(syntax, ").append(kinds.get(0)).append(");\n");
            } else {
                sb.append(wrapList("            return token(syntax, EnumSet.of(", kinds, "));",
                        "                    ")).append('\n');
            }
            sb.append("        }\n");
        }
        sb.append("    }\n\n");
    }

    // =================================================================================================================
    // TextMate
    // =================================================================================================================

    private static String emitTextMate(Model m) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("$schema", "https://raw.githubusercontent.com/martinring/tmlanguage/master/tmlanguage.json");
        root.put("name", "KAGAYAKI vJava");
        root.put("scopeName", "source.vjava");
        root.put("fileTypes", List.of("vjava"));
        root.put("comment", GENERATED_NOTE);
        List<Object> patterns = new ArrayList<>();
        Map<String, Object> repository = new LinkedHashMap<>();

        Map<String, Object> javaBlock = new LinkedHashMap<>();
        javaBlock.put("name", "meta.embedded.block.java.vjava");
        javaBlock.put("begin", "@->\\{");
        javaBlock.put("end", "\\}<<");
        javaBlock.put("patterns", List.of(Map.of("include", "source.java")));
        repository.put("java_block", javaBlock);

        Map<String, Object> comment = new LinkedHashMap<>();
        comment.put("name", "comment.line.vjava");
        comment.put("match", "(#|//).*$");
        repository.put("comment", comment);

        Map<String, Object> dq = new LinkedHashMap<>();
        dq.put("name", "string.quoted.double.vjava");
        dq.put("begin", "\"");
        dq.put("end", "\"|$");
        dq.put("patterns", List.of(ordered("name", "constant.character.escape.vjava", "match", "\\\\.")));
        Map<String, Object> sq = new LinkedHashMap<>();
        sq.put("name", "string.quoted.single.vjava");
        sq.put("begin", "'");
        sq.put("end", "'|$");
        sq.put("patterns", List.of(ordered("name", "constant.character.escape.vjava", "match", "\\\\.")));
        repository.put("string", Map.of("patterns", List.of(dq, sq)));

        Map<String, Object> number = new LinkedHashMap<>();
        number.put("name", "constant.numeric.vjava");
        number.put("match", "\\b[0-9][0-9_]*(\\.[0-9]+)?([eE][+-]?[0-9]+)?");
        repository.put("number", number);

        List<Object> declarations = new ArrayList<>();
        Map<String, List<String>> byScope = new LinkedHashMap<>();
        for (String r : m.nodeRules()) {
            List<String> kws = declarationKeywords(m, m.rules.get(r));
            for (String kw : kws) {
                String scope = DECLARATION_SCOPES.getOrDefault(kw, "entity.name.vjava");
                List<String> list = byScope.computeIfAbsent(scope, k -> new ArrayList<>());
                if (!list.contains(kw)) {
                    list.add(kw);
                }
            }
        }
        for (Map.Entry<String, List<String>> e : byScope.entrySet()) {
            Map<String, Object> decl = new LinkedHashMap<>();
            decl.put("match", "\\b(" + String.join("|", e.getValue()) + ")\\s+([\\p{L}_][\\p{L}\\p{N}_.]*)");
            Map<String, Object> captures = new LinkedHashMap<>();
            captures.put("1", Map.of("name", "keyword.control.vjava"));
            captures.put("2", Map.of("name", e.getKey()));
            decl.put("captures", captures);
            declarations.add(decl);
        }
        repository.put("declaration", Map.of("patterns", declarations));

        List<String> keywords = new ArrayList<>();
        List<String> constants = new ArrayList<>();
        List<String> operators = new ArrayList<>();
        for (TokenDef t : m.tokens.values()) {
            if (t.category.equals("KEYWORD")) {
                (t.text.equals("true") || t.text.equals("false") ? constants : keywords).add(t.text);
            } else if (t.category.equals("PUNCT")) {
                operators.add(t.text);
            }
        }
        operators.sort((a, b) -> b.length() != a.length() ? b.length() - a.length() : a.compareTo(b));
        Map<String, Object> keyword = new LinkedHashMap<>();
        keyword.put("name", "keyword.control.vjava");
        keyword.put("match", "\\b(" + String.join("|", keywords) + ")\\b");
        repository.put("keyword", keyword);
        Map<String, Object> constant = new LinkedHashMap<>();
        constant.put("name", "constant.language.vjava");
        constant.put("match", "\\b(" + String.join("|", constants) + ")\\b");
        repository.put("constant", constant);
        List<String> escapedOps = new ArrayList<>();
        for (String op : operators) {
            escapedOps.add(op.replaceAll("([\\\\^$.|?*+()\\[\\]{}])", "\\\\$1"));
        }
        Map<String, Object> operator = new LinkedHashMap<>();
        operator.put("name", "keyword.operator.vjava");
        operator.put("match", String.join("|", escapedOps));
        repository.put("operator", operator);

        Map<String, Object> javaImport = new LinkedHashMap<>();
        javaImport.put("match", "^\\s*(@Java)\\s+(import)\\b");
        Map<String, Object> javaImportCaptures = new LinkedHashMap<>();
        javaImportCaptures.put("1", Map.of("name", "storage.type.annotation.vjava"));
        javaImportCaptures.put("2", Map.of("name", "keyword.control.import.vjava"));
        javaImport.put("captures", javaImportCaptures);
        repository.put("java_import", javaImport);

        for (String key : List.of("java_block", "java_import", "color", "comment", "string", "declaration",
                "keyword", "constant",
                "number", "operator")) {
            patterns.add(Map.of("include", "#" + key));
        }
        TextMateGrammarEmitter.embedLanguages(repository);
        root.put("patterns", patterns);
        root.put("repository", repository);
        return PRETTY_GSON.toJson(root) + "\n";
    }

    /** Schlüsselwörter, die in einer Regel unmittelbar vor {@code Name}/{@code Path} stehen. */
    private static List<String> declarationKeywords(Model m, Rhs rhs) {
        List<String> out = new ArrayList<>();
        if (!(rhs instanceof Seq seq)) {
            return out;
        }
        List<Rhs> items = seq.items();
        for (int i = 0; i + 1 < items.size(); i++) {
            List<String> kws = keywordsOf(m, items.get(i));
            Rhs next = items.get(i + 1);
            if (next instanceof Labeled l) {
                next = l.inner();
            }
            if (!kws.isEmpty() && next instanceof Ref ref && (ref.name().equals("Name") || ref.name().equals("Path"))) {
                out.addAll(kws);
            }
        }
        return out;
    }

    private static List<String> keywordsOf(Model m, Rhs r) {
        List<String> out = new ArrayList<>();
        if (r instanceof Tok t && !m.isNamedToken(t.text()) && t.text().matches("[a-z_]+")) {
            out.add(t.text());
        } else if (r instanceof Alt a) {
            for (Rhs i : a.items()) {
                if (!(i instanceof Tok t) || m.isNamedToken(t.text()) || !t.text().matches("[a-z_]+")) {
                    return List.of();
                }
                out.add(t.text());
            }
        }
        return out;
    }

    // =================================================================================================================
    // Tree-sitter
    // =================================================================================================================

    private static String emitTreeSitter(Model m) {
        StringBuilder sb = new StringBuilder();
        sb.append("// ").append(GENERATED_NOTE).append("\n");
        sb.append("// Einrückung (Block), Zeilenenden und Java-Blöcke liefert ein externer Scanner.\n");
        sb.append("module.exports = grammar({\n");
        sb.append("  name: 'vjava',\n\n");
        sb.append("  extras: $ => [/[ \\t\\f]/, $.comment, $._newline],\n\n");
        sb.append("  externals: $ => [$._newline, $._indent, $._dedent, $.java_block],\n\n");
        sb.append("  word: $ => $.ident,\n\n");
        sb.append("  rules: {\n");
        List<String> entries = new ArrayList<>();
        for (Map.Entry<String, Rhs> e : m.rules.entrySet()) {
            String rule = e.getKey();
            String name = (m.isCategory(rule) ? "_" : "") + snake(rule);
            String body;
            if (rule.equals("Block")) {
                body = "seq($._indent, repeat($._item), $._dedent)";
            } else {
                body = ts(m, e.getValue());
                if (isLeftRecursive(m, rule, e.getValue())) {
                    body = rule.equals("LambdaExpr") ? "prec.right(0, " + body + ")" : "prec.left(1, " + body + ")";
                }
            }
            entries.add("    " + name + ": $ => " + body);
        }
        for (TokenDef t : m.tokens.values()) {
            String def = TREE_SITTER_TOKENS.get(t.text);
            if (def != null) {
                entries.add("    " + t.text + ": $ => " + def);
            }
        }
        sb.append(String.join(",\n\n", entries)).append(",\n");
        sb.append("  },\n");
        sb.append("});\n");
        return sb.toString();
    }

    private static boolean isLeftRecursive(Model m, String rule, Rhs rhs) {
        if (!(rhs instanceof Seq seq)) {
            return false;
        }
        Rhs first = seq.items().get(0);
        if (first instanceof Labeled l) {
            first = l.inner();
        }
        return first instanceof Ref ref && m.isCategory(ref.name()) && m.concreteRules(ref.name()).contains(rule);
    }

    private static String ts(Model m, Rhs r) {
        return switch (r) {
            case Ref ref -> "$." + (m.isCategory(ref.name()) ? "_" : "") + snake(ref.name());
            case Tok t -> m.isNamedToken(t.text()) ? "$." + t.text() : jsString(t.text());
            case Seq s -> "seq(" + tsList(m, s.items()) + ")";
            case Alt a -> "choice(" + tsList(m, a.items()) + ")";
            case Opt o -> "optional(" + ts(m, o.inner()) + ")";
            case Rep rep -> "repeat(" + ts(m, rep.inner()) + ")";
            case Labeled l -> "field(" + jsString(l.label()) + ", " + ts(m, l.inner()) + ")";
        };
    }

    private static String tsList(Model m, List<Rhs> items) {
        List<String> parts = new ArrayList<>();
        for (Rhs i : items) {
            parts.add(ts(m, i));
        }
        return String.join(", ", parts);
    }
}
