package de.swfdtf.web.platform;

import de.swfdtf.platform.AudioUnlockGate;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * Browser-{@code AudioContext} für die Freigabe-Schranke {@link AudioUnlockGate} ({@code #5465}).
 *
 * <p>{@code AudioContext.resume()} ist asynchron, die Schranke braucht aber sofort eine Antwort. Deshalb gilt die
 * Freigabe als erteilt, wenn der Kontext läuft oder die Anforderung in einer Nutzergeste steht
 * ({@code navigator.userActivation}). Ob der Kontext tatsächlich läuft, meldet {@link #onRunning(Runnable)}.</p>
 */
public final class WebAudioUnlock implements AudioUnlockGate.AudioContextHandle {

    private final JSObject context;

    /** Erzeugt den Kontext. Ohne vorherige Nutzergeste startet er im Zustand {@code suspended}. */
    public WebAudioUnlock() {
        this.context = createContext();
    }

    @Override
    public boolean resume() {
        return resumeInGesture(context);
    }

    /**
     * Aktueller Zustand des Kontexts.
     *
     * @return {@code suspended}, {@code running} oder {@code closed}
     */
    public String state() {
        return stateOf(context);
    }

    /**
     * Startet einen kurzen Testton (Platzhalter für die Titelmusik).
     */
    public void playTone() {
        startTone(context);
    }

    /**
     * Meldet, wenn der Kontext in den Zustand {@code running} wechselt.
     *
     * @param action Aktion, die einmal beim Wechsel läuft
     */
    public void onRunning(Runnable action) {
        onStateChange(context, () -> {
            if ("running".equals(stateOf(context))) {
                action.run();
            }
        });
    }

    @JSFunctor
    private interface Change extends JSObject {
        void changed();
    }

    @JSBody(script = "return new AudioContext({ latencyHint: 'interactive' });")
    private static native JSObject createContext();

    @JSBody(params = "context", script = """
            context.resume();
            return context.state === 'running' || !!(navigator.userActivation && navigator.userActivation.isActive);""")
    private static native boolean resumeInGesture(JSObject context);

    @JSBody(params = "context", script = "return context.state;")
    private static native String stateOf(JSObject context);

    @JSBody(params = "context", script = """
            const o = context.createOscillator();
            o.frequency.value = 440;
            o.connect(context.destination);
            o.start();
            document.body.dataset.tone = 'started';""")
    private static native void startTone(JSObject context);

    @JSBody(params = {"context", "listener"}, script = "context.onstatechange = () => listener();")
    private static native void onStateChange(JSObject context, Change listener);
}
