package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #2243}: Abbruch während der Rotation von 50 Slots lässt jeden Slot entweder mit altem oder neuem Key
 * vollständig lesbar.
 */
class KeyRotationMigratorTest {

    private static final int SLOTS = 50;
    private static final int OLD = 1;
    private static final int NEW = 2;

    private static final class Abort extends IOException {
        private static final long serialVersionUID = 1L;

        Abort() {
            super("simulierter Abbruch");
        }
    }

    private static byte[] key(int seed) {
        byte[] key = new byte[32];
        Arrays.fill(key, (byte) seed);
        return key;
    }

    private static byte[] content(int slot) {
        byte[] data = ("slot-" + slot + "-").repeat(200 + slot * 13).getBytes(StandardCharsets.UTF_8);
        data[0] = (byte) slot;
        return data;
    }

    private static List<Path> createSlots(Path dir, KeyRotationMigrator migrator) throws Exception {
        List<Path> slots = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            Path slot = dir.resolve("slot" + i + ".ksav");
            migrator.write(slot, OLD, content(i));
            slots.add(slot);
        }
        return slots;
    }

    private static int[] assertAllReadable(KeyRotationMigrator both, List<Path> slots) throws Exception {
        int oldCount = 0;
        int newCount = 0;
        for (int i = 0; i < slots.size(); i++) {
            byte[] container = Files.readAllBytes(slots.get(i));
            int keyId = KeyedSaveContainer.keyId(container);
            assertTrue(keyId == OLD || keyId == NEW, "slot " + i + " keyId " + keyId);
            assertArrayEquals(content(i), both.read(slots.get(i)), "slot " + i + " vollständig lesbar");
            if (keyId == OLD) {
                oldCount++;
            } else {
                newCount++;
            }
        }
        return new int[] {oldCount, newCount};
    }

    @Test
    void abortAtAnyPointLeavesEverySlotReadableWithOldOrNewKey(@TempDir Path dir) throws Exception {
        Map<Integer, byte[]> keys = Map.of(OLD, key(11), NEW, key(22));
        int scenario = 0;
        for (int abortSlot : new int[] {0, 24, 49}) {
            for (KeyRotationMigrator.Phase abortPhase : KeyRotationMigrator.Phase.values()) {
                for (boolean tornTemp : new boolean[] {false, true}) {
                    Path run = Files.createDirectory(dir.resolve("run" + scenario++));
                    KeyRotationMigrator migrator = new KeyRotationMigrator(keys, new SecureRandom());
                    List<Path> slots = createSlots(run, migrator);

                    assertThrows(Abort.class, () -> migrator.rotate(slots, NEW, (i, slot, phase) -> {
                        if (i == abortSlot && phase == abortPhase) {
                            Path temp = KeyRotationMigrator.tempFile(slot);
                            if (tornTemp && Files.exists(temp)) {
                                // halb geschriebene Temp-Datei wie nach einem Kill mitten im write()
                                try (FileChannel ch = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                                    ch.truncate(ch.size() / 2);
                                }
                            }
                            throw new Abort();
                        }
                    }));

                    int[] counts = assertAllReadable(migrator, slots);
                    int expectedNew = abortPhase == KeyRotationMigrator.Phase.SWAPPED ? abortSlot + 1 : abortSlot;
                    assertEquals(expectedNew, counts[1], "abort " + abortSlot + "/" + abortPhase);
                    assertEquals(SLOTS, counts[0] + counts[1]);

                    // Wiederaufnahme: räumt Temp-Reste ab und schließt die Rotation ab.
                    KeyRotationMigrator.Report report = migrator.rotate(slots, NEW);
                    assertEquals(SLOTS - expectedNew, report.rotated());
                    assertEquals(expectedNew, report.alreadyCurrent());
                    KeyRotationMigrator newOnly = new KeyRotationMigrator(Map.of(NEW, key(22)), new SecureRandom());
                    assertArrayEquals(new int[] {0, SLOTS}, assertAllReadable(newOnly, slots));
                    for (Path slot : slots) {
                        assertFalse(Files.exists(KeyRotationMigrator.tempFile(slot)));
                    }
                }
            }
        }
    }

    @Test
    void corruptedTempCopyFailsVerificationAndKeepsTheOldSlot(@TempDir Path dir) throws Exception {
        Map<Integer, byte[]> keys = Map.of(OLD, key(11), NEW, key(22));
        KeyRotationMigrator migrator = new KeyRotationMigrator(keys, new SecureRandom());
        List<Path> slots = createSlots(dir, migrator);
        assertThrows(GeneralSecurityException.class, () -> migrator.rotate(slots, NEW, (i, slot, phase) -> {
            if (i == 7 && phase == KeyRotationMigrator.Phase.TEMP_WRITTEN) {
                byte[] temp = Files.readAllBytes(KeyRotationMigrator.tempFile(slot));
                temp[temp.length - 5] ^= 0x10;
                Files.write(KeyRotationMigrator.tempFile(slot), temp);
            }
        }));
        assertArrayEquals(new int[] {SLOTS - 7, 7}, assertAllReadable(migrator, slots));
        assertEquals(OLD, KeyedSaveContainer.keyId(Files.readAllBytes(slots.get(7))));
    }

    @Test
    void headerKeyIdIsAuthenticated(@TempDir Path dir) throws Exception {
        Map<Integer, byte[]> keys = Map.of(OLD, key(11), NEW, key(11));
        KeyRotationMigrator migrator = new KeyRotationMigrator(keys, new SecureRandom());
        Path slot = dir.resolve("s.ksav");
        migrator.write(slot, OLD, content(1));
        byte[] container = Files.readAllBytes(slot);
        container[8] = NEW;
        assertEquals(NEW, KeyedSaveContainer.keyId(container));
        assertThrows(GeneralSecurityException.class, () -> KeyedSaveContainer.open(container, keys::get));
        assertThrows(GeneralSecurityException.class,
                () -> KeyedSaveContainer.open(Files.readAllBytes(slot), id -> null));
    }
}
