package de.swfdtf.platform;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;

/**
 * Kompatibilitätsmodus für eingeschränkte Iframe-Sandboxen ({@code #5557}).
 *
 * <p>Ohne {@code allow-same-origin} wirft der Zugriff auf IndexedDB einen {@code SecurityError}. Dann halten
 * Spielstände nur im Arbeitsspeicher, und der Spieler erhält einen Hinweis. Ist Vollbild gesperrt, soll der
 * Aufrufer die Zeichenfläche auf die Fenstergröße des Iframes ziehen.</p>
 *
 * @param storage             Speicher für Spielstände
 * @param persistent          {@code true}, wenn Spielstände das Neuladen überstehen
 * @param fillWindowInsteadOfFullscreen {@code true}, wenn die Browser-Vollbildfunktion gesperrt ist
 * @param notices             Hinweise für den Spieler
 */
public record IframeSandboxMode(IndexedDbBackend storage, boolean persistent,
                                boolean fillWindowInsteadOfFullscreen, List<String> notices) {

    /** Hinweis bei flüchtigen Spielständen. */
    public static final String STORAGE_NOTICE =
            "Spielstände gehen beim Schließen dieser Seite verloren (eingeschränkte Einbettung).";

    /** Hinweis bei gesperrtem Vollbild. */
    public static final String FULLSCREEN_NOTICE =
            "Vollbild ist hier gesperrt; das Spiel füllt stattdessen das Fenster.";

    private static final long MEMORY_QUOTA_BYTES = 64L * 1024 * 1024;

    /** Kopiert die Hinweise. */
    public IframeSandboxMode {
        Objects.requireNonNull(storage, "storage");
        notices = List.copyOf(notices);
    }

    /**
     * Prüft die Umgebung und wählt die Ausweichlösungen.
     *
     * @param persistentStorage öffnet den dauerhaften Speicher; scheitert in der Sandbox mit einer Ausnahme
     * @param fullscreenAllowed {@code document.fullscreenEnabled}
     * @return gewählter Modus
     */
    public static IframeSandboxMode open(Callable<IndexedDbBackend> persistentStorage, boolean fullscreenAllowed) {
        Objects.requireNonNull(persistentStorage, "persistentStorage");
        List<String> notices = new ArrayList<>();
        IndexedDbBackend storage;
        boolean persistent = true;
        try {
            storage = persistentStorage.call();
            // Erst ein echter Zugriff zeigt, ob die Sandbox den Speicher erlaubt.
            storage.estimate();
        } catch (IOException | RuntimeException e) {
            storage = null;
            persistent = false;
        } catch (Exception e) {
            throw new IllegalStateException("Speicher nicht prüfbar", e);
        }
        if (!persistent) {
            storage = new InMemoryIndexedDbBackend(MEMORY_QUOTA_BYTES);
            notices.add(STORAGE_NOTICE);
        }
        if (!fullscreenAllowed) {
            notices.add(FULLSCREEN_NOTICE);
        }
        return new IframeSandboxMode(storage, persistent, !fullscreenAllowed, notices);
    }
}
