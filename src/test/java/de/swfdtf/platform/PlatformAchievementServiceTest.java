package de.swfdtf.platform;

import de.swfdtf.core.InMemoryVfsSource;
import de.swfdtf.core.VirtualFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #5495}: offline freigeschaltete Erfolge werden nach Reconnect genau einmal gemeldet.
 */
class PlatformAchievementServiceTest {

    private static final String QUEUE = "user://achievements/pending.txt";

    private static VirtualFileSystem storage() {
        return new VirtualFileSystem().mount(VirtualFileSystem.USER, new InMemoryVfsSource("achievements"));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"Steam", "Game Center", "Google Play Games"})
    void offlineUnlocksAreReportedExactlyOnceAfterReconnect(String remoteName) {
        SimulatedAchievementRemote remote = new SimulatedAchievementRemote(remoteName);
        remote.setReachable(false);
        PlatformAchievementService service = new PlatformAchievementService(remote, storage(), QUEUE);

        service.unlock("ACH_A");
        service.unlock("ACH_A");
        service.unlock("ACH_B");
        assertEquals(0, remote.unlockCalls());
        assertEquals(List.of("ACH_A", "ACH_B"), service.pending());

        remote.setReachable(true);
        assertEquals(2, service.flush());
        assertEquals(0, service.flush());
        assertEquals(2, remote.unlockCalls());
        assertEquals(Set.of("ACH_A", "ACH_B"), remote.unlocked());
        assertEquals(List.of(), service.pending());
    }

    @Test
    void queueSurvivesRestartAndIsReportedOnce() {
        VirtualFileSystem fs = storage();
        SimulatedAchievementRemote remote = new SimulatedAchievementRemote("Steam");
        remote.setReachable(false);
        new PlatformAchievementService(remote, fs, QUEUE).unlock("ACH_RESTART");

        remote.setReachable(true);
        PlatformAchievementService afterRestart = new PlatformAchievementService(remote, fs, QUEUE);
        assertEquals(List.of("ACH_RESTART"), afterRestart.pending());
        assertEquals(1, afterRestart.flush());
        assertEquals(0, afterRestart.flush());
        assertEquals(1, remote.unlockCalls());
    }

    @Test
    void unlockAfterSendButBeforeDequeueIsNotSentAgain() throws IOException {
        VirtualFileSystem fs = storage();
        SimulatedAchievementRemote remote = new SimulatedAchievementRemote("Game Center");
        remote.unlock("ACH_CRASH");
        fs.write(QUEUE, "ACH_CRASH".getBytes(StandardCharsets.UTF_8));

        PlatformAchievementService recovered = new PlatformAchievementService(remote, fs, QUEUE);
        assertEquals(0, recovered.flush());
        assertEquals(1, remote.unlockCalls());
        assertEquals(List.of(), recovered.pending());
    }

    @Test
    void onlineUnlockIsReportedImmediatelyAndRejectsBlankIds() {
        SimulatedAchievementRemote remote = new SimulatedAchievementRemote("Google Play Games");
        PlatformAchievementService service = new PlatformAchievementService(remote, storage(), QUEUE);
        service.unlock("ACH_LIVE");
        assertEquals(1, remote.unlockCalls());
        assertEquals(List.of(), service.pending());
        assertThrows(IllegalArgumentException.class, () -> service.unlock(" "));
    }
}
