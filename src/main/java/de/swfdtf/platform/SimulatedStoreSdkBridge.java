package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Headless Referenz-Adapter für Steam, GOG und Epic ({@code #2826}): bildet den Zustand eines Store-Clients im
 * Speicher nach (Konto, Achievements unter store-spezifischen Kennungen, Cloud-Speicher, Overlay, UGC) und
 * protokolliert jeden SDK-Aufruf. Der Client lässt sich „beenden“ ({@link #setClientRunning(boolean)}), um den
 * Offline-Fallback zu prüfen. Echte Adapter binden Steamworks, das GOG-Galaxy-SDK bzw. Epic Online Services an.
 */
public final class SimulatedStoreSdkBridge implements StoreSdkBridge {

    private final StorefrontKind kind;
    private final String userId;
    private final Set<String> knownAchievements;
    private final Set<String> unlocked = new TreeSet<>();
    private final Map<String, byte[]> cloud = new HashMap<>();
    private final Map<String, StorefrontService.WorkshopItem> items = new LinkedHashMap<>();
    private final List<String> calls = new ArrayList<>();
    private boolean running = true;
    private boolean initialized;
    private boolean overlay;

    /**
     * Erzeugt einen simulierten Store-Client.
     *
     * @param kind              Plattform (nicht {@link StorefrontKind#STANDALONE})
     * @param userId            Benutzer-ID des angemeldeten Kontos
     * @param knownAchievements im Store hinterlegte Achievement-Kennungen
     */
    public SimulatedStoreSdkBridge(StorefrontKind kind, String userId, Set<String> knownAchievements) {
        if (kind == StorefrontKind.STANDALONE) {
            throw new IllegalArgumentException("STANDALONE hat kein Store-SDK");
        }
        this.kind = kind;
        this.userId = Objects.requireNonNull(userId, "userId");
        this.knownAchievements = Set.copyOf(knownAchievements);
    }

    /**
     * Startet oder beendet den simulierten Store-Client.
     *
     * @param running {@code true} = Client läuft
     */
    public synchronized void setClientRunning(boolean running) {
        this.running = running;
    }

    /**
     * Öffnet oder schließt das simulierte Overlay.
     *
     * @param active {@code true} = geöffnet
     */
    public synchronized void setOverlayActive(boolean active) {
        this.overlay = active;
    }

    /**
     * Liefert das Protokoll aller SDK-Aufrufe, z. B. {@code setAchievement(ACH_WIN)}.
     *
     * @return unveränderliche Kopie
     */
    public synchronized List<String> calls() {
        return List.copyOf(calls);
    }

    /**
     * Liefert die im Store freigeschalteten Kennungen.
     *
     * @return unveränderliche Menge
     */
    public synchronized Set<String> storeUnlocked() {
        return Collections.unmodifiableSet(new TreeSet<>(unlocked));
    }

    @Override
    public StorefrontKind kind() {
        return kind;
    }

    @Override
    public synchronized boolean initialize() {
        calls.add("initialize()");
        initialized = running;
        return initialized;
    }

    @Override
    public synchronized String userId() {
        check("userId()");
        return userId;
    }

    @Override
    public synchronized void setAchievement(String storeAchievementId) {
        check("setAchievement(" + storeAchievementId + ")");
        if (!knownAchievements.contains(storeAchievementId)) {
            throw new IllegalArgumentException("Unbekanntes " + kind + "-Achievement: " + storeAchievementId);
        }
        unlocked.add(storeAchievementId);
    }

    @Override
    public synchronized boolean achievement(String storeAchievementId) {
        check("achievement(" + storeAchievementId + ")");
        return unlocked.contains(storeAchievementId);
    }

    @Override
    public synchronized void cloudWrite(String name, byte[] data) {
        check("cloudWrite(" + name + ")");
        cloud.put(name, data.clone());
    }

    @Override
    public synchronized Optional<byte[]> cloudRead(String name) {
        check("cloudRead(" + name + ")");
        byte[] data = cloud.get(name);
        return data == null ? Optional.empty() : Optional.of(data.clone());
    }

    @Override
    public synchronized boolean overlayActive() {
        check("overlayActive()");
        return overlay;
    }

    @Override
    public synchronized List<StorefrontService.WorkshopItem> subscribedItems() {
        check("subscribedItems()");
        return List.copyOf(items.values());
    }

    @Override
    public synchronized StorefrontService.WorkshopItem publishItem(String title, byte[] content) {
        check("publishItem(" + title + ")");
        String id = kind.name().toLowerCase(java.util.Locale.ROOT) + "-ugc-" + (items.size() + 1);
        StorefrontService.WorkshopItem item = new StorefrontService.WorkshopItem(id, title, content.length);
        items.put(id, item);
        return item;
    }

    private void check(String call) {
        calls.add(call);
        if (!running || !initialized) {
            throw new StoreSdkException(kind + "-Client nicht erreichbar: " + call);
        }
    }
}
