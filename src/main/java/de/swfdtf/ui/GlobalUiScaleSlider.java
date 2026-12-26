package de.swfdtf.ui;

import java.util.function.Consumer;

/**
 * Regler für die stufenlose UI-Skalierung von 75 bis 175 Prozent ({@code #1960}), unabhängig von der Auflösung. Der
 * Wert wirkt über {@link ScreenManager#setUiScale(float)}.
 */
public final class GlobalUiScaleSlider extends Slider {

    /** Kleinster Faktor. */
    public static final float MIN = 0.75f;
    /** Größter Faktor. */
    public static final float MAX = 1.75f;

    /**
     * Erzeugt den Regler.
     *
     * @param scale     Startwert
     * @param onChanged Empfänger
     */
    public GlobalUiScaleSlider(float scale, Consumer<Float> onChanged) {
        super(scale, MIN, MAX, onChanged);
    }
}
