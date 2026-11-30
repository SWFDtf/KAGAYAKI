package de.swfdtf.tools;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Binärdelta nach dem bsdiff-4-Algorithmus von Colin Percival in reinem Java ({@code #2827}).
 *
 * <p>Suffix-Array des alten Puffers per {@code qsufsort} (Larsson–Sadakane), dann die bsdiff-Heuristik aus
 * approximativen Übereinstimmungen: Steuer-Tripel {@code (diffLen, extraLen, oldSeek)}, ein Differenzblock
 * (byteweise {@code neu − alt}, meist fast null) und ein Extrablock (neue Bytes). Abweichend vom Original-Container
 * {@code BSDIFF40} werden die drei Blöcke mit Deflate statt bzip2 komprimiert:</p>
 * <pre>
 * "KBSDIFF1" · u64 newSize · u32 ctrlLen · u32 diffLen · u32 extraLen · deflate(ctrl) · deflate(diff) · deflate(extra)
 * </pre>
 */
public final class BsDiff {

    private static final byte[] MAGIC = "KBSDIFF1".getBytes(java.nio.charset.StandardCharsets.US_ASCII);

    private BsDiff() {
    }

    /**
     * Berechnet ein Delta von {@code oldData} nach {@code newData}.
     *
     * @param oldData alter Inhalt
     * @param newData neuer Inhalt
     * @return Delta im Format {@code KBSDIFF1}
     */
    public static byte[] diff(byte[] oldData, byte[] newData) {
        int oldSize = oldData.length;
        int newSize = newData.length;
        ByteArrayOutputStream ctrlBytes = new ByteArrayOutputStream();
        DataOutputStream ctrl = new DataOutputStream(ctrlBytes);
        byte[] db = new byte[newSize];
        byte[] eb = new byte[newSize];
        int dbLen = 0;
        int ebLen = 0;
        try {
            if (oldSize == 0) {
                System.arraycopy(newData, 0, eb, 0, newSize);
                ebLen = newSize;
                ctrl.writeLong(0);
                ctrl.writeLong(newSize);
                ctrl.writeLong(0);
            } else {
                int[] suffixes = suffixArray(oldData);
                int scan = 0;
                int len = 0;
                int pos = 0;
                int lastScan = 0;
                int lastPos = 0;
                int lastOffset = 0;
                int[] posOut = new int[1];
                while (scan < newSize) {
                    int oldScore = 0;
                    int scsc = scan += len;
                    for (; scan < newSize; scan++) {
                        len = search(suffixes, oldData, newData, scan, 0, oldSize, posOut);
                        pos = posOut[0];
                        for (; scsc < scan + len; scsc++) {
                            if (scsc + lastOffset < oldSize && oldData[scsc + lastOffset] == newData[scsc]) {
                                oldScore++;
                            }
                        }
                        if ((len == oldScore && len != 0) || len > oldScore + 8) {
                            break;
                        }
                        if (scan + lastOffset < oldSize && oldData[scan + lastOffset] == newData[scan]) {
                            oldScore--;
                        }
                    }
                    if (len != oldScore || scan == newSize) {
                        int s = 0;
                        int sf = 0;
                        int lenF = 0;
                        int fi = 0;
                        while (lastScan + fi < scan && lastPos + fi < oldSize) {
                            if (oldData[lastPos + fi] == newData[lastScan + fi]) {
                                s++;
                            }
                            fi++;
                            if (s * 2 - fi > sf * 2 - lenF) {
                                sf = s;
                                lenF = fi;
                            }
                        }
                        int lenB = 0;
                        if (scan < newSize) {
                            s = 0;
                            int sb = 0;
                            for (int i = 1; scan >= lastScan + i && pos >= i; i++) {
                                if (oldData[pos - i] == newData[scan - i]) {
                                    s++;
                                }
                                if (s * 2 - i > sb * 2 - lenB) {
                                    sb = s;
                                    lenB = i;
                                }
                            }
                        }
                        if (lastScan + lenF > scan - lenB) {
                            int overlap = (lastScan + lenF) - (scan - lenB);
                            s = 0;
                            int ss = 0;
                            int lenS = 0;
                            for (int i = 0; i < overlap; i++) {
                                if (newData[lastScan + lenF - overlap + i] == oldData[lastPos + lenF - overlap + i]) {
                                    s++;
                                }
                                if (newData[scan - lenB + i] == oldData[pos - lenB + i]) {
                                    s--;
                                }
                                if (s > ss) {
                                    ss = s;
                                    lenS = i + 1;
                                }
                            }
                            lenF += lenS - overlap;
                            lenB -= lenS;
                        }
                        for (int i = 0; i < lenF; i++) {
                            db[dbLen + i] = (byte) (newData[lastScan + i] - oldData[lastPos + i]);
                        }
                        int extra = (scan - lenB) - (lastScan + lenF);
                        System.arraycopy(newData, lastScan + lenF, eb, ebLen, extra);
                        dbLen += lenF;
                        ebLen += extra;
                        ctrl.writeLong(lenF);
                        ctrl.writeLong(extra);
                        ctrl.writeLong((pos - lenB) - (lastPos + lenF));
                        lastScan = scan - lenB;
                        lastPos = pos - lenB;
                        lastOffset = pos - scan;
                    }
                }
            }
            byte[] c = deflate(ctrlBytes.toByteArray(), ctrlBytes.size());
            byte[] d = deflate(db, dbLen);
            byte[] e = deflate(eb, ebLen);
            ByteArrayOutputStream out = new ByteArrayOutputStream(c.length + d.length + e.length + 28);
            DataOutputStream header = new DataOutputStream(out);
            header.write(MAGIC);
            header.writeLong(newSize);
            header.writeInt(c.length);
            header.writeInt(d.length);
            header.writeInt(e.length);
            header.write(c);
            header.write(d);
            header.write(e);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("In-Memory-Strom", ex);
        }
    }

    /**
     * Wendet ein Delta an.
     *
     * @param oldData alter Inhalt
     * @param patch   Delta im Format {@code KBSDIFF1}
     * @return neuer Inhalt
     * @throws IOException wenn das Delta beschädigt ist oder nicht zum alten Inhalt passt
     */
    public static byte[] patch(byte[] oldData, byte[] patch) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(patch));
        byte[] magic = new byte[MAGIC.length];
        in.readFully(magic);
        if (!Arrays.equals(magic, MAGIC)) {
            throw new IOException("Kein KBSDIFF1-Delta");
        }
        long newSizeLong = in.readLong();
        int cLen = in.readInt();
        int dLen = in.readInt();
        int eLen = in.readInt();
        if (newSizeLong < 0 || newSizeLong > Integer.MAX_VALUE - 8 || cLen < 0 || dLen < 0 || eLen < 0
                || 28L + cLen + dLen + eLen != patch.length) {
            throw new IOException("Beschädigter KBSDIFF1-Kopf");
        }
        int newSize = (int) newSizeLong;
        DataInputStream ctrl = new DataInputStream(new ByteArrayInputStream(inflate(patch, 28, cLen)));
        byte[] diff = inflate(patch, 28 + cLen, dLen);
        byte[] extra = inflate(patch, 28 + cLen + dLen, eLen);
        byte[] out = new byte[newSize];
        long oldPos = 0;
        int newPos = 0;
        int diffPos = 0;
        int extraPos = 0;
        while (newPos < newSize) {
            long x = ctrl.readLong();
            long y = ctrl.readLong();
            long z = ctrl.readLong();
            if (x < 0 || y < 0 || newPos + x > newSize || diffPos + x > diff.length) {
                throw new IOException("Beschädigter KBSDIFF1-Steuerblock");
            }
            for (int i = 0; i < x; i++) {
                long op = oldPos + i;
                byte base = op >= 0 && op < oldData.length ? oldData[(int) op] : 0;
                out[newPos + i] = (byte) (diff[diffPos + i] + base);
            }
            newPos += (int) x;
            oldPos += x;
            diffPos += (int) x;
            if (newPos + y > newSize || extraPos + y > extra.length) {
                throw new IOException("Beschädigter KBSDIFF1-Extrablock");
            }
            System.arraycopy(extra, extraPos, out, newPos, (int) y);
            newPos += (int) y;
            extraPos += (int) y;
            oldPos += z;
        }
        return out;
    }

    // ---- Suffix-Array (qsufsort) ---------------------------------------------------------------------------------

    static int[] suffixArray(byte[] old) {
        int n = old.length;
        int[] index = new int[n + 1];
        int[] value = new int[n + 1];
        int[] buckets = new int[256];
        for (byte b : old) {
            buckets[b & 0xFF]++;
        }
        for (int i = 1; i < 256; i++) {
            buckets[i] += buckets[i - 1];
        }
        for (int i = 255; i > 0; i--) {
            buckets[i] = buckets[i - 1];
        }
        buckets[0] = 0;
        for (int i = 0; i < n; i++) {
            index[++buckets[old[i] & 0xFF]] = i;
        }
        index[0] = n;
        for (int i = 0; i < n; i++) {
            value[i] = buckets[old[i] & 0xFF];
        }
        value[n] = 0;
        for (int i = 1; i < 256; i++) {
            if (buckets[i] == buckets[i - 1] + 1) {
                index[buckets[i]] = -1;
            }
        }
        index[0] = -1;
        for (int h = 1; index[0] != -(n + 1); h += h) {
            int len = 0;
            int i = 0;
            while (i < n + 1) {
                if (index[i] < 0) {
                    len -= index[i];
                    i -= index[i];
                } else {
                    if (len != 0) {
                        index[i - len] = -len;
                    }
                    len = value[index[i]] + 1 - i;
                    split(index, value, i, len, h);
                    i += len;
                    len = 0;
                }
            }
            if (len != 0) {
                index[i - len] = -len;
            }
        }
        for (int i = 0; i < n + 1; i++) {
            index[value[i]] = i;
        }
        return index;
    }

    private static void split(int[] index, int[] value, int start, int len, int h) {
        if (len < 16) {
            int j;
            for (int k = start; k < start + len; k += j) {
                j = 1;
                int x = value[index[k] + h];
                for (int i = 1; k + i < start + len; i++) {
                    int v = value[index[k + i] + h];
                    if (v < x) {
                        x = v;
                        j = 0;
                    }
                    if (v == x) {
                        int tmp = index[k + j];
                        index[k + j] = index[k + i];
                        index[k + i] = tmp;
                        j++;
                    }
                }
                for (int i = 0; i < j; i++) {
                    value[index[k + i]] = k + j - 1;
                }
                if (j == 1) {
                    index[k] = -1;
                }
            }
            return;
        }
        int x = value[index[start + len / 2] + h];
        int jj = 0;
        int kk = 0;
        for (int i = start; i < start + len; i++) {
            int v = value[index[i] + h];
            if (v < x) {
                jj++;
            }
            if (v == x) {
                kk++;
            }
        }
        jj += start;
        kk += jj;
        int i = start;
        int j = 0;
        int k = 0;
        while (i < jj) {
            int v = value[index[i] + h];
            if (v < x) {
                i++;
            } else if (v == x) {
                int tmp = index[i];
                index[i] = index[jj + j];
                index[jj + j] = tmp;
                j++;
            } else {
                int tmp = index[i];
                index[i] = index[kk + k];
                index[kk + k] = tmp;
                k++;
            }
        }
        while (jj + j < kk) {
            if (value[index[jj + j] + h] == x) {
                j++;
            } else {
                int tmp = index[jj + j];
                index[jj + j] = index[kk + k];
                index[kk + k] = tmp;
                k++;
            }
        }
        if (jj > start) {
            split(index, value, start, jj - start, h);
        }
        for (i = 0; i < kk - jj; i++) {
            value[index[jj + i]] = kk - 1;
        }
        if (jj == kk - 1) {
            index[jj] = -1;
        }
        if (start + len > kk) {
            split(index, value, kk, start + len - kk, h);
        }
    }

    private static int matchLength(byte[] old, int oldStart, byte[] data, int newStart) {
        int max = Math.min(old.length - oldStart, data.length - newStart);
        int mismatch = Arrays.mismatch(old, oldStart, oldStart + max, data, newStart, newStart + max);
        return mismatch < 0 ? max : mismatch;
    }

    private static int search(int[] sa, byte[] old, byte[] data, int newStart, int st, int en, int[] pos) {
        int lo = st;
        int hi = en;
        while (hi - lo >= 2) {
            int mid = lo + (hi - lo) / 2;
            int n = Math.min(old.length - sa[mid], data.length - newStart);
            if (Arrays.compareUnsigned(old, sa[mid], sa[mid] + n, data, newStart, newStart + n) < 0) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        int x = matchLength(old, sa[lo], data, newStart);
        int y = matchLength(old, sa[hi], data, newStart);
        if (x > y) {
            pos[0] = sa[lo];
            return x;
        }
        pos[0] = sa[hi];
        return y;
    }

    private static byte[] deflate(byte[] data, int len) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(data, 0, len);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(64, len / 4));
            byte[] buf = new byte[64 * 1024];
            while (!deflater.finished()) {
                int n = deflater.deflate(buf);
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    private static byte[] inflate(byte[] data, int off, int len) throws IOException {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(data, off, len);
            ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(64, len * 2));
            byte[] buf = new byte[64 * 1024];
            while (!inflater.finished()) {
                int n = inflater.inflate(buf);
                if (n == 0 && !inflater.finished() && (inflater.needsInput() || inflater.needsDictionary())) {
                    throw new IOException("Abgeschnittener Deflate-Block im Delta");
                }
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } catch (DataFormatException ex) {
            throw new IOException("Beschädigter Deflate-Block im Delta", ex);
        } finally {
            inflater.end();
        }
    }
}
