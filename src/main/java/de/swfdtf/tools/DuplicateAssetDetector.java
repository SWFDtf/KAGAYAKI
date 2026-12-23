package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.graphics.TextureManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Erkennt nahezu identische Bilder (dHash, 256 Bit) und neu kodierte WAV/OGG-Duplikate (Hüllkurven-
 * Fingerprint) über Hamming-Distanzen ({@code #1313}).
 */
public final class DuplicateAssetDetector {

    /** Mindest-Ähnlichkeit eines gemeldeten Paars. */
    public static final double THRESHOLD = 0.95;

    private static final int HASH_SIDE = 16;
    private static final int AUDIO_BITS = 256;
    private static final double MAX_DURATION_DIFFERENCE_SECONDS = 0.2;

    /**
     * Ein gemeldetes Dubletten-Paar.
     *
     * @param first      erste Datei
     * @param second     zweite Datei
     * @param similarity Ähnlichkeit in {@code [0, 1]}
     */
    public record Duplicate(Path first, Path second, double similarity) {
    }

    private record Print(Path file, boolean audio, BitSet bits, double duration) {
    }

    /** Erzeugt den Detektor. */
    public DuplicateAssetDetector() {
    }

    /**
     * Vergleicht alle Bilder und alle Audiodateien paarweise; andere Endungen werden ignoriert.
     *
     * @param files Assets aus dem Katalog
     * @return Paare mit Ähnlichkeit ab {@link #THRESHOLD}
     * @throws IOException bei Lese- oder Dekodierfehlern
     */
    public List<Duplicate> find(Collection<Path> files) throws IOException {
        List<Print> prints = new ArrayList<>();
        for (Path file : files) {
            String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
            if (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")) {
                int[] size = new int[2];
                byte[] rgba = TextureManager.decodeImageBytesRgba(Files.readAllBytes(file), size, name);
                prints.add(new Print(file, false, dHash(rgba, size[0], size[1]), 0));
            } else if (name.endsWith(".wav") || name.endsWith(".ogg")) {
                AudioDecoder.DecodedAudio audio = AudioDecoder.decode(file);
                prints.add(new Print(file, true, fingerprint(audio), audio.durationSeconds()));
            }
        }
        List<Duplicate> pairs = new ArrayList<>();
        for (int i = 0; i < prints.size(); i++) {
            for (int j = i + 1; j < prints.size(); j++) {
                Print a = prints.get(i);
                Print b = prints.get(j);
                if (a.audio() != b.audio()
                        || Math.abs(a.duration() - b.duration()) > MAX_DURATION_DIFFERENCE_SECONDS) {
                    continue;
                }
                BitSet diff = (BitSet) a.bits().clone();
                diff.xor(b.bits());
                double similarity = 1.0 - diff.cardinality() / (double) (a.audio() ? AUDIO_BITS
                        : HASH_SIDE * HASH_SIDE);
                if (similarity >= THRESHOLD) {
                    pairs.add(new Duplicate(a.file(), b.file(), similarity));
                }
            }
        }
        return pairs;
    }

    private static BitSet dHash(byte[] rgba, int width, int height) {
        BitSet bits = new BitSet(HASH_SIDE * HASH_SIDE);
        for (int y = 0; y < HASH_SIDE; y++) {
            double left = 0;
            for (int x = 0; x <= HASH_SIDE; x++) {
                double value = cell(rgba, width, height, x, y);
                if (x > 0 && left > value + 0.5) {
                    bits.set(y * HASH_SIDE + x - 1);
                }
                left = value;
            }
        }
        return bits;
    }

    private static double cell(byte[] rgba, int width, int height, int cx, int cy) {
        int x0 = Math.min(width - 1, cx * width / (HASH_SIDE + 1));
        int x1 = Math.max(x0 + 1, (cx + 1) * width / (HASH_SIDE + 1));
        int y0 = Math.min(height - 1, cy * height / HASH_SIDE);
        int y1 = Math.max(y0 + 1, (cy + 1) * height / HASH_SIDE);
        double sum = 0;
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int i = (y * width + x) * 4;
                sum += ((rgba[i] & 255) * 0.299 + (rgba[i + 1] & 255) * 0.587 + (rgba[i + 2] & 255) * 0.114)
                        * (rgba[i + 3] & 255) / 255.0;
            }
        }
        return sum / ((long) (x1 - x0) * (y1 - y0));
    }

    /** Vorzeichen der Energieänderung zwischen benachbarten Zeitfenstern; unabhängig von der Lautstärke. */
    private static BitSet fingerprint(AudioDecoder.DecodedAudio audio) {
        float[] samples = audio.monoOrInterleavedFloat();
        BitSet bits = new BitSet(AUDIO_BITS);
        double previous = 0;
        for (int w = 0; w <= AUDIO_BITS; w++) {
            int from = (int) ((long) w * samples.length / (AUDIO_BITS + 1));
            int to = (int) ((long) (w + 1) * samples.length / (AUDIO_BITS + 1));
            double energy = 0;
            for (int i = from; i < to; i++) {
                energy += (double) samples[i] * samples[i];
            }
            energy = Math.sqrt(energy / Math.max(1, to - from));
            if (w > 0 && energy > previous * 1.02) {
                bits.set(w - 1);
            }
            previous = energy;
        }
        return bits;
    }
}
