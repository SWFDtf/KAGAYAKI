package de.swfdtf.web.opfs;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * Persistenter Asset-Cache im Origin Private File System ({@code #5521}). Die Arbeit erledigt
 * {@code opfs.worker.js} mit synchronen Zugriffshandles; geladen wird nur, was fehlt oder nicht zur Prüfsumme passt.
 */
public final class OpfsAssetCache {

    /** Ergebnis eines Abgleichs. */
    @JSFunctor
    public interface Done extends JSObject {
        /**
         * Abgleich beendet.
         *
         * @param ok     Erfolg
         * @param result JSON {@code {cache, network, bytes, millis}} oder Fehlermeldung
         */
        void done(boolean ok, String result);
    }

    /** Meldet, dass das Worker-Skript geladen ist. */
    @JSFunctor
    public interface Ready extends JSObject {
        /** Ab jetzt braucht der Cache für sich selbst kein Netz mehr. */
        void ready();
    }

    private final JSObject worker;

    /**
     * Startet den Worker sofort, damit sein Skript vor einem Netzausfall geladen ist.
     *
     * @param script Adresse von {@code opfs.worker.js}
     * @param ready  Rückruf, sobald der Worker läuft
     */
    public OpfsAssetCache(String script, Ready ready) {
        this.worker = create(script, ready);
    }

    /**
     * Stellt alle Assets des Manifests im OPFS sicher. Höchstens ein Abgleich gleichzeitig.
     *
     * @param manifest Adresse des Manifests, relativ zum Worker-Skript
     * @param base     Präfix der Asset-Adressen
     * @param done     Rückruf auf dem Haupt-Thread
     */
    public void sync(String manifest, String base, Done done) {
        start(worker, manifest, base, done);
    }

    @JSBody(params = {"script", "ready"}, script = """
            const worker = new Worker(script);
            worker.onmessage = () => ready();
            if (navigator.storage.persist) { navigator.storage.persist().catch(() => false); }
            return worker;""")
    private static native JSObject create(String script, Ready ready);

    @JSBody(params = {"worker", "manifest", "base", "done"}, script = """
            worker.onmessage = e => done(e.data.ok, e.data.result);
            worker.onerror = e => done(false, 'Worker-Fehler: ' + e.type + ' ' + e.message);
            worker.postMessage({ manifest: manifest, base: base });""")
    private static native void start(JSObject worker, String manifest, String base, Done done);
}
