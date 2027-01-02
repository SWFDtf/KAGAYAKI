package de.swfdtf.core;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/**
 * Packt Eingabe-Frames verlustfrei ({@code #2494}): unveränderte Frames als Lauflänge, danach Deflate. Zstd wird nicht
 * verwendet, weil dafür eine neue Bibliothek nötig wäre.
 */
public final class InputStreamCompressor {

    private InputStreamCompressor() {
    }

    /**
     * Packt aufeinanderfolgende Frames.
     *
     * @param frames Frames mit lückenlos steigendem Tick
     * @return komprimierte Bytes
     */
    public static byte[] compress(List<InputFrameSnapshot> frames) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new DeflaterOutputStream(bytes))) {
            out.writeInt(frames.size());
            out.writeLong(frames.isEmpty() ? 0L : frames.get(0).tick());
            int i = 0;
            while (i < frames.size()) {
                InputFrameSnapshot first = frames.get(i);
                short[] axes = first.axes();
                int run = 1;
                while (i + run < frames.size() && frames.get(i + run).buttonMask() == first.buttonMask()
                        && Arrays.equals(frames.get(i + run).axes(), axes)) {
                    run++;
                }
                out.writeInt(run);
                out.writeLong(first.buttonMask());
                out.writeByte(axes.length);
                for (short axis : axes) {
                    out.writeShort(axis);
                }
                i += run;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Entpackt Frames.
     *
     * @param data Ergebnis von {@link #compress(List)}
     * @return Frames
     */
    public static List<InputFrameSnapshot> decompress(byte[] data) {
        List<InputFrameSnapshot> frames = new ArrayList<>();
        try (DataInputStream in = new DataInputStream(new InflaterInputStream(
                new java.io.ByteArrayInputStream(data)))) {
            int count = in.readInt();
            long tick = in.readLong();
            while (frames.size() < count) {
                int run = in.readInt();
                long mask = in.readLong();
                short[] axes = new short[in.readUnsignedByte()];
                for (int a = 0; a < axes.length; a++) {
                    axes[a] = in.readShort();
                }
                if (run <= 0 || run > count - frames.size()) {
                    throw new IllegalArgumentException("Beschädigte Lauflänge: " + run);
                }
                for (int r = 0; r < run; r++) {
                    frames.add(InputFrameSnapshot.of(tick++, mask, axes));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return frames;
    }
}
