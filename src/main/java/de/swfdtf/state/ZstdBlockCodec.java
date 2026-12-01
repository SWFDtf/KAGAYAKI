package de.swfdtf.state;

import java.util.Arrays;

/**
 * Zstandard-Kompressor/-Dekompressor (RFC 8878) in reinem Java für Save-Deltas ({@code #2228}, {@code #2231}).
 *
 * <p>Abgegrenzte Teilmenge mit echter Kompression: Der Encoder sucht LZ77-Treffer per Hash-Kette (auch in einem
 * optionalen Raw-Content-Wörterbuch, das als „Vorgeschichte“ vor den Daten liegt) und schreibt
 * spezifikationskonforme {@code Compressed}-Blöcke aus {@code Raw}-Literalen und FSE-kodierten Sequenzen mit
 * den vordefinierten Verteilungen ({@code Predefined_Mode}). Ist ein Block so nicht kleiner, wird er als
 * {@code Raw}-Block abgelegt. Diese Frames dekodiert jedes Zstd-Werkzeug ({@code zstd -d [-D dict]}).</p>
 *
 * <p>Der Decoder liest {@code Raw}-, {@code RLE}- und {@code Compressed}-Blöcke mit {@code Raw}-/{@code RLE}-
 * Literalen und vordefinierten Sequenztabellen (inklusive Repeat-Offsets); Huffman-Literale und übertragene
 * FSE-Tabellen fremder Encoder werden mit {@link IllegalArgumentException} abgelehnt. Die Klasse ist
 * zustandslos und threadsicher.</p>
 */
public final class ZstdBlockCodec {

    /** Zstd-Frame-Magic (Little Endian). */
    public static final int FRAME_MAGIC = 0xFD2FB528;

    /** Maximale (dekomprimierte) Blockgröße laut Spezifikation. */
    public static final int MAX_BLOCK_SIZE = 128 * 1024;

    private static final int MIN_MATCH = 4;
    private static final int HASH_LOG = 16;
    private static final int MAX_CHAIN = 64;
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

    private ZstdBlockCodec() {
    }

    /**
     * Komprimiert Daten ohne Wörterbuch zu einem Zstd-Frame.
     *
     * @param src Quelldaten
     * @return Zstd-Frame
     */
    public static byte[] compress(byte[] src) {
        return compress(src, new byte[0]);
    }

    /**
     * Komprimiert Daten mit einem Raw-Content-Wörterbuch zu einem Zstd-Frame (Dictionary-ID 0).
     *
     * @param src        Quelldaten
     * @param dictionary Wörterbuch-Inhalt (darf leer sein)
     * @return Zstd-Frame
     */
    public static byte[] compress(byte[] src, byte[] dictionary) {
        int base = dictionary.length;
        byte[] win = new byte[base + src.length];
        System.arraycopy(dictionary, 0, win, 0, base);
        System.arraycopy(src, 0, win, base, src.length);
        int[] head = new int[1 << HASH_LOG];
        Arrays.fill(head, -1);
        int[] chain = new int[Math.max(1, win.length)];
        for (int p = 0; p + MIN_MATCH <= base; p++) {
            insert(win, p, head, chain);
        }
        ByteSink out = new ByteSink(src.length / 2 + 32);
        out.putIntLe(FRAME_MAGIC);
        int len = src.length;
        if (len < 256) {
            out.put(0x20);
            out.put(len);
        } else if (len < 65536 + 256) {
            out.put(0x20 | (1 << 6));
            out.put(len - 256);
            out.put((len - 256) >>> 8);
        } else {
            out.put(0x20 | (2 << 6));
            out.putIntLe(len);
        }
        int pos = 0;
        do {
            int size = Math.min(MAX_BLOCK_SIZE, len - pos);
            boolean last = pos + size >= len;
            byte[] block = size == 0 ? null : compressBlock(win, base + pos, base + pos + size, head, chain);
            if (block != null && block.length < size) {
                out.putBlockHeader(last, BLOCK_COMPRESSED, block.length);
                out.put(block, 0, block.length);
            } else if (size > 1 && isRun(src, pos, size)) {
                out.putBlockHeader(last, BLOCK_RLE, size);
                out.put(src[pos]);
            } else {
                out.putBlockHeader(last, BLOCK_RAW, size);
                out.put(src, pos, size);
            }
            pos += size;
        } while (pos < len);
        return out.toArray();
    }

    /**
     * Dekomprimiert einen Zstd-Frame ohne Wörterbuch.
     *
     * @param frame Zstd-Frame
     * @return dekomprimierte Daten
     * @throws IllegalArgumentException bei beschädigten oder nicht unterstützten Frames
     */
    public static byte[] decompress(byte[] frame) {
        return decompress(frame, new byte[0]);
    }

    /**
     * Dekomprimiert einen Zstd-Frame mit Raw-Content-Wörterbuch.
     *
     * @param frame      Zstd-Frame
     * @param dictionary beim Komprimieren verwendetes Wörterbuch
     * @return dekomprimierte Daten
     * @throws IllegalArgumentException bei beschädigten oder nicht unterstützten Frames
     */
    public static byte[] decompress(byte[] frame, byte[] dictionary) {
        int p = 0;
        require(frame.length >= 6, "Zstd-Frame zu kurz");
        require(intLe(frame, 0) == FRAME_MAGIC, "Zstd-Frame-Magic fehlt");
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
            require(p + fcsBytes <= frame.length, "Zstd-Frame-Header abgeschnitten");
            fcs = 0;
            for (int i = 0; i < fcsBytes; i++) {
                fcs |= (long) (frame[p++] & 0xFF) << (8 * i);
            }
            if (fcsBytes == 2) {
                fcs += 256;
            }
        }
        int base = dictionary.length;
        Output out = new Output(dictionary, fcs >= 0 ? (int) fcs : 1024);
        int[] rep = {1, 4, 8};
        boolean last = false;
        while (!last) {
            require(p + 3 <= frame.length, "Zstd-Blockkopf abgeschnitten");
            int header = (frame[p] & 0xFF) | (frame[p + 1] & 0xFF) << 8 | (frame[p + 2] & 0xFF) << 16;
            p += 3;
            last = (header & 1) != 0;
            int type = (header >>> 1) & 3;
            int size = header >>> 3;
            if (type == BLOCK_RAW) {
                require(size <= MAX_BLOCK_SIZE && p + size <= frame.length, "Zstd-Raw-Block ungültig");
                out.append(frame, p, size);
                p += size;
            } else if (type == BLOCK_RLE) {
                require(size <= MAX_BLOCK_SIZE && p < frame.length, "Zstd-RLE-Block ungültig");
                for (int i = 0; i < size; i++) {
                    out.append(frame[p]);
                }
                p++;
            } else if (type == BLOCK_COMPRESSED) {
                require(p + size <= frame.length, "Zstd-Block abgeschnitten");
                decodeBlock(frame, p, p + size, out, rep);
                p += size;
            } else {
                throw new IllegalArgumentException("Reservierter Zstd-Blocktyp");
            }
        }
        if (checksum) {
            require(p + 4 <= frame.length, "Zstd-Checksumme fehlt");
        }
        int produced = out.length - base;
        require(fcs < 0 || fcs == produced, "Zstd-Frame-Content-Size passt nicht");
        return Arrays.copyOfRange(out.data, base, out.length);
    }

    private static byte[] compressBlock(byte[] win, int start, int end, int[] head, int[] chain) {
        int nbSeq = 0;
        int[] litLens = new int[16];
        int[] matchLens = new int[16];
        int[] offsets = new int[16];
        ByteSink literals = new ByteSink(256);
        int pos = start;
        int anchor = start;
        while (pos + MIN_MATCH <= end) {
            long found = findMatch(win, pos, end, head, chain);
            int bestLen = (int) (found >>> 32);
            if (bestLen >= MIN_MATCH) {
                long lazy = pos + 1 + MIN_MATCH <= end ? findMatch(win, pos + 1, end, head, chain) : 0L;
                if ((int) (lazy >>> 32) > bestLen + 1) {
                    insert(win, pos, head, chain);
                    pos++;
                    found = lazy;
                    bestLen = (int) (found >>> 32);
                }
                if (nbSeq == litLens.length) {
                    litLens = Arrays.copyOf(litLens, nbSeq * 2);
                    matchLens = Arrays.copyOf(matchLens, nbSeq * 2);
                    offsets = Arrays.copyOf(offsets, nbSeq * 2);
                }
                litLens[nbSeq] = pos - anchor;
                matchLens[nbSeq] = bestLen;
                offsets[nbSeq] = pos - (int) found;
                nbSeq++;
                literals.put(win, anchor, pos - anchor);
                for (int i = 0; i < bestLen && pos + i + MIN_MATCH <= win.length; i++) {
                    insert(win, pos + i, head, chain);
                }
                pos += bestLen;
                anchor = pos;
            } else {
                insert(win, pos, head, chain);
                pos++;
            }
        }
        for (int p = pos; p + MIN_MATCH <= win.length && p < end; p++) {
            insert(win, p, head, chain);
        }
        literals.put(win, anchor, end - anchor);
        ByteSink block = new ByteSink(literals.length + nbSeq * 4 + 16);
        int n = literals.length;
        if (n < 32) {
            block.put(n << 3);
        } else if (n < 4096) {
            block.put((1 << 2) | ((n & 0xF) << 4));
            block.put(n >>> 4);
        } else {
            block.put((3 << 2) | ((n & 0xF) << 4));
            block.put(n >>> 4);
            block.put(n >>> 12);
        }
        block.put(literals.data, 0, n);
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
        if (nbSeq > 0) {
            block.put(0);
            byte[] bits = encodeSequences(litLens, matchLens, offsets, nbSeq);
            block.put(bits, 0, bits.length);
        }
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
        int c = baselines.length - 1;
        while (baselines[c] > value) {
            c--;
        }
        return c;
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
        byte[] lits;
        if (litType == 0) {
            require(p + litSize <= end, "Zstd-Literale abgeschnitten");
            lits = Arrays.copyOfRange(in, p, p + litSize);
            p += litSize;
        } else {
            require(p < end, "Zstd-RLE-Literal fehlt");
            lits = new byte[litSize];
            Arrays.fill(lits, in[p++]);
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
                require(litPos + litLen <= lits.length, "Zstd-Literallänge überschreitet Literale");
                out.append(lits, litPos, litLen);
                litPos += litLen;
                require(offset > 0 && offset <= out.length, "Zstd-Offset außerhalb des Fensters");
                out.copyMatch(offset, matchLen);
            }
            require(r.finished(), "Zstd-Sequenz-Bitstrom nicht vollständig gelesen");
        }
        out.append(lits, litPos, lits.length - litPos);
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

    private static long findMatch(byte[] win, int pos, int end, int[] head, int[] chain) {
        int candidate = head[hash(win, pos)];
        int bestLen = 0;
        int bestPos = 0;
        int maxLen = end - pos;
        for (int depth = 0; candidate >= 0 && depth < MAX_CHAIN; depth++) {
            if (candidate < pos && win[candidate + bestLen] == win[pos + bestLen]) {
                int l = 0;
                while (l < maxLen && win[candidate + l] == win[pos + l]) {
                    l++;
                }
                if (l > bestLen) {
                    bestLen = l;
                    bestPos = candidate;
                    if (l == maxLen) {
                        break;
                    }
                }
            }
            candidate = chain[candidate];
        }
        return ((long) bestLen << 32) | (bestPos & 0xFFFFFFFFL);
    }

    private static void insert(byte[] win, int p, int[] head, int[] chain) {
        int h = hash(win, p);
        chain[p] = head[h];
        head[h] = p;
    }

    private static int hash(byte[] win, int p) {
        int v = (win[p] & 0xFF) | (win[p + 1] & 0xFF) << 8 | (win[p + 2] & 0xFF) << 16 | (win[p + 3] & 0xFF) << 24;
        return (v * 0x9E3779B1) >>> (32 - HASH_LOG);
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

    /** FSE-Tabelle (Dekodier- und Kodierrichtung) für eine normalisierte Verteilung. */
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

    /** Vorwärts-Bitschreiber (LSB zuerst) mit abschließendem Markierungsbit. */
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

    /** Rückwärts-Bitleser für Zstd-Bitströme. */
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

    /** Wachsender Bytepuffer. */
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
            return Arrays.copyOf(data, length);
        }
    }

    /** Ausgabepuffer, dem das Wörterbuch als Vorgeschichte vorangestellt ist. */
    private static final class Output {
        private byte[] data;
        private int length;

        Output(byte[] dictionary, int expected) {
            data = new byte[dictionary.length + Math.max(16, expected)];
            System.arraycopy(dictionary, 0, data, 0, dictionary.length);
            length = dictionary.length;
        }

        void append(byte b) {
            ensure(1);
            data[length++] = b;
        }

        void append(byte[] src, int off, int len) {
            ensure(len);
            System.arraycopy(src, off, data, length, len);
            length += len;
        }

        void copyMatch(int offset, int len) {
            ensure(len);
            int from = length - offset;
            for (int i = 0; i < len; i++) {
                data[length + i] = data[from + i];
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
