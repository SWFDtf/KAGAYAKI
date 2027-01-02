package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** One column of samples as delta-of-delta varints, deflated ({@code #2335}). */
public final class ColumnarTimeSeriesSegment {

    /** Largest number of samples a segment may claim. */
    public static final int MAX_SAMPLES = 1 << 24;

    private ColumnarTimeSeriesSegment() {
    }

    /**
     * Compresses a column.
     *
     * @param values samples
     * @return segment
     */
    public static byte[] encode(long[] values) {
        if (values.length > MAX_SAMPLES) {
            throw new IllegalArgumentException("too many samples");
        }
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        VarInt.writeUnsigned(raw, values.length);
        long previous = 0;
        long delta = 0;
        for (long value : values) {
            long next = value - previous;
            VarInt.writeUnsigned(raw, VarInt.zigzag(next - delta));
            previous = value;
            delta = next;
        }
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(raw.toByteArray());
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            while (!deflater.finished()) {
                out.write(buffer, 0, deflater.deflate(buffer));
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    /**
     * Restores a column.
     *
     * @param segment output of {@link #encode}
     * @return samples
     */
    public static long[] decode(byte[] segment) {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(segment);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            while (!inflater.finished()) {
                int n = inflater.inflate(buffer);
                if (n == 0 && !inflater.finished() || out.size() > MAX_SAMPLES * 10) {
                    throw new IllegalArgumentException("corrupt column segment");
                }
                out.write(buffer, 0, n);
            }
            ByteBuffer raw = ByteBuffer.wrap(out.toByteArray());
            long count = VarInt.readUnsigned(raw);
            if (count < 0 || count > raw.remaining()) {
                throw new IllegalArgumentException("corrupt column segment");
            }
            long[] values = new long[(int) count];
            long previous = 0;
            long delta = 0;
            for (int i = 0; i < values.length; i++) {
                delta += VarInt.unzigzag(VarInt.readUnsigned(raw));
                previous += delta;
                values[i] = previous;
            }
            return values;
        } catch (DataFormatException e) {
            throw new IllegalArgumentException("corrupt column segment", e);
        } finally {
            inflater.end();
        }
    }
}
