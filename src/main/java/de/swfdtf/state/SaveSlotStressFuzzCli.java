package de.swfdtf.state;

import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Map;
import java.util.Random;
import java.util.zip.CRC32C;

/**
 * Feeds damaged save images to {@link KStateV2Codec}; only {@link CorruptSaveHeaderException} may come out
 * ({@code #2394}). Command line: {@code [inputs] [seed]}.
 */
public final class SaveSlotStressFuzzCli {

    private static final int HEADER = 64;

    private SaveSlotStressFuzzCli() {
    }

    /**
     * Damages one image. Half of the results get valid checksums again, so that the parser itself is reached.
     *
     * @param valid  intact image
     * @param random source
     * @return damaged copy
     */
    public static byte[] damage(byte[] valid, Random random) {
        byte[] data = valid.clone();
        switch (random.nextInt(4)) {
            case 0 -> data = Arrays.copyOf(data, random.nextInt(data.length));
            case 1 -> data[random.nextInt(data.length)] ^= (byte) (1 << random.nextInt(8));
            case 2 -> {
                // endless or huge varint / length field
                int at = HEADER + random.nextInt(data.length - HEADER);
                int count = 1 + random.nextInt(11);
                Arrays.fill(data, at, Math.min(data.length, at + count), (byte) 0xFF);
            }
            default -> {
                for (int i = random.nextInt(8); i >= 0; i--) {
                    data[random.nextInt(data.length)] = (byte) random.nextInt();
                }
            }
        }
        if (data.length >= HEADER && random.nextBoolean()) {
            repairChecksums(data, random);
        }
        return data;
    }

    private static void repairChecksums(byte[] data, Random random) {
        ByteBuffer buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        if (random.nextInt(8) == 0) {
            buffer.putInt(16, random.nextBoolean() ? Integer.MAX_VALUE : random.nextInt());
        }
        int length = buffer.getInt(20);
        CRC32C crc = new CRC32C();
        if (length >= 0 && length <= data.length - HEADER) {
            crc.update(data, HEADER, length);
            buffer.putInt(24, (int) crc.getValue());
        }
        crc.reset();
        crc.update(data, 0, HEADER - 4);
        buffer.putInt(HEADER - 4, (int) crc.getValue());
    }

    /**
     * Command line without {@code System.exit}.
     *
     * @param args number of inputs and seed, both optional
     * @param out  report
     * @return 0 if only controlled exceptions occurred, else 1
     */
    public static int run(String[] args, PrintStream out) {
        int inputs = args.length > 0 ? Integer.parseInt(args[0]) : 10_000;
        Random random = new Random(args.length > 1 ? Long.parseLong(args[1]) : 0);
        KStateV2Codec codec = new KStateV2Codec();
        byte[] valid = codec.encode(Map.of("chapter", "prolog", "gold", 120L, "seen", true, "blob", new byte[90]));
        int rejected = 0;
        for (int i = 0; i < inputs; i++) {
            try {
                codec.decode(damage(valid, random));
            } catch (CorruptSaveHeaderException expected) {
                rejected++;
            } catch (RuntimeException | OutOfMemoryError | StackOverflowError unexpected) {
                out.println("input " + i + ": " + unexpected);
                return 1;
            }
        }
        out.println(inputs + " damaged inputs, " + rejected + " rejected, no uncontrolled error");
        return 0;
    }

    /**
     * Process entry.
     *
     * @param args see {@link #run}
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out));
    }
}
