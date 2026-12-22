package de.swfdtf.platform;

import de.swfdtf.core.VirtualFileSystem;

import java.util.Objects;

/**
 * Desktop-Referenzimplementierung von {@link ConsolePlatformBridge} ({@code #5491}).
 *
 * <p>Der Desktop kennt keine Suspend-Beschränkung. Systemdialoge sind in der headless Engine nicht verfügbar; sie
 * antworten deshalb mit dem beim Erzeugen festgelegten Wert.</p>
 */
public final class DesktopConsolePlatformBridge implements ConsolePlatformBridge {

    private final String userId;
    private final VirtualFileSystem storage;
    private final boolean headlessConfirmAnswer;

    /**
     * Erzeugt die Desktop-Brücke.
     *
     * @param userId                Kennung des Betriebssystem-Benutzers, nicht leer
     * @param storage               Speicher unter {@code user://}
     * @param headlessConfirmAnswer Antwort auf {@link #confirm(String, String)} ohne sichtbaren Dialog
     */
    public DesktopConsolePlatformBridge(String userId, VirtualFileSystem storage, boolean headlessConfirmAnswer) {
        this.userId = requireText(userId, "userId");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.headlessConfirmAnswer = headlessConfirmAnswer;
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
    public boolean requestSuspend() {
        return true;
    }

    @Override
    public boolean confirm(String title, String message) {
        requireText(title, "title");
        Objects.requireNonNull(message, "message");
        return headlessConfirmAnswer;
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
