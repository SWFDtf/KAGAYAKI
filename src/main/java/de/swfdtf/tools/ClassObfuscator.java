package de.swfdtf.tools;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Benennt eine Menge von Klassendateien um und entfernt Debug-Angaben. Kein Ersatz für ProGuard: kein Entfernen
 * ungenutzten Codes, keine Verschleierung des Kontrollflusses.
 *
 * <p>Neue Namen hängen nur vom alten Namen ab (Hash), bleiben also über Builds gleich. Namen behalten:
 * Blocktypen ({@code VJavaUserTypes}, sie stehen in Spielständen), {@code @Keep}, {@code @VJava}-Methoden,
 * {@code @Save}-Felder, Namen von Klassen mit Annotationen aus {@code de.swfdtf.game} samt Unterklassen,
 * Enum- und Record-Zugriffe sowie alles, was eine Methode außerhalb der Menge überschreibt. Methoden- und
 * Feldnamen werden global je Name behandelt.</p>
 */
public final class ClassObfuscator {

    private static final String USER_TYPES = "de/swfdtf/vjava/gen/VJavaUserTypes";
    private static final String GENERATED_PACKAGE = "de/swfdtf/vjava/gen/";
    private static final String GAME_ANNOTATIONS = "Lde/swfdtf/game/";
    private static final String KEEP = "Lde/swfdtf/game/Keep;";
    private static final String VJAVA = "Lde/swfdtf/game/VJava;";
    private static final String SAVE = "Lde/swfdtf/game/Save;";
    private static final Set<String> MEMBER_ATTRIBUTES = Set.of("Code", "Exceptions", "ConstantValue", "Signature",
            "RuntimeVisibleAnnotations", "RuntimeVisibleParameterAnnotations", "AnnotationDefault");
    private static final Set<String> DATA_ATTRIBUTES =
            Stream.concat(MEMBER_ATTRIBUTES.stream(), Stream.of("MethodParameters")).collect(Collectors.toSet());
    private static final Set<String> CLASS_ATTRIBUTES = Set.of("InnerClasses", "EnclosingMethod", "Signature",
            "BootstrapMethods", "NestHost", "NestMembers", "PermittedSubclasses", "Record",
            "RuntimeVisibleAnnotations");
    private static final Set<String> KEPT_METHOD_NAMES = Set.of("<init>", "<clinit>", "main", "readObject",
            "writeObject", "readResolve", "writeReplace", "readObjectNoData");

    /**
     * Ergebnis eines Laufs.
     *
     * @param classes      Binärname (mit Punkten) zu Klassendatei
     * @param classMapping alter zu neuem Binärnamen (nur umbenannte)
     * @param mapping      lesbare Zuordnung für die Zuordnungsdatei
     */
    public record Result(Map<String, byte[]> classes, Map<String, String> classMapping, String mapping) {
    }

    private final Map<String, ClassFile> input = new TreeMap<>();
    private final ClassLoader external;
    private final Set<String> keptClasses = new HashSet<>();
    /** Klassen, deren Klassen-, Feld- und Parameternamen bleiben. */
    private final Set<String> data = new HashSet<>();
    private final Set<String> keptMethods = new HashSet<>();
    private final Set<String> keptFields = new HashSet<>();
    private final Map<String, String> classNames = new HashMap<>();
    private final Map<String, String> methodNames = new HashMap<>();
    private final Map<String, String> fieldNames = new HashMap<>();

    private ClassObfuscator(ClassLoader external) {
        this.external = external;
    }

    /**
     * Benennt Klassen um und entfernt Debug-Angaben.
     *
     * @param classes  Binärname zu Klassendatei; nur diese Klassen werden verändert
     * @param keep     zusätzliche Klassen (Binärnamen), die samt Mitgliedern bleiben
     * @param external Lader für Oberklassen und Schnittstellen außerhalb der Menge
     * @return umbenannte Klassen und Zuordnung
     */
    public static Result obfuscate(Map<String, byte[]> classes, Set<String> keep, ClassLoader external) {
        return obfuscate(classes, keep, Set.of(), external);
    }

    /**
     * Wie {@link #obfuscate(Map, Set, ClassLoader)}; fuer {@code data} bleiben ausserdem Klassen-, Feld- und
     * Parameternamen (sie werden gespeichert), nur Methoden ohne Annotation werden umbenannt.
     *
     * @param classes  Binärname zu Klassendatei
     * @param keep     Klassen, die samt Mitgliedern bleiben
     * @param data     Klassen, deren Daten ueber Namen gefunden werden (eigene {@code .java}-Klassen)
     * @param external Lader für Oberklassen und Schnittstellen außerhalb der Menge
     * @return umbenannte Klassen und Zuordnung
     */
    public static Result obfuscate(Map<String, byte[]> classes, Set<String> keep, Set<String> data,
                                   ClassLoader external) {
        ClassObfuscator obfuscator = new ClassObfuscator(external);
        for (byte[] bytes : classes.values()) {
            try {
                ClassFile file = ClassFile.read(bytes);
                obfuscator.input.put(file.name(), file);
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }
        keep.forEach(name -> obfuscator.keptClasses.add(name.replace('.', '/')));
        data.forEach(name -> obfuscator.data.add(name.replace('.', '/')));
        return obfuscator.run();
    }

    private Result run() {
        collectKeeps();
        assignNames();
        Map<String, byte[]> out = new LinkedHashMap<>();
        Map<String, String> mapped = new LinkedHashMap<>();
        StringBuilder mapping = new StringBuilder();
        for (ClassFile file : input.values()) {
            String oldName = file.name();
            String newName = mapClass(oldName);
            mapping.append(dots(oldName)).append(" -> ").append(dots(newName)).append('\n');
            for (Member field : file.fields) {
                line(mapping, field.name, fieldName(oldName, field.name));
            }
            for (Member method : file.methods) {
                line(mapping, method.name + method.descriptor, methodName(oldName, method.name, method.descriptor));
            }
            if (!newName.equals(oldName)) {
                mapped.put(dots(oldName), dots(newName));
            }
            try {
                out.put(dots(newName), new Rewriter(file).write());
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }
        return new Result(out, mapped, mapping.toString());
    }

    private static void line(StringBuilder mapping, String member, String newName) {
        if (!member.startsWith(newName)) {
            mapping.append("    ").append(member).append(" -> ").append(newName).append('\n');
        }
    }

    private void collectKeeps() {
        Set<String> keepAll = new HashSet<>(keptClasses);
        for (ClassFile file : input.values()) {
            String name = file.name();
            if (name.equals(USER_TYPES) || name.startsWith(USER_TYPES + "$")
                    || file.annotations.contains(KEEP) || (file.access & 0x2000) != 0) {
                keepAll.add(name);
            }
            // Wer eine Annotation aus de.swfdtf.game trägt, wird beim Namen gesucht oder gespeichert.
            if (marked(file.annotations) || file.fields.stream().anyMatch(f -> marked(f.annotations))
                    || file.methods.stream().anyMatch(m -> marked(m.annotations))) {
                keptClasses.add(name);
            }
        }
        // Unterklassen erben die markierten Mitglieder und stehen unter eigenem Namen im Spielstand.
        inherit(keepAll);
        keptClasses.addAll(keepAll);
        keptClasses.addAll(data);
        inherit(keptClasses);
        for (ClassFile file : input.values()) {
            boolean all = keepAll.contains(file.name());
            boolean isEnum = (file.access & 0x4000) != 0;
            for (Member field : file.fields) {
                if (all || data.contains(file.name()) || file.recordComponents.contains(field.name)
                        || field.annotations.contains(KEEP) || field.annotations.contains(SAVE)) {
                    keptFields.add(field.name);
                }
            }
            for (Member method : file.methods) {
                boolean annotated = method.annotations.contains(KEEP) || method.annotations.contains(VJAVA);
                boolean reflective = KEPT_METHOD_NAMES.contains(method.name)
                        || isEnum && (method.name.equals("values") || method.name.equals("valueOf"))
                        || file.recordComponents.contains(method.name) && method.descriptor.startsWith("()");
                if (all || annotated || reflective) {
                    keptMethods.add(method.name + method.descriptor);
                }
            }
        }
        Set<String> visited = new HashSet<>();
        for (ClassFile file : input.values()) {
            keepExternal(file.superName, visited);
            file.interfaces.forEach(type -> keepExternal(type, visited));
        }
        keepExternal("java/lang/Object", visited);
    }

    private static boolean marked(Set<String> annotations) {
        return annotations.stream().anyMatch(a -> a.startsWith(GAME_ANNOTATIONS));
    }

    /** Ergänzt {@code names} um alle Klassen der Menge, die eine davon erweitern oder implementieren. */
    private void inherit(Set<String> names) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (ClassFile file : input.values()) {
                if (!names.contains(file.name()) && (names.contains(file.superName)
                        || file.interfaces.stream().anyMatch(names::contains))) {
                    changed = names.add(file.name());
                }
            }
        }
    }

    private void keepExternal(String name, Set<String> visited) {
        if (name == null || input.containsKey(name) || !visited.add(name)) {
            return;
        }
        try {
            keepMethodsOf(Class.forName(dots(name), false, external), new HashSet<>());
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException("Oberklasse nicht gefunden: " + dots(name), ex);
        }
    }

    private void keepMethodsOf(Class<?> type, Set<Class<?>> seen) {
        if (type == null || !seen.add(type)) {
            return;
        }
        for (Method method : type.getDeclaredMethods()) {
            keptMethods.add(method.getName() + java.lang.invoke.MethodType
                    .methodType(method.getReturnType(), method.getParameterTypes()).toMethodDescriptorString());
        }
        keepMethodsOf(type.getSuperclass(), seen);
        for (Class<?> parent : type.getInterfaces()) {
            keepMethodsOf(parent, seen);
        }
    }

    private void assignNames() {
        // Ein Paket wird nur aufgelöst, wenn keine Klasse darin ihren Namen behält (paketprivate Zugriffe).
        Set<String> fixedPackages = new HashSet<>();
        fixedPackages.add(GENERATED_PACKAGE);
        keptClasses.forEach(name -> fixedPackages.add(packageOf(name)));
        Set<String> used = new HashSet<>(input.keySet());
        for (String name : new TreeSet<>(input.keySet())) {
            if (!keptClasses.contains(name)) {
                String pack = fixedPackages.contains(packageOf(name)) ? packageOf(name) : "o/";
                classNames.put(name, unique(pack, name, used));
            }
        }
        Set<String> usedMethods = new HashSet<>();
        Set<String> usedFields = new HashSet<>();
        Set<String> methods = new TreeSet<>();
        Set<String> fields = new TreeSet<>();
        for (ClassFile file : input.values()) {
            file.methods.forEach(m -> {
                methods.add(m.name);
                usedMethods.add(m.name);
            });
            file.fields.forEach(f -> {
                fields.add(f.name);
                usedFields.add(f.name);
            });
        }
        methods.stream().filter(m -> !KEPT_METHOD_NAMES.contains(m))
                .forEach(m -> methodNames.put(m, unique("", m, usedMethods)));
        fields.forEach(f -> fieldNames.put(f, unique("", f, usedFields)));
    }

    private static String unique(String prefix, String original, Set<String> used) {
        for (int salt = 0;; salt++) {
            byte[] hash;
            try {
                hash = MessageDigest.getInstance("SHA-256")
                        .digest(("kagayaki" + salt + ':' + original).getBytes(StandardCharsets.UTF_8));
            } catch (NoSuchAlgorithmException ex) {
                throw new IllegalStateException(ex);
            }
            String name = prefix + 'z' + new BigInteger(1, hash).shiftRight(216).toString(36);
            if (used.add(name)) {
                return name;
            }
        }
    }

    private static String packageOf(String name) {
        return name.substring(0, name.lastIndexOf('/') + 1);
    }

    private static String dots(String name) {
        return name.replace('/', '.');
    }

    private String mapClass(String name) {
        if (name.startsWith("[")) {
            return mapDescriptor(name);
        }
        return classNames.getOrDefault(name, name);
    }

    private String mapDescriptor(String descriptor) {
        StringBuilder out = new StringBuilder(descriptor.length());
        for (int i = 0; i < descriptor.length(); i++) {
            char c = descriptor.charAt(i);
            out.append(c);
            if (c == 'L') {
                int end = descriptor.indexOf(';', i);
                out.append(mapClass(descriptor.substring(i + 1, end))).append(';');
                i = end;
            }
        }
        return out.toString();
    }

    private boolean declares(String owner, String name, String descriptor, boolean field) {
        ClassFile file = input.get(owner);
        if (file == null) {
            return false;
        }
        for (Member member : field ? file.fields : file.methods) {
            if (member.name.equals(name) && member.descriptor.equals(descriptor)) {
                return true;
            }
        }
        if (declares(file.superName, name, descriptor, field)) {
            return true;
        }
        return file.interfaces.stream().anyMatch(type -> declares(type, name, descriptor, field));
    }

    private String methodName(String owner, String name, String descriptor) {
        return !keptMethods.contains(name + descriptor) && declares(owner, name, descriptor, false)
                ? methodNames.getOrDefault(name, name) : name;
    }

    private String fieldName(String owner, String name) {
        ClassFile file = input.get(owner);
        if (file == null) {
            return name;
        }
        if (file.fields.stream().anyMatch(f -> f.name.equals(name))) {
            return keptFields.contains(name) ? name : fieldNames.get(name);
        }
        for (String type : file.interfaces) {
            String mapped = fieldName(type, name);
            if (!mapped.equals(name)) {
                return mapped;
            }
        }
        return fieldName(file.superName, name);
    }

    /** Konstantenpool-Eintrag: Utf8 als Text, sonst Verweise bzw. Rohbytes. */
    private static final class Constant {
        private final int tag;
        private int first;
        private int second;
        private String text;
        private byte[] raw;

        private Constant(int tag) {
            this.tag = tag;
        }
    }

    private record Attribute(String name, byte[] data) {
    }

    private static final class Member {
        private int access;
        private String name;
        private String descriptor;
        private final List<Attribute> attributes = new ArrayList<>();
        private final Set<String> annotations = new HashSet<>();
    }

    /** Gelesene Klassendatei. */
    private static final class ClassFile {
        private int version;
        private Constant[] pool;
        private int access;
        private int thisIndex;
        private int superIndex;
        private String superName;
        private final List<Integer> interfaceIndexes = new ArrayList<>();
        private final List<String> interfaces = new ArrayList<>();
        private final List<Member> fields = new ArrayList<>();
        private final List<Member> methods = new ArrayList<>();
        private final List<Attribute> attributes = new ArrayList<>();
        private final Set<String> annotations = new HashSet<>();
        private final Set<String> recordComponents = new HashSet<>();

        String name() {
            return className(thisIndex);
        }

        String utf(int index) {
            return pool[index].text;
        }

        String className(int index) {
            return index == 0 ? null : utf(pool[index].first);
        }

        static ClassFile read(byte[] bytes) throws IOException {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
            ClassFile file = new ClassFile();
            in.readInt();
            file.version = in.readInt();
            file.pool = new Constant[in.readUnsignedShort()];
            for (int i = 1; i < file.pool.length; i++) {
                Constant c = new Constant(in.readUnsignedByte());
                file.pool[i] = c;
                switch (c.tag) {
                    case 1 -> c.text = in.readUTF();
                    case 3, 4 -> c.raw = in.readNBytes(4);
                    case 5, 6 -> {
                        c.raw = in.readNBytes(8);
                        i++;
                    }
                    case 7, 8, 16 -> c.first = in.readUnsignedShort();
                    case 9, 10, 11, 12, 17, 18 -> {
                        c.first = in.readUnsignedShort();
                        c.second = in.readUnsignedShort();
                    }
                    case 15 -> {
                        c.first = in.readUnsignedByte();
                        c.second = in.readUnsignedShort();
                    }
                    default -> throw new IOException("Unbekannter Konstantenpool-Eintrag " + c.tag);
                }
            }
            file.access = in.readUnsignedShort();
            file.thisIndex = in.readUnsignedShort();
            file.superIndex = in.readUnsignedShort();
            file.superName = file.className(file.superIndex);
            for (int i = in.readUnsignedShort(); i > 0; i--) {
                int index = in.readUnsignedShort();
                file.interfaceIndexes.add(index);
                file.interfaces.add(file.className(index));
            }
            file.readMembers(in, file.fields);
            file.readMembers(in, file.methods);
            file.readAttributes(in, file.attributes);
            for (Attribute attribute : file.attributes) {
                DataInputStream data = new DataInputStream(new ByteArrayInputStream(attribute.data));
                if (attribute.name.equals("RuntimeVisibleAnnotations")) {
                    file.readAnnotationTypes(data, file.annotations);
                } else if (attribute.name.equals("Record")) {
                    for (int i = data.readUnsignedShort(); i > 0; i--) {
                        file.recordComponents.add(file.utf(data.readUnsignedShort()));
                        data.readUnsignedShort();
                        file.readAttributes(data, new ArrayList<>());
                    }
                }
            }
            return file;
        }

        private void readMembers(DataInputStream in, List<Member> members) throws IOException {
            for (int i = in.readUnsignedShort(); i > 0; i--) {
                Member member = new Member();
                member.access = in.readUnsignedShort();
                member.name = utf(in.readUnsignedShort());
                member.descriptor = utf(in.readUnsignedShort());
                readAttributes(in, member.attributes);
                for (Attribute attribute : member.attributes) {
                    if (attribute.name.equals("RuntimeVisibleAnnotations")) {
                        readAnnotationTypes(new DataInputStream(new ByteArrayInputStream(attribute.data)),
                                member.annotations);
                    }
                }
                members.add(member);
            }
        }

        private void readAttributes(DataInputStream in, List<Attribute> attributes) throws IOException {
            for (int i = in.readUnsignedShort(); i > 0; i--) {
                String name = utf(in.readUnsignedShort());
                attributes.add(new Attribute(name, in.readNBytes(in.readInt())));
            }
        }

        private void readAnnotationTypes(DataInputStream in, Set<String> types) throws IOException {
            for (int i = in.readUnsignedShort(); i > 0; i--) {
                types.add(utf(in.readUnsignedShort()));
                for (int pairs = in.readUnsignedShort(); pairs > 0; pairs--) {
                    in.readUnsignedShort();
                    skipValue(in);
                }
            }
        }

        private void skipValue(DataInputStream in) throws IOException {
            int tag = in.readUnsignedByte();
            if (tag == 'e') {
                in.readInt();
            } else if (tag == '@') {
                in.readUnsignedShort();
                for (int pairs = in.readUnsignedShort(); pairs > 0; pairs--) {
                    in.readUnsignedShort();
                    skipValue(in);
                }
            } else if (tag == '[') {
                for (int i = in.readUnsignedShort(); i > 0; i--) {
                    skipValue(in);
                }
            } else {
                in.readUnsignedShort();
            }
        }
    }

    /**
     * Schreibt eine Klasse neu. Alle Utf8- und NameAndType-Plätze werden frisch vergeben, damit kein alter Name im
     * Pool liegen bleibt; die Indizes aller anderen Einträge (und damit der Bytecode) bleiben.
     */
    private final class Rewriter {
        private final ClassFile file;
        private final String owner;
        private final List<Constant> pool = new ArrayList<>();
        private final List<Integer> freeUtf = new ArrayList<>();
        private final List<Integer> freeNat = new ArrayList<>();
        private final Map<String, Integer> utfs = new HashMap<>();
        private final Map<String, Integer> nats = new HashMap<>();
        private int nextUtf;
        private int nextNat;

        Rewriter(ClassFile file) {
            this.file = file;
            this.owner = file.name();
            for (int i = 0; i < file.pool.length; i++) {
                Constant old = file.pool[i];
                Constant copy = null;
                if (old != null) {
                    copy = new Constant(old.tag);
                    copy.first = old.first;
                    copy.second = old.second;
                    copy.raw = old.raw;
                    if (old.tag == 1) {
                        copy.text = "";
                        freeUtf.add(i);
                    } else if (old.tag == 12) {
                        freeNat.add(i);
                    }
                }
                pool.add(copy);
            }
        }

        private int utf(String text) {
            return utfs.computeIfAbsent(text, t -> {
                int index = nextUtf < freeUtf.size() ? freeUtf.get(nextUtf++) : append(1);
                pool.get(index).text = t;
                return index;
            });
        }

        private int nameAndType(String name, String descriptor) {
            return nats.computeIfAbsent(name + ' ' + descriptor, key -> {
                int index = nextNat < freeNat.size() ? freeNat.get(nextNat++) : append(12);
                pool.get(index).first = utf(name);
                pool.get(index).second = utf(descriptor);
                return index;
            });
        }

        private int append(int tag) {
            if (pool.size() >= 0xFFFF) {
                throw new IllegalStateException("Konstantenpool voll: " + owner);
            }
            pool.add(new Constant(tag));
            return pool.size() - 1;
        }

        private void rewritePool() throws IOException {
            for (int i = 1; i < file.pool.length; i++) {
                Constant old = file.pool[i];
                if (old == null) {
                    continue;
                }
                Constant copy = pool.get(i);
                switch (old.tag) {
                    case 7 -> copy.first = utf(mapClass(file.utf(old.first)));
                    case 8 -> copy.first = utf(file.utf(old.first));
                    case 16 -> copy.first = utf(mapDescriptor(file.utf(old.first)));
                    case 9, 10, 11 -> {
                        Constant nat = file.pool[old.second];
                        String target = file.className(old.first);
                        String name = file.utf(nat.first);
                        String descriptor = file.utf(nat.second);
                        String mapped = old.tag == 9 ? fieldName(target, name) : methodName(target, name, descriptor);
                        copy.second = nameAndType(mapped, mapDescriptor(descriptor));
                    }
                    case 17, 18 -> {
                        Constant nat = file.pool[old.second];
                        String name = file.utf(nat.first);
                        String descriptor = file.utf(nat.second);
                        if (old.tag == 18) {
                            name = lambdaName(old.first, name, descriptor);
                        }
                        copy.second = nameAndType(name, mapDescriptor(descriptor));
                    }
                    default -> {
                    }
                }
            }
        }

        /** Bei Lambdas ist der Name der Methodenname der Schnittstelle, die auch in der Menge liegen kann. */
        private String lambdaName(int bootstrap, String name, String descriptor) throws IOException {
            for (Attribute attribute : file.attributes) {
                if (!attribute.name.equals("BootstrapMethods")) {
                    continue;
                }
                DataInputStream in = new DataInputStream(new ByteArrayInputStream(attribute.data));
                in.readUnsignedShort();
                for (int i = 0;; i++) {
                    Constant handle = file.pool[in.readUnsignedShort()];
                    int[] arguments = new int[in.readUnsignedShort()];
                    for (int a = 0; a < arguments.length; a++) {
                        arguments[a] = in.readUnsignedShort();
                    }
                    if (i == bootstrap) {
                        String factory = file.className(file.pool[handle.second].first);
                        if (!"java/lang/invoke/LambdaMetafactory".equals(factory)) {
                            return name;
                        }
                        String type = descriptor.substring(descriptor.indexOf(')') + 2, descriptor.length() - 1);
                        return methodName(type, name, file.utf(file.pool[arguments[0]].first));
                    }
                }
            }
            return name;
        }

        byte[] write() throws IOException {
            rewritePool();
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(body);
            out.writeShort(file.access);
            out.writeShort(file.thisIndex);
            out.writeShort(file.superIndex);
            out.writeShort(file.interfaceIndexes.size());
            for (int index : file.interfaceIndexes) {
                out.writeShort(index);
            }
            writeMembers(out, file.fields, true);
            writeMembers(out, file.methods, false);
            writeAttributes(out, file.attributes, CLASS_ATTRIBUTES);

            // Nicht neu vergebene NameAndType-Plätze bleiben gültig, tragen aber keine alten Namen.
            for (int i = nextNat; i < freeNat.size(); i++) {
                Constant unused = pool.get(freeNat.get(i));
                unused.first = utf("z");
                unused.second = utf("()V");
            }

            ByteArrayOutputStream result = new ByteArrayOutputStream();
            DataOutputStream head = new DataOutputStream(result);
            head.writeInt(0xCAFEBABE);
            head.writeInt(file.version);
            head.writeShort(pool.size());
            for (Constant c : pool) {
                if (c == null) {
                    continue;
                }
                head.writeByte(c.tag);
                switch (c.tag) {
                    case 1 -> head.writeUTF(c.text);
                    case 3, 4, 5, 6 -> head.write(c.raw);
                    case 7, 8, 16 -> head.writeShort(c.first);
                    case 15 -> {
                        head.writeByte(c.first);
                        head.writeShort(c.second);
                    }
                    default -> {
                        head.writeShort(c.first);
                        head.writeShort(c.second);
                    }
                }
            }
            body.writeTo(head);
            return result.toByteArray();
        }

        private void writeMembers(DataOutputStream out, List<Member> members, boolean field) throws IOException {
            out.writeShort(members.size());
            for (Member member : members) {
                out.writeShort(member.access);
                out.writeShort(utf(field ? fieldName(owner, member.name)
                        : methodName(owner, member.name, member.descriptor)));
                out.writeShort(utf(mapDescriptor(member.descriptor)));
                // Ohne Parameternamen lassen sich Records und Konstruktoren mit Argumenten nicht laden.
                writeAttributes(out, member.attributes, data.contains(owner) ? DATA_ATTRIBUTES : MEMBER_ATTRIBUTES);
            }
        }

        private void writeAttributes(DataOutputStream out, List<Attribute> attributes, Set<String> allowed)
                throws IOException {
            Map<String, byte[]> kept = new LinkedHashMap<>();
            for (Attribute attribute : attributes) {
                if (allowed.contains(attribute.name)) {
                    byte[] data = rewrite(attribute);
                    if (data != null) {
                        kept.put(attribute.name, data);
                    }
                }
            }
            out.writeShort(kept.size());
            for (Map.Entry<String, byte[]> attribute : kept.entrySet()) {
                out.writeShort(utf(attribute.getKey()));
                out.writeInt(attribute.getValue().length);
                out.write(attribute.getValue());
            }
        }

        private byte[] rewrite(Attribute attribute) throws IOException {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(attribute.data));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            switch (attribute.name) {
                case "Code" -> rewriteCode(in, out);
                case "Signature" -> out.writeShort(utf(signature(file.utf(in.readUnsignedShort()))));
                case "RuntimeVisibleAnnotations" -> annotations(in, out);
                case "RuntimeVisibleParameterAnnotations" -> {
                    int parameters = in.readUnsignedByte();
                    out.writeByte(parameters);
                    for (int i = 0; i < parameters; i++) {
                        annotations(in, out);
                    }
                }
                case "AnnotationDefault" -> value(in, out);
                case "MethodParameters" -> {
                    int parameters = in.readUnsignedByte();
                    out.writeByte(parameters);
                    for (int i = 0; i < parameters; i++) {
                        int name = in.readUnsignedShort();
                        out.writeShort(name == 0 ? 0 : utf(file.utf(name)));
                        out.writeShort(in.readUnsignedShort());
                    }
                }
                case "InnerClasses" -> {
                    return innerClasses(in);
                }
                case "EnclosingMethod" -> {
                    // Nur für unveränderte äußere Klassen und ohne Methodenbezug.
                    int outer = in.readUnsignedShort();
                    if (classNames.containsKey(owner) || classNames.containsKey(file.className(outer))) {
                        return null;
                    }
                    out.writeShort(outer);
                    out.writeShort(0);
                }
                case "Record" -> {
                    int count = in.readUnsignedShort();
                    out.writeShort(count);
                    for (int i = 0; i < count; i++) {
                        out.writeShort(utf(file.utf(in.readUnsignedShort())));
                        out.writeShort(utf(mapDescriptor(file.utf(in.readUnsignedShort()))));
                        List<Attribute> nested = new ArrayList<>();
                        file.readAttributes(in, nested);
                        writeAttributes(out, nested, MEMBER_ATTRIBUTES);
                    }
                }
                default -> {
                    return attribute.data;
                }
            }
            return bytes.toByteArray();
        }

        private void rewriteCode(DataInputStream in, DataOutputStream out) throws IOException {
            out.writeInt(in.readInt());
            int length = in.readInt();
            out.writeInt(length);
            out.write(in.readNBytes(length));
            int handlers = in.readUnsignedShort();
            out.writeShort(handlers);
            out.write(in.readNBytes(handlers * 8));
            List<Attribute> nested = new ArrayList<>();
            file.readAttributes(in, nested);
            writeAttributes(out, nested, Set.of("StackMapTable"));
        }

        private byte[] innerClasses(DataInputStream in) throws IOException {
            ByteArrayOutputStream entries = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(entries);
            int kept = 0;
            for (int i = in.readUnsignedShort(); i > 0; i--) {
                int inner = in.readUnsignedShort();
                int outer = in.readUnsignedShort();
                int name = in.readUnsignedShort();
                int access = in.readUnsignedShort();
                if (classNames.containsKey(file.className(inner))
                        || outer != 0 && classNames.containsKey(file.className(outer))) {
                    continue;
                }
                out.writeShort(inner);
                out.writeShort(outer);
                out.writeShort(name == 0 ? 0 : utf(file.utf(name)));
                out.writeShort(access);
                kept++;
            }
            if (kept == 0) {
                return null;
            }
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            new DataOutputStream(result).writeShort(kept);
            entries.writeTo(result);
            return result.toByteArray();
        }

        private void annotations(DataInputStream in, DataOutputStream out) throws IOException {
            int count = in.readUnsignedShort();
            out.writeShort(count);
            for (int i = 0; i < count; i++) {
                annotation(in, out);
            }
        }

        private void annotation(DataInputStream in, DataOutputStream out) throws IOException {
            out.writeShort(utf(mapDescriptor(file.utf(in.readUnsignedShort()))));
            int pairs = in.readUnsignedShort();
            out.writeShort(pairs);
            for (int i = 0; i < pairs; i++) {
                out.writeShort(utf(file.utf(in.readUnsignedShort())));
                value(in, out);
            }
        }

        private void value(DataInputStream in, DataOutputStream out) throws IOException {
            int tag = in.readUnsignedByte();
            out.writeByte(tag);
            switch (tag) {
                case 'e' -> {
                    out.writeShort(utf(mapDescriptor(file.utf(in.readUnsignedShort()))));
                    out.writeShort(utf(file.utf(in.readUnsignedShort())));
                }
                case 'c' -> out.writeShort(utf(mapDescriptor(file.utf(in.readUnsignedShort()))));
                case 's' -> out.writeShort(utf(file.utf(in.readUnsignedShort())));
                case '@' -> annotation(in, out);
                case '[' -> {
                    int count = in.readUnsignedShort();
                    out.writeShort(count);
                    for (int i = 0; i < count; i++) {
                        value(in, out);
                    }
                }
                default -> out.writeShort(in.readUnsignedShort());
            }
        }

        /** Ersetzt die Klassennamen in einer generischen Signatur. */
        private String signature(String text) {
            StringBuilder out = new StringBuilder(text.length());
            int i = 0;
            if (text.startsWith("<")) {
                out.append('<');
                i = 1;
                while (text.charAt(i) != '>') {
                    int colon = text.indexOf(':', i);
                    out.append(text, i, colon);
                    i = colon;
                    while (text.charAt(i) == ':') {
                        out.append(':');
                        i++;
                        if (text.charAt(i) != ':') {
                            i = type(text, i, out);
                        }
                    }
                }
                out.append('>');
                i++;
            }
            while (i < text.length()) {
                char c = text.charAt(i);
                if (c == '(' || c == ')' || c == '^') {
                    out.append(c);
                    i++;
                } else {
                    i = type(text, i, out);
                }
            }
            return out.toString();
        }

        private int type(String text, int i, StringBuilder out) {
            char c = text.charAt(i);
            if (c == '[' || c == '+' || c == '-') {
                out.append(c);
                return type(text, i + 1, out);
            }
            if (c == 'T') {
                int end = text.indexOf(';', i);
                out.append(text, i, end + 1);
                return end + 1;
            }
            if (c != 'L') {
                out.append(c);
                return i + 1;
            }
            int end = i + 1;
            while ("<;.".indexOf(text.charAt(end)) < 0) {
                end++;
            }
            out.append('L').append(mapClass(text.substring(i + 1, end)));
            i = end;
            while (text.charAt(i) != ';') {
                if (text.charAt(i) == '<') {
                    out.append('<');
                    i++;
                    while (text.charAt(i) != '>') {
                        i = type(text, i, out);
                    }
                    out.append('>');
                    i++;
                } else {
                    out.append(text.charAt(i++));
                }
            }
            out.append(';');
            return i + 1;
        }
    }
}
