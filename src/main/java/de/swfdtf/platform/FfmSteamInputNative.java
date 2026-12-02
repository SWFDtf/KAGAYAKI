package de.swfdtf.platform;

import java.lang.invoke.MethodHandle;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * {@link SteamInputNative} über die C-Flat-API der Steam-Bibliothek ({@code SteamAPI_ISteamInput_*}), dynamisch
 * per FFM gebunden ({@code #2435}); es gibt keine harte Laufzeitabhängigkeit auf Steam.
 *
 * <p>{@link #loadDefault()} versucht {@code steam_api64}, {@code libsteam_api.dylib} und {@code libsteam_api.so}
 * und liefert {@link Optional#empty()}, wenn keine Bibliothek ladbar ist oder ein benötigtes Symbol fehlt.
 * {@link #load(Function)} bindet an eine beliebige Symboltabelle (Tests, eigene Lader). Alle Aufrufe gehen über
 * {@link ForeignFunctions} (reflektives FFM). Nicht thread-sicher; Steam Input gehört auf den Hauptthread.</p>
 */
public final class FfmSteamInputNative implements SteamInputNative {

    /** Kandidaten für den Bibliotheksnamen (Windows, macOS, Linux). */
    public static final List<String> LIBRARY_CANDIDATES =
            List.of("steam_api64", "libsteam_api.dylib", "libsteam_api.so");

    /** Kandidaten für den Accessor der {@code ISteamInput}-Instanz (neueste Version zuerst). */
    static final List<String> ACCESSORS = List.of("SteamAPI_SteamInput_v006", "SteamAPI_SteamInput_v005",
            "SteamAPI_SteamInput_v001");

    private static final int MOTION_FLOATS = 10;

    private final Object self;
    private final MethodHandle init;
    private final MethodHandle runFrame;
    private final MethodHandle getActionSetHandle;
    private final MethodHandle activateActionSet;
    private final MethodHandle getDigitalActionHandle;
    private final MethodHandle getAnalogActionHandle;
    private final MethodHandle getDigitalActionData;
    private final MethodHandle getAnalogActionData;
    private final MethodHandle getMotionData;
    private final MethodHandle getConnectedControllers;
    private final MethodHandle shutdown;

    private FfmSteamInputNative(Function<String, Optional<Object>> symbols, Object self) {
        Object linker = ForeignFunctions.nativeLinker();
        Object address = ForeignFunctions.layout("address");
        Object bool = ForeignFunctions.layout("boolean");
        Object i64 = ForeignFunctions.layout("long");
        Object i32 = ForeignFunctions.layout("int");
        Object f32 = ForeignFunctions.layout("float");
        Object digital = ForeignFunctions.struct(bool, bool);
        Object analog = ForeignFunctions.struct(i32, f32, f32, bool, ForeignFunctions.padding(3));
        Object[] floats = new Object[MOTION_FLOATS];
        Arrays.fill(floats, f32);
        Object motion = ForeignFunctions.struct(floats);
        this.self = self;
        this.init = bind(symbols, linker, "Init", bool, address, bool);
        this.runFrame = bind(symbols, linker, "RunFrame", null, address, bool);
        this.getActionSetHandle = bind(symbols, linker, "GetActionSetHandle", i64, address, address);
        this.activateActionSet = bind(symbols, linker, "ActivateActionSet", null, address, i64, i64);
        this.getDigitalActionHandle = bind(symbols, linker, "GetDigitalActionHandle", i64, address, address);
        this.getAnalogActionHandle = bind(symbols, linker, "GetAnalogActionHandle", i64, address, address);
        this.getDigitalActionData = bind(symbols, linker, "GetDigitalActionData", digital, address, i64, i64);
        this.getAnalogActionData = bind(symbols, linker, "GetAnalogActionData", analog, address, i64, i64);
        this.getMotionData = bind(symbols, linker, "GetMotionData", motion, address, i64);
        this.getConnectedControllers = bind(symbols, linker, "GetConnectedControllers", i32, address, address);
        this.shutdown = bind(symbols, linker, "Shutdown", null, address);
    }

    /**
     * Lädt die Steam-Bibliothek aus den Standardkandidaten.
     *
     * @return Bindung oder leer, wenn Steam nicht vorhanden ist
     */
    public static Optional<SteamInputNative> loadDefault() {
        if (!ForeignFunctions.isAvailable()) {
            return Optional.empty();
        }
        for (String candidate : LIBRARY_CANDIDATES) {
            Object lookup;
            try {
                lookup = ForeignFunctions.libraryLookup(candidate);
            } catch (RuntimeException | LinkageError e) {
                continue;
            }
            Optional<SteamInputNative> bound = load(symbol -> ForeignFunctions.find(lookup, symbol));
            if (bound.isPresent()) {
                return bound;
            }
        }
        return Optional.empty();
    }

    /**
     * Bindet {@code ISteamInput} an eine Symboltabelle.
     *
     * @param symbols liefert zu einem Symbolnamen die Adresse ({@code MemorySegment}) oder leer
     * @return Bindung oder leer, wenn Accessor oder ein benötigtes Symbol fehlt
     */
    public static Optional<SteamInputNative> load(Function<String, Optional<Object>> symbols) {
        if (!ForeignFunctions.isAvailable()) {
            return Optional.empty();
        }
        try {
            for (String accessor : ACCESSORS) {
                Optional<Object> address = symbols.apply(accessor);
                if (address.isPresent()) {
                    Object linker = ForeignFunctions.nativeLinker();
                    MethodHandle getter = ForeignFunctions.downcall(linker, address.get(),
                            ForeignFunctions.layout("address"));
                    Object instance = getter.invokeWithArguments();
                    return Optional.of(new FfmSteamInputNative(symbols, instance));
                }
            }
            return Optional.empty();
        } catch (Throwable e) {
            return Optional.empty();
        }
    }

    private static MethodHandle bind(Function<String, Optional<Object>> symbols, Object linker, String function,
            Object result, Object... arguments) {
        String symbol = "SteamAPI_ISteamInput_" + function;
        Object address = symbols.apply(symbol)
                .orElseThrow(() -> new IllegalStateException("Symbol fehlt: " + symbol));
        return ForeignFunctions.downcall(linker, address, result, arguments);
    }

    @Override
    public boolean init() {
        return (Boolean) invoke(init, self, false);
    }

    @Override
    public void runFrame() {
        invoke(runFrame, self, false);
    }

    @Override
    public long actionSetHandle(String name) {
        return withString(name, text -> (Long) invoke(getActionSetHandle, self, text));
    }

    @Override
    public void activateActionSet(long controller, long actionSet) {
        invoke(activateActionSet, self, controller, actionSet);
    }

    @Override
    public long digitalActionHandle(String name) {
        return withString(name, text -> (Long) invoke(getDigitalActionHandle, self, text));
    }

    @Override
    public long analogActionHandle(String name) {
        return withString(name, text -> (Long) invoke(getAnalogActionHandle, self, text));
    }

    @Override
    public DigitalActionData digitalActionData(long controller, long action) {
        ByteBuffer data = structResult(getDigitalActionData, controller, action);
        return new DigitalActionData(data.get(0) != 0, data.get(1) != 0);
    }

    @Override
    public AnalogActionData analogActionData(long controller, long action) {
        ByteBuffer data = structResult(getAnalogActionData, controller, action);
        return new AnalogActionData(data.getInt(0), data.getFloat(4), data.getFloat(8), data.get(12) != 0);
    }

    @Override
    public MotionData motionData(long controller) {
        ByteBuffer data = structResult(getMotionData, controller);
        float[] values = new float[MOTION_FLOATS];
        for (int i = 0; i < MOTION_FLOATS; i++) {
            values[i] = data.getFloat(i * 4);
        }
        return new MotionData(Arrays.copyOfRange(values, 0, 4), Arrays.copyOfRange(values, 4, 7),
                Arrays.copyOfRange(values, 7, 10));
    }

    @Override
    public long[] connectedControllers() {
        Object arena = ForeignFunctions.confinedArena();
        try {
            int capacity = 16;
            Object buffer = ForeignFunctions.allocate(arena, 8L * capacity);
            int count = (Integer) invoke(getConnectedControllers, self, buffer);
            ByteBuffer bytes = ByteBuffer.wrap(ForeignFunctions.bytes(buffer)).order(ByteOrder.nativeOrder());
            long[] handles = new long[Math.min(count, capacity)];
            for (int i = 0; i < handles.length; i++) {
                handles[i] = bytes.getLong(i * 8);
            }
            return handles;
        } finally {
            closeQuietly(arena);
        }
    }

    @Override
    public void close() {
        invoke(shutdown, self);
    }

    private ByteBuffer structResult(MethodHandle handle, Object... arguments) {
        Object arena = ForeignFunctions.confinedArena();
        try {
            Object[] all = new Object[arguments.length + 2];
            all[0] = arena;
            all[1] = self;
            System.arraycopy(arguments, 0, all, 2, arguments.length);
            Object segment = invoke(handle, all);
            return ByteBuffer.wrap(ForeignFunctions.bytes(segment)).order(ByteOrder.nativeOrder());
        } finally {
            closeQuietly(arena);
        }
    }

    private static long withString(String text, Function<Object, Long> call) {
        Object arena = ForeignFunctions.confinedArena();
        try {
            return call.apply(ForeignFunctions.utf8(arena, text));
        } finally {
            closeQuietly(arena);
        }
    }

    private static Object invoke(MethodHandle handle, Object... arguments) {
        try {
            return handle.invokeWithArguments(arguments);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static void closeQuietly(Object arena) {
        try {
            ((AutoCloseable) arena).close();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
