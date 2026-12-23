package de.swfdtf.web.opfs;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/** Testseite zu {@code #5521}: gleicht nach einem Klick den Cache ab und vermerkt das Ergebnis. */
public final class OpfsCachePage {

    private OpfsCachePage() {
    }

    /**
     * Wartet auf den Klick, damit die Abnahme vorher das Netz trennen kann.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        OpfsAssetCache[] cache = new OpfsAssetCache[1];
        cache[0] = new OpfsAssetCache("opfs.worker.js",
                () -> onClick(() -> cache[0].sync("manifest.json", "assets/", OpfsCachePage::publish)));
    }

    @JSFunctor
    private interface Click extends JSObject {
        void clicked();
    }

    @JSBody(params = "click", script = """
            document.addEventListener('click', () => click(), { once: true });
            document.body.dataset.ready = 'true';""")
    private static native void onClick(Click click);

    @JSBody(params = {"ok", "result"}, script = """
            document.body.dataset.ok = String(ok);
            document.body.dataset.result = result;""")
    private static native void publish(boolean ok, String result);
}
