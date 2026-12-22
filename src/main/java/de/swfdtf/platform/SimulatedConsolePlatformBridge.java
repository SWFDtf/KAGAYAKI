package de.swfdtf.platform;

import de.swfdtf.core.VirtualFileSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Mock-Implementierung von {@link ConsolePlatformBridge} ({@code #5491}) für Tests ohne Konsolen-SDK.
 *
 * <p>Protokolliert angezeigte Dialoge und lässt die Suspend-Erlaubnis von außen umschalten.</p>
 */
public final class SimulatedConsolePlatformBridge implements ConsolePlatformBridge {

    private final String userId;
    private final VirtualFileSystem storage;
    private final boolean confirmAnswer;
    private final List<String> dialogTitles = new ArrayList<>();
    private boolean suspendAllowed = true;

    /**
     * Erzeugt eine simulierte Konsole.
     *
     * @param userId        Benutzer-ID, nicht leer
     * @param storage       Speicher unter {@code user://}
     * @param confirmAnswer Antwort auf jeden Bestätigungsdialog
     */
    public SimulatedConsolePlatformBridge(String userId, VirtualFileSystem storage, boolean confirmAnswer) {
        Objects.requireNonNull(userId, "userId");
        if (userId.isBlank()) {
            throw new IllegalArgumentException("userId must not be blank");
        }
        this.userId = userId;
        this.storage = Objects.requireNonNull(storage, "storage");
        this.confirmAnswer = confirmAnswer;
    }

    /**
     * Erlaubt oder verbietet das Pausieren, z. B. während eines Konsolen-Ladevorgangs.
     *
     * @param allowed {@code true} = Suspend wird angenommen
     */
    public synchronized void setSuspendAllowed(boolean allowed) {
        this.suspendAllowed = allowed;
    }

    /**
     * Liefert die Titel aller bisher angezeigten Dialoge in Anzeigereihenfolge.
     *
     * @return unveränderliche Kopie
     */
    public synchronized List<String> dialogTitles() {
        return List.copyOf(dialogTitles);
    }

    @Override
    public String userId() {
        return userId;
    }

    @Override
    public VirtualFileSystem storage() {
        return storage;
    }

    @Override
    public synchronized boolean requestSuspend() {
        return suspendAllowed;
    }

    @Override
    public synchronized boolean confirm(String title, String message) {
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(title, "title");
        if (title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        dialogTitles.add(title);
        return confirmAnswer;
    }
}
