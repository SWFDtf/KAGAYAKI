package de.swfdtf.web.worker;

import de.swfdtf.web.simd.SimdMixerModule;
import de.swfdtf.web.simd.WebSimdMixer;
import org.teavm.jso.JSBody;

/**
 * Testseite zu {@code #5517}: 100 Sprites ohne Worker, mit einem und mit vier Workern dekodieren; danach ein Block
 * Audio-Mischung im Pool gegen denselben Block auf dem Haupt-Thread.
 */
public final class WorkerPoolPage {

    private static final int COUNT = 100;
    private static final int ROUNDS = 5;
    private static final int FRAMES = 480;
    private static final int VOICES = 64;

    private final StringBuilder out = new StringBuilder();
    private final WebWorkerPool one = new WebWorkerPool(1, "pool.worker.js");
    private final WebWorkerPool four = new WebWorkerPool(4, "pool.worker.js");
    private SharedImages images;

    private WorkerPoolPage() {
    }

    /**
     * Startet die Messung.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        WorkerPoolPage page = new WorkerPoolPage();
        SharedImages.load("sprite", COUNT, 512, 512, loaded -> {
            page.images = loaded;
            // Aufwärmen: Worker starten und Bilddecoder laden, ohne Messung.
            page.one.decode(loaded, first -> page.four.decode(loaded, second -> {
                loaded.takeChecksum();
                loaded.takeRetries();
                page.round(0);
            }));
        });
    }

    private void round(int number) {
        if (number == ROUNDS) {
            mixAudio();
            return;
        }
        measure("main", images::decodeOnMainThread,
                () -> measure("one", done -> one.decode(images, done),
                        () -> measure("four", done -> four.decode(images, done), () -> round(number + 1))));
    }

    private interface Task {
        void start(WebWorkerPool.Done done);
    }

    private void measure(String name, Task task, Runnable next) {
        double before = now();
        task.start(error -> {
            double millis = now() - before;
            out.append(name).append('=').append(millis).append(',').append(images.takeChecksum());
            out.append(error == null ? "" : "," + error).append('\n');
            out.append("retries-").append(name).append('=').append(images.takeRetries()).append('\n');
            next.run();
        });
    }

    private void mixAudio() {
        float[] samples = new float[VOICES * 1024];
        float[][] table = new float[VOICES][];
        WebSimdMixer reference = new WebSimdMixer(FRAMES, VOICES);
        for (int v = 0; v < VOICES; v++) {
            float[] voice = new float[1024];
            for (int i = 0; i < voice.length; i++) {
                voice[i] = (float) Math.sin(2 * Math.PI * (v + 1) * i / voice.length);
            }
            System.arraycopy(voice, 0, samples, v * 1024, voice.length);
            double angle = Math.PI / 4;
            float gain = (float) (Math.cos(angle) / VOICES);
            table[v] = new float[] {v * 1024, 1f, gain, gain};
            reference.addVoice(voice, 1, 1f / VOICES, 0);
        }
        reference.mix();
        float[] mixed = new float[FRAMES * 2];
        four.mix(SimdMixerModule.bytes(), samples, table, FRAMES, mixed, error -> {
            double worst = 0;
            for (int i = 0; i < FRAMES; i++) {
                worst = Math.max(worst, Math.abs(mixed[i] - reference.output(0, i)));
                worst = Math.max(worst, Math.abs(mixed[FRAMES + i] - reference.output(1, i)));
            }
            out.append("mix=").append(worst).append(error == null ? "" : "," + error).append('\n');
            one.close();
            four.close();
            publish(out.toString());
        });
    }

    @JSBody(script = "return performance.now();")
    private static native double now();

    @JSBody(params = "text", script = "document.body.dataset.result = text;")
    private static native void publish(String text);
}
