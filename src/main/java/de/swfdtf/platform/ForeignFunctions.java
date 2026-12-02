package de.swfdtf.platform;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Schmale, rein reflektive Anbindung der Java-21-API {@code java.lang.foreign} (FFM, dort noch Preview-API).
 *
 * <p>Ein direkter Compile-Zeit-Bezug würde {@code --enable-preview} für das gesamte Projekt erzwingen; die
 * Reflexion funktioniert dagegen auf jedem JDK ab 21 ohne Schalter (das JDK meldet beim ersten nativen Aufruf eine
 * Warnung zu {@code --enable-native-access}). Alle Objekte werden als {@link Object} durchgereicht. Auf JDKs ohne
 * FFM-Klassen liefern {@link #isAvailable()} {@code false} und alle Operationen {@link IllegalStateException}.
 * Thread-sicher (zustandslos).</p>
 */
final class ForeignFunctions {

    private static final Class<?> LINKER = load("java.lang.foreign.Linker");
    private static final Class<?> LINKER_OPTION = load("java.lang.foreign.Linker$Option");
    private static final Class<?> SYMBOL_LOOKUP = load("java.lang.foreign.SymbolLookup");
    private static final Class<?> FUNCTION_DESCRIPTOR = load("java.lang.foreign.FunctionDescriptor");
    private static final Class<?> MEMORY_LAYOUT = load("java.lang.foreign.MemoryLayout");
    private static final Class<?> VALUE_LAYOUT = load("java.lang.foreign.ValueLayout");
    private static final Class<?> MEMORY_SEGMENT = load("java.lang.foreign.MemorySegment");
    private static final Class<?> ARENA = load("java.lang.foreign.Arena");

    private ForeignFunctions() {
    }

    /**
     * Gibt an, ob die FFM-Klassen vorhanden sind.
     *
     * @return {@code true} auf JDK 21+
     */
    static boolean isAvailable() {
        return LINKER != null && ARENA != null && MEMORY_SEGMENT != null;
    }

    /**
     * Liefert den nativen Linker der Plattform.
     *
     * @return {@code Linker}
     */
    static Object nativeLinker() {
        return call(LINKER, null, "nativeLinker");
    }

    /**
     * Öffnet eine Bibliothek; die Lebensdauer folgt dem Garbage Collector.
     *
     * @param nameOrPath Bibliotheksname (z. B. {@code steam_api64}) oder Pfad
     * @return {@code SymbolLookup}
     * @throws IllegalArgumentException wenn die Bibliothek nicht gefunden wird
     */
    static Object libraryLookup(String nameOrPath) {
        Object arena = call(ARENA, null, "ofAuto");
        try {
            return SYMBOL_LOOKUP.getMethod("libraryLookup", String.class, ARENA).invoke(null, nameOrPath, arena);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Sucht ein Symbol.
     *
     * @param lookup {@code SymbolLookup}
     * @param symbol Symbolname
     * @return Adresse als {@code MemorySegment} oder leer
     */
    static Optional<Object> find(Object lookup, String symbol) {
        Optional<?> found = (Optional<?>) call(SYMBOL_LOOKUP, lookup, "find", symbol);
        return found.map(segment -> (Object) segment);
    }

    /**
     * Liefert ein Wertlayout.
     *
     * @param name {@code int}, {@code long}, {@code float}, {@code byte}, {@code boolean} oder {@code address}
     * @return {@code ValueLayout}
     */
    static Object layout(String name) {
        String field = name.equals("address") ? "ADDRESS" : "JAVA_" + name.toUpperCase(java.util.Locale.ROOT);
        try {
            return VALUE_LAYOUT.getField(field).get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Erzeugt ein Struct-Layout.
     *
     * @param members Mitglieder in Reihenfolge
     * @return {@code StructLayout}
     */
    static Object struct(Object... members) {
        return call(MEMORY_LAYOUT, null, "structLayout", typed(MEMORY_LAYOUT, members));
    }

    /**
     * Erzeugt ein Füll-Layout.
     *
     * @param bytes Anzahl Füllbytes
     * @return {@code PaddingLayout}
     */
    static Object padding(long bytes) {
        return call(MEMORY_LAYOUT, null, "paddingLayout", bytes);
    }

    /**
     * Erzeugt einen Downcall-Handle.
     *
     * @param linker nativer Linker
     * @param address Funktionsadresse ({@code MemorySegment})
     * @param result Rückgabelayout oder {@code null} für {@code void}
     * @param arguments Argumentlayouts
     * @return {@link MethodHandle}; bei Struct-Rückgabe ist das erste Argument ein {@code SegmentAllocator}
     */
    static MethodHandle downcall(Object linker, Object address, Object result, Object... arguments) {
        Object descriptor = descriptor(result, arguments);
        try {
            Object options = Array.newInstance(LINKER_OPTION, 0);
            return (MethodHandle) LINKER.getMethod("downcallHandle", MEMORY_SEGMENT, FUNCTION_DESCRIPTOR,
                    options.getClass()).invoke(linker, address, descriptor, options);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Erzeugt einen Upcall-Stub (nativer Funktionszeiger auf eine Java-Methode).
     *
     * @param linker nativer Linker
     * @param target Zielmethode
     * @param result Rückgabelayout oder {@code null} für {@code void}
     * @param arguments Argumentlayouts
     * @return Funktionszeiger als {@code MemorySegment}
     */
    static Object upcall(Object linker, MethodHandle target, Object result, Object... arguments) {
        Object descriptor = descriptor(result, arguments);
        try {
            Object options = Array.newInstance(LINKER_OPTION, 0);
            return LINKER.getMethod("upcallStub", MethodHandle.class, FUNCTION_DESCRIPTOR, ARENA,
                    options.getClass()).invoke(linker, target, descriptor, call(ARENA, null, "global"), options);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Öffnet einen auf diesen Thread beschränkten Arena.
     *
     * @return {@code Arena} (auch {@link AutoCloseable} und {@code SegmentAllocator})
     */
    static Object confinedArena() {
        return call(ARENA, null, "ofConfined");
    }

    /**
     * Liefert den globalen Arena (nie geschlossen).
     *
     * @return {@code Arena}
     */
    static Object globalArena() {
        return call(ARENA, null, "global");
    }

    /**
     * Allokiert nullterminierten UTF-8-Text.
     *
     * @param arena {@code Arena}
     * @param text Text
     * @return {@code MemorySegment}
     */
    static Object utf8(Object arena, String text) {
        return call(ARENA, arena, "allocateUtf8String", text);
    }

    /**
     * Allokiert nullinitialisierten Speicher.
     *
     * @param arena {@code Arena}
     * @param bytes Größe
     * @return {@code MemorySegment}
     */
    static Object allocate(Object arena, long bytes) {
        return call(ARENA, arena, "allocate", bytes);
    }

    /**
     * Liest den gesamten Inhalt eines Segments.
     *
     * @param segment {@code MemorySegment}
     * @return Bytes
     */
    static byte[] bytes(Object segment) {
        return (byte[]) call(MEMORY_SEGMENT, segment, "toArray", layout("byte"));
    }

    /**
     * Beschreibt ein Segment ab Offset 0 mit Bytes.
     *
     * @param segment {@code MemorySegment}
     * @param data Daten
     */
    static void write(Object segment, byte[] data) {
        Object source = callStatic(MEMORY_SEGMENT, "ofArray", new Class<?>[] {byte[].class}, data);
        callStatic(MEMORY_SEGMENT, "copy",
                new Class<?>[] {MEMORY_SEGMENT, long.class, MEMORY_SEGMENT, long.class, long.class},
                source, 0L, segment, 0L, (long) data.length);
    }

    /**
     * Macht aus einem nativen Zeiger (Länge 0) ein Segment mit bekannter Länge.
     *
     * @param pointer {@code MemorySegment} eines Zeigers
     * @param bytes Länge
     * @return {@code MemorySegment}
     */
    static Object reinterpret(Object pointer, long bytes) {
        return call(MEMORY_SEGMENT, pointer, "reinterpret", bytes);
    }

    /**
     * Liest einen nullterminierten UTF-8-Text.
     *
     * @param segment {@code MemorySegment} mit ausreichender Länge
     * @return Text
     */
    static String readUtf8(Object segment) {
        return (String) call(MEMORY_SEGMENT, segment, "getUtf8String", 0L);
    }

    /**
     * Liefert die Segment-Klasse für Methodentypen.
     *
     * @return {@code MemorySegment.class}
     */
    static Class<?> segmentClass() {
        return MEMORY_SEGMENT;
    }

    private static Object descriptor(Object result, Object[] arguments) {
        Object args = typed(MEMORY_LAYOUT, arguments);
        try {
            if (result == null) {
                return FUNCTION_DESCRIPTOR.getMethod("ofVoid", args.getClass()).invoke(null, args);
            }
            return FUNCTION_DESCRIPTOR.getMethod("of", MEMORY_LAYOUT, args.getClass()).invoke(null, result, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object typed(Class<?> componentType, Object[] values) {
        Object array = Array.newInstance(componentType, values.length);
        for (int i = 0; i < values.length; i++) {
            Array.set(array, i, values[i]);
        }
        return array;
    }

    private static Object call(Class<?> owner, Object target, String name, Object... arguments) {
        for (Method method : owner.getMethods()) {
            if (method.getName().equals(name) && matches(method, arguments)) {
                try {
                    return method.invoke(target, arguments);
                } catch (InvocationTargetException e) {
                    if (e.getCause() instanceof RuntimeException runtime) {
                        throw runtime;
                    }
                    throw new IllegalStateException(e.getCause());
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        throw new IllegalStateException("Methode nicht gefunden: " + owner.getSimpleName() + "." + name);
    }

    private static Object callStatic(Class<?> owner, String name, Class<?>[] types, Object... arguments) {
        try {
            return owner.getMethod(name, types).invoke(null, arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean matches(Method method, Object[] arguments) {
        Class<?>[] types = method.getParameterTypes();
        if (types.length != arguments.length) {
            return false;
        }
        for (int i = 0; i < types.length; i++) {
            if (!wrap(types[i]).isInstance(arguments[i])) {
                return false;
            }
        }
        return true;
    }

    private static Class<?> wrap(Class<?> type) {
        if (type == long.class) {
            return Long.class;
        }
        if (type == int.class) {
            return Integer.class;
        }
        return type;
    }

    private static Class<?> load(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            return null;
        }
    }
}
