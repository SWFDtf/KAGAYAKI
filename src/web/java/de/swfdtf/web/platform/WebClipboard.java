package de.swfdtf.web.platform;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * Browser-Zwischenablage über die asynchrone Clipboard-API ({@code #5504}). Die Operationen melden ihr Ergebnis über
 * einen Rückruf, weil {@code CompletableFuture} in der TeaVM-Klassenbibliothek nicht übersetzbar ist.
 *
 * <p>In den App-Hüllen läuft der Zugriff über {@code window.KagayakiHost} (Android-{@code ClipboardManager},
 * {@code UIPasteboard}), weil die WebView das Lesen nicht erlaubt.</p>
 *
 * <p>Lesen und Schreiben verlangen je nach Browser eine Nutzergeste oder eine Berechtigung; wird der Zugriff
 * abgelehnt, erhält der Rückruf eine Fehlermeldung.</p>
 */
public final class WebClipboard {

    /** Ergebnis einer Zwischenablage-Operation. */
    @FunctionalInterface
    public interface Result {
        /**
         * Wird genau einmal aufgerufen.
         *
         * @param error Fehlermeldung oder {@code null} bei Erfolg
         * @param text  gelesener Text beim Einfügen, sonst {@code null}
         */
        void complete(String error, String text);
    }

    /**
     * Schreibt Text in die Zwischenablage.
     *
     * @param text   Inhalt, Sonderzeichen bleiben erhalten
     * @param result Rückruf nach Abschluss
     */
    public void copy(String text, Result result) {
        writeText(text, (error, unused) -> result.complete(error, null));
    }

    /**
     * Liest Text aus der Zwischenablage.
     *
     * @param result Rückruf mit dem gelesenen Text
     */
    public void paste(Result result) {
        readText((error, text) -> result.complete(error, text));
    }

    @JSFunctor
    private interface Done extends JSObject {
        void done(String error, String text);
    }

    @JSBody(params = {"text", "done"}, script = """
            const h = window.KagayakiHost;
            if (h && h.copy) {
              Promise.resolve(h.copy(text)).then(() => done(null, null), e => done(String(e), null));
              return;
            }
            navigator.clipboard.writeText(text).then(() => done(null, null), e => done(String(e), null));""")
    private static native void writeText(String text, Done done);

    @JSBody(params = "done", script = """
            const h = window.KagayakiHost;
            if (h && h.paste) {
              Promise.resolve(h.paste()).then(t => done(null, t), e => done(String(e), null));
              return;
            }
            navigator.clipboard.readText().then(t => done(null, t), e => done(String(e), null));""")
    private static native void readText(Done done);
}
