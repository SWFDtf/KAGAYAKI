package de.swfdtf.platform;

/**
 * Geöffnetes HID-Handle ({@code #2424}) mit Input-, Output- und Feature-Reports, entsprechend {@code hid_device}
 * aus hidapi. Report-Puffer enthalten wie bei hidapi an Index 0 die Report-ID (bzw. 0 bei Geräten ohne IDs, die
 * beim Lesen dann entfällt). Nach {@link #close()} werfen alle Operationen {@link IllegalStateException}.
 */
public interface HidDevice extends AutoCloseable {

    /**
     * Gerätebeschreibung.
     *
     * @return Info
     */
    HidDeviceInfo info();

    /**
     * Roh-Report-Deskriptor des Geräts.
     *
     * @return Kopie des Deskriptors
     */
    byte[] reportDescriptor();

    /**
     * Liest den nächsten Input-Report.
     *
     * @param buffer    Zielpuffer
     * @param timeoutMs Wartezeit in ms ({@code 0} = nicht blockierend, {@code -1} = unbegrenzt)
     * @return gelesene Bytes, {@code 0} bei Timeout
     */
    int read(byte[] buffer, int timeoutMs);

    /**
     * Sendet einen Output-Report.
     *
     * @param report Report inkl. Report-ID an Index 0
     * @return geschriebene Bytes
     */
    int write(byte[] report);

    /**
     * Liest einen Feature-Report; {@code buffer[0]} enthält die angefragte Report-ID.
     *
     * @param buffer Puffer
     * @return gelesene Bytes inkl. Report-ID
     */
    int getFeatureReport(byte[] buffer);

    /**
     * Sendet einen Feature-Report.
     *
     * @param report Report inkl. Report-ID an Index 0
     * @return geschriebene Bytes
     */
    int sendFeatureReport(byte[] report);

    /**
     * Ob das Handle offen ist.
     *
     * @return {@code true}, wenn offen
     */
    boolean isOpen();

    /** Schließt das Handle und gibt seinen nativen Speicher frei (idempotent). */
    @Override
    void close();
}
