package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Sample-akkurate Master-Uhr für mehrspurige Musik-Stems mit Sub-Sample-PLL-Driftkorrektur
 * ({@code #2023}).
 *
 * <p>Die Master-Uhr zählt gerenderte Master-Frames. Nach jedem Block misst {@link #update()} die
 * Position jeder {@link StemPlaybackSource} (Sub-Sample-genau, z. B. {@code AL_SAMPLE_OFFSET_LATENCY_SOFT}),
 * berechnet den Phasenfehler gegenüber der Soll-Position {@code start + master * nativeRate / masterRate}
 * und regelt per PI-Regler (Phase-Locked-Loop) die Wiedergaberate um Micro-Adjustments von höchstens
 * {@link #maxCorrectionPpm()} nach. Die Ratenänderung wird von der Quelle per {@link LagrangeResampler}
 * umgesetzt (bei ±1000 ppm entspricht das ≤ 1,7 Cent und ist damit unhörbar).</p>
 *
 * <p>{@link #update()} allokiert nicht.</p>
 */
public final class StemClock {

    /** Standard-Proportionalanteil des PI-Reglers (pro Block). */
    public static final double DEFAULT_KP = 0.5;
    /** Standard-Integralanteil des PI-Reglers (pro Block). */
    public static final double DEFAULT_KI = 0.05;
    /** Standard-Obergrenze der Ratenkorrektur in ppm. */
    public static final double DEFAULT_MAX_CORRECTION_PPM = 1000.0;

    private final int masterRate;
    private final int blockFrames;
    private final double kp;
    private final double ki;
    private final double maxCorrection;
    private final List<String> names = new ArrayList<>();
    private final List<StemPlaybackSource> sources = new ArrayList<>();
    private double[] integrals = new double[0];
    private double[] errors = new double[0];
    private double[] startOffsets = new double[0];
    private long masterFrames;
    private double maxAbsError;

    /**
     * Erzeugt eine Uhr mit Standard-Reglerparametern.
     *
     * @param masterRate  Master-Abtastrate in Hz
     * @param blockFrames Frames pro Render-Block
     */
    public StemClock(int masterRate, int blockFrames) {
        this(masterRate, blockFrames, DEFAULT_KP, DEFAULT_KI, DEFAULT_MAX_CORRECTION_PPM);
    }

    /**
     * Erzeugt eine Uhr mit eigenen Reglerparametern.
     *
     * @param masterRate        Master-Abtastrate in Hz
     * @param blockFrames       Frames pro Render-Block
     * @param kp                Proportionalanteil (pro Block)
     * @param ki                Integralanteil (pro Block)
     * @param maxCorrectionPpm  maximale Ratenkorrektur in ppm
     */
    public StemClock(int masterRate, int blockFrames, double kp, double ki, double maxCorrectionPpm) {
        if (masterRate <= 0 || blockFrames <= 0) {
            throw new IllegalArgumentException("masterRate and blockFrames must be > 0");
        }
        this.masterRate = masterRate;
        this.blockFrames = blockFrames;
        this.kp = kp;
        this.ki = ki;
        this.maxCorrection = maxCorrectionPpm * 1.0e-6;
    }

    /**
     * Wandelt eine 32.32-Festkomma-Position (OpenAL {@code AL_SAMPLE_OFFSET_LATENCY_SOFT}) in Samples.
     *
     * @param fixed32 Festkommawert (obere 32 Bit ganzzahlig, untere 32 Bit Bruchteil)
     * @return Position in Samples
     */
    public static double fixed32ToSamples(long fixed32) {
        return (fixed32 >> 32) + (fixed32 & 0xFFFFFFFFL) / 4294967296.0;
    }

    /**
     * Registriert einen Stem; seine aktuelle Position gilt als Phasenreferenz zum aktuellen Master-Stand.
     *
     * @param name   Stem-Name
     * @param source Wiedergabequelle
     * @return Stem-Index
     */
    public int addStem(String name, StemPlaybackSource source) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(source, "source must not be null");
        names.add(name);
        sources.add(source);
        int n = sources.size();
        integrals = Arrays.copyOf(integrals, n);
        errors = Arrays.copyOf(errors, n);
        startOffsets = Arrays.copyOf(startOffsets, n);
        startOffsets[n - 1] = source.playbackPositionSamples()
                - (double) masterFrames * source.nativeSampleRate() / masterRate;
        return n - 1;
    }

    /**
     * Rückt die Master-Uhr um einen Block vor und regelt alle Stems nach.
     */
    public void update() {
        masterFrames += blockFrames;
        for (int i = 0; i < errors.length; i++) {
            StemPlaybackSource src = sources.get(i);
            int nativeRate = src.nativeSampleRate();
            double expected = startOffsets[i] + (double) masterFrames * nativeRate / masterRate;
            double errNative = src.playbackPositionSamples() - expected;
            double err = errNative * masterRate / nativeRate;
            errors[i] = err;
            double abs = Math.abs(err);
            if (abs > maxAbsError) {
                maxAbsError = abs;
            }
            integrals[i] += err;
            double correction = -(kp * err + ki * integrals[i]) / blockFrames;
            if (correction > maxCorrection) {
                correction = maxCorrection;
                integrals[i] -= err;
            } else if (correction < -maxCorrection) {
                correction = -maxCorrection;
                integrals[i] -= err;
            }
            src.setRateCorrection(1.0 + correction);
        }
    }

    /**
     * Zuletzt gemessener Phasenfehler eines Stems in Master-Samples.
     *
     * @param stem Stem-Index
     * @return Phasenfehler (positiv = Stem läuft vor)
     */
    public double phaseErrorSamples(int stem) {
        return errors[stem];
    }

    /**
     * Größter bisher gemessener Phasenfehlerbetrag aller Stems in Master-Samples.
     *
     * @return maximaler Fehlerbetrag
     */
    public double maxAbsPhaseError() {
        return maxAbsError;
    }

    /**
     * Aktueller Master-Stand in Frames.
     *
     * @return Master-Frames
     */
    public long masterFrames() {
        return masterFrames;
    }

    /**
     * Master-Abtastrate.
     *
     * @return Abtastrate in Hz
     */
    public int masterRate() {
        return masterRate;
    }

    /**
     * Konfigurierte Korrekturobergrenze.
     *
     * @return Obergrenze in ppm
     */
    public double maxCorrectionPpm() {
        return maxCorrection * 1.0e6;
    }

    /**
     * Registrierte Stem-Namen.
     *
     * @return unveränderliche Namensliste
     */
    public List<String> stemNames() {
        return List.copyOf(names);
    }
}
