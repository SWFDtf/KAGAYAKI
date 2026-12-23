package de.swfdtf.web.worker;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * Stapel komprimierter Bilder samt Zielpuffer für die RGBA-Pixel, beides in {@code SharedArrayBuffer}
 * ({@code #5517}). Alle Bilder haben dieselbe Größe.
 */
public final class SharedImages {

    /** Empfänger des geladenen Stapels. */
    @JSFunctor
    public interface Loaded extends JSObject {
        /**
         * Die Dateien liegen im gemeinsamen Speicher.
         *
         * @param handle JS-Objekt mit {@code input}, {@code output}, {@code items}
         */
        void loaded(JSObject handle);
    }

    private final JSObject handle;

    private SharedImages(JSObject handle) {
        this.handle = handle;
    }

    /**
     * Lädt die Dateien {@code <prefix><i>.png} (ab 0).
     *
     * @param prefix Adresspräfix
     * @param count  Anzahl
     * @param width  Bildbreite
     * @param height Bildhöhe
     * @param ready  Empfänger
     */
    public static void load(String prefix, int count, int width, int height, Ready ready) {
        fetch(prefix, count, width * height * 4, handle -> ready.ready(new SharedImages(handle)));
    }

    /** Empfänger des fertigen Stapels. */
    @FunctionalInterface
    public interface Ready {
        /**
         * Stapel bereit.
         *
         * @param images Stapel
         */
        void ready(SharedImages images);
    }

    /**
     * Prüfsumme über alle dekodierten Pixel (Byte mal Kanalnummer 1 bis 4); löscht danach den Zielpuffer.
     *
     * @return gewichtete Summe modulo 2^32
     */
    public int takeChecksum() {
        return checksum(handle);
    }

    /**
     * Wiederholte Dekodierungen seit dem letzten Aufruf (siehe {@code decode.js}).
     *
     * @return Anzahl
     */
    public int takeRetries() {
        return retries(handle);
    }

    /**
     * Dekodiert alle Bilder nacheinander auf dem Haupt-Thread: Vergleichswert ohne Worker.
     *
     * @param done Rückruf
     */
    public void decodeOnMainThread(WebWorkerPool.Done done) {
        decodeHere(handle, done);
    }

    JSObject handle() {
        return handle;
    }

    @JSBody(params = {"prefix", "count", "pixels", "loaded"}, script = """
            Promise.all(Array.from({ length: count }, (_, i) =>
              fetch(prefix + i + '.png').then(r => r.arrayBuffer()))).then(files => {
              const input = new SharedArrayBuffer(files.reduce((sum, f) => sum + f.byteLength, 0));
              const bytes = new Uint8Array(input);
              let offset = 0;
              const items = files.map((f, i) => {
                bytes.set(new Uint8Array(f), offset);
                const item = { offset: offset, length: f.byteLength, target: i * pixels };
                offset += f.byteLength;
                return item;
              });
              loaded({ input: input, output: new SharedArrayBuffer(count * pixels), items: items });
            });""")
    private static native void fetch(String prefix, int count, int pixels, Loaded loaded);

    @JSBody(params = "images", script = """
            const output = new Uint8Array(images.output);
            let sum = 0;
            for (let i = 0; i < output.length; i++) { sum = (sum + output[i] * ((i & 3) + 1)) | 0; }
            output.fill(0);
            return sum;""")
    private static native int checksum(JSObject images);

    @JSBody(params = "images", script = """
            const count = (images.retries || 0) + (self.kagayakiRetries || 0);
            images.retries = 0;
            self.kagayakiRetries = 0;
            return count;""")
    private static native int retries(JSObject images);

    // decode.js wird einmal nachgeladen; die Worker binden dieselbe Datei per importScripts ein.
    @JSBody(params = {"images", "done"}, script = """
            const input = new Uint8Array(images.input);
            const output = new Uint8Array(images.output);
            const run = async () => {
              for (const item of images.items) {
                await kagayakiDecode(input.slice(item.offset, item.offset + item.length), output, item.target);
              }
              done(null);
            };
            const start = () => run().catch(e => done(String(e)));
            if (self.kagayakiDecode) { start(); return; }
            const script = document.createElement('script');
            script.src = 'decode.js';
            script.onload = start;
            script.onerror = () => done('decode.js fehlt');
            document.head.appendChild(script);""")
    private static native void decodeHere(JSObject images, WebWorkerPool.Done done);
}
