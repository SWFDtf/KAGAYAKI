package de.swfdtf.web;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * Seitensichtbarkeits-Pause über die Page-Visibility-API ({@code #5580}): Solange der Tab verborgen ist, steht der
 * {@code AudioContext} ({@code suspend}); Zeitgeber fragen {@link #hidden()} ab und lassen ihre Zeit nicht laufen.
 */
public final class PageVisibility {

    private PageVisibility() {
    }

    /**
     * Ob die Seite gerade verborgen ist.
     *
     * @return {@code document.hidden}
     */
    @JSBody(script = "return document.hidden;")
    public static native boolean hidden();

    /**
     * Koppelt einen {@code AudioContext} an die Sichtbarkeit. Außerdem setzt die erste Nutzergeste ihn fort
     * (Autoplay-Richtlinie).
     *
     * @param context {@code AudioContext}
     * @param changed wird nach jedem Wechsel mit {@code document.hidden} aufgerufen
     */
    @JSBody(params = {"context", "changed"}, script = """
            const resume = () => { if (!document.hidden && context.state !== 'running') { context.resume(); } };
            document.addEventListener('pointerdown', resume, true);
            document.addEventListener('keydown', resume, true);
            document.addEventListener('visibilitychange', () => {
              if (document.hidden) { context.suspend(); } else { context.resume(); }
              changed(document.hidden);
            });""")
    public static native void bind(JSObject context, Listener changed);

    /** Rückruf bei einem Sichtbarkeitswechsel. */
    @JSFunctor
    public interface Listener extends JSObject {
        /**
         * Die Sichtbarkeit hat gewechselt.
         *
         * @param hidden neuer Zustand
         */
        void changed(boolean hidden);
    }
}
