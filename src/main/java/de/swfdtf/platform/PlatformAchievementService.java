package de.swfdtf.platform;

import de.swfdtf.core.VirtualFileSystem;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Vereinheitlicht Freischaltungen über einen {@link AchievementRemote} mit persistenter Offline-Warteschlange
 * ({@code #5495}).
 *
 * <p>Freischaltungen werden sofort in die Warteschlange geschrieben und, falls der Dienst erreichbar ist, direkt
 * gemeldet. Bleibt der Dienst offline, wartet die Meldung im Speicher ({@code queueUri}) auch über einen Neustart
 * hinweg. Beim Abgleich fragt der Dienst zuerst den Zustand ab. Dadurch wird eine Kennung, die nach dem Senden,
 * aber vor dem Entfernen aus der Warteschlange unterbrochen wurde, nach dem Neustart nicht erneut gemeldet.</p>
 */
public final class PlatformAchievementService {

    private final AchievementRemote remote;
    private final VirtualFileSystem storage;
    private final String queueUri;
    private final Set<String> pending = new LinkedHashSet<>();

    /**
     * Erzeugt den Dienst und lädt eine vorhandene Warteschlange.
     *
     * @param remote   Erfolgsdienst der Plattform
     * @param storage  Speicher, in dem die Warteschlange liegt
     * @param queueUri Speicherort der Warteschlange, z. B. {@code user://achievements/pending.txt}
     * @throws UncheckedIOException wenn die Warteschlange nicht lesbar ist
     */
    public PlatformAchievementService(AchievementRemote remote, VirtualFileSystem storage, String queueUri) {
        this.remote = Objects.requireNonNull(remote, "remote");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.queueUri = Objects.requireNonNull(queueUri, "queueUri");
        pending.addAll(loadQueue());
    }

    /**
     * Schaltet eine Erfolgskennung frei und meldet sie, sofern der Dienst erreichbar ist.
     *
     * @param achievementId Erfolgskennung, nicht leer
     * @throws UncheckedIOException wenn die Warteschlange nicht geschrieben werden kann
     */
    public synchronized void unlock(String achievementId) {
        Objects.requireNonNull(achievementId, "achievementId");
        if (achievementId.isBlank()) {
            throw new IllegalArgumentException("achievementId must not be blank");
        }
        pending.add(achievementId);
        persist();
        flush();
    }

    /**
     * Meldet alle wartenden Kennungen, sofern der Dienst erreichbar ist. Bereits gemeldete Kennungen werden nicht
     * erneut gesendet.
     *
     * @return Anzahl der in diesem Aufruf neu gemeldeten Kennungen
     * @throws UncheckedIOException wenn die Warteschlange nicht geschrieben werden kann
     */
    public synchronized int flush() {
        if (!remote.isReachable()) {
            return 0;
        }
        int reported = 0;
        for (String id : new ArrayList<>(pending)) {
            if (!remote.isUnlocked(id)) {
                remote.unlock(id);
                reported++;
            }
            pending.remove(id);
            persist();
        }
        return reported;
    }

    /**
     * Liefert die noch nicht bestätigten Kennungen in Reihenfolge der Freischaltung.
     *
     * @return unveränderliche Kopie
     */
    public synchronized List<String> pending() {
        return List.copyOf(pending);
    }

    private List<String> loadQueue() {
        try {
            if (!storage.exists(queueUri)) {
                return List.of();
            }
            String text = new String(storage.read(queueUri), StandardCharsets.UTF_8);
            return text.lines().filter(line -> !line.isBlank()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Erfolgs-Warteschlange nicht lesbar: " + queueUri, e);
        }
    }

    private void persist() {
        try {
            storage.write(queueUri, String.join("\n", pending).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Erfolgs-Warteschlange nicht schreibbar: " + queueUri, e);
        }
    }
}
