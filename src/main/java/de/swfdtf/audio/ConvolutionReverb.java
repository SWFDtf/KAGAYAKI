package de.swfdtf.audio;

import java.io.IOException;

/**
 * Faltungshall auf Basis von {@link PartitionedConvolver} ({@code #2039}). Lädt Impulsantworten aus
 * WAV-Daten: 1 Kanal = Mono-IR (auf beide Ausgänge), 2 Kanäle = getrennte Faltung je Seite, 4 Kanäle =
 * True-Stereo in der Reihenfolge {@code LL, LR, RL, RR} (Eingang → Ausgang). Die IR-Abtastrate muss der
 * Engine-Abtastrate entsprechen. Die Ausgabe ist um {@link #latencyFrames()} verzögert.
 */
public final class ConvolutionReverb {

    private final PartitionedConvolver ll;
    private final PartitionedConvolver lr;
    private final PartitionedConvolver rl;
    private final PartitionedConvolver rr;
    private final float[] scratch;
    private float wet = 1.0f;

    private ConvolutionReverb(PartitionedConvolver ll, PartitionedConvolver lr, PartitionedConvolver rl,
                              PartitionedConvolver rr, int blockSize) {
        this.ll = ll;
        this.lr = lr;
        this.rl = rl;
        this.rr = rr;
        this.scratch = new float[Math.max(blockSize, 4096)];
    }

    /**
     * Erzeugt den Hall aus einer dekodierten Impulsantwort.
     *
     * @param ir         Impulsantwort (1, 2 oder 4 Kanäle)
     * @param sampleRate Engine-Abtastrate in Hz
     * @param blockSize  Partitionsgröße in Frames (Zweierpotenz)
     * @return Hall
     * @throws IllegalArgumentException bei abweichender Abtastrate oder Kanalzahl
     */
    public static ConvolutionReverb fromDecoded(AudioDecoder.DecodedAudio ir, int sampleRate, int blockSize) {
        if (ir.sampleRate() != sampleRate) {
            throw new IllegalArgumentException("IR sample rate " + ir.sampleRate() + " != engine " + sampleRate);
        }
        int channels = ir.channels();
        if (channels != 1 && channels != 2 && channels != 4) {
            throw new IllegalArgumentException("IR must have 1, 2 or 4 channels, got " + channels);
        }
        int frames = ir.frameCount();
        float[][] ch = new float[channels][frames];
        float[] data = ir.monoOrInterleavedFloat();
        for (int f = 0; f < frames; f++) {
            for (int c = 0; c < channels; c++) {
                ch[c][f] = data[f * channels + c];
            }
        }
        return switch (channels) {
            case 1 -> new ConvolutionReverb(new PartitionedConvolver(ch[0], blockSize), null, null,
                    new PartitionedConvolver(ch[0], blockSize), blockSize);
            case 2 -> new ConvolutionReverb(new PartitionedConvolver(ch[0], blockSize), null, null,
                    new PartitionedConvolver(ch[1], blockSize), blockSize);
            default -> new ConvolutionReverb(new PartitionedConvolver(ch[0], blockSize),
                    new PartitionedConvolver(ch[1], blockSize), new PartitionedConvolver(ch[2], blockSize),
                    new PartitionedConvolver(ch[3], blockSize), blockSize);
        };
    }

    /**
     * Erzeugt den Hall aus WAV-Bytes.
     *
     * @param wavBytes   RIFF-WAVE-Datei
     * @param sampleRate Engine-Abtastrate in Hz
     * @param blockSize  Partitionsgröße in Frames
     * @return Hall
     * @throws IOException bei ungültigen WAV-Daten
     */
    public static ConvolutionReverb fromWav(byte[] wavBytes, int sampleRate, int blockSize) throws IOException {
        return fromDecoded(AudioDecoder.decodeWav(wavBytes), sampleRate, blockSize);
    }

    /**
     * Setzt den Nass-Anteil.
     *
     * @param wet linearer Faktor des gefalteten Signals
     */
    public void setWet(float wet) {
        this.wet = wet;
    }

    /**
     * Liefert die Latenz.
     *
     * @return Latenz in Frames
     */
    public int latencyFrames() {
        return ll.latencyFrames();
    }

    /**
     * Faltet einen Stereoblock (Ein- und Ausgangspuffer müssen verschieden sein).
     *
     * @param inL    Eingang links
     * @param inR    Eingang rechts
     * @param outL   Ausgang links
     * @param outR   Ausgang rechts
     * @param frames Anzahl Frames (höchstens die Größe der Arbeitspuffer, mind. 4096)
     */
    public void processStereo(float[] inL, float[] inR, float[] outL, float[] outR, int frames) {
        if (frames > scratch.length) {
            throw new IllegalArgumentException("frames exceed scratch size " + scratch.length);
        }
        if (lr == null) {
            ll.process(inL, outL, frames);
            rr.process(inR, outR, frames);
        } else {
            ll.process(inL, outL, frames);
            rl.process(inR, scratch, frames);
            for (int i = 0; i < frames; i++) {
                outL[i] += scratch[i];
            }
            lr.process(inL, outR, frames);
            rr.process(inR, scratch, frames);
            for (int i = 0; i < frames; i++) {
                outR[i] += scratch[i];
            }
        }
        for (int i = 0; i < frames; i++) {
            outL[i] *= wet;
            outR[i] *= wet;
        }
    }
}
