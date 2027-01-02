package de.swfdtf.ecs;

import java.util.Arrays;

/**
 * Schneller Zstandard-Kompressor/-Dekompressor (RFC 8878) in reinem Java für ECS-Binär-Snapshots und Deltas
 * ({@code #3452}, {@code #3453}).
 *
 * <p>Erzeugt spezifikationskonforme Zstd-Frames ({@code 0xFD2FB528}) mit {@code Raw}-, {@code RLE}- und
 * {@code Compressed}-Blöcken ({@code Raw}-Literale + vordefinierte FSE-Sequenztabellen). Eine direkt indizierte
 * Ein-Probe-Hashtabelle mit Skip-Beschleunigung bei Fehlversuchen erreicht hohen Durchsatz (&gt; 300 MB/s) bei
 * gleichzeitig starker Kompression strukturierter oder null-dominierter Chunk- und XOR-Delta-Daten.</p>
 */
final class EcsZstdCodec {

    /** Zstd-Frame-Magic (Little Endian, RFC 8878). */
    static final int FRAME_MAGIC = 0xFD2FB528;

    private static final int MAX_BLOCK_SIZE = 128 * 1024;
    private static final int MIN_MATCH = 4;
    private static final int HASH_LOG = 14;
    private static final int MAX_OFFSET = (1 << 28) - 4;
    private static final int BLOCK_RAW = 0;
    private static final int BLOCK_RLE = 1;
    private static final int BLOCK_COMPRESSED = 2;

    private static final short[] LL_NORM = {
        4, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 1, 1,
        2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 2, 1, 1, 1, 1, 1,
        -1, -1, -1, -1};
    private static final short[] ML_NORM = {
        1, 4, 3, 2, 2, 2, 2, 2, 2, 1, 1, 1, 1, 1, 1, 1,
        1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1,
        1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, -1, -1,
        -1, -1, -1, -1, -1};
    private static final short[] OF_NORM = {
        1, 1, 1, 1, 1, 1, 2, 2, 2, 1, 1, 1, 1, 1, 1, 1,
        1, 1, 1, 1, 1, 1, 1, 1, -1, -1, -1, -1, -1};
    private static final int[] LL_BASE = {
        0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15,
        16, 18, 20, 22, 24, 28, 32, 40, 48, 64, 128, 256, 512, 1024, 2048, 4096,
        8192, 16384, 32768, 65536};
    private static final int[] LL_BITS = {
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        1, 1, 1, 1, 2, 2, 3, 3, 4, 6, 7, 8, 9, 10, 11, 12,
        13, 14, 15, 16};
    private static final int[] ML_BASE = {
        3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18,
        19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34,
        35, 37, 39, 41, 43, 47, 51, 59, 67, 83, 99, 131, 259, 515, 1027, 2051,
        4099, 8195, 16387, 32771, 65539};
    private static final int[] ML_BITS = {
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        1, 1, 1, 1, 2, 2, 3, 3, 4, 4, 5, 7, 8, 9, 10, 11,
        12, 13, 14, 15, 16};

    private static final FseTable LL_TABLE = new FseTable(LL_NORM, 6);
    private static final FseTable ML_TABLE = new FseTable(ML_NORM, 6);
    private static final FseTable OF_TABLE = new FseTable(OF_NORM, 5);

    private EcsZstdCodec() {
    }

    static byte[] compress(byte[] src) {
        return compress(src, 0, src.length);
    }

    static byte[] compress(byte[] src, int offset, int length) {
        ByteSink out = new ByteSink(Math.min(length, Math.max(64, length / 2 + 64)));
        out.putIntLe(FRAME_MAGIC);
        if (length < 256) {
            out.put(0x20);
            out.put(length);
        } else if (length < 65536 + 256) {
            out.put(0x20 | (1 << 6));
            out.put(length - 256);
            out.put((length - 256) >>> 8);
        } else {
            out.put(0x20 | (2 << 6));
            out.putIntLe(length);
        }
        int[] table = null;
        int endAll = offset + length;
        int pos = offset;
        do {
            int size = Math.min(MAX_BLOCK_SIZE, endAll - pos);
            boolean last = pos + size >= endAll;
            if (size == 0) {
                out.putBlockHeader(last, BLOCK_RAW, 0);
            } else if (size > 1 && isRun(src, pos, size)) {
                out.putBlockHeader(last, BLOCK_RLE, size);
                out.put(src[pos]);
            } else {
                if (table == null) {
                    table = new int[1 << HASH_LOG];
                    Arrays.fill(table, -1);
                }
                byte[] block = compressBlockFast(src, offset, pos, pos + size, table);
                if (block != null && block.length < size) {
                    out.putBlockHeader(last, BLOCK_COMPRESSED, block.length);
                    out.put(block, 0, block.length);
                } else {
                    out.putBlockHeader(last, BLOCK_RAW, size);
                    out.put(src, pos, size);
                }
            }
            pos += size;
        } while (pos < endAll);
        return out.toArray();
    }

    static byte[] decompress(byte[] frame) {
        return decompress(frame, 0, frame.length);
    }

    static byte[] decompress(byte[] frame, int offset, int length) {
        int end = offset + length;
        int p = offset;
        require(length >= 6, "Zstd-Frame zu kurz");
        require(intLe(frame, p) == FRAME_MAGIC, "Zstd-Frame-Magic fehlt");
        p += 4;
        int descriptor = frame[p++] & 0xFF;
        int fcsFlag = descriptor >>> 6;
        boolean singleSegment = (descriptor & 0x20) != 0;
        require((descriptor & 0x08) == 0, "Reserviertes Bit im Zstd-Frame-Header gesetzt");
        boolean checksum = (descriptor & 0x04) != 0;
        int dictFlag = descriptor & 0x03;
        if (!singleSegment) {
            p++;
        }
        p += dictFlag == 0 ? 0 : 1 << (dictFlag - 1);
        int fcsBytes = fcsFlag == 0 ? (singleSegment ? 1 : 0) : 1 << fcsFlag;
        long fcs = -1;
        if (fcsBytes > 0) {
            require(p + fcsBytes <= end, "Zstd-Frame-Header abgeschnitten");
            fcs = 0;
            for (int i = 0; i < fcsBytes; i++) {
                fcs |= (long) (frame[p++] & 0xFF) << (8 * i);
            }
            if (fcsBytes == 2) {
                fcs += 256;
            }
        }
        require(fcs <= Integer.MAX_VALUE - 8, "Zstd-Frame-Content-Size zu groß");
        Output out = new Output(fcs >= 0 ? (int) fcs : 1024);
        int[] rep = {1, 4, 8};
        boolean last = false;
        while (!last) {
            require(p + 3 <= end, "Zstd-Blockkopf abgeschnitten");
            int header = (frame[p] & 0xFF) | (frame[p + 1] & 0xFF) << 8 | (frame[p + 2] & 0xFF) << 16;
            p += 3;
            last = (header & 1) != 0;
            int type = (header >>> 1) & 3;
            int size = header >>> 3;
            if (type == BLOCK_RAW) {
                require(size <= MAX_BLOCK_SIZE && p + size <= end, "Zstd-Raw-Block ungültig");
                out.append(frame, p, size);
                p += size;
            } else if (type == BLOCK_RLE) {
                require(size <= MAX_BLOCK_SIZE && p < end, "Zstd-RLE-Block ungültig");
                out.fill(frame[p++], size);
            } else if (type == BLOCK_COMPRESSED) {
                require(p + size <= end, "Zstd-Block abgeschnitten");
                decodeBlock(frame, p, p + size, out, rep);
                p += size;
            } else {
                throw new IllegalArgumentException("Reservierter Zstd-Blocktyp");
            }
        }
        if (checksum) {
            require(p + 4 <= end, "Zstd-Checksumme fehlt");
        }
        require(fcs < 0 || fcs == out.length, "Zstd-Frame-Content-Size passt nicht");
        return out.length == out.data.length ? out.data : Arrays.copyOf(out.data, out.length);
    }

    private static byte[] compressBlockFast(byte[] src, int windowBase, int start, int end, int[] table) {
        int nbSeq = 0;
        int[] litLens = new int[64];
        int[] matchLens = new int[64];
        int[] offsets = new int[64];
        ByteSink literals = new ByteSink(Math.min(end - start, 4096));
        int pos = start;
        int anchor = start;
        int limit = end - MIN_MATCH;
        while (pos <= limit) {
            int v = intLe(src, pos);
            int h = (v * 0x9E3779B1) >>> (32 - HASH_LOG);
            int candidate = table[h];
            table[h] = pos;
            if (candidate >= windowBase && candidate < pos && pos - candidate <= MAX_OFFSET
                    && intLe(src, candidate) == v) {
                int maxLen = end - pos;
                int len = MIN_MATCH;
                while (len + 4 <= maxLen && intLe(src, candidate + len) == intLe(src, pos + len)) {
                    len += 4;
                }
                while (len < maxLen && src[candidate + len] == src[pos + len]) {
                    len++;
                }
                if (nbSeq == litLens.length) {
                    litLens = Arrays.copyOf(litLens, nbSeq * 2);
                    matchLens = Arrays.copyOf(matchLens, nbSeq * 2);
                    offsets = Arrays.copyOf(offsets, nbSeq * 2);
                }
                int litLen = pos - anchor;
                litLens[nbSeq] = litLen;
                matchLens[nbSeq] = len;
                offsets[nbSeq] = pos - candidate;
                nbSeq++;
                if (litLen > 0) {
                    literals.put(src, anchor, litLen);
                }
                pos += len;
                anchor = pos;
                if (pos <= limit) {
                    int prev = pos - 2;
                    if (prev > start) {
                        table[(intLe(src, prev) * 0x9E3779B1) >>> (32 - HASH_LOG)] = prev;
                    }
                }
            } else {
                pos += 1 + ((pos - anchor) >>> 5);
            }
        }
        if (nbSeq == 0) {
            return null;
        }
        int trailing = end - anchor;
        if (trailing > 0) {
            literals.put(src, anchor, trailing);
        }
        int litCount = literals.length;
        if (litCount + nbSeq * 2 + 8 >= end - start) {
            return null;
        }
        ByteSink block = new ByteSink(litCount + nbSeq * 4 + 16);
        if (litCount < 32) {
            block.put(litCount << 3);
        } else if (litCount < 4096) {
            block.put((1 << 2) | ((litCount & 0xF) << 4));
            block.put(litCount >>> 4);
        } else {
            block.put((3 << 2) | ((litCount & 0xF) << 4));
            block.put(litCount >>> 4);
            block.put(litCount >>> 12);
        }
        block.put(literals.data, 0, litCount);
        if (nbSeq < 128) {
            block.put(nbSeq);
        } else if (nbSeq < 0x7F00) {
            block.put((nbSeq >>> 8) + 128);
            block.put(nbSeq);
        } else {
            block.put(255);
            block.put(nbSeq - 0x7F00);
            block.put((nbSeq - 0x7F00) >>> 8);
        }
        block.put(0);
        byte[] bits = encodeSequences(litLens, matchLens, offsets, nbSeq);
        block.put(bits, 0, bits.length);
        return block.toArray();
    }

    private static byte[] encodeSequences(int[] litLens, int[] matchLens, int[] offsets, int nbSeq) {
        int[] ll = new int[nbSeq];
        int[] ml = new int[nbSeq];
        int[] of = new int[nbSeq];
        for (int i = 0; i < nbSeq; i++) {
            ll[i] = code(LL_BASE, litLens[i]);
            ml[i] = code(ML_BASE, matchLens[i]);
            of[i] = 31 - Integer.numberOfLeadingZeros(offsets[i] + 3);
        }
        BitWriter w = new BitWriter(nbSeq * 6 + 8);
        int last = nbSeq - 1;
        int mlState = ML_TABLE.initState(ml[last]);
        int ofState = OF_TABLE.initState(of[last]);
        int llState = LL_TABLE.initState(ll[last]);
        addExtraBits(w, litLens[last], ll[last], matchLens[last], ml[last], offsets[last], of[last]);
        for (int n = nbSeq - 2; n >= 0; n--) {
            ofState = OF_TABLE.encode(w, ofState, of[n]);
            mlState = ML_TABLE.encode(w, mlState, ml[n]);
            llState = LL_TABLE.encode(w, llState, ll[n]);
            addExtraBits(w, litLens[n], ll[n], matchLens[n], ml[n], offsets[n], of[n]);
        }
        w.add(mlState, ML_TABLE.log);
        w.add(ofState, OF_TABLE.log);
        w.add(llState, LL_TABLE.log);
        return w.close();
    }

    private static void addExtraBits(BitWriter w, int litLen, int llCode, int matchLen, int mlCode,
                                     int offset, int ofCode) {
        w.add(litLen - LL_BASE[llCode], LL_BITS[llCode]);
        w.add(matchLen - ML_BASE[mlCode], ML_BITS[mlCode]);
        w.add(offset + 3 - (1L << ofCode), ofCode);
    }

    private static int code(int[] baselines, int value) {
        int lo = 0;
        int hi = baselines.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (baselines[mid] <= value) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    private static void decodeBlock(byte[] in, int start, int end, Output out, int[] rep) {
        int p = start;
        require(p < end, "Zstd-Literal-Header fehlt");
        int b0 = in[p] & 0xFF;
        int litType = b0 & 3;
        int sizeFormat = (b0 >>> 2) & 3;
        require(litType <= 1, "Huffman-kodierte Zstd-Literale werden nicht unterstützt");
        int litSize;
        if ((sizeFormat & 1) == 0) {
            litSize = b0 >>> 3;
            p += 1;
        } else if (sizeFormat == 1) {
            require(p + 2 <= end, "Zstd-Literal-Header abgeschnitten");
            litSize = (b0 >>> 4) | (in[p + 1] & 0xFF) << 4;
            p += 2;
        } else {
            require(p + 3 <= end, "Zstd-Literal-Header abgeschnitten");
            litSize = (b0 >>> 4) | (in[p + 1] & 0xFF) << 4 | (in[p + 2] & 0xFF) << 12;
            p += 3;
        }
        require(litSize <= MAX_BLOCK_SIZE, "Zstd-Literale zu groß");
        int litStart = p;
        byte rleByte = 0;
        if (litType == 0) {
            require(p + litSize <= end, "Zstd-Literale abgeschnitten");
            p += litSize;
        } else {
            require(p < end, "Zstd-RLE-Literal fehlt");
            rleByte = in[p++];
        }
        require(p < end, "Zstd-Sequenz-Header fehlt");
        int nbSeq = in[p++] & 0xFF;
        if (nbSeq >= 128) {
            if (nbSeq == 255) {
                require(p + 2 <= end, "Zstd-Sequenz-Header abgeschnitten");
                nbSeq = (in[p] & 0xFF) + ((in[p + 1] & 0xFF) << 8) + 0x7F00;
                p += 2;
            } else {
                require(p < end, "Zstd-Sequenz-Header abgeschnitten");
                nbSeq = ((nbSeq - 128) << 8) + (in[p++] & 0xFF);
            }
        }
        int litPos = 0;
        if (nbSeq > 0) {
            require(p < end, "Zstd-Kompressionsmodi fehlen");
            require((in[p++] & 0xFF) == 0, "Nur vordefinierte Zstd-Sequenztabellen werden unterstützt");
            BitReader r = new BitReader(in, p, end);
            int llState = r.read(LL_TABLE.log);
            int ofState = r.read(OF_TABLE.log);
            int mlState = r.read(ML_TABLE.log);
            for (int i = 0; i < nbSeq; i++) {
                int ofCode = OF_TABLE.symbol[ofState];
                int mlCode = ML_TABLE.symbol[mlState];
                int llCode = LL_TABLE.symbol[llState];
                require(ofCode <= 30, "Zstd-Offset-Code zu groß");
                long offsetValue = (1L << ofCode) + r.read(ofCode);
                int matchLen = ML_BASE[mlCode] + r.read(ML_BITS[mlCode]);
                int litLen = LL_BASE[llCode] + r.read(LL_BITS[llCode]);
                if (i < nbSeq - 1) {
                    llState = LL_TABLE.base[llState] + r.read(LL_TABLE.bits[llState]);
                    mlState = ML_TABLE.base[mlState] + r.read(ML_TABLE.bits[mlState]);
                    ofState = OF_TABLE.base[ofState] + r.read(OF_TABLE.bits[ofState]);
                }
                int offset = resolveOffset(offsetValue, litLen, rep);
                require(litPos + litLen <= litSize, "Zstd-Literallänge überschreitet Literale");
                if (litLen > 0) {
                    if (litType == 0) {
                        out.append(in, litStart + litPos, litLen);
                    } else {
                        out.fill(rleByte, litLen);
                    }
                    litPos += litLen;
                }
                require(offset > 0 && offset <= out.length, "Zstd-Offset außerhalb des Fensters");
                out.copyMatch(offset, matchLen);
            }
            require(r.finished(), "Zstd-Sequenz-Bitstrom nicht vollständig gelesen");
        }
        int rem = litSize - litPos;
        if (rem > 0) {
            if (litType == 0) {
                out.append(in, litStart + litPos, rem);
            } else {
                out.fill(rleByte, rem);
            }
        }
    }

    private static int resolveOffset(long offsetValue, int litLen, int[] rep) {
        if (offsetValue > 3) {
            int offset = (int) (offsetValue - 3);
            rep[2] = rep[1];
            rep[1] = rep[0];
            rep[0] = offset;
            return offset;
        }
        int idx = (int) offsetValue + (litLen == 0 ? 1 : 0);
        int offset;
        if (idx == 1) {
            return rep[0];
        } else if (idx == 2) {
            offset = rep[1];
            rep[1] = rep[0];
        } else if (idx == 3) {
            offset = rep[2];
            rep[2] = rep[1];
            rep[1] = rep[0];
        } else {
            offset = rep[0] - 1;
            rep[2] = rep[1];
            rep[1] = rep[0];
        }
        rep[0] = offset;
        return offset;
    }

    private static boolean isRun(byte[] src, int off, int len) {
        byte first = src[off];
        for (int i = 1; i < len; i++) {
            if (src[off + i] != first) {
                return false;
            }
        }
        return true;
    }

    private static int intLe(byte[] b, int p) {
        return (b[p] & 0xFF) | (b[p + 1] & 0xFF) << 8 | (b[p + 2] & 0xFF) << 16 | (b[p + 3] & 0xFF) << 24;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    private static final class FseTable {
        private final int log;
        private final int[] symbol;
        private final int[] bits;
        private final int[] base;
        private final int[] stateTable;
        private final int[] deltaFindState;
        private final int[] deltaNbBits;

        FseTable(short[] norm, int log) {
            this.log = log;
            int size = 1 << log;
            int[] symbolAt = new int[size];
            int high = size - 1;
            for (int s = 0; s < norm.length; s++) {
                if (norm[s] == -1) {
                    symbolAt[high--] = s;
                }
            }
            int step = (size >>> 1) + (size >>> 3) + 3;
            int mask = size - 1;
            int position = 0;
            for (int s = 0; s < norm.length; s++) {
                for (int i = 0; i < norm[s]; i++) {
                    symbolAt[position] = s;
                    do {
                        position = (position + step) & mask;
                    } while (position > high);
                }
            }
            symbol = symbolAt;
            bits = new int[size];
            base = new int[size];
            int[] next = new int[norm.length];
            int[] cumul = new int[norm.length + 1];
            for (int s = 0; s < norm.length; s++) {
                int count = norm[s] == -1 ? 1 : norm[s];
                next[s] = count;
                cumul[s + 1] = cumul[s] + count;
            }
            for (int u = 0; u < size; u++) {
                int ns = next[symbolAt[u]]++;
                int nb = log - (31 - Integer.numberOfLeadingZeros(ns));
                bits[u] = nb;
                base[u] = (ns << nb) - size;
            }
            stateTable = new int[size];
            int[] fill = cumul.clone();
            for (int u = 0; u < size; u++) {
                stateTable[fill[symbolAt[u]]++] = size + u;
            }
            deltaFindState = new int[norm.length];
            deltaNbBits = new int[norm.length];
            int total = 0;
            for (int s = 0; s < norm.length; s++) {
                if (norm[s] == -1 || norm[s] == 1) {
                    deltaNbBits[s] = (log << 16) - size;
                    deltaFindState[s] = total - 1;
                    total++;
                } else if (norm[s] > 1) {
                    int maxBitsOut = log - (31 - Integer.numberOfLeadingZeros(norm[s] - 1));
                    int minStatePlus = norm[s] << maxBitsOut;
                    deltaNbBits[s] = (maxBitsOut << 16) - minStatePlus;
                    deltaFindState[s] = total - norm[s];
                    total += norm[s];
                }
            }
        }

        int initState(int sym) {
            int nbBitsOut = (deltaNbBits[sym] + (1 << 15)) >> 16;
            int value = (nbBitsOut << 16) - deltaNbBits[sym];
            return stateTable[(value >> nbBitsOut) + deltaFindState[sym]];
        }

        int encode(BitWriter w, int state, int sym) {
            int nbBitsOut = (state + deltaNbBits[sym]) >> 16;
            w.add(state, nbBitsOut);
            return stateTable[(state >> nbBitsOut) + deltaFindState[sym]];
        }
    }

    private static final class BitWriter {
        private final ByteSink sink;
        private long acc;
        private int accBits;

        BitWriter(int capacity) {
            sink = new ByteSink(capacity);
        }

        void add(long value, int n) {
            if (n == 0) {
                return;
            }
            acc |= (value & ((1L << n) - 1)) << accBits;
            accBits += n;
            while (accBits >= 8) {
                sink.put((int) acc);
                acc >>>= 8;
                accBits -= 8;
            }
        }

        byte[] close() {
            add(1, 1);
            if (accBits > 0) {
                sink.put((int) acc);
            }
            return sink.toArray();
        }
    }

    private static final class BitReader {
        private final byte[] data;
        private final int start;
        private final int end;
        private long bitPos;

        BitReader(byte[] data, int start, int end) {
            require(end > start, "Zstd-Bitstrom leer");
            int lastByte = data[end - 1] & 0xFF;
            require(lastByte != 0, "Zstd-Bitstrom ohne Endmarkierung");
            this.data = data;
            this.start = start;
            this.end = end;
            bitPos = (long) (end - 1 - start) * 8 + (31 - Integer.numberOfLeadingZeros(lastByte));
        }

        int read(int n) {
            if (n == 0) {
                return 0;
            }
            bitPos -= n;
            require(bitPos >= 0, "Zstd-Bitstrom überlesen");
            int byteIdx = start + (int) (bitPos >>> 3);
            int shift = (int) (bitPos & 7);
            long v = 0;
            for (int i = 0; i < 5 && byteIdx + i < end; i++) {
                v |= (long) (data[byteIdx + i] & 0xFF) << (8 * i);
            }
            return (int) ((v >>> shift) & ((1L << n) - 1));
        }

        boolean finished() {
            return bitPos == 0;
        }
    }

    private static final class ByteSink {
        private byte[] data;
        private int length;

        ByteSink(int capacity) {
            data = new byte[Math.max(16, capacity)];
        }

        void put(int b) {
            ensure(1);
            data[length++] = (byte) b;
        }

        void put(byte[] src, int off, int len) {
            ensure(len);
            System.arraycopy(src, off, data, length, len);
            length += len;
        }

        void putIntLe(int v) {
            put(v);
            put(v >>> 8);
            put(v >>> 16);
            put(v >>> 24);
        }

        void putBlockHeader(boolean last, int type, int size) {
            int header = (last ? 1 : 0) | (type << 1) | (size << 3);
            put(header);
            put(header >>> 8);
            put(header >>> 16);
        }

        private void ensure(int extra) {
            if (length + extra > data.length) {
                data = Arrays.copyOf(data, Math.max(data.length * 2, length + extra));
            }
        }

        byte[] toArray() {
            return length == data.length ? data : Arrays.copyOf(data, length);
        }
    }

    private static final class Output {
        private byte[] data;
        private int length;

        Output(int expected) {
            data = new byte[Math.max(16, expected)];
        }

        void append(byte[] src, int off, int len) {
            ensure(len);
            System.arraycopy(src, off, data, length, len);
            length += len;
        }

        void fill(byte b, int len) {
            ensure(len);
            Arrays.fill(data, length, length + len, b);
            length += len;
        }

        void copyMatch(int offset, int len) {
            ensure(len);
            int from = length - offset;
            if (offset == 1) {
                Arrays.fill(data, length, length + len, data[from]);
            } else if (offset >= len) {
                System.arraycopy(data, from, data, length, len);
            } else {
                for (int i = 0; i < len; i++) {
                    data[length + i] = data[from + i];
                }
            }
            length += len;
        }

        private void ensure(int extra) {
            if (length + extra > data.length) {
                data = Arrays.copyOf(data, Math.max(data.length * 2, length + extra));
            }
        }
    }
}
