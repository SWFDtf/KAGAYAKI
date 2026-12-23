package de.swfdtf.tools;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Schlägt knackfreie Schleifenpunkte für unkomprimierte 16-Bit-PCM-WAV-Dateien vor ({@code #1382}).
 *
 * <p>Die Suche verwendet nur steigende Nulldurchgänge als Kandidaten, damit Anfang und Ende der Schleife
 * in dieselbe Schwingungsrichtung zeigen. Gewählt wird das Paar mit der kleinsten Sprungdifferenz
 * {@code |x[loopEnd - 1] - x[loopStart]|}, normiert auf den Bereich -1..1.</p>
 */
public final class WavLoopPointFinder {

    /** Größte zulässige Sprungdifferenz am Schleifenübergang (normierte Amplitude). */
    public static final double MAX_JUMP = 0.01;

    /** Höchstzahl der Kandidaten je Seite; begrenzt den Aufwand bei langen Dateien. */
    private static final int MAX_CANDIDATES_PER_SIDE = 2000;

    private static final int PCM_FORMAT = 1;
    private static final int BITS_PER_SAMPLE = 16;
    private static final double FULL_SCALE = 32768.0;

    private WavLoopPointFinder() {
    }

    /**
     * Vorschlag für Schleifen-Offsets in Samples.
     *
     * @param loopStart erster Sample-Index der Schleife
     * @param loopEnd   Sample-Index hinter dem letzten gespielten Sample (exklusiv)
     * @param jump      Sprungdifferenz am Übergang, normiert auf -1..1
     */
    public record LoopSuggestion(int loopStart, int loopEnd, double jump) {
    }

    /**
     * Liest eine unkomprimierte 16-Bit-PCM-WAV-Datei und mischt alle Kanäle zu Mono.
     *
     * @param wav Dateiinhalt
     * @return Samples normiert auf -1..1
     * @throws IOException wenn der Container kein gültiges 16-Bit-PCM-WAV ist
     */
    public static double[] readMonoSamples(byte[] wav) throws IOException {
        Objects.requireNonNull(wav, "wav");
        ByteBuffer buf = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        if (wav.length < 12 || !"RIFF".equals(ascii(wav, 0)) || !"WAVE".equals(ascii(wav, 8))) {
            throw new IOException("Kein RIFF/WAVE-Container");
        }
        int channels = 0;
        int position = 12;
        while (position + 8 <= wav.length) {
            String id = ascii(wav, position);
            int size = buf.getInt(position + 4);
            int body = position + 8;
            if (size < 0 || body + size > wav.length) {
                throw new IOException("Chunk '" + id + "' überschreitet die Datei");
            }
            if ("fmt ".equals(id)) {
                int format = buf.getShort(body) & 0xFFFF;
                channels = buf.getShort(body + 2) & 0xFFFF;
                int bits = buf.getShort(body + 14) & 0xFFFF;
                if (format != PCM_FORMAT || bits != BITS_PER_SAMPLE || channels < 1) {
                    throw new IOException("Nur 16-Bit-PCM wird unterstützt (Format " + format + ", " + bits + " Bit)");
                }
            } else if ("data".equals(id)) {
                if (channels == 0) {
                    throw new IOException("'data' vor 'fmt '");
                }
                return mixToMono(buf, body, size, channels);
            }
            position = body + size + (size & 1);
        }
        throw new IOException("Kein 'data'-Chunk");
    }

    /**
     * Sucht den Schleifenpunkt-Vorschlag mit der kleinsten Sprungdifferenz.
     *
     * @param samples   Mono-Samples normiert auf -1..1
     * @param minLength kleinste zulässige Schleifenlänge in Samples
     * @return Vorschlag mit Sprungdifferenz
     * @throws IllegalArgumentException wenn keine Kandidatenpaare existieren
     */
    public static LoopSuggestion suggest(double[] samples, int minLength) {
        Objects.requireNonNull(samples, "samples");
        int n = samples.length;
        int half = n / 2;
        List<Integer> starts = risingZeroCrossings(samples, 1, half);
        List<Integer> ends = risingZeroCrossings(samples, half, n);
        if (starts.isEmpty() || ends.isEmpty()) {
            throw new IllegalArgumentException("Keine steigenden Nulldurchgänge für einen Schleifenpunkt");
        }
        LoopSuggestion best = null;
        for (int start : starts) {
            for (int end : ends) {
                if (end - start < minLength) {
                    continue;
                }
                double jump = Math.abs(samples[end - 1] - samples[start]);
                if (best == null || jump < best.jump()) {
                    best = new LoopSuggestion(start, end, jump);
                }
            }
        }
        if (best == null) {
            throw new IllegalArgumentException("Kein Schleifenpaar mit mindestens " + minLength + " Samples");
        }
        return best;
    }

    private static List<Integer> risingZeroCrossings(double[] samples, int from, int to) {
        List<Integer> found = new ArrayList<>();
        for (int i = Math.max(1, from); i < to; i++) {
            if (samples[i - 1] < 0 && samples[i] >= 0) {
                found.add(i);
            }
        }
        if (found.size() <= MAX_CANDIDATES_PER_SIDE) {
            return found;
        }
        List<Integer> thinned = new ArrayList<>(MAX_CANDIDATES_PER_SIDE);
        double step = (double) found.size() / MAX_CANDIDATES_PER_SIDE;
        for (int k = 0; k < MAX_CANDIDATES_PER_SIDE; k++) {
            thinned.add(found.get((int) (k * step)));
        }
        return thinned;
    }

    private static double[] mixToMono(ByteBuffer buf, int offset, int size, int channels) {
        int frames = size / (2 * channels);
        double[] mono = new double[frames];
        for (int f = 0; f < frames; f++) {
            double sum = 0;
            for (int c = 0; c < channels; c++) {
                sum += buf.getShort(offset + 2 * (f * channels + c)) / FULL_SCALE;
            }
            mono[f] = sum / channels;
        }
        return mono;
    }

    private static String ascii(byte[] data, int offset) {
        return new String(data, offset, 4, StandardCharsets.US_ASCII);
    }
}
