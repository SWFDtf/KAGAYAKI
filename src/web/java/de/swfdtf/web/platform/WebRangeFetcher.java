package de.swfdtf.web.platform;

import de.swfdtf.platform.RangeFetcher;
import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Uint8Array;

import java.io.IOException;
import java.net.URI;

/**
 * {@link RangeFetcher} über die Fetch-API mit {@code Range}-Header ({@code #5439}). Verlangt der Server statt
 * {@code 206} eine Vollantwort, bricht der Abruf ab, damit nicht das ganze Archiv geladen wird.
 *
 * <p>Zählt die empfangenen Bytes in {@link #bytesReceived()}, damit der Test die Übertragung messen kann.</p>
 */
public final class WebRangeFetcher implements RangeFetcher {

    private long received;

    /**
     * Gesamte Antwortgröße aller bisherigen Abrufe.
     *
     * @return Bytes, die der Browser empfangen hat
     */
    public long bytesReceived() {
        return received;
    }

    @Override
    public Part fetch(URI uri, long offset, long length) throws IOException {
        if (offset < 0 || length <= 0) {
            throw new IllegalArgumentException("Ungültiger Bereich: " + offset + "+" + length);
        }
        Part part = awaitPart(uri.toString(), offset, length);
        received += part.data().length;
        return part;
    }

    @JSFunctor
    private interface Fetched extends JSObject {
        void done(String error, Uint8Array data, double total);
    }

    @Async
    private static native Part awaitPart(String url, double offset, double length) throws IOException;

    private static void awaitPart(String url, double offset, double length, AsyncCallback<Part> callback) {
        startFetch(url, offset, length, (error, data, total) -> {
            if (error != null) {
                callback.error(new IOException(error));
            } else {
                callback.complete(new Part(toBytes(data), (long) total));
            }
        });
    }

    private static byte[] toBytes(Uint8Array data) {
        byte[] bytes = new byte[data.getLength()];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) data.get(i);
        }
        return bytes;
    }

    @JSBody(params = {"url", "offset", "length", "done"}, script = """
            fetch(url, { headers: { Range: 'bytes=' + offset + '-' + (offset + length - 1) } })
              .then(async r => {
                if (r.status !== 206) { done('HTTP ' + r.status + ' statt 206', null, 0); return; }
                const total = parseInt((r.headers.get('Content-Range') || '').split('/').pop(), 10);
                done(null, new Uint8Array(await r.arrayBuffer()), total);
              }, e => done(String(e), null, 0));""")
    private static native void startFetch(String url, double offset, double length, Fetched done);
}
