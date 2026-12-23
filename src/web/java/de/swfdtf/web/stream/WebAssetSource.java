package de.swfdtf.web.stream;

import de.swfdtf.platform.ChapterStreamLoader;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Uint8Array;

import java.util.function.Consumer;

/** {@link ChapterStreamLoader.Source} über {@code fetch} ({@code #5520}). */
public final class WebAssetSource implements ChapterStreamLoader.Source {

    /** Erzeugt die Quelle. */
    public WebAssetSource() {
    }

    @Override
    public void fetch(String url, Consumer<byte[]> data, Consumer<String> error) {
        start(url, (message, bytes) -> {
            if (message != null) {
                error.accept(message);
                return;
            }
            byte[] copy = new byte[bytes.getLength()];
            for (int i = 0; i < copy.length; i++) {
                copy[i] = (byte) bytes.get(i);
            }
            data.accept(copy);
        });
    }

    @JSFunctor
    private interface Fetched extends JSObject {
        void done(String error, Uint8Array data);
    }

    @JSBody(params = {"url", "done"}, script = """
            fetch(url).then(async r => {
              if (!r.ok) { done('HTTP ' + r.status, null); return; }
              done(null, new Uint8Array(await r.arrayBuffer()));
            }, e => done(String(e), null));""")
    private static native void start(String url, Fetched done);
}
