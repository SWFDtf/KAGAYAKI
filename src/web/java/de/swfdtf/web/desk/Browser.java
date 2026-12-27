package de.swfdtf.web.desk;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int8Array;

/** Browser-Dienste, auf die der Spielfaden wartet: Bildfolge, Bild- und Schriftdekodierung. */
public final class Browser {

    @JSFunctor
    private interface Done extends JSObject {
        void done(JSObject result);
    }

    private Browser() {
    }

    /**
     * Lädt eine Datei der Seite.
     *
     * @param url relative Adresse
     * @return Inhalt
     */
    public static byte[] fetch(String url) {
        Int8Array data = request(url);
        if (data == null) {
            throw new IllegalStateException("Datei fehlt: " + url);
        }
        return data.copyToJavaArray();
    }

    @Async
    private static native Int8Array request(String url);

    private static void request(String url, AsyncCallback<Int8Array> callback) {
        get(url, result -> callback.complete((Int8Array) result));
    }

    @JSBody(params = {"url", "done"}, script = "fetch(url).then(function (r) { return r.ok ? r.arrayBuffer() : null; })"
            + ".then(function (b) { done(b ? new Int8Array(b) : null); }, function () { done(null); });")
    private static native void get(String url, Done done);

    /** Wartet auf das nächste Bild. */
    @Async
    public static native void nextFrame();

    private static void nextFrame(AsyncCallback<Void> callback) {
        raf(result -> callback.complete(null));
    }

    @JSBody(params = "done", script = "requestAnimationFrame(function () { done(null); });")
    private static native void raf(Done done);

    /**
     * Dekodiert PNG oder JPEG.
     *
     * @param data Dateiinhalt
     * @return Objekt mit {@code width}, {@code height}, {@code data} oder {@code null}
     */
    @Async
    public static native JSObject decodeImage(Int8Array data);

    private static void decodeImage(Int8Array data, AsyncCallback<JSObject> callback) {
        decode(data, callback::complete);
    }

    @JSBody(params = {"data", "done"}, script = "createImageBitmap(new Blob([data]), {premultiplyAlpha: 'none'})"
            + ".then(function (b) { var c = new OffscreenCanvas(b.width, b.height);"
            + "var x = c.getContext('2d', {willReadFrequently: true}); x.drawImage(b, 0, 0);"
            + "var d = x.getImageData(0, 0, b.width, b.height);"
            + "done({width: b.width, height: b.height, data: new Int8Array(d.data.buffer)}); },"
            + "function () { done(null); });")
    private static native void decode(Int8Array data, Done done);

    /**
     * Meldet eine Schrift an.
     *
     * @param family Name
     * @param data   Schriftdatei
     * @return {@code {}} bei Erfolg, sonst {@code null}
     */
    @Async
    public static native JSObject loadFont(String family, Int8Array data);

    private static void loadFont(String family, Int8Array data, AsyncCallback<JSObject> callback) {
        font(family, data, callback::complete);
    }

    @JSBody(params = {"family", "data", "done"}, script = "new FontFace(family, data.slice().buffer).load()"
            + ".then(function (f) { document.fonts.add(f); done({}); }, function () { done(null); });")
    private static native void font(String family, Int8Array data, Done done);
}
