package de.swfdtf.web.storage;

import de.swfdtf.platform.IndexedDbBackend;
import de.swfdtf.platform.IndexedDbSaveStore;
import de.swfdtf.platform.QuotaExceededException;
import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.core.JSString;
import org.teavm.jso.typedarrays.Uint8Array;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * {@link IndexedDbBackend} auf der echten IndexedDB des Browsers ({@code #5438}).
 *
 * <p>Schreibvorgänge werden gesammelt und mit {@link Transaction#commit()} in <em>einer</em>
 * {@code readwrite}-Transaktion übernommen. Die Aufrufe blockieren den aufrufenden TeaVM-Thread, nicht die Seite;
 * sie dürfen deshalb nur aus {@code main} oder einem {@link Thread} kommen, nie direkt aus einem DOM-Ereignis.</p>
 */
public final class BrowserIndexedDbBackend implements IndexedDbBackend {

    /** Ersatzquota, wenn der Browser keine Schätzung liefert (überläuft beim Prozentrechnen nicht). */
    private static final long UNKNOWN_QUOTA = Long.MAX_VALUE / 200;

    private final JSObject database;

    /**
     * Öffnet (oder legt an) die Datenbank mit den Stores {@code saves} und {@code settings}.
     *
     * @param name Datenbankname
     * @throws IOException wenn IndexedDB nicht geöffnet werden kann
     */
    public BrowserIndexedDbBackend(String name) throws IOException {
        Objects.requireNonNull(name, "name");
        this.database = check(await(done -> open(name, IndexedDbSaveStore.SAVES, IndexedDbSaveStore.SETTINGS, done)));
    }

    @Override
    public Transaction begin() {
        return new Tx();
    }

    @Override
    public StorageEstimate estimate() throws IOException {
        JSObject value = check(await(BrowserIndexedDbBackend::storageEstimate));
        if (value == null) {
            return new StorageEstimate(0, UNKNOWN_QUOTA);
        }
        return new StorageEstimate((long) field(value, "usage"), (long) field(value, "quota"));
    }

    private final class Tx implements Transaction {

        // Schlüssel "store\0key"; Wert null bedeutet Löschen.
        private final Map<String, byte[]> pending = new LinkedHashMap<>();

        @Override
        public byte[] get(String store, String key) throws IOException {
            String id = store + '\0' + key;
            if (pending.containsKey(id)) {
                byte[] value = pending.get(id);
                return value == null ? null : value.clone();
            }
            JSObject raw = check(await(done -> read(database, store, key, done)));
            if (raw == null) {
                return null;
            }
            Uint8Array array = (Uint8Array) raw;
            byte[] out = new byte[array.getLength()];
            for (int i = 0; i < out.length; i++) {
                out[i] = (byte) array.get(i);
            }
            return out;
        }

        @Override
        public void put(String store, String key, byte[] value) {
            pending.put(store + '\0' + key, value.clone());
        }

        @Override
        public void delete(String store, String key) {
            pending.put(store + '\0' + key, null);
        }

        @Override
        @SuppressWarnings("unchecked")
        public List<String> keys(String store) throws IOException {
            JSArray<JSString> raw = (JSArray<JSString>) check(await(done -> readKeys(database, store, done)));
            List<String> keys = new ArrayList<>();
            for (int i = 0; i < raw.getLength(); i++) {
                keys.add(raw.get(i).stringValue());
            }
            pending.forEach((id, value) -> {
                int split = id.indexOf('\0');
                if (id.substring(0, split).equals(store)) {
                    String key = id.substring(split + 1);
                    keys.remove(key);
                    if (value != null) {
                        keys.add(key);
                    }
                }
            });
            return keys;
        }

        @Override
        public void commit() throws IOException {
            JSArray<JSObject> operations = new JSArray<>();
            for (Map.Entry<String, byte[]> entry : pending.entrySet()) {
                int split = entry.getKey().indexOf('\0');
                operations.push(operation(entry.getKey().substring(0, split), entry.getKey().substring(split + 1),
                        entry.getValue() == null ? null : toArray(entry.getValue())));
            }
            check(await(done -> write(database, operations, done)));
            pending.clear();
        }

        @Override
        public void close() {
            pending.clear();
        }
    }

    private static Uint8Array toArray(byte[] data) {
        Uint8Array array = new Uint8Array(data.length);
        for (int i = 0; i < data.length; i++) {
            array.set(i, (short) (data[i] & 0xFF));
        }
        return array;
    }

    /** Rückruf aus JavaScript: genau eines von Wert oder Fehlername. */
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
        if (outcome.error() == null) {
            return outcome.value();
        }
        if ("QuotaExceededError".equals(outcome.error())) {
            throw new QuotaExceededException(outcome.error());
        }
        throw new IOException("IndexedDB: " + outcome.error());
    }

    @Async
    private static native Outcome await(Request request);

    private static void await(Request request, AsyncCallback<Outcome> callback) {
        request.start((value, error) -> callback.complete(new Outcome(value, error)));
    }

    @JSBody(params = {"name", "saves", "settings", "done"}, script = """
            try {
              const request = indexedDB.open(name, 1);
              request.onupgradeneeded = () => {
                request.result.createObjectStore(saves);
                request.result.createObjectStore(settings);
              };
              request.onsuccess = () => done(request.result, null);
              request.onerror = () => done(null, request.error.name);
            } catch (e) { done(null, e.name); }""")
    private static native void open(String name, String saves, String settings, Done done);

    @JSBody(params = {"db", "store", "key", "done"}, script = """
            try {
              const request = db.transaction(store, 'readonly').objectStore(store).get(key);
              request.onsuccess = () => done(request.result === undefined ? null : request.result, null);
              request.onerror = () => done(null, request.error.name);
            } catch (e) { done(null, e.name); }""")
    private static native void read(JSObject db, String store, String key, Done done);

    @JSBody(params = {"db", "store", "done"}, script = """
            try {
              const request = db.transaction(store, 'readonly').objectStore(store).getAllKeys();
              request.onsuccess = () => done(request.result, null);
              request.onerror = () => done(null, request.error.name);
            } catch (e) { done(null, e.name); }""")
    private static native void readKeys(JSObject db, String store, Done done);

    @JSBody(params = {"store", "key", "value"}, script = "return { store: store, key: key, value: value };")
    private static native JSObject operation(String store, String key, Uint8Array value);

    @JSBody(params = {"db", "operations", "done"}, script = """
            let tx;
            try {
              tx = db.transaction(Array.from(db.objectStoreNames), 'readwrite');
              let failure = null;
              tx.oncomplete = () => done(null, null);
              tx.onerror = event => { failure = event.target.error; };
              tx.onabort = () => done(null, (tx.error || failure || { name: 'AbortError' }).name);
              for (const op of operations) {
                const store = tx.objectStore(op.store);
                if (op.value === null) { store.delete(op.key); } else { store.put(op.value, op.key); }
              }
            } catch (e) {
              if (tx) { tx.onabort = null; try { tx.abort(); } catch (ignored) { } }
              done(null, e.name);
            }""")
    private static native void write(JSObject db, JSArray<JSObject> operations, Done done);

    @JSBody(params = "done", script = """
            if (!navigator.storage || !navigator.storage.estimate) { done(null, null); return; }
            navigator.storage.estimate().then(e => done(e, null), e => done(null, e.name));""")
    private static native void storageEstimate(Done done);

    @JSBody(params = {"object", "name"}, script = "return object[name] || 0;")
    private static native double field(JSObject object, String name);
}
