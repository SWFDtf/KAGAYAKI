package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests der Steam-Input-FFM-Brücke ({@code #2435}) ohne echte Steam-Bibliothek. */
class SteamInputBridgeTest {

    /**
     * Mock-Bibliothek: stellt die Flat-API-Symbole als native Upcall-Stubs bereit. Die Brücke ruft sie über echte
     * FFM-Downcalls (inklusive Struct-Rückgaben und Zeigerargumenten) auf, wie bei {@code steam_api64}.
     */
    private static final class MockSteamLibrary {
        final Map<String, Object> symbols = new HashMap<>();
        final Map<String, Long> actionSets = Map.of("Menu", 0x1001L, "InGame", 0x1002L);
        final List<String> resolvedActionSets = new ArrayList<>();
        final List<long[]> activations = new ArrayList<>();
        final AtomicInteger frames = new AtomicInteger();
        final AtomicInteger shutdowns = new AtomicInteger();
        final boolean initResult;
        private final Object self = ForeignFunctions.allocate(ForeignFunctions.globalArena(), 8);

        MockSteamLibrary(boolean initResult) throws ReflectiveOperationException {
            this.initResult = initResult;
            Object linker = ForeignFunctions.nativeLinker();
            Object address = ForeignFunctions.layout("address");
            Object bool = ForeignFunctions.layout("boolean");
            Object i64 = ForeignFunctions.layout("long");
            Object i32 = ForeignFunctions.layout("int");
            Object f32 = ForeignFunctions.layout("float");
            Object digital = ForeignFunctions.struct(bool, bool);
            Object analog = ForeignFunctions.struct(i32, f32, f32, bool, ForeignFunctions.padding(3));
            Object motion = ForeignFunctions.struct(f32, f32, f32, f32, f32, f32, f32, f32, f32, f32);
            register(linker, "SteamAPI_SteamInput_v006", "accessor", address);
            register(linker, "SteamAPI_ISteamInput_Init", "init", bool, address, bool);
            register(linker, "SteamAPI_ISteamInput_RunFrame", "runFrame", null, address, bool);
            register(linker, "SteamAPI_ISteamInput_GetActionSetHandle", "actionSet", i64, address, address);
            register(linker, "SteamAPI_ISteamInput_ActivateActionSet", "activate", null, address, i64, i64);
            register(linker, "SteamAPI_ISteamInput_GetDigitalActionHandle", "digitalHandle", i64, address, address);
            register(linker, "SteamAPI_ISteamInput_GetAnalogActionHandle", "analogHandle", i64, address, address);
            register(linker, "SteamAPI_ISteamInput_GetDigitalActionData", "digitalData", digital, address, i64, i64);
            register(linker, "SteamAPI_ISteamInput_GetAnalogActionData", "analogData", analog, address, i64, i64);
            register(linker, "SteamAPI_ISteamInput_GetMotionData", "motionData", motion, address, i64);
            register(linker, "SteamAPI_ISteamInput_GetConnectedControllers", "controllers", i32, address, address);
            register(linker, "SteamAPI_ISteamInput_Shutdown", "shutdown", null, address);
        }

        private void register(Object linker, String symbol, String method, Object result, Object... arguments)
                throws ReflectiveOperationException {
            java.lang.reflect.Method target = null;
            for (java.lang.reflect.Method candidate : MockSteamLibrary.class.getDeclaredMethods()) {
                if (candidate.getName().equals(method)) {
                    target = candidate;
                }
            }
            MethodHandle handle = MethodHandles.lookup().unreflect(target).bindTo(this);
            Class<?> seg = ForeignFunctions.segmentClass();
            Class<?>[] parameterTypes = new Class<?>[arguments.length];
            Class<?>[] declared = target.getParameterTypes();
            for (int i = 0; i < arguments.length; i++) {
                parameterTypes[i] = declared[i] == Object.class ? seg : declared[i];
            }
            Class<?> returnType = target.getReturnType() == Object.class ? seg : target.getReturnType();
            handle = handle.asType(MethodType.methodType(returnType, parameterTypes));
            symbols.put(symbol, ForeignFunctions.upcall(linker, handle, result, arguments));
        }

        Optional<Object> lookup(String symbol) {
            return Optional.ofNullable(symbols.get(symbol));
        }

        Object accessor() {
            return self;
        }

        boolean init(Object instance, boolean explicitRunFrame) {
            return initResult;
        }

        void runFrame(Object instance, boolean reserved) {
            frames.incrementAndGet();
        }

        long actionSet(Object instance, Object name) {
            String text = ForeignFunctions.readUtf8(ForeignFunctions.reinterpret(name, 256));
            resolvedActionSets.add(text);
            return actionSets.getOrDefault(text, 0L);
        }

        void activate(Object instance, long controller, long actionSet) {
            activations.add(new long[] {controller, actionSet});
        }

        long digitalHandle(Object instance, Object name) {
            return ForeignFunctions.readUtf8(ForeignFunctions.reinterpret(name, 256)).equals("jump") ? 0x2001L : 0L;
        }

        long analogHandle(Object instance, Object name) {
            return ForeignFunctions.readUtf8(ForeignFunctions.reinterpret(name, 256)).equals("move") ? 0x3001L : 0L;
        }

        Object digitalData(Object instance, long controller, long action) {
            return struct(new byte[] {1, (byte) (action == 0x2001L ? 1 : 0)});
        }

        Object analogData(Object instance, long controller, long action) {
            ByteBuffer data = ByteBuffer.allocate(16).order(ByteOrder.nativeOrder());
            data.putInt(0, 2).putFloat(4, 0.5f).putFloat(8, -0.25f).put(12, (byte) 1);
            return struct(data.array());
        }

        Object motionData(Object instance, long controller) {
            ByteBuffer data = ByteBuffer.allocate(40).order(ByteOrder.nativeOrder());
            for (int i = 0; i < 10; i++) {
                data.putFloat(i * 4, i + 0.5f);
            }
            return struct(data.array());
        }

        int controllers(Object instance, Object out) {
            ByteBuffer data = ByteBuffer.allocate(16).order(ByteOrder.nativeOrder());
            data.putLong(0, 11L).putLong(8, 22L);
            ForeignFunctions.write(ForeignFunctions.reinterpret(out, 128), data.array());
            return 2;
        }

        void shutdown(Object instance) {
            shutdowns.incrementAndGet();
        }

        private static Object struct(byte[] content) {
            Object segment = ForeignFunctions.allocate(ForeignFunctions.globalArena(), content.length);
            ForeignFunctions.write(segment, content);
            return segment;
        }
    }

    private static SteamInputBridge mockBridge(MockSteamLibrary library) {
        return SteamInputBridge.open(() -> FfmSteamInputNative.load(library::lookup), null);
    }

    /** Akzeptanz Teil 1: Bei fehlender {@code steam_api64} sauberer Fallback auf GLFW/HID ohne Ausnahme. */
    @Test
    void missingSteamLibraryFallsBackCleanlyToGlfwHid() {
        HidTransportService hid = new SimulatedHidTransportService();
        try (SteamInputBridge empty = SteamInputBridge.open(Optional::empty, hid);
                SteamInputBridge unloadable = SteamInputBridge.open(() -> {
                    throw new UnsatisfiedLinkError("steam_api64 not found");
                }, hid);
                SteamInputBridge noSymbols = SteamInputBridge.open(
                        () -> FfmSteamInputNative.load(symbol -> Optional.empty()), hid)) {
            for (SteamInputBridge bridge : List.of(empty, unloadable, noSymbols)) {
                assertEquals(SteamInputBridge.Backend.GLFW_HID_FALLBACK, bridge.backend());
                assertSame(hid, bridge.fallbackHid().orElseThrow());
                bridge.runFrame();
                assertTrue(bridge.actionSetHandle("Menu").isEmpty());
                assertFalse(bridge.activateActionSet(1, "Menu"));
                assertTrue(bridge.digital(1, "jump").isEmpty());
                assertTrue(bridge.analog(1, "move").isEmpty());
                assertTrue(bridge.motion(1).isEmpty());
                assertEquals(0, bridge.controllers().length);
            }
        }
        // echte Standardsuche: auf Rechnern ohne Steam ist die Bibliothek nicht ladbar
        try (SteamInputBridge real = SteamInputBridge.open(hid)) {
            assertNotNull(real.backend());
        }
    }

    /** Schlägt {@code Init} fehl, bleibt die Brücke im Fallback und gibt die Bindung frei. */
    @Test
    void failedInitFallsBackAndShutsDown() throws ReflectiveOperationException {
        MockSteamLibrary library = new MockSteamLibrary(false);
        try (SteamInputBridge bridge = mockBridge(library)) {
            assertEquals(SteamInputBridge.Backend.GLFW_HID_FALLBACK, bridge.backend());
        }
        assertEquals(1, library.shutdowns.get());
    }

    /** Akzeptanz Teil 2: Mit Mock-Library werden Action-Set-Handles über echte FFM-Aufrufe korrekt aufgelöst. */
    @Test
    void mockLibraryResolvesActionSetHandlesViaFfm() throws ReflectiveOperationException {
        MockSteamLibrary library = new MockSteamLibrary(true);
        try (SteamInputBridge bridge = mockBridge(library)) {
            assertEquals(SteamInputBridge.Backend.STEAM_INPUT, bridge.backend());
            assertEquals(OptionalLong.of(0x1001L), bridge.actionSetHandle("Menu"));
            assertEquals(OptionalLong.of(0x1002L), bridge.actionSetHandle("InGame"));
            assertTrue(bridge.actionSetHandle("Unbekannt").isEmpty(), "Handle 0 = unbekannt");
            assertEquals(OptionalLong.of(0x1001L), bridge.actionSetHandle("Menu"));
            assertEquals(List.of("Menu", "InGame", "Unbekannt"), library.resolvedActionSets,
                    "jeder Name wird nur einmal aufgelöst");

            assertTrue(bridge.activateActionSet(77L, "InGame"));
            assertFalse(bridge.activateActionSet(77L, "Unbekannt"));
            assertEquals(1, library.activations.size());
            assertArrayEquals(new long[] {77L, 0x1002L}, library.activations.get(0));
        }
        assertEquals(1, library.shutdowns.get());
    }

    /** Digitale/analoge Aktionen, Bewegungsdaten, Controller und Frames laufen durch echte FFM-Struct-Rückgaben. */
    @Test
    void mockLibraryReturnsActionDataMotionAndControllers() throws ReflectiveOperationException {
        MockSteamLibrary library = new MockSteamLibrary(true);
        try (SteamInputBridge bridge = mockBridge(library)) {
            bridge.runFrame();
            bridge.runFrame();
            assertEquals(2, library.frames.get());

            SteamInputNative.DigitalActionData digital = bridge.digital(11L, "jump").orElseThrow();
            assertTrue(digital.state());
            assertTrue(digital.active());
            assertTrue(bridge.digital(11L, "unbekannt").isEmpty());

            SteamInputNative.AnalogActionData analog = bridge.analog(11L, "move").orElseThrow();
            assertEquals(2, analog.mode());
            assertEquals(0.5f, analog.x());
            assertEquals(-0.25f, analog.y());
            assertTrue(analog.active());

            SteamInputNative.MotionData motion = bridge.motion(11L).orElseThrow();
            assertArrayEquals(new float[] {0.5f, 1.5f, 2.5f, 3.5f}, motion.rotationQuaternion());
            assertArrayEquals(new float[] {4.5f, 5.5f, 6.5f}, motion.positionAcceleration());
            assertArrayEquals(new float[] {7.5f, 8.5f, 9.5f}, motion.rotationVelocity());

            assertArrayEquals(new long[] {11L, 22L}, bridge.controllers());
        }
    }
}
