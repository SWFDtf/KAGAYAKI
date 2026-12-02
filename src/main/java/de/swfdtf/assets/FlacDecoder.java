package de.swfdtf.assets;

import de.swfdtf.audio.AudioDecoder;

import java.io.IOException;
import java.util.Arrays;
import java.util.Objects;

/**
 * Reiner Java-Decoder für FLAC ({@code #5637}): STREAMINFO, alle Subframe-Arten (Constant, Verbatim, Fixed, LPC),
 * Rice-Residuen (beide Codierungen, Escape-Partitionen), Wasted-Bits sowie die Stereo-Zerlegungen Left/Side,
 * Side/Right und Mid/Side bei 8 bis 32 Bit Tiefe.
 *
 * <p>Die CRC-8/CRC-16-Prüfsummen der Frames und der MD5 aus STREAMINFO werden nicht ausgewertet; Beschädigungen
 * fallen über Sync-, Längen- und Plausibilitätsprüfungen auf. Streams ohne Gesamtlänge in STREAMINFO werden
 * abgewiesen.</p>
 */
public final class FlacDecoder {

    private static final int[] RATES = {0, 88200, 176400, 192000, 8000, 16000, 22050, 24000, 32000, 44100, 48000,
        96000};
    private static final int[] DEPTHS = {0, 8, 12, -1, 16, 20, 24, 32};
    private static final long MAX_SAMPLES = 1L << 29;

    private final byte[] data;
    private long bitPos;
    private int streamRate;
    private int streamDepth;
    private int streamChannels;
    private long totalFrames;

    private FlacDecoder(byte[] data) {
        this.data = data;
    }

    /**
     * Prüft die FLAC-Signatur.
     *
     * @param bytes Dateiinhalt
     * @return {@code true} bei Magic {@code fLaC}
     */
    public static boolean isFlac(byte[] bytes) {
        return bytes != null && bytes.length >= 4 && bytes[0] == 'f' && bytes[1] == 'L' && bytes[2] == 'a'
                && bytes[3] == 'C';
    }

    /**
     * Dekodiert eine FLAC-Datei vollständig.
     *
     * @param flac Dateiinhalt
     * @return dekodiertes Audio (Float und PCM16 interleaved)
     * @throws IOException bei ungültigen oder nicht unterstützten Daten
     */
    public static AudioDecoder.DecodedAudio decode(byte[] flac) throws IOException {
        Objects.requireNonNull(flac, "flac");
        if (!isFlac(flac)) {
            throw new IOException("Keine FLAC-Datei (Magic 'fLaC' fehlt)");
        }
        try {
            return new FlacDecoder(flac).run();
        } catch (ArrayIndexOutOfBoundsException | IllegalArgumentException e) {
            throw new IOException("FLAC-Daten beschädigt oder abgeschnitten: " + e.getMessage(), e);
        }
    }

    private AudioDecoder.DecodedAudio run() throws IOException {
        bitPos = 32;
        boolean last = false;
        boolean haveInfo = false;
        while (!last) {
            last = bits(1) == 1;
            int type = (int) bits(7);
            int length = (int) bits(24);
            long end = bitPos + 8L * length;
            if (type == 0) {
                bits(16);
                bits(16);
                bits(24);
                bits(24);
                streamRate = (int) bits(20);
                streamChannels = (int) bits(3) + 1;
                streamDepth = (int) bits(5) + 1;
                totalFrames = bits(36);
                haveInfo = true;
            } else if (type == 127) {
                throw new IOException("Ungültiger FLAC-Metadatenblocktyp 127");
            }
            bitPos = end;
        }
        if (!haveInfo) {
            throw new IOException("FLAC ohne STREAMINFO");
        }
        if (streamRate <= 0 || totalFrames == 0 || totalFrames * streamChannels > MAX_SAMPLES) {
            throw new IOException("FLAC-Parameter ungültig oder zu groß: rate=" + streamRate
                    + " frames=" + totalFrames);
        }
        int channels = streamChannels;
        float[] out = new float[(int) (totalFrames * channels)];
        int written = 0;
        while (bitPos + 16 <= 8L * data.length) {
            if (!aligned() || (bits(14) != 0x3FFE)) {
                throw new IOException("FLAC-Frame-Sync nicht gefunden bei Byte " + (bitPos / 8));
            }
            written = decodeFrame(out, written, channels);
            alignToByte();
            bits(16);
            if (written >= out.length) {
                break;
            }
        }
        if (written != out.length) {
            throw new IOException("FLAC enthält " + (written / channels) + " statt " + totalFrames + " Frames");
        }
        short[] pcm = AudioDecoder.floatToPcm16(out);
        return new AudioDecoder.DecodedAudio(out, pcm, channels, streamRate, (double) (out.length / channels)
                / streamRate);
    }

    private int decodeFrame(float[] out, int written, int channels) throws IOException {
        bits(1);
        bits(1);
        int sizeCode = (int) bits(4);
        int rateCode = (int) bits(4);
        int assignment = (int) bits(4);
        int depthCode = (int) bits(3);
        bits(1);
        long number = bits(8);
        int extra = number >= 0xFC ? 5 : number >= 0xF8 ? 4 : number >= 0xF0 ? 3 : number >= 0xE0 ? 2
                : number >= 0xC0 ? 1 : 0;
        if (number >= 0xFE) {
            throw new IOException("Ungültige UTF-8-Frame-Nummer");
        }
        for (int i = 0; i < extra; i++) {
            bits(8);
        }
        int blockSize;
        if (sizeCode == 0) {
            throw new IOException("Reservierter Blockgrößen-Code");
        } else if (sizeCode == 1) {
            blockSize = 192;
        } else if (sizeCode <= 5) {
            blockSize = 576 << (sizeCode - 2);
        } else if (sizeCode == 6) {
            blockSize = (int) bits(8) + 1;
        } else if (sizeCode == 7) {
            blockSize = (int) bits(16) + 1;
        } else {
            blockSize = 256 << (sizeCode - 8);
        }
        int rate = streamRate;
        if (rateCode >= 1 && rateCode <= 11) {
            rate = RATES[rateCode];
        } else if (rateCode == 12) {
            rate = (int) bits(8) * 1000;
        } else if (rateCode == 13) {
            rate = (int) bits(16);
        } else if (rateCode == 14) {
            rate = (int) bits(16) * 10;
        } else if (rateCode == 15) {
            throw new IOException("Ungültiger Abtastraten-Code");
        }
        if (rate != streamRate) {
            throw new IOException("Wechselnde Abtastrate im FLAC-Strom wird nicht unterstützt");
        }
        int depth = depthCode == 0 ? streamDepth : DEPTHS[depthCode];
        if (depth <= 0) {
            throw new IOException("Reservierte Bit-Tiefe");
        }
        bits(8);
        int frameChannels = assignment < 8 ? assignment + 1 : 2;
        if (frameChannels != channels) {
            throw new IOException("Kanalzahl wechselt im FLAC-Strom");
        }
        if ((long) written + (long) blockSize * channels > out.length) {
            throw new IOException("FLAC enthält mehr Samples als STREAMINFO angibt");
        }
        int[][] samples = new int[channels][blockSize];
        for (int c = 0; c < channels; c++) {
            int subDepth = depth;
            if ((assignment == 8 && c == 1) || (assignment == 9 && c == 0) || (assignment == 10 && c == 1)) {
                subDepth++;
            }
            decodeSubframe(samples[c], blockSize, subDepth);
        }
        if (assignment == 8) {
            for (int i = 0; i < blockSize; i++) {
                samples[1][i] = samples[0][i] - samples[1][i];
            }
        } else if (assignment == 9) {
            for (int i = 0; i < blockSize; i++) {
                samples[0][i] = samples[0][i] + samples[1][i];
            }
        } else if (assignment == 10) {
            for (int i = 0; i < blockSize; i++) {
                int side = samples[1][i];
                int mid = (samples[0][i] << 1) | (side & 1);
                samples[0][i] = (mid + side) >> 1;
                samples[1][i] = (mid - side) >> 1;
            }
        }
        double scale = 1.0 / (double) (1L << (depth - 1));
        int index = written;
        for (int i = 0; i < blockSize; i++) {
            for (int c = 0; c < channels; c++) {
                out[index++] = (float) (samples[c][i] * scale);
            }
        }
        return index;
    }

    private void decodeSubframe(int[] out, int blockSize, int depth) throws IOException {
        if (bits(1) != 0) {
            throw new IOException("Subframe-Padding-Bit gesetzt");
        }
        int type = (int) bits(6);
        int wasted = 0;
        if (bits(1) == 1) {
            wasted = 1;
            while (bits(1) == 0) {
                wasted++;
            }
        }
        int effective = depth - wasted;
        if (type == 0) {
            int value = (int) signed(effective);
            Arrays.fill(out, value);
        } else if (type == 1) {
            for (int i = 0; i < blockSize; i++) {
                out[i] = (int) signed(effective);
            }
        } else if (type >= 8 && type <= 12) {
            int order = type - 8;
            for (int i = 0; i < order; i++) {
                out[i] = (int) signed(effective);
            }
            residual(out, blockSize, order);
            for (int i = order; i < blockSize; i++) {
                long pred = switch (order) {
                    case 0 -> 0;
                    case 1 -> out[i - 1];
                    case 2 -> 2L * out[i - 1] - out[i - 2];
                    case 3 -> 3L * out[i - 1] - 3L * out[i - 2] + out[i - 3];
                    default -> 4L * out[i - 1] - 6L * out[i - 2] + 4L * out[i - 3] - out[i - 4];
                };
                out[i] = (int) (out[i] + pred);
            }
        } else if (type >= 32) {
            int order = (type & 31) + 1;
            for (int i = 0; i < order; i++) {
                out[i] = (int) signed(effective);
            }
            int precision = (int) bits(4) + 1;
            if (precision == 16) {
                throw new IOException("Ungültige LPC-Präzision");
            }
            int shift = (int) signed(5);
            if (shift < 0) {
                throw new IOException("Negative LPC-Verschiebung");
            }
            int[] coeffs = new int[order];
            for (int i = 0; i < order; i++) {
                coeffs[i] = (int) signed(precision);
            }
            residual(out, blockSize, order);
            for (int i = order; i < blockSize; i++) {
                long sum = 0;
                for (int j = 0; j < order; j++) {
                    sum += (long) coeffs[j] * out[i - 1 - j];
                }
                out[i] = (int) (out[i] + (sum >> shift));
            }
        } else {
            throw new IOException("Reservierter Subframe-Typ " + type);
        }
        if (wasted > 0) {
            for (int i = 0; i < blockSize; i++) {
                out[i] <<= wasted;
            }
        }
    }

    private void residual(int[] out, int blockSize, int predictorOrder) throws IOException {
        int method = (int) bits(2);
        if (method > 1) {
            throw new IOException("Reservierte Residuen-Codierung " + method);
        }
        int paramBits = method == 0 ? 4 : 5;
        int escape = method == 0 ? 15 : 31;
        int partitionOrder = (int) bits(4);
        int partitions = 1 << partitionOrder;
        if ((blockSize >> partitionOrder) < predictorOrder || (blockSize & (partitions - 1)) != 0) {
            throw new IOException("Ungültige Residuen-Partitionierung");
        }
        int index = predictorOrder;
        for (int p = 0; p < partitions; p++) {
            int count = (blockSize >> partitionOrder) - (p == 0 ? predictorOrder : 0);
            int param = (int) bits(paramBits);
            if (param == escape) {
                int width = (int) bits(5);
                for (int i = 0; i < count; i++) {
                    out[index++] = width == 0 ? 0 : (int) signed(width);
                }
            } else {
                for (int i = 0; i < count; i++) {
                    long quotient = 0;
                    while (bits(1) == 0) {
                        quotient++;
                        if (quotient > (1L << 24)) {
                            throw new IOException("Rice-Quotient unplausibel");
                        }
                    }
                    long folded = (quotient << param) | (param == 0 ? 0 : bits(param));
                    out[index++] = (int) ((folded >>> 1) ^ -(folded & 1));
                }
            }
        }
    }

    private boolean aligned() {
        return (bitPos & 7) == 0;
    }

    private void alignToByte() {
        bitPos = (bitPos + 7) & ~7L;
    }

    private long signed(int width) {
        long v = bits(width);
        return width == 0 ? 0 : (v << (64 - width)) >> (64 - width);
    }

    private long bits(int count) {
        if (bitPos + count > 8L * data.length) {
            throw new IllegalArgumentException("Dateiende");
        }
        long value = 0;
        int remaining = count;
        while (remaining > 0) {
            int byteIndex = (int) (bitPos >>> 3);
            int offset = (int) (bitPos & 7);
            int take = Math.min(8 - offset, remaining);
            int chunk = ((data[byteIndex] & 0xFF) >>> (8 - offset - take)) & ((1 << take) - 1);
            value = (value << take) | chunk;
            bitPos += take;
            remaining -= take;
        }
        return value;
    }
}
