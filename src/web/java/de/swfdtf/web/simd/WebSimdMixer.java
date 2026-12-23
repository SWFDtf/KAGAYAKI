package de.swfdtf.web.simd;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Int8Array;

/**
 * Stimmenmischer des Web-Builds auf dem SIMD-Kern {@link SimdMixerModule} ({@code #5518}): Resampling und
 * Gleichleistungs-Panning in einen Stereo-Block. Stimmen laufen als Endlosschleife über ihr Sample.
 */
public final class WebSimdMixer {

    private static final int LEFT = 0;
    private static final int SAMPLES = 1 << 16;

    private final JSObject kernel;
    private final int frames;
    private final int right;
    private final Float32Array heap;
    private final int[] start;
    private final int[] length;
    private final double[] position;
    private final double[] step;
    private final float[] gainLeft;
    private final float[] gainRight;
    private int voices;
    private int used = SAMPLES;

    /**
     * Instanziert das Modul (synchron, wenige hundert Byte).
     *
     * @param frames    Frames je Block, Vielfaches von 4
     * @param maxVoices Höchstzahl der Stimmen
     * @throws IllegalArgumentException bei ungültiger Blockgröße
     */
    public WebSimdMixer(int frames, int maxVoices) {
        if (frames <= 0 || frames % 4 != 0 || frames > 4096) {
            throw new IllegalArgumentException("Blockgröße: " + frames);
        }
        byte[] module = SimdMixerModule.bytes();
        Int8Array binary = new Int8Array(module.length);
        for (int i = 0; i < module.length; i++) {
            binary.set(i, module[i]);
        }
        this.kernel = instantiate(binary);
        this.heap = heap(kernel);
        this.frames = frames;
        this.right = LEFT + frames * 4;
        this.start = new int[maxVoices];
        this.length = new int[maxVoices];
        this.position = new double[maxVoices];
        this.step = new double[maxVoices];
        this.gainLeft = new float[maxVoices];
        this.gainRight = new float[maxVoices];
    }

    /**
     * Fügt eine Stimme hinzu.
     *
     * @param samples Mono-Sample
     * @param rate    Quellrate geteilt durch Ausgaberate (Resampling), höchstens 8
     * @param volume  linearer Pegel
     * @param pan     -1 links bis 1 rechts
     * @return Stimmennummer
     */
    public int addVoice(float[] samples, double rate, float volume, float pan) {
        if (samples.length < 2 || rate <= 0 || rate > 8) {
            throw new IllegalArgumentException("Stimme: " + samples.length + " Samples, Rate " + rate);
        }
        // Hinter der Schleife stehen die Folgesamples eines Blocks, damit der Kern nie umbrechen muss.
        int padded = samples.length + (int) (frames * rate) + 8;
        int voice = voices;
        if (voice == start.length || used + padded * 4L > heap.getLength() * 4L) {
            throw new IllegalStateException("Stimmen- oder Sample-Speicher voll");
        }
        start[voice] = used;
        length[voice] = samples.length;
        for (int i = 0; i < padded; i++) {
            heap.set(used / 4 + i, samples[i % samples.length]);
        }
        used += padded * 4;
        step[voice] = rate;
        double angle = (pan + 1) * Math.PI / 4;
        gainLeft[voice] = (float) (volume * Math.cos(angle));
        gainRight[voice] = (float) (volume * Math.sin(angle));
        voices++;
        return voice;
    }

    /** Mischt den nächsten Block aller Stimmen mit dem SIMD-Kern. */
    public void mix() {
        clear(heap, frames * 2);
        for (int v = 0; v < voices; v++) {
            int base = (int) position[v];
            mix(kernel, start[v] + base * 4, LEFT, right, frames, (float) (position[v] - base), (float) step[v],
                    gainLeft[v], gainRight[v]);
            position[v] = (position[v] + frames * step[v]) % length[v];
        }
    }

    /**
     * Sample des zuletzt gemischten Blocks.
     *
     * @param channel 0 links, 1 rechts
     * @param frame   Frame im Block
     * @return Wert
     */
    public float output(int channel, int frame) {
        return heap.get(channel * frames + frame);
    }

    @JSBody(params = "binary", script = """
            return new WebAssembly.Instance(new WebAssembly.Module(binary)).exports;""")
    private static native JSObject instantiate(Int8Array binary);

    @JSBody(params = "kernel", script = "return new Float32Array(kernel.memory.buffer);")
    private static native Float32Array heap(JSObject kernel);

    @JSBody(params = {"heap", "count"}, script = "heap.fill(0, 0, count);")
    private static native void clear(Float32Array heap, int count);

    @JSBody(params = {"kernel", "src", "left", "right", "frames", "frac", "step", "gainLeft", "gainRight"},
            script = "kernel.mix(src, left, right, frames, frac, step, gainLeft, gainRight);")
    private static native void mix(JSObject kernel, int src, int left, int right, int frames, float frac,
                                   float step, float gainLeft, float gainRight);
}
