package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #2827}: Ein 1-MB-Asset-Patch auf ein 2-GB-{@code .vpak} erzeugt eine {@code .vpatch}-Datei
 * &lt; 1,2 MB, und der atomare Rebuild liefert ein per SHA-256 verifiziertes, bit-identisches Zielarchiv.
 */
class VpakDeltaPatcherTest {

    private static final int ASSET = 1024 * 1024;

    @TempDir
    Path work;

    /** Schneller deterministischer Zufallsstrom (SplitMix64). */
    static final class RandomStream extends InputStream {
        private long state;
        private long remaining;

        RandomStream(long seed, long length) {
            this.state = seed;
            this.remaining = length;
        }

        @Override
        public int read() {
            byte[] one = new byte[1];
            return read(one, 0, 1) < 0 ? -1 : one[0] & 0xFF;
        }

        @Override
        public int read(byte[] b, int off, int len) {
            if (remaining <= 0) {
                return -1;
            }
            int n = (int) Math.min(len, remaining);
            int i = 0;
            while (i < n) {
                state += 0x9E3779B97F4A7C15L;
                long z = state;
                z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
                z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
                z ^= z >>> 31;
                for (int k = 0; k < 8 && i < n; k++, i++) {
                    b[off + i] = (byte) (z >>> (k * 8));
                }
            }
            remaining -= n;
            return n;
        }
    }

    private static byte[] random(long seed, int len) throws IOException {
        return new RandomStream(seed, len).readAllBytes();
    }

    private static void buildVpak(Path file, int assets, int changedAsset, long changedSeed) throws IOException {
        try (VpakV3Writer writer = new VpakV3Writer(file, new ZstdFrameCodec(), VpakV3Writer.DEFAULT_FRAME_SIZE)) {
            writer.addEntry("project.vjava.json", "{\"name\":\"patch-demo\"}".getBytes());
            for (int i = 0; i < assets; i++) {
                long seed = i == changedAsset ? changedSeed : 1_000_000L + i;
                writer.addEntry(String.format("assets/bundle/%04d.bin", i), new RandomStream(seed, ASSET));
            }
        }
    }

    @Test
    void oneMegabyteAssetPatchOnTwoGigabyteVpakIsSmallAndRebuildsBitIdentically() throws IOException {
        assumeTrue(Files.getFileStore(work).getUsableSpace() > 8L << 30, "benötigt ≈ 6 GiB freien Temp-Speicher");
        Path oldVpak = work.resolve("game-1.0.vpak");
        Path newVpak = work.resolve("game-1.1.vpak");
        long t0 = System.nanoTime();
        buildVpak(oldVpak, 2048, -1, 0);
        buildVpak(newVpak, 2048, 1024, 42);
        assertTrue(Files.size(oldVpak) >= 2L << 30, "2-GiB-Archiv: " + Files.size(oldVpak));
        assertEquals(Files.size(oldVpak), Files.size(newVpak));

        long t1 = System.nanoTime();
        Path patch = work.resolve("game-1.0-to-1.1.vpatch");
        VpakDeltaPatcher.PatchStats stats = VpakDeltaPatcher.createPatch(oldVpak, newVpak, patch,
                FastCdcChunker.forArchives());
        long t2 = System.nanoTime();
        Path target = work.resolve("installed").resolve("game.vpak");
        Files.createDirectories(target.getParent());
        Files.copy(oldVpak, target);
        byte[] sha = VpakDeltaPatcher.applyPatch(target, patch, target);
        long t3 = System.nanoTime();

        System.out.printf("#2827 2 GiB: .vpatch %,d B, %s; Aufbau %.1f s, Patch %.1f s, Rebuild %.1f s%n",
                Files.size(patch), stats, (t1 - t0) / 1e9, (t2 - t1) / 1e9, (t3 - t2) / 1e9);
        assertTrue(Files.size(patch) < 1_200_000L, ".vpatch zu groß: " + Files.size(patch));
        assertEquals(Files.size(patch), stats.patchSize());
        assertTrue(stats.copiedBytes() > Files.size(newVpak) - 2L * ASSET, "fast alles per COPY");
        assertTrue(stats.copyOps() <= 4, "zusammengefasste COPY-Bereiche: " + stats.copyOps());

        assertEquals(-1L, Files.mismatch(newVpak, target), "bit-identisches Zielarchiv");
        assertArrayEquals(VpakDeltaPatcher.sha256(newVpak), sha, "SHA-256 des Ziels");
        try (VpakV3Archive archive = VpakV3Archive.open(target)) {
            assertArrayEquals(random(42, ASSET), archive.read("assets/bundle/1024.bin"));
        }
    }

    @Test
    void patchesHandleInsertionsDeletionsInPlaceUpdatesAndRejectBadInputsAtomically() throws IOException {
        byte[] base = random(7, 6 << 20);
        byte[] changed = new byte[base.length + 1000];
        System.arraycopy(base, 0, changed, 0, 1_000_000);
        byte[] inserted = random(8, 1000);
        System.arraycopy(inserted, 0, changed, 1_000_000, 1000);
        System.arraycopy(base, 1_000_000, changed, 1_001_000, base.length - 1_000_000);
        for (int i = 3_000_000; i < 3_000_200; i++) {
            changed[i] ^= 0x01;
        }
        byte[] trimmed = Arrays.copyOf(changed, changed.length - 300_000);
        Path oldFile = work.resolve("old.vpak");
        Path newFile = work.resolve("new.vpak");
        Files.write(oldFile, base);
        Files.write(newFile, trimmed);

        Path patch = work.resolve("p.vpatch");
        VpakDeltaPatcher.PatchStats stats = VpakDeltaPatcher.createPatch(oldFile, newFile, patch,
                FastCdcChunker.forArchives());
        assertTrue(stats.patchSize() < 40_000, "Einfügung/Bitkipper/Kürzung bleiben klein: " + stats);
        assertTrue(stats.bsdiffOps() >= 1, stats.toString());

        Path target = work.resolve("target.vpak");
        VpakDeltaPatcher.applyPatch(oldFile, patch, target);
        assertArrayEquals(trimmed, Files.readAllBytes(target));

        // Falsches Quellarchiv: Ausnahme, Ziel bleibt unverändert, keine Temp-Reste.
        Files.write(target, new byte[]{1, 2, 3});
        assertThrows(IOException.class, () -> VpakDeltaPatcher.applyPatch(newFile, patch, target));
        assertArrayEquals(new byte[]{1, 2, 3}, Files.readAllBytes(target));

        // Beschädigter Patch (Ziel-Hash): Verifikation schlägt fehl, Ziel unverändert.
        byte[] corrupt = Files.readAllBytes(patch);
        corrupt[8 + 8 + 32 + 8 + 5] ^= 0x40;
        Path badPatch = work.resolve("bad.vpatch");
        Files.write(badPatch, corrupt);
        assertThrows(IOException.class, () -> VpakDeltaPatcher.applyPatch(oldFile, badPatch, target));
        assertArrayEquals(new byte[]{1, 2, 3}, Files.readAllBytes(target));
        try (var files = Files.list(work)) {
            assertTrue(files.noneMatch(p -> p.toString().endsWith(".part")), "keine Temp-Reste");
        }

        // In-place-Update: Quelle == Ziel.
        Path inPlace = work.resolve("inplace.vpak");
        Files.write(inPlace, base);
        VpakDeltaPatcher.applyPatch(inPlace, patch, inPlace);
        assertArrayEquals(trimmed, Files.readAllBytes(inPlace));
    }

    @Test
    void bsdiffRoundTripsAndFastCdcIsShiftResistant() throws IOException {
        Random random = new Random(2827);
        for (int round = 0; round < 20; round++) {
            byte[] old = random(round, random.nextInt(50_000));
            byte[] fresh = old.clone();
            for (int e = 0; e < 5 && fresh.length > 0; e++) {
                fresh[random.nextInt(fresh.length)] = (byte) random.nextInt();
            }
            if (round % 3 == 0) {
                fresh = Arrays.copyOf(fresh, fresh.length + random.nextInt(500));
            }
            byte[] delta = BsDiff.diff(old, fresh);
            assertArrayEquals(fresh, BsDiff.patch(old, delta), "Runde " + round);
        }
        byte[] text = "Schneewittchen und die sieben Zwerge. ".repeat(3000).getBytes();
        int[] sa = BsDiff.suffixArray(text);
        for (int i = 2; i < sa.length; i++) {
            assertTrue(Arrays.compareUnsigned(text, sa[i - 1], text.length, text, sa[i], text.length) < 0);
        }
        assertArrayEquals(text, BsDiff.patch(new byte[0], BsDiff.diff(new byte[0], text)));
        assertThrows(IOException.class, () -> BsDiff.patch(text, new byte[10]));

        FastCdcChunker chunker = new FastCdcChunker(2048, 8192, 32768);
        byte[] data = random(99, 4 << 20);
        byte[] shifted = new byte[data.length + 37];
        System.arraycopy(data, 0, shifted, 0, 100_000);
        System.arraycopy(data, 100_000, shifted, 100_037, data.length - 100_000);
        Set<Long> before = chunkKeys(chunker, data);
        List<Long> after = new ArrayList<>(chunkKeys(chunker, shifted));
        long shared = after.stream().filter(before::contains).count();
        assertTrue(shared >= after.size() - 3,
                "nur Chunks um die Einfügung ändern sich: " + shared + "/" + after.size());
        double avg = (double) data.length / before.size();
        assertTrue(avg > 4096 && avg < 20_000, "Durchschnittsgröße " + avg);
    }

    private static Set<Long> chunkKeys(FastCdcChunker chunker, byte[] data) throws IOException {
        Set<Long> keys = new HashSet<>();
        chunker.chunk(Channels.newChannel(new java.io.ByteArrayInputStream(data)), (offset, buf, off, len) -> {
            assertTrue(len <= chunker.maxSize());
            keys.add(de.swfdtf.core.Xxh3.hash64(buf, off, len, 0L));
        });
        return keys;
    }
}
