package de.swfdtf.tools;

import de.swfdtf.parser.AotSupport;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Übersetzt jede {@code .vjava}-Datei in eine Java-Klasse, die ihr AST aufbaut. Die Records werden per Reflexion
 * ausgeschrieben, große Werte auf Methoden und Klassen verteilt (64-KB-Grenze je Methode, begrenzter
 * Konstantenpool je Klasse).
 */
public final class VJavaToJava {

    /** Paket der erzeugten Klassen. */
    public static final String PACKAGE = "de.swfdtf.vjava.aot";

    /** Einstiegsklasse, implementiert {@code de.swfdtf.parser.CompiledScripts}. */
    public static final String ENTRY_CLASS = PACKAGE + ".Game";

    private static final int INLINE_LIMIT = 1_000;
    private static final int CHUNK_LIMIT = 20_000;
    private static final int POOL_LIMIT = 30_000;
    private static final int LITERAL_LIMIT = 12_000;

    private VJavaToJava() {
    }

    /**
     * Kommandozeile der Aufgabe {@code transformJava}.
     *
     * @param args Projektordner und Ausgabeordner
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            throw new IllegalArgumentException("Aufruf: VJavaToJava <Projektordner> <Ausgabeordner>");
        }
        Path output = Path.of(args[1]);
        int written = write(generate(Path.of(args[0]), false, false), output);
        System.out.println("transformJava: " + written + " Datei(en) neu geschrieben in " + output);
    }

    /**
     * Erzeugt die Quelltexte eines Projekts.
     *
     * @param projectDir     Projektordner
     * @param encryptStrings Texte verschlüsselt ablegen
     * @param stripJava      Quelltext der Java-Blöcke weglassen (Export: die Blöcke liegen kompiliert bei)
     * @return Klassenname zu Quelltext
     */
    public static Map<String, String> generate(Path projectDir, boolean encryptStrings, boolean stripJava) {
        Path root = projectDir.toAbsolutePath().normalize();
        Map<String, String> sources = new LinkedHashMap<>();
        List<String> calls = new ArrayList<>();
        for (VJavaAst.ScriptFileAst script : ProjectScanner.parseScripts(root)) {
            String relative = root.relativize(script.filePath()).toString().replace('\\', '/');
            String name = className(relative);
            new Unit(name, encryptStrings, stripJava).emit(script, relative, sources);
            calls.add(name + ".ast(root)");
        }
        StringBuilder entry = new StringBuilder("package " + PACKAGE + ";\n\n"
                + "@SuppressWarnings(\"all\")\n"
                + "public final class Game implements de.swfdtf.parser.CompiledScripts {\n"
                + "    public java.util.List scripts(java.nio.file.Path root) {\n"
                + "        java.util.List all = new java.util.ArrayList();\n");
        calls.forEach(call -> entry.append("        all.add(").append(call).append(");\n"));
        entry.append("        return all;\n    }\n}\n");
        sources.put(ENTRY_CLASS, entry.toString());
        return sources;
    }

    /**
     * Schreibt nur geänderte Dateien und entfernt Klassen gelöschter Skripte aus dem erzeugten Paket.
     *
     * @param sources Klassenname zu Quelltext
     * @param output  Wurzel der Quelltexte
     * @return Anzahl geschriebener Dateien
     * @throws IOException bei Schreibfehlern
     */
    public static int write(Map<String, String> sources, Path output) throws IOException {
        Path packageDir = output.resolve(PACKAGE.replace('.', '/'));
        Files.createDirectories(packageDir);
        int written = 0;
        List<String> keep = new ArrayList<>();
        for (Map.Entry<String, String> source : sources.entrySet()) {
            String file = source.getKey().substring(PACKAGE.length() + 1) + ".java";
            keep.add(file);
            Path target = packageDir.resolve(file);
            if (!Files.isRegularFile(target) || !Files.readString(target).equals(source.getValue())) {
                Files.writeString(target, source.getValue(), StandardCharsets.UTF_8);
                written++;
            }
        }
        try (Stream<Path> files = Files.list(packageDir)) {
            for (Path file : files.toList()) {
                String name = file.getFileName().toString();
                if ((name.startsWith("Script_") && name.endsWith(".java")) && !keep.contains(name)) {
                    Files.delete(file);
                }
            }
        }
        return written;
    }

    private static String className(String relative) {
        String base = relative.substring(0, relative.length() - ".vjava".length()).replaceAll("[^A-Za-z0-9]", "_");
        return "Script_" + (base.length() > 60 ? base.substring(0, 60) : base)
                + "_" + Integer.toHexString(relative.hashCode());
    }

    /** Ausdruck mit geschätzter Größe im Bytecode. */
    private record Code(String text, int size) {
    }

    /** Die Klassen einer Skriptdatei. */
    private static final class Unit {

        private final String name;
        private final boolean encrypt;
        private final boolean stripJava;
        private final List<StringBuilder> parts = new ArrayList<>();
        private int pool;
        private int methods;

        Unit(String name, boolean encrypt, boolean stripJava) {
            this.name = name;
            this.encrypt = encrypt;
            this.stripJava = stripJava;
            parts.add(new StringBuilder());
        }

        void emit(VJavaAst.ScriptFileAst script, String relative, Map<String, String> sources) {
            RecordComponent[] components = VJavaAst.ScriptFileAst.class.getRecordComponents();
            List<String> arguments = new ArrayList<>();
            for (RecordComponent component : components) {
                arguments.add(component.getType() == Path.class
                        ? "root.resolve(" + literal(relative) + ")"
                        : hoist(value(read(script, component), component.getType()), component.getType()).text());
            }
            parts.get(0).append("    static de.swfdtf.parser.VJavaAst.ScriptFileAst ast(java.nio.file.Path root) {\n")
                    .append("        return new de.swfdtf.parser.VJavaAst.ScriptFileAst(")
                    .append(String.join(",\n                ", arguments)).append(");\n    }\n");
            for (int i = 0; i < parts.size(); i++) {
                String part = partName(i);
                sources.put(PACKAGE + "." + part, "package " + PACKAGE + ";\n\n@SuppressWarnings(\"all\")\n"
                        + "final class " + part + " {\n" + parts.get(i) + "}\n");
            }
        }

        private String partName(int index) {
            return index == 0 ? name : name + "_P" + index;
        }

        private static Object read(Object record, RecordComponent component) {
            try {
                return component.getAccessor().invoke(record);
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException("AST nicht lesbar: " + component, ex);
            }
        }

        private Code value(Object value, Class<?> type) {
            if (value == null) {
                return new Code("(" + typeName(type) + ") null", 4);
            }
            if (value instanceof String text) {
                return string(text);
            }
            if (value instanceof List<?> list) {
                return list(list);
            }
            if (value instanceof Map<?, ?> map) {
                // Map.copyOf hat je JVM eine andere Reihenfolge: sortieren, sonst ändert sich jedes Mal die Datei.
                Map<?, ?> ordered = map.getClass().getName().startsWith("java.util.ImmutableCollections")
                        ? new TreeMap<>(map) : map;
                List<Object> flat = new ArrayList<>();
                ordered.forEach((key, entry) -> {
                    flat.add(key);
                    flat.add(entry);
                });
                Code entries = list(flat);
                return new Code("de.swfdtf.parser.AotSupport.map(" + entries.text() + ")", entries.size() + 3);
            }
            if (value instanceof Enum<?> constant) {
                pool += 3;
                return new Code(typeName(constant.getDeclaringClass()) + "." + constant.name(), 3);
            }
            if (value.getClass().isRecord()) {
                return record(value);
            }
            return new Code(scalar(value, type.isPrimitive()), 8);
        }

        private Code record(Object value) {
            List<String> arguments = new ArrayList<>();
            int size = 8;
            boolean block = stripJava && value instanceof VJavaAst.JavaBlockNode;
            for (RecordComponent component : value.getClass().getRecordComponents()) {
                Object part = block && component.getName().equals("code") ? "" : read(value, component);
                Code code = hoist(value(part, component.getType()), component.getType());
                arguments.add(code.text());
                size += code.size() + 3;
            }
            pool += 3;
            return new Code("new " + typeName(value.getClass()) + "(" + String.join(", ", arguments) + ")", size);
        }

        private Code list(List<?> values) {
            List<Code> chunks = new ArrayList<>();
            List<String> items = new ArrayList<>();
            int size = 0;
            for (Object value : values) {
                Class<?> type = value == null ? Object.class : value.getClass();
                Code item = hoist(value(value, type), type);
                if (size + item.size() > CHUNK_LIMIT && !items.isEmpty()) {
                    chunks.add(method(listOf(items, size), List.class));
                    items = new ArrayList<>();
                    size = 0;
                }
                items.add(item.text());
                size += item.size() + 8;
            }
            if (chunks.isEmpty()) {
                return listOf(items, size);
            }
            chunks.add(method(listOf(items, size), List.class));
            // ponytail: eine concat-Ebene reicht bis einige tausend Teile (Größenordnung 10 MB Skript).
            return new Code("de.swfdtf.parser.AotSupport.concat("
                    + String.join(", ", chunks.stream().map(Code::text).toList()) + ")", chunks.size() * 11);
        }

        private static Code listOf(List<String> items, int size) {
            return new Code("de.swfdtf.parser.AotSupport.list(new java.lang.Object[] {"
                    + String.join(",\n                ", items) + "})", size + 8);
        }

        private Code hoist(Code code, Class<?> type) {
            return code.size() > INLINE_LIMIT ? method(code, type) : code;
        }

        private Code method(Code code, Class<?> type) {
            if (pool > POOL_LIMIT * parts.size()) {
                parts.add(new StringBuilder());
            }
            pool += 4;
            int part = parts.size() - 1;
            String method = "m" + methods++;
            String returns = type.isPrimitive() || type == Object.class ? "java.lang.Object" : typeName(type);
            parts.get(part).append("    static ").append(returns).append(' ').append(method).append("() {\n")
                    .append("        return ").append(code.text()).append(";\n    }\n");
            return new Code(partName(part) + "." + method + "()", 4);
        }

        private Code string(String text) {
            boolean utf8Safe = text.codePoints().noneMatch(c -> c >= 0xD800 && c <= 0xDFFF);
            if (text.length() > LITERAL_LIMIT) {
                List<String> pieces = new ArrayList<>();
                for (int from = 0; from < text.length();) {
                    int to = Math.min(text.length(), from + LITERAL_LIMIT);
                    if (to < text.length() && Character.isHighSurrogate(text.charAt(to - 1))) {
                        to--;
                    }
                    pieces.add(string(text.substring(from, to)).text());
                    from = to;
                }
                return new Code("de.swfdtf.parser.AotSupport.join(" + String.join(",\n", pieces) + ")",
                        pieces.size() * 20 + 8);
            }
            pool += 2;
            if (encrypt && utf8Safe && !text.isEmpty()) {
                // Der Schlüssel folgt aus dem Text, damit unveränderte Skripte unveränderte Klassen ergeben.
                long seed = text.hashCode() * 31L + text.length();
                pool += 2;
                return new Code("de.swfdtf.parser.AotSupport.text(" + literal(AotSupport.encrypt(text, seed)) + ", "
                        + seed + "L)", 12);
            }
            return new Code(literal(text), 3);
        }

        private static String literal(String text) {
            StringBuilder out = new StringBuilder("\"");
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '"' || c == '\\') {
                    out.append('\\').append(c);
                } else if (c == '\n') {
                    out.append("\\n");
                } else if (c == '\r') {
                    out.append("\\r");
                } else if (c < 0x20 || c == 0x7F) {
                    out.append(String.format(Locale.ROOT, "\\%03o", (int) c));
                } else if (Character.isSurrogate(c) && !paired(text, i)) {
                    // Einzelne Surrogate haben keine UTF-8-Form.
                    out.append("\" + (char) ").append((int) c).append(" + \"");
                } else {
                    out.append(c);
                }
            }
            return out.append('"').toString();
        }

        private static boolean paired(String text, int i) {
            char c = text.charAt(i);
            return Character.isHighSurrogate(c)
                    ? i + 1 < text.length() && Character.isLowSurrogate(text.charAt(i + 1))
                    : i > 0 && Character.isHighSurrogate(text.charAt(i - 1));
        }

        private static String scalar(Object value, boolean primitive) {
            String text;
            if (value instanceof Double d) {
                text = Double.isFinite(d) ? d + "d"
                        : "java.lang.Double.longBitsToDouble(" + Double.doubleToRawLongBits(d) + "L)";
            } else if (value instanceof Float f) {
                text = Float.isFinite(f) ? f + "f"
                        : "java.lang.Float.intBitsToFloat(" + Float.floatToRawIntBits(f) + ")";
            } else if (value instanceof Long l) {
                text = l + "L";
            } else if (value instanceof Integer || value instanceof Boolean) {
                text = value.toString();
            } else if (value instanceof Character c) {
                text = "(char) " + (int) c;
            } else if (value instanceof Short || value instanceof Byte) {
                text = "(" + value.getClass().getSimpleName().toLowerCase(Locale.ROOT) + ") " + value;
            } else {
                throw new IllegalStateException("Nicht unterstützter AST-Wert: " + value.getClass().getName());
            }
            return primitive ? text : "java.lang." + value.getClass().getSimpleName() + ".valueOf(" + text + ")";
        }

        private static String typeName(Class<?> type) {
            return type.getCanonicalName();
        }
    }
}
