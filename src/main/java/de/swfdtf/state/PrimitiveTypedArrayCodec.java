package de.swfdtf.state;

import java.nio.ByteBuffer;

/** Writes primitive arrays directly into bytes, without boxing a single element ({@code #2255}). */
public final class PrimitiveTypedArrayCodec {

    private PrimitiveTypedArrayCodec() {
    }

    /**
     * Encodes an {@code int[]}.
     *
     * @param values array
     * @return big-endian bytes
     */
    public static byte[] encode(int[] values) {
        ByteBuffer out = ByteBuffer.allocate(Math.multiplyExact(values.length, Integer.BYTES));
        out.asIntBuffer().put(values);
        return out.array();
    }

    /**
     * Encodes a {@code double[]}.
     *
     * @param values array
     * @return big-endian bytes
     */
    public static byte[] encode(double[] values) {
        ByteBuffer out = ByteBuffer.allocate(Math.multiplyExact(values.length, Double.BYTES));
        out.asDoubleBuffer().put(values);
        return out.array();
    }

    /**
     * Decodes an {@code int[]}.
     *
     * @param data encoded bytes
     * @return array
     */
    public static int[] decodeInts(byte[] data) {
        int[] values = new int[exact(data, Integer.BYTES)];
        ByteBuffer.wrap(data).asIntBuffer().get(values);
        return values;
    }

    /**
     * Decodes a {@code double[]}.
     *
     * @param data encoded bytes
     * @return array
     */
    public static double[] decodeDoubles(byte[] data) {
        double[] values = new double[exact(data, Double.BYTES)];
        ByteBuffer.wrap(data).asDoubleBuffer().get(values);
        return values;
    }

    private static int exact(byte[] data, int width) {
        if (data.length % width != 0) {
            throw new IllegalArgumentException("length is not a multiple of " + width);
        }
        return data.length / width;
    }
}
