package de.swfdtf.core;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Statischer Bytecode-Check gegen nichtdeterministische JVM-Nebeneffekte ({@code #2247}).
 *
 * <p>Regel {@code KDET001}: In Klassen mit {@link Deterministic} darf nicht über eine {@code java.util.HashMap}
 * oder {@code java.util.HashSet} iteriert werden ({@code iterator}, {@code forEach}, {@code stream},
 * {@code keySet}/{@code values}/{@code entrySet}, {@code toArray} …), weil deren Reihenfolge von Hashcodes,
 * Kapazität und JVM-Version abhängt. Der Check liest Klassendateien mit einem eigenen Parser (JVMS §4, ohne ASM)
 * und verfolgt pro Methode einen vereinfachten Operandenstack: Ein Wert gilt als „Hash-Collection“, wenn er aus
 * {@code new HashMap/HashSet}, einem Aufruf/Feld mit Typ {@code HashMap}/{@code HashSet}, einer damit belegten
 * lokalen Variable oder einem damit belegten Feld der Klasse stammt. Unbekannte Instruktionen verwerfen den
 * Stack-Zustand (konservativ: lieber eine Iteration übersehen als Fehlalarme). Reflexion und Werte über
 * Methodengrenzen hinweg (Parameter) werden nicht verfolgt.</p>
 */
public final class DeterministicMathGuard {

    /** Regelkennung für unsortierte Hash-Iterationen. */
    public static final String KDET001 = "KDET001";

    private static final String ANNOTATION_DESCRIPTOR = "Lde/swfdtf/core/Deterministic;";
    private static final Set<String> HASH_TYPES = Set.of("java/util/HashMap", "java/util/HashSet");
    private static final Set<String> ITERATION_METHODS = Set.of("iterator", "spliterator", "forEach", "stream",
            "parallelStream", "keySet", "values", "entrySet", "toArray");
    private static final int CLASS_MAGIC = 0xCAFEBABE;
    private static final int TAG_UTF8 = 1;
    private static final int TAG_CLASS = 7;

    /**
     * Ein gefundener Verstoß.
     *
     * @param rule       Regelkennung (z. B. {@link #KDET001})
     * @param className  interner Klassenname
     * @param method     Methodenname
     * @param bytecodeOffset Offset der Instruktion im Code-Attribut
     * @param call       aufgerufene Methode ({@code Owner.name})
     */
    public record Violation(String rule, String className, String method, int bytecodeOffset, String call) {

        /**
         * Lesbare Build-Meldung.
         *
         * @return z. B. {@code KDET001 de/x/Foo.run@12: unsortierte Hash-Iteration über java/util/Map.entrySet}
         */
        public String describe() {
            return rule + " " + className + "." + method + "@" + bytecodeOffset
                    + ": unsortierte Hash-Iteration über " + call;
        }
    }

    private DeterministicMathGuard() {
    }

    /**
     * Analysiert eine Klassendatei. Klassen ohne {@link Deterministic} liefern immer eine leere Liste.
     *
     * @param classBytes Inhalt der {@code .class}-Datei
     * @return gefundene {@code KDET001}-Verstöße
     * @throws IOException bei beschädigter Klassendatei
     */
    public static List<Violation> scan(byte[] classBytes) throws IOException {
        Objects.requireNonNull(classBytes, "classBytes");
        ClassModel model = ClassModel.parse(classBytes);
        if (!model.deterministic) {
            return List.of();
        }
        Set<String> hashFields = new LinkedHashSet<>();
        for (FieldInfo field : model.fields) {
            if (isHashDescriptor(field.descriptor)) {
                hashFields.add(field.name);
            }
        }
        // Zwei Durchläufe: erst Felder ermitteln, die mit Hash-Collections belegt werden, dann Iterationen.
        for (MethodInfo method : model.methods) {
            analyze(model, method, hashFields, null);
        }
        List<Violation> violations = new ArrayList<>();
        for (MethodInfo method : model.methods) {
            analyze(model, method, hashFields, violations);
        }
        return Collections.unmodifiableList(violations);
    }

    /**
     * Analysiert rekursiv alle Klassendateien unterhalb eines Verzeichnisses (sortiert, reproduzierbar).
     *
     * @param classesRoot Wurzel, z. B. {@code build/classes/java/main}
     * @return alle Verstöße
     * @throws IOException bei Lesefehlern oder beschädigten Klassendateien
     */
    public static List<Violation> scanDirectory(Path classesRoot) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(classesRoot)) {
            files = walk.filter(p -> p.toString().endsWith(".class")).sorted().toList();
        }
        List<Violation> violations = new ArrayList<>();
        for (Path file : files) {
            violations.addAll(scan(Files.readAllBytes(file)));
        }
        return Collections.unmodifiableList(violations);
    }

    /**
     * Build-Gate: wirft bei mindestens einem Verstoß.
     *
     * @param classesRoot Wurzel der kompilierten Klassen
     * @throws IOException           bei Lesefehlern
     * @throws IllegalStateException mit allen {@code KDET001}-Meldungen, falls Verstöße existieren
     */
    public static void requireClean(Path classesRoot) throws IOException {
        List<Violation> violations = scanDirectory(classesRoot);
        if (!violations.isEmpty()) {
            StringBuilder message = new StringBuilder("Determinismus-Check fehlgeschlagen:");
            for (Violation violation : violations) {
                message.append(System.lineSeparator()).append(violation.describe());
            }
            throw new IllegalStateException(message.toString());
        }
    }

    // ------------------------------------------------------------------------------------------------------------

    private static boolean isHashDescriptor(String descriptor) {
        return descriptor.equals("Ljava/util/HashMap;") || descriptor.equals("Ljava/util/HashSet;");
    }

    private static void analyze(ClassModel model, MethodInfo method, Set<String> hashFields,
                                List<Violation> violations) {
        byte[] code = method.code;
        if (code == null) {
            return;
        }
        List<Boolean> stack = new ArrayList<>();
        Set<Integer> hashLocals = new LinkedHashSet<>();
        int pc = 0;
        while (pc < code.length) {
            int op = code[pc] & 0xFF;
            int length = instructionLength(code, pc);
            switch (op) {
                case 0x19 -> stack.add(hashLocals.contains(code[pc + 1] & 0xFF));
                case 0x2A, 0x2B, 0x2C, 0x2D -> stack.add(hashLocals.contains(op - 0x2A));
                case 0x3A -> storeLocal(stack, hashLocals, code[pc + 1] & 0xFF);
                case 0x4B, 0x4C, 0x4D, 0x4E -> storeLocal(stack, hashLocals, op - 0x4B);
                case 0xC4 -> {
                    int wideOp = code[pc + 1] & 0xFF;
                    int index = u2(code, pc + 2);
                    if (wideOp == 0x19) {
                        stack.add(hashLocals.contains(index));
                    } else if (wideOp == 0x3A) {
                        storeLocal(stack, hashLocals, index);
                    } else {
                        stack.clear();
                    }
                }
                case 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08, 0x09, 0x0A, 0x0B, 0x0C, 0x0D, 0x0E, 0x0F,
                     0x10, 0x11, 0x12, 0x13, 0x14, 0x15, 0x16, 0x17, 0x18, 0x1A, 0x1B, 0x1C, 0x1D, 0x1E, 0x1F,
                     0x20, 0x21, 0x22, 0x23, 0x24, 0x25, 0x26, 0x27, 0x28, 0x29 -> stack.add(Boolean.FALSE);
                case 0x59 -> {
                    if (stack.isEmpty()) {
                        stack.add(Boolean.FALSE);
                    } else {
                        stack.add(stack.get(stack.size() - 1));
                    }
                }
                case 0x57 -> pop(stack);
                case 0xC0 -> {
                    // checkcast: Wert bleibt erhalten
                }
                case 0xBB -> stack.add(Boolean.FALSE);
                case 0xB2 -> {
                    MemberRef ref = model.memberRef(u2(code, pc + 1));
                    stack.add(isHashField(model, ref, hashFields));
                }
                case 0xB4 -> {
                    MemberRef ref = model.memberRef(u2(code, pc + 1));
                    pop(stack);
                    stack.add(isHashField(model, ref, hashFields));
                }
                case 0xB3, 0xB5 -> {
                    MemberRef ref = model.memberRef(u2(code, pc + 1));
                    boolean value = pop(stack);
                    if (op == 0xB5) {
                        pop(stack);
                    }
                    if (value && ref.owner.equals(model.name)) {
                        hashFields.add(ref.name);
                    }
                }
                case 0xB6, 0xB7, 0xB8, 0xB9 -> invoke(model, method, op, pc, code, stack, violations);
                case 0xBA -> {
                    MemberRef ref = model.dynamicRef(u2(code, pc + 1));
                    popArguments(stack, ref.descriptor);
                    if (!ref.descriptor.endsWith(")V")) {
                        stack.add(Boolean.FALSE);
                    }
                }
                default -> stack.clear();
            }
            pc += length;
        }
    }

    private static boolean isHashField(ClassModel model, MemberRef ref, Set<String> hashFields) {
        return isHashDescriptor(ref.descriptor) || (ref.owner.equals(model.name) && hashFields.contains(ref.name));
    }

    private static void invoke(ClassModel model, MethodInfo method, int op, int pc, byte[] code,
                               List<Boolean> stack, List<Violation> violations) {
        MemberRef ref = model.memberRef(u2(code, pc + 1));
        popArguments(stack, ref.descriptor);
        boolean receiverHash = op != 0xB8 && pop(stack);
        if (op == 0xB7 && ref.name.equals("<init>")) {
            if (HASH_TYPES.contains(ref.owner) && !stack.isEmpty()) {
                // Das per dup verbliebene, nun initialisierte Objekt ist eine Hash-Collection.
                stack.set(stack.size() - 1, Boolean.TRUE);
            }
            return;
        }
        boolean iteration = ITERATION_METHODS.contains(ref.name);
        if (receiverHash && iteration && violations != null) {
            violations.add(new Violation(KDET001, model.name, method.name, pc, ref.owner + "." + ref.name));
        }
        if (!ref.descriptor.endsWith(")V")) {
            String returnType = ref.descriptor.substring(ref.descriptor.indexOf(')') + 1);
            stack.add(isHashDescriptor(returnType));
        }
    }

    private static void storeLocal(List<Boolean> stack, Set<Integer> hashLocals, int index) {
        if (pop(stack)) {
            hashLocals.add(index);
        } else {
            hashLocals.remove(index);
        }
    }

    private static boolean pop(List<Boolean> stack) {
        return !stack.isEmpty() && stack.remove(stack.size() - 1);
    }

    private static void popArguments(List<Boolean> stack, String descriptor) {
        int count = argumentCount(descriptor);
        for (int i = 0; i < count; i++) {
            pop(stack);
        }
    }

    static int argumentCount(String descriptor) {
        int count = 0;
        int i = 1;
        while (descriptor.charAt(i) != ')') {
            char c = descriptor.charAt(i);
            while (c == '[') {
                c = descriptor.charAt(++i);
            }
            if (c == 'L') {
                i = descriptor.indexOf(';', i);
            }
            i++;
            count++;
        }
        return count;
    }

    private static int u2(byte[] code, int offset) {
        return ((code[offset] & 0xFF) << 8) | (code[offset + 1] & 0xFF);
    }

    private static int s4(byte[] code, int offset) {
        return ((code[offset] & 0xFF) << 24) | ((code[offset + 1] & 0xFF) << 16)
                | ((code[offset + 2] & 0xFF) << 8) | (code[offset + 3] & 0xFF);
    }

    /**
     * Länge einer JVM-Instruktion in Bytes (JVMS §6.5).
     *
     * @param code Code-Attribut
     * @param pc   Offset der Instruktion
     * @return Länge in Bytes
     */
    static int instructionLength(byte[] code, int pc) {
        int op = code[pc] & 0xFF;
        if (op == 0xAA) {
            int base = pc + 1 + ((4 - ((pc + 1) % 4)) % 4);
            int low = s4(code, base + 4);
            int high = s4(code, base + 8);
            return base - pc + 12 + 4 * (high - low + 1);
        }
        if (op == 0xAB) {
            int base = pc + 1 + ((4 - ((pc + 1) % 4)) % 4);
            int pairs = s4(code, base + 4);
            return base - pc + 8 + 8 * pairs;
        }
        if (op == 0xC4) {
            return (code[pc + 1] & 0xFF) == 0x84 ? 6 : 4;
        }
        if (op == 0x10 || op == 0x12 || (op >= 0x15 && op <= 0x19) || (op >= 0x36 && op <= 0x3A)
                || op == 0xA9 || op == 0xBC) {
            return 2;
        }
        if (op == 0x11 || op == 0x13 || op == 0x14 || op == 0x84 || (op >= 0x99 && op <= 0xA8)
                || (op >= 0xB2 && op <= 0xB8) || op == 0xBB || op == 0xBD || op == 0xC0 || op == 0xC1
                || op == 0xC6 || op == 0xC7) {
            return 3;
        }
        if (op == 0xC5) {
            return 4;
        }
        if (op == 0xB9 || op == 0xBA || op == 0xC8 || op == 0xC9) {
            return 5;
        }
        return 1;
    }

    // ------------------------------------------------------------------------------------------------------------

    private record FieldInfo(String name, String descriptor) {
    }

    private record MethodInfo(String name, byte[] code) {
    }

    private record MemberRef(String owner, String name, String descriptor) {
    }

    /** Minimales Klassenmodell: Konstantenpool, Felder, Methoden-Code, {@code @Deterministic}-Markierung. */
    private static final class ClassModel {

        private int[] tags;
        private String[] utf8;
        private int[] refA;
        private int[] refB;
        private String name;
        private boolean deterministic;
        private final List<FieldInfo> fields = new ArrayList<>();
        private final List<MethodInfo> methods = new ArrayList<>();

        static ClassModel parse(byte[] bytes) throws IOException {
            ClassModel model = new ClassModel();
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
            if (in.readInt() != CLASS_MAGIC) {
                throw new IOException("Keine gültige Klassendatei (Magic fehlt)");
            }
            in.readUnsignedShort();
            in.readUnsignedShort();
            model.readConstantPool(in);
            in.readUnsignedShort();
            model.name = model.className(in.readUnsignedShort());
            in.readUnsignedShort();
            int interfaces = in.readUnsignedShort();
            for (int i = 0; i < interfaces; i++) {
                in.readUnsignedShort();
            }
            int fieldCount = in.readUnsignedShort();
            for (int i = 0; i < fieldCount; i++) {
                in.readUnsignedShort();
                String fieldName = model.utf8[in.readUnsignedShort()];
                String descriptor = model.utf8[in.readUnsignedShort()];
                model.fields.add(new FieldInfo(fieldName, descriptor));
                skipAttributes(in);
            }
            int methodCount = in.readUnsignedShort();
            for (int i = 0; i < methodCount; i++) {
                in.readUnsignedShort();
                String methodName = model.utf8[in.readUnsignedShort()];
                in.readUnsignedShort();
                byte[] code = null;
                int attributes = in.readUnsignedShort();
                for (int a = 0; a < attributes; a++) {
                    String attributeName = model.utf8[in.readUnsignedShort()];
                    int length = in.readInt();
                    if (attributeName.equals("Code")) {
                        in.readUnsignedShort();
                        in.readUnsignedShort();
                        code = new byte[in.readInt()];
                        in.readFully(code);
                        in.skipNBytes(length - 8L - code.length);
                    } else {
                        in.skipNBytes(length);
                    }
                }
                model.methods.add(new MethodInfo(methodName, code));
            }
            int classAttributes = in.readUnsignedShort();
            for (int a = 0; a < classAttributes; a++) {
                String attributeName = model.utf8[in.readUnsignedShort()];
                int length = in.readInt();
                if (attributeName.equals("RuntimeVisibleAnnotations")
                        || attributeName.equals("RuntimeInvisibleAnnotations")) {
                    int count = in.readUnsignedShort();
                    for (int k = 0; k < count; k++) {
                        if (ANNOTATION_DESCRIPTOR.equals(model.readAnnotation(in))) {
                            model.deterministic = true;
                        }
                    }
                } else {
                    in.skipNBytes(length);
                }
            }
            return model;
        }

        private void readConstantPool(DataInputStream in) throws IOException {
            int count = in.readUnsignedShort();
            tags = new int[count];
            utf8 = new String[count];
            refA = new int[count];
            refB = new int[count];
            for (int i = 1; i < count; i++) {
                int tag = in.readUnsignedByte();
                tags[i] = tag;
                switch (tag) {
                    case TAG_UTF8 -> utf8[i] = in.readUTF();
                    case 3, 4 -> in.readInt();
                    case 5, 6 -> {
                        in.readLong();
                        i++;
                    }
                    case TAG_CLASS, 8, 16, 19, 20 -> refA[i] = in.readUnsignedShort();
                    case 9, 10, 11, 12, 17, 18 -> {
                        refA[i] = in.readUnsignedShort();
                        refB[i] = in.readUnsignedShort();
                    }
                    case 15 -> {
                        in.readUnsignedByte();
                        refA[i] = in.readUnsignedShort();
                    }
                    default -> throw new IOException("Unbekanntes Konstantenpool-Tag " + tag + " an Index " + i);
                }
            }
        }

        /** Liest eine Annotation und liefert ihren Typ-Deskriptor. */
        private String readAnnotation(DataInputStream in) throws IOException {
            String type = utf8[in.readUnsignedShort()];
            int pairs = in.readUnsignedShort();
            for (int p = 0; p < pairs; p++) {
                in.readUnsignedShort();
                skipElementValue(in);
            }
            return type;
        }

        private void skipElementValue(DataInputStream in) throws IOException {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 'e' -> {
                    in.readUnsignedShort();
                    in.readUnsignedShort();
                }
                case '@' -> readAnnotation(in);
                case '[' -> {
                    int values = in.readUnsignedShort();
                    for (int v = 0; v < values; v++) {
                        skipElementValue(in);
                    }
                }
                default -> in.readUnsignedShort();
            }
        }

        private static void skipAttributes(DataInputStream in) throws IOException {
            int attributes = in.readUnsignedShort();
            for (int a = 0; a < attributes; a++) {
                in.readUnsignedShort();
                in.skipNBytes(Integer.toUnsignedLong(in.readInt()));
            }
        }

        String className(int index) throws IOException {
            if (index <= 0 || index >= tags.length || tags[index] != TAG_CLASS) {
                throw new IOException("Ungültige Klassenreferenz im Konstantenpool: " + index);
            }
            return utf8[refA[index]];
        }

        MemberRef memberRef(int index) {
            int nameAndType = refB[index];
            return new MemberRef(utf8[refA[refA[index]]], utf8[refA[nameAndType]], utf8[refB[nameAndType]]);
        }

        MemberRef dynamicRef(int index) {
            int nameAndType = refB[index];
            return new MemberRef("", utf8[refA[nameAndType]], utf8[refB[nameAndType]]);
        }
    }
}
