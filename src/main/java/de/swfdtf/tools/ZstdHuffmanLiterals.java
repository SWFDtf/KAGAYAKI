package de.swfdtf.tools;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Huffman-Kodierung der Literal-Abschnitte von Zstd-Frames nach RFC 8878 §4.2 ({@code #2828}).
 *
 * <p>{@link #pack} nimmt einen Frame des {@code ZstdBlockCodec} (rohe Literale) und kodiert nur die Literale neu;
 * die Sequenzen bleiben unverändert. Das Ergebnis liest jedes Zstd-Werkzeug. {@link #unpack} macht daraus wieder
 * rohe Literale. Unterstützt werden genau die hier erzeugten Frames (Single-Segment, ohne Prüfsumme, Gewichte
 * FSE-kodiert), keine fremden.</p>
 */
final class ZstdHuffmanLiterals {

    private static final int MAX_BITS = 11;
    private static final int WEIGHT_LOG = 6;
    private static final int BLOCK_RAW = 0;
    private static final int BLOCK_RLE = 1;
    private static final int BLOCK_COMPRESSED = 2;
    private static final int MAX_BLOCK = 128 * 1024;

    private ZstdHuffmanLiterals() {
    }

    static byte[] pack(byte[] frame) {
        return transform(frame, true);
    }

    static byte[] unpack(byte[] frame) {
        return transform(frame, false);
    }

    private static byte[] transform(byte[] frame, boolean pack) {
        int fcsFlag = (frame[4] & 0xFF) >>> 6;
        int pos = 5 + (fcsFlag == 0 ? 1 : 1 << fcsFlag);
        ByteArrayOutputStream out = new ByteArrayOutputStream(frame.length);
        out.write(frame, 0, pos);
        boolean last = false;
        while (!last) {
            int header = le(frame, pos, 3);
            pos += 3;
            last = (header & 1) != 0;
            int type = header >>> 1 & 3;
            int size = header >>> 3;
            int stored = type == BLOCK_RLE ? 1 : size;
            byte[] block = Arrays.copyOfRange(frame, pos, pos + stored);
            pos += stored;
            byte[] replaced = null;
            if (pack && type == BLOCK_RAW && size <= MAX_BLOCK) {
                byte[] literals = huffman(block);
                if (literals != null && literals.length + 1 < size) {
                    replaced = Arrays.copyOf(literals, literals.length + 1);
                }
            } else if (type == BLOCK_COMPRESSED) {
                replaced = pack ? packBlock(block) : unpackBlock(block);
            }
            if (replaced != null) {
                type = BLOCK_COMPRESSED;
                block = replaced;
                size = replaced.length;
            }
            putLe(out, (last ? 1 : 0) | type << 1 | size << 3, 3);
            out.writeBytes(block);
        }
        return out.toByteArray();
    }

    private static byte[] packBlock(byte[] block) {
        if ((block[0] & 3) != BLOCK_RAW) {
            return null;
        }
        int format = block[0] >>> 2 & 3;
        int headerSize = (format & 1) == 0 ? 1 : format == 1 ? 2 : 3;
        int count = headerSize == 1 ? (block[0] & 0xFF) >>> 3 : le(block, 0, headerSize) >>> 4;
        byte[] literals = huffman(Arrays.copyOfRange(block, headerSize, headerSize + count));
        if (literals == null || literals.length >= headerSize + count) {
            return null;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(literals);
        out.write(block, headerSize + count, block.length - headerSize - count);
        return out.toByteArray();
    }

    /** Liefert den Literal-Abschnitt (Kopf, Gewichte, Ströme) oder {@code null}, wenn er nicht kodierbar ist. */
    private static byte[] huffman(byte[] data) {
        int[] frequency = new int[256];
        for (byte b : data) {
            frequency[b & 0xFF]++;
        }
        int symbols = 0;
        int lastSymbol = 0;
        for (int s = 0; s < 256; s++) {
            if (frequency[s] > 0) {
                symbols++;
                lastSymbol = s;
            }
        }
        if (symbols < 2 || data.length < 32) {
            return null;
        }
        int[] length = codeLengths(frequency);
        int maxBits = Arrays.stream(length).max().orElse(0);
        int[] weights = new int[lastSymbol + 1];
        for (int s = 0; s <= lastSymbol; s++) {
            weights[s] = length[s] == 0 ? 0 : maxBits + 1 - length[s];
        }
        byte[] tree = encodeWeights(Arrays.copyOf(weights, lastSymbol));
        if (tree == null) {
            return null;
        }
        int[] code = new int[256];
        int next = 0;
        for (int w = 1; w <= maxBits; w++) {
            for (int s = 0; s <= lastSymbol; s++) {
                if (weights[s] == w) {
                    code[s] = next >>> (w - 1);
                    next += 1 << (w - 1);
                }
            }
        }
        ByteArrayOutputStream payload = new ByteArrayOutputStream();
        payload.writeBytes(tree);
        int format;
        if (data.length < 1024) {
            format = 0;
            payload.writeBytes(stream(data, 0, data.length, code, length));
        } else {
            format = data.length < 16384 ? 2 : 3;
            int segment = (data.length + 3) / 4;
            List<byte[]> streams = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                streams.add(stream(data, i * segment, Math.min(data.length, (i + 1) * segment), code, length));
            }
            for (int i = 0; i < 3; i++) {
                if (streams.get(i).length > 0xFFFF) {
                    return null;
                }
                putLe(payload, streams.get(i).length, 2);
            }
            streams.forEach(payload::writeBytes);
        }
        int compressed = payload.size();
        int sizeBits = format == 0 ? 10 : format == 2 ? 14 : 18;
        if (compressed >= 1 << sizeBits) {
            return null;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        long header = 2 | format << 2 | (long) data.length << 4 | (long) compressed << (4 + sizeBits);
        putLe(out, header, format == 0 ? 3 : format == 2 ? 4 : 5);
        out.writeBytes(payload.toByteArray());
        return out.toByteArray();
    }

    private static int[] codeLengths(int[] frequency) {
        int[] f = frequency.clone();
        while (true) {
            java.util.PriorityQueue<long[]> queue = new java.util.PriorityQueue<>(
                    (a, b) -> a[0] != b[0] ? Long.compare(a[0], b[0]) : Long.compare(a[1], b[1]));
            int[] parent = new int[512];
            int nodes = 256;
            for (int s = 0; s < 256; s++) {
                if (f[s] > 0) {
                    queue.add(new long[] {f[s], s});
                }
            }
            while (queue.size() > 1) {
                long[] a = queue.poll();
                long[] b = queue.poll();
                parent[(int) a[1]] = nodes;
                parent[(int) b[1]] = nodes;
                queue.add(new long[] {a[0] + b[0], nodes++});
            }
            int[] length = new int[256];
            int max = 0;
            for (int s = 0; s < 256; s++) {
                if (f[s] > 0) {
                    for (int n = s; n != nodes - 1; n = parent[n]) {
                        length[s]++;
                    }
                    max = Math.max(max, length[s]);
                }
            }
            if (max <= MAX_BITS) {
                return length;
            }
            for (int s = 0; s < 256; s++) {
                if (f[s] > 0) {
                    f[s] = f[s] >>> 1 | 1;
                }
            }
        }
    }

    private static byte[] stream(byte[] data, int from, int to, int[] code, int[] length) {
        BitSink bits = new BitSink();
        for (int i = to - 1; i >= from; i--) {
            int s = data[i] & 0xFF;
            bits.add(code[s], length[s]);
        }
        return bits.closeWithMarker();
    }

    /** Gewichte als FSE-Beschreibung mit zwei verschränkten Zuständen, inklusive Längenbyte. */
    private static byte[] encodeWeights(int[] weights) {
        int n = weights.length;
        if (n < 2) {
            return null;
        }
        int size = 1 << WEIGHT_LOG;
        int[] count = new int[MAX_BITS + 2];
        for (int w : weights) {
            count[w]++;
        }
        int[] norm = new int[count.length];
        int sum = 0;
        int largest = 0;
        for (int s = 0; s < count.length; s++) {
            if (count[s] > 0) {
                norm[s] = Math.max(1, count[s] * size / n);
                sum += norm[s];
            }
            if (norm[s] > norm[largest]) {
                largest = s;
            }
        }
        norm[largest] += size - sum;
        if (norm[largest] <= 0 || norm[largest] == size) {
            return null;
        }
        Fse fse = new Fse(norm, WEIGHT_LOG);
        BitSink description = new BitSink();
        description.add(WEIGHT_LOG - 5, 4);
        int remaining = size + 1;
        int threshold = size;
        int bitCount = WEIGHT_LOG + 1;
        int symbol = 0;
        boolean previousZero = false;
        while (remaining > 1) {
            if (previousZero) {
                int start = symbol;
                while (norm[symbol] == 0) {
                    symbol++;
                }
                while (symbol >= start + 3) {
                    start += 3;
                    description.add(3, 2);
                }
                description.add(symbol - start, 2);
            }
            int value = norm[symbol++];
            int max = 2 * threshold - 1 - remaining;
            remaining -= value;
            value++;
            if (value >= threshold) {
                value += max;
            }
            description.add(value, value < max ? bitCount - 1 : bitCount);
            previousZero = value == 1;
            while (remaining < threshold) {
                bitCount--;
                threshold >>= 1;
            }
        }
        byte[] head = description.close();

        int[] state = new int[2];
        state[(n - 1) & 1] = fse.stateFor(weights[n - 1]);
        state[(n - 2) & 1] = fse.stateFor(weights[n - 2]);
        BitSink bits = new BitSink();
        for (int i = n - 3; i >= 0; i--) {
            int target = state[i & 1];
            int previous = fse.predecessor(weights[i], target);
            bits.add(target - fse.base[previous], fse.bits[previous]);
            state[i & 1] = previous;
        }
        bits.add(state[1], WEIGHT_LOG);
        bits.add(state[0], WEIGHT_LOG);
        byte[] body = bits.closeWithMarker();
        if (head.length + body.length > 127) {
            return null;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(head.length + body.length);
        out.writeBytes(head);
        out.writeBytes(body);
        return out.toByteArray();
    }

    private static byte[] unpackBlock(byte[] block) {
        if ((block[0] & 3) != BLOCK_COMPRESSED) {
            return null;
        }
        int format = block[0] >>> 2 & 3;
        int headerSize = format < 2 ? 3 : format == 2 ? 4 : 5;
        int sizeBits = format < 2 ? 10 : format == 2 ? 14 : 18;
        long header = 0;
        for (int i = 0; i < headerSize; i++) {
            header |= (long) (block[i] & 0xFF) << (8 * i);
        }
        int count = (int) (header >>> 4) & (1 << sizeBits) - 1;
        int compressed = (int) (header >>> (4 + sizeBits)) & (1 << sizeBits) - 1;
        if (count > MAX_BLOCK) {
            throw new IllegalArgumentException("Literal-Abschnitt zu groß");
        }
        int treeSize = block[headerSize] & 0xFF;
        int[] weights = decodeWeights(block, headerSize + 1, treeSize);
        int total = 0;
        for (int w : weights) {
            total += w == 0 ? 0 : 1 << (w - 1);
        }
        int maxBits = 32 - Integer.numberOfLeadingZeros(total);
        int rest = (1 << maxBits) - total;
        if (total == 0 || maxBits > MAX_BITS || Integer.bitCount(rest) != 1) {
            throw new IllegalArgumentException("Ungültiger Huffman-Baum");
        }
        int[] all = Arrays.copyOf(weights, weights.length + 1);
        all[weights.length] = Integer.numberOfTrailingZeros(rest) + 1;
        byte[] symbolOf = new byte[1 << maxBits];
        int[] bitsOf = new int[1 << maxBits];
        int next = 0;
        for (int w = 1; w <= maxBits; w++) {
            for (int s = 0; s < all.length; s++) {
                if (all[s] == w) {
                    Arrays.fill(symbolOf, next, next + (1 << (w - 1)), (byte) s);
                    Arrays.fill(bitsOf, next, next + (1 << (w - 1)), maxBits + 1 - w);
                    next += 1 << (w - 1);
                }
            }
        }
        byte[] literals = new byte[count];
        int pos = headerSize + 1 + treeSize;
        int end = headerSize + compressed;
        if (format == 0) {
            decodeStream(block, pos, end, literals, 0, count, symbolOf, bitsOf, maxBits);
        } else {
            int segment = (count + 3) / 4;
            int start = pos + 6;
            for (int i = 0; i < 4; i++) {
                int stop = i == 3 ? end : start + le(block, pos + 2 * i, 2);
                decodeStream(block, start, stop, literals, i * segment, Math.min(count, (i + 1) * segment), symbolOf,
                        bitsOf, maxBits);
                start = stop;
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        putLe(out, 3 << 2 | count << 4, 3);
        out.writeBytes(literals);
        out.write(block, end, block.length - end);
        return out.toByteArray();
    }

    private static void decodeStream(byte[] data, int from, int to, byte[] out, int outFrom, int outTo,
                                     byte[] symbolOf, int[] bitsOf, int maxBits) {
        BackwardBits bits = new BackwardBits(data, from, to);
        for (int i = outFrom; i < outTo; i++) {
            int index = bits.peek(maxBits);
            out[i] = symbolOf[index];
            bits.skip(bitsOf[index]);
        }
        if (bits.remaining != 0) {
            throw new IllegalArgumentException("Huffman-Strom hat falsche Länge");
        }
    }

    private static int[] decodeWeights(byte[] data, int from, int length) {
        int[] cursor = {from * 8};
        int log = forward(data, cursor, 4) + 5;
        if (log > WEIGHT_LOG) {
            throw new IllegalArgumentException("Ungültige Genauigkeit der Gewichte");
        }
        int[] norm = new int[MAX_BITS + 2];
        int remaining = (1 << log) + 1;
        int threshold = 1 << log;
        int bitCount = log + 1;
        int symbol = 0;
        boolean previousZero = false;
        while (remaining > 1) {
            if (previousZero) {
                int repeat;
                do {
                    repeat = forward(data, cursor, 2);
                    symbol += repeat;
                } while (repeat == 3);
            }
            int max = 2 * threshold - 1 - remaining;
            int value = forward(data, cursor, bitCount - 1);
            if (value >= max) {
                value |= forward(data, cursor, 1) << (bitCount - 1);
                if (value >= threshold) {
                    value -= max;
                }
            }
            value--;
            if (value < 0) {
                throw new IllegalArgumentException("„Less than 1“-Gewichte werden nicht unterstützt");
            }
            norm[symbol++] = value;
            remaining -= value;
            previousZero = value == 0;
            while (remaining < threshold) {
                bitCount--;
                threshold >>= 1;
            }
        }
        Fse fse = new Fse(norm, log);
        BackwardBits bits = new BackwardBits(data, (cursor[0] + 7) / 8, from + length);
        int[] state = {bits.read(log), bits.read(log)};
        int[] weights = new int[255];
        int n = 0;
        int turn = 0;
        while (n < 254) {
            weights[n++] = fse.symbol[state[turn]];
            int need = fse.bits[state[turn]];
            if (need > bits.remaining) {
                weights[n++] = fse.symbol[state[turn ^ 1]];
                return Arrays.copyOf(weights, n);
            }
            state[turn] = fse.base[state[turn]] + bits.read(need);
            turn ^= 1;
        }
        throw new IllegalArgumentException("Zu viele Huffman-Gewichte");
    }

    private static int forward(byte[] data, int[] cursor, int count) {
        int value = 0;
        for (int i = 0; i < count; i++) {
            int p = cursor[0]++;
            value |= (data[p >>> 3] >>> (p & 7) & 1) << i;
        }
        return value;
    }

    private static int le(byte[] data, int at, int count) {
        int value = 0;
        for (int i = 0; i < count; i++) {
            value |= (data[at + i] & 0xFF) << (8 * i);
        }
        return value;
    }

    private static void putLe(ByteArrayOutputStream out, long value, int count) {
        for (int i = 0; i < count; i++) {
            out.write((int) (value >>> (8 * i)));
        }
    }

    /** FSE-Dekodiertabelle; der Encoder sucht darin rückwärts den Vorgängerzustand. */
    private static final class Fse {
        private final int[] symbol;
        private final int[] bits;
        private final int[] base;

        Fse(int[] norm, int log) {
            int size = 1 << log;
            symbol = new int[size];
            bits = new int[size];
            base = new int[size];
            int pos = 0;
            for (int s = 0; s < norm.length; s++) {
                for (int i = 0; i < norm[s]; i++) {
                    symbol[pos] = s;
                    pos = pos + (size >>> 1) + (size >>> 3) + 3 & size - 1;
                }
            }
            int[] next = norm.clone();
            for (int i = 0; i < size; i++) {
                int x = next[symbol[i]]++;
                bits[i] = log - (31 - Integer.numberOfLeadingZeros(x));
                base[i] = (x << bits[i]) - size;
            }
        }

        /** Zustand des Symbols mit den meisten Bits (für das Stromende zwingend mindestens 1). */
        int stateFor(int wanted) {
            int best = -1;
            for (int i = 0; i < symbol.length; i++) {
                if (symbol[i] == wanted && (best < 0 || bits[i] > bits[best])) {
                    best = i;
                }
            }
            return best;
        }

        int predecessor(int wanted, int target) {
            for (int i = 0; i < symbol.length; i++) {
                if (symbol[i] == wanted && target >= base[i] && target < base[i] + (1 << bits[i])) {
                    return i;
                }
            }
            throw new IllegalStateException("FSE-Tabelle unvollständig");
        }
    }

    /** Schreibt Bits LSB-zuerst. */
    private static final class BitSink {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();
        private long buffer;
        private int filled;

        void add(int value, int count) {
            buffer |= (value & (1L << count) - 1) << filled;
            filled += count;
            while (filled >= 8) {
                out.write((int) buffer);
                buffer >>>= 8;
                filled -= 8;
            }
        }

        byte[] close() {
            if (filled > 0) {
                out.write((int) buffer);
                filled = 0;
            }
            return out.toByteArray();
        }

        byte[] closeWithMarker() {
            add(1, 1);
            return close();
        }
    }

    /** Liest einen mit Endmarke abgeschlossenen Strom vom Ende her. */
    private static final class BackwardBits {
        private final byte[] data;
        private final int from;
        private int remaining;

        BackwardBits(byte[] data, int from, int to) {
            if (to <= from || data[to - 1] == 0) {
                throw new IllegalArgumentException("Bitstrom ohne Endmarke");
            }
            this.data = data;
            this.from = from;
            this.remaining = (to - from - 1) * 8 + 31 - Integer.numberOfLeadingZeros(data[to - 1] & 0xFF);
        }

        /** Die nächsten {@code count} Bits, hinter dem Stromanfang mit Nullen aufgefüllt. */
        int peek(int count) {
            int value = 0;
            for (int i = 1; i <= count; i++) {
                int p = remaining - i;
                value = value << 1 | (p < 0 ? 0 : data[from + (p >>> 3)] >>> (p & 7) & 1);
            }
            return value;
        }

        void skip(int count) {
            remaining -= count;
        }

        int read(int count) {
            int value = peek(count);
            skip(count);
            return value;
        }
    }
}
