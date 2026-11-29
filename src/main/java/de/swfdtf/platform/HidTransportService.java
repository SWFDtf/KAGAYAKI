package de.swfdtf.platform;

import java.util.List;
import java.util.Optional;

/**
 * Plattformübergreifende HID-Transport-SPI ({@code #2424}) für Input-, Output- und Feature-Reports.
 *
 * <p>Die vorgesehene native Implementierung bindet {@code hidapi} über die Foreign Function &amp; Memory API
 * ({@code java.lang.foreign}) ohne JNI an. Da FFM in Java 21 noch Preview ist (und das Projekt ohne
 * {@code --enable-preview} baut), liefert die Engine derzeit die headless Referenz
 * {@link SimulatedHidTransportService}; nativer Report-Speicher wird über {@link HidNativeArena} mit
 * Arena-Semantik verwaltet, so dass ein FFM-Backend dieselbe SPI ohne API-Änderung erfüllen kann.</p>
 */
public interface HidTransportService extends AutoCloseable {

    /**
     * Name des Backends (z. B. {@code simulated}, {@code hidapi-ffm}).
     *
     * @return Name
     */
    String backendName();

    /**
     * Enumeriert angeschlossene Geräte.
     *
     * @return Geräte in stabiler Reihenfolge
     */
    List<HidDeviceInfo> enumerate();

    /**
     * Sucht das erste Gerät mit passender Vendor-/Product-ID.
     *
     * @param vendorId  Vendor-ID
     * @param productId Product-ID
     * @return Gerät oder leer
     */
    default Optional<HidDeviceInfo> find(int vendorId, int productId) {
        return enumerate().stream().filter(d -> d.vendorId() == vendorId && d.productId() == productId).findFirst();
    }

    /**
     * Öffnet ein Gerät.
     *
     * @param path Gerätepfad aus {@link #enumerate()}
     * @return offenes Handle
     * @throws IllegalArgumentException wenn der Pfad unbekannt ist
     */
    HidDevice open(String path);

    /**
     * Anzahl offener Handles.
     *
     * @return Anzahl
     */
    int openHandleCount();

    /**
     * Noch nicht freigegebener nativer Speicher aller Handles dieses Service.
     *
     * @return Bytes
     */
    long liveNativeBytes();

    /** Schließt alle offenen Handles. */
    @Override
    void close();
}
