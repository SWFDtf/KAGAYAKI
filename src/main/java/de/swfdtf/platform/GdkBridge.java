package de.swfdtf.platform;

import de.swfdtf.core.VirtualFileSystem;

import java.util.Objects;

/**
 * Xbox-GDK-Laufzeitbrücke ({@code #5523}): implementiert {@link ConsolePlatformBridge} über {@link GdkServices}.
 *
 * <p>{@link #requestSuspend()} sichert beim Annehmen den Spielzustand über {@link SuspendableState};
 * {@link #resume()} stellt genau diesen Snapshot wieder her. Die Brücke ruft keine nativen GDK-Funktionen auf,
 * sie kapselt nur den Java-seitigen Ablauf.</p>
 */
public final class GdkBridge implements ConsolePlatformBridge {

    /**
     * Spielzustand, der beim Suspend gesichert und beim Resume wiederhergestellt wird.
     */
    public interface SuspendableState {

        /**
         * Serialisiert den vollständigen Spielzustand.
         *
         * @return Snapshot des Zustands
         */
        byte[] captureState();

        /**
         * Stellt einen zuvor gesicherten Zustand vollständig wieder her.
         *
         * @param snapshot Snapshot aus {@link #captureState()}
         */
        void restoreState(byte[] snapshot);
    }

    private final GdkServices services;
    private final String userId;
    private final VirtualFileSystem storage;
    private final SuspendableState state;
    private byte[] suspendSnapshot;

    /**
     * Erzeugt die GDK-Brücke.
     *
     * @param services Dienste der GDK-Laufzeit
     * @param storage  Speicher unter {@code user://}
     * @param state    Spielzustand für Suspend/Resume
     * @throws IllegalArgumentException wenn die Nutzer-ID leer ist
     */
    public GdkBridge(GdkServices services, VirtualFileSystem storage, SuspendableState state) {
        this.services = Objects.requireNonNull(services, "services");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.state = Objects.requireNonNull(state, "state");
        this.userId = requireText(services.currentUserId(), "userId");
    }

    @Override
    public String userId() {
        return userId;
    }

    @Override
    public VirtualFileSystem storage() {
        return storage;
    }

    /**
     * Nimmt eine Suspend-Anfrage an, sofern die GDK-Dienste dies erlauben, und sichert den Spielzustand.
     *
     * @return {@code true}, wenn der Zustand gesichert und die Anfrage angenommen wurde
     */
    @Override
    public synchronized boolean requestSuspend() {
        if (suspendSnapshot != null) {
            return true;
        }
        if (!services.suspendAllowed()) {
            return false;
        }
        byte[] snapshot = state.captureState();
        suspendSnapshot = snapshot.clone();
        return true;
    }

    /**
     * Stellt den beim Suspend gesicherten Spielzustand wieder her und hebt den Suspend-Zustand auf.
     *
     * @throws IllegalStateException wenn kein Suspend aktiv ist
     */
    public synchronized void resume() {
        if (suspendSnapshot == null) {
            throw new IllegalStateException("Kein Suspend aktiv, nichts wiederherzustellen");
        }
        state.restoreState(suspendSnapshot.clone());
        suspendSnapshot = null;
    }

    /**
     * Zeigt einen Systemdialog über die GDK-Dienste an.
     *
     * @param title   Titel, nicht leer
     * @param message anzuzeigender Text
     * @return {@code true}, wenn der Nutzer bestätigt hat
     * @throws IllegalArgumentException bei leerem Titel
     */
    @Override
    public boolean confirm(String title, String message) {
        requireText(title, "title");
        Objects.requireNonNull(message, "message");
        return services.confirm(title, message);
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
