package de.swfdtf.platform;

import java.util.Optional;

/**
 * Java-Sicht auf die benötigte Teilmenge des Epic-Online-Services-SDK ({@code #2837}): Plattform-Lebenszyklus
 * ({@code EOS_Initialize}/{@code EOS_Platform_Tick}), die Interface-Handles {@code EOS_HAchievements} und
 * {@code EOS_HPlayerDataStorage} sowie deren Operationen. Handles sind opake, von {@code 0} verschiedene
 * {@code long}-Werte; {@code 0} bedeutet „ungültig“. Implementierungen binden das SDK nativ
 * ({@code EOSSDK-Win64-Shipping}, {@code libEOSSDK-Mac-Shipping.dylib}, {@code libEOSSDK-Linux-Shipping.so});
 * Tests nutzen Mock-Handles. Operationen dürfen {@link StoreSdkException} werfen.
 */
public interface EosNative extends AutoCloseable {

    /**
     * Initialisiert das SDK und erzeugt die Plattform ({@code EOS_Initialize}, {@code EOS_Platform_Create}).
     *
     * @return {@code true}, wenn bereit
     */
    boolean initialize();

    /**
     * Treibt das SDK an ({@code EOS_Platform_Tick}).
     */
    void tick();

    /**
     * Liefert die Product-User-ID.
     *
     * @return ID
     */
    String productUserId();

    /**
     * Liefert das Achievements-Interface-Handle.
     *
     * @return Handle oder {@code 0}
     */
    long achievementsHandle();

    /**
     * Liefert das PlayerDataStorage-Interface-Handle.
     *
     * @return Handle oder {@code 0}
     */
    long storageHandle();

    /**
     * Schaltet ein Achievement frei.
     *
     * @param achievements Achievements-Handle
     * @param id           Achievement-ID
     */
    void unlockAchievement(long achievements, String id);

    /**
     * Fragt ein Achievement ab.
     *
     * @param achievements Achievements-Handle
     * @param id           Achievement-ID
     * @return {@code true}, wenn freigeschaltet
     */
    boolean isUnlocked(long achievements, String id);

    /**
     * Schreibt eine Datei in den Player-Data-Storage.
     *
     * @param storage Storage-Handle
     * @param name    Dateiname
     * @param data    Inhalt
     */
    void writeFile(long storage, String name, byte[] data);

    /**
     * Liest eine Datei aus dem Player-Data-Storage.
     *
     * @param storage Storage-Handle
     * @param name    Dateiname
     * @return Inhalt oder leer
     */
    Optional<byte[]> readFile(long storage, String name);

    /**
     * Gibt die Plattform frei ({@code EOS_Platform_Release}, {@code EOS_Shutdown}).
     */
    @Override
    void close();
}
