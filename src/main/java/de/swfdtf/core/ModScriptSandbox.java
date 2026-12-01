package de.swfdtf.core;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Gehärtete {@link ClassLoader}-Sandbox für nicht vertrauenswürdige Mod-Skripte ({@code #3235}).
 *
 * <p>Erzwingt Defense-in-Depth aus zwei Schichten:
 * <ol>
 *   <li>Statische JVMS-§4.4-Bytecode-Prüfung vor dem Definieren jeder Klasse (prüft Konstantenpool,
 *       Feld-/Methodendeskriptoren, {@code ACC_NATIVE}-Verbot sowie Verbot von {@code Object.getClass()},
 *       {@code java.lang.Class}, {@code java.io.*}, {@code java.nio.file.*}, {@code java.net.*},
 *       {@code java.lang.reflect.*}, {@code java.lang.invoke.*}, {@code java.lang.foreign.*},
 *       {@code System}/{@code Runtime}/{@code ProcessBuilder}/{@code Thread}).</li>
 *   <li>Restriktiver {@link SandboxClassLoader} ohne Eltern-Delegation, der zur Laufzeit ausschließlich eine
 *       minimale Allowlist sicherer Wert-/Collection-Klassen sowie {@code de.swfdtf.core.api.*} auflöst und
 *       jeden Zugriff auf sonstige Pakete oder Ressourcen mit {@link ModSandboxException} abweist.</li>
 * </ol>
 */
public final class ModScriptSandbox {

    private static final int CLASS_MAGIC = 0xCAFEBABE;
    private static final int ACC_NATIVE = 0x0100;

    private static final Set<String> SAFE_JAVA_LANG_CLASSES = Set.of(
            "java/lang/Object",
            "java/lang/String",
            "java/lang/StringBuilder",
            "java/lang/StringBuffer",
            "java/lang/CharSequence",
            "java/lang/Appendable",
            "java/lang/Comparable",
            "java/lang/Iterable",
            "java/lang/Cloneable",
            "java/lang/AutoCloseable",
            "java/lang/Record",
            "java/lang/Enum",
            "java/lang/Number",
            "java/lang/Byte",
            "java/lang/Short",
            "java/lang/Integer",
            "java/lang/Long",
            "java/lang/Float",
            "java/lang/Double",
            "java/lang/Boolean",
            "java/lang/Character",
            "java/lang/Void",
            "java/lang/Math",
            "java/lang/StrictMath",
            "java/lang/Throwable",
            "java/lang/Exception",
            "java/lang/RuntimeException",
            "java/lang/Error",
            "java/lang/AssertionError",
            "java/lang/IllegalArgumentException",
            "java/lang/IllegalStateException",
            "java/lang/NullPointerException",
            "java/lang/IndexOutOfBoundsException",
            "java/lang/ArrayIndexOutOfBoundsException",
            "java/lang/StringIndexOutOfBoundsException",
            "java/lang/UnsupportedOperationException",
            "java/lang/ArithmeticException",
            "java/lang/NumberFormatException",
            "java/lang/ClassCastException",
            "java/lang/SecurityException",
            "java/lang/Override",
            "java/lang/Deprecated",
            "java/lang/SuppressWarnings",
            "java/lang/FunctionalInterface",
            "java/lang/SafeVarargs"
    );

    private static final Set<String> SAFE_JAVA_UTIL_CLASSES = Set.of(
            "java/util/Collection",
            "java/util/Collections",
            "java/util/Arrays",
            "java/util/Objects",
            "java/util/Optional",
            "java/util/OptionalInt",
            "java/util/OptionalLong",
            "java/util/OptionalDouble",
            "java/util/Comparator",
            "java/util/Iterator",
            "java/util/ListIterator",
            "java/util/Spliterator",
            "java/util/List",
            "java/util/ArrayList",
            "java/util/LinkedList",
            "java/util/AbstractList",
            "java/util/Map",
            "java/util/Map$Entry",
            "java/util/HashMap",
            "java/util/LinkedHashMap",
            "java/util/TreeMap",
            "java/util/SortedMap",
            "java/util/NavigableMap",
            "java/util/AbstractMap",
            "java/util/Set",
            "java/util/HashSet",
            "java/util/LinkedHashSet",
            "java/util/TreeSet",
            "java/util/SortedSet",
            "java/util/NavigableSet",
            "java/util/AbstractSet",
            "java/util/EnumSet",
            "java/util/EnumMap",
            "java/util/Queue",
            "java/util/Deque",
            "java/util/ArrayDeque",
            "java/util/PriorityQueue",
            "java/util/BitSet",
            "java/util/Random",
            "java/util/SplittableRandom",
            "java/util/UUID",
            "java/util/NoSuchElementException"
    );

    private static final Set<String> SAFE_JAVA_UTIL_SUBPACKAGES = Set.of(
            "java/util/function/",
            "java/util/stream/"
    );

    private static final Set<String> SAFE_BSM_METHODS = Set.of(
            "java/lang/invoke/StringConcatFactory.makeConcatWithConstants",
            "java/lang/invoke/StringConcatFactory.makeConcat",
            "java/lang/invoke/LambdaMetafactory.metafactory",
            "java/lang/invoke/LambdaMetafactory.altMetafactory",
            "java/lang/runtime/ObjectMethods.bootstrap"
    );

    private static final Set<String> JVM_INDY_RUNTIME_CLASSES = Set.of(
            "java/lang/invoke/StringConcatFactory",
            "java/lang/invoke/LambdaMetafactory",
            "java/lang/invoke/MethodHandles$Lookup",
            "java/lang/invoke/MethodType",
            "java/lang/invoke/CallSite",
            "java/lang/invoke/MethodHandle",
            "java/lang/invoke/SerializedLambda",
            "java/lang/runtime/ObjectMethods"
    );

    /**
     * Ausnahme bei blockiertem Sandbox-Zugriff oder verbotener Bytecode-Referenz.
     */
    public static final class ModSandboxException extends SecurityException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt eine Sandbox-Ausnahme.
         *
         * @param message Beschreibung des Verstoßes
         */
        public ModSandboxException(String message) {
            super(message);
        }

        /**
         * Erzeugt eine Sandbox-Ausnahme mit Ursache.
         *
         * @param message Beschreibung des Verstoßes
         * @param cause   ursprüngliche Ausnahme
         */
        public ModSandboxException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Dokumentierter Bytecode-Verstoß gegen die Mod-Sandbox-Allowlist.
     *
     * @param className interner Name der geprüften Mod-Klasse
     * @param detail    konkrete Beschreibung der blockierten Referenz
     */
    public record Violation(String className, String detail) {
    }

    private final Set<String> allowedApiPrefixes;
    private final ClassLoader hostApiClassLoader;

    /**
     * Erzeugt eine Sandbox mit Standard-Allowlist (ausschließlich {@code de.swfdtf.core.api.*} als Host-API).
     */
    public ModScriptSandbox() {
        this(Set.of("de/swfdtf/core/api/"), ModScriptSandbox.class.getClassLoader());
    }

    /**
     * Erzeugt eine Sandbox mit explizit erlaubten Host-API-Paketpräfixen.
     *
     * @param allowedApiPackages Paketpräfixe im Punkt- oder Slash-Format (z. B. {@code "de.swfdtf.core.api."})
     * @param hostApiClassLoader Klassenlader zum Auflösen erlaubter Host-API-Typen
     */
    public ModScriptSandbox(Set<String> allowedApiPackages, ClassLoader hostApiClassLoader) {
        Objects.requireNonNull(allowedApiPackages, "allowedApiPackages");
        this.hostApiClassLoader = Objects.requireNonNull(hostApiClassLoader, "hostApiClassLoader");
        List<String> normalized = new ArrayList<>();
        for (String pkg : allowedApiPackages) {
            String p = pkg.replace('.', '/');
            if (!p.endsWith("/")) {
                p += "/";
            }
            normalized.add(p);
        }
        this.allowedApiPrefixes = Set.copyOf(normalized);
    }

    /**
     * Prüft ein Klassendatei-Byte-Array gegen die Sandbox-Allowlist ohne die Klasse zu laden.
     *
     * @param classBytes          rohe {@code .class}-Bytes
     * @param modInternalNames    alle internen Klassennamen dieses Mod-Pakets (dürfen sich untereinander referenzieren)
     * @return unveränderliche Liste gefundener Verstöße (leer, wenn zulässig)
     * @throws IOException bei ungültiger Klassendatei
     */
    public List<Violation> scanBytecode(byte[] classBytes, Set<String> modInternalNames) throws IOException {
        Objects.requireNonNull(classBytes, "classBytes");
        Objects.requireNonNull(modInternalNames, "modInternalNames");

        DataInputStream in = new DataInputStream(new ByteArrayInputStream(classBytes));
        if (in.readInt() != CLASS_MAGIC) {
            throw new IOException("Ungültige Klassendatei (Magic fehlt)");
        }
        in.readUnsignedShort();
        in.readUnsignedShort();

        int cpCount = in.readUnsignedShort();
        String[] utf8 = new String[cpCount];
        int[] tags = new int[cpCount];
        int[] refA = new int[cpCount];
        int[] refB = new int[cpCount];
        int[] mhKind = new int[cpCount];

        for (int i = 1; i < cpCount; i++) {
            int tag = in.readUnsignedByte();
            tags[i] = tag;
            switch (tag) {
                case 1 -> utf8[i] = in.readUTF();
                case 3, 4 -> in.readInt();
                case 5, 6 -> {
                    in.readLong();
                    i++;
                }
                case 7, 8, 16, 19, 20 -> refA[i] = in.readUnsignedShort();
                case 9, 10, 11, 12, 17, 18 -> {
                    refA[i] = in.readUnsignedShort();
                    refB[i] = in.readUnsignedShort();
                }
                case 15 -> {
                    mhKind[i] = in.readUnsignedByte();
                    refA[i] = in.readUnsignedShort();
                }
                default -> throw new IOException("Unbekanntes Konstantenpool-Tag " + tag + " an Index " + i);
            }
        }

        in.readUnsignedShort(); // access_flags
        int thisClassIdx = in.readUnsignedShort();
        String thisClass = classNameAt(utf8, tags, refA, thisClassIdx);
        int superClassIdx = in.readUnsignedShort();
        String superClass = superClassIdx == 0 ? null : classNameAt(utf8, tags, refA, superClassIdx);

        int ifaceCount = in.readUnsignedShort();
        List<String> interfaces = new ArrayList<>(ifaceCount);
        for (int i = 0; i < ifaceCount; i++) {
            interfaces.add(classNameAt(utf8, tags, refA, in.readUnsignedShort()));
        }

        List<Violation> violations = new ArrayList<>();
        if (superClass != null && !isTypeAllowed(superClass, modInternalNames)) {
            violations.add(new Violation(thisClass, "Verbotene Basisklasse: " + superClass));
        }
        for (String iface : interfaces) {
            if (!isTypeAllowed(iface, modInternalNames)) {
                violations.add(new Violation(thisClass, "Verbotenes Interface: " + iface));
            }
        }

        // Felder prüfen
        int fieldCount = in.readUnsignedShort();
        for (int i = 0; i < fieldCount; i++) {
            in.readUnsignedShort(); // access_flags
            String fieldName = utf8At(utf8, in.readUnsignedShort());
            String desc = utf8At(utf8, in.readUnsignedShort());
            checkDescriptor(thisClass, "Feld " + fieldName, desc, modInternalNames, violations);
            skipAttributes(in);
        }

        // Methoden prüfen (inkl. ACC_NATIVE-Verbot)
        int methodCount = in.readUnsignedShort();
        for (int i = 0; i < methodCount; i++) {
            int flags = in.readUnsignedShort();
            String methodName = utf8At(utf8, in.readUnsignedShort());
            String desc = utf8At(utf8, in.readUnsignedShort());
            if ((flags & ACC_NATIVE) != 0) {
                violations.add(new Violation(thisClass, "native-Methode verboten: " + methodName));
            }
            checkDescriptor(thisClass, "Methode " + methodName, desc, modInternalNames, violations);
            skipAttributes(in);
        }

        // Klassenattribute lesen, um sichere invokedynamic-Bootstrap-MethodHandles zu identifizieren
        Set<Integer> allowedBsmHandleIndices = new java.util.LinkedHashSet<>();
        Set<Integer> allowedBsmMethodrefIndices = new java.util.LinkedHashSet<>();
        Set<Integer> allowedBsmClassIndices = new java.util.LinkedHashSet<>();
        Set<Integer> allowedBsmNameAndTypeIndices = new java.util.LinkedHashSet<>();
        Set<Integer> allowedBsmInnerClassIndices = new java.util.LinkedHashSet<>();
        int classAttrCount = in.readUnsignedShort();
        for (int i = 0; i < classAttrCount; i++) {
            String attrName = utf8At(utf8, in.readUnsignedShort());
            int attrLen = in.readInt();
            if ("BootstrapMethods".equals(attrName)) {
                int numBsm = in.readUnsignedShort();
                for (int b = 0; b < numBsm; b++) {
                    int bsmRef = in.readUnsignedShort();
                    int numArgs = in.readUnsignedShort();
                    for (int a = 0; a < numArgs; a++) {
                        in.readUnsignedShort();
                    }
                    if (bsmRef > 0 && bsmRef < cpCount && tags[bsmRef] == 15) {
                        int memberRef = refA[bsmRef];
                        if (memberRef > 0 && memberRef < cpCount && (tags[memberRef] == 10 || tags[memberRef] == 11)) {
                            String owner = classNameAt(utf8, tags, refA, refA[memberRef]);
                            int natIdx = refB[memberRef];
                            String name = utf8At(utf8, refA[natIdx]);
                            if (SAFE_BSM_METHODS.contains(owner + "." + name)) {
                                allowedBsmHandleIndices.add(bsmRef);
                                allowedBsmMethodrefIndices.add(memberRef);
                                allowedBsmClassIndices.add(refA[memberRef]);
                                allowedBsmNameAndTypeIndices.add(natIdx);
                            }
                        }
                    }
                }
            } else if ("InnerClasses".equals(attrName)) {
                int numInner = in.readUnsignedShort();
                for (int j = 0; j < numInner; j++) {
                    int innerInfo = in.readUnsignedShort();
                    int outerInfo = in.readUnsignedShort();
                    in.readUnsignedShort();
                    in.readUnsignedShort();
                    if (innerInfo > 0 && innerInfo < cpCount && tags[innerInfo] == 7
                            && "java/lang/invoke/MethodHandles$Lookup".equals(utf8[refA[innerInfo]])) {
                        allowedBsmInnerClassIndices.add(innerInfo);
                        if (outerInfo > 0 && outerInfo < cpCount && tags[outerInfo] == 7
                                && "java/lang/invoke/MethodHandles".equals(utf8[refA[outerInfo]])) {
                            allowedBsmInnerClassIndices.add(outerInfo);
                        }
                    }
                }
            } else {
                skipExactly(in, attrLen);
            }
        }

        // Konstantenpool vollständig prüfen
        for (int i = 1; i < cpCount; i++) {
            int tag = tags[i];
            if (tag == 7) {
                if ((allowedBsmClassIndices.contains(i)
                        || (!allowedBsmMethodrefIndices.isEmpty() && allowedBsmInnerClassIndices.contains(i)))
                        && isOnlyReferencedBy(i, tags, refA, allowedBsmMethodrefIndices)) {
                    continue;
                }
                String rawName = utf8[refA[i]];
                String elementType = stripArrayDescriptor(rawName);
                if (elementType != null && !isTypeAllowed(elementType, modInternalNames)) {
                    violations.add(new Violation(thisClass, "Verbotene Klassenreferenz: " + elementType));
                }
            } else if (tag == 9 || tag == 10 || tag == 11) {
                if (allowedBsmMethodrefIndices.contains(i)) {
                    continue;
                }
                String ownerRaw = classNameAt(utf8, tags, refA, refA[i]);
                String owner = stripArrayDescriptor(ownerRaw);
                int natIdx = refB[i];
                String member = utf8At(utf8, refA[natIdx]);
                String desc = utf8At(utf8, refB[natIdx]);
                if ("java/lang/Object".equals(owner) && "getClass".equals(member)) {
                    violations.add(new Violation(thisClass, "Verbotener Reflection-Zugriff: Object.getClass()"));
                }
                if (owner != null && !isTypeAllowed(owner, modInternalNames)) {
                    violations.add(new Violation(thisClass,
                            "Verbotener Member-Zugriff: " + owner + "." + member));
                }
                checkDescriptor(thisClass, owner + "." + member, desc, modInternalNames, violations);
            } else if (tag == 12) {
                if (allowedBsmNameAndTypeIndices.contains(i)) {
                    continue;
                }
                String desc = utf8At(utf8, refB[i]);
                checkDescriptor(thisClass, "Deskriptor " + utf8At(utf8, refA[i]), desc, modInternalNames, violations);
            } else if (tag == 16) {
                String desc = utf8At(utf8, refA[i]);
                checkDescriptor(thisClass, "MethodType", desc, modInternalNames, violations);
            } else if (tag == 15) {
                if (!allowedBsmHandleIndices.contains(i)) {
                    int targetRef = refA[i];
                    if (targetRef > 0 && targetRef < cpCount && (tags[targetRef] == 9 || tags[targetRef] == 10
                            || tags[targetRef] == 11)) {
                        String owner = stripArrayDescriptor(classNameAt(utf8, tags, refA, refA[targetRef]));
                        if (owner != null && !isTypeAllowed(owner, modInternalNames)) {
                            violations.add(new Violation(thisClass, "Verbotenes MethodHandle auf: " + owner));
                        }
                    }
                }
            }
        }
        return Collections.unmodifiableList(violations);
    }

    /**
     * Erzeugt einen gehärteten {@link SandboxClassLoader} aus einem Satz roher Klassendateien (binärer Name → Bytes).
     * Prüft vor dem Laden alle Klassen statisch und wirft bei dem ersten Verstoß {@link ModSandboxException}.
     *
     * @param modClasses Map von binärem Klassennamen (z. B. {@code "mod.Example"}) auf {@code .class}-Bytes
     * @return isolierter {@link SandboxClassLoader}
     * @throws IOException         bei beschädigtem Bytecode
     * @throws ModSandboxException bei Verletzung der Sandbox-Allowlist
     */
    public SandboxClassLoader createClassLoader(Map<String, byte[]> modClasses) throws IOException {
        Objects.requireNonNull(modClasses, "modClasses");
        Map<String, byte[]> copied = new LinkedHashMap<>();
        Set<String> internalNames = new java.util.LinkedHashSet<>();
        for (Map.Entry<String, byte[]> entry : modClasses.entrySet()) {
            String binaryName = Objects.requireNonNull(entry.getKey(), "className");
            byte[] bytes = Objects.requireNonNull(entry.getValue(), "classBytes").clone();
            copied.put(binaryName, bytes);
            internalNames.add(binaryName.replace('.', '/'));
        }
        for (Map.Entry<String, byte[]> entry : copied.entrySet()) {
            List<Violation> violations = scanBytecode(entry.getValue(), internalNames);
            if (!violations.isEmpty()) {
                Violation first = violations.get(0);
                throw new ModSandboxException("Mod-Klasse '" + entry.getKey()
                        + "' blockiert: " + first.detail());
            }
        }
        return new SandboxClassLoader(copied, allowedApiPrefixes, hostApiClassLoader);
    }

    /**
     * Lädt und instanziiert eine einzelne Mod-Klasse über ihre no-arg-Konstruktorsignatur in einer frischen Sandbox.
     *
     * @param binaryClassName binärer Klassenname
     * @param classBytes      rohe {@code .class}-Bytes
     * @param expectedType    erwarteter Basistyp / API-Interface
     * @param <T>             Zieltyp
     * @return neu erzeugte Mod-Instanz
     * @throws IOException         bei ungültigen Klassendaten
     * @throws ModSandboxException bei Verstoß gegen die Sandbox
     */
    public <T> T loadAndInstantiate(String binaryClassName, byte[] classBytes, Class<T> expectedType)
            throws IOException {
        SandboxClassLoader loader = createClassLoader(Map.of(binaryClassName, classBytes));
        try {
            Class<?> loaded = loader.loadClass(binaryClassName);
            Object instance = loaded.getConstructor().newInstance();
            return expectedType.cast(instance);
        } catch (ModSandboxException ex) {
            throw ex;
        } catch (ReflectiveOperationException ex) {
            throw new ModSandboxException("Mod-Klasse nicht instanziierbar: " + binaryClassName, ex);
        }
    }

    private boolean isTypeAllowed(String internalName, Set<String> modInternalNames) {
        if (modInternalNames.contains(internalName)) {
            return true;
        }
        if (SAFE_JAVA_LANG_CLASSES.contains(internalName) || SAFE_JAVA_UTIL_CLASSES.contains(internalName)) {
            return true;
        }
        for (String sub : SAFE_JAVA_UTIL_SUBPACKAGES) {
            if (internalName.startsWith(sub)) {
                return true;
            }
        }
        for (String prefix : allowedApiPrefixes) {
            if (internalName.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAllowedRuntimeClass(String binaryName, Set<String> allowedApiPrefixes) {
        String internal = binaryName.replace('.', '/');
        if (SAFE_JAVA_LANG_CLASSES.contains(internal)
                || SAFE_JAVA_UTIL_CLASSES.contains(internal)
                || JVM_INDY_RUNTIME_CLASSES.contains(internal)) {
            return true;
        }
        for (String sub : SAFE_JAVA_UTIL_SUBPACKAGES) {
            if (internal.startsWith(sub)) {
                return true;
            }
        }
        for (String prefix : allowedApiPrefixes) {
            if (internal.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private void checkDescriptor(
            String thisClass,
            String context,
            String desc,
            Set<String> modInternalNames,
            List<Violation> violations
    ) {
        int i = 0;
        while (i < desc.length()) {
            char c = desc.charAt(i);
            if (c == 'L') {
                int semi = desc.indexOf(';', i + 1);
                if (semi < 0) {
                    break;
                }
                String target = desc.substring(i + 1, semi);
                if (!isTypeAllowed(target, modInternalNames)) {
                    violations.add(new Violation(thisClass,
                            "Verbotener Typ in " + context + ": " + target));
                }
                i = semi + 1;
            } else {
                i++;
            }
        }
    }

    private static boolean isOnlyReferencedBy(
            int classIdx,
            int[] tags,
            int[] refA,
            Set<Integer> allowedBsmMethodrefs
    ) {
        for (int i = 1; i < tags.length; i++) {
            int t = tags[i];
            if ((t == 9 || t == 10 || t == 11) && refA[i] == classIdx && !allowedBsmMethodrefs.contains(i)) {
                return false;
            }
        }
        return true;
    }

    private static String stripArrayDescriptor(String name) {
        if (name == null) {
            return null;
        }
        if (!name.startsWith("[")) {
            return name;
        }
        String elem = name.replaceFirst("^\\[+", "");
        if (elem.startsWith("L") && elem.endsWith(";")) {
            return elem.substring(1, elem.length() - 1);
        }
        return null;
    }

    private static String classNameAt(String[] utf8, int[] tags, int[] refA, int index) throws IOException {
        if (index <= 0 || index >= tags.length || tags[index] != 7) {
            throw new IOException("Ungültiger CONSTANT_Class-Index: " + index);
        }
        return utf8At(utf8, refA[index]);
    }

    private static String utf8At(String[] utf8, int index) throws IOException {
        if (index <= 0 || index >= utf8.length || utf8[index] == null) {
            throw new IOException("Ungültiger CONSTANT_Utf8-Index: " + index);
        }
        return utf8[index];
    }

    private static void skipAttributes(DataInputStream in) throws IOException {
        int count = in.readUnsignedShort();
        for (int i = 0; i < count; i++) {
            in.readUnsignedShort();
            int len = in.readInt();
            skipExactly(in, len);
        }
    }

    private static void skipExactly(DataInputStream in, int bytes) throws IOException {
        int remaining = bytes;
        while (remaining > 0) {
            int skipped = in.skipBytes(remaining);
            if (skipped <= 0) {
                if (in.read() < 0) {
                    throw new IOException("Unerwartetes EOF beim Überspringen von Attributen");
                }
                remaining--;
            } else {
                remaining -= skipped;
            }
        }
    }

    /**
     * Isolierter {@link ClassLoader} für Mod-Skripte mit deaktivierter Eltern-Delegation und strikter Allowlist.
     */
    public static final class SandboxClassLoader extends ClassLoader {

        private final Map<String, byte[]> modClasses;
        private final Map<String, Class<?>> definedClasses = new HashMap<>();
        private final Set<String> allowedApiPrefixes;
        private final ClassLoader hostApiClassLoader;

        private SandboxClassLoader(
                Map<String, byte[]> modClasses,
                Set<String> allowedApiPrefixes,
                ClassLoader hostApiClassLoader
        ) {
            super(null);
            this.modClasses = modClasses;
            this.allowedApiPrefixes = allowedApiPrefixes;
            this.hostApiClassLoader = hostApiClassLoader;
        }

        @Override
        protected synchronized Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            Class<?> existing = findLoadedClass(name);
            if (existing != null) {
                return existing;
            }
            Class<?> defined = definedClasses.get(name);
            if (defined != null) {
                return defined;
            }
            byte[] modBytes = modClasses.get(name);
            if (modBytes != null) {
                Class<?> cls = defineClass(name, modBytes, 0, modBytes.length);
                definedClasses.put(name, cls);
                if (resolve) {
                    resolveClass(cls);
                }
                return cls;
            }
            if (!isAllowedRuntimeClass(name, allowedApiPrefixes)) {
                throw new ModSandboxException("ClassLoader-Zugriff blockiert: " + name);
            }
            String internal = name.replace('.', '/');
            for (String prefix : allowedApiPrefixes) {
                if (internal.startsWith(prefix)) {
                    Class<?> apiClass = hostApiClassLoader.loadClass(name);
                    if (resolve) {
                        resolveClass(apiClass);
                    }
                    return apiClass;
                }
            }
            Class<?> sys = ClassLoader.getPlatformClassLoader().loadClass(name);
            if (resolve) {
                resolveClass(sys);
            }
            return sys;
        }

        @Override
        public URL getResource(String name) {
            return null;
        }

        @Override
        public Enumeration<URL> getResources(String name) {
            return Collections.emptyEnumeration();
        }

        @Override
        public InputStream getResourceAsStream(String name) {
            return null;
        }
    }
}
