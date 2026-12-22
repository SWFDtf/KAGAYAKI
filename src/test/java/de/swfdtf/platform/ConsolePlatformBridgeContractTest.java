package de.swfdtf.platform;

import de.swfdtf.core.InMemoryVfsSource;
import de.swfdtf.core.VirtualFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5491}: derselbe Vertrag gilt für das Desktop-Backend und die Mock-Konsole.
 */
class ConsolePlatformBridgeContractTest {

    /** Ein Backend-Kandidat für den gemeinsamen Vertrag. */
    record Candidate(String name, Function<VirtualFileSystem, ConsolePlatformBridge> factory) {

        @Override
        public String toString() {
            return name;
        }
    }

    static List<Candidate> candidates() {
        return List.of(
                new Candidate("desktop", fs -> new DesktopConsolePlatformBridge("alice", fs, true)),
                new Candidate("simulated", fs -> new SimulatedConsolePlatformBridge("alice", fs, true)));
    }

    private static VirtualFileSystem freshStorage() {
        return new VirtualFileSystem().mount(VirtualFileSystem.USER, new InMemoryVfsSource("test-user"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("candidates")
    void userIdIsNonBlank(Candidate candidate) {
        ConsolePlatformBridge bridge = candidate.factory().apply(freshStorage());
        assertFalse(bridge.userId().isBlank());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("candidates")
    void storageRoundTripsUnderUserScheme(Candidate candidate) throws IOException {
        ConsolePlatformBridge bridge = candidate.factory().apply(freshStorage());
        byte[] payload = "spielstand".getBytes(StandardCharsets.UTF_8);
        bridge.storage().write("user://saves/slot1.ksav", payload);
        assertArrayEquals(payload, bridge.storage().read("user://saves/slot1.ksav"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("candidates")
    void suspendRequestAndConfirmDialogWork(Candidate candidate) {
        ConsolePlatformBridge bridge = candidate.factory().apply(freshStorage());
        assertTrue(bridge.requestSuspend());
        assertTrue(bridge.confirm("Speichern", "Jetzt speichern?"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("candidates")
    void blankDialogTitleIsRejected(Candidate candidate) {
        ConsolePlatformBridge bridge = candidate.factory().apply(freshStorage());
        assertThrows(IllegalArgumentException.class, () -> bridge.confirm(" ", "Text"));
        assertThrows(NullPointerException.class, () -> bridge.confirm(null, "Text"));
    }

    @Test
    void simulatedBridgeRecordsDialogsAndHonoursSuspendSwitch() {
        SimulatedConsolePlatformBridge bridge = new SimulatedConsolePlatformBridge("bob", freshStorage(), false);
        assertFalse(bridge.confirm("Löschen", "Sicher?"));
        assertEquals(List.of("Löschen"), bridge.dialogTitles());
        bridge.setSuspendAllowed(false);
        assertFalse(bridge.requestSuspend());
    }

    @Test
    void desktopAndSimulatedBridgesReturnStorageOfTheirOwnVfs() {
        VirtualFileSystem fs = freshStorage();
        assertTrue(new DesktopConsolePlatformBridge("alice", fs, true).storage() == fs);
        assertTrue(new SimulatedConsolePlatformBridge("alice", fs, true).storage() == fs);
    }
}
