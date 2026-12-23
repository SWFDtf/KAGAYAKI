package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Objects;

/**
 * Frame-genauer Replay-Track für Kamera-Posen, Blend-Gewichte und Licht-Zustände ({@code #1706}).
 *
 * <p>Jeder Frame besteht aus einer Kamerapose (16 Floats, spaltenweise 4×4), {@code blendChannels} Blend-Gewichten
 * und {@code lightFloats} Floats Licht-Zustand. Alle Werte werden als rohe IEEE-754-Bits gespeichert, daher sind
 * Checksummen über Speichern und Laden hinweg stabil. {@link #checksum(int)} hasht die Zustandsbits eines Frames
 * (XXH3-64); {@link #pixelChecksum(int, int, int)} rasterisiert den Frame headless über
 * {@link SoftwareRasterizer} und hasht die Pixel.</p>
 *
 * <p>Nicht thread-sicher.</p>
 */
public final class ReplayTrack {

    /** Floats der Kamerapose je Frame. */
    public static final int POSE_FLOATS = 16;

    private static final String SCHEMA_TAG = "replay-track";
    private static final int SCHEMA_VERSION = 1;

    private final int blendChannels;
    private final int lightFloats;
    private final int frameFloats;
    private float[] data = new float[0];
    private int frameCount;

    /**
     * Ein aufgelöster Frame mit Kopien aller Werte.
     *
     * @param pose   Kamerapose (16 Floats)
     * @param blend  Blend-Gewichte
     * @param lights Licht-Zustand
     */
    public record Frame(float[] pose, float[] blend, float[] lights) {

        /**
         * Kopiert die Arrays.
         *
         * @param pose   Kamerapose
         * @param blend  Blend-Gewichte
         * @param lights Licht-Zustand
         */
        public Frame {
            pose = pose.clone();
            blend = blend.clone();
            lights = lights.clone();
        }

        /**
         * Liefert eine Kopie der Kamerapose.
         *
         * @return Pose (16 Floats)
         */
        @Override
        public float[] pose() {
            return pose.clone();
        }

        /**
         * Liefert eine Kopie der Blend-Gewichte.
         *
         * @return Blend-Gewichte
         */
        @Override
        public float[] blend() {
            return blend.clone();
        }

        /**
         * Liefert eine Kopie des Licht-Zustands.
         *
         * @return Licht-Zustand
         */
        @Override
        public float[] lights() {
            return lights.clone();
        }
    }

    /**
     * Erzeugt einen leeren Track.
     *
     * @param blendChannels Anzahl Blend-Gewichte je Frame
     * @param lightFloats   Floats Licht-Zustand je Frame
     * @throws IllegalArgumentException wenn ein Wert negativ ist
     */
    public ReplayTrack(int blendChannels, int lightFloats) {
        if (blendChannels < 0 || lightFloats < 0) {
            throw new IllegalArgumentException("channel counts must be >= 0");
        }
        this.blendChannels = blendChannels;
        this.lightFloats = lightFloats;
        this.frameFloats = POSE_FLOATS + blendChannels + lightFloats;
    }

    /**
     * Hängt einen Frame an.
     *
     * @param pose   Kamerapose (16 Floats)
     * @param blend  Blend-Gewichte ({@code blendChannels} Floats)
     * @param lights Licht-Zustand ({@code lightFloats} Floats)
     * @throws NullPointerException     wenn ein Argument {@code null} ist
     * @throws IllegalArgumentException wenn eine Länge nicht passt
     */
    public void record(float[] pose, float[] blend, float[] lights) {
        Objects.requireNonNull(pose, "pose");
        Objects.requireNonNull(blend, "blend");
        Objects.requireNonNull(lights, "lights");
        if (pose.length != POSE_FLOATS || blend.length != blendChannels || lights.length != lightFloats) {
            throw new IllegalArgumentException("frame layout mismatch");
        }
        int needed = (frameCount + 1) * frameFloats;
        if (needed > data.length) {
            data = Arrays.copyOf(data, Math.max(needed, data.length * 2));
        }
        int offset = frameCount * frameFloats;
        System.arraycopy(pose, 0, data, offset, POSE_FLOATS);
        System.arraycopy(blend, 0, data, offset + POSE_FLOATS, blendChannels);
        System.arraycopy(lights, 0, data, offset + POSE_FLOATS + blendChannels, lightFloats);
        frameCount++;
    }

    /**
     * Liefert die Anzahl Frames.
     *
     * @return Frame-Anzahl
     */
    public int frameCount() {
        return frameCount;
    }

    /**
     * Liefert einen Frame als Kopie.
     *
     * @param index Frame-Index
     * @return Frame
     * @throws IndexOutOfBoundsException wenn {@code index} außerhalb liegt
     */
    public Frame frame(int index) {
        checkIndex(index);
        int offset = index * frameFloats;
        float[] pose = Arrays.copyOfRange(data, offset, offset + POSE_FLOATS);
        float[] blend = Arrays.copyOfRange(data, offset + POSE_FLOATS, offset + POSE_FLOATS + blendChannels);
        float[] lights = Arrays.copyOfRange(data, offset + POSE_FLOATS + blendChannels, offset + frameFloats);
        return new Frame(pose, blend, lights);
    }

    /**
     * Berechnet die Zustands-Checksumme eines Frames über die rohen Float-Bits.
     *
     * @param index Frame-Index
     * @return XXH3-64
     * @throws IndexOutOfBoundsException wenn {@code index} außerhalb liegt
     */
    public long checksum(int index) {
        checkIndex(index);
        ByteBuffer buffer = ByteBuffer.allocate(frameFloats * Float.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        int offset = index * frameFloats;
        for (int i = 0; i < frameFloats; i++) {
            buffer.putInt(Float.floatToRawIntBits(data[offset + i]));
        }
        return Xxh3.hash64(buffer.array());
    }

    /**
     * Spielt den gesamten Track ab und liefert die Zustands-Checksumme jedes Frames.
     *
     * @return Checksummen in Frame-Reihenfolge
     */
    public long[] playChecksums() {
        long[] out = new long[frameCount];
        for (int i = 0; i < frameCount; i++) {
            out[i] = checksum(i);
        }
        return out;
    }

    /**
     * Rasterisiert einen Frame headless und liefert die Checksumme der RGBA8-Pixel. Die Kamerapose projiziert ein
     * Einheitsquadrat in den Clip-Raum; Blend-Gewichte 0 bis 2 färben es.
     *
     * @param index  Frame-Index
     * @param width  Bildbreite in Pixeln
     * @param height Bildhöhe in Pixeln
     * @return XXH3-64 über die Pixel
     * @throws IndexOutOfBoundsException wenn {@code index} außerhalb liegt
     */
    public long pixelChecksum(int index, int width, int height) {
        Frame frame = frame(index);
        float[] p = frame.pose();
        float[] blend = frame.blend();
        float r = blend.length > 0 ? clamp01(blend[0]) : 0f;
        float g = blend.length > 1 ? clamp01(blend[1]) : 0f;
        float b = blend.length > 2 ? clamp01(blend[2]) : 0f;
        float[][] corners = {{-0.5f, -0.5f}, {0.5f, -0.5f}, {0.5f, 0.5f}, {-0.5f, 0.5f}};
        float[] verts = new float[6 * 6];
        int[] order = {0, 1, 2, 0, 2, 3};
        for (int v = 0; v < 6; v++) {
            float[] c = corners[order[v]];
            // Spaltenweise Pose, nur 2D-Projektion (w = 1): x' = m[0]·x + m[4]·y + m[12], y' = m[1]·x + m[5]·y + m[13].
            verts[v * 6] = p[0] * c[0] + p[4] * c[1] + p[12];
            verts[v * 6 + 1] = p[1] * c[0] + p[5] * c[1] + p[13];
            verts[v * 6 + 2] = r;
            verts[v * 6 + 3] = g;
            verts[v * 6 + 4] = b;
            verts[v * 6 + 5] = 1f;
        }
        RenderCommandBuffer buffer = new RenderCommandBuffer()
                .clear(0f, 0f, 0f, 1f)
                .blend(RenderBlendMode.REPLACE)
                .drawTriangles(verts);
        RenderTarget target = new RenderTarget(width, height, RenderTargetFormat.RGBA8);
        new SoftwareRasterizer(false).execute(buffer, target);
        return Xxh3.hash64(target.toRgba8());
    }

    /**
     * Serialisiert den Track im portablen Binärformat (rohe Float-Bits).
     *
     * @return Binärdaten
     */
    public byte[] toBytes() {
        PortableBinaryWriter writer = new PortableBinaryWriter(SCHEMA_TAG, SCHEMA_VERSION);
        writer.writeI32(blendChannels).writeI32(lightFloats).writeI32(frameCount);
        for (int i = 0; i < frameCount * frameFloats; i++) {
            writer.writeI32(Float.floatToRawIntBits(data[i]));
        }
        return writer.toByteArray();
    }

    /**
     * Liest einen Track aus Binärdaten.
     *
     * @param bytes Binärdaten aus {@link #toBytes()}
     * @return Track
     * @throws SaveCorruptionException wenn das Schema, der Header oder die Länge nicht passt
     */
    public static ReplayTrack fromBytes(byte[] bytes) {
        PortableBinaryReader reader = new PortableBinaryReader(bytes);
        if (!SCHEMA_TAG.equals(reader.schemaTag()) || reader.schemaVersion() != SCHEMA_VERSION) {
            throw new SaveCorruptionException("unknown replay track schema");
        }
        int blend = reader.readI32();
        int light = reader.readI32();
        int frames = reader.readI32();
        if (blend < 0 || light < 0 || frames < 0) {
            throw new SaveCorruptionException("corrupt replay track header");
        }
        ReplayTrack track = new ReplayTrack(blend, light);
        long bytesNeeded = (long) frames * track.frameFloats * Integer.BYTES;
        if (reader.remaining() < bytesNeeded) {
            throw new SaveCorruptionException("truncated replay track");
        }
        int floats = frames * track.frameFloats;
        track.data = new float[floats];
        for (int i = 0; i < floats; i++) {
            track.data[i] = Float.intBitsToFloat(reader.readI32());
        }
        track.frameCount = frames;
        return track;
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= frameCount) {
            throw new IndexOutOfBoundsException("frame " + index + " outside [0, " + frameCount + ")");
        }
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
