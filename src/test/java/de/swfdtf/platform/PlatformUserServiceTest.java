package de.swfdtf.platform;

import de.swfdtf.core.InMemoryVfsSource;
import de.swfdtf.core.VirtualFileSystem;
import de.swfdtf.platform.PlatformUserService.PlatformUser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5494}: Wechsel des Mock-Nutzers lädt automatisch dessen Spielstandsliste.
 */
class PlatformUserServiceTest {

    private static VirtualFileSystem storage() {
        return new VirtualFileSystem().mount(VirtualFileSystem.USER, new InMemoryVfsSource("users"));
    }

    @Test
    void switchingMockUserLoadsItsOwnSaveSlotListAutomatically() throws IOException {
        VirtualFileSystem fs = storage();
        fs.write(PlatformUserService.storageRoot("alice") + "saves/slot1.ksav", new byte[] {1});
        fs.write(PlatformUserService.storageRoot("alice") + "saves/auto.ksav", new byte[] {2});
        fs.write(PlatformUserService.storageRoot("bob") + "saves/slot9.ksav", new byte[] {3});
        PlatformUserService service = new PlatformUserService(fs,
                List.of(new PlatformUser("alice", "Alice"), new PlatformUser("bob", "Bob")));
        assertEquals(List.of("auto.ksav", "slot1.ksav"), service.saveSlots());

        List<String> notified = new ArrayList<>();
        service.onSwitch(user -> notified.add(user.id()));
        service.switchTo("bob");

        assertEquals("bob", service.current().id());
        assertEquals(List.of("slot9.ksav"), service.saveSlots());
        assertEquals(List.of("bob"), notified);
    }

    @Test
    void unknownAccountIsRejectedAndStateStaysUnchanged() {
        PlatformUserService service = new PlatformUserService(storage(),
                List.of(new PlatformUser("alice", "Alice")));
        assertThrows(IllegalArgumentException.class, () -> service.switchTo("mallory"));
        assertEquals("alice", service.current().id());
    }

    @Test
    void accountRootIsHexEncodedAndCannotEscapeTheAccountArea() {
        String root = PlatformUserService.storageRoot("../../etc");
        assertTrue(root.startsWith(PlatformUserService.ACCOUNT_ROOT));
        assertFalse(root.substring(PlatformUserService.ACCOUNT_ROOT.length()).contains(".."));
        assertFalse(PlatformUserService.storageRoot("a").equals(PlatformUserService.storageRoot("b")));
    }

    @Test
    void emptyAccountListAndDuplicateIdsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PlatformUserService(storage(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new PlatformUserService(storage(),
                List.of(new PlatformUser("alice", "A"), new PlatformUser("alice", "B"))));
    }
}
