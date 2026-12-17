package de.swfdtf.liveops;

/**
 * Fähigkeiten, die ein Mod im Manifest deklarieren muss ({@code #5843}). Ohne Deklaration ist alles gesperrt.
 */
public enum ModCapability {

    /** Netzwerkzugriff. */
    NET("net"),
    /** Lesen im Mod-Datenverzeichnis. */
    FS_READ("fs.read"),
    /** Schreiben im Mod-Datenverzeichnis. */
    FS_WRITE("fs.write");

    private final String id;

    ModCapability(String id) {
        this.id = id;
    }

    /**
     * Schreibweise im Manifest.
     *
     * @return z. B. {@code net}
     */
    public String id() {
        return id;
    }

    /**
     * Findet die Fähigkeit zur Manifest-Schreibweise.
     *
     * @param id Schreibweise
     * @return Fähigkeit
     * @throws IllegalArgumentException bei unbekannter Fähigkeit
     */
    public static ModCapability fromId(String id) {
        for (ModCapability c : values()) {
            if (c.id.equals(id)) {
                return c;
            }
        }
        throw new IllegalArgumentException("unbekannte Fähigkeit '" + id + "'");
    }
}
