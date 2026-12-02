package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.Future;

/**
 * BLAKE3-Inhalts-Hashing für Quellen und Artefakte über Memory-Mapping und parallele Baumverarbeitung
 * ({@code #5628}).
 *
 * <p>Die Eingabe wird in ausgerichtete Blätter aus {@code leafChunks} Chunks (Standard 1 MiB) zerlegt. Jedes Blatt ist
 * ein vollständiger Teilbaum des BLAKE3-Merkle-Baums, dessen Chaining Value unabhängig berechnet wird; die Blätter
 * werden auf einem {@link ForkJoinPool} parallel verarbeitet und anschließend linkslastig zur Wurzel verschmolzen.
 * Das Ergebnis ist bitidentisch zum sequentiellen {@link de.swfdtf.state.Blake3}. Dateien werden in Regionen von
 * 16 Blättern abschnittsweise per {@link FileChannel#map} eingeblendet (kein Limit durch die 2-GiB-Grenze eines
 * einzelnen Puffers). Die Kompressionsfunktion arbeitet allokationsfrei auf lokalen Variablen.</p>
 */
public final class ContentHasher implements AutoCloseable {

    /** Standardgröße eines parallelen Blatts in Chunks (1024 Chunks = 1 MiB). */
    public static final int DEFAULT_LEAF_CHUNKS = 1024;

    private static final int CHUNK_LEN = 1024;
    private static final int BLOCK_LEN = 64;
    private static final int CHUNK_START = 1;
    private static final int CHUNK_END = 2;
    private static final int PARENT = 4;
    private static final int ROOT = 8;
    private static final int LEAVES_PER_REGION = 16;
    private static final int IV0 = 0x6A09E667;
    private static final int IV1 = 0xBB67AE85;
    private static final int IV2 = 0x3C6EF372;
    private static final int IV3 = 0xA54FF53A;
    private static final int[] IV = {IV0, IV1, IV2, IV3, 0x510E527F, 0x9B05688C, 0x1F83D9AB, 0x5BE0CD19};

    private final int leafChunks;
    private final long leafBytes;
    private final ForkJoinPool pool;

    /** Erzeugt einen Hasher mit allen verfügbaren Prozessoren und 1-MiB-Blättern. */
    public ContentHasher() {
        this(Runtime.getRuntime().availableProcessors(), DEFAULT_LEAF_CHUNKS);
    }

    /**
     * Erzeugt einen Hasher.
     *
     * @param parallelism Anzahl Worker-Threads (mindestens 1)
     * @param leafChunks Chunks je paralleles Blatt (Zweierpotenz, mindestens 1)
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public ContentHasher(int parallelism, int leafChunks) {
        if (parallelism < 1) {
            throw new IllegalArgumentException("parallelism < 1");
        }
        if (leafChunks < 1 || Integer.bitCount(leafChunks) != 1 || leafChunks > (1 << 16)) {
            throw new IllegalArgumentException("leafChunks muss eine Zweierpotenz in [1, 65536] sein: " + leafChunks);
        }
        this.leafChunks = leafChunks;
        this.leafBytes = (long) leafChunks * CHUNK_LEN;
        this.pool = new ForkJoinPool(parallelism);
    }

    /**
     * Hasht ein Byte-Array.
     *
     * @param data Daten
     * @return BLAKE3-Hash
     */
    public ContentHash hash(byte[] data) {
        return hash(ByteBuffer.wrap(Objects.requireNonNull(data, "data")));
    }

    /**
     * Hasht den restlichen Inhalt eines Puffers (Position und Limit bleiben unverändert).
     *
     * @param buffer Daten (heap, direkt oder gemappt)
     * @return BLAKE3-Hash
     */
    public ContentHash hash(ByteBuffer buffer) {
        ByteBuffer view = buffer.slice().order(ByteOrder.LITTLE_ENDIAN);
        long length = view.remaining();
        if (length <= leafBytes) {
            return finish(serialRoot(view, 0, (int) length));
        }
        int leaves = (int) ((length + leafBytes - 1) / leafBytes);
        int[][] cvs = new int[leaves][];
        List<Future<?>> tasks = new ArrayList<>();
        for (int first = 0; first < leaves; first += LEAVES_PER_REGION) {
            int from = first;
            int to = Math.min(leaves, first + LEAVES_PER_REGION);
            tasks.add(pool.submit(() -> hashLeaves(view.duplicate().order(ByteOrder.LITTLE_ENDIAN), 0, length,
                    from, to, cvs)));
        }
        await(tasks);
        return finish(mergeRoot(cvs));
    }

    /**
     * Hasht eine Datei per Memory-Mapping.
     *
     * @param file Datei
     * @return BLAKE3-Hash
     * @throws IOException bei Lesefehlern
     */
    public ContentHash hash(Path file) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            long length = channel.size();
            if (length <= leafBytes) {
                ByteBuffer small = ByteBuffer.allocate((int) length);
                while (small.hasRemaining() && channel.read(small, small.position()) > 0) {
                    continue;
                }
                small.flip();
                return finish(serialRoot(small.order(ByteOrder.LITTLE_ENDIAN), 0, (int) length));
            }
            int leaves = (int) ((length + leafBytes - 1) / leafBytes);
            int[][] cvs = new int[leaves][];
            List<Future<?>> tasks = new ArrayList<>();
            for (int first = 0; first < leaves; first += LEAVES_PER_REGION) {
                int from = first;
                int to = Math.min(leaves, first + LEAVES_PER_REGION);
                tasks.add(pool.submit(() -> {
                    long start = from * leafBytes;
                    long end = Math.min(length, to * leafBytes);
                    ByteBuffer region = channel.map(FileChannel.MapMode.READ_ONLY, start, end - start)
                            .order(ByteOrder.LITTLE_ENDIAN);
                    hashLeaves(region, start, length, from, to, cvs);
                    return null;
                }));
            }
            await(tasks);
            return finish(mergeRoot(cvs));
        }
    }

    @Override
    public void close() {
        pool.shutdown();
    }

    private static void await(List<Future<?>> tasks) {
        try {
            for (Future<?> task : tasks) {
                task.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Hashing unterbrochen", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException("Hashing fehlgeschlagen", cause);
        }
    }

    private static ContentHash finish(int[] rootWords) {
        byte[] out = new byte[32];
        for (int i = 0; i < 8; i++) {
            int w = rootWords[i];
            out[4 * i] = (byte) w;
            out[4 * i + 1] = (byte) (w >>> 8);
            out[4 * i + 2] = (byte) (w >>> 16);
            out[4 * i + 3] = (byte) (w >>> 24);
        }
        return ContentHash.fromBytes(out);
    }

    /** Hasht die Blätter {@code from..to-1}; {@code base} ist der Dateiversatz des Puffers. */
    private Void hashLeaves(ByteBuffer buffer, long base, long total, int from, int to, int[][] cvs) {
        for (int leaf = from; leaf < to; leaf++) {
            long start = leaf * leafBytes;
            int length = (int) Math.min(leafBytes, total - start);
            cvs[leaf] = leafCv(buffer, (int) (start - base), length, (long) leaf * leafChunks);
        }
        return null;
    }

    /** Wurzel eines Eingabestroms, der in ein einziges Blatt passt (auch leer / einzelner Chunk). */
    private static int[] serialRoot(ByteBuffer buffer, int offset, int length) {
        int[] out = new int[8];
        if (length <= CHUNK_LEN) {
            chunkCv(buffer, offset, length, 0, true, out, new int[16]);
            return out;
        }
        int chunks = (length + CHUNK_LEN - 1) / CHUNK_LEN;
        int[][] cvs = chunkCvs(buffer, offset, length, 0, chunks);
        return merge(cvs, 0, chunks, true);
    }

    private static int[] leafCv(ByteBuffer buffer, int offset, int length, long firstChunk) {
        int chunks = (length + CHUNK_LEN - 1) / CHUNK_LEN;
        int[][] cvs = chunkCvs(buffer, offset, length, firstChunk, chunks);
        return merge(cvs, 0, chunks, false);
    }

    private static int[][] chunkCvs(ByteBuffer buffer, int offset, int length, long firstChunk, int chunks) {
        int[][] cvs = new int[chunks][8];
        int[] words = new int[16];
        for (int i = 0; i < chunks; i++) {
            int chunkLen = Math.min(CHUNK_LEN, length - i * CHUNK_LEN);
            chunkCv(buffer, offset + i * CHUNK_LEN, chunkLen, firstChunk + i, false, cvs[i], words);
        }
        return cvs;
    }

    private static int[] mergeRoot(int[][] cvs) {
        return merge(cvs, 0, cvs.length, true);
    }

    /** Linkslastige Verschmelzung (linker Teilbaum = größte Zweierpotenz kleiner als n). */
    private static int[] merge(int[][] cvs, int lo, int hi, boolean root) {
        int n = hi - lo;
        if (n == 1) {
            return cvs[lo];
        }
        int left = Integer.highestOneBit(n - 1);
        int[] l = merge(cvs, lo, lo + left, false);
        int[] r = merge(cvs, lo + left, hi, false);
        int[] m = new int[16];
        System.arraycopy(l, 0, m, 0, 8);
        System.arraycopy(r, 0, m, 8, 8);
        int[] out = new int[8];
        compress(IV, m, 0, BLOCK_LEN, PARENT | (root ? ROOT : 0), out);
        return out;
    }

    /** Berechnet den Chaining Value eines Chunks (bei {@code root} mit ROOT-Flag im letzten Block). */
    private static void chunkCv(ByteBuffer buf, int offset, int length, long counter, boolean root, int[] out,
            int[] words) {
        int blocks = Math.max(1, (length + BLOCK_LEN - 1) / BLOCK_LEN);
        int[] cv = IV;
        int[] next = new int[8];
        for (int b = 0; b < blocks; b++) {
            int pos = offset + b * BLOCK_LEN;
            int blockLen = Math.min(BLOCK_LEN, length - b * BLOCK_LEN);
            if (blockLen == BLOCK_LEN) {
                for (int w = 0; w < 16; w++) {
                    words[w] = buf.getInt(pos + 4 * w);
                }
            } else {
                Arrays.fill(words, 0);
                for (int i = 0; i < blockLen; i++) {
                    words[i >> 2] |= (buf.get(pos + i) & 0xFF) << ((i & 3) << 3);
                }
            }
            int flags = (b == 0 ? CHUNK_START : 0);
            if (b == blocks - 1) {
                flags |= CHUNK_END | (root ? ROOT : 0);
            }
            compress(cv, words, counter, blockLen, flags, next);
            int[] tmp = cv == IV ? new int[8] : cv;
            cv = next;
            next = tmp;
        }
        System.arraycopy(cv, 0, out, 0, 8);
    }

    private static void compress(int[] cv, int[] m, long counter, int len, int flags, int[] out) {
        int s0 = cv[0];
        int s1 = cv[1];
        int s2 = cv[2];
        int s3 = cv[3];
        int s4 = cv[4];
        int s5 = cv[5];
        int s6 = cv[6];
        int s7 = cv[7];
        int s8 = IV0;
        int s9 = IV1;
        int s10 = IV2;
        int s11 = IV3;
        int s12 = (int) counter;
        int s13 = (int) (counter >>> 32);
        int s14 = len;
        int s15 = flags;
        // Runde 0
        s0 += s4 + m[0];
        s12 = Integer.rotateRight(s12 ^ s0, 16);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 12);
        s0 += s4 + m[1];
        s12 = Integer.rotateRight(s12 ^ s0, 8);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 7);
        s1 += s5 + m[2];
        s13 = Integer.rotateRight(s13 ^ s1, 16);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 12);
        s1 += s5 + m[3];
        s13 = Integer.rotateRight(s13 ^ s1, 8);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 7);
        s2 += s6 + m[4];
        s14 = Integer.rotateRight(s14 ^ s2, 16);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 12);
        s2 += s6 + m[5];
        s14 = Integer.rotateRight(s14 ^ s2, 8);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 7);
        s3 += s7 + m[6];
        s15 = Integer.rotateRight(s15 ^ s3, 16);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 12);
        s3 += s7 + m[7];
        s15 = Integer.rotateRight(s15 ^ s3, 8);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 7);
        s0 += s5 + m[8];
        s15 = Integer.rotateRight(s15 ^ s0, 16);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 12);
        s0 += s5 + m[9];
        s15 = Integer.rotateRight(s15 ^ s0, 8);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 7);
        s1 += s6 + m[10];
        s12 = Integer.rotateRight(s12 ^ s1, 16);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 12);
        s1 += s6 + m[11];
        s12 = Integer.rotateRight(s12 ^ s1, 8);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 7);
        s2 += s7 + m[12];
        s13 = Integer.rotateRight(s13 ^ s2, 16);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 12);
        s2 += s7 + m[13];
        s13 = Integer.rotateRight(s13 ^ s2, 8);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 7);
        s3 += s4 + m[14];
        s14 = Integer.rotateRight(s14 ^ s3, 16);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 12);
        s3 += s4 + m[15];
        s14 = Integer.rotateRight(s14 ^ s3, 8);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 7);
        // Runde 1
        s0 += s4 + m[2];
        s12 = Integer.rotateRight(s12 ^ s0, 16);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 12);
        s0 += s4 + m[6];
        s12 = Integer.rotateRight(s12 ^ s0, 8);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 7);
        s1 += s5 + m[3];
        s13 = Integer.rotateRight(s13 ^ s1, 16);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 12);
        s1 += s5 + m[10];
        s13 = Integer.rotateRight(s13 ^ s1, 8);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 7);
        s2 += s6 + m[7];
        s14 = Integer.rotateRight(s14 ^ s2, 16);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 12);
        s2 += s6 + m[0];
        s14 = Integer.rotateRight(s14 ^ s2, 8);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 7);
        s3 += s7 + m[4];
        s15 = Integer.rotateRight(s15 ^ s3, 16);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 12);
        s3 += s7 + m[13];
        s15 = Integer.rotateRight(s15 ^ s3, 8);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 7);
        s0 += s5 + m[1];
        s15 = Integer.rotateRight(s15 ^ s0, 16);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 12);
        s0 += s5 + m[11];
        s15 = Integer.rotateRight(s15 ^ s0, 8);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 7);
        s1 += s6 + m[12];
        s12 = Integer.rotateRight(s12 ^ s1, 16);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 12);
        s1 += s6 + m[5];
        s12 = Integer.rotateRight(s12 ^ s1, 8);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 7);
        s2 += s7 + m[9];
        s13 = Integer.rotateRight(s13 ^ s2, 16);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 12);
        s2 += s7 + m[14];
        s13 = Integer.rotateRight(s13 ^ s2, 8);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 7);
        s3 += s4 + m[15];
        s14 = Integer.rotateRight(s14 ^ s3, 16);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 12);
        s3 += s4 + m[8];
        s14 = Integer.rotateRight(s14 ^ s3, 8);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 7);
        // Runde 2
        s0 += s4 + m[3];
        s12 = Integer.rotateRight(s12 ^ s0, 16);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 12);
        s0 += s4 + m[4];
        s12 = Integer.rotateRight(s12 ^ s0, 8);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 7);
        s1 += s5 + m[10];
        s13 = Integer.rotateRight(s13 ^ s1, 16);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 12);
        s1 += s5 + m[12];
        s13 = Integer.rotateRight(s13 ^ s1, 8);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 7);
        s2 += s6 + m[13];
        s14 = Integer.rotateRight(s14 ^ s2, 16);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 12);
        s2 += s6 + m[2];
        s14 = Integer.rotateRight(s14 ^ s2, 8);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 7);
        s3 += s7 + m[7];
        s15 = Integer.rotateRight(s15 ^ s3, 16);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 12);
        s3 += s7 + m[14];
        s15 = Integer.rotateRight(s15 ^ s3, 8);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 7);
        s0 += s5 + m[6];
        s15 = Integer.rotateRight(s15 ^ s0, 16);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 12);
        s0 += s5 + m[5];
        s15 = Integer.rotateRight(s15 ^ s0, 8);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 7);
        s1 += s6 + m[9];
        s12 = Integer.rotateRight(s12 ^ s1, 16);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 12);
        s1 += s6 + m[0];
        s12 = Integer.rotateRight(s12 ^ s1, 8);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 7);
        s2 += s7 + m[11];
        s13 = Integer.rotateRight(s13 ^ s2, 16);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 12);
        s2 += s7 + m[15];
        s13 = Integer.rotateRight(s13 ^ s2, 8);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 7);
        s3 += s4 + m[8];
        s14 = Integer.rotateRight(s14 ^ s3, 16);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 12);
        s3 += s4 + m[1];
        s14 = Integer.rotateRight(s14 ^ s3, 8);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 7);
        // Runde 3
        s0 += s4 + m[10];
        s12 = Integer.rotateRight(s12 ^ s0, 16);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 12);
        s0 += s4 + m[7];
        s12 = Integer.rotateRight(s12 ^ s0, 8);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 7);
        s1 += s5 + m[12];
        s13 = Integer.rotateRight(s13 ^ s1, 16);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 12);
        s1 += s5 + m[9];
        s13 = Integer.rotateRight(s13 ^ s1, 8);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 7);
        s2 += s6 + m[14];
        s14 = Integer.rotateRight(s14 ^ s2, 16);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 12);
        s2 += s6 + m[3];
        s14 = Integer.rotateRight(s14 ^ s2, 8);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 7);
        s3 += s7 + m[13];
        s15 = Integer.rotateRight(s15 ^ s3, 16);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 12);
        s3 += s7 + m[15];
        s15 = Integer.rotateRight(s15 ^ s3, 8);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 7);
        s0 += s5 + m[4];
        s15 = Integer.rotateRight(s15 ^ s0, 16);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 12);
        s0 += s5 + m[0];
        s15 = Integer.rotateRight(s15 ^ s0, 8);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 7);
        s1 += s6 + m[11];
        s12 = Integer.rotateRight(s12 ^ s1, 16);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 12);
        s1 += s6 + m[2];
        s12 = Integer.rotateRight(s12 ^ s1, 8);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 7);
        s2 += s7 + m[5];
        s13 = Integer.rotateRight(s13 ^ s2, 16);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 12);
        s2 += s7 + m[8];
        s13 = Integer.rotateRight(s13 ^ s2, 8);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 7);
        s3 += s4 + m[1];
        s14 = Integer.rotateRight(s14 ^ s3, 16);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 12);
        s3 += s4 + m[6];
        s14 = Integer.rotateRight(s14 ^ s3, 8);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 7);
        // Runde 4
        s0 += s4 + m[12];
        s12 = Integer.rotateRight(s12 ^ s0, 16);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 12);
        s0 += s4 + m[13];
        s12 = Integer.rotateRight(s12 ^ s0, 8);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 7);
        s1 += s5 + m[9];
        s13 = Integer.rotateRight(s13 ^ s1, 16);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 12);
        s1 += s5 + m[11];
        s13 = Integer.rotateRight(s13 ^ s1, 8);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 7);
        s2 += s6 + m[15];
        s14 = Integer.rotateRight(s14 ^ s2, 16);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 12);
        s2 += s6 + m[10];
        s14 = Integer.rotateRight(s14 ^ s2, 8);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 7);
        s3 += s7 + m[14];
        s15 = Integer.rotateRight(s15 ^ s3, 16);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 12);
        s3 += s7 + m[8];
        s15 = Integer.rotateRight(s15 ^ s3, 8);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 7);
        s0 += s5 + m[7];
        s15 = Integer.rotateRight(s15 ^ s0, 16);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 12);
        s0 += s5 + m[2];
        s15 = Integer.rotateRight(s15 ^ s0, 8);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 7);
        s1 += s6 + m[5];
        s12 = Integer.rotateRight(s12 ^ s1, 16);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 12);
        s1 += s6 + m[3];
        s12 = Integer.rotateRight(s12 ^ s1, 8);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 7);
        s2 += s7 + m[0];
        s13 = Integer.rotateRight(s13 ^ s2, 16);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 12);
        s2 += s7 + m[1];
        s13 = Integer.rotateRight(s13 ^ s2, 8);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 7);
        s3 += s4 + m[6];
        s14 = Integer.rotateRight(s14 ^ s3, 16);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 12);
        s3 += s4 + m[4];
        s14 = Integer.rotateRight(s14 ^ s3, 8);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 7);
        // Runde 5
        s0 += s4 + m[9];
        s12 = Integer.rotateRight(s12 ^ s0, 16);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 12);
        s0 += s4 + m[14];
        s12 = Integer.rotateRight(s12 ^ s0, 8);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 7);
        s1 += s5 + m[11];
        s13 = Integer.rotateRight(s13 ^ s1, 16);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 12);
        s1 += s5 + m[5];
        s13 = Integer.rotateRight(s13 ^ s1, 8);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 7);
        s2 += s6 + m[8];
        s14 = Integer.rotateRight(s14 ^ s2, 16);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 12);
        s2 += s6 + m[12];
        s14 = Integer.rotateRight(s14 ^ s2, 8);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 7);
        s3 += s7 + m[15];
        s15 = Integer.rotateRight(s15 ^ s3, 16);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 12);
        s3 += s7 + m[1];
        s15 = Integer.rotateRight(s15 ^ s3, 8);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 7);
        s0 += s5 + m[13];
        s15 = Integer.rotateRight(s15 ^ s0, 16);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 12);
        s0 += s5 + m[3];
        s15 = Integer.rotateRight(s15 ^ s0, 8);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 7);
        s1 += s6 + m[0];
        s12 = Integer.rotateRight(s12 ^ s1, 16);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 12);
        s1 += s6 + m[10];
        s12 = Integer.rotateRight(s12 ^ s1, 8);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 7);
        s2 += s7 + m[2];
        s13 = Integer.rotateRight(s13 ^ s2, 16);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 12);
        s2 += s7 + m[6];
        s13 = Integer.rotateRight(s13 ^ s2, 8);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 7);
        s3 += s4 + m[4];
        s14 = Integer.rotateRight(s14 ^ s3, 16);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 12);
        s3 += s4 + m[7];
        s14 = Integer.rotateRight(s14 ^ s3, 8);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 7);
        // Runde 6
        s0 += s4 + m[11];
        s12 = Integer.rotateRight(s12 ^ s0, 16);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 12);
        s0 += s4 + m[15];
        s12 = Integer.rotateRight(s12 ^ s0, 8);
        s8 += s12;
        s4 = Integer.rotateRight(s4 ^ s8, 7);
        s1 += s5 + m[5];
        s13 = Integer.rotateRight(s13 ^ s1, 16);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 12);
        s1 += s5 + m[0];
        s13 = Integer.rotateRight(s13 ^ s1, 8);
        s9 += s13;
        s5 = Integer.rotateRight(s5 ^ s9, 7);
        s2 += s6 + m[1];
        s14 = Integer.rotateRight(s14 ^ s2, 16);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 12);
        s2 += s6 + m[9];
        s14 = Integer.rotateRight(s14 ^ s2, 8);
        s10 += s14;
        s6 = Integer.rotateRight(s6 ^ s10, 7);
        s3 += s7 + m[8];
        s15 = Integer.rotateRight(s15 ^ s3, 16);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 12);
        s3 += s7 + m[6];
        s15 = Integer.rotateRight(s15 ^ s3, 8);
        s11 += s15;
        s7 = Integer.rotateRight(s7 ^ s11, 7);
        s0 += s5 + m[14];
        s15 = Integer.rotateRight(s15 ^ s0, 16);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 12);
        s0 += s5 + m[10];
        s15 = Integer.rotateRight(s15 ^ s0, 8);
        s10 += s15;
        s5 = Integer.rotateRight(s5 ^ s10, 7);
        s1 += s6 + m[2];
        s12 = Integer.rotateRight(s12 ^ s1, 16);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 12);
        s1 += s6 + m[12];
        s12 = Integer.rotateRight(s12 ^ s1, 8);
        s11 += s12;
        s6 = Integer.rotateRight(s6 ^ s11, 7);
        s2 += s7 + m[3];
        s13 = Integer.rotateRight(s13 ^ s2, 16);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 12);
        s2 += s7 + m[4];
        s13 = Integer.rotateRight(s13 ^ s2, 8);
        s8 += s13;
        s7 = Integer.rotateRight(s7 ^ s8, 7);
        s3 += s4 + m[7];
        s14 = Integer.rotateRight(s14 ^ s3, 16);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 12);
        s3 += s4 + m[13];
        s14 = Integer.rotateRight(s14 ^ s3, 8);
        s9 += s14;
        s4 = Integer.rotateRight(s4 ^ s9, 7);
        out[0] = s0 ^ s8;
        out[1] = s1 ^ s9;
        out[2] = s2 ^ s10;
        out[3] = s3 ^ s11;
        out[4] = s4 ^ s12;
        out[5] = s5 ^ s13;
        out[6] = s6 ^ s14;
        out[7] = s7 ^ s15;
    }
}
