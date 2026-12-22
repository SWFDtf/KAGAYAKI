package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Audio-Freigabe-Schranke: zeigt „Zum Starten klicken“, bis eine Nutzergeste den {@code AudioContext} gemäß
 * Autoplay-Richtlinie entsperrt ({@code #5465}).
 *
 * <p>Audio-Starts vor der Freigabe ({@link #whenUnlocked(Runnable)}) werden gemerkt und unmittelbar nach der
 * ersten erfolgreichen Geste in der Aufrufreihenfolge ausgeführt — im selben Aufruf von
 * {@link #onUserGesture()}, also ohne Zwischenframe. Schlägt {@link AudioContextHandle#resume()} fehl, bleibt die
 * Schranke geschlossen und der Bildschirm sichtbar. Nicht thread-sicher; Aufruf aus dem Ereignis-Thread.</p>
 */
public final class AudioUnlockGate {

    /** Beschriftung des Wartebildschirms. */
    public static final String PROMPT_TEXT = "Zum Starten klicken";

    /** Zugriff auf den Browser-{@code AudioContext}. */
    public interface AudioContextHandle {

        /**
         * Versucht, den Kontext innerhalb einer Nutzergeste fortzusetzen.
         *
         * @return {@code true}, wenn der Kontext danach {@code running} ist
         */
        boolean resume();
    }

    private final AudioContextHandle context;
    private final List<Runnable> pending = new ArrayList<>();
    private boolean unlocked;

    /**
     * Erzeugt die Schranke.
     *
     * @param context {@code AudioContext}-Zugriff
     */
    public AudioUnlockGate(AudioContextHandle context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    /**
     * Gibt an, ob der Wartebildschirm angezeigt werden muss.
     *
     * @return {@code true} solange gesperrt
     */
    public boolean promptVisible() {
        return !unlocked;
    }

    /**
     * Gibt an, ob Audio freigegeben ist.
     *
     * @return {@code true} nach erfolgreicher Geste
     */
    public boolean isUnlocked() {
        return unlocked;
    }

    /**
     * Führt die Aktion sofort aus, wenn freigegeben, sonst unmittelbar nach der ersten Geste.
     *
     * @param action Audio-Start (z. B. Titelmusik)
     */
    public void whenUnlocked(Runnable action) {
        Objects.requireNonNull(action, "action");
        if (unlocked) {
            action.run();
        } else {
            pending.add(action);
        }
    }

    /**
     * Verarbeitet Klick, Tastendruck oder Touch.
     *
     * @return {@code true}, wenn dadurch entsperrt wurde
     */
    public boolean onUserGesture() {
        if (unlocked || !context.resume()) {
            return false;
        }
        unlocked = true;
        List<Runnable> run = new ArrayList<>(pending);
        pending.clear();
        run.forEach(Runnable::run);
        return true;
    }
}
