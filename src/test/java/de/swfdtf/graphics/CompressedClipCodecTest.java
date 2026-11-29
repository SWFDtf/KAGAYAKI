package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4824}: Varianz-Quantisierung mit Objektraum-Fehlerschwelle, Entfernen konstanter Spuren
 * und segmentiertes Random-Access-Sampling; ein prozeduraler Mocap-Testsatz (54-Bone-Humanoid, 120 Hz) komprimiert
 * mindestens 8:1 bei einem maximalen Endeffektor-Positionsfehler unter 0,5 mm.
 */
class CompressedClipCodecTest {

    @Test
    void mocapTestSetCompressesAtLeastEightToOneBelowHalfMillimeterEndEffectorError() {
        SkeletonAsset skeleton = AnimationTestData.humanoid();
        long rawTotal = 0;
        long compressedTotal = 0;
        double worst = 0;
        for (long seed = 1; seed <= 4; seed++) {
            ClipAsset clip = AnimationTestData.mocap(skeleton, 600, 120f, seed);
            CompressedClip compressed = CompressedClipCodec.compress(clip, skeleton,
                    CompressedClipCodec.Settings.defaults());
            double error = CompressedClipCodec.maxEndEffectorError(skeleton, clip, compressed);
            double ratio = (double) clip.rawByteSize() / compressed.byteSize();
            System.out.printf("Mocap %d: %d → %d Bytes (%.2f:1), max. Endeffektor-Fehler %.4f mm, "
                            + "%d konstante / %d animierte Spuren, Ø %.2f Bit%n", seed, clip.rawByteSize(),
                    compressed.byteSize(), ratio, error * 1000, compressed.constantTrackCount(),
                    compressed.animatedTrackCount(), compressed.averageBitsPerValue());
            assertTrue(error < 0.0005, "Endeffektor-Fehler " + error * 1000 + " mm");
            assertTrue(ratio >= 8.0, "Kompressionsrate " + ratio);
            assertTrue(compressed.constantTrackCount() > skeleton.boneCount() * 3,
                    "konstante Skalierungs-/Offset-Spuren müssen entfernt werden");
            rawTotal += clip.rawByteSize();
            compressedTotal += compressed.byteSize();
            worst = Math.max(worst, error);
        }
        System.out.printf("Mocap-Testsatz gesamt: %.2f:1, max. Fehler %.4f mm%n",
                (double) rawTotal / compressedTotal, worst * 1000);
    }

    @Test
    void segmentsAllowRandomAccessAndSerializationRoundTripsExactly() {
        SkeletonAsset skeleton = AnimationTestData.humanoid();
        ClipAsset clip = AnimationTestData.mocap(skeleton, 257, 60f, 9);
        CompressedClip compressed = CompressedClipCodec.compress(clip, skeleton,
                new CompressedClipCodec.Settings(0.0003f, 16, 0.1f));
        assertEquals(17, compressed.segmentCount());
        byte[] bytes = compressed.toBytes();
        CompressedClip restored = CompressedClip.fromBytes(bytes);
        assertArrayEquals(bytes, restored.toBytes());

        PoseBuffer sequential = new PoseBuffer(skeleton, 1);
        PoseBuffer random = new PoseBuffer(skeleton, 1);
        int[] frames = {256, 3, 128, 17, 0, 200, 16, 15};
        for (int frame : frames) {
            restored.sample(frame / 60f, random, 0);
            compressed.sample(frame / 60f, sequential, 0);
            for (int bone = 0; bone < skeleton.boneCount(); bone += 5) {
                for (int ch = 0; ch < PoseBuffer.FLOATS_PER_BONE; ch++) {
                    assertEquals(sequential.get(ch, 0, bone), random.get(ch, 0, bone));
                    assertEquals(clip.value(frame, bone, ch), random.get(ch, 0, bone), 0.01,
                            "Frame " + frame + " Bone " + bone + " Kanal " + ch);
                }
            }
        }
        // Zwischen-Frame-Abtastung bleibt nahe am Rohclip
        double error = 0;
        PoseBuffer raw = new PoseBuffer(skeleton, 1);
        for (float t = 0.013f; t < clip.duration(); t += 0.37f) {
            clip.sample(t, raw, 0);
            restored.sample(t, random, 0);
            for (int bone = 0; bone < skeleton.boneCount(); bone++) {
                error = Math.max(error, Math.abs(raw.get(PoseBuffer.TX, 0, bone) - random.get(PoseBuffer.TX, 0, bone)));
            }
        }
        assertTrue(error < 0.001, "Translationsfehler zwischen Frames " + error);
        assertThrows(IllegalArgumentException.class, () -> CompressedClip.fromBytes(new byte[] {1, 2, 3, 4, 5}));
    }

    @Test
    void constantClipCollapsesToConstantTracksOnly() {
        SkeletonAsset skeleton = AnimationTestData.humanoid();
        float[] bind = skeleton.bindLocalPose();
        float[] samples = new float[30 * bind.length];
        for (int f = 0; f < 30; f++) {
            System.arraycopy(bind, 0, samples, f * bind.length, bind.length);
        }
        ClipAsset still = new ClipAsset("still", skeleton.boneCount(), 30, 30f, samples);
        CompressedClip compressed = CompressedClipCodec.compress(still, skeleton,
                CompressedClipCodec.Settings.defaults());
        assertEquals(0, compressed.animatedTrackCount());
        assertEquals(skeleton.boneCount() * PoseBuffer.FLOATS_PER_BONE, compressed.constantTrackCount());
        assertTrue(still.rawByteSize() / compressed.byteSize() > 25);
        assertEquals(0.0, CompressedClipCodec.maxPositionError(skeleton, still, compressed, false), 1e-6);
    }
}
