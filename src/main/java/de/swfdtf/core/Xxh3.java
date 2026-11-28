package de.swfdtf.core;

/**
 * Reine Java-Implementierung von {@code XXH3-64} (xxHash 0.8, Standard-Secret und Seed-Variante) für
 * deterministische State-Hashes im {@link DeterministicGameLoop} ({@code #2227}).
 *
 * <p>Die Implementierung folgt der skalaren Referenz und ist gegen die offiziellen
 * {@code xsum_sanity_check}-Testvektoren geprüft. Alle Lesezugriffe erfolgen Little-Endian, daher ist das
 * Ergebnis plattformunabhängig.</p>
 */
public final class Xxh3 {

    private static final long PRIME32_1 = 0x9E3779B1L;
    private static final long PRIME32_2 = 0x85EBCA77L;
    private static final long PRIME32_3 = 0xC2B2AE3DL;
    private static final long PRIME64_1 = 0x9E3779B185EBCA87L;
    private static final long PRIME64_2 = 0xC2B2AE3D27D4EB4FL;
    private static final long PRIME64_3 = 0x165667B19E3779F9L;
    private static final long PRIME64_4 = 0x85EBCA77C2B2AE63L;
    private static final long PRIME64_5 = 0x27D4EB2F165667C5L;
    private static final long PRIME_MX1 = 0x165667919E3779F9L;
    private static final long PRIME_MX2 = 0x9FB21C651E98DF25L;

    private static final int SECRET_SIZE = 192;
    private static final int SECRET_SIZE_MIN = 136;
    private static final int STRIPE_LEN = 64;
    private static final int SECRET_CONSUME_RATE = 8;
    private static final int SECRET_LASTACC_START = 7;
    private static final int SECRET_MERGEACCS_START = 11;
    private static final int MIDSIZE_STARTOFFSET = 3;
    private static final int MIDSIZE_LASTOFFSET = 17;

    private static final byte[] K_SECRET = toBytes(new int[] {
        0xb8, 0xfe, 0x6c, 0x39, 0x23, 0xa4, 0x4b, 0xbe, 0x7c, 0x01, 0x81, 0x2c, 0xf7, 0x21, 0xad, 0x1c,
        0xde, 0xd4, 0x6d, 0xe9, 0x83, 0x90, 0x97, 0xdb, 0x72, 0x40, 0xa4, 0xa4, 0xb7, 0xb3, 0x67, 0x1f,
        0xcb, 0x79, 0xe6, 0x4e, 0xcc, 0xc0, 0xe5, 0x78, 0x82, 0x5a, 0xd0, 0x7d, 0xcc, 0xff, 0x72, 0x21,
        0xb8, 0x08, 0x46, 0x74, 0xf7, 0x43, 0x24, 0x8e, 0xe0, 0x35, 0x90, 0xe6, 0x81, 0x3a, 0x26, 0x4c,
        0x3c, 0x28, 0x52, 0xbb, 0x91, 0xc3, 0x00, 0xcb, 0x88, 0xd0, 0x65, 0x8b, 0x1b, 0x53, 0x2e, 0xa3,
        0x71, 0x64, 0x48, 0x97, 0xa2, 0x0d, 0xf9, 0x4e, 0x38, 0x19, 0xef, 0x46, 0xa9, 0xde, 0xac, 0xd8,
        0xa8, 0xfa, 0x76, 0x3f, 0xe3, 0x9c, 0x34, 0x3f, 0xf9, 0xdc, 0xbb, 0xc7, 0xc7, 0x0b, 0x4f, 0x1d,
        0x8a, 0x51, 0xe0, 0x4b, 0xcd, 0xb4, 0x59, 0x31, 0xc8, 0x9f, 0x7e, 0xc9, 0xd9, 0x78, 0x73, 0x64,
        0xea, 0xc5, 0xac, 0x83, 0x34, 0xd3, 0xeb, 0xc3, 0xc5, 0x81, 0xa0, 0xff, 0xfa, 0x13, 0x63, 0xeb,
        0x17, 0x0d, 0xdd, 0x51, 0xb7, 0xf0, 0xda, 0x49, 0xd3, 0x16, 0x55, 0x26, 0x29, 0xd4, 0x68, 0x9e,
        0x2b, 0x16, 0xbe, 0x58, 0x7d, 0x47, 0xa1, 0xfc, 0x8f, 0xf8, 0xb8, 0xd1, 0x7a, 0xd0, 0x31, 0xce,
        0x45, 0xcb, 0x3a, 0x8f, 0x95, 0x16, 0x04, 0x28, 0xaf, 0xd7, 0xfb, 0xca, 0xbb, 0x4b, 0x40, 0x7e,
    });

    private Xxh3() {
    }

    /**
     * Berechnet {@code XXH3_64bits} über das gesamte Array mit Seed {@code 0}.
     *
     * @param data Eingabedaten
     * @return 64-Bit-Hash
     */
    public static long hash64(byte[] data) {
        return hash64(data, 0, data.length, 0L);
    }

    /**
     * Berechnet {@code XXH3_64bits_withSeed} über einen Ausschnitt.
     *
     * @param data   Eingabedaten
     * @param offset Startindex
     * @param length Anzahl Bytes
     * @param seed   64-Bit-Seed
     * @return 64-Bit-Hash
     */
    public static long hash64(byte[] data, int offset, int length, long seed) {
        if (offset < 0 || length < 0 || offset > data.length - length) {
            throw new IndexOutOfBoundsException("Ungültiger Bereich: offset=" + offset + ", length=" + length);
        }
        if (length <= 16) {
            return hashLen0To16(data, offset, length, seed);
        }
        if (length <= 128) {
            return hashLen17To128(data, offset, length, seed);
        }
        if (length <= 240) {
            return hashLen129To240(data, offset, length, seed);
        }
        byte[] secret = seed == 0L ? K_SECRET : customSecret(seed);
        return hashLong(data, offset, length, secret);
    }

    private static long hashLen0To16(byte[] in, int off, int len, long seed) {
        byte[] s = K_SECRET;
        if (len > 8) {
            long bitflip1 = (readLong(s, 24) ^ readLong(s, 32)) + seed;
            long bitflip2 = (readLong(s, 40) ^ readLong(s, 48)) - seed;
            long inputLo = readLong(in, off) ^ bitflip1;
            long inputHi = readLong(in, off + len - 8) ^ bitflip2;
            long acc = len + Long.reverseBytes(inputLo) + inputHi + mulFold(inputLo, inputHi);
            return avalanche(acc);
        }
        if (len >= 4) {
            long s2 = seed ^ ((long) Integer.reverseBytes((int) seed) << 32);
            long input1 = readInt(in, off);
            long input2 = readInt(in, off + len - 4);
            long bitflip = (readLong(s, 8) ^ readLong(s, 16)) - s2;
            long input64 = input2 + (input1 << 32);
            return rrmxmx(input64 ^ bitflip, len);
        }
        if (len > 0) {
            int c1 = in[off] & 0xFF;
            int c2 = in[off + (len >> 1)] & 0xFF;
            int c3 = in[off + len - 1] & 0xFF;
            long combined = ((long) c1 << 16 | (long) c2 << 24 | c3 | (long) len << 8) & 0xFFFFFFFFL;
            long bitflip = ((readInt(s, 0) ^ readInt(s, 4)) & 0xFFFFFFFFL) + seed;
            return xxh64Avalanche(combined ^ bitflip);
        }
        return xxh64Avalanche(seed ^ (readLong(s, 56) ^ readLong(s, 64)));
    }

    private static long hashLen17To128(byte[] in, int off, int len, long seed) {
        byte[] s = K_SECRET;
        long acc = len * PRIME64_1;
        if (len > 32) {
            if (len > 64) {
                if (len > 96) {
                    acc += mix16(in, off + 48, s, 96, seed);
                    acc += mix16(in, off + len - 64, s, 112, seed);
                }
                acc += mix16(in, off + 32, s, 64, seed);
                acc += mix16(in, off + len - 48, s, 80, seed);
            }
            acc += mix16(in, off + 16, s, 32, seed);
            acc += mix16(in, off + len - 32, s, 48, seed);
        }
        acc += mix16(in, off, s, 0, seed);
        acc += mix16(in, off + len - 16, s, 16, seed);
        return avalanche(acc);
    }

    private static long hashLen129To240(byte[] in, int off, int len, long seed) {
        byte[] s = K_SECRET;
        long acc = len * PRIME64_1;
        int rounds = len / 16;
        for (int i = 0; i < 8; i++) {
            acc += mix16(in, off + 16 * i, s, 16 * i, seed);
        }
        acc = avalanche(acc);
        for (int i = 8; i < rounds; i++) {
            acc += mix16(in, off + 16 * i, s, 16 * (i - 8) + MIDSIZE_STARTOFFSET, seed);
        }
        acc += mix16(in, off + len - 16, s, SECRET_SIZE_MIN - MIDSIZE_LASTOFFSET, seed);
        return avalanche(acc);
    }

    private static long hashLong(byte[] in, int off, int len, byte[] secret) {
        long[] acc = {PRIME32_3, PRIME64_1, PRIME64_2, PRIME64_3, PRIME64_4, PRIME32_2, PRIME64_5, PRIME32_1};
        int stripesPerBlock = (secret.length - STRIPE_LEN) / SECRET_CONSUME_RATE;
        int blockLen = STRIPE_LEN * stripesPerBlock;
        int blocks = (len - 1) / blockLen;
        for (int n = 0; n < blocks; n++) {
            accumulate(acc, in, off + n * blockLen, secret, stripesPerBlock);
            scramble(acc, secret, secret.length - STRIPE_LEN);
        }
        int stripes = ((len - 1) - blockLen * blocks) / STRIPE_LEN;
        accumulate(acc, in, off + blocks * blockLen, secret, stripes);
        accumulate512(acc, in, off + len - STRIPE_LEN, secret, secret.length - STRIPE_LEN - SECRET_LASTACC_START);
        long result = len * PRIME64_1;
        for (int i = 0; i < 4; i++) {
            int so = SECRET_MERGEACCS_START + 16 * i;
            result += mulFold(acc[2 * i] ^ readLong(secret, so), acc[2 * i + 1] ^ readLong(secret, so + 8));
        }
        return avalanche(result);
    }

    private static void accumulate(long[] acc, byte[] in, int off, byte[] secret, int stripes) {
        for (int n = 0; n < stripes; n++) {
            accumulate512(acc, in, off + n * STRIPE_LEN, secret, n * SECRET_CONSUME_RATE);
        }
    }

    private static void accumulate512(long[] acc, byte[] in, int off, byte[] secret, int secretOff) {
        for (int i = 0; i < 8; i++) {
            long dataVal = readLong(in, off + 8 * i);
            long dataKey = dataVal ^ readLong(secret, secretOff + 8 * i);
            acc[i ^ 1] += dataVal;
            acc[i] += (dataKey & 0xFFFFFFFFL) * (dataKey >>> 32);
        }
    }

    private static void scramble(long[] acc, byte[] secret, int secretOff) {
        for (int i = 0; i < 8; i++) {
            long a = acc[i];
            a ^= a >>> 47;
            a ^= readLong(secret, secretOff + 8 * i);
            acc[i] = a * PRIME32_1;
        }
    }

    private static byte[] customSecret(long seed) {
        byte[] secret = new byte[SECRET_SIZE];
        for (int i = 0; i < SECRET_SIZE / 16; i++) {
            writeLong(secret, 16 * i, readLong(K_SECRET, 16 * i) + seed);
            writeLong(secret, 16 * i + 8, readLong(K_SECRET, 16 * i + 8) - seed);
        }
        return secret;
    }

    private static long mix16(byte[] in, int off, byte[] secret, int secretOff, long seed) {
        long lo = readLong(in, off);
        long hi = readLong(in, off + 8);
        return mulFold(lo ^ (readLong(secret, secretOff) + seed), hi ^ (readLong(secret, secretOff + 8) - seed));
    }

    private static long mulFold(long a, long b) {
        return (a * b) ^ Math.unsignedMultiplyHigh(a, b);
    }

    private static long avalanche(long h) {
        long x = h ^ (h >>> 37);
        x *= PRIME_MX1;
        return x ^ (x >>> 32);
    }

    private static long xxh64Avalanche(long h) {
        long x = h ^ (h >>> 33);
        x *= PRIME64_2;
        x ^= x >>> 29;
        x *= PRIME64_3;
        return x ^ (x >>> 32);
    }

    private static long rrmxmx(long h, int len) {
        long x = h ^ Long.rotateLeft(h, 49) ^ Long.rotateLeft(h, 24);
        x *= PRIME_MX2;
        x ^= (x >>> 35) + len;
        x *= PRIME_MX2;
        return x ^ (x >>> 28);
    }

    private static long readLong(byte[] b, int i) {
        return (b[i] & 0xFFL) | (b[i + 1] & 0xFFL) << 8 | (b[i + 2] & 0xFFL) << 16 | (b[i + 3] & 0xFFL) << 24
                | (b[i + 4] & 0xFFL) << 32 | (b[i + 5] & 0xFFL) << 40 | (b[i + 6] & 0xFFL) << 48
                | (b[i + 7] & 0xFFL) << 56;
    }

    private static long readInt(byte[] b, int i) {
        return (b[i] & 0xFFL) | (b[i + 1] & 0xFFL) << 8 | (b[i + 2] & 0xFFL) << 16 | (b[i + 3] & 0xFFL) << 24;
    }

    private static void writeLong(byte[] b, int i, long v) {
        for (int k = 0; k < 8; k++) {
            b[i + k] = (byte) (v >>> (8 * k));
        }
    }

    private static byte[] toBytes(int[] values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = (byte) values[i];
        }
        return out;
    }
}
