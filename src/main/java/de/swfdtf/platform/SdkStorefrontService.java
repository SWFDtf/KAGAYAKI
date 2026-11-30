package de.swfdtf.platform;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * {@link StorefrontService} über einen nativen Store-Adapter ({@link StoreSdkBridge}) mit automatischem
 * DRM-freien Offline-Fallback ({@code #2826}).
 *
 * <p>Spielinterne Achievement-IDs werden über eine Zuordnungstabelle auf store-spezifische Kennungen abgebildet
 * (fehlende Einträge = gleiche ID). Wirft der Adapter eine {@link StoreSdkException} (Client beendet, SDK nicht
 * bereit), schaltet der Dienst auf den {@link OfflineStorefrontService} um: Achievements und Cloud-Saves werden
 * dort gesichert und als ausstehend vorgemerkt; {@link #syncPending()} spielt sie nach, sobald das SDK wieder
 * erreichbar ist. Spiel-Code merkt davon nichts.</p>
 */
public final class SdkStorefrontService implements StorefrontService {

    private final StoreSdkBridge bridge;
    private final Map<String, String> achievementIds;
    private final OfflineStorefrontService offline;
    private final Set<String> pendingAchievements = new LinkedHashSet<>();
    private final Map<String, byte[]> pendingSaves = new LinkedHashMap<>();
    private boolean online = true;

    /**
     * Erzeugt den Dienst über ein bereits initialisiertes SDK.
     *
     * @param bridge         Store-Adapter
     * @param achievementIds spielinterne ID → store-spezifische Kennung
     * @param offline        Offline-Dienst für den Fallback
     */
    public SdkStorefrontService(StoreSdkBridge bridge, Map<String, String> achievementIds,
                                OfflineStorefrontService offline) {
        this.bridge = Objects.requireNonNull(bridge, "bridge");
        this.achievementIds = Map.copyOf(achievementIds);
        this.offline = Objects.requireNonNull(offline, "offline");
    }

    /**
     * Liefert, ob der Dienst aktuell das Store-SDK nutzt.
     *
     * @return {@code false} im Offline-Fallback
     */
    public synchronized boolean isOnline() {
        return online;
    }

    /**
     * Liefert die Anzahl noch nicht an den Store übertragener Achievements und Saves.
     *
     * @return ausstehende Vorgänge
     */
    public synchronized int pendingCount() {
        return pendingAchievements.size() + pendingSaves.size();
    }

    /**
     * Versucht, ausstehende Achievements und Cloud-Saves an den Store zu übertragen.
     *
     * @return {@code true}, wenn danach nichts mehr aussteht und der Dienst wieder online ist
     */
    public synchronized boolean syncPending() {
        try {
            for (String id : List.copyOf(pendingAchievements)) {
                bridge.setAchievement(storeId(id));
                pendingAchievements.remove(id);
            }
            for (Map.Entry<String, byte[]> save : List.copyOf(pendingSaves.entrySet())) {
                bridge.cloudWrite(save.getKey(), save.getValue());
                pendingSaves.remove(save.getKey());
            }
            online = true;
        } catch (StoreSdkException ex) {
            online = false;
        }
        return online && pendingCount() == 0;
    }

    @Override
    public synchronized StorefrontKind kind() {
        return online ? bridge.kind() : StorefrontKind.STANDALONE;
    }

    @Override
    public synchronized String userId() {
        if (online) {
            try {
                return bridge.userId();
            } catch (StoreSdkException ex) {
                online = false;
            }
        }
        return offline.userId();
    }

    @Override
    public synchronized boolean unlockAchievement(String achievementId) {
        if (isAchievementUnlocked(achievementId)) {
            return false;
        }
        offline.unlockAchievement(achievementId);
        if (online) {
            try {
                bridge.setAchievement(storeId(achievementId));
                return true;
            } catch (StoreSdkException ex) {
                online = false;
            }
        }
        pendingAchievements.add(achievementId);
        return true;
    }

    @Override
    public synchronized boolean isAchievementUnlocked(String achievementId) {
        if (offline.isAchievementUnlocked(achievementId)) {
            return true;
        }
        if (online) {
            try {
                return bridge.achievement(storeId(achievementId));
            } catch (StoreSdkException ex) {
                online = false;
            }
        }
        return false;
    }

    @Override
    public synchronized Set<String> unlockedAchievements() {
        Set<String> all = new TreeSet<>(offline.unlockedAchievements());
        if (online) {
            try {
                for (Map.Entry<String, String> e : achievementIds.entrySet()) {
                    if (bridge.achievement(e.getValue())) {
                        all.add(e.getKey());
                    }
                }
            } catch (StoreSdkException ex) {
                online = false;
            }
        }
        return Collections.unmodifiableSet(all);
    }

    @Override
    public synchronized void writeCloudSave(String slot, byte[] data) {
        offline.writeCloudSave(slot, data);
        if (online) {
            try {
                bridge.cloudWrite(slot, data.clone());
                return;
            } catch (StoreSdkException ex) {
                online = false;
            }
        }
        pendingSaves.put(slot, data.clone());
    }

    @Override
    public synchronized Optional<byte[]> readCloudSave(String slot) {
        if (online && !pendingSaves.containsKey(slot)) {
            try {
                Optional<byte[]> remote = bridge.cloudRead(slot);
                if (remote.isPresent()) {
                    return remote;
                }
            } catch (StoreSdkException ex) {
                online = false;
            }
        }
        return offline.readCloudSave(slot);
    }

    @Override
    public synchronized OverlayStatus overlayStatus() {
        if (online) {
            try {
                return bridge.overlayActive() ? OverlayStatus.ACTIVE : OverlayStatus.INACTIVE;
            } catch (StoreSdkException ex) {
                online = false;
            }
        }
        return OverlayStatus.UNAVAILABLE;
    }

    @Override
    public synchronized List<WorkshopItem> workshopItems() {
        if (online) {
            try {
                return List.copyOf(bridge.subscribedItems());
            } catch (StoreSdkException ex) {
                online = false;
            }
        }
        return offline.workshopItems();
    }

    @Override
    public synchronized WorkshopItem publishWorkshopItem(String title, byte[] content) {
        if (online) {
            try {
                return bridge.publishItem(title, content.clone());
            } catch (StoreSdkException ex) {
                online = false;
            }
        }
        return offline.publishWorkshopItem(title, content);
    }

    private String storeId(String achievementId) {
        return achievementIds.getOrDefault(achievementId, achievementId);
    }
}
