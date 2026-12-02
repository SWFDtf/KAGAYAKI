package de.swfdtf.platform;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.InvocationTargetException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Gemeinsame Hilfe der FFM-Store-Adapter ({@code #2835}, {@code #2836}): öffnet eine native Bibliothek aus mehreren
 * Namenskandidaten (oder bindet an eine beliebige Symboltabelle), bindet Funktionen als {@link MethodHandle}
 * und kapselt Zeiger-/Speicherzugriffe. Alle Aufrufe laufen über {@link ForeignFunctions} (reflektives FFM, kein
 * {@code --enable-preview}). Fehlende Symbole werden als {@link StoreSdkException} gemeldet.
 */
final class FfmLibrary {

    private final Function<String, Optional<Object>> symbols;
    private final Object linker;

    private FfmLibrary(Function<String, Optional<Object>> symbols) {
        this.symbols = symbols;
        this.linker = ForeignFunctions.nativeLinker();
    }

    /**
     * Öffnet die erste ladbare Bibliothek.
     *
     * @param candidates Bibliotheksnamen oder Pfade in Prioritätsreihenfolge
     * @return Bibliothek oder leer, wenn FFM fehlt oder keine Bibliothek ladbar ist
     */
    static Optional<FfmLibrary> open(List<String> candidates) {
        if (!ForeignFunctions.isAvailable()) {
            return Optional.empty();
        }
        for (String candidate : candidates) {
            try {
                Object lookup = ForeignFunctions.libraryLookup(candidate);
                return Optional.of(new FfmLibrary(symbol -> ForeignFunctions.find(lookup, symbol)));
            } catch (RuntimeException | LinkageError e) {
                // nächster Kandidat
            }
        }
        return Optional.empty();
    }

    /**
     * Bindet an eine beliebige Symboltabelle.
     *
     * @param symbols liefert zu einem Symbolnamen die Adresse ({@code MemorySegment}) oder leer
     * @return Bibliothek oder leer, wenn FFM fehlt
     */
    static Optional<FfmLibrary> of(Function<String, Optional<Object>> symbols) {
        return ForeignFunctions.isAvailable() ? Optional.of(new FfmLibrary(symbols)) : Optional.empty();
    }

    /**
     * Prüft, ob ein Symbol exportiert wird.
     *
     * @param symbol Symbolname
     * @return {@code true}, wenn vorhanden
     */
    boolean has(String symbol) {
        return symbols.apply(symbol).isPresent();
    }

    /**
     * Liefert das erste vorhandene Symbol einer Kandidatenliste.
     *
     * @param candidates Symbolnamen
     * @return erster vorhandener Name oder leer
     */
    Optional<String> firstPresent(List<String> candidates) {
        return candidates.stream().filter(this::has).findFirst();
    }

    /**
     * Bindet eine Funktion.
     *
     * @param symbol    Symbolname
     * @param result    Rückgabelayout ({@code null} = {@code void})
     * @param arguments Argumentlayouts
     * @return Handle
     * @throws StoreSdkException wenn das Symbol fehlt
     */
    MethodHandle bind(String symbol, Object result, Object... arguments) {
        Object address = symbols.apply(symbol)
                .orElseThrow(() -> new StoreSdkException("Symbol fehlt: " + symbol));
        return ForeignFunctions.downcall(linker, address, result, arguments);
    }

    /**
     * Liefert den nativen Linker.
     *
     * @return {@code Linker}
     */
    Object linker() {
        return linker;
    }

    /**
     * Ruft ein gebundenes Handle auf.
     *
     * @param handle    Handle
     * @param arguments Argumente
     * @return Rückgabewert (oder {@code null} bei {@code void})
     */
    static Object invoke(MethodHandle handle, Object... arguments) {
        try {
            return handle.invokeWithArguments(arguments);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new StoreSdkException("Nativer Aufruf fehlgeschlagen: " + e);
        }
    }

    /**
     * Macht ein Segment als nativ geordneten {@link ByteBuffer} zugänglich.
     *
     * @param segment {@code MemorySegment}
     * @param bytes   Länge
     * @return Puffer über dem nativen Speicher
     */
    static ByteBuffer buffer(Object segment, long bytes) {
        try {
            Object sized = ForeignFunctions.reinterpret(segment, bytes);
            ByteBuffer buffer = (ByteBuffer) ForeignFunctions.segmentClass().getMethod("asByteBuffer").invoke(sized);
            return buffer.order(ByteOrder.nativeOrder());
        } catch (InvocationTargetException | NoSuchMethodException | IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Liefert die Adresse eines Segments.
     *
     * @param segment {@code MemorySegment}
     * @return Adresse
     */
    static long address(Object segment) {
        try {
            return (Long) ForeignFunctions.segmentClass().getMethod("address").invoke(segment);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Macht aus einer Adresse ein Segment der Länge 0.
     *
     * @param address Adresse
     * @return {@code MemorySegment}
     */
    static Object ofAddress(long address) {
        try {
            return ForeignFunctions.segmentClass().getMethod("ofAddress", long.class).invoke(null, address);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Schließt einen Arena.
     *
     * @param arena {@code Arena}
     */
    static void close(Object arena) {
        try {
            ((AutoCloseable) arena).close();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
