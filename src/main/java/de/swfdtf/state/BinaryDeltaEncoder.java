package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.zip.CRC32C;

/**
 * Binäre Deltas zwischen aufeinanderfolgenden {@link KStateV2Codec}-Keyframes ({@code #2228}).
 *
 * <p><b>Segment-Ebene</b> ({@link #encode(byte[], byte[])}): Der Ziel-Keyframe wird als Folge von
 * {@code COPY}-Operationen (Bytebereich aus dem Basis-Keyframe, per 8-Byte-Hash-Kette gefunden und in beide
 * Richtungen verlängert) und {@code INSERT}-Operationen (neue Bytes) beschrieben. <b>Knoten-Ebene</b>
 * ({@link #encodeNodes(Map, Map)}): nur geänderte/neue Einträge als {@code KST2}-Teilabbild plus Liste
 * entfernter Schlüssel. Beide Patch-Formate werden abschließend als Zstd-Frame ({@link ZstdBlockCodec})
 * komprimiert und tragen Ziel-Länge bzw. CRC32C zur Prüfung der verlustfreien Rekonstruktion.</p>
 *
 * <p>Patch-Format Segment-Ebene (vor Zstd): {@code "KD"}, LEB128 Ziel-Länge, u32 CRC32C des Ziels, dann
 * Operationen {@code LEB128((len << 1) | typ)} mit {@code typ 0 = INSERT} (gefolgt von {@code len} Bytes) und
 * {@code typ 1 = COPY} (gefolgt von ZigZag-LEB128 der Quellposition relativ zum Ende der vorherigen Kopie).
 * Instanzen sind zustandslos und threadsicher.</p>
 */
public final class BinaryDeltaEncoder {

    private static final int MIN_COPY = 8;
    private static final int HASH_LOG = 14;
    private static final int MAX_CHAIN = 16;
    private static final byte[] SEGMENT_MAGIC = {'K', 'D'};
    private static final byte[] NODE_MAGIC = {'K', 'N'};

    /** Erzeugt einen Encoder. */
    public BinaryDeltaEncoder() {
    }

    /**
     * Berechnet das Segment-Delta zwischen zwei Keyframes.
     *
     * @param base   vorheriger Keyframe
     * @param target nachfolgender Keyframe
     * @return Zstd-komprimiertes Delta
     */
    public byte[] encode(byte[] base, byte[] target) {
        Sink patch = new Sink(64 + target.length / 8);
        patch.put(SEGMENT_MAGIC, 0, 2);
        patch.leb(target.length);
        patch.int32(crc(target));
        int[] head = new int[1 << HASH_LOG];
        Arrays.fill(head, -1);
        int[] chain = new int[Math.max(1, base.length)];
        for (int i = 0; i + MIN_COPY <= base.length; i++) {
            int h = hash(base, i);
            chain[i] = head[h];
            head[h] = i;
        }
        int t = 0;
        int pending = 0;
        int lastCopyEnd = 0;
        while (t + MIN_COPY <= target.length) {
            int bestLen = 0;
            int bestSrc = 0;
            int candidate = head[hash(target, t)];
            for (int depth = 0; candidate >= 0 && depth < MAX_CHAIN; depth++) {
                int l = 0;
                while (t + l < target.length && candidate + l < base.length && base[candidate + l] == target[t + l]) {
                    l++;
                }
                if (l > bestLen) {
                    bestLen = l;
                    bestSrc = candidate;
                }
                candidate = chain[candidate];
            }
            if (bestLen < MIN_COPY) {
                t++;
                continue;
            }
            while (t > pending && bestSrc > 0 && base[bestSrc - 1] == target[t - 1]) {
                t--;
                bestSrc--;
                bestLen++;
            }
            if (t > pending) {
                patch.leb((long) (t - pending) << 1);
                patch.put(target, pending, t - pending);
            }
            patch.leb(((long) bestLen << 1) | 1);
            int rel = bestSrc - lastCopyEnd;
            patch.leb(((long) rel << 1) ^ (rel >> 31));
            lastCopyEnd = bestSrc + bestLen;
            t += bestLen;
            pending = t;
        }
        if (target.length > pending) {
            patch.leb((long) (target.length - pending) << 1);
            patch.put(target, pending, target.length - pending);
        }
        return ZstdBlockCodec.compress(patch.toArray());
    }

    /**
     * Rekonstruiert den Ziel-Keyframe aus Basis und Segment-Delta.
     *
     * @param base  vorheriger Keyframe
     * @param delta Delta aus {@link #encode(byte[], byte[])}
     * @return rekonstruierter Keyframe
     * @throws IllegalArgumentException bei beschädigtem Delta oder falscher Basis
     */
    public byte[] apply(byte[] base, byte[] delta) {
        Source in = new Source(ZstdBlockCodec.decompress(delta));
        in.expectMagic(SEGMENT_MAGIC);
        int length = (int) in.leb();
        int expectedCrc = in.int32();
        byte[] out = new byte[length];
        int o = 0;
        int lastCopyEnd = 0;
        while (in.remaining() > 0) {
            long op = in.leb();
            int len = (int) (op >>> 1);
            check(len >= 0 && o + len <= length, "Delta überschreitet Ziel-Länge");
            if ((op & 1) == 0) {
                in.read(out, o, len);
            } else {
                long zig = in.leb();
                int src = lastCopyEnd + (int) ((zig >>> 1) ^ -(zig & 1));
                check(src >= 0 && src + len <= base.length, "COPY außerhalb des Basis-Keyframes");
                System.arraycopy(base, src, out, o, len);
                lastCopyEnd = src + len;
            }
            o += len;
        }
        check(o == length, "Delta unvollständig");
        check(crc(out) == expectedCrc, "CRC32C des rekonstruierten Keyframes passt nicht");
        return out;
    }

    /**
     * Berechnet das Knoten-Delta (geänderte/neue Einträge und entfernte Schlüssel) zwischen zwei Zuständen.
     *
     * @param base   vorheriger Zustand
     * @param target nachfolgender Zustand
     * @return Zstd-komprimiertes Knoten-Delta
     */
    public byte[] encodeNodes(Map<String, ?> base, Map<String, ?> target) {
        Map<String, Object> changed = new TreeMap<>();
        for (Map.Entry<String, ?> e : target.entrySet()) {
            if (!base.containsKey(e.getKey()) || !Objects.deepEquals(base.get(e.getKey()), e.getValue())) {
                changed.put(e.getKey(), e.getValue());
            }
        }
        Sink patch = new Sink(256);
        patch.put(NODE_MAGIC, 0, 2);
        String[] removed = base.keySet().stream().filter(k -> !target.containsKey(k)).sorted()
                .toArray(String[]::new);
        patch.leb(removed.length);
        for (String key : removed) {
            byte[] utf8 = key.getBytes(StandardCharsets.UTF_8);
            patch.leb(utf8.length);
            patch.put(utf8, 0, utf8.length);
        }
        byte[] subset = new KStateV2Codec().encode(changed);
        patch.put(subset, 0, subset.length);
        return ZstdBlockCodec.compress(patch.toArray());
    }

    /**
     * Wendet ein Knoten-Delta auf einen Zustand an.
     *
     * @param base  vorheriger Zustand
     * @param delta Delta aus {@link #encodeNodes(Map, Map)}
     * @return neuer Zustand (sortiert)
     * @throws IllegalArgumentException bei beschädigtem Delta
     */
    public Map<String, Object> applyNodes(Map<String, ?> base, byte[] delta) {
        Source in = new Source(ZstdBlockCodec.decompress(delta));
        in.expectMagic(NODE_MAGIC);
        Map<String, Object> out = new TreeMap<>(base);
        long removed = in.leb();
        for (long i = 0; i < removed; i++) {
            byte[] utf8 = new byte[(int) in.leb()];
            in.read(utf8, 0, utf8.length);
            out.remove(new String(utf8, StandardCharsets.UTF_8));
        }
        byte[] subset = new byte[in.remaining()];
        in.read(subset, 0, subset.length);
        out.putAll(new LinkedHashMap<>(new KStateV2Codec().decode(subset).values()));
        return out;
    }

    private static int hash(byte[] data, int p) {
        long v = 0;
        for (int i = 0; i < MIN_COPY; i++) {
            v = (v << 8) | (data[p + i] & 0xFF);
        }
        return (int) ((v * 0x9E3779B97F4A7C15L) >>> (64 - HASH_LOG));
    }

    private static int crc(byte[] data) {
        CRC32C crc = new CRC32C();
        crc.update(data, 0, data.length);
        return (int) crc.getValue();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    /** Wachsender Schreibpuffer. */
    private static final class Sink {
        private byte[] data;
        private int length;

        Sink(int capacity) {
            data = new byte[Math.max(16, capacity)];
        }

        void put(byte[] src, int off, int len) {
            if (length + len > data.length) {
                data = Arrays.copyOf(data, Math.max(data.length * 2, length + len));
            }
            System.arraycopy(src, off, data, length, len);
            length += len;
        }

        void leb(long value) {
            byte[] tmp = KStateV2Codec.leb128(value);
            put(tmp, 0, tmp.length);
        }

        void int32(int v) {
            put(new byte[] {(byte) v, (byte) (v >>> 8), (byte) (v >>> 16), (byte) (v >>> 24)}, 0, 4);
        }

        byte[] toArray() {
            return Arrays.copyOf(data, length);
        }
    }

    /** Lesecursor über einen dekomprimierten Patch. */
    private static final class Source {
        private final byte[] data;
        private int pos;

        Source(byte[] data) {
            this.data = data;
        }

        int remaining() {
            return data.length - pos;
        }

        void expectMagic(byte[] magic) {
            check(remaining() >= magic.length && data[pos] == magic[0] && data[pos + 1] == magic[1],
                    "Unbekanntes Delta-Format");
            pos += magic.length;
        }

        long leb() {
            long value = 0;
            int shift = 0;
            while (true) {
                check(pos < data.length && shift < 64, "LEB128 abgeschnitten");
                int b = data[pos++] & 0xFF;
                value |= (long) (b & 0x7F) << shift;
                if ((b & 0x80) == 0) {
                    return value;
                }
                shift += 7;
            }
        }

        int int32() {
            check(remaining() >= 4, "Delta-Kopf abgeschnitten");
            int v = (data[pos] & 0xFF) | (data[pos + 1] & 0xFF) << 8 | (data[pos + 2] & 0xFF) << 16
                    | (data[pos + 3] & 0xFF) << 24;
            pos += 4;
            return v;
        }

        void read(byte[] dst, int off, int len) {
            check(len >= 0 && remaining() >= len, "Delta abgeschnitten");
            System.arraycopy(data, pos, dst, off, len);
            pos += len;
        }
    }
}
