package de.swfdtf.audio;

/**
 * Überblendet Nah-, Mittel- und Rufaufnahme derselben Zeile nach Kameraabstand ({@code #2143}), leistungsgleich.
 */
public final class VoiceLayerSelector {

    private VoiceLayerSelector() {
    }

    /**
     * Pegel der drei Aufnahmen.
     *
     * @param metres Abstand
     * @return Nah, Mittel, Fern; bis 2 m nur nah, ab 10 m nur fern
     */
    public static float[] gains(double metres) {
        float[] gains = new float[3];
        if (metres <= 6) {
            double t = Math.clamp((metres - 2) / 4, 0, 1) * Math.PI / 2;
            gains[0] = (float) Math.cos(t);
            gains[1] = (float) Math.sin(t);
        } else {
            double t = Math.clamp((metres - 6) / 4, 0, 1) * Math.PI / 2;
            gains[1] = (float) Math.cos(t);
            gains[2] = (float) Math.sin(t);
        }
        return gains;
    }
}
