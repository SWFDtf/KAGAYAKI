package de.swfdtf.web;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * Verbindung zur App-Hülle (Android-WebView, iOS-{@code WKWebView}) über {@code window.KagayakiHost}. Jede Methode
 * ist optional; ohne Hülle (normaler Browser) passiert nichts. Die Hülle ruft umgekehrt
 * {@code window.kagayakiLifecycle}, {@code window.kagayakiTrim} und {@code window.kagayakiMemoryWarning} auf.
 */
public final class HostBridge {

    private HostBridge() {
    }

    /**
     * Ob die Hülle eine Methode anbietet.
     *
     * @param name Methodenname
     * @return {@code true}, wenn aufrufbar
     */
    @JSBody(params = "name", script = "const h = window.KagayakiHost; return !!(h && typeof h[name] === 'function');")
    public static native boolean has(String name);

    /**
     * Spiegelt einen Spielstand in den App-Speicher, der ins Auto-Backup geht ({@code #5471}).
     *
     * @param slot Slotname
     * @param data Inhalt
     */
    @JSBody(params = {"slot", "data"}, script = """
            const h = window.KagayakiHost;
            if (h && h.save) { h.save(slot, data); }""")
    public static native void save(String slot, String data);

    /**
     * Ruft eine Methode ohne Argument oder mit einem Text auf und wartet auf das Ergebnis. Nur aus einem TeaVM-Thread.
     *
     * @param name     Methodenname
     * @param argument Argument oder {@code null}
     * @return Ergebnis als Text oder {@code null}
     */
    @Async
    public static native String call(String name, String argument);

    private static void call(String name, String argument, AsyncCallback<String> callback) {
        invoke(name, argument, callback::complete);
    }

    /** Öffnet den Export der Spielstände (Android: Storage Access Framework). */
    @JSBody(script = "window.KagayakiHost.exportSaves();")
    public static native void exportSaves();

    /**
     * Android: gewünschte Bildrate ({@code #5474}).
     *
     * @param hz Rate
     */
    @JSBody(params = "hz", script = "window.KagayakiHost.setFrameRate(hz);")
    public static native void setFrameRate(float hz);

    /**
     * iOS: Bildratenbereich ({@code #5477}).
     *
     * @param minimum   unterste Rate
     * @param maximum   oberste Rate
     * @param preferred bevorzugte Rate
     */
    @JSBody(params = {"minimum", "maximum", "preferred"},
            script = "window.KagayakiHost.setFrameRateRange(minimum, maximum, preferred);")
    public static native void setFrameRateRange(int minimum, int maximum, int preferred);

    /**
     * Registriert die Rückrufe der Hülle.
     *
     * @param lifecycle App im Vordergrund ja/nein
     * @param trim      Android-{@code onTrimMemory}-Stufe
     * @param warning   iOS-Speicherwarnung
     */
    @JSBody(params = {"lifecycle", "trim", "warning"}, script = """
            window.kagayakiLifecycle = lifecycle;
            window.kagayakiTrim = trim;
            window.kagayakiMemoryWarning = warning;""")
    public static native void listen(Lifecycle lifecycle, Trim trim, Warning warning);

    /** Wechsel zwischen Vorder- und Hintergrund. */
    @JSFunctor
    public interface Lifecycle extends JSObject {
        /**
         * Meldet den Zustand.
         *
         * @param active {@code true} im Vordergrund
         */
        void changed(boolean active);
    }

    /** Speicherdruck unter Android. */
    @JSFunctor
    public interface Trim extends JSObject {
        /**
         * Meldet die Stufe.
         *
         * @param level Android-Konstante
         */
        void trim(int level);
    }

    /** Speicherwarnung unter iOS. */
    @JSFunctor
    public interface Warning extends JSObject {
        /** Meldet die Warnung. */
        void warn();
    }

    @JSFunctor
    private interface Done extends JSObject {
        void done(String value);
    }

    @JSBody(params = {"name", "argument", "done"}, script = """
            const h = window.KagayakiHost;
            if (!h || !h[name]) { done(null); return; }
            Promise.resolve(argument === null ? h[name]() : h[name](argument))
              .then(v => done(v === null || v === undefined ? null : String(v)), () => done(null));""")
    private static native void invoke(String name, String argument, Done done);
}
