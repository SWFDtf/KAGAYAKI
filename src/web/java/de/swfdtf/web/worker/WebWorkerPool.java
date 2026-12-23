package de.swfdtf.web.worker;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int8Array;

/**
 * Pool aus Web Workern mit gemeinsamem Speicher ({@code #5517}). Dekodiert Bilder und mischt Audio; verlangt eine
 * cross-origin-isolierte Seite. Alle Rückrufe kommen auf dem Haupt-Thread an.
 */
public final class WebWorkerPool implements AutoCloseable {

    /** Ergebnis eines Auftrags. */
    @JSFunctor
    public interface Done extends JSObject {
        /**
         * Alle Worker sind fertig.
         *
         * @param error Fehlermeldung oder {@code null}
         */
        void done(String error);
    }

    private final JSObject pool;

    /**
     * Startet die Worker.
     *
     * @param workers Anzahl, mindestens 1
     * @param script  Adresse von {@code pool.worker.js}
     * @throws IllegalStateException wenn die Seite nicht cross-origin-isoliert ist
     */
    public WebWorkerPool(int workers, String script) {
        if (workers < 1) {
            throw new IllegalArgumentException("Workeranzahl: " + workers);
        }
        if (!isolated()) {
            throw new IllegalStateException("SharedArrayBuffer verlangt COOP/COEP (crossOriginIsolated)");
        }
        this.pool = create(workers, script);
    }

    /**
     * Dekodiert die Bilder eines {@link SharedImages}-Stapels verteilt auf alle Worker.
     *
     * @param images Stapel
     * @param done   Rückruf
     */
    public void decode(SharedImages images, Done done) {
        decode(pool, images.handle(), done);
    }

    /**
     * Mischt einen Block: Die Stimmen werden auf die Worker verteilt, deren Teilsummen liegen im gemeinsamen
     * Speicher und werden hier addiert.
     *
     * @param module  SIMD-Modul aus {@code SimdMixerModule}
     * @param samples Mono-Samples aller Stimmen hintereinander
     * @param table   je Stimme Offset in Samples, Rate, Pegel links, Pegel rechts
     * @param frames  Frames je Block, Vielfaches von 4
     * @param output  Ziel für {@code 2 * frames} Werte (links, dann rechts)
     * @param done    Rückruf
     */
    public void mix(byte[] module, float[] samples, float[][] table, int frames, float[] output, Done done) {
        float[] flat = new float[table.length * 4];
        for (int v = 0; v < table.length; v++) {
            System.arraycopy(table[v], 0, flat, v * 4, 4);
        }
        Int8Array binary = new Int8Array(module.length);
        for (int i = 0; i < module.length; i++) {
            binary.set(i, module[i]);
        }
        JSObject job = mixJob(binary, samples, flat, frames);
        mix(pool, job, error -> {
            if (error == null) {
                for (int i = 0; i < output.length; i++) {
                    output[i] = sum(job, i, size(pool), frames);
                }
            }
            done.done(error);
        });
    }

    @Override
    public void close() {
        terminate(pool);
    }

    @JSBody(script = "return self.crossOriginIsolated === true;")
    private static native boolean isolated();

    @JSBody(params = {"count", "script"}, script = """
            return Array.from({ length: count }, () => new Worker(script));""")
    private static native JSObject create(int count, String script);

    @JSBody(params = "pool", script = "return pool.length;")
    private static native int size(JSObject pool);

    @JSBody(params = "pool", script = "pool.forEach(w => w.terminate());")
    private static native void terminate(JSObject pool);

    @JSBody(params = {"pool", "images", "done"}, script = """
            const counter = new SharedArrayBuffer(4);
            let open = pool.length, failure = null;
            pool.forEach(worker => {
              worker.onmessage = e => {
                if (!e.data.ok) { failure = e.data.error; }
                images.retries = (images.retries || 0) + (e.data.retries || 0);
                if (--open === 0) { done(failure); }
              };
              worker.onerror = e => { failure = e.message; if (--open === 0) { done(failure); } };
              worker.postMessage({ type: 'decode', counter: counter, input: images.input,
                output: images.output, items: images.items });
            });""")
    private static native void decode(JSObject pool, JSObject images, Done done);

    @JSBody(params = {"binary", "samples", "table", "frames"}, script = """
            const shared = new SharedArrayBuffer(samples.length * 4);
            new Float32Array(shared).set(samples);
            const voices = [];
            for (let v = 0; v < table.length; v += 4) {
              voices.push({ offset: table[v], rate: table[v + 1], left: table[v + 2], right: table[v + 3] });
            }
            return { type: 'mix', module: binary, samples: shared, table: voices, voices: voices.length,
              frames: frames };""")
    private static native JSObject mixJob(Int8Array binary, float[] samples, float[] table, int frames);

    @JSBody(params = {"pool", "job", "done"}, script = """
            job.output = new SharedArrayBuffer(pool.length * job.frames * 8);
            let open = pool.length, failure = null;
            pool.forEach((worker, index) => {
              worker.onmessage = e => {
                if (!e.data.ok) { failure = e.data.error; }
                if (--open === 0) { done(failure); }
              };
              worker.postMessage(Object.assign({}, job, { first: index, stride: pool.length }));
            });""")
    private static native void mix(JSObject pool, JSObject job, Done done);

    @JSBody(params = {"job", "index", "workers", "frames"}, script = """
            const all = new Float32Array(job.output);
            let total = 0;
            for (let w = 0; w < workers; w++) { total += all[w * frames * 2 + index]; }
            return total;""")
    private static native float sum(JSObject job, int index, int workers, int frames);
}
