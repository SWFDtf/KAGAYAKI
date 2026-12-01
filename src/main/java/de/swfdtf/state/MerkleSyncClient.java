package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Inkrementelles Merkle-Sync-Protokoll für Save-Archive in Chunks von höchstens 64 KiB ({@code #2238}).
 *
 * <p>Ein Save wird inhaltsdefiniert (Gear-Rolling-Hash, 16–64 KiB) in Chunks zerlegt; jeder Chunk ist per
 * {@code BLAKE3} adressiert, die Merkle-Wurzel ist der Hash über alle Chunk-Hashes. Ein Upload läuft in vier
 * Schritten: (1) Wurzelvergleich – identisch ⇒ nichts zu tun; (2) Aushandeln der fehlenden Chunk-Hashes;
 * (3) Übertragung nur der fehlenden Chunks, wobei ein geänderter Chunk als Binär-Delta (Copy/Literal-Ops auf
 * 32-Byte-Blockbasis) gegen einen Vorgänger-Chunk gesendet wird, den die Cloud nachweislich besitzt (Wurzel
 * entspricht dem letzten eigenen Sync); (4) Commit des neuen Manifests. Die Cloud rekonstruiert jeden Delta-Chunk
 * und prüft seinen Hash. Inhaltsdefinierte Schnitte sorgen dafür, dass Einfügungen nur benachbarte Chunks
 * verändern.</p>
 */
public final class MerkleSyncClient {

    /** Minimale Chunkgröße. */
    public static final int MIN_CHUNK = 16 * 1024;
    /** Maximale Chunkgröße (Transfer-Einheit). */
    public static final int MAX_CHUNK = 64 * 1024;
    /** Blockgröße der Delta-Kodierung. */
    public static final int DELTA_BLOCK = 32;

    private static final long CUT_MASK = 0x7FFFL << 48;
    private static final long[] GEAR = gearTable();
    private static final int ROLL_PRIME = 0x01000193;
    private static final int ROLL_POW = rollPow();

    /**
     * Referenz auf einen Chunk im Save.
     *
     * @param hash   Inhaltsadresse
     * @param offset Startposition
     * @param length Länge in Byte
     */
    public record ChunkRef(ContentHash hash, long offset, int length) {
    }

    /**
     * Chunk-Manifest eines Saves.
     *
     * @param saveName   Save-Name
     * @param root       Merkle-Wurzel
     * @param chunks     Chunks in Reihenfolge
     * @param totalBytes Gesamtgröße
     */
    public record Manifest(String saveName, ContentHash root, List<ChunkRef> chunks, long totalBytes) {

        /**
         * Kopiert die Chunk-Liste.
         *
         * @param saveName   Save-Name
         * @param root       Wurzel
         * @param chunks     Chunks
         * @param totalBytes Größe
         */
        public Manifest {
            chunks = List.copyOf(chunks);
        }
    }

    /**
     * Statistik eines Uploads.
     *
     * @param totalChunks    Chunks des Saves
     * @param uploadedChunks übertragene Chunks
     * @param deltaChunks    davon als Delta übertragen
     * @param payloadBytes   hochgeladene Nutzdaten (Chunk- und Delta-Bytes)
     * @param protocolBytes  Protokoll-Overhead (Hash-Aushandlung, Manifest) in beide Richtungen
     * @param root           neue Merkle-Wurzel
     */
    public record UploadReport(int totalChunks, int uploadedChunks, int deltaChunks, long payloadBytes,
                               long protocolBytes, ContentHash root) {
    }

    /** Cloud-Gegenstelle des Protokolls. */
    public interface CloudEndpoint {

        /**
         * Aktuelle Wurzel eines Saves.
         *
         * @param saveName Save-Name
         * @return Wurzel, falls vorhanden
         */
        Optional<ContentHash> root(String saveName);

        /**
         * Aushandlung: welche der Hashes fehlen in der Cloud.
         *
         * @param hashes angebotene Chunk-Hashes
         * @return fehlende Hashes
         */
        Set<ContentHash> missing(List<ContentHash> hashes);

        /**
         * Speichert einen vollständigen Chunk.
         *
         * @param hash Inhaltsadresse
         * @param data Chunk-Bytes
         */
        void putChunk(ContentHash hash, byte[] data);

        /**
         * Speichert einen Chunk als Delta gegen einen vorhandenen Basis-Chunk.
         *
         * @param hash  Inhaltsadresse des Ziel-Chunks
         * @param base  vorhandener Basis-Chunk
         * @param delta Delta-Bytes ({@link #encodeDelta})
         */
        void putDelta(ContentHash hash, ContentHash base, byte[] delta);

        /**
         * Übernimmt ein Manifest, dessen Chunks vollständig vorliegen.
         *
         * @param manifest Manifest
         */
        void commit(Manifest manifest);
    }

    /** In-Memory-Cloud (Referenz-Server und Testgegenstelle). Alle Methoden sind {@code synchronized}. */
    public static final class InMemoryCloud implements CloudEndpoint {

        private final Map<ContentHash, byte[]> chunks = new HashMap<>();
        private final Map<String, Manifest> manifests = new HashMap<>();
        private long receivedPayloadBytes;

        /** Erzeugt eine leere Cloud. */
        public InMemoryCloud() {
        }

        @Override
        public synchronized Optional<ContentHash> root(String saveName) {
            Manifest m = manifests.get(saveName);
            return m == null ? Optional.empty() : Optional.of(m.root());
        }

        @Override
        public synchronized Set<ContentHash> missing(List<ContentHash> hashes) {
            Set<ContentHash> out = new LinkedHashSet<>();
            for (ContentHash h : hashes) {
                if (!chunks.containsKey(h)) {
                    out.add(h);
                }
            }
            return out;
        }

        @Override
        public synchronized void putChunk(ContentHash hash, byte[] data) {
            receivedPayloadBytes += data.length;
            store(hash, data.clone());
        }

        @Override
        public synchronized void putDelta(ContentHash hash, ContentHash base, byte[] delta) {
            receivedPayloadBytes += delta.length;
            byte[] baseData = chunks.get(base);
            if (baseData == null) {
                throw new IllegalStateException("Basis-Chunk fehlt: " + base);
            }
            store(hash, applyDelta(baseData, delta));
        }

        @Override
        public synchronized void commit(Manifest manifest) {
            for (ChunkRef ref : manifest.chunks()) {
                if (!chunks.containsKey(ref.hash())) {
                    throw new IllegalStateException("Chunk fehlt beim Commit: " + ref.hash());
                }
            }
            manifests.put(manifest.saveName(), manifest);
        }

        /**
         * Setzt einen Save aus den gespeicherten Chunks zusammen.
         *
         * @param saveName Save-Name
         * @return Save-Bytes
         */
        public synchronized byte[] download(String saveName) {
            Manifest m = manifests.get(saveName);
            if (m == null) {
                throw new IllegalArgumentException("Unbekannter Save: " + saveName);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream((int) m.totalBytes());
            for (ChunkRef ref : m.chunks()) {
                out.writeBytes(chunks.get(ref.hash()));
            }
            return out.toByteArray();
        }

        /**
         * Summe aller empfangenen Nutzdaten.
         *
         * @return Bytes
         */
        public synchronized long receivedPayloadBytes() {
            return receivedPayloadBytes;
        }

        private void store(ContentHash hash, byte[] data) {
            if (!ContentHash.of(data).equals(hash)) {
                throw new IllegalStateException("Chunk-Hash stimmt nicht: " + hash);
            }
            chunks.putIfAbsent(hash, data);
        }
    }

    private final CloudEndpoint cloud;
    private final Map<String, Manifest> lastSynced = new HashMap<>();
    private final Map<ContentHash, byte[]> localChunks = new HashMap<>();

    /**
     * Erzeugt einen Client.
     *
     * @param cloud Gegenstelle
     */
    public MerkleSyncClient(CloudEndpoint cloud) {
        this.cloud = Objects.requireNonNull(cloud, "cloud");
    }

    /**
     * Zerlegt Daten inhaltsdefiniert in Chunks von {@link #MIN_CHUNK} bis {@link #MAX_CHUNK} Byte.
     *
     * @param saveName Save-Name
     * @param data     Save-Bytes
     * @return Manifest
     */
    public static Manifest manifest(String saveName, byte[] data) {
        List<ChunkRef> refs = new ArrayList<>();
        ByteArrayOutputStream rootInput = new ByteArrayOutputStream();
        int start = 0;
        while (start < data.length) {
            int end = cut(data, start);
            ContentHash h = ContentHash.of(Arrays.copyOfRange(data, start, end));
            refs.add(new ChunkRef(h, start, end - start));
            rootInput.writeBytes(h.toBytes());
            start = end;
        }
        return new Manifest(saveName, ContentHash.of(rootInput.toByteArray()), refs, data.length);
    }

    /**
     * Lädt einen Save inkrementell hoch.
     *
     * @param saveName Save-Name
     * @param save     vollständige Save-Bytes
     * @return Upload-Statistik
     */
    public synchronized UploadReport upload(String saveName, byte[] save) {
        Manifest manifest = manifest(saveName, save);
        long protocol = saveName.getBytes(StandardCharsets.UTF_8).length + 32L;
        Optional<ContentHash> remoteRoot = cloud.root(saveName);
        if (remoteRoot.isPresent() && remoteRoot.get().equals(manifest.root())) {
            remember(manifest, save);
            return new UploadReport(manifest.chunks().size(), 0, 0, 0, protocol, manifest.root());
        }
        List<ContentHash> offered = new ArrayList<>(new LinkedHashSet<>(hashes(manifest)));
        protocol += 32L * offered.size();
        Set<ContentHash> missing = cloud.missing(offered);
        protocol += 32L * missing.size();
        Manifest previous = lastSynced.get(saveName);
        boolean basesOnCloud = previous != null && remoteRoot.isPresent() && remoteRoot.get().equals(previous.root());
        long payload = 0;
        int uploaded = 0;
        int deltas = 0;
        Set<ContentHash> sent = new HashSet<>();
        for (ChunkRef ref : manifest.chunks()) {
            if (!missing.contains(ref.hash()) || !sent.add(ref.hash())) {
                continue;
            }
            byte[] chunk = Arrays.copyOfRange(save, (int) ref.offset(), (int) ref.offset() + ref.length());
            byte[] bestDelta = null;
            ContentHash bestBase = null;
            if (basesOnCloud) {
                for (ChunkRef old : previous.chunks()) {
                    boolean overlaps = old.offset() < ref.offset() + ref.length()
                            && ref.offset() < old.offset() + old.length();
                    byte[] baseData = localChunks.get(old.hash());
                    if (overlaps && baseData != null) {
                        byte[] delta = encodeDelta(baseData, chunk);
                        if (bestDelta == null || delta.length < bestDelta.length) {
                            bestDelta = delta;
                            bestBase = old.hash();
                        }
                    }
                }
            }
            uploaded++;
            if (bestDelta != null && bestDelta.length < chunk.length) {
                cloud.putDelta(ref.hash(), bestBase, bestDelta);
                payload += bestDelta.length;
                protocol += 64;
                deltas++;
            } else {
                cloud.putChunk(ref.hash(), chunk);
                payload += chunk.length;
                protocol += 32;
            }
        }
        cloud.commit(manifest);
        protocol += 32L + 44L * manifest.chunks().size();
        remember(manifest, save);
        return new UploadReport(manifest.chunks().size(), uploaded, deltas, payload, protocol, manifest.root());
    }

    /**
     * Kodiert {@code target} als Copy/Literal-Delta gegen {@code base}.
     *
     * @param base   Basis-Bytes
     * @param target Ziel-Bytes
     * @return Delta
     */
    public static byte[] encodeDelta(byte[] base, byte[] target) {
        Map<Integer, Integer> index = new HashMap<>();
        for (int off = 0; off + DELTA_BLOCK <= base.length; off += DELTA_BLOCK) {
            index.putIfAbsent(rollHash(base, off), off);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeVarint(out, target.length);
        int literalStart = 0;
        int i = 0;
        int h = target.length >= DELTA_BLOCK ? rollHash(target, 0) : 0;
        while (i + DELTA_BLOCK <= target.length) {
            Integer candidate = index.get(h);
            if (candidate != null && Arrays.equals(base, candidate, candidate + DELTA_BLOCK,
                    target, i, i + DELTA_BLOCK)) {
                int off = candidate;
                int start = i;
                while (start > literalStart && off > 0 && base[off - 1] == target[start - 1]) {
                    off--;
                    start--;
                }
                int end = i + DELTA_BLOCK;
                int baseEnd = candidate + DELTA_BLOCK;
                while (end < target.length && baseEnd < base.length && base[baseEnd] == target[end]) {
                    end++;
                    baseEnd++;
                }
                writeLiteral(out, target, literalStart, start);
                writeVarint(out, ((long) (end - start) << 1) | 1);
                writeVarint(out, off);
                i = end;
                literalStart = end;
                if (i + DELTA_BLOCK <= target.length) {
                    h = rollHash(target, i);
                }
                continue;
            }
            if (i + DELTA_BLOCK < target.length) {
                h = (h - (target[i] & 0xFF) * ROLL_POW) * ROLL_PRIME + (target[i + DELTA_BLOCK] & 0xFF);
            }
            i++;
        }
        writeLiteral(out, target, literalStart, target.length);
        return out.toByteArray();
    }

    /**
     * Wendet ein Delta auf eine Basis an.
     *
     * @param base  Basis-Bytes
     * @param delta Delta aus {@link #encodeDelta}
     * @return rekonstruierte Ziel-Bytes
     */
    public static byte[] applyDelta(byte[] base, byte[] delta) {
        int[] cursor = {0};
        int length = (int) readVarint(delta, cursor);
        byte[] out = new byte[length];
        int pos = 0;
        while (cursor[0] < delta.length) {
            long op = readVarint(delta, cursor);
            int len = (int) (op >>> 1);
            if ((op & 1) == 0) {
                System.arraycopy(delta, cursor[0], out, pos, len);
                cursor[0] += len;
            } else {
                int off = (int) readVarint(delta, cursor);
                System.arraycopy(base, off, out, pos, len);
            }
            pos += len;
        }
        if (pos != length) {
            throw new IllegalStateException("Delta-Länge inkonsistent: " + pos + " != " + length);
        }
        return out;
    }

    private void remember(Manifest manifest, byte[] save) {
        lastSynced.put(manifest.saveName(), manifest);
        for (ChunkRef ref : manifest.chunks()) {
            localChunks.computeIfAbsent(ref.hash(),
                    k -> Arrays.copyOfRange(save, (int) ref.offset(), (int) ref.offset() + ref.length()));
        }
        Set<ContentHash> live = new HashSet<>();
        for (Manifest m : lastSynced.values()) {
            live.addAll(hashes(m));
        }
        localChunks.keySet().retainAll(live);
    }

    private static List<ContentHash> hashes(Manifest manifest) {
        List<ContentHash> out = new ArrayList<>(manifest.chunks().size());
        for (ChunkRef ref : manifest.chunks()) {
            out.add(ref.hash());
        }
        return out;
    }

    private static int cut(byte[] data, int start) {
        int remaining = data.length - start;
        if (remaining <= MIN_CHUNK) {
            return data.length;
        }
        int limit = Math.min(start + MAX_CHUNK, data.length);
        long h = 0;
        for (int i = start + MIN_CHUNK; i < limit; i++) {
            h = (h << 1) + GEAR[data[i] & 0xFF];
            if ((h & CUT_MASK) == 0) {
                return i + 1;
            }
        }
        return limit;
    }

    private static int rollHash(byte[] data, int off) {
        int h = 0;
        for (int k = 0; k < DELTA_BLOCK; k++) {
            h = h * ROLL_PRIME + (data[off + k] & 0xFF);
        }
        return h;
    }

    private static int rollPow() {
        int p = 1;
        for (int k = 0; k < DELTA_BLOCK - 1; k++) {
            p *= ROLL_PRIME;
        }
        return p;
    }

    private static long[] gearTable() {
        long[] table = new long[256];
        long state = 0x4B41474159414B49L;
        for (int i = 0; i < table.length; i++) {
            state += 0x9E3779B97F4A7C15L;
            long z = state;
            z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
            z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
            table[i] = z ^ (z >>> 31);
        }
        return table;
    }

    private static void writeLiteral(ByteArrayOutputStream out, byte[] data, int from, int to) {
        if (to > from) {
            writeVarint(out, (long) (to - from) << 1);
            out.write(data, from, to - from);
        }
    }

    private static void writeVarint(ByteArrayOutputStream out, long value) {
        long v = value;
        while ((v & ~0x7FL) != 0) {
            out.write((int) ((v & 0x7F) | 0x80));
            v >>>= 7;
        }
        out.write((int) v);
    }

    private static long readVarint(byte[] data, int[] cursor) {
        long result = 0;
        int shift = 0;
        while (true) {
            int b = data[cursor[0]++] & 0xFF;
            result |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return result;
            }
            shift += 7;
        }
    }
}
