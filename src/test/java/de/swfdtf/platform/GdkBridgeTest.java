package de.swfdtf.platform;

import de.swfdtf.core.InMemoryVfsSource;
import de.swfdtf.core.VirtualFileSystem;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5523} auf Java-Ebene: Suspend/Resume über einen GDK-Simulator stellt den Spielzustand
 * vollständig wieder her. Die native GDK-Laufzeit fehlt in dieser Umgebung; der Simulator erfüllt nur
 * {@link GdkServices}.
 */
class GdkBridgeTest {

    /** Simulierte GDK-Dienste mit schaltbarer Suspend-Erlaubnis und Dialogprotokoll. */
    static final class SimulatedGdkServices implements GdkServices {
        private final String userId;
        private boolean suspendAllowed = true;
        private final List<String> dialogs = new ArrayList<>();

        SimulatedGdkServices(String userId) {
            this.userId = userId;
        }

        void setSuspendAllowed(boolean allowed) {
            this.suspendAllowed = allowed;
        }

        @Override
        public String currentUserId() {
            return userId;
        }

        @Override
        public boolean suspendAllowed() {
            return suspendAllowed;
        }

        @Override
        public boolean confirm(String title, String message) {
            dialogs.add(title);
            return true;
        }
    }

    /** Spielzustand als Liste von Zeilen, vollständig über Snapshot serialisierbar. */
    static final class GameState implements GdkBridge.SuspendableState {
        final List<String> lines = new ArrayList<>(List.of("level=3", "gold=120", "quest=open"));

        @Override
        public byte[] captureState() {
            return String.join("\n", lines).getBytes(StandardCharsets.UTF_8);
        }

        @Override
        public void restoreState(byte[] snapshot) {
            lines.clear();
            String text = new String(snapshot, StandardCharsets.UTF_8);
            lines.addAll(List.of(text.split("\n")));
        }
    }

    private static VirtualFileSystem freshStorage() {
        return new VirtualFileSystem().mount(VirtualFileSystem.USER, new InMemoryVfsSource("gdk-user"));
    }

    @Test
    void contractBasicsUserStorageAndDialogs() throws IOException {
        SimulatedGdkServices services = new SimulatedGdkServices("xuid-42");
        GdkBridge bridge = new GdkBridge(services, freshStorage(), new GameState());
        assertEquals("xuid-42", bridge.userId());
        byte[] payload = "spielstand".getBytes(StandardCharsets.UTF_8);
        bridge.storage().write("user://saves/slot1.ksav", payload);
        assertArrayEquals(payload, bridge.storage().read("user://saves/slot1.ksav"));
        assertTrue(bridge.confirm("Speichern", "Jetzt speichern?"));
        assertThrows(IllegalArgumentException.class, () -> bridge.confirm(" ", "Text"));
        assertThrows(NullPointerException.class, () -> bridge.confirm(null, "Text"));
    }

    @Test
    void blankUserIdFromServicesIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new GdkBridge(new SimulatedGdkServices(" "), freshStorage(), new GameState()));
    }

    @Test
    void suspendResumeRestoresCompleteGameState() {
        SimulatedGdkServices services = new SimulatedGdkServices("xuid-42");
        GameState state = new GameState();
        GdkBridge bridge = new GdkBridge(services, freshStorage(), state);
        List<String> beforeSuspend = List.copyOf(state.lines);

        assertTrue(bridge.requestSuspend());
        state.lines.set(1, "gold=999");
        state.lines.add("quest=changed-while-suspended");
        bridge.resume();

        assertEquals(beforeSuspend, state.lines, "Resume stellt den gesamten Zustand wieder her");
    }

    @Test
    void deniedSuspendLeavesStateUntouched() {
        SimulatedGdkServices services = new SimulatedGdkServices("xuid-42");
        services.setSuspendAllowed(false);
        GameState state = new GameState();
        GdkBridge bridge = new GdkBridge(services, freshStorage(), state);
        List<String> before = List.copyOf(state.lines);

        assertFalse(bridge.requestSuspend());
        assertThrows(IllegalStateException.class, bridge::resume);
        assertEquals(before, state.lines);
    }
}
