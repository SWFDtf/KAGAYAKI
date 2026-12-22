package de.swfdtf.platform;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Geordnetes Beenden mit Speicherabfrage ({@code #5455}): Cmd+Q, das Schließen des Fensters und der Menüeintrag
 * „Beenden“ münden alle in {@link #requestQuit()}. Liegen ungespeicherte Änderungen vor, beendet die Anwendung
 * nicht sofort, sondern zeigt zuerst den Speichern-Dialog.
 */
public final class QuitCoordinator {

    /** Antwort des Nutzers im Speichern-Dialog. */
    public enum Answer {
        /** Speichern und danach beenden. */
        SAVE,
        /** Änderungen verwerfen und beenden. */
        DISCARD,
        /** Beenden abbrechen. */
        CANCEL
    }

    /** Zustand der offenen Dokumente. */
    public interface UnsavedChanges {

        /**
         * Prüft auf ungespeicherte Änderungen.
         *
         * @return {@code true}, wenn mindestens ein Dokument geändert ist
         */
        boolean hasUnsavedChanges();

        /**
         * Speichert alle geänderten Dokumente.
         *
         * @return {@code true}, wenn alles gespeichert werden konnte
         */
        boolean saveAll();
    }

    /** Zeigt den Speichern-Dialog an. */
    @FunctionalInterface
    public interface Prompt {

        /**
         * Zeigt den Dialog und meldet die Antwort des Nutzers, ohne den aufrufenden Thread zu blockieren.
         *
         * @param answer Rückruf, der genau einmal mit der Antwort aufgerufen wird
         */
        void ask(Consumer<Answer> answer);
    }

    private final UnsavedChanges documents;
    private final Prompt prompt;
    private final Runnable terminate;
    private boolean promptOpen;

    /**
     * Erzeugt den Koordinator.
     *
     * @param documents Zustand der Dokumente
     * @param prompt    Speichern-Dialog
     * @param terminate beendet die Anwendung endgültig
     */
    public QuitCoordinator(UnsavedChanges documents, Prompt prompt, Runnable terminate) {
        this.documents = Objects.requireNonNull(documents, "documents");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.terminate = Objects.requireNonNull(terminate, "terminate");
    }

    /**
     * Verarbeitet eine Beenden-Anfrage. Ohne ungespeicherte Änderungen wird sofort beendet; sonst erscheint der
     * Speichern-Dialog. Weitere Anfragen, solange der Dialog offen ist, werden ignoriert.
     *
     * @return {@code true}, wenn die Anwendung ohne Rückfrage beendet wird
     */
    public boolean requestQuit() {
        synchronized (this) {
            if (promptOpen) {
                return false;
            }
            if (!documents.hasUnsavedChanges()) {
                terminate.run();
                return true;
            }
            promptOpen = true;
        }
        prompt.ask(this::answered);
        return false;
    }

    /**
     * Prüft, ob der Speichern-Dialog gerade offen ist.
     *
     * @return {@code true} bei offenem Dialog
     */
    public synchronized boolean isPromptOpen() {
        return promptOpen;
    }

    private void answered(Answer answer) {
        synchronized (this) {
            promptOpen = false;
        }
        switch (answer) {
            case SAVE -> {
                if (documents.saveAll()) {
                    terminate.run();
                }
            }
            case DISCARD -> terminate.run();
            case CANCEL -> {
                // Anwendung läuft weiter
            }
        }
    }
}
