package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Ermittelt per Bytecode-Analyse die von Gson und {@code Class.forName} benötigten Klassen ({@code #5469}).
 *
 * <p>Erfasst werden Klassenkonstanten vor {@code Gson.fromJson}, Typargumente von {@code TypeToken}-Unterklassen,
 * eine Ebene von Hilfsmethoden mit {@code Class}-Parameter und String-Konstanten vor {@code Class.forName}; danach
 * transitiv alle Feldtypen. Nicht auflösbare Aufrufstellen werden gemeldet. {@code scanEngineJson} liefert die im
 * Web-Build erprobte Liste.</p>
 */
public final class TeaVmReflectionScanner {

    private static final String TYPE_TOKEN = "com/google/gson/reflect/TypeToken";
    private static final Pattern SIGNATURE_CLASS = Pattern.compile("L([\\w/$]+)[<;.]");

    /**
     * Ergebnis einer Analyse.
     *
     * @param classes    zu erhaltende Klassen (binäre Namen)
     * @param unresolved Methoden mit {@code fromJson}, deren Zieltyp nicht bestimmt werden konnte
     */
    public record Report(SortedSet<String> classes, SortedSet<String> unresolved) {

        /**
         * Keep-Konfiguration als JSON.
         *
         * @return JSON mit {@code preservedClasses} und {@code unresolved}
         */
        public String toKeepConfig() {
            JsonObject root = new JsonObject();
            JsonArray keep = new JsonArray();
            classes.forEach(keep::add);
            JsonArray open = new JsonArray();
            unresolved.forEach(open::add);
            root.add("preservedClasses", keep);
            root.add("unresolved", open);
            return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root) + "\n";
        }
    }

    private record Call(String owner, String name, String descriptor, List<String> classes, List<String> strings) {
    }

    private record Method(String id, String descriptor, List<Call> calls) {
    }

    private record ClassInfo(String name, String superName, String signature, List<Method> methods) {
    }

    private TeaVmReflectionScanner() {
    }

    /**
     * Analysiert den Produktionscode der Engine und zusätzliche Klassen.
     *
     * @param extra zusätzlicher Bytecode je binärem Namen, z. B. aus Java-Blöcken
     * @return Bericht
     * @throws IOException bei Lesefehlern
     */
    public static Report scanEngine(Map<String, byte[]> extra) throws IOException {
        return scan(engineBytecode(extra), TeaVmReflectionScanner.class.getClassLoader());
    }

    /**
     * Wie {@link #scanEngine(Map)}, aber nur mit den per Gson deserialisierten Typen samt Feldtypen (ohne
     * {@code Class.forName}-Wurzeln): die Keep-Liste für die Projekt-JSON-Typen des Web-Builds.
     *
     * @param extra zusätzlicher Bytecode je binärem Namen
     * @return Bericht
     * @throws IOException bei Lesefehlern
     */
    public static Report scanEngineJson(Map<String, byte[]> extra) throws IOException {
        return scan(engineBytecode(extra), TeaVmReflectionScanner.class.getClassLoader(), false);
    }

    private static Map<String, byte[]> engineBytecode(Map<String, byte[]> extra) throws IOException {
        Map<String, byte[]> classes = new LinkedHashMap<>(extra);
        Path source;
        try {
            source = Path.of(TeaVmReflectionScanner.class.getProtectionDomain().getCodeSource().getLocation()
                    .toURI());
        } catch (URISyntaxException ex) {
            throw new IOException("Code-Quelle unbekannt", ex);
        }
        if (Files.isDirectory(source)) {
            try (Stream<Path> walk = Files.walk(source)) {
                for (Path file : walk.filter(p -> p.toString().endsWith(".class")).toList()) {
                    String name = source.relativize(file).toString().replace('\\', '/');
                    classes.put(name.substring(0, name.length() - 6).replace('/', '.'), Files.readAllBytes(file));
                }
            }
        } else {
            try (JarFile jar = new JarFile(source.toFile())) {
                for (var entry : jar.stream().filter(e -> e.getName().startsWith("de/swfdtf/")
                        && e.getName().endsWith(".class")).toList()) {
                    try (InputStream in = jar.getInputStream(entry)) {
                        String name = entry.getName();
                        classes.put(name.substring(0, name.length() - 6).replace('/', '.'), in.readAllBytes());
                    }
                }
            }
        }
        return classes;
    }

    /**
     * Analysiert die übergebenen Klassen.
     *
     * @param bytecode Bytecode je binärem Namen
     * @param loader   Loader, der die gefundenen Typen für die Feldanalyse auflöst
     * @return Bericht
     * @throws IOException bei ungültigem Bytecode
     */
    public static Report scan(Map<String, byte[]> bytecode, ClassLoader loader) throws IOException {
        return scan(bytecode, loader, true);
    }

    private static Report scan(Map<String, byte[]> bytecode, ClassLoader loader, boolean forName)
            throws IOException {
        Map<String, ClassInfo> infos = new LinkedHashMap<>();
        for (byte[] bytes : bytecode.values()) {
            ClassInfo info = parse(bytes);
            infos.put(info.name(), info);
        }
        Set<String> roots = new TreeSet<>();
        Set<String> tokens = new HashSet<>();
        for (ClassInfo info : infos.values()) {
            if (TYPE_TOKEN.equals(info.superName()) && info.signature() != null) {
                tokens.add(info.name());
                Matcher matcher = SIGNATURE_CLASS.matcher(info.signature());
                while (matcher.find()) {
                    roots.add(matcher.group(1));
                }
            }
        }
        SortedSet<String> unresolved = new TreeSet<>();
        Set<String> helpers = new HashSet<>();
        for (ClassInfo info : infos.values()) {
            for (Method method : info.methods()) {
                for (Call call : method.calls()) {
                    if (forName && call.owner().equals("java/lang/Class") && call.name().equals("forName")) {
                        call.strings().forEach(s -> roots.add(s.replace('.', '/')));
                    }
                    if (!call.owner().equals("com/google/gson/Gson") || !call.name().equals("fromJson")) {
                        continue;
                    }
                    roots.addAll(call.classes());
                    boolean usesToken = infos.keySet().stream().anyMatch(
                            n -> tokens.contains(n) && n.startsWith(info.name() + "$"));
                    if (call.classes().isEmpty() && method.descriptor().contains("Ljava/lang/Class;")) {
                        helpers.add(method.id());
                    } else if (call.classes().isEmpty() && !usesToken) {
                        unresolved.add(method.id().replace('/', '.'));
                    }
                }
            }
        }
        Set<String> resolvedHelpers = new HashSet<>();
        for (ClassInfo info : infos.values()) {
            for (Method method : info.methods()) {
                for (Call call : method.calls()) {
                    String target = call.owner() + "#" + call.name() + call.descriptor();
                    if (helpers.contains(target) && !call.classes().isEmpty()) {
                        roots.addAll(call.classes());
                        resolvedHelpers.add(target);
                    }
                }
            }
        }
        helpers.stream().filter(h -> !resolvedHelpers.contains(h)).forEach(h -> unresolved.add(h.replace('/', '.')));

        SortedSet<String> classes = new TreeSet<>();
        for (String root : roots) {
            addType(root.replace('/', '.'), loader, classes);
        }
        return new Report(classes, unresolved);
    }

    private static void addType(String name, ClassLoader loader, Set<String> out) {
        if (name.startsWith("[") || name.startsWith("java.") || name.startsWith("javax.")
                || name.startsWith("com.google.gson.") || out.contains(name)) {
            return;
        }
        out.add(name);
        try {
            Class<?> type = Class.forName(name, false, loader);
            for (Class<?> c = type; c != null && c != Object.class && !c.isEnum(); c = c.getSuperclass()) {
                for (Field field : c.getDeclaredFields()) {
                    if ((field.getModifiers() & (Modifier.STATIC | Modifier.TRANSIENT)) == 0) {
                        addType(field.getGenericType(), loader, out);
                    }
                }
            }
        } catch (ClassNotFoundException | LinkageError ex) {
            // Nur zur Laufzeit erzeugte Klassen bleiben ohne Feldanalyse in der Liste.
            return;
        }
    }

    private static void addType(Type type, ClassLoader loader, Set<String> out) {
        if (type instanceof Class<?> c) {
            Class<?> element = c;
            while (element.isArray()) {
                element = element.getComponentType();
            }
            if (!element.isPrimitive()) {
                addType(element.getName(), loader, out);
            }
        } else if (type instanceof ParameterizedType p) {
            addType(p.getRawType(), loader, out);
            for (Type argument : p.getActualTypeArguments()) {
                addType(argument, loader, out);
            }
        } else if (type instanceof GenericArrayType a) {
            addType(a.getGenericComponentType(), loader, out);
        } else if (type instanceof WildcardType w) {
            for (Type bound : w.getUpperBounds()) {
                addType(bound, loader, out);
            }
        }
    }

    private static ClassInfo parse(byte[] bytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        if (in.readInt() != 0xCAFEBABE) {
            throw new IOException("Keine Klassendatei");
        }
        in.readInt();
        int count = in.readUnsignedShort();
        int[] tag = new int[count];
        int[] first = new int[count];
        int[] second = new int[count];
        String[] utf = new String[count];
        for (int i = 1; i < count; i++) {
            tag[i] = in.readUnsignedByte();
            switch (tag[i]) {
                case 1 -> utf[i] = in.readUTF();
                case 7, 8, 16, 19, 20 -> first[i] = in.readUnsignedShort();
                case 9, 10, 11, 12, 17, 18 -> {
                    first[i] = in.readUnsignedShort();
                    second[i] = in.readUnsignedShort();
                }
                case 15 -> {
                    in.readUnsignedByte();
                    in.readUnsignedShort();
                }
                case 3, 4 -> in.readInt();
                case 5, 6 -> {
                    in.readLong();
                    i++;
                }
                default -> throw new IOException("Unbekannter Konstanten-Tag " + tag[i]);
            }
        }
        in.readUnsignedShort();
        String name = utf[first[in.readUnsignedShort()]];
        int superIndex = in.readUnsignedShort();
        String superName = superIndex == 0 ? null : utf[first[superIndex]];
        in.skipNBytes(2L * in.readUnsignedShort());
        for (int i = in.readUnsignedShort(); i > 0; i--) {
            in.skipNBytes(6);
            skipAttributes(in);
        }
        List<Method> methods = new ArrayList<>();
        for (int i = in.readUnsignedShort(); i > 0; i--) {
            in.readUnsignedShort();
            String methodName = utf[in.readUnsignedShort()];
            String descriptor = utf[in.readUnsignedShort()];
            List<Call> calls = new ArrayList<>();
            for (int a = in.readUnsignedShort(); a > 0; a--) {
                String attribute = utf[in.readUnsignedShort()];
                byte[] data = in.readNBytes(in.readInt());
                if (attribute.equals("Code")) {
                    readCalls(data, tag, first, second, utf, calls);
                }
            }
            methods.add(new Method(name + "#" + methodName + descriptor, descriptor, calls));
        }
        String signature = null;
        for (int a = in.readUnsignedShort(); a > 0; a--) {
            String attribute = utf[in.readUnsignedShort()];
            byte[] data = in.readNBytes(in.readInt());
            if (attribute.equals("Signature")) {
                signature = utf[(data[0] & 0xFF) << 8 | data[1] & 0xFF];
            }
        }
        return new ClassInfo(name, superName, signature, methods);
    }

    private static void skipAttributes(DataInputStream in) throws IOException {
        for (int a = in.readUnsignedShort(); a > 0; a--) {
            in.readUnsignedShort();
            in.skipNBytes(in.readInt());
        }
    }

    /** Sammelt Aufrufe; Konstanten gelten bis zum nächsten Aufruf, der sie verbraucht. */
    private static void readCalls(byte[] data, int[] tag, int[] first, int[] second, String[] utf,
                                  List<Call> calls) {
        int length = u2(data, 4) << 16 | u2(data, 6);
        List<String> classes = new ArrayList<>();
        List<String> strings = new ArrayList<>();
        int base = 8;
        int pc = 0;
        while (pc < length) {
            int at = base + pc;
            int op = data[at] & 0xFF;
            if (op == 18 || op == 19) {
                int index = op == 18 ? data[at + 1] & 0xFF : u2(data, at + 1);
                if (tag[index] == 7) {
                    classes.add(utf[first[index]]);
                } else if (tag[index] == 8) {
                    strings.add(utf[first[index]]);
                }
            } else if (op >= 182 && op <= 185) {
                int ref = u2(data, at + 1);
                int nat = second[ref];
                Call call = new Call(utf[first[first[ref]]], utf[first[nat]], utf[second[nat]],
                        List.copyOf(classes), List.copyOf(strings));
                calls.add(call);
                // toString/getReader u. ä. liefern oft das erste Argument von fromJson; Konstanten dann behalten.
                if (call.name().equals("fromJson") || call.name().equals("forName")
                        || call.descriptor().contains("Ljava/lang/Class;")) {
                    classes.clear();
                    strings.clear();
                }
            }
            pc += instructionLength(data, base, pc);
        }
    }

    private static int instructionLength(byte[] data, int base, int pc) {
        int op = data[base + pc] & 0xFF;
        if (op == 170 || op == 171) {
            int operands = base + (pc + 4 & ~3);
            int end = op == 170
                    ? operands + 12 + 4 * (s4(data, operands + 8) - s4(data, operands + 4) + 1)
                    : operands + 8 + 8 * s4(data, operands + 4);
            return end - base - pc;
        }
        if (op == 196) {
            return (data[base + pc + 1] & 0xFF) == 132 ? 6 : 4;
        }
        if (op == 16 || op == 18 || op >= 21 && op <= 25 || op >= 54 && op <= 58 || op == 169 || op == 188) {
            return 2;
        }
        if (op == 17 || op == 19 || op == 20 || op == 132 || op >= 153 && op <= 168 || op >= 178 && op <= 184
                || op == 187 || op == 189 || op == 192 || op == 193 || op == 198 || op == 199) {
            return 3;
        }
        if (op == 197) {
            return 4;
        }
        if (op == 185 || op == 186 || op == 200 || op == 201) {
            return 5;
        }
        return 1;
    }

    private static int u2(byte[] data, int at) {
        return (data[at] & 0xFF) << 8 | data[at + 1] & 0xFF;
    }

    private static int s4(byte[] data, int at) {
        return u2(data, at) << 16 | u2(data, at + 2);
    }

    /**
     * Schreibt die Keep-Konfiguration.
     *
     * @param report Ergebnis
     * @param file   Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public static void write(Report report, Path file) throws IOException {
        Files.writeString(file, report.toKeepConfig(), StandardCharsets.UTF_8);
    }
}
