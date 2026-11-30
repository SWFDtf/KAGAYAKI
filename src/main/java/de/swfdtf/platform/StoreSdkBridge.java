package de.swfdtf.platform;

import java.util.List;
import java.util.Optional;

/**
 * SPI für einen nativen Store-SDK-Adapter (Steamworks, GOG Galaxy, Epic Online Services) ({@code #2826}).
 *
 * <p>Ein Adapter übersetzt nur noch auf die SDK-Aufrufe; Achievement-Zuordnung, Idempotenz und Offline-Fallback
 * übernimmt {@link SdkStorefrontService}. Alle Methoden außer {@link #kind()} und {@link #initialize()} dürfen
 * {@link StoreSdkException} werfen, wenn der Store-Client nicht (mehr) erreichbar ist. Headless-Referenz:
 * {@link SimulatedStoreSdkBridge}.</p>
 */
public interface StoreSdkBridge {

    /**
     * Liefert die Plattform des Adapters.
     *
     * @return Plattform
     */
    StorefrontKind kind();

    /**
     * Initialisiert das SDK (z. B. {@code SteamAPI_Init}).
     *
     * @return {@code true}, wenn der Store-Client läuft und das SDK bereit ist
     */
    boolean initialize();

    /**
     * Liefert die Benutzer-ID des angemeldeten Store-Kontos.
     *
     * @return Benutzer-ID
     */
    String userId();

    /**
     * Setzt ein Achievement mit seiner store-spezifischen Kennung.
     *
     * @param storeAchievementId store-spezifische Kennung
     */
    void setAchievement(String storeAchievementId);

    /**
     * Fragt ein Achievement ab.
     *
     * @param storeAchievementId store-spezifische Kennung
     * @return {@code true}, wenn freigeschaltet
     */
    boolean achievement(String storeAchievementId);

    /**
     * Schreibt eine Datei in den Store-Cloud-Speicher.
     *
     * @param name Dateiname
     * @param data Inhalt
     */
    void cloudWrite(String name, byte[] data);

    /**
     * Liest eine Datei aus dem Store-Cloud-Speicher.
     *
     * @param name Dateiname
     * @return Inhalt oder leer
     */
    Optional<byte[]> cloudRead(String name);

    /**
     * Liefert, ob das Store-Overlay gerade geöffnet ist.
     *
     * @return {@code true}, wenn geöffnet
     */
    boolean overlayActive();

    /**
     * Liefert die abonnierten UGC-Einträge.
     *
     * @return Einträge
     */
    List<StorefrontService.WorkshopItem> subscribedItems();

    /**
     * Veröffentlicht einen UGC-Eintrag.
     *
     * @param title   Titel
     * @param content Inhalt
     * @return veröffentlichter Eintrag
     */
    StorefrontService.WorkshopItem publishItem(String title, byte[] content);
}
