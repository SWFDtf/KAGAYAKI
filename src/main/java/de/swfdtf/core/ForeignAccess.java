package de.swfdtf.core;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Schmale reflektive Anbindung von {@code java.lang.foreign} für {@code core} (in Java 21 Preview-API, daher ohne
 * Compile-Zeit-Bezug und ohne {@code --enable-preview}). Speicher wird nur als {@link ByteBuffer} gelesen und
 * geschrieben, sodass dieselben Aufrufe auf JDK 21 und neueren JDKs funktionieren.
 */
final class ForeignAccess {

    private ForeignAccess() {
    }

    static Object sharedArena() {
        return invokeStatic("java.lang.foreign.Arena", "ofShared");
    }

    static Object confinedArena() {
        return invokeStatic("java.lang.foreign.Arena", "ofConfined");
    }

    /** Allokiert nullinitialisierten Speicher; Rückgabe ist ein {@code MemorySegment}. */
    static Object allocate(Object arena, long bytes, long alignment) {
        return invoke(type("java.lang.foreign.Arena"), arena, "allocate",
                new Class<?>[] {long.class, long.class}, bytes, alignment);
    }

    /** Byte-Sicht in nativer Byte-Reihenfolge; Zugriffe nach dem Schließen der Arena werfen. */
    static ByteBuffer view(Object segment) {
        ByteBuffer buffer = (ByteBuffer) invoke(type("java.lang.foreign.MemorySegment"), segment, "asByteBuffer",
                new Class<?>[0]);
        return buffer.order(ByteOrder.nativeOrder());
    }

    /** Allokiert nullterminierten UTF-8-Text. */
    static Object utf8(Object arena, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        Object segment = allocate(arena, bytes.length + 1L, 1L);
        view(segment).put(bytes);
        return segment;
    }

    /**
     * Bindet eine C-Funktion. Signatur: je Zeichen ein Argument, {@code i}=int, {@code j}=long, {@code d}=double,
     * {@code p}=Zeiger, {@code v}=void (nur Rückgabe).
     */
    static MethodHandle function(String library, String symbol, char result, String arguments) {
        try {
            Class<?> arenaType = type("java.lang.foreign.Arena");
            Class<?> lookupType = type("java.lang.foreign.SymbolLookup");
            Class<?> linkerType = type("java.lang.foreign.Linker");
            Object linker = invokeStatic("java.lang.foreign.Linker", "nativeLinker");
            Object lookup = library == null
                    ? invoke(linkerType, linker, "defaultLookup", new Class<?>[0])
                    : lookupType.getMethod("libraryLookup", String.class, arenaType)
                            .invoke(null, library, invokeStatic("java.lang.foreign.Arena", "ofAuto"));
            Object address = ((java.util.Optional<?>) invoke(lookupType, lookup, "find",
                    new Class<?>[] {String.class}, symbol)).orElseThrow(
                            () -> new IllegalStateException("Symbol fehlt: " + symbol));
            Class<?> layoutType = type("java.lang.foreign.MemoryLayout");
            Object layouts = Array.newInstance(layoutType, arguments.length());
            for (int i = 0; i < arguments.length(); i++) {
                Array.set(layouts, i, layout(arguments.charAt(i)));
            }
            Class<?> descriptorType = type("java.lang.foreign.FunctionDescriptor");
            Object descriptor = result == 'v'
                    ? descriptorType.getMethod("ofVoid", layouts.getClass()).invoke(null, layouts)
                    : descriptorType.getMethod("of", layoutType, layouts.getClass())
                            .invoke(null, layout(result), layouts);
            Class<?> optionType = type("java.lang.foreign.Linker$Option");
            Object options = Array.newInstance(optionType, 0);
            return (MethodHandle) linkerType.getMethod("downcallHandle", type("java.lang.foreign.MemorySegment"),
                    descriptorType, options.getClass()).invoke(linker, address, descriptor, options);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Nativer Aufruf nicht bindbar: " + symbol, e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Nativer Aufruf nicht bindbar: " + symbol, e);
        }
    }

    /** Ruft einen gebundenen Handle auf. */
    static Object call(MethodHandle handle, Object... arguments) {
        try {
            return handle.invokeWithArguments(arguments);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object layout(char code) throws ReflectiveOperationException {
        String field = switch (code) {
            case 'i' -> "JAVA_INT";
            case 'j' -> "JAVA_LONG";
            case 'd' -> "JAVA_DOUBLE";
            case 'p' -> "ADDRESS";
            default -> throw new IllegalArgumentException("Unbekannter Typcode: " + code);
        };
        return type("java.lang.foreign.ValueLayout").getField(field).get(null);
    }

    private static Class<?> type(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("FFM nicht verfügbar: " + name, e);
        }
    }

    private static Object invokeStatic(String owner, String name) {
        return invoke(type(owner), null, name, new Class<?>[0]);
    }

    private static Object invoke(Class<?> owner, Object target, String name, Class<?>[] types, Object... arguments) {
        try {
            return owner.getMethod(name, types).invoke(target, arguments);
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
