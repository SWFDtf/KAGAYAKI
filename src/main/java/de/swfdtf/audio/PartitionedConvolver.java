package de.swfdtf.audio;

/**
 * Gleichförmig partitionierte FFT-Faltung mit Overlap-Save ({@code #2039}). Die Impulsantwort wird in
 * Partitionen der Blockgröße {@code B} zerlegt und einmalig in den Frequenzbereich transformiert; je Block
 * werden ein Vorwärts- und ein Rückwärts-FFT (Größe {@code 2B}) sowie eine Frequenzbereichs-Delay-Line aus
 * den letzten Eingangsspektren ausgewertet. Der Aufwand pro Block ist konstant (keine Lastspitzen); die
 * Ausgabe ist um genau {@link #latencyFrames()} = {@code B} Frames verzögert.
 */
public final class PartitionedConvolver {

    private final int blockSize;
    private final int fftSize;
    private final int bins;
    private final int partitions;
    private final float[][] irRe;
    private final float[][] irIm;
    private final float[][] fdlRe;
    private final float[][] fdlIm;
    private final float[] cosTable;
    private final float[] sinTable;
    private final int[] bitReverse;
    private final float[] window;
    private final float[] fftRe;
    private final float[] fftIm;
    private final float[] accRe;
    private final float[] accIm;
    private final float[] inputBlock;
    private final float[] pendingOutput;
    private int fill;
    private int fdlHead;
    private long blocksProcessed;

    /**
     * Erzeugt einen Faltungsprozessor.
     *
     * @param impulseResponse Impulsantwort (mindestens 1 Sample)
     * @param blockSize       Blockgröße/Partitionsgröße in Frames (Zweierpotenz, mindestens 16)
     */
    public PartitionedConvolver(float[] impulseResponse, int blockSize) {
        if (impulseResponse.length == 0 || blockSize < 16 || Integer.bitCount(blockSize) != 1) {
            throw new IllegalArgumentException("need a non-empty IR and a power-of-two block size >= 16");
        }
        this.blockSize = blockSize;
        this.fftSize = 2 * blockSize;
        this.bins = blockSize + 1;
        this.partitions = (impulseResponse.length + blockSize - 1) / blockSize;
        this.irRe = new float[partitions][bins];
        this.irIm = new float[partitions][bins];
        this.fdlRe = new float[partitions][bins];
        this.fdlIm = new float[partitions][bins];
        this.cosTable = new float[fftSize / 2];
        this.sinTable = new float[fftSize / 2];
        for (int i = 0; i < fftSize / 2; i++) {
            cosTable[i] = (float) Math.cos(2.0 * Math.PI * i / fftSize);
            sinTable[i] = (float) -Math.sin(2.0 * Math.PI * i / fftSize);
        }
        this.bitReverse = new int[fftSize];
        int log = Integer.numberOfTrailingZeros(fftSize);
        for (int i = 0; i < fftSize; i++) {
            bitReverse[i] = Integer.reverse(i) >>> (32 - log);
        }
        this.window = new float[fftSize];
        this.fftRe = new float[fftSize];
        this.fftIm = new float[fftSize];
        this.accRe = new float[bins];
        this.accIm = new float[bins];
        this.inputBlock = new float[blockSize];
        this.pendingOutput = new float[blockSize];
        float scale = 1.0f / fftSize;
        for (int p = 0; p < partitions; p++) {
            java.util.Arrays.fill(fftRe, 0f);
            java.util.Arrays.fill(fftIm, 0f);
            int len = Math.min(blockSize, impulseResponse.length - p * blockSize);
            System.arraycopy(impulseResponse, p * blockSize, fftRe, 0, len);
            fft(fftRe, fftIm);
            for (int k = 0; k < bins; k++) {
                irRe[p][k] = fftRe[k] * scale;
                irIm[p][k] = fftIm[k] * scale;
            }
        }
    }

    /**
     * Liefert die Latenz.
     *
     * @return Verzögerung der Ausgabe in Frames (= Blockgröße)
     */
    public int latencyFrames() {
        return blockSize;
    }

    /**
     * Liefert die Anzahl der IR-Partitionen.
     *
     * @return Partitionen
     */
    public int partitionCount() {
        return partitions;
    }

    /**
     * Liefert die Zahl der bisher berechneten Blöcke.
     *
     * @return Blockzähler
     */
    public long blocksProcessed() {
        return blocksProcessed;
    }

    /**
     * Faltet beliebig lange Blöcke; die Ausgabe ist um {@link #latencyFrames()} Frames verzögert. Eingang
     * und Ausgang dürfen identisch sein.
     *
     * @param input  Eingang
     * @param output Ausgang
     * @param frames Anzahl Frames
     */
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            float x = input[i];
            output[i] = pendingOutput[fill];
            inputBlock[fill++] = x;
            if (fill == blockSize) {
                computeBlock();
                fill = 0;
            }
        }
    }

    private void computeBlock() {
        System.arraycopy(window, blockSize, window, 0, blockSize);
        System.arraycopy(inputBlock, 0, window, blockSize, blockSize);
        System.arraycopy(window, 0, fftRe, 0, fftSize);
        java.util.Arrays.fill(fftIm, 0f);
        fft(fftRe, fftIm);
        fdlHead = (fdlHead + 1) % partitions;
        System.arraycopy(fftRe, 0, fdlRe[fdlHead], 0, bins);
        System.arraycopy(fftIm, 0, fdlIm[fdlHead], 0, bins);
        java.util.Arrays.fill(accRe, 0f);
        java.util.Arrays.fill(accIm, 0f);
        for (int p = 0; p < partitions; p++) {
            int slot = fdlHead - p;
            if (slot < 0) {
                slot += partitions;
            }
            float[] xr = fdlRe[slot];
            float[] xi = fdlIm[slot];
            float[] hr = irRe[p];
            float[] hi = irIm[p];
            for (int k = 0; k < bins; k++) {
                accRe[k] += xr[k] * hr[k] - xi[k] * hi[k];
                accIm[k] += xr[k] * hi[k] + xi[k] * hr[k];
            }
        }
        for (int k = 0; k < bins; k++) {
            fftRe[k] = accRe[k];
            fftIm[k] = -accIm[k];
        }
        for (int k = 1; k < blockSize; k++) {
            fftRe[fftSize - k] = accRe[k];
            fftIm[fftSize - k] = accIm[k];
        }
        fft(fftRe, fftIm);
        System.arraycopy(fftRe, blockSize, pendingOutput, 0, blockSize);
        blocksProcessed++;
    }

    /** Iterative Radix-2-FFT in place (Vorwärts); der Rückwärtslauf nutzt die Konjugationsidentität. */
    private void fft(float[] re, float[] im) {
        int n = fftSize;
        for (int i = 0; i < n; i++) {
            int j = bitReverse[i];
            if (j > i) {
                float tr = re[i];
                re[i] = re[j];
                re[j] = tr;
                float ti = im[i];
                im[i] = im[j];
                im[j] = ti;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            int half = len >> 1;
            int step = n / len;
            for (int start = 0; start < n; start += len) {
                for (int j = 0; j < half; j++) {
                    float wr = cosTable[j * step];
                    float wi = sinTable[j * step];
                    int a = start + j;
                    int b = a + half;
                    float tr = re[b] * wr - im[b] * wi;
                    float ti = re[b] * wi + im[b] * wr;
                    re[b] = re[a] - tr;
                    im[b] = im[a] - ti;
                    re[a] += tr;
                    im[a] += ti;
                }
            }
        }
    }
}
