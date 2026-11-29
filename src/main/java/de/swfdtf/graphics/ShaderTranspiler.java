package de.swfdtf.graphics;

import de.swfdtf.math.JumpFloodSDF2D;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shader-Cross-Compiler-Pipeline ({@code #1426}): einheitliche GLSL-4.50-Quellen (sowie {@code .vjava}-Shader-
 * Blöcke) werden verlustfrei nach OpenGL Core und Vulkan-GLSL (Eingabe für {@code shaderc}/{@code glslc} →
 * SPIR-V) übersetzt, für Vertex-, Fragment- und Compute-Stufen.
 *
 * <p>Die Referenz-Implementierung arbeitet als deterministische Token-Transformation in reinem Java:</p>
 * <ul>
 *   <li><b>Vereinheitlichen</b> ({@link #unify(String)}): beliebiger Dialekt → {@code #version 450 core}
 *       (bzw. 460 bei {@code gl_BaseInstance}/{@code gl_DrawID}); von dieser Klasse erzeugte
 *       {@code #pragma kagayaki_*}-Annotationen werden zurückgespielt.</li>
 *   <li><b>OpenGL Core</b>: kleinste ausreichende Version (330/400/430/460); was die Zielversion nicht kennt
 *       ({@code binding} unter 420, Varying-{@code location} unter 410), wird entfernt und als
 *       {@code #pragma kagayaki_layout} festgehalten (zugleich die Sampler-Unit-Tabelle für die Engine).</li>
 *   <li><b>Vulkan</b>: lose Uniforms werden an Ort und Stelle durch Platzhalter ersetzt und in einen
 *       {@code std140}-Block {@code KagayakiGlobals<Stufe>} verschoben, Sampler/Blöcke erhalten programmweit
 *       eindeutige {@code set}/{@code binding}, Ein-/Ausgaben {@code location}s (Varyings programmweit nach Namen),
 *       {@code gl_VertexID}/{@code gl_InstanceID} werden auf {@code gl_VertexIndex}/
 *       {@code (gl_InstanceIndex - gl_BaseInstance)} abgebildet; alles Hinzugefügte wird per
 *       {@code #pragma kagayaki_strip}/{@code kagayaki_global} annotiert.</li>
 * </ul>
 * <p>„Verlustfrei“ heißt: {@code unify(lower(U, Ziel))} ist kanonisch identisch zu {@code U}, und für
 * GLSL-330-Quellen reproduziert das OpenGL-Ziel die Quelle tokengenau. {@link #roundTrip(ProgramSource)} prüft
 * das zusammen mit Ziel-Validierung und Determinismus (SHA-256 zweier Läufe); der CLI-Validator
 * {@link ShaderValidatorCli} liefert darauf Exit-Code 0/1. Die echten Werkzeuge {@code glslc} und
 * {@code spirv-cross} sind über {@link ExternalToolchain} optional angebunden.</p>
 */
public final class ShaderTranspiler {

    /** Shader-Stufe. */
    public enum Stage {
        /** Vertex-Shader. */
        VERTEX("vert"),
        /** Fragment-Shader. */
        FRAGMENT("frag"),
        /** Compute-Shader. */
        COMPUTE("comp");

        private final String extension;

        Stage(String extension) {
            this.extension = extension;
        }

        /**
         * Liefert die übliche Dateiendung ({@code glslc -fshader-stage}).
         *
         * @return Endung ohne Punkt
         */
        public String extension() {
            return extension;
        }
    }

    /** Zielplattform. */
    public enum Target {
        /** OpenGL Core Profile (330–460). */
        OPENGL_CORE,
        /** Vulkan-GLSL 450/460 als Eingabe für SPIR-V. */
        VULKAN
    }

    /**
     * Eine Shader-Stufe als Quelltext.
     *
     * @param name  Name
     * @param stage Stufe
     * @param glsl  Quelltext (beliebiger unterstützter Dialekt)
     */
    public record StageSource(String name, Stage stage, String glsl) {

        /**
         * Prüft die Felder.
         *
         * @param name  Name
         * @param stage Stufe
         * @param glsl  Quelltext
         */
        public StageSource {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(stage, "stage");
            Objects.requireNonNull(glsl, "glsl");
        }
    }

    /**
     * Ein Programm aus einer oder mehreren Stufen (gemeinsame Bindings und Varying-Locations).
     *
     * @param name   Programmname
     * @param stages Stufen
     */
    public record ProgramSource(String name, List<StageSource> stages) {

        /**
         * Kopiert die Stufenliste.
         *
         * @param name   Programmname
         * @param stages Stufen
         */
        public ProgramSource {
            stages = List.copyOf(stages);
        }
    }

    /**
     * Übersetzte Stufe.
     *
     * @param name    Name
     * @param stage   Stufe
     * @param target  Ziel
     * @param glsl    erzeugter Quelltext ({@code \n}-Zeilenenden)
     * @param sha256  SHA-256 des Quelltexts (hex)
     */
    public record CompiledStage(String name, Stage stage, Target target, String glsl, String sha256) {
    }

    /**
     * Ergebnis einer Round-Trip-Prüfung.
     *
     * @param program Programmname
     * @param outputs übersetzte Stufen beider Ziele
     * @param errors  Fehler (leer = bestanden)
     */
    public record RoundTripReport(String program, List<CompiledStage> outputs, List<String> errors) {

        /**
         * Kopiert die Listen.
         *
         * @param program Programmname
         * @param outputs übersetzte Stufen
         * @param errors  Fehler
         */
        public RoundTripReport {
            outputs = List.copyOf(outputs);
            errors = List.copyOf(errors);
        }

        /**
         * Prüft, ob der Round-Trip fehlerfrei war.
         *
         * @return {@code true} ohne Fehler
         */
        public boolean ok() {
            return errors.isEmpty();
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Tokenizer und Struktur
    // ---------------------------------------------------------------------------------------------------------

    private enum Kind {
        PP,
        WORD,
        PUNCT
    }

    private record Token(Kind kind, String text) {
    }

    private static final String[] MULTI_PUNCT = {
        "<<=", ">>=", "++", "--", "<<", ">>", "<=", ">=", "==", "!=", "&&", "||", "^^",
        "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^="
    };

    private static final List<String> QUALIFIER_ORDER = List.of(
            "invariant", "precise", "flat", "smooth", "noperspective", "centroid", "sample", "patch",
            "const", "in", "out", "inout", "uniform", "buffer", "shared",
            "coherent", "volatile", "restrict", "readonly", "writeonly", "highp", "mediump", "lowp");

    private static final Set<String> STORAGE = Set.of("in", "out", "uniform", "buffer");
    private static final Set<String> NAME_TERMINATORS = Set.of("[", "=", ";", ",");
    private static final String GLOBALS_BLOCK = "KagayakiGlobals";
    private static final String PRAGMA_PREFIX = "#pragma kagayaki_";

    /** Interface-Deklaration auf oberster Ebene. */
    private static final class Decl {
        final LinkedHashMap<String, String> layout = new LinkedHashMap<>();
        final List<String> qualifiers = new ArrayList<>();
        final List<Token> body = new ArrayList<>();
        String storage;
        String name;
        boolean block;

        boolean opaque() {
            if (block || body.isEmpty()) {
                return false;
            }
            String type = body.get(0).text();
            return type.startsWith("sampler") || type.startsWith("isampler") || type.startsWith("usampler")
                    || type.startsWith("image") || type.startsWith("iimage") || type.startsWith("uimage")
                    || type.startsWith("texture") || type.equals("atomic_uint") || type.startsWith("subpassInput");
        }

        boolean looseUniform() {
            return "uniform".equals(storage) && !block && !opaque() && name != null;
        }

        boolean movableUniform() {
            return looseUniform() && layout.isEmpty();
        }

        List<Token> render() {
            List<Token> out = new ArrayList<>();
            if (!layout.isEmpty()) {
                out.add(new Token(Kind.WORD, "layout"));
                out.add(new Token(Kind.PUNCT, "("));
                boolean first = true;
                for (Map.Entry<String, String> e : sortedLayout()) {
                    if (!first) {
                        out.add(new Token(Kind.PUNCT, ","));
                    }
                    first = false;
                    out.add(new Token(Kind.WORD, e.getKey()));
                    if (e.getValue() != null) {
                        out.add(new Token(Kind.PUNCT, "="));
                        out.add(new Token(Kind.WORD, e.getValue()));
                    }
                }
                out.add(new Token(Kind.PUNCT, ")"));
            }
            List<String> q = new ArrayList<>(qualifiers);
            q.sort(Comparator.comparingInt(ShaderTranspiler::qualifierRank));
            for (String s : q) {
                out.add(new Token(Kind.WORD, s));
            }
            out.addAll(body);
            out.add(new Token(Kind.PUNCT, ";"));
            return out;
        }

        private List<Map.Entry<String, String>> sortedLayout() {
            List<Map.Entry<String, String>> entries = new ArrayList<>(layout.entrySet());
            entries.sort(Map.Entry.comparingByKey());
            return entries;
        }
    }

    /** Element oberster Ebene: Präprozessorzeile oder Anweisung (ggf. als Deklaration verstanden). */
    private static final class Item {
        String pp;
        List<Token> tokens;
        Decl decl;

        static Item pp(String line) {
            Item i = new Item();
            i.pp = line;
            return i;
        }

        static Item statement(List<Token> tokens) {
            Item i = new Item();
            i.tokens = tokens;
            i.decl = parseDecl(tokens);
            return i;
        }

        List<Token> tokens() {
            return decl != null ? decl.render() : tokens;
        }
    }

    private static int qualifierRank(String q) {
        int i = QUALIFIER_ORDER.indexOf(q);
        return i < 0 ? QUALIFIER_ORDER.size() : i;
    }

    private static List<Token> tokenize(String src) {
        List<Token> out = new ArrayList<>();
        String s = src.replace("\r\n", "\n").replace('\r', '\n');
        int n = s.length();
        int i = 0;
        boolean lineStart = true;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\n') {
                lineStart = true;
                i++;
                continue;
            }
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') {
                while (i < n && s.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
                int end = s.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
                continue;
            }
            if (c == '#' && lineStart) {
                int end = s.indexOf('\n', i);
                end = end < 0 ? n : end;
                String line = s.substring(i, end);
                int comment = line.indexOf("//");
                if (comment >= 0) {
                    line = line.substring(0, comment);
                }
                out.add(new Token(Kind.PP, line.trim().replaceAll("\\s+", " ")));
                i = end;
                continue;
            }
            lineStart = false;
            if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < n && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_')) {
                    i++;
                }
                out.add(new Token(Kind.WORD, s.substring(start, i)));
                continue;
            }
            if (Character.isDigit(c) || (c == '.' && i + 1 < n && Character.isDigit(s.charAt(i + 1)))) {
                int start = i;
                while (i < n) {
                    char d = s.charAt(i);
                    if (Character.isLetterOrDigit(d) || d == '.') {
                        i++;
                    } else if ((d == '+' || d == '-') && (s.charAt(i - 1) == 'e' || s.charAt(i - 1) == 'E')
                            && !s.substring(start, i).startsWith("0x")) {
                        i++;
                    } else {
                        break;
                    }
                }
                out.add(new Token(Kind.WORD, s.substring(start, i)));
                continue;
            }
            String punct = String.valueOf(c);
            for (String m : MULTI_PUNCT) {
                if (s.startsWith(m, i)) {
                    punct = m;
                    break;
                }
            }
            out.add(new Token(Kind.PUNCT, punct));
            i += punct.length();
        }
        return out;
    }

    private static List<Item> parse(String src) {
        List<Token> tokens = tokenize(src);
        List<Item> items = new ArrayList<>();
        List<Token> current = new ArrayList<>();
        int depth = 0;
        boolean function = false;
        for (int i = 0; i < tokens.size(); i++) {
            Token t = tokens.get(i);
            if (t.kind() == Kind.PP && depth == 0 && current.isEmpty()) {
                items.add(Item.pp(t.text()));
                continue;
            }
            current.add(t);
            if (t.text().equals("{")) {
                if (depth == 0 && current.size() >= 2 && current.get(current.size() - 2).text().equals(")")) {
                    function = true;
                }
                depth++;
            } else if (t.text().equals("}")) {
                depth--;
                if (depth < 0) {
                    throw new IllegalArgumentException("Unerwartete '}'");
                }
                if (depth == 0 && function) {
                    items.add(Item.statement(current));
                    current = new ArrayList<>();
                    function = false;
                }
            } else if (t.text().equals(";") && depth == 0) {
                items.add(Item.statement(current));
                current = new ArrayList<>();
            }
        }
        if (depth != 0 || !current.isEmpty()) {
            throw new IllegalArgumentException(
                    "Unvollständige Anweisung am Dateiende (offene Klammer oder fehlendes ';')");
        }
        return items;
    }

    private static Decl parseDecl(List<Token> tokens) {
        if (tokens.isEmpty() || !tokens.get(tokens.size() - 1).text().equals(";")) {
            return null;
        }
        Decl d = new Decl();
        int i = 0;
        int end = tokens.size() - 1;
        while (i < end) {
            String t = tokens.get(i).text();
            if (t.equals("layout") && i + 1 < end && tokens.get(i + 1).text().equals("(")) {
                i = parseLayout(tokens, i + 2, d.layout);
            } else if (QUALIFIER_ORDER.contains(t)) {
                d.qualifiers.add(t);
                i++;
            } else {
                break;
            }
        }
        for (String q : d.qualifiers) {
            if (STORAGE.contains(q)) {
                d.storage = q;
                break;
            }
        }
        if (d.storage == null) {
            return null;
        }
        d.body.addAll(tokens.subList(i, end));
        if (d.body.isEmpty()) {
            return d;
        }
        if (d.body.size() >= 2 && d.body.get(0).kind() == Kind.WORD && d.body.get(1).text().equals("{")) {
            d.block = true;
            d.name = d.body.get(0).text();
            return d;
        }
        for (Token t : d.body) {
            if (NAME_TERMINATORS.contains(t.text())) {
                break;
            }
            if (t.kind() == Kind.WORD) {
                d.name = t.text();
            }
        }
        return d;
    }

    private static int parseLayout(List<Token> tokens, int start, Map<String, String> layout) {
        int i = start;
        while (i < tokens.size() && !tokens.get(i).text().equals(")")) {
            String key = tokens.get(i).text();
            i++;
            String value = null;
            if (tokens.get(i).text().equals("=")) {
                StringBuilder v = new StringBuilder();
                i++;
                while (!tokens.get(i).text().equals(",") && !tokens.get(i).text().equals(")")) {
                    v.append(tokens.get(i).text());
                    i++;
                }
                value = v.toString();
            }
            layout.put(key, value);
            if (tokens.get(i).text().equals(",")) {
                i++;
            }
        }
        return i + 1;
    }

    private static String render(List<Item> items) {
        StringBuilder sb = new StringBuilder();
        int indent = 0;
        for (Item item : items) {
            if (item.pp != null) {
                sb.append(item.pp).append('\n');
                continue;
            }
            List<Token> toks = item.tokens();
            boolean lineStart = true;
            int paren = 0;
            String prev = null;
            for (int k = 0; k < toks.size(); k++) {
                String t = toks.get(k).text();
                if (toks.get(k).kind() == Kind.PP) {
                    sb.append(lineStart ? "" : "\n").append(t).append('\n');
                    lineStart = true;
                    prev = null;
                    continue;
                }
                if (t.equals("}")) {
                    indent--;
                    if (!lineStart) {
                        sb.append('\n');
                        lineStart = true;
                    }
                }
                if (lineStart) {
                    sb.append("    ".repeat(Math.max(0, indent)));
                } else if (needsSpace(prev, t)) {
                    sb.append(' ');
                }
                sb.append(t);
                lineStart = false;
                if (t.equals("(")) {
                    paren++;
                } else if (t.equals(")")) {
                    paren--;
                }
                String next = k + 1 < toks.size() ? toks.get(k + 1).text() : null;
                if (t.equals("{")) {
                    indent++;
                    sb.append('\n');
                    lineStart = true;
                } else if (t.equals("}") && !";".equals(next)) {
                    sb.append('\n');
                    lineStart = true;
                } else if (t.equals(";") && paren == 0) {
                    sb.append('\n');
                    lineStart = true;
                }
                prev = t;
            }
            if (!lineStart) {
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    private static boolean needsSpace(String prev, String t) {
        if (prev == null) {
            return false;
        }
        if (t.equals(";") || t.equals(",") || t.equals(")") || t.equals("]") || t.equals(".")
                || prev.equals("(") || prev.equals("[") || prev.equals(".")) {
            return false;
        }
        boolean prevWord = Character.isLetterOrDigit(prev.charAt(prev.length() - 1)) || prev.endsWith("_");
        if ((t.equals("(") || t.equals("[")) && (prevWord || prev.equals("]") || prev.equals(")"))) {
            return isKeywordBeforeParen(prev);
        }
        return true;
    }

    private static boolean isKeywordBeforeParen(String prev) {
        return prev.equals("if") || prev.equals("for") || prev.equals("while") || prev.equals("switch")
                || prev.equals("return");
    }

    // ---------------------------------------------------------------------------------------------------------
    // Vereinheitlichen
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Überführt eine Quelle beliebigen unterstützten Dialekts (GLSL 330–460, Vulkan-GLSL, Ausgaben dieser Klasse)
     * in die kanonische, einheitliche GLSL-4.50/4.60-Form.
     *
     * @param glsl Quelltext
     * @return kanonischer einheitlicher Quelltext
     * @throws IllegalArgumentException bei strukturell defektem Quelltext
     */
    public static String unify(String glsl) {
        return render(unifyItems(glsl));
    }

    private static List<Item> unifyItems(String glsl) {
        List<Item> items = parse(glsl);
        Map<String, List<Token>> globals = new HashMap<>();
        for (Item item : items) {
            if (item.decl != null && item.decl.block && item.decl.name.startsWith(GLOBALS_BLOCK)) {
                globals.putAll(blockMembers(item.decl));
            }
        }
        List<Item> out = new ArrayList<>();
        List<String[]> strips = new ArrayList<>();
        List<String[]> adds = new ArrayList<>();
        for (Item item : items) {
            if (item.pp != null && item.pp.startsWith(PRAGMA_PREFIX)) {
                String[] parts = item.pp.substring(PRAGMA_PREFIX.length()).split(" ");
                switch (parts[0]) {
                    case "global" -> {
                        List<Token> member = globals.get(parts[1]);
                        if (member == null) {
                            throw new IllegalArgumentException("Globales Uniform fehlt im Block: " + parts[1]);
                        }
                        List<Token> decl = new ArrayList<>();
                        decl.add(new Token(Kind.WORD, "uniform"));
                        decl.addAll(member);
                        out.add(Item.statement(decl));
                    }
                    case "strip" -> strips.add(parts);
                    case "layout" -> adds.add(parts);
                    default -> throw new IllegalArgumentException("Unbekanntes Pragma: " + item.pp);
                }
                continue;
            }
            if (item.decl != null && item.decl.block && item.decl.name.startsWith(GLOBALS_BLOCK)) {
                continue;
            }
            out.add(item);
        }
        for (String[] s : strips) {
            Decl d = findDecl(out, s[1], s.length > 3 ? s[3] : null);
            d.layout.remove(s[2]);
        }
        for (String[] a : adds) {
            Decl d = findDecl(out, a[1], a.length > 4 ? a[4] : null);
            d.layout.put(a[2], a[3]);
        }
        for (Item item : out) {
            if (item.tokens != null) {
                if (item.decl != null) {
                    replaceBuiltinsToGl(item.decl.body);
                } else {
                    replaceBuiltinsToGl(item.tokens);
                }
            }
        }
        setVersion(out, "#version " + unifiedVersion(out) + " core");
        return out;
    }

    private static Map<String, List<Token>> blockMembers(Decl block) {
        Map<String, List<Token>> members = new LinkedHashMap<>();
        List<Token> body = block.body;
        int i = 2;
        List<Token> current = new ArrayList<>();
        while (i < body.size() && !body.get(i).text().equals("}")) {
            current.add(body.get(i));
            if (body.get(i).text().equals(";")) {
                Decl probe = parseDecl(withUniform(current));
                members.put(probe.name, new ArrayList<>(current));
                current = new ArrayList<>();
            }
            i++;
        }
        return members;
    }

    private static List<Token> withUniform(List<Token> member) {
        List<Token> t = new ArrayList<>();
        t.add(new Token(Kind.WORD, "uniform"));
        t.addAll(member);
        return t;
    }

    private static Decl findDecl(List<Item> items, String name, String storage) {
        for (Item item : items) {
            if (item.decl != null && name.equals(item.decl.name)
                    && (storage == null || storage.equals(item.decl.storage))) {
                return item.decl;
            }
        }
        throw new IllegalArgumentException("Pragma verweist auf unbekannte Deklaration: " + name);
    }

    private static void replaceBuiltinsToGl(List<Token> tokens) {
        for (int i = 0; i < tokens.size(); i++) {
            String t = tokens.get(i).text();
            if (t.equals("gl_VertexIndex")) {
                tokens.set(i, new Token(Kind.WORD, "gl_VertexID"));
            } else if (t.equals("(") && i + 4 < tokens.size() && tokens.get(i + 1).text().equals("gl_InstanceIndex")
                    && tokens.get(i + 2).text().equals("-") && tokens.get(i + 3).text().equals("gl_BaseInstance")
                    && tokens.get(i + 4).text().equals(")")) {
                tokens.subList(i, i + 5).clear();
                tokens.add(i, new Token(Kind.WORD, "gl_InstanceID"));
            }
        }
    }

    private static void setVersion(List<Item> items, String line) {
        for (Item item : items) {
            if (item.pp != null && item.pp.startsWith("#version")) {
                item.pp = line;
                return;
            }
        }
        items.add(0, Item.pp(line));
    }

    private static boolean containsWord(List<Item> items, Set<String> words) {
        for (Item item : items) {
            if (item.tokens != null) {
                for (Token t : item.tokens()) {
                    if (words.contains(t.text())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static final Set<String> GL460_WORDS = Set.of("gl_BaseInstance", "gl_BaseVertex", "gl_DrawID");
    private static final Set<String> GL430_WORDS = Set.of("imageLoad", "imageStore", "imageAtomicAdd", "std430",
            "local_size_x", "shared", "barrier", "memoryBarrier", "memoryBarrierShared", "groupMemoryBarrier",
            "gl_GlobalInvocationID", "gl_LocalInvocationID", "gl_WorkGroupID");
    private static final Set<String> GL400_WORDS = Set.of("packUnorm4x8", "unpackUnorm4x8", "packSnorm4x8",
            "unpackSnorm4x8", "fma", "bitfieldExtract", "bitfieldInsert", "findLSB", "findMSB", "textureGather",
            "double", "dvec2", "dvec3", "dvec4", "uaddCarry", "usubBorrow");

    private static int unifiedVersion(List<Item> items) {
        return containsWord(items, GL460_WORDS) ? 460 : 450;
    }

    private static int requiredGlVersion(List<Item> items, Stage stage) {
        if (containsWord(items, GL460_WORDS)) {
            return 460;
        }
        boolean buffers = false;
        for (Item item : items) {
            if (item.decl != null && ("buffer".equals(item.decl.storage)
                    || item.decl.opaque() && item.decl.body.get(0).text().contains("image")
                    || item.decl.looseUniform() && item.decl.layout.containsKey("location"))) {
                buffers = true;
            }
        }
        if (stage == Stage.COMPUTE || buffers || containsWord(items, GL430_WORDS)) {
            return 430;
        }
        return containsWord(items, GL400_WORDS) ? 400 : 330;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Absenken auf ein Ziel
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Übersetzt eine einzelne Stufe (Programm aus einer Stufe).
     *
     * @param source Stufe
     * @param target Ziel
     * @return übersetzte Stufe
     */
    public static CompiledStage compile(StageSource source, Target target) {
        return compile(new ProgramSource(source.name(), List.of(source)), target).get(0);
    }

    /**
     * Übersetzt ein Programm deterministisch für ein Ziel.
     *
     * @param program Programm
     * @param target  Ziel
     * @return übersetzte Stufen in Eingabereihenfolge
     * @throws IllegalArgumentException bei strukturell defektem Quelltext
     */
    public static List<CompiledStage> compile(ProgramSource program, Target target) {
        List<StageSource> ordered = new ArrayList<>(program.stages());
        ordered.sort(Comparator.comparingInt(s -> s.stage().ordinal()));
        Map<StageSource, CompiledStage> results = new HashMap<>();
        Map<String, Integer> bindings = new HashMap<>();
        Set<Integer> usedBindings = new HashSet<>();
        Map<String, Integer> varyings = new HashMap<>();
        List<List<Item>> unified = new ArrayList<>();
        for (StageSource s : ordered) {
            List<Item> items = unifyItems(s.glsl());
            unified.add(items);
            for (Item item : items) {
                if (item.decl != null && item.decl.layout.get("binding") != null) {
                    usedBindings.add(Integer.parseInt(item.decl.layout.get("binding")));
                    bindings.put(item.decl.name, Integer.parseInt(item.decl.layout.get("binding")));
                }
            }
        }
        for (int k = 0; k < ordered.size(); k++) {
            StageSource s = ordered.get(k);
            List<Item> items = unified.get(k);
            String glsl = target == Target.OPENGL_CORE
                    ? lowerGl(items, s.stage())
                    : lowerVulkan(items, s.stage(), bindings, usedBindings, varyings);
            results.put(s, new CompiledStage(s.name(), s.stage(), target, glsl, sha256(glsl)));
        }
        List<CompiledStage> out = new ArrayList<>();
        for (StageSource s : program.stages()) {
            out.add(results.get(s));
        }
        return out;
    }

    private static String lowerGl(List<Item> items, Stage stage) {
        int version = requiredGlVersion(items, stage);
        List<Item> pragmas = new ArrayList<>();
        for (Item item : items) {
            Decl d = item.decl;
            if (d == null || d.name == null) {
                continue;
            }
            if (version < 420 && d.layout.containsKey("binding")) {
                pragmas.add(Item.pp(PRAGMA_PREFIX + "layout " + d.name + " binding " + d.layout.remove("binding")
                        + " " + d.storage));
            }
            if (version < 410 && isVarying(d, stage) && d.layout.containsKey("location")) {
                pragmas.add(Item.pp(PRAGMA_PREFIX + "layout " + d.name + " location "
                        + d.layout.remove("location") + " " + d.storage));
            }
        }
        setVersion(items, "#version " + version + " core");
        items.addAll(1, pragmas);
        return render(items);
    }

    private static boolean isVarying(Decl d, Stage stage) {
        return !d.block && (stage == Stage.VERTEX && "out".equals(d.storage)
                || stage == Stage.FRAGMENT && "in".equals(d.storage));
    }

    private static String lowerVulkan(List<Item> items, Stage stage, Map<String, Integer> bindings,
                                      Set<Integer> usedBindings, Map<String, Integer> varyings) {
        List<Item> pragmas = new ArrayList<>();
        List<List<Token>> members = new ArrayList<>();
        int firstGlobal = -1;
        Set<Integer> usedLocationsIn = new HashSet<>();
        Set<Integer> usedLocationsOut = new HashSet<>();
        for (Item item : items) {
            Decl d = item.decl;
            if (d != null && d.name != null && !d.block && d.layout.get("location") != null) {
                ("in".equals(d.storage) ? usedLocationsIn : usedLocationsOut)
                        .add(Integer.parseInt(d.layout.get("location")));
            }
        }
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            Decl d = item.decl;
            if (d == null || d.name == null) {
                continue;
            }
            if (d.movableUniform()) {
                List<Token> member = new ArrayList<>();
                List<String> q = new ArrayList<>(d.qualifiers);
                q.remove("uniform");
                q.sort(Comparator.comparingInt(ShaderTranspiler::qualifierRank));
                for (String s : q) {
                    member.add(new Token(Kind.WORD, s));
                }
                member.addAll(d.body);
                member.add(new Token(Kind.PUNCT, ";"));
                members.add(member);
                items.set(i, Item.pp(PRAGMA_PREFIX + "global " + d.name));
                if (firstGlobal < 0) {
                    firstGlobal = i;
                }
                continue;
            }
            if ("uniform".equals(d.storage) || "buffer".equals(d.storage)) {
                if (!d.layout.containsKey("binding")) {
                    Integer b = bindings.get(d.name);
                    if (b == null) {
                        b = nextFree(usedBindings);
                        bindings.put(d.name, b);
                    }
                    d.layout.put("binding", String.valueOf(b));
                    pragmas.add(Item.pp(PRAGMA_PREFIX + "strip " + d.name + " binding " + d.storage));
                }
                if (!d.layout.containsKey("set")) {
                    d.layout.put("set", "0");
                    pragmas.add(Item.pp(PRAGMA_PREFIX + "strip " + d.name + " set " + d.storage));
                }
            } else if (("in".equals(d.storage) || "out".equals(d.storage)) && !d.block
                    && !d.layout.containsKey("location")) {
                int loc;
                if (isVarying(d, stage)) {
                    Integer known = varyings.get(d.name);
                    Set<Integer> used = stage == Stage.VERTEX ? usedLocationsOut : usedLocationsIn;
                    loc = known != null && !used.contains(known) ? known : nextFree(used);
                    used.add(loc);
                    varyings.putIfAbsent(d.name, loc);
                } else {
                    loc = nextFree("in".equals(d.storage) ? usedLocationsIn : usedLocationsOut);
                    ("in".equals(d.storage) ? usedLocationsIn : usedLocationsOut).add(loc);
                }
                d.layout.put("location", String.valueOf(loc));
                pragmas.add(Item.pp(PRAGMA_PREFIX + "strip " + d.name + " location " + d.storage));
            } else if (isVarying(d, stage) && d.layout.get("location") != null) {
                varyings.putIfAbsent(d.name, Integer.parseInt(d.layout.get("location")));
            }
        }
        if (firstGlobal >= 0) {
            String blockName = GLOBALS_BLOCK + stage.name().charAt(0)
                    + stage.name().substring(1).toLowerCase(Locale.ROOT);
            Integer b = bindings.get(blockName);
            if (b == null) {
                b = nextFree(usedBindings);
                bindings.put(blockName, b);
            }
            List<Token> block = new ArrayList<>();
            for (String t : new String[]{"layout", "(", "binding", "=", String.valueOf(b), ",", "set", "=", "0",
                ",", "std140", ")", "uniform", blockName, "{"}) {
                block.add(new Token(Character.isLetterOrDigit(t.charAt(0)) ? Kind.WORD : Kind.PUNCT, t));
            }
            for (List<Token> m : members) {
                block.addAll(m);
            }
            block.add(new Token(Kind.PUNCT, "}"));
            block.add(new Token(Kind.PUNCT, ";"));
            items.add(firstGlobal, Item.statement(block));
        }
        boolean instance = false;
        for (Item item : items) {
            if (item.tokens == null) {
                continue;
            }
            List<Token> toks = item.decl != null ? item.decl.body : item.tokens;
            for (int i = 0; i < toks.size(); i++) {
                String t = toks.get(i).text();
                if (t.equals("gl_VertexID")) {
                    toks.set(i, new Token(Kind.WORD, "gl_VertexIndex"));
                } else if (t.equals("gl_InstanceID")) {
                    toks.set(i, new Token(Kind.PUNCT, ")"));
                    toks.add(i, new Token(Kind.WORD, "gl_BaseInstance"));
                    toks.add(i, new Token(Kind.PUNCT, "-"));
                    toks.add(i, new Token(Kind.WORD, "gl_InstanceIndex"));
                    toks.add(i, new Token(Kind.PUNCT, "("));
                    instance = true;
                    i += 4;
                }
            }
        }
        int version = instance || containsWord(items, GL460_WORDS) ? 460 : 450;
        setVersion(items, "#version " + version);
        items.addAll(1, pragmas);
        return render(items);
    }

    private static int nextFree(Set<Integer> used) {
        int b = 0;
        while (used.contains(b)) {
            b++;
        }
        used.add(b);
        return b;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Validierung und Round-Trip
    // ---------------------------------------------------------------------------------------------------------

    private static final Pattern VERSION = Pattern.compile("#version (\\d+)( core| es)?");

    /**
     * Validiert übersetzte Stufen eines Programms gegen die Regeln ihres Ziels.
     *
     * @param program übersetzte Stufen eines Programms (gleiches Ziel)
     * @return Fehlermeldungen (leer = gültig)
     */
    public static List<String> validate(List<CompiledStage> program) {
        List<String> errors = new ArrayList<>();
        Map<String, String> bindingOwner = new HashMap<>();
        Set<String> vertexOutputs = null;
        List<CompiledStage> ordered = new ArrayList<>(program);
        ordered.sort(Comparator.comparingInt(c -> c.stage().ordinal()));
        for (CompiledStage c : ordered) {
            String where = c.name() + "/" + c.stage().extension() + "/" + c.target();
            List<Item> items;
            try {
                items = parse(c.glsl());
            } catch (IllegalArgumentException e) {
                errors.add(where + ": " + e.getMessage());
                continue;
            }
            if (items.isEmpty() || items.get(0).pp == null || !items.get(0).pp.startsWith("#version")) {
                errors.add(where + ": erste Zeile muss #version sein");
                continue;
            }
            Matcher m = VERSION.matcher(items.get(0).pp);
            if (!m.matches()) {
                errors.add(where + ": ungültige Versionszeile " + items.get(0).pp);
                continue;
            }
            int version = Integer.parseInt(m.group(1));
            validateStructure(items, c.stage(), where, errors);
            Set<String> words = new HashSet<>();
            for (Item item : items) {
                if (item.tokens != null) {
                    for (Token t : item.tokens()) {
                        words.add(t.text());
                    }
                }
            }
            if (c.target() == Target.VULKAN) {
                if (version < 450) {
                    errors.add(where + ": Vulkan-GLSL braucht #version >= 450");
                }
                for (String forbidden : List.of("gl_VertexID", "gl_InstanceID")) {
                    if (words.contains(forbidden)) {
                        errors.add(where + ": " + forbidden + " ist in Vulkan nicht verfügbar");
                    }
                }
            } else {
                if (!Set.of(330, 400, 410, 420, 430, 440, 450, 460).contains(version) || m.group(2) == null
                        || !m.group(2).equals(" core")) {
                    errors.add(where + ": ungültige OpenGL-Core-Version " + items.get(0).pp);
                }
                if (version < requiredGlVersion(items, c.stage())) {
                    errors.add(where + ": Features erfordern #version " + requiredGlVersion(items, c.stage()));
                }
                for (String forbidden : List.of("gl_VertexIndex", "gl_InstanceIndex")) {
                    if (words.contains(forbidden)) {
                        errors.add(where + ": " + forbidden + " ist Vulkan-spezifisch");
                    }
                }
            }
            Set<String> fragmentInputs = new HashSet<>();
            Set<String> outputs = new HashSet<>();
            for (Item item : items) {
                Decl d = item.decl;
                if (d == null || d.name == null) {
                    continue;
                }
                if (c.target() == Target.VULKAN) {
                    validateVulkanDecl(d, where, errors, bindingOwner);
                } else {
                    if (d.layout.containsKey("set")) {
                        errors.add(where + ": layout(set) ist in OpenGL ungültig (" + d.name + ")");
                    }
                    if (version < 420 && d.layout.containsKey("binding")) {
                        errors.add(where + ": layout(binding) erfordert #version 420 (" + d.name + ")");
                    }
                    if (version < 410 && isVarying(d, c.stage()) && d.layout.containsKey("location")) {
                        errors.add(where + ": Varying-location erfordert #version 410 (" + d.name + ")");
                    }
                }
                if (c.stage() == Stage.VERTEX && "out".equals(d.storage)) {
                    outputs.add(d.name);
                }
                if (c.stage() == Stage.FRAGMENT && "in".equals(d.storage)) {
                    fragmentInputs.add(d.name);
                }
            }
            if (c.stage() == Stage.VERTEX) {
                vertexOutputs = outputs;
            } else if (c.stage() == Stage.FRAGMENT && vertexOutputs != null) {
                for (String in : fragmentInputs) {
                    if (!vertexOutputs.contains(in)) {
                        errors.add(where + ": Fragment-Eingang " + in + " hat keinen Vertex-Ausgang");
                    }
                }
            }
        }
        return errors;
    }

    private static void validateStructure(List<Item> items, Stage stage, String where, List<String> errors) {
        int mains = 0;
        boolean position = false;
        boolean localSize = false;
        for (Item item : items) {
            if (item.tokens == null) {
                continue;
            }
            List<Token> t = item.tokens();
            if (t.size() >= 4 && t.get(0).text().equals("void") && t.get(1).text().equals("main")
                    && t.get(2).text().equals("(")) {
                mains++;
            }
            int paren = 0;
            int bracket = 0;
            for (Token tok : t) {
                switch (tok.text()) {
                    case "(" -> paren++;
                    case ")" -> paren--;
                    case "[" -> bracket++;
                    case "]" -> bracket--;
                    case "gl_Position" -> position = true;
                    case "local_size_x" -> localSize = true;
                    default -> {
                    }
                }
                if (paren < 0 || bracket < 0) {
                    break;
                }
            }
            if (paren != 0 || bracket != 0) {
                errors.add(where + ": unausgeglichene Klammern in Anweisung");
            }
        }
        if (mains != 1) {
            errors.add(where + ": erwartet genau eine main()-Funktion, gefunden " + mains);
        }
        if (stage == Stage.VERTEX && !position) {
            errors.add(where + ": Vertex-Shader schreibt gl_Position nicht");
        }
        if (stage == Stage.COMPUTE && !localSize) {
            errors.add(where + ": Compute-Shader ohne local_size");
        }
    }

    private static void validateVulkanDecl(Decl d, String where, List<String> errors, Map<String, String> owner) {
        if (d.looseUniform()) {
            errors.add(where + ": loses Uniform " + d.name + " ist in Vulkan ungültig");
            return;
        }
        if ("uniform".equals(d.storage) || "buffer".equals(d.storage)) {
            String set = d.layout.get("set");
            String binding = d.layout.get("binding");
            if (set == null || binding == null) {
                errors.add(where + ": " + d.name + " ohne set/binding");
                return;
            }
            String key = set + ":" + binding;
            String prev = owner.putIfAbsent(key, d.name);
            if (prev != null && !prev.equals(d.name)) {
                errors.add(where + ": Binding " + key + " doppelt belegt (" + prev + ", " + d.name + ")");
            }
        } else if (("in".equals(d.storage) || "out".equals(d.storage)) && !d.block
                && !d.layout.containsKey("location")) {
            errors.add(where + ": " + d.name + " ohne location");
        }
    }

    /**
     * Führt die vollständige Round-Trip-Prüfung eines Programms für beide Ziele durch: Übersetzen, Validieren,
     * Zurückführen in die einheitliche Form (muss kanonisch identisch sein), zweiter Lauf (muss bitgleich sein)
     * und — für Quellen mit OpenGL-Version unter 450 — tokengenaue Reproduktion der Quelle durch das OpenGL-Ziel.
     *
     * @param program Programm
     * @return Bericht
     */
    public static RoundTripReport roundTrip(ProgramSource program) {
        List<String> errors = new ArrayList<>();
        List<CompiledStage> outputs = new ArrayList<>();
        Map<StageSource, String> unified = new LinkedHashMap<>();
        for (StageSource s : program.stages()) {
            try {
                unified.put(s, unify(s.glsl()));
            } catch (IllegalArgumentException e) {
                errors.add(s.name() + "/" + s.stage().extension() + ": " + e.getMessage());
            }
        }
        if (!errors.isEmpty()) {
            return new RoundTripReport(program.name(), outputs, errors);
        }
        for (Target target : Target.values()) {
            List<CompiledStage> first = compile(program, target);
            List<CompiledStage> second = compile(program, target);
            outputs.addAll(first);
            errors.addAll(validate(first));
            for (int i = 0; i < first.size(); i++) {
                CompiledStage c = first.get(i);
                StageSource s = program.stages().get(i);
                String where = c.name() + "/" + c.stage().extension() + "/" + target;
                if (!c.glsl().equals(second.get(i).glsl()) || !c.sha256().equals(second.get(i).sha256())) {
                    errors.add(where + ": nicht deterministisch");
                }
                String back = unify(c.glsl());
                if (!back.equals(unified.get(s))) {
                    errors.add(where + ": Round-Trip verlustbehaftet");
                }
                Matcher m = VERSION.matcher(firstLine(s.glsl()));
                if (target == Target.OPENGL_CORE && m.matches() && Integer.parseInt(m.group(1)) < 450
                        && !render(parse(s.glsl())).equals(c.glsl())) {
                    errors.add(where + ": OpenGL-Ausgabe weicht von der GLSL-" + m.group(1) + "-Quelle ab");
                }
            }
        }
        return new RoundTripReport(program.name(), outputs, errors);
    }

    private static String firstLine(String glsl) {
        for (String line : glsl.split("\\R")) {
            String t = line.trim();
            if (!t.isEmpty() && !t.startsWith("//")) {
                return t.replaceAll("\\s+", " ");
            }
        }
        return "";
    }

    private static String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", e);
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Quellen
    // ---------------------------------------------------------------------------------------------------------

    private static final Pattern VJAVA_SHADER = Pattern.compile(
            "define\\s+shader\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+(vertex|fragment|compute)\\s*@->\\{(.*?)}<<",
            Pattern.DOTALL);

    /**
     * Liest Shader-Blöcke aus {@code .vjava}-Quelltext:
     * {@code define shader <name> <vertex|fragment|compute> @->{ <GLSL> }<<}. Blöcke gleichen Namens bilden ein
     * Programm.
     *
     * @param vjava Quelltext
     * @return Programme in Reihenfolge des ersten Auftretens
     */
    public static List<ProgramSource> parseVJavaShaders(String vjava) {
        Map<String, List<StageSource>> programs = new LinkedHashMap<>();
        Matcher m = VJAVA_SHADER.matcher(vjava);
        while (m.find()) {
            Stage stage = Stage.valueOf(m.group(2).toUpperCase(Locale.ROOT));
            programs.computeIfAbsent(m.group(1), k -> new ArrayList<>())
                    .add(new StageSource(m.group(1), stage, m.group(3)));
        }
        List<ProgramSource> out = new ArrayList<>();
        programs.forEach((name, stages) -> out.add(new ProgramSource(name, stages)));
        return out;
    }

    /**
     * Liefert alle Engine-Core-Shader als Programme (2D-Pipeline, Transitions, Licht, Text, 3D, Terrain, Post-FX,
     * Deferred-2D, AZDO-Sprites, Radiance-Cascades- und JFA-Compute).
     *
     * @return Programme
     */
    public static List<ProgramSource> engineCoreShaders() {
        List<ProgramSource> p = new ArrayList<>();
        p.add(program("sprite_quad", RenderPipeline2D.QUAD_VERTEX_SHADER, RenderPipeline2D.QUAD_FRAGMENT_SHADER));
        p.add(program("blit", RenderPipeline2D.BLIT_VERTEX_SHADER, RenderPipeline2D.BLIT_FRAGMENT_SHADER));
        p.add(program("gaussian_blur", RenderPipeline2D.POSTFX_VERTEX_SHADER,
                RenderPipeline2D.GAUSSIAN_BLUR_FRAGMENT_SHADER));
        p.add(program("bloom_threshold", RenderPipeline2D.POSTFX_VERTEX_SHADER,
                RenderPipeline2D.BLOOM_THRESHOLD_FRAGMENT_SHADER));
        p.add(program("bloom_composite", RenderPipeline2D.POSTFX_VERTEX_SHADER,
                RenderPipeline2D.BLOOM_COMPOSITE_FRAGMENT_SHADER));
        p.add(program("transition_composite", TransitionManager.COMPOSITE_VERTEX_SHADER,
                TransitionManager.COMPOSITE_FRAGMENT_SHADER));
        p.add(program("lighting_2d", RenderPipeline2D.POSTFX_VERTEX_SHADER,
                Lighting2DSystem.LIGHTING_2D_FRAGMENT_SHADER));
        p.add(new ProgramSource("msdf_text", List.of(
                new StageSource("msdf_text", Stage.FRAGMENT, MsdfGlyphGenerator.FRAGMENT_SHADER_GLSL))));
        p.add(program("world3d", RenderPipeline3D.WORLD3D_VERTEX_SHADER, RenderPipeline3D.WORLD3D_FRAGMENT_SHADER));
        p.add(program("cdlod_terrain", CdlodTerrain.VERTEX_SHADER_GLSL, CdlodTerrain.FRAGMENT_SHADER_GLSL));
        p.add(program("skybox", Advanced3DRenderingServices.IblEnvironment3D.SKYBOX_VERTEX_SHADER,
                Advanced3DRenderingServices.IblEnvironment3D.SKYBOX_FRAGMENT_SHADER));
        p.add(single("ssao", Stage.FRAGMENT, Advanced3DRenderingServices.SsaoPass.SSAO_FRAGMENT_SHADER));
        p.add(single("dof_bokeh", Stage.FRAGMENT,
                Advanced3DRenderingServices.DepthOfField3D.DOF_BOKEH_FRAGMENT_SHADER));
        p.add(single("god_rays", Stage.FRAGMENT,
                Advanced3DRenderingServices.VolumetricGodRaysPass.GOD_RAYS_FRAGMENT_SHADER));
        p.add(single("vertex_wind", Stage.VERTEX,
                Scene3DAnimationAndPhysicsServices.VertexWindSystem.WIND_VERTEX_SHADER));
        p.add(program("deferred2d_geometry", Deferred2DRenderer.GEOMETRY_VERTEX_SHADER_GLSL,
                Deferred2DRenderer.GEOMETRY_FRAGMENT_SHADER_GLSL));
        p.add(program("deferred2d_lighting", RenderPipeline2D.POSTFX_VERTEX_SHADER,
                Deferred2DRenderer.LIGHTING_FRAGMENT_SHADER_GLSL));
        p.add(program("mdi_sprites", MultiDrawIndirectBatcher.VERTEX_SHADER_GLSL,
                MultiDrawIndirectBatcher.FRAGMENT_SHADER_GLSL));
        p.add(single("radiance_cascades", Stage.COMPUTE, RadianceCascadesGI.CASCADE_MERGE_COMPUTE_GLSL));
        p.add(single("jfa_step", Stage.COMPUTE, JumpFloodSDF2D.JFA_STEP_COMPUTE_GLSL));
        return p;
    }

    private static ProgramSource program(String name, String vertex, String fragment) {
        return new ProgramSource(name, List.of(new StageSource(name, Stage.VERTEX, vertex),
                new StageSource(name, Stage.FRAGMENT, fragment)));
    }

    private static ProgramSource single(String name, Stage stage, String glsl) {
        return new ProgramSource(name, List.of(new StageSource(name, stage, glsl)));
    }

    // ---------------------------------------------------------------------------------------------------------
    // Externe Werkzeuge
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Optionale Anbindung an {@code glslc} (shaderc) und {@code spirv-cross} über Prozesse. Ohne die Werkzeuge im
     * {@code PATH} ist sie nicht verfügbar; die Referenz-Pipeline dieser Klasse bleibt dann maßgeblich.
     */
    public static final class ExternalToolchain {
        private final Path glslc;
        private final Path spirvCross;

        private ExternalToolchain(Path glslc, Path spirvCross) {
            this.glslc = glslc;
            this.spirvCross = spirvCross;
        }

        /**
         * Sucht {@code glslc} und {@code spirv-cross} im {@code PATH}.
         *
         * @return Toolchain, falls beide gefunden wurden
         */
        public static Optional<ExternalToolchain> detect() {
            Optional<Path> c = findOnPath("glslc");
            Optional<Path> x = findOnPath("spirv-cross");
            return c.isPresent() && x.isPresent()
                    ? Optional.of(new ExternalToolchain(c.get(), x.get())) : Optional.empty();
        }

        private static Optional<Path> findOnPath(String tool) {
            String path = System.getenv("PATH");
            if (path == null) {
                return Optional.empty();
            }
            for (String dir : path.split(File.pathSeparator)) {
                for (String suffix : new String[]{"", ".exe"}) {
                    Path candidate = Path.of(dir, tool + suffix);
                    if (Files.isExecutable(candidate)) {
                        return Optional.of(candidate);
                    }
                }
            }
            return Optional.empty();
        }

        /**
         * Kompiliert Vulkan-GLSL mit {@code glslc} zu SPIR-V und rekonstruiert mit {@code spirv-cross} GLSL für
         * OpenGL Core.
         *
         * @param vulkan    Vulkan-Ausgabe dieser Pipeline
         * @param glVersion Ziel-GLSL-Version für SPIRV-Cross
         * @return rekonstruierter GLSL-Quelltext
         * @throws IOException bei Prozess- oder Dateifehlern bzw. Exit-Code ungleich 0
         */
        public String crossCompile(CompiledStage vulkan, int glVersion) throws IOException {
            Path dir = Files.createTempDirectory("kagayaki-shader");
            try {
                Path src = dir.resolve(vulkan.name() + "." + vulkan.stage().extension());
                Path spv = dir.resolve(vulkan.name() + ".spv");
                Files.writeString(src, vulkan.glsl(), StandardCharsets.UTF_8);
                run(List.of(glslc.toString(), "--target-env=vulkan1.2", src.toString(), "-o", spv.toString()));
                return run(List.of(spirvCross.toString(), spv.toString(), "--version", String.valueOf(glVersion),
                        "--no-es"));
            } finally {
                try (var files = Files.list(dir)) {
                    for (Path f : files.toList()) {
                        Files.deleteIfExists(f);
                    }
                }
                Files.deleteIfExists(dir);
            }
        }

        private static String run(List<String> command) throws IOException {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            try {
                String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                if (!process.waitFor(60, TimeUnit.SECONDS) || process.exitValue() != 0) {
                    throw new IOException(command.get(0) + " fehlgeschlagen: " + output);
                }
                return output;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Unterbrochen: " + command.get(0), e);
            }
        }
    }

    private ShaderTranspiler() {
    }
}
