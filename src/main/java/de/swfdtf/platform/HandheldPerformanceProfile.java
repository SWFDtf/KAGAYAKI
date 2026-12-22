package de.swfdtf.platform;

import java.util.Map;

/**
 * Wählbare Leistungsprofile für Handhelds ({@code #5492}): Bildrate, Renderauflösung und Effektstufe.
 *
 * <p>Die Profile liefern nur Sollwerte. Die tatsächliche Leistungsaufnahme wird nicht gemessen, da hier kein
 * Energiemessgerät angebunden ist. Die Werte werden als Konfigurationsschlüssel ausgegeben, wie bei
 * {@link DeviceProfile#toConfig()}.</p>
 */
public enum HandheldPerformanceProfile {

    /** Akku: niedrigste Bildrate und Auflösung, reduzierte Effekte. */
    BATTERY("Akku", 30, 0.67f, 1),

    /** Ausgewogen: 60 Hz bei reduzierter Auflösung und mittleren Effekten. */
    BALANCED("Ausgewogen", 60, 0.83f, 2),

    /** Leistung: 60 Hz bei voller Auflösung und allen Effekten. */
    PERFORMANCE("Leistung", 60, 1.0f, 3);

    private final String label;
    private final int targetFps;
    private final float resolutionScale;
    private final int effectLevel;

    HandheldPerformanceProfile(String label, int targetFps, float resolutionScale, int effectLevel) {
        this.label = label;
        this.targetFps = targetFps;
        this.resolutionScale = resolutionScale;
        this.effectLevel = effectLevel;
    }

    /**
     * Anzeigename im Einstellungsmenü.
     *
     * @return Bezeichnung
     */
    public String label() {
        return label;
    }

    /**
     * Zielbildrate.
     *
     * @return Bilder pro Sekunde
     */
    public int targetFps() {
        return targetFps;
    }

    /**
     * Skalierung der Renderauflösung relativ zur Fenstergröße.
     *
     * @return Faktor zwischen 0 und 1
     */
    public float resolutionScale() {
        return resolutionScale;
    }

    /**
     * Effektstufe von 1 (niedrig) bis 3 (hoch).
     *
     * @return Stufe
     */
    public int effectLevel() {
        return effectLevel;
    }

    /**
     * Liefert die Profilwerte als Konfigurationsschlüssel.
     *
     * @return Schlüssel {@code display.target_fps}, {@code render.resolution_scale}, {@code render.effect_level}
     */
    public Map<String, String> toConfig() {
        return Map.of(
                "display.target_fps", Integer.toString(targetFps),
                "render.resolution_scale", Float.toString(resolutionScale),
                "render.effect_level", Integer.toString(effectLevel));
    }
}
