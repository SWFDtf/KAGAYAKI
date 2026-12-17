package de.swfdtf.ai;

/**
 * Klassifikation akustischer Ereignisse ({@code #4439}) mit Quellpegel bei 1 m und maximaler Hörreichweite.
 */
public enum SoundClass {

    /** Schrittgeräusch: leise, kurze Reichweite. */
    FOOTSTEP(25.0, 15.0),
    /** Schuss: laut, große Reichweite, löst Alarm aus. */
    GUNSHOT(110.0, 200.0),
    /** Stimme: mittlerer Pegel und Reichweite. */
    VOICE(55.0, 30.0);

    private final double sourceDbAtOneMeter;
    private final double maxRange;

    SoundClass(double sourceDbAtOneMeter, double maxRange) {
        this.sourceDbAtOneMeter = sourceDbAtOneMeter;
        this.maxRange = maxRange;
    }

    /**
     * Gibt den Quellpegel bei 1 m zurück.
     *
     * @return Pegel in dB
     */
    public double sourceDbAtOneMeter() {
        return sourceDbAtOneMeter;
    }

    /**
     * Gibt die maximale Hörreichweite zurück.
     *
     * @return Reichweite in Metern
     */
    public double maxRange() {
        return maxRange;
    }
}
