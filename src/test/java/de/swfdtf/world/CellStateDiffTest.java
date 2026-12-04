package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * World-State-Diff pro Partition-Zelle ({@code #3851}): nur Abweichungen vom Initialzustand, unter 512 Byte.
 */
class CellStateDiffTest {

    private static long[] initialProps(int count, long seed) {
        Random rnd = new Random(seed);
        long[] s = new long[count];
        for (int i = 0; i < count; i++) {
            s[i] = rnd.nextInt(4) | ((long) rnd.nextInt(100) << 16);
        }
        return s;
    }

    @Test
    void cellWith500PropsAndThreeChangesNeedsUnder512BytesAndRestoresExactly() {
        long[] initial = initialProps(500, 3851L);
        long[] current = initial.clone();
        current[17] |= 1L << 8;                    // Truhe geöffnet
        current[250] = 0xFFFFL << 16 | 0x4;        // Baum gefällt, Lebenspunkte 65535
        current[499] = ~initial[499];              // Wand zerstört (alle Bits)

        WorldStateDiffStore save = new WorldStateDiffStore();
        save.capture(42, initial, current);
        byte[] bytes = save.toBytes();
        assertTrue(bytes.length < 512, "Savegame-Abschnitt " + bytes.length + " Byte");
        assertTrue(CellStateDiff.diff(42, initial, current).length < 512);

        WorldStateDiffStore reloaded = WorldStateDiffStore.fromBytes(bytes);
        assertEquals(1, reloaded.cellCount());
        assertArrayEquals(current, reloaded.restore(42, initial));
        System.out.println("[#3851] Savegame-Abschnitt: " + bytes.length + " Byte, Zell-Delta: "
                + CellStateDiff.diff(42, initial, current).length + " Byte");
    }

    @Test
    void unchangedCellsCostNothingAndRestoreTheInitialState() {
        long[] initial = initialProps(500, 1L);
        WorldStateDiffStore save = new WorldStateDiffStore();
        save.capture(7, initial, initial.clone());
        assertEquals(0, save.cellCount());
        assertArrayEquals(initial, WorldStateDiffStore.fromBytes(save.toBytes()).restore(7, initial));
    }

    @Test
    void randomRoundTripsAreExact() {
        Random rnd = new Random(99);
        for (int trial = 0; trial < 300; trial++) {
            int n = 1 + rnd.nextInt(2000);
            long[] initial = initialProps(n, trial);
            long[] current = initial.clone();
            int changes = rnd.nextInt(Math.min(n, 40) + 1);
            for (int c = 0; c < changes; c++) {
                current[rnd.nextInt(n)] = rnd.nextLong();
            }
            byte[] diff = CellStateDiff.diff(trial, initial, current);
            assertEquals(trial, CellStateDiff.cellIndex(diff));
            assertArrayEquals(current, CellStateDiff.apply(diff, initial));
        }
    }

    @Test
    void corruptedOrMismatchedDataIsRejected() {
        long[] initial = initialProps(100, 5);
        long[] current = initial.clone();
        current[3] ^= 1;
        byte[] diff = CellStateDiff.diff(1, initial, current);
        byte[] broken = Arrays.copyOf(diff, diff.length);
        broken[broken.length / 2] ^= 0x10;
        assertThrows(IllegalArgumentException.class, () -> CellStateDiff.apply(broken, initial));
        assertThrows(IllegalArgumentException.class, () -> CellStateDiff.apply(diff, new long[99]));
        assertThrows(IllegalArgumentException.class, () -> WorldStateDiffStore.fromBytes(new byte[] {1, 2, 3}));
    }
}
