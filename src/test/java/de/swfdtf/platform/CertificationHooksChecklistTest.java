package de.swfdtf.platform;

import de.swfdtf.core.InMemoryVfsSource;
import de.swfdtf.core.VirtualFileSystem;
import de.swfdtf.platform.PlatformUserService.PlatformUser;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Akzeptanztest für {@code #5493}: die Checkliste löst jedes Pflichtereignis aus und prüft die Reaktion der Engine
 * an den echten Dienstobjekten.
 */
class CertificationHooksChecklistTest {

    @Test
    void everyCertificationEventTriggersItsExpectedEngineReaction() throws Exception {
        VirtualFileSystem fs = new VirtualFileSystem().mount(VirtualFileSystem.USER,
                new InMemoryVfsSource("cert"));
        fs.write(PlatformUserService.storageRoot("bob") + "saves/bob.ksav", new byte[] {1});
        PlatformUserService users = new PlatformUserService(fs,
                List.of(new PlatformUser("alice", "Alice"), new PlatformUser("bob", "Bob")));
        SimulatedConsolePlatformBridge console = new SimulatedConsolePlatformBridge("alice", fs, true);
        SimulatedAchievementRemote remote = new SimulatedAchievementRemote("Steam");
        PlatformAchievementService achievements =
                new PlatformAchievementService(remote, fs, "user://achievements/pending.txt");

        CertificationHooks hooks = new CertificationHooks();
        assertEquals(Set.of(CertificationEvent.values()), hooks.uncovered());
        List<String> reactions = new ArrayList<>();
        hooks.on(CertificationEvent.USER_SWITCH, event -> {
            users.switchTo("bob");
            reactions.add("slots=" + users.saveSlots());
        });
        hooks.on(CertificationEvent.STORAGE_NOTICE, event -> reactions.add("save-offered"));
        hooks.on(CertificationEvent.NETWORK_LOSS, event -> {
            remote.setReachable(false);
            achievements.unlock("ACH_OFFLINE");
            reactions.add("queued=" + achievements.pending());
        });
        hooks.on(CertificationEvent.SYSTEM_MENU_PAUSE, event -> reactions.add("suspend=" + console.requestSuspend()));

        assertFalse(hooks.uncovered().contains(CertificationEvent.SYSTEM_MENU_PAUSE));
        assertEquals(Set.of(), hooks.uncovered());
        for (CertificationEvent event : CertificationEvent.values()) {
            assertEquals(1, hooks.fire(event));
        }

        assertEquals(List.of("slots=[bob.ksav]", "save-offered", "queued=[ACH_OFFLINE]", "suspend=true"), reactions);
        assertEquals(0, remote.unlockCalls());
        assertEquals("bob", users.current().id());
    }
}
