package de.swfdtf.platform;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Plattformneutrale Store-Schnittstelle für Spiel-Code ({@code #2826}): Achievements, Cloud-Saves, Benutzer-ID,
 * Overlay-Status und UGC-Workshop. Spiel-Code ruft ausschließlich diese Schnittstelle auf — identisch unter Steam,
 * GOG, Epic und der DRM-freien Standalone-Version. Implementierungen: {@link SdkStorefrontService} (Store-SDK über
 * {@link StoreSdkBridge} mit automatischem Offline-Fallback) und {@link OfflineStorefrontService}.
 */
public interface StorefrontService {

    /** Zustand des Store-Overlays. */
    enum OverlayStatus {
        /** Kein Overlay vorhanden (z. B. Standalone oder SDK offline). */
        UNAVAILABLE,
        /** Overlay verfügbar, aber geschlossen. */
        INACTIVE,
        /** Overlay ist geöffnet (Spiel sollte pausieren). */
        ACTIVE
    }

    /**
     * Ein Workshop-/UGC-Eintrag.
     *
     * @param id        store-spezifische Kennung
     * @param title     Titel
     * @param sizeBytes Inhaltsgröße in Bytes
     */
    record WorkshopItem(String id, String title, long sizeBytes) {
    }

    /**
     * Liefert die Plattform, deren Dienste tatsächlich genutzt werden.
     *
     * @return aktive Plattform ({@link StorefrontKind#STANDALONE} im Offline-Fallback)
     */
    StorefrontKind kind();

    /**
     * Liefert die stabile Benutzer-ID der Plattform.
     *
     * @return Benutzer-ID
     */
    String userId();

    /**
     * Schaltet ein Achievement frei (idempotent).
     *
     * @param achievementId spielinterne Achievement-ID
     * @return {@code true}, wenn es neu freigeschaltet wurde
     */
    boolean unlockAchievement(String achievementId);

    /**
     * Prüft, ob ein Achievement freigeschaltet ist.
     *
     * @param achievementId spielinterne Achievement-ID
     * @return {@code true}, wenn freigeschaltet
     */
    boolean isAchievementUnlocked(String achievementId);

    /**
     * Liefert alle freigeschalteten Achievements (spielinterne IDs).
     *
     * @return sortierte, unveränderliche Menge
     */
    Set<String> unlockedAchievements();

    /**
     * Schreibt einen Cloud-Save.
     *
     * @param slot Slot-Name ({@code [A-Za-z0-9_.-]+})
     * @param data Inhalt
     */
    void writeCloudSave(String slot, byte[] data);

    /**
     * Liest einen Cloud-Save.
     *
     * @param slot Slot-Name
     * @return Inhalt oder leer
     */
    Optional<byte[]> readCloudSave(String slot);

    /**
     * Liefert den Overlay-Status.
     *
     * @return Overlay-Status
     */
    OverlayStatus overlayStatus();

    /**
     * Liefert die abonnierten bzw. lokal installierten Workshop-Einträge.
     *
     * @return Einträge
     */
    List<WorkshopItem> workshopItems();

    /**
     * Veröffentlicht einen Workshop-Eintrag.
     *
     * @param title   Titel
     * @param content Inhalt
     * @return veröffentlichter Eintrag
     */
    WorkshopItem publishWorkshopItem(String title, byte[] content);
}
