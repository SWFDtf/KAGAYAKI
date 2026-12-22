package de.swfdtf.platform;

import de.swfdtf.core.VirtualFileSystem;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Plattform-Benutzerdienst ({@code #5494}): angemeldete Nutzer, Nutzerwechsel und getrennte Spielstände je Konto.
 *
 * <p>Jedes Konto bekommt unter {@code user://accounts/<hex>/saves/} einen eigenen Bereich. Die Kontokennung wird
 * hexkodiert, damit beliebige Zeichen keinen Pfad verändern können. Beim Wechsel wird die Spielstandsliste des neuen
 * Kontos sofort neu geladen und die Wechsel-Listener werden benachrichtigt.</p>
 */
public final class PlatformUserService {

    /** Präfix aller Kontobereiche im {@code user://}-Schema. */
    public static final String ACCOUNT_ROOT = "user://accounts/";

    /** Dateiendung der Spielstände. */
    public static final String SAVE_SUFFIX = ".ksav";

    /**
     * Angemeldetes Plattformkonto.
     *
     * @param id          stabile Kontokennung, nicht leer
     * @param displayName anzuzeigender Name, nicht leer
     */
    public record PlatformUser(String id, String displayName) {

        /**
         * Prüft die Felder.
         */
        public PlatformUser {
            requireText(id, "id");
            requireText(displayName, "displayName");
        }
    }

    private final VirtualFileSystem storage;
    private final List<PlatformUser> users;
    private final List<Consumer<PlatformUser>> switchListeners = new CopyOnWriteArrayList<>();
    private PlatformUser current;
    private List<String> saveSlots = List.of();

    /**
     * Erzeugt den Dienst mit einer Liste angemeldeter Konten; das erste Konto ist aktiv.
     *
     * @param storage Speicher unter {@code user://}
     * @param users   angemeldete Konten, mindestens eines, ohne doppelte IDs
     * @throws IllegalArgumentException bei leerer oder doppelter Kontoliste
     */
    public PlatformUserService(VirtualFileSystem storage, List<PlatformUser> users) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.users = List.copyOf(Objects.requireNonNull(users, "users"));
        if (this.users.isEmpty()) {
            throw new IllegalArgumentException("users must not be empty");
        }
        if (this.users.stream().map(PlatformUser::id).distinct().count() != this.users.size()) {
            throw new IllegalArgumentException("Doppelte Kontokennungen");
        }
        this.current = this.users.get(0);
        this.saveSlots = loadSaveSlots(current);
    }

    /**
     * Liefert alle angemeldeten Konten in Registrierungsreihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<PlatformUser> users() {
        return users;
    }

    /**
     * Liefert das aktuell aktive Konto.
     *
     * @return aktives Konto
     */
    public synchronized PlatformUser current() {
        return current;
    }

    /**
     * Liefert die Spielstandsliste des aktiven Kontos, sortiert.
     *
     * @return Dateinamen der {@code .ksav}-Stände
     */
    public synchronized List<String> saveSlots() {
        return saveSlots;
    }

    /**
     * Registriert einen Listener, der nach jedem Nutzerwechsel mit dem neuen Konto aufgerufen wird.
     *
     * @param listener Empfänger
     */
    public void onSwitch(Consumer<PlatformUser> listener) {
        switchListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Wechselt das aktive Konto, lädt dessen Spielstandsliste und benachrichtigt die Listener.
     *
     * @param userId Kennung eines angemeldeten Kontos
     * @throws IllegalArgumentException wenn das Konto nicht angemeldet ist
     */
    public void switchTo(String userId) {
        PlatformUser next;
        synchronized (this) {
            next = users.stream().filter(user -> user.id().equals(userId)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Konto nicht angemeldet: " + userId));
            current = next;
            saveSlots = loadSaveSlots(next);
        }
        for (Consumer<PlatformUser> listener : switchListeners) {
            listener.accept(next);
        }
    }

    /**
     * Liefert den Speicherbereich eines Kontos.
     *
     * @param userId Kontokennung
     * @return Wurzel, z. B. {@code user://accounts/616c696365/}
     */
    public static String storageRoot(String userId) {
        requireText(userId, "userId");
        return ACCOUNT_ROOT + HexFormat.of().formatHex(userId.getBytes(StandardCharsets.UTF_8)) + "/";
    }

    private List<String> loadSaveSlots(PlatformUser user) {
        String saves = storageRoot(user.id()) + "saves";
        try {
            List<String> names = new ArrayList<>();
            for (String entry : storage.list(saves)) {
                String name = entry.substring(entry.lastIndexOf('/') + 1);
                if (name.endsWith(SAVE_SUFFIX)) {
                    names.add(name);
                }
            }
            names.sort(null);
            return List.copyOf(names);
        } catch (IOException e) {
            throw new UncheckedIOException("Spielstände nicht lesbar: " + saves, e);
        }
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
