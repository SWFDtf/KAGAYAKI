package de.swfdtf.platform;

/**
 * Bildratengrenze für Displays mit variabler Bildwiederholrate ({@code #5538}, G-Sync, FreeSync, Adaptive-Sync).
 *
 * <p>Auf einem adaptiven Display liegt die Grenze drei Hz unter der Maximalrate, damit das Display innerhalb seines
 * Synchronisationsbereichs bleibt. Feste Displays und unbekannte Fähigkeiten erhalten die volle Maximalrate.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt die automatische Erkennung auf einem echten VRR-Monitor. Diese Klasse
 * berechnet die Grenze aus einer übergebenen Fähigkeit. Die Erkennung selbst fehlt; sie muss vom Plattform-Backend
 * kommen und ist auf Hardware zu prüfen.</p>
 */
public final class VrrFrameLimit {

    /** Abstand unter der Maximalrate, den adaptive Displays verlangen. */
    public static final float VRR_MARGIN_HZ = 3f;

    /** Synchronisationsfähigkeit eines Displays. */
    public enum Sync {
        /** G-Sync, FreeSync oder Adaptive-Sync. */
        ADAPTIVE,
        /** Feste Bildwiederholrate. */
        FIXED,
        /** Fähigkeit nicht ermittelt. */
        UNKNOWN
    }

    private VrrFrameLimit() {
    }

    /**
     * Liefert die Bildratengrenze für ein Display.
     *
     * @param maxRefreshHz Maximalrate des Displays in Hz, positiv
     * @param sync         Synchronisationsfähigkeit
     * @return {@code maxRefreshHz - 3} bei {@link Sync#ADAPTIVE}, sonst {@code maxRefreshHz}; Raten bis drei Hz bleiben
     *         unverändert
     */
    public static float limitHz(float maxRefreshHz, Sync sync) {
        if (!(maxRefreshHz > 0f)) {
            throw new IllegalArgumentException("maxRefreshHz muss positiv sein: " + maxRefreshHz);
        }
        if (sync != Sync.ADAPTIVE || maxRefreshHz <= VRR_MARGIN_HZ) {
            return maxRefreshHz;
        }
        return maxRefreshHz - VRR_MARGIN_HZ;
    }
}
