package de.swfdtf.web.save;

import de.swfdtf.state.EphemeralBrowserWasmSaveBridge;
import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Uint8Array;

import java.io.IOException;

/**
 * {@link EphemeralBrowserWasmSaveBridge.ChunkStore} im Origin Private File System ({@code #2421}); je Block eine
 * Datei. Aufrufe nur aus TeaVM-Threads.
 */
public final class OpfsChunkStore implements EphemeralBrowserWasmSaveBridge.ChunkStore {

    private OpfsChunkStore() {
    }

    /**
     * Prüft durch einen echten Schreibvorgang, ob OPFS mit {@code createWritable} nutzbar ist.
     *
     * @return Ablage oder {@code null}, wenn der Browser das nicht kann
     */
    public static OpfsChunkStore openIfSupported() {
        OpfsChunkStore store = new OpfsChunkStore();
        try {
            store.put("probe", new byte[] {1});
            store.delete("probe");
            return store;
        } catch (IOException ex) {
            return null;
        }
    }

    @Override
    public void put(String key, byte[] data) throws IOException {
        Uint8Array array = Bytes.toJs(data);
        check(await(done -> write(fileName(key), array, done)));
    }

    @Override
    public byte[] get(String key) throws IOException {
        JSObject raw = check(await(done -> read(fileName(key), done)));
        return raw == null ? null : Bytes.toJava((Uint8Array) raw);
    }

    @Override
    public void delete(String key) throws IOException {
        check(await(done -> remove(fileName(key), done)));
    }

    private static String fileName(String key) {
        return "kagayaki-" + key.replace('/', '~');
    }

    @JSFunctor
    private interface Done extends JSObject {
        void done(JSObject value, String error);
    }

    private interface Request {
        void start(Done done);
    }

    private record Outcome(JSObject value, String error) {
    }

    private static JSObject check(Outcome outcome) throws IOException {
        if (outcome.error() != null) {
            throw new IOException("OPFS: " + outcome.error());
        }
        return outcome.value();
    }

    @Async
    private static native Outcome await(Request request);

    private static void await(Request request, AsyncCallback<Outcome> callback) {
        request.start((value, error) -> callback.complete(new Outcome(value, error)));
    }

    @JSBody(params = {"name", "data", "done"}, script = """
            (async () => {
              const root = await navigator.storage.getDirectory();
              const file = await root.getFileHandle(name, { create: true });
              const writable = await file.createWritable();
              await writable.write(data);
              await writable.close();
            })().then(() => done(null, null), e => done(null, e.name));""")
    private static native void write(String name, Uint8Array data, Done done);

    @JSBody(params = {"name", "done"}, script = """
            (async () => {
              const root = await navigator.storage.getDirectory();
              const file = await (await root.getFileHandle(name)).getFile();
              return new Uint8Array(await file.arrayBuffer());
            })().then(v => done(v, null), e => e.name === 'NotFoundError' ? done(null, null) : done(null, e.name));""")
    private static native void read(String name, Done done);

    @JSBody(params = {"name", "done"}, script = """
            navigator.storage.getDirectory().then(root => root.removeEntry(name))
              .then(() => done(null, null),
                e => e.name === 'NotFoundError' ? done(null, null) : done(null, e.name));""")
    private static native void remove(String name, Done done);
}
