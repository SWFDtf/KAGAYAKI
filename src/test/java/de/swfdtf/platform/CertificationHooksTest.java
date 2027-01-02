package de.swfdtf.platform;

import de.swfdtf.core.GameClock;
import de.swfdtf.core.InMemoryVfsSource;
import de.swfdtf.core.VirtualFileSystem;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checklisten-Test für {@link CertificationHooks} ({@code #5493}): löst jedes Pflichtereignis aus und prüft
 * die erwartete Reaktion der angeschlossenen Engine-Dienste.
 */
class CertificationHooksTest {

    @Test
    void checklistFiresEveryCertificationEventAndVerifiesEngineReaction() throws IOException {
        VirtualFileSystem storage = new VirtualFileSystem()
                .mount(VirtualFileSystem.USER, new InMemoryVfsSource("cert-user"));
        String aliceSaves = PlatformUserService.storageRoot("alice") + "saves/slot1.ksav";
        String bobSaves = PlatformUserService.storageRoot("bob") + "saves/slot9.ksav";
        storage.write(aliceSaves, "alice".getBytes(StandardCharsets.UTF_8));
        storage.write(bobSaves, "bob".getBytes(StandardCharsets.UTF_8));

        PlatformUserService users = new PlatformUserService(storage, List.of(
                new PlatformUserService.PlatformUser("alice", "Alice"),
                new PlatformUserService.PlatformUser("bob", "Bob")));
        LowMemoryResponder memory = new LowMemoryResponder();
        long[] textureBytes = {4096L};
        memory.register(new LowMemoryResponder.ReclaimableCache() {
            @Override
            public LowMemoryResponder.Category category() {
                return LowMemoryResponder.Category.TEXTURE;
            }

            @Override
            public long residentBytes() {
                return textureBytes[0];
            }

            @Override
            public long trim(double fraction) {
                long freed = Math.round(textureBytes[0] * fraction);
                textureBytes[0] -= freed;
                return freed;
            }
        });
        SimulatedAchievementRemote remote = new SimulatedAchievementRemote("Console");
        PlatformAchievementService achievements = new PlatformAchievementService(
                remote, storage, "user://achievements/pending.txt");
        GameClock clock = new GameClock();

        CertificationHooks hooks = new CertificationHooks();
        assertEquals(EnumSet.allOf(CertificationEvent.class), hooks.uncovered());

        hooks.on(CertificationEvent.USER_SWITCH, event -> users.switchTo("bob"));
        hooks.on(CertificationEvent.STORAGE_NOTICE,
                event -> memory.respond(LowMemoryResponder.Level.CRITICAL));
        hooks.on(CertificationEvent.NETWORK_LOSS, event -> remote.setReachable(false));
        hooks.on(CertificationEvent.SYSTEM_MENU_PAUSE, event -> clock.setPaused(true));

        assertTrue(hooks.uncovered().isEmpty());

        for (CertificationEvent event : CertificationEvent.values()) {
            assertEquals(1, hooks.fire(event));
        }

        assertEquals("bob", users.current().id());
        assertEquals(List.of("slot9.ksav"), users.saveSlots());
        assertEquals(0L, textureBytes[0]);
        assertFalse(remote.isReachable());
        achievements.unlock("offline_trophy");
        assertEquals(List.of("offline_trophy"), achievements.pending());
        assertTrue(clock.isPaused());
        assertEquals(0, clock.advanceFrame(0.1));
    }

    @Test
    void multipleHandlersRunInOrderAndMissingEventsStayUncovered() {
        CertificationHooks hooks = new CertificationHooks();
        List<String> log = new ArrayList<>();
        hooks.on(CertificationEvent.SYSTEM_MENU_PAUSE, e -> log.add("first"));
        hooks.on(CertificationEvent.SYSTEM_MENU_PAUSE, e -> log.add("second"));

        assertEquals(2, hooks.fire(CertificationEvent.SYSTEM_MENU_PAUSE));
        assertEquals(List.of("first", "second"), log);
        assertEquals(Set.of(
                CertificationEvent.USER_SWITCH,
                CertificationEvent.STORAGE_NOTICE,
                CertificationEvent.NETWORK_LOSS), hooks.uncovered());
        assertThrows(NullPointerException.class, () -> hooks.on(null, e -> { }));
        assertThrows(NullPointerException.class, () -> hooks.on(CertificationEvent.USER_SWITCH, null));
        assertThrows(NullPointerException.class, () -> hooks.fire(null));
    }
}
