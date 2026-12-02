package de.swfdtf.state;

import java.util.Arrays;

/**
 * Argon2id (Version {@code 0x13}) nach RFC 9106 in reinem Java ({@code #2240}).
 *
 * <p>Speicherintensive Passwort-Schlüsselableitung; Spuren werden sequenziell berechnet (Ergebnis identisch zur
 * parallelen Referenz). Bei {@code t=3, m=65536 KiB} werden 64 MiB Heap belegt.</p>
 */
public final class Argon2id {

    /** Argon2-Version 1.3. */
    public static final int VERSION = 0x13;

    private static final int TYPE_ID = 2;
    private static final int BLOCK_LONGS = 128;
    private static final int BLOCK_BYTES = 1024;
    private static final int SYNC_POINTS = 4;
    private static final long MASK32 = 0xFFFFFFFFL;

    /**
     * Kostenparameter.
     *
     * @param iterations  Durchläufe {@code t} (≥ 1)
     * @param memoryKiB   Speicher {@code m} in KiB (≥ 8·p)
     * @param parallelism Spuren {@code p} (1–255)
     * @param tagLength   Ausgabelänge in Bytes (≥ 4)
     */
    public record Params(int iterations, int memoryKiB, int parallelism, int tagLength) {

        /**
         * Prüft die Parameter.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Params {
            if (iterations < 1 || parallelism < 1 || parallelism > 255 || tagLength < 4
                    || memoryKiB < 8 * parallelism) {
                throw new IllegalArgumentException("invalid Argon2id parameters");
            }
        }
    }

    private Argon2id() {
    }

    /**
     * Leitet einen Schlüssel ohne Secret und Associated Data ab.
     *
     * @param password Passwort/Passphrase
     * @param salt     Salt (≥ 8 Bytes empfohlen)
     * @param params   Kostenparameter
     * @return Tag der Länge {@code params.tagLength()}
     */
    public static byte[] hash(byte[] password, byte[] salt, Params params) {
        return hash(password, salt, new byte[0], new byte[0], params);
    }

    /**
     * Leitet einen Schlüssel vollständig nach RFC 9106 ab.
     *
     * @param password       Passwort {@code P}
     * @param salt           Salt {@code S}
     * @param secret         optionales Secret {@code K}
     * @param associatedData optionale Zusatzdaten {@code X}
     * @param params         Kostenparameter
     * @return Tag der Länge {@code params.tagLength()}
     */
    public static byte[] hash(byte[] password, byte[] salt, byte[] secret, byte[] associatedData, Params params) {
        int p = params.parallelism();
        int memoryBlocks = SYNC_POINTS * p * (params.memoryKiB() / (SYNC_POINTS * p));
        int laneLength = memoryBlocks / p;
        int segmentLength = laneLength / SYNC_POINTS;

        Blake2b h0Hasher = new Blake2b(64);
        h0Hasher.updateLe32(p).updateLe32(params.tagLength()).updateLe32(params.memoryKiB())
                .updateLe32(params.iterations()).updateLe32(VERSION).updateLe32(TYPE_ID);
        h0Hasher.updateLe32(password.length).update(password);
        h0Hasher.updateLe32(salt.length).update(salt);
        h0Hasher.updateLe32(secret.length).update(secret);
        h0Hasher.updateLe32(associatedData.length).update(associatedData);
        byte[] h0 = h0Hasher.digest();

        long[][] memory = new long[memoryBlocks][];
        byte[] seed = Arrays.copyOf(h0, 72);
        for (int lane = 0; lane < p; lane++) {
            for (int i = 0; i < 2; i++) {
                writeLe32(seed, 64, i);
                writeLe32(seed, 68, lane);
                memory[lane * laneLength + i] = bytesToBlock(variableHash(BLOCK_BYTES, seed));
            }
        }
        Context ctx = new Context(memory, p, laneLength, segmentLength, memoryBlocks, params.iterations());
        for (int pass = 0; pass < params.iterations(); pass++) {
            for (int slice = 0; slice < SYNC_POINTS; slice++) {
                for (int lane = 0; lane < p; lane++) {
                    fillSegment(ctx, pass, lane, slice);
                }
            }
        }
        long[] last = memory[laneLength - 1].clone();
        for (int lane = 1; lane < p; lane++) {
            long[] b = memory[lane * laneLength + laneLength - 1];
            for (int i = 0; i < BLOCK_LONGS; i++) {
                last[i] ^= b[i];
            }
        }
        byte[] tag = variableHash(params.tagLength(), blockToBytes(last));
        Arrays.fill(seed, (byte) 0);
        return tag;
    }

    private record Context(long[][] memory, int lanes, int laneLength, int segmentLength, int memoryBlocks,
                           int passes) {
    }

    private static void fillSegment(Context ctx, int pass, int lane, int slice) {
        boolean independent = pass == 0 && slice < SYNC_POINTS / 2;
        long[] addressBlock = null;
        long[] inputBlock = null;
        long[] zero = null;
        if (independent) {
            addressBlock = new long[BLOCK_LONGS];
            inputBlock = new long[BLOCK_LONGS];
            zero = new long[BLOCK_LONGS];
            inputBlock[0] = pass;
            inputBlock[1] = lane;
            inputBlock[2] = slice;
            inputBlock[3] = ctx.memoryBlocks();
            inputBlock[4] = ctx.passes();
            inputBlock[5] = TYPE_ID;
        }
        int start = 0;
        if (pass == 0 && slice == 0) {
            start = 2;
            if (independent) {
                nextAddresses(addressBlock, inputBlock, zero);
            }
        }
        int laneLength = ctx.laneLength();
        int currOffset = lane * laneLength + slice * ctx.segmentLength() + start;
        int prevOffset = currOffset % laneLength == 0 ? currOffset + laneLength - 1 : currOffset - 1;
        long[] scratch = new long[BLOCK_LONGS];
        long[][] memory = ctx.memory();
        for (int i = start; i < ctx.segmentLength(); i++, currOffset++, prevOffset++) {
            if (currOffset % laneLength == 1) {
                prevOffset = currOffset - 1;
            }
            long pseudoRand;
            if (independent) {
                if (i % BLOCK_LONGS == 0) {
                    nextAddresses(addressBlock, inputBlock, zero);
                }
                pseudoRand = addressBlock[i % BLOCK_LONGS];
            } else {
                pseudoRand = memory[prevOffset][0];
            }
            int refLane = (int) (((pseudoRand >>> 32) & MASK32) % ctx.lanes());
            if (pass == 0 && slice == 0) {
                refLane = lane;
            }
            int refIndex = indexAlpha(ctx, pass, slice, i, pseudoRand & MASK32, refLane == lane);
            long[] ref = memory[refLane * laneLength + refIndex];
            long[] prev = memory[prevOffset];
            long[] target = memory[currOffset];
            if (target == null) {
                target = new long[BLOCK_LONGS];
                memory[currOffset] = target;
                compress(prev, ref, target, false, scratch);
            } else {
                compress(prev, ref, target, pass > 0, scratch);
            }
        }
    }

    private static int indexAlpha(Context ctx, int pass, int slice, int index, long pseudoRand, boolean sameLane) {
        long segmentLength = ctx.segmentLength();
        long areaSize;
        if (pass == 0) {
            if (slice == 0) {
                areaSize = index - 1;
            } else if (sameLane) {
                areaSize = slice * segmentLength + index - 1;
            } else {
                areaSize = slice * segmentLength + (index == 0 ? -1 : 0);
            }
        } else if (sameLane) {
            areaSize = ctx.laneLength() - segmentLength + index - 1;
        } else {
            areaSize = ctx.laneLength() - segmentLength + (index == 0 ? -1 : 0);
        }
        long relative = (pseudoRand * pseudoRand) >>> 32;
        relative = areaSize - 1 - ((areaSize * relative) >>> 32);
        long startPosition = 0;
        if (pass != 0) {
            startPosition = slice == SYNC_POINTS - 1 ? 0 : (slice + 1) * segmentLength;
        }
        return (int) ((startPosition + relative) % ctx.laneLength());
    }

    private static void nextAddresses(long[] addressBlock, long[] inputBlock, long[] zero) {
        inputBlock[6]++;
        long[] scratch = new long[BLOCK_LONGS];
        long[] tmp = new long[BLOCK_LONGS];
        compress(zero, inputBlock, tmp, false, scratch);
        compress(zero, tmp, addressBlock, false, scratch);
    }

    /** {@code next = G(prev, ref)} bzw. {@code next ^= G(prev, ref)} (Version 1.3, ab Pass 1). */
    private static void compress(long[] prev, long[] ref, long[] next, boolean withXor, long[] r) {
        for (int i = 0; i < BLOCK_LONGS; i++) {
            r[i] = prev[i] ^ ref[i];
        }
        long[] z = r.clone();
        for (int row = 0; row < 8; row++) {
            int b = row * 16;
            permute(z, b, b + 1, b + 2, b + 3, b + 4, b + 5, b + 6, b + 7,
                    b + 8, b + 9, b + 10, b + 11, b + 12, b + 13, b + 14, b + 15);
        }
        for (int col = 0; col < 8; col++) {
            int b = col * 2;
            permute(z, b, b + 1, b + 16, b + 17, b + 32, b + 33, b + 48, b + 49,
                    b + 64, b + 65, b + 80, b + 81, b + 96, b + 97, b + 112, b + 113);
        }
        if (withXor) {
            for (int i = 0; i < BLOCK_LONGS; i++) {
                next[i] ^= z[i] ^ r[i];
            }
        } else {
            for (int i = 0; i < BLOCK_LONGS; i++) {
                next[i] = z[i] ^ r[i];
            }
        }
    }

    private static void permute(long[] w, int v0, int v1, int v2, int v3, int v4, int v5, int v6, int v7,
                                int v8, int v9, int v10, int v11, int v12, int v13, int v14, int v15) {
        gb(w, v0, v4, v8, v12);
        gb(w, v1, v5, v9, v13);
        gb(w, v2, v6, v10, v14);
        gb(w, v3, v7, v11, v15);
        gb(w, v0, v5, v10, v15);
        gb(w, v1, v6, v11, v12);
        gb(w, v2, v7, v8, v13);
        gb(w, v3, v4, v9, v14);
    }

    private static void gb(long[] w, int ia, int ib, int ic, int id) {
        long a = w[ia];
        long b = w[ib];
        long c = w[ic];
        long d = w[id];
        a = a + b + 2 * (a & MASK32) * (b & MASK32);
        d = Long.rotateRight(d ^ a, 32);
        c = c + d + 2 * (c & MASK32) * (d & MASK32);
        b = Long.rotateRight(b ^ c, 24);
        a = a + b + 2 * (a & MASK32) * (b & MASK32);
        d = Long.rotateRight(d ^ a, 16);
        c = c + d + 2 * (c & MASK32) * (d & MASK32);
        b = Long.rotateRight(b ^ c, 63);
        w[ia] = a;
        w[ib] = b;
        w[ic] = c;
        w[id] = d;
    }

    /** Variable-Länge-Hash {@code H'} aus RFC 9106 §3.3. */
    static byte[] variableHash(int length, byte[] input) {
        if (length <= 64) {
            return new Blake2b(length).updateLe32(length).update(input).digest();
        }
        byte[] out = new byte[length];
        int r = (length + 31) / 32 - 2;
        byte[] v = new Blake2b(64).updateLe32(length).update(input).digest();
        System.arraycopy(v, 0, out, 0, 32);
        for (int i = 1; i < r; i++) {
            v = Blake2b.hash(64, v);
            System.arraycopy(v, 0, out, i * 32, 32);
        }
        byte[] tail = Blake2b.hash(length - 32 * r, v);
        System.arraycopy(tail, 0, out, 32 * r, tail.length);
        return out;
    }

    private static long[] bytesToBlock(byte[] bytes) {
        long[] block = new long[BLOCK_LONGS];
        for (int i = 0; i < BLOCK_LONGS; i++) {
            long w = 0;
            for (int b = 7; b >= 0; b--) {
                w = (w << 8) | (bytes[i * 8 + b] & 0xFFL);
            }
            block[i] = w;
        }
        return block;
    }

    private static byte[] blockToBytes(long[] block) {
        byte[] out = new byte[BLOCK_BYTES];
        for (int i = 0; i < BLOCK_LONGS; i++) {
            for (int b = 0; b < 8; b++) {
                out[i * 8 + b] = (byte) (block[i] >>> (8 * b));
            }
        }
        return out;
    }

    private static void writeLe32(byte[] dst, int offset, int value) {
        for (int b = 0; b < 4; b++) {
            dst[offset + b] = (byte) (value >>> (8 * b));
        }
    }
}
