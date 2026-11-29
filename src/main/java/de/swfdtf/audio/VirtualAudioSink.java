package de.swfdtf.audio;

/**
 * Headless Referenz-{@link AudioOutputSink}: konsumiert Blöcke ohne Audiogerät und führt
 * allokationsfrei Statistik (Blockzahl, Spitzenwert, Energie, letzter Block) ({@code #2022}).
 */
public final class VirtualAudioSink implements AudioOutputSink {

    private final float[] lastBlock;
    private volatile long blocks;
    private volatile long frames;
    private volatile double sumSquares;
    private volatile float peak;
    private volatile boolean nonFinite;

    /**
     * Erzeugt eine virtuelle Senke.
     *
     * @param maxBlockFrames maximale Blockgröße
     */
    public VirtualAudioSink(int maxBlockFrames) {
        lastBlock = new float[maxBlockFrames];
    }

    @Override
    public void write(float[] block, int frameCount) {
        double sq = sumSquares;
        float pk = peak;
        boolean bad = nonFinite;
        for (int i = 0; i < frameCount; i++) {
            float v = block[i];
            if (!Float.isFinite(v)) {
                bad = true;
                continue;
            }
            sq += (double) v * v;
            float a = Math.abs(v);
            if (a > pk) {
                pk = a;
            }
        }
        System.arraycopy(block, 0, lastBlock, 0, Math.min(frameCount, lastBlock.length));
        sumSquares = sq;
        peak = pk;
        nonFinite = bad;
        frames += frameCount;
        blocks++;
    }

    /**
     * Anzahl empfangener Blöcke.
     *
     * @return Blockzahl
     */
    public long blocks() {
        return blocks;
    }

    /**
     * Anzahl empfangener Frames.
     *
     * @return Framezahl
     */
    public long frames() {
        return frames;
    }

    /**
     * RMS über alle empfangenen Frames.
     *
     * @return RMS-Pegel
     */
    public double rms() {
        long f = frames;
        return f == 0 ? 0.0 : Math.sqrt(sumSquares / f);
    }

    /**
     * Betragsmaximum aller empfangenen Samples.
     *
     * @return Spitzenwert
     */
    public float peak() {
        return peak;
    }

    /**
     * Ob jemals {@code NaN}/{@code Infinity} empfangen wurde.
     *
     * @return {@code true} bei nicht-endlichen Samples
     */
    public boolean sawNonFinite() {
        return nonFinite;
    }

    /**
     * Kopie des zuletzt empfangenen Blocks.
     *
     * @return Blockkopie
     */
    public float[] lastBlockCopy() {
        return lastBlock.clone();
    }
}
