package de.swfdtf.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Latenzarme DSP-Brücke von einem Sub-Bass-/Transienten-Audiobus (60–220 Hz) zu DualSense
 * Voice-Coil-Haptik-Frames bei 3 kHz ({@code #2444}).
 *
 * <p>Die Pipeline verarbeitet Mono- oder Stereo-Audioblöcke ohne Allokationen auf dem Filterpfad:
 * Biquad-Hochpass (60 Hz) → Biquad-Tiefpass (220 Hz, zugleich Anti-Aliasing für 3 kHz) →
 * fraktionelles 3-kHz-Downsampling → schneller Peak-Limiter ({@code <= 0.95}) → Paketizer
 * (Standard: 12 Stereo-Frames = 4,0 ms je Paket).</p>
 */
public final class HapticAudioBridge {

    /** Standard-Eingangsabtastrate in Hz. */
    public static final int DEFAULT_INPUT_SAMPLE_RATE = 48_000;
    /** Zielabtastrate der DualSense-Voice-Coil-Aktuatoren in Hz. */
    public static final int HAPTIC_SAMPLE_RATE = 3_000;
    /** Untere Grenzfrequenz des Bandpasses in Hz. */
    public static final float DEFAULT_HIGHPASS_HZ = 60.0f;
    /** Obere Grenzfrequenz des Bandpasses in Hz. */
    public static final float DEFAULT_LOWPASS_HZ = 220.0f;
    /** Hartes Limiter-Dach für Haptik-PCM-Samples. */
    public static final float DEFAULT_PEAK_LIMIT = 0.95f;
    /** Standard-Paketgröße in 3-kHz-Frames (12 Frames = 4,0 ms). */
    public static final int DEFAULT_PACKET_FRAMES = 12;
    /** Standardname des überwachten Audiobusses. */
    public static final String DEFAULT_SOURCE_BUS = "sfx";

    private static final double BUTTERWORTH_Q = 0.7071067811865476;
    private static final int MAX_BUFFERED_FRAMES = 256;

    /**
     * Paketierter Stereo-Haptik-Frame bei 3 kHz für DualSense Voice-Coil-Aktuatoren.
     *
     * @param sequenceNumber        fortlaufende Paketnummer ab 0
     * @param sampleRateHz          Abtastrate in Hz ({@link #HAPTIC_SAMPLE_RATE})
     * @param frameCount            Anzahl Stereo-Frames in diesem Paket
     * @param leftPcm               normalisierte linke Haptik-Samples in {@code [-0.95, 0.95]}
     * @param rightPcm              normalisierte rechte Haptik-Samples in {@code [-0.95, 0.95]}
     * @param interleavedPcm16      interleavtes 16-Bit-PCM ({@code L0, R0, L1, R1, ...})
     * @param peakAmplitude         maximaler Betrag aller float-Samples dieses Pakets
     * @param sourceTimestampNanos  Zeitstempel des eingespeisten Quellblocks in ns
     * @param emittedTimestampNanos Zeitstempel bei Ausgabe dieses Pakets in ns
     */
    public record HapticPcmFrame(
            long sequenceNumber,
            int sampleRateHz,
            int frameCount,
            float[] leftPcm,
            float[] rightPcm,
            short[] interleavedPcm16,
            float peakAmplitude,
            long sourceTimestampNanos,
            long emittedTimestampNanos
    ) {
        /** Validiert und kopiert alle Array-Puffer defensiv. */
        public HapticPcmFrame {
            leftPcm = Objects.requireNonNull(leftPcm, "leftPcm").clone();
            rightPcm = Objects.requireNonNull(rightPcm, "rightPcm").clone();
            interleavedPcm16 = Objects.requireNonNull(interleavedPcm16, "interleavedPcm16").clone();
        }

        /**
         * Verstrichene Latenz zwischen Quellblock und Paketausgabe in Nanosekunden.
         *
         * @return Latenz in ns ({@code >= 0})
         */
        public long latencyNanos() {
            return Math.max(0L, emittedTimestampNanos - sourceTimestampNanos);
        }

        /**
         * Verstrichene Latenz zwischen Quellblock und Paketausgabe in Millisekunden.
         *
         * @return Latenz in ms
         */
        public double latencyMillis() {
            return latencyNanos() / 1_000_000.0;
        }

        /**
         * Prüft Format-, Längen- und Limiter-Invarianten dieses Pakets.
         *
         * @return {@code true}, wenn das Paket gültig ist und {@code peakAmplitude <= 0.95} einhält
         */
        public boolean isValid() {
            if (sampleRateHz != HAPTIC_SAMPLE_RATE || frameCount <= 0) {
                return false;
            }
            if (leftPcm.length != frameCount || rightPcm.length != frameCount
                    || interleavedPcm16.length != frameCount * 2) {
                return false;
            }
            if (!Float.isFinite(peakAmplitude) || peakAmplitude > DEFAULT_PEAK_LIMIT + 1e-6f) {
                return false;
            }
            for (int i = 0; i < frameCount; i++) {
                float l = leftPcm[i];
                float r = rightPcm[i];
                if (!Float.isFinite(l) || !Float.isFinite(r)
                        || Math.abs(l) > DEFAULT_PEAK_LIMIT + 1e-6f
                        || Math.abs(r) > DEFAULT_PEAK_LIMIT + 1e-6f) {
                    return false;
                }
            }
            return true;
        }
    }

    /** Direct-Form-II-Transposed Biquad-Stufe in doppelter Genauigkeit. */
    private static final class BiquadStage {
        private final double b0;
        private final double b1;
        private final double b2;
        private final double a1;
        private final double a2;
        private double z1;
        private double z2;

        BiquadStage(boolean highpass, double sampleRate, double cutoffHz, double q) {
            double omega = 2.0 * Math.PI * cutoffHz / sampleRate;
            double sinW = Math.sin(omega);
            double cosW = Math.cos(omega);
            double alpha = sinW / (2.0 * q);
            double a0 = 1.0 + alpha;
            if (highpass) {
                double k = (1.0 + cosW) * 0.5;
                this.b0 = k / a0;
                this.b1 = -(1.0 + cosW) / a0;
                this.b2 = k / a0;
            } else {
                double k = (1.0 - cosW) * 0.5;
                this.b0 = k / a0;
                this.b1 = (1.0 - cosW) / a0;
                this.b2 = k / a0;
            }
            this.a1 = (-2.0 * cosW) / a0;
            this.a2 = (1.0 - alpha) / a0;
        }

        double process(double x) {
            double y = b0 * x + z1;
            z1 = b1 * x - a1 * y + z2;
            z2 = b2 * x - a2 * y;
            return y;
        }

        void reset() {
            z1 = 0.0;
            z2 = 0.0;
        }
    }

    private final int inputSampleRate;
    private final int packetFrames;
    private final float peakLimit;
    private final String sourceBusName;

    private final BiquadStage hpLeft;
    private final BiquadStage lpLeft;
    private final BiquadStage hpRight;
    private final BiquadStage lpRight;

    private final double phaseStep;
    private final double limiterReleaseCoeff;
    private double resamplePhase;
    private double prevLeftFiltered;
    private double prevRightFiltered;
    private double limiterEnvelope;

    private final float[] packetLeft;
    private final float[] packetRight;
    private final short[] packetInterleaved;
    private int packetFill;
    private float packetPeak;
    private long sequenceCounter;

    private float busGain = 1.0f;
    private float transientGain = 1.0f;
    private LongSupplier nanoClock = System::nanoTime;
    private Consumer<HapticPcmFrame> frameSink;
    private final Deque<HapticPcmFrame> queue = new ArrayDeque<>();

    /**
     * Erzeugt eine Brücke mit Standardwerten (48 kHz Eingang, 3 kHz Haptik, 12-Frame-Pakete,
     * Peak-Limit {@code 0.95}, Bus {@code "sfx"}).
     */
    public HapticAudioBridge() {
        this(DEFAULT_INPUT_SAMPLE_RATE, DEFAULT_PACKET_FRAMES, DEFAULT_PEAK_LIMIT, DEFAULT_SOURCE_BUS);
    }

    /**
     * Erzeugt eine konfigurierbare Haptik-DSP-Brücke.
     *
     * @param inputSampleRate Eingangsabtastrate in Hz ({@code >= 3000})
     * @param packetFrames    Frames je Haptik-Paket bei 3 kHz ({@code >= 1})
     * @param peakLimit       Limiter-Obergrenze in {@code (0, 0.95]}
     * @param sourceBusName   Name des verarbeiteten Audiobusses
     */
    public HapticAudioBridge(int inputSampleRate, int packetFrames, float peakLimit, String sourceBusName) {
        if (inputSampleRate < HAPTIC_SAMPLE_RATE) {
            throw new IllegalArgumentException("inputSampleRate muss >= " + HAPTIC_SAMPLE_RATE + " sein");
        }
        if (packetFrames < 1) {
            throw new IllegalArgumentException("packetFrames muss >= 1 sein");
        }
        if (!Float.isFinite(peakLimit) || peakLimit <= 0.0f || peakLimit > DEFAULT_PEAK_LIMIT) {
            throw new IllegalArgumentException("peakLimit muss in (0, 0.95] liegen: " + peakLimit);
        }
        if (sourceBusName == null || sourceBusName.isBlank()) {
            throw new IllegalArgumentException("sourceBusName darf nicht leer sein");
        }
        this.inputSampleRate = inputSampleRate;
        this.packetFrames = packetFrames;
        this.peakLimit = peakLimit;
        this.sourceBusName = sourceBusName;

        this.hpLeft = new BiquadStage(true, inputSampleRate, DEFAULT_HIGHPASS_HZ, BUTTERWORTH_Q);
        this.lpLeft = new BiquadStage(false, inputSampleRate, DEFAULT_LOWPASS_HZ, BUTTERWORTH_Q);
        this.hpRight = new BiquadStage(true, inputSampleRate, DEFAULT_HIGHPASS_HZ, BUTTERWORTH_Q);
        this.lpRight = new BiquadStage(false, inputSampleRate, DEFAULT_LOWPASS_HZ, BUTTERWORTH_Q);

        this.phaseStep = (double) inputSampleRate / (double) HAPTIC_SAMPLE_RATE;
        this.limiterReleaseCoeff = Math.exp(-1.0 / (0.030 * HAPTIC_SAMPLE_RATE));
        this.packetLeft = new float[packetFrames];
        this.packetRight = new float[packetFrames];
        this.packetInterleaved = new short[packetFrames * 2];
    }

    /**
     * Speist einen benannten Audiobus ein; fremde Busnamen werden ignoriert.
     *
     * @param busName              Busname (z. B. {@code "sfx"})
     * @param monoSamples          Mono-Sample-Puffer
     * @param offset               Startindex im Puffer
     * @param length               Anzahl zu verarbeitender Samples
     * @param sourceTimestampNanos Zeitstempel des Quellblocks in ns
     * @return neu erzeugte Haptik-Pakete aus diesem Block
     */
    public synchronized List<HapticPcmFrame> feedBus(
            String busName,
            float[] monoSamples,
            int offset,
            int length,
            long sourceTimestampNanos
    ) {
        if (busName == null || !sourceBusName.equalsIgnoreCase(busName)) {
            return List.of();
        }
        return feedMono(monoSamples, offset, length, sourceTimestampNanos);
    }

    /**
     * Speist einen Mono-Audioblock (wird symmetrisch auf Links/Rechts gelegt) in die Haptik-Pipeline ein.
     *
     * @param samples              Mono-Sample-Puffer
     * @param offset               Startindex
     * @param length               Anzahl Samples
     * @param sourceTimestampNanos Zeitstempel des Quellblocks in ns
     * @return neu erzeugte Haptik-Pakete
     */
    public synchronized List<HapticPcmFrame> feedMono(
            float[] samples,
            int offset,
            int length,
            long sourceTimestampNanos
    ) {
        Objects.requireNonNull(samples, "samples");
        checkRange(samples.length, offset, length);
        if (length == 0) {
            return List.of();
        }
        List<HapticPcmFrame> emitted = new ArrayList<>();
        double gain = (double) busGain * (double) transientGain;
        for (int i = 0; i < length; i++) {
            float s = samples[offset + i];
            double sample = Float.isFinite(s) ? s * gain : 0.0;
            double fl = lpLeft.process(hpLeft.process(sample));
            double fr = lpRight.process(hpRight.process(sample));
            processFilteredSample(fl, fr, sourceTimestampNanos, i, emitted);
        }
        return emitted;
    }

    /**
     * Speist einen interleavten Stereo-Audioblock ({@code L0, R0, L1, R1, ...}) ein.
     *
     * @param interleaved          interleavter Stereo-Puffer
     * @param offset               Startindex im Float-Array
     * @param frames               Anzahl Stereo-Frames
     * @param sourceTimestampNanos Zeitstempel des Quellblocks in ns
     * @return neu erzeugte Haptik-Pakete
     */
    public synchronized List<HapticPcmFrame> feedStereoInterleaved(
            float[] interleaved,
            int offset,
            int frames,
            long sourceTimestampNanos
    ) {
        Objects.requireNonNull(interleaved, "interleaved");
        checkRange(interleaved.length, offset, frames * 2);
        if (frames == 0) {
            return List.of();
        }
        List<HapticPcmFrame> emitted = new ArrayList<>();
        double gain = (double) busGain * (double) transientGain;
        for (int i = 0; i < frames; i++) {
            int idx = offset + i * 2;
            float sl = interleaved[idx];
            float sr = interleaved[idx + 1];
            double dl = Float.isFinite(sl) ? sl * gain : 0.0;
            double dr = Float.isFinite(sr) ? sr * gain : 0.0;
            double fl = lpLeft.process(hpLeft.process(dl));
            double fr = lpRight.process(hpRight.process(dr));
            processFilteredSample(fl, fr, sourceTimestampNanos, i, emitted);
        }
        return emitted;
    }

    private void processFilteredSample(
            double fl,
            double fr,
            long sourceTimestampNanos,
            int inputFrameIndex,
            List<HapticPcmFrame> emitted
    ) {
        while (resamplePhase < 1.0) {
            double frac = resamplePhase;
            double interpL = prevLeftFiltered + (fl - prevLeftFiltered) * frac;
            double interpR = prevRightFiltered + (fr - prevRightFiltered) * frac;
            emitResampledPair(interpL, interpR, sourceTimestampNanos, inputFrameIndex, emitted);
            resamplePhase += phaseStep;
        }
        resamplePhase -= 1.0;
        prevLeftFiltered = fl;
        prevRightFiltered = fr;
    }

    private void emitResampledPair(
            double rawL,
            double rawR,
            long sourceTimestampNanos,
            int inputFrameIndex,
            List<HapticPcmFrame> emitted
    ) {
        double absPeak = Math.max(Math.abs(rawL), Math.abs(rawR));
        if (absPeak > limiterEnvelope) {
            limiterEnvelope = absPeak;
        } else {
            limiterEnvelope = limiterEnvelope * limiterReleaseCoeff + absPeak * (1.0 - limiterReleaseCoeff);
        }
        double limit = peakLimit;
        double gain = limiterEnvelope > limit ? (limit / limiterEnvelope) : 1.0;

        float outL = clampToPeak((float) (rawL * gain), peakLimit);
        float outR = clampToPeak((float) (rawR * gain), peakLimit);

        packetLeft[packetFill] = outL;
        packetRight[packetFill] = outR;
        int pcmIdx = packetFill * 2;
        packetInterleaved[pcmIdx] = floatToPcm16(outL);
        packetInterleaved[pcmIdx + 1] = floatToPcm16(outR);
        packetPeak = Math.max(packetPeak, Math.max(Math.abs(outL), Math.abs(outR)));
        packetFill++;

        if (packetFill >= packetFrames) {
            long now = nanoClock.getAsLong();
            long blockAudioOffsetNanos = Math.round((inputFrameIndex + 1) * (1_000_000_000.0 / inputSampleRate));
            long emittedTs = now >= sourceTimestampNanos ? now : sourceTimestampNanos + blockAudioOffsetNanos;
            HapticPcmFrame frame = new HapticPcmFrame(
                    sequenceCounter++,
                    HAPTIC_SAMPLE_RATE,
                    packetFrames,
                    packetLeft,
                    packetRight,
                    packetInterleaved,
                    packetPeak,
                    sourceTimestampNanos,
                    emittedTs
            );
            packetFill = 0;
            packetPeak = 0.0f;
            if (queue.size() >= MAX_BUFFERED_FRAMES) {
                queue.pollFirst();
            }
            queue.addLast(frame);
            emitted.add(frame);
            if (frameSink != null) {
                frameSink.accept(frame);
            }
        }
    }

    private static float clampToPeak(float sample, float limit) {
        if (!Float.isFinite(sample)) {
            return 0.0f;
        }
        if (sample > limit) {
            return limit;
        }
        if (sample < -limit) {
            return -limit;
        }
        return sample;
    }

    private static short floatToPcm16(float sample) {
        int scaled = Math.round(sample * Short.MAX_VALUE);
        if (scaled > Short.MAX_VALUE) {
            return Short.MAX_VALUE;
        }
        if (scaled < Short.MIN_VALUE) {
            return Short.MIN_VALUE;
        }
        return (short) scaled;
    }

    private static void checkRange(int arrayLength, int offset, int length) {
        if (offset < 0 || length < 0 || offset + length > arrayLength) {
            throw new IndexOutOfBoundsException(
                    "Ungültiger Bereich offset=" + offset + ", length=" + length + ", array=" + arrayLength);
        }
    }

    /**
     * Entnimmt das älteste gepufferte Haptik-Paket.
     *
     * @return nächstes Paket oder leer
     */
    public synchronized Optional<HapticPcmFrame> pollFrame() {
        return Optional.ofNullable(queue.pollFirst());
    }

    /**
     * Entnimmt alle aktuell gepufferten Haptik-Pakete in FIFO-Reihenfolge.
     *
     * @return Liste der Pakete
     */
    public synchronized List<HapticPcmFrame> drainFrames() {
        if (queue.isEmpty()) {
            return List.of();
        }
        List<HapticPcmFrame> out = new ArrayList<>(queue);
        queue.clear();
        return out;
    }

    /** Setzt Filterzustände, Resampler, Limiter und Paketpuffer zurück. */
    public synchronized void reset() {
        hpLeft.reset();
        lpLeft.reset();
        hpRight.reset();
        lpRight.reset();
        resamplePhase = 0.0;
        prevLeftFiltered = 0.0;
        prevRightFiltered = 0.0;
        limiterEnvelope = 0.0;
        packetFill = 0;
        packetPeak = 0.0f;
        Arrays.fill(packetLeft, 0.0f);
        Arrays.fill(packetRight, 0.0f);
        Arrays.fill(packetInterleaved, (short) 0);
        queue.clear();
    }

    /**
     * Registriert einen direkten Callback für neu fertige Haptik-Pakete.
     *
     * @param frameSink Empfänger oder {@code null}
     */
    public synchronized void setFrameSink(Consumer<HapticPcmFrame> frameSink) {
        this.frameSink = frameSink;
    }

    /**
     * Setzt die Zeitquelle (standardmäßig {@link System#nanoTime()}).
     *
     * @param nanoClock Nanosekunden-Uhr
     */
    public synchronized void setClock(LongSupplier nanoClock) {
        this.nanoClock = Objects.requireNonNull(nanoClock, "nanoClock");
    }

    /**
     * Setzt die Bus-Verstärkung.
     *
     * @param busGain linearer Gain ({@code >= 0})
     */
    public synchronized void setBusGain(float busGain) {
        if (!Float.isFinite(busGain) || busGain < 0.0f) {
            throw new IllegalArgumentException("busGain muss >= 0 sein");
        }
        this.busGain = busGain;
    }

    /**
     * Setzt die Transienten-Verstärkung.
     *
     * @param transientGain linearer Gain ({@code >= 0})
     */
    public synchronized void setTransientGain(float transientGain) {
        if (!Float.isFinite(transientGain) || transientGain < 0.0f) {
            throw new IllegalArgumentException("transientGain muss >= 0 sein");
        }
        this.transientGain = transientGain;
    }

    /**
     * Eingangsabtastrate in Hz.
     *
     * @return Abtastrate
     */
    public int inputSampleRate() {
        return inputSampleRate;
    }

    /**
     * Ausgangsabtastrate für Haptik in Hz.
     *
     * @return {@value #HAPTIC_SAMPLE_RATE}
     */
    public int hapticSampleRate() {
        return HAPTIC_SAMPLE_RATE;
    }

    /**
     * Paketgröße in 3-kHz-Frames.
     *
     * @return Frames pro Paket
     */
    public int packetFrames() {
        return packetFrames;
    }

    /**
     * Eingestelltes Peak-Limit.
     *
     * @return Limiter-Schwellwert
     */
    public float peakLimit() {
        return peakLimit;
    }

    /**
     * Name des abgehörten Audiobusses.
     *
     * @return Busname
     */
    public String sourceBusName() {
        return sourceBusName;
    }

    /**
     * Anzahl bisher erzeugter Haptik-Pakete.
     *
     * @return Paketzähler
     */
    public synchronized long emittedFrameCount() {
        return sequenceCounter;
    }
}
