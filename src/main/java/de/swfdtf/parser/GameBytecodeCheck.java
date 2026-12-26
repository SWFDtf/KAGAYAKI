package de.swfdtf.parser;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Set;

/**
 * Prueft fertige Klassendateien eines nicht freigeschalteten Projekts. Erlaubt ist nur, was hier steht: die eigenen
 * Klassen, {@code de.swfdtf.game} und ein Teil des JDK ohne Dateien, Netz, Prozesse, Threads und Reflexion.
 */
final class GameBytecodeCheck {

    private static final Set<String> DENIED_LANG = Set.of("Runtime", "Process", "ProcessBuilder", "ProcessHandle",
            "Thread", "ThreadGroup", "ThreadLocal", "InheritableThreadLocal", "ClassLoader", "SecurityManager",
            "Module", "ModuleLayer", "StackWalker", "Compiler", "ScopedValue");
    private static final Set<String> DENIED_UTIL = Set.of("Timer", "TimerTask", "ServiceLoader", "Formatter");
    private static final Set<String> ALLOWED_IO = Set.of("java/io/Serializable", "java/io/Closeable",
            "java/io/IOException", "java/io/UncheckedIOException", "java/io/PrintStream");
    private static final Set<String> ALLOWED_SYSTEM = Set.of("currentTimeMillis", "nanoTime", "arraycopy",
            "identityHashCode", "lineSeparator", "out", "err");
    private static final Set<String> ALLOWED_CLASS = Set.of("getSimpleName", "getName", "getTypeName",
            "getEnumConstants", "isInstance", "cast", "hashCode", "equals", "toString", "desiredAssertionStatus");
    /** Nur diese Bootstrap-Aufrufe erzeugt javac (Lambdas, Strings, Records, Muster-switch). */
    private static final Set<String> BOOTSTRAPS = Set.of("java/lang/invoke/LambdaMetafactory",
            "java/lang/invoke/StringConcatFactory", "java/lang/invoke/ConstantBootstraps",
            "java/lang/runtime/ObjectMethods", "java/lang/runtime/SwitchBootstraps");

    private GameBytecodeCheck() {
    }

    static void check(GameBytecode bytecode) {
        bytecode.classes().forEach((name, file) -> {
            String violation;
            try {
                violation = inspect(file, bytecode.classes().keySet());
            } catch (IOException | RuntimeException e) {
                violation = "unlesbare Klassendatei";
            }
            if (violation != null) {
                int inner = name.indexOf('$');
                String source = bytecode.sources().get(inner < 0 ? name : name.substring(0, inner));
                throw new VJavaCompileException("Sandbox: " + (source != null ? source : name) + " benutzt "
                        + violation + ". Freischalten: project.vjava.json \"java\": {\"fullAccess\": true}");
            }
        });
    }

    private static String inspect(byte[] file, Set<String> own) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(file));
        in.skipBytes(8);
        int count = in.readUnsignedShort();
        String[] utf = new String[count];
        int[] tag = new int[count];
        int[] first = new int[count];
        int[] second = new int[count];
        for (int i = 1; i < count; i++) {
            tag[i] = in.readUnsignedByte();
            switch (tag[i]) {
                case 1 -> utf[i] = in.readUTF();
                case 3, 4 -> in.skipBytes(4);
                case 5, 6 -> {
                    in.skipBytes(8);
                    i++;
                }
                case 7, 8, 16, 19, 20 -> first[i] = in.readUnsignedShort();
                case 9, 10, 11, 12, 17, 18 -> {
                    first[i] = in.readUnsignedShort();
                    second[i] = in.readUnsignedShort();
                }
                case 15 -> in.skipBytes(3);
                default -> throw new IOException("Unknown constant pool tag " + tag[i]);
            }
        }
        for (int i = 1; i < count; i++) {
            if (tag[i] == 7) {
                String type = element(utf[first[i]]);
                if (type != null && !allowedType(type, own)) {
                    return type.replace('/', '.');
                }
            } else if (tag[i] >= 9 && tag[i] <= 11) {
                String owner = element(utf[first[first[i]]]);
                String member = utf[first[second[i]]];
                String descriptor = utf[second[second[i]]];
                if (owner != null && !allowedMember(owner, member, descriptor, own)) {
                    return owner.replace('/', '.') + "." + member;
                }
            }
        }
        in.skipBytes(6);
        in.skipBytes(2 * in.readUnsignedShort());
        for (int kind = 0; kind < 2; kind++) {
            for (int member = in.readUnsignedShort(); member > 0; member--) {
                int access = in.readUnsignedShort();
                if (kind == 1 && (access & 0x0100) != 0) {
                    return "eine native Methode";
                }
                in.skipBytes(4);
                for (int attribute = in.readUnsignedShort(); attribute > 0; attribute--) {
                    in.skipBytes(2);
                    in.skipBytes(in.readInt());
                }
            }
        }
        return null;
    }

    /** Elementklasse eines Klasseneintrags; {@code null} bei Feldern primitiver Werte. */
    private static String element(String name) {
        int depth = 0;
        while (depth < name.length() && name.charAt(depth) == '[') {
            depth++;
        }
        if (depth == 0) {
            return name;
        }
        return name.charAt(depth) == 'L' ? name.substring(depth + 1, name.length() - 1) : null;
    }

    private static boolean allowedType(String type, Set<String> own) {
        if (own.contains(type.replace('/', '.'))) {
            return true;
        }
        int slash = type.lastIndexOf('/');
        String pkg = slash < 0 ? "" : type.substring(0, slash);
        String simple = type.substring(slash + 1);
        String outer = simple.indexOf('$') < 0 ? simple : simple.substring(0, simple.indexOf('$'));
        return switch (pkg) {
            case "de/swfdtf/game", "java/math", "java/text", "java/util/function", "java/util/stream",
                    "java/util/regex", "java/util/random", "java/util/concurrent/atomic", "java/lang/annotation",
                    "java/lang/runtime", "java/lang/invoke" -> true;
            case "java/lang" -> !DENIED_LANG.contains(outer);
            case "java/util" -> !DENIED_UTIL.contains(outer);
            case "java/util/concurrent" -> outer.startsWith("ConcurrentHash") || outer.startsWith("CopyOnWrite");
            case "java/io" -> ALLOWED_IO.contains(type);
            default -> pkg.startsWith("java/time");
        };
    }

    private static boolean allowedMember(String owner, String member, String descriptor, Set<String> own) {
        if (member.equals("parallelStream")
                || member.startsWith("parallel") && (owner.equals("java/util/Arrays")
                || descriptor.endsWith("Stream;"))) {
            return false;
        }
        if (own.contains(owner.replace('/', '.'))) {
            return true;
        }
        if (owner.startsWith("java/lang/invoke/") || owner.startsWith("java/lang/runtime/")) {
            return BOOTSTRAPS.contains(owner);
        }
        if (!allowedType(owner, own)) {
            return false;
        }
        return switch (owner) {
            case "java/lang/System" -> ALLOWED_SYSTEM.contains(member);
            case "java/lang/Class" -> ALLOWED_CLASS.contains(member);
            case "java/lang/Object" -> !member.equals("wait") && !member.startsWith("notify");
            case "java/io/PrintStream" -> !member.equals("<init>");
            default -> true;
        };
    }
}
