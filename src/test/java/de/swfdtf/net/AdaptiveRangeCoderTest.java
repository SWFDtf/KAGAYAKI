package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5054}: AdaptiveRangeCoder komprimiert einen realistischen Snapshot-Datensatz verlustfrei
 * und erzielt mindestens 25 % zusätzliche Größenreduktion gegenüber reinem Bit-Packing ({@link BitStreamCodec}).
 */
class AdaptiveRangeCoderTest {

    @Test
    void reducesSnapshotDatasetSizeByAtLeast25PercentComparedToBitPacking() {
        int recordCount = 4_000;
        Random rnd = new Random(5054);
        int[] alphabets = {16, 8, 16, 32, 128, 128};
        int[][] records = new int[recordCount][alphabets.length];

        for (int i = 0; i < recordCount; i++) {
            double p0 = rnd.nextDouble();
            records[i][0] = p0 < 0.65 ? 0 : (p0 < 0.85 ? 1 : rnd.nextInt(16));
            double p1 = rnd.nextDouble();
            records[i][1] = p1 < 0.60 ? 0 : (p1 < 0.85 ? 1 : rnd.nextInt(8));
            double p2 = rnd.nextDouble();
            records[i][2] = p2 < 0.82 ? 8 : Math.max(0, Math.min(15, 8 + (int) Math.round(rnd.nextGaussian() * 2.0)));
            double p3 = rnd.nextDouble();
            records[i][3] = p3 < 0.70 ? rnd.nextInt(3) : rnd.nextInt(32);
            records[i][4] = Math.max(0, Math.min(127, 64 + (int) Math.round(rnd.nextGaussian() * 3.0)));
            records[i][5] = Math.max(0, Math.min(127, 64 + (int) Math.round(rnd.nextGaussian() * 3.0)));
        }

        // Referenz: optimales reines Bit-Packing über BitStreamCodec (4+3+4+5+7+7 = 30 Bit je Datensatz).
        BitStreamCodec bitCodec = BitStreamCodec.builder("snapshot")
                .uint("flags", 4)
                .uint("state", 3)
                .uint("hpDelta", 4)
                .uint("anim", 5)
                .uint("dx", 7)
                .uint("dy", 7)
                .build();
        BitWriter bitWriter = new BitWriter(recordCount * 8);
        BitStreamCodec.Message msg = bitCodec.newMessage();
        for (int[] r : records) {
            for (int f = 0; f < alphabets.length; f++) {
                msg.setLong(f, r[f]);
            }
            bitCodec.encode(msg, bitWriter);
        }
        int bitPackedBytes = bitWriter.finish();

        // Entropie-Kodierung mit adaptiven Feldmodellen.
        AdaptiveRangeCoder coder = new AdaptiveRangeCoder(alphabets);
        byte[] compressed = coder.encodeRecords(records);
        int[][] decoded = coder.decodeRecords(compressed, recordCount);

        assertEquals(recordCount, decoded.length);
        for (int i = 0; i < recordCount; i++) {
            assertArrayEquals(records[i], decoded[i], "Abweichung bei Datensatz " + i);
        }

        double reduction = 1.0 - (double) compressed.length / bitPackedBytes;
        assertTrue(reduction >= 0.25,
                "Erwartet >= 25 % Reduktion gegenüber Bit-Packing (" + bitPackedBytes + " B → "
                        + compressed.length + " B, Reduktion " + (reduction * 100.0) + " %)");
    }

    @Test
    void handlesRescalingUniformAndLargeAlphabetsLosslessly() {
        // Testet explizit mehrfaches Reskalieren über MAX_TOTAL hinaus und große Alphabete.
        AdaptiveRangeCoder.AdaptiveModel encSkew = new AdaptiveRangeCoder.AdaptiveModel(4, 16);
        AdaptiveRangeCoder.AdaptiveModel encLarge = new AdaptiveRangeCoder.AdaptiveModel(1024, 4);
        AdaptiveRangeCoder.Encoder encoder = new AdaptiveRangeCoder.Encoder();

        Random rnd = new Random(99);
        int count = 3_000;
        int[] skewSeq = new int[count];
        int[] largeSeq = new int[count];
        int[] uniformSeq = new int[count];
        for (int i = 0; i < count; i++) {
            skewSeq[i] = i % 50 == 0 ? rnd.nextInt(4) : 0;
            largeSeq[i] = rnd.nextDouble() < 0.8 ? rnd.nextInt(12) : rnd.nextInt(1024);
            uniformSeq[i] = rnd.nextInt(17);
            encoder.encodeSymbol(encSkew, skewSeq[i]);
            encoder.encodeSymbol(encLarge, largeSeq[i]);
            encoder.encodeUniform(uniformSeq[i], 17);
        }
        byte[] bytes = encoder.finish();

        AdaptiveRangeCoder.AdaptiveModel decSkew = new AdaptiveRangeCoder.AdaptiveModel(4, 16);
        AdaptiveRangeCoder.AdaptiveModel decLarge = new AdaptiveRangeCoder.AdaptiveModel(1024, 4);
        AdaptiveRangeCoder.Decoder decoder = new AdaptiveRangeCoder.Decoder(bytes);
        for (int i = 0; i < count; i++) {
            assertEquals(skewSeq[i], decoder.decodeSymbol(decSkew), "skew@" + i);
            assertEquals(largeSeq[i], decoder.decodeSymbol(decLarge), "large@" + i);
            assertEquals(uniformSeq[i], decoder.decodeUniform(17), "uniform@" + i);
        }
    }

    @Test
    void rejectsInvalidModelsAndClosedEncoder() {
        assertThrows(IllegalArgumentException.class, () -> new AdaptiveRangeCoder.AdaptiveModel(1));
        assertThrows(IllegalArgumentException.class, () -> new AdaptiveRangeCoder());
        AdaptiveRangeCoder.Encoder encoder = new AdaptiveRangeCoder.Encoder();
        encoder.finish();
        assertThrows(IllegalStateException.class, () -> encoder.encodeUniform(0, 2));
    }
}
