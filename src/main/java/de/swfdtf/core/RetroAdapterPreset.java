package de.swfdtf.core;

/**
 * Voreinstellungen für gängige USB-Retro-Adapter ({@code #2563}).
 */
public enum RetroAdapterPreset {

    /** GameCube: analoge L/R mit End-Klick, achteckige Stick-Führung, C-Stick als rechter Stick. */
    GAMECUBE(true, true, true, 2),
    /** SNES: nur digitale Tasten. */
    SNES(false, false, false, 2),
    /** N64: achteckige Stick-Führung, C-Tasten als rechter Stick. */
    N64(false, true, true, 1),
    /** Sega Saturn mit sechs Fronttasten. */
    SATURN(false, false, false, 6);

    private final boolean analogTriggers;
    private final boolean octagonGate;
    private final boolean secondStick;
    private final int faceButtons;

    RetroAdapterPreset(boolean analogTriggers, boolean octagonGate, boolean secondStick, int faceButtons) {
        this.analogTriggers = analogTriggers;
        this.octagonGate = octagonGate;
        this.secondStick = secondStick;
        this.faceButtons = faceButtons;
    }

    /**
     * Liefert: Wert in {@code [0, 1]}; der Klick zählt als voll gedrückt.
     *
     * @param rawAxis Trigger-Achse des Adapters, Ruhe {@code -1}, Anschlag {@code +1}
     * @param click   End-Klick oder digitale Schultertaste
     * @return Wert in {@code [0, 1]}; der Klick zählt als voll gedrückt
     */
    public float trigger(float rawAxis, boolean click) {
        if (click) {
            return 1.0f;
        }
        if (!analogTriggers || Float.isNaN(rawAxis)) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, (rawAxis + 1.0f) * 0.5f));
    }

    /**
     * Liefert: ob der Stick in einem Achteck geführt wird.
     *
     * @return ob der Stick in einem Achteck geführt wird
     */
    public boolean octagonGate() {
        return octagonGate;
    }

    /**
     * Liefert: ob ein zweiter Stick (oder C-Tasten) die Kamera steuert.
     *
     * @return ob ein zweiter Stick (oder C-Tasten) die Kamera steuert
     */
    public boolean secondStick() {
        return secondStick;
    }

    /**
     * Liefert: Zahl der Fronttasten.
     *
     * @return Zahl der Fronttasten
     */
    public int faceButtons() {
        return faceButtons;
    }
}
