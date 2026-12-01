package de.swfdtf.core.api;

/**
 * Manifest-Capability, die ein isoliertes Plugin anfordern muss, bevor es auf eine geschützte Ressource
 * zugreifen darf ({@code #2823}).
 */
public enum PluginCapability {

    /** Lesender Dateisystemzugriff. */
    FS_READ("fs.read"),

    /** Schreibender Dateisystemzugriff (Anlegen, Schreiben, Löschen, Verschieben). */
    FS_WRITE("fs.write"),

    /** Netzwerkzugriff (Sockets, HTTP, URL-Verbindungen). */
    NET_HTTP("net.http"),

    /** Audio-Aufnahme (Mikrofon). */
    AUDIO_CAPTURE("audio.capture"),

    /** Native Bibliotheken, Foreign-Function-API, {@code Unsafe} und Prozessstart. */
    FFI_NATIVE("ffi.native"),

    /** Rohe Netzwerk-Sockets ohne Protokollrahmen; nur für vertrauenswürdige Signer ({@code #2850}). */
    NET_RAW("net.raw");

    private final String id;

    PluginCapability(String id) {
        this.id = id;
    }

    /**
     * Liefert die Manifest-Kennung, z. B. {@code fs.read}.
     *
     * @return Manifest-Kennung
     */
    public String id() {
        return id;
    }

    /**
     * Sucht eine Capability anhand ihrer Manifest-Kennung.
     *
     * @param id Manifest-Kennung, z. B. {@code net.http}
     * @return passende Capability
     * @throws IllegalArgumentException wenn die Kennung unbekannt ist
     */
    public static PluginCapability fromId(String id) {
        for (PluginCapability capability : values()) {
            if (capability.id.equals(id)) {
                return capability;
            }
        }
        throw new IllegalArgumentException("Unbekannte Plugin-Capability: " + id);
    }
}
