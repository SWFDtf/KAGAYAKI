package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link AudioUnlockGate} ({@code #5465}) gegen einen simulierten {@code AudioContext}. */
class AudioUnlockGateTest {

    @Test
    void titleMusicStartsInTheSameCallAsFirstClick() {
        boolean[] resumeOk = {true};
        AudioUnlockGate gate = new AudioUnlockGate(() -> resumeOk[0]);
        List<String> log = new ArrayList<>();
        gate.whenUnlocked(() -> log.add("music"));
        assertTrue(gate.promptVisible());
        assertEquals(List.of(), log);
        assertTrue(gate.onUserGesture());
        assertEquals(List.of("music"), log);
        assertFalse(gate.promptVisible());
        gate.whenUnlocked(() -> log.add("later"));
        assertEquals(List.of("music", "later"), log);
    }

    @Test
    void failedResumeKeepsGateClosedUntilNextGesture() {
        boolean[] resumeOk = {false};
        AudioUnlockGate gate = new AudioUnlockGate(() -> resumeOk[0]);
        List<String> log = new ArrayList<>();
        gate.whenUnlocked(() -> log.add("music"));
        assertFalse(gate.onUserGesture());
        assertTrue(gate.promptVisible());
        resumeOk[0] = true;
        assertTrue(gate.onUserGesture());
        assertEquals(List.of("music"), log);
        assertFalse(gate.onUserGesture());
    }
}
