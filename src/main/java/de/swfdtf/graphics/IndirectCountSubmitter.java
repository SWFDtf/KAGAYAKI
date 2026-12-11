package de.swfdtf.graphics;

import java.nio.ByteBuffer;

/**
 * Reicht vom Culling erzeugte Draw-Listen mit genau einem Indirect-Count-Aufruf je Material-Bucket ein
 * ({@code #4651}).
 *
 * <p>Puffer-Layout wie bei {@code vkCmdDrawIndexedIndirectCount}: je Bucket ein fester Bereich aus
 * {@code VkDrawIndexedIndirectCommand}s (5 × 32 Bit) und ein 32-Bit-Zähler. Das Culling schreibt beides; der
 * Submitter kennt nur Offsets und Kapazitäten und liest die Puffer nie (kein CPU-Readback).</p>
 *
 * <p>Das Projekt hat keine Vulkan-Anbindung: {@link Backend} ist die Schnittstelle dafür, {@link #cullReference}
 * die headless Referenz des Compute-Culling-Passes und {@link GlInstancedBucketBackend} der OpenGL-4.1-Ersatz.</p>
 */
public final class IndirectCountSubmitter {

    /** Bytes je {@code VkDrawIndexedIndirectCommand}. */
    public static final int COMMAND_BYTES = 5 * Integer.BYTES;

    /** Grafik-Backend. */
    public interface Backend {
        /**
         * Bindet Pipeline und Deskriptoren eines Buckets.
         *
         * @param bucket Material-Bucket
         */
        void bindMaterial(int bucket);

        /**
         * Entspricht {@code vkCmdDrawIndexedIndirectCount}.
         *
         * @param commandByteOffset Offset der Commands des Buckets
         * @param countByteOffset Offset des Zählers
         * @param maxDrawCount Kapazität des Buckets
         * @param stride Abstand der Commands in Bytes
         */
        void drawIndexedIndirectCount(long commandByteOffset, long countByteOffset, int maxDrawCount, int stride);
    }

    private final int[] first;

    /**
     * Legt die festen Bucket-Bereiche an.
     *
     * @param bucketCapacities maximale Objekte je Material-Bucket (jeweils ≥ 0)
     * @throws IllegalArgumentException bei negativer Kapazität
     */
    public IndirectCountSubmitter(int[] bucketCapacities) {
        this.first = new int[bucketCapacities.length + 1];
        for (int b = 0; b < bucketCapacities.length; b++) {
            if (bucketCapacities[b] < 0) {
                throw new IllegalArgumentException("Negative Kapazität");
            }
            first[b + 1] = Math.addExact(first[b], bucketCapacities[b]);
        }
    }

    /**
     * Erster Command-Slot eines Buckets.
     *
     * @param bucket Bucket
     * @return Slot-Index
     */
    public int firstSlot(int bucket) {
        return first[bucket];
    }

    /**
     * Größe des Command-Puffers.
     *
     * @return Bytes
     */
    public int commandBufferBytes() {
        return Math.multiplyExact(first[first.length - 1], COMMAND_BYTES);
    }

    /**
     * Größe des Zähler-Puffers.
     *
     * @return Bytes
     */
    public int countBufferBytes() {
        return (first.length - 1) * Integer.BYTES;
    }

    /**
     * Reicht je Bucket mit Kapazität &gt; 0 genau einen Draw ein.
     *
     * @param backend Backend
     * @return Anzahl der Draw-Aufrufe
     */
    public int submit(Backend backend) {
        int calls = 0;
        for (int b = 0; b + 1 < first.length; b++) {
            int capacity = first[b + 1] - first[b];
            if (capacity > 0) {
                backend.bindMaterial(b);
                backend.drawIndexedIndirectCount((long) first[b] * COMMAND_BYTES, (long) b * Integer.BYTES, capacity,
                        COMMAND_BYTES);
                calls++;
            }
        }
        return calls;
    }

    /**
     * Headless Referenz des Culling-Passes: Kugel-gegen-Frustum, schreibt je sichtbarem Objekt ein Command
     * ({@code instanceCount = 1}, {@code firstInstance =} Objektindex) und die Zähler.
     *
     * @param spheres {@code x, y, z, radius} je Objekt
     * @param bucketOf Bucket je Objekt
     * @param planes Ebenen {@code nx, ny, nz, d} (innen: {@code n·p + d ≥ -radius})
     * @param indexCount Indizes je Mesh
     * @param commands Command-Puffer mit {@link #commandBufferBytes()} Bytes
     * @param counts Zähler-Puffer mit {@link #countBufferBytes()} Bytes
     * @throws IllegalStateException wenn ein Bucket mehr sichtbare Objekte als Kapazität erhält
     */
    public void cullReference(float[] spheres, int[] bucketOf, float[] planes, int indexCount, ByteBuffer commands,
                              ByteBuffer counts) {
        int[] written = new int[first.length - 1];
        for (int i = 0; i < bucketOf.length; i++) {
            if (!visible(spheres, i * 4, planes)) {
                continue;
            }
            int b = bucketOf[i];
            int slot = first[b] + written[b]++;
            if (slot >= first[b + 1]) {
                throw new IllegalStateException("Bucket " + b + " übergelaufen");
            }
            int at = slot * COMMAND_BYTES;
            commands.putInt(at, indexCount);
            commands.putInt(at + 4, 1);
            commands.putInt(at + 8, 0);
            commands.putInt(at + 12, 0);
            commands.putInt(at + 16, i);
        }
        for (int b = 0; b < written.length; b++) {
            counts.putInt(b * Integer.BYTES, written[b]);
        }
    }

    private static boolean visible(float[] s, int o, float[] planes) {
        for (int p = 0; p < planes.length; p += 4) {
            if (planes[p] * s[o] + planes[p + 1] * s[o + 1] + planes[p + 2] * s[o + 2] + planes[p + 3] < -s[o + 3]) {
                return false;
            }
        }
        return true;
    }
}
