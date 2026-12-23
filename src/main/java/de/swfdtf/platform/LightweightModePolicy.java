package de.swfdtf.platform;

/**
 * Entscheidet, ob der Leichtgewichtsmodus für schwache Hardware gilt ({@code #5595}): reduzierte Renderauflösung,
 * nur ein Worker-Thread und abgeschaltete Effekte.
 *
 * <p>Als schwach gilt ein Gerät mit höchstens zwei Kernen oder eine gemessene mittlere Bildzeit über dem
 * 30-FPS-Budget. Die Entscheidung ist rein rechnerisch; die Messung der Bildrate auf einem gedrosselten Browserprofil
 * ist eine eigene Prüfung.</p>
 */
public final class LightweightModePolicy {

    /** Bildzeit-Budget für 30 FPS in Millisekunden. */
    public static final double FRAME_BUDGET_MILLIS = 1000.0 / 30.0;

    /** Renderauflösung im Leichtgewichtsmodus relativ zur Vollauflösung. */
    public static final double LIGHTWEIGHT_RENDER_SCALE = 0.75;

    private LightweightModePolicy() {
    }

    /**
     * Ergebnis der Entscheidung.
     *
     * @param renderScale    Skalierung der Renderauflösung (1.0 = voll)
     * @param workerThreads  Anzahl der Worker-Threads
     * @param effectsEnabled {@code true}, wenn Partikel- und Nachbearbeitungseffekte laufen
     */
    public record Settings(double renderScale, int workerThreads, boolean effectsEnabled) {
    }

    /**
     * Wählt die Einstellungen für das Gerät.
     *
     * @param availableCores      verfügbare Prozessorkerne, mindestens 1
     * @param averageFrameMillis  mittlere Bildzeit in Millisekunden; {@code NaN} wenn noch nicht gemessen
     * @return Einstellungen; im Leichtgewichtsmodus skaliert, mit einem Worker und ohne Effekte
     * @throws IllegalArgumentException bei weniger als einem Kern
     */
    public static Settings decide(int availableCores, double averageFrameMillis) {
        if (availableCores < 1) {
            throw new IllegalArgumentException("availableCores muss mindestens 1 sein: " + availableCores);
        }
        boolean weak = availableCores <= 2 || averageFrameMillis > FRAME_BUDGET_MILLIS;
        if (weak) {
            return new Settings(LIGHTWEIGHT_RENDER_SCALE, 1, false);
        }
        return new Settings(1.0, availableCores - 1, true);
    }
}
