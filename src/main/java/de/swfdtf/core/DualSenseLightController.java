package de.swfdtf.core;

/**
 * Zustand von Lightbar, Spieler-LEDs und Mute-LED ({@code #2456}). Die Ausgabe an das Gerät übernimmt
 * {@code platform.DualSenseReportCodec}.
 */
public final class DualSenseLightController {

    private static final int[] PLAYER_PATTERNS = {0b00100, 0b01010, 0b10101, 0b11011};
    private static final double PULSE_SECONDS = 1.0;

    private float brightness = 1.0f;
    private int color;
    private int playerLeds;
    private boolean muteLed;
    private boolean pulsing;

    /** Erstellt den Zustand: alles aus, volle Helligkeit. */
    public DualSenseLightController() {
    }

    /**
     * Setzt die Helligkeit aus den Einstellungen.
     *
     * @param value Wert in {@code [0, 1]}
     */
    public void setBrightness(float value) {
        brightness = Math.clamp(value, 0.0f, 1.0f);
    }

    /**
     * Übernimmt die Akzentfarbe des Sprechers.
     *
     * @param hex Farbe als {@code #RRGGBB}
     */
    public void setSpeakerColor(String hex) {
        color = Integer.parseInt(hex.substring(1), 16);
    }

    /**
     * Lässt die Lightbar bei wenig Lebenspunkten pulsieren.
     *
     * @param fraction Lebenspunkte in {@code [0, 1]}; unter 0,25 wird gepulst
     */
    public void setHealth(float fraction) {
        pulsing = fraction < 0.25f;
    }

    /**
     * Zeigt den Spieler-Slot an.
     *
     * @param slot 1 bis 4
     */
    public void setPlayerSlot(int slot) {
        playerLeds = PLAYER_PATTERNS[Math.clamp(slot, 1, 4) - 1];
    }

    /**
     * Schaltet die Mute-LED.
     *
     * @param on an
     */
    public void setMuteLed(boolean on) {
        muteLed = on;
    }

    /**
     * Liefert die gedimmte Farbe.
     *
     * @param seconds Zeit für den Puls
     * @return Rot, Grün, Blau je 0 bis 255
     */
    public int[] lightbarRgb(double seconds) {
        double pulse = pulsing ? 0.6 + 0.4 * Math.cos(2.0 * Math.PI * seconds / PULSE_SECONDS) : 1.0;
        double gain = brightness * pulse;
        return new int[] {
            (int) Math.round(((color >> 16) & 0xFF) * gain),
            (int) Math.round(((color >> 8) & 0xFF) * gain),
            (int) Math.round((color & 0xFF) * gain)
        };
    }

    /**
     * Liefert das Muster der fünf Spieler-LEDs.
     *
     * @return Bitmaske
     */
    public int playerLeds() {
        return playerLeds;
    }

    /**
     * Gibt an, ob die Mute-LED leuchtet.
     *
     * @return {@code true}, wenn an
     */
    public boolean muteLed() {
        return muteLed;
    }
}
