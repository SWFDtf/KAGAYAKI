package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser und semantische Prüfung der Physik-Annotationen ({@code @Rigidbody}, {@code @BoxCollider},
 * {@code @SphereCollider}, {@code @CapsuleCollider}, {@code @Trigger}) vor {@code body <Name>} ({@code #3644}).
 *
 * <p>Der Parser arbeitet zeilenweise auf dem Quelltext einer Deklaration (Annotationszeilen, dann die
 * {@code body}-Zeile). {@link VJavaParser} ruft ihn für Deklarationen auf oberster Ebene auf und legt sie als
 * {@link VJavaAst.CoreDeclaration} mit Schlüsselwort {@code body} ab; das Lowering auf den {@code PhysicsWorld}-Builder
 * übernimmt {@code de.swfdtf.physics.PhysicsBodyCompiler}.</p>
 */
public final class VJavaPhysicsDslParser {

    /** Schlüsselwort der Deklarationszeile. */
    public static final String BODY_KEYWORD = "body";

    private static final Map<String, Set<String>> ARGUMENTS = Map.of(
            "Rigidbody", Set.of("mass", "friction", "restitution", "linearDamping", "angularDamping", "gravityScale",
                    "ccd"),
            "BoxCollider", Set.of("size"),
            "SphereCollider", Set.of("radius"),
            "CapsuleCollider", Set.of("radius", "height"),
            "Trigger", Set.of());

    private static final Set<String> COLLIDERS = Set.of("BoxCollider", "SphereCollider", "CapsuleCollider");
    private static final Pattern ANNOTATION = Pattern.compile("@([A-Za-z]+)\\s*(?:\\((.*)\\))?\\s*");
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern NUMBER = Pattern.compile("[+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?");

    private VJavaPhysicsDslParser() {
    }

    /**
     * Prüft, ob eine Zeile eine Physik-Deklaration einleitet.
     *
     * @param lineText Zeilentext (ohne Einrückung)
     * @return {@code true} bei bekannter Annotation oder {@code body}-Schlüsselwort
     */
    public static boolean isTopLevelStart(String lineText) {
        String text = lineText.trim();
        if (text.startsWith("@")) {
            Matcher m = ANNOTATION.matcher(text);
            return m.matches() && ARGUMENTS.containsKey(m.group(1));
        }
        return text.equals(BODY_KEYWORD) || text.startsWith(BODY_KEYWORD + " ");
    }

    /**
     * Prüft, ob eine Zeile eine Annotationszeile ist.
     *
     * @param lineText Zeilentext
     * @return {@code true} bei {@code @Name...}
     */
    public static boolean isAnnotationLine(String lineText) {
        return lineText.trim().startsWith("@");
    }

    /**
     * Parst alle Physik-Deklarationen eines Quelltexts (nur diese Zeilen; andere Zeilen werden ignoriert).
     *
     * @param sourceFile logische Quelldatei
     * @param source     Quelltext
     * @return Deklarationen in Dateireihenfolge
     */
    public static List<VJavaPhysicsAst.BodyDecl> parse(String sourceFile, String source) {
        List<VJavaPhysicsAst.BodyDecl> result = new ArrayList<>();
        String[] lines = source.split("\\r\\n|\\r|\\n", -1);
        StringBuilder pending = null;
        int pendingStart = 0;
        for (int i = 0; i < lines.length; i++) {
            String text = lines[i].trim();
            if (text.startsWith("@") && isTopLevelStart(text)) {
                if (pending == null) {
                    pending = new StringBuilder();
                    pendingStart = i + 1;
                }
                pending.append("\n".repeat(pending.length() == 0 ? 0 : 1)).append(text);
            } else if (text.equals(BODY_KEYWORD) || text.startsWith(BODY_KEYWORD + " ")) {
                String block = (pending == null ? "" : pending + "\n") + text;
                result.add(parseDeclaration(sourceFile, block, pending == null ? i + 1 : pendingStart));
                pending = null;
            } else if (pending != null && !text.isEmpty()) {
                throw new VJavaParseException(sourceFile, i + 1, "Annotation ohne nachfolgende 'body'-Deklaration");
            }
        }
        if (pending != null) {
            throw new VJavaParseException(sourceFile, pendingStart, "Annotation ohne nachfolgende 'body'-Deklaration");
        }
        return result;
    }

    /**
     * Parst und prüft eine einzelne Deklaration.
     *
     * @param sourceFile logische Quelldatei
     * @param source     Annotationszeilen gefolgt von der {@code body}-Zeile
     * @param firstLine  1-basierte Zeilennummer der ersten Zeile
     * @return Deklaration
     * @throws VJavaParseException bei Syntax- oder Semantikfehlern
     */
    public static VJavaPhysicsAst.BodyDecl parseDeclaration(String sourceFile, String source, int firstLine) {
        String[] lines = source.split("\\r\\n|\\r|\\n");
        List<VJavaPhysicsAst.Annotation> annotations = new ArrayList<>();
        String name = null;
        for (int i = 0; i < lines.length; i++) {
            int line = firstLine + i;
            String text = lines[i].trim();
            if (text.isEmpty()) {
                continue;
            }
            if (name != null) {
                throw new VJavaParseException(sourceFile, line, "Unerwarteter Text nach der body-Deklaration: " + text);
            }
            if (text.startsWith("@")) {
                annotations.add(parseAnnotation(sourceFile, text, line));
            } else if (text.startsWith(BODY_KEYWORD)) {
                String rest = text.substring(BODY_KEYWORD.length()).trim();
                if (!IDENTIFIER.matcher(rest).matches()) {
                    throw new VJavaParseException(sourceFile, line, "Erwartet 'body <Name>', gefunden: '" + text + "'");
                }
                name = rest;
            } else {
                throw new VJavaParseException(sourceFile, line, "Unerwartete Zeile in Physik-Deklaration: " + text);
            }
        }
        if (name == null) {
            throw new VJavaParseException(sourceFile, firstLine, "Physik-Deklaration ohne 'body <Name>'");
        }
        VJavaPhysicsAst.BodyDecl decl = new VJavaPhysicsAst.BodyDecl(name, annotations, sourceFile, firstLine);
        validate(decl);
        return decl;
    }

    private static VJavaPhysicsAst.Annotation parseAnnotation(String sourceFile, String text, int line) {
        Matcher m = ANNOTATION.matcher(text);
        if (!m.matches()) {
            throw new VJavaParseException(sourceFile, line, "Ungültige Annotation: " + text);
        }
        String name = m.group(1);
        Set<String> allowed = ARGUMENTS.get(name);
        if (allowed == null) {
            throw new VJavaParseException(sourceFile, line, "Unbekannte Annotation '@" + name + "' (erlaubt: "
                    + new java.util.TreeSet<>(ARGUMENTS.keySet()) + ")");
        }
        Map<String, Object> args = new LinkedHashMap<>();
        String argText = m.group(2);
        if (argText != null && !argText.isBlank()) {
            for (String part : splitTopLevel(argText)) {
                int eq = part.indexOf('=');
                if (eq <= 0) {
                    throw new VJavaParseException(sourceFile, line, "Erwartet 'name=wert' in @" + name + ": " + part);
                }
                String key = part.substring(0, eq).trim();
                if (!allowed.contains(key)) {
                    throw new VJavaParseException(sourceFile, line, "Unbekanntes Argument '" + key + "' für @" + name
                            + " (erlaubt: " + new java.util.TreeSet<>(allowed) + ")");
                }
                if (args.containsKey(key)) {
                    throw new VJavaParseException(sourceFile, line, "Argument '" + key + "' doppelt in @" + name);
                }
                args.put(key, parseValue(sourceFile, part.substring(eq + 1).trim(), line));
            }
        }
        return new VJavaPhysicsAst.Annotation(name, args, line);
    }

    private static List<String> splitTopLevel(String text) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        boolean quoted = false;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && c == '[') {
                depth++;
            } else if (!quoted && c == ']') {
                depth--;
            } else if (!quoted && depth == 0 && c == ',') {
                parts.add(text.substring(start, i).trim());
                start = i + 1;
            }
        }
        parts.add(text.substring(start).trim());
        return parts;
    }

    private static Object parseValue(String sourceFile, String text, int line) {
        if (text.equals("true") || text.equals("false")) {
            return Boolean.valueOf(text);
        }
        if (NUMBER.matcher(text).matches()) {
            return Double.valueOf(text);
        }
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            return text.substring(1, text.length() - 1);
        }
        if (text.startsWith("[") && text.endsWith("]")) {
            List<Double> values = new ArrayList<>();
            String inner = text.substring(1, text.length() - 1).trim();
            if (!inner.isEmpty()) {
                for (String item : inner.split(",", -1)) {
                    String t = item.trim();
                    if (!NUMBER.matcher(t).matches()) {
                        throw new VJavaParseException(sourceFile, line, "Ungültige Zahl in Liste: '" + t + "'");
                    }
                    values.add(Double.valueOf(t));
                }
            }
            return List.copyOf(values);
        }
        throw new VJavaParseException(sourceFile, line, "Ungültiger Wert: '" + text + "'");
    }

    private static void validate(VJavaPhysicsAst.BodyDecl decl) {
        String file = decl.sourceFile();
        Set<String> seen = new java.util.HashSet<>();
        int colliders = 0;
        for (VJavaPhysicsAst.Annotation a : decl.annotations()) {
            if (!seen.add(a.name())) {
                throw new VJavaParseException(file, a.lineNumber(), "Annotation '@" + a.name() + "' doppelt");
            }
            if (COLLIDERS.contains(a.name())) {
                colliders++;
            }
            switch (a.name()) {
                case "Rigidbody" -> {
                    requirePositive(file, a, "mass", true);
                    requireNonNegative(file, a, "friction");
                    requireNonNegative(file, a, "restitution");
                    requireNonNegative(file, a, "linearDamping");
                    requireNonNegative(file, a, "angularDamping");
                    requireType(file, a, "gravityScale", Double.class);
                    requireType(file, a, "ccd", Boolean.class);
                }
                case "BoxCollider" -> {
                    List<Double> size = a.numbers("size").orElseThrow(() -> new VJavaParseException(file,
                            a.lineNumber(), "@BoxCollider benötigt size=[x,y,z]"));
                    if (size.size() != 3 || size.stream().anyMatch(v -> !(v > 0.0))) {
                        throw new VJavaParseException(file, a.lineNumber(),
                                "@BoxCollider size muss drei positive Zahlen enthalten");
                    }
                }
                case "SphereCollider" -> requirePositive(file, a, "radius", false);
                case "CapsuleCollider" -> {
                    requirePositive(file, a, "radius", false);
                    requirePositive(file, a, "height", false);
                    if (a.number("height", 0) < 2.0 * a.number("radius", 0)) {
                        throw new VJavaParseException(file, a.lineNumber(),
                                "@CapsuleCollider height muss mindestens 2 * radius betragen");
                    }
                }
                default -> {
                }
            }
        }
        if (colliders == 0) {
            throw new VJavaParseException(file, decl.lineNumber(),
                    "body '" + decl.name() + "' benötigt einen Collider (@BoxCollider, @SphereCollider oder "
                            + "@CapsuleCollider)");
        }
        if (colliders > 1) {
            throw new VJavaParseException(file, decl.lineNumber(),
                    "body '" + decl.name() + "' darf nur einen Collider besitzen");
        }
    }

    private static void requireType(String file, VJavaPhysicsAst.Annotation a, String key, Class<?> type) {
        Object value = a.arguments().get(key);
        if (value != null && !type.isInstance(value)) {
            throw new VJavaParseException(file, a.lineNumber(), "@" + a.name() + " " + key + " hat den falschen Typ");
        }
    }

    private static void requirePositive(String file, VJavaPhysicsAst.Annotation a, String key, boolean optional) {
        Object value = a.arguments().get(key);
        if (value == null) {
            if (!optional) {
                throw new VJavaParseException(file, a.lineNumber(), "@" + a.name() + " benötigt " + key + "=<Zahl>");
            }
            return;
        }
        if (!(value instanceof Double d) || !(d > 0.0)) {
            throw new VJavaParseException(file, a.lineNumber(), "@" + a.name() + " " + key
                    + " muss eine positive Zahl sein");
        }
    }

    private static void requireNonNegative(String file, VJavaPhysicsAst.Annotation a, String key) {
        Object value = a.arguments().get(key);
        if (value != null && (!(value instanceof Double d) || !(d >= 0.0))) {
            throw new VJavaParseException(file, a.lineNumber(), "@" + a.name() + " " + key
                    + " muss eine nicht negative Zahl sein");
        }
    }
}
