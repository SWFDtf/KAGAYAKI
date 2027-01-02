package de.swfdtf.ui;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Aussehen und Ansage des Scan-Rahmens ({@code #2505}). {@link #highContrast()} schaltet auf 6 px in {@code #FFD600}
 * und sagt das markierte Element an.
 */
public final class ScanHighlightStyle {

    private static final float DEFAULT_BORDER = 3.0f;
    private static final float HIGH_BORDER = 6.0f;
    private static final String HIGH_COLOR = "#FFD600";

    private final Consumer<String> speech;
    private float borderWidth = DEFAULT_BORDER;
    private String color = "#4C8DFF";
    private double blinkHertz;
    private boolean announce;

    /**
     * Erzeugt die Instanz.
     *
     * @param speech Sprachausgabe
     */
    public ScanHighlightStyle(Consumer<String> speech) {
        this.speech = Objects.requireNonNull(speech, "speech");
    }

    /**
     * Schaltet den Hochkontrast ein.
     *
     * @param label Beschriftung des markierten Elements
     */
    public void highContrast(String label) {
        borderWidth = HIGH_BORDER;
        color = HIGH_COLOR;
        announce = true;
        focus(label);
    }

    /**
     * Schaltet den Hochkontrast ein, ohne Ansage eines Elements.
     */
    public void highContrast() {
        highContrast("");
    }

    /**
     * Meldet das neu markierte Element.
     *
     * @param label Beschriftung
     */
    public void focus(String label) {
        if (announce && label != null && !label.isEmpty()) {
            speech.accept(label);
        }
    }

    /**
     * Legt die Blinkfrequenz fest.
     *
     * @param hertz {@code 0} = kein Blinken, höchstens 3 gegen Anfälle
     */
    public void setBlinkHertz(double hertz) {
        blinkHertz = Math.max(0.0, Math.min(3.0, hertz));
    }

    /**
     * Liefert die Blinkfrequenz.
     *
     * @return Hertz
     */
    public double blinkHertz() {
        return blinkHertz;
    }

    /**
     * Liefert die Rahmenbreite.
     *
     * @return Pixel
     */
    public float borderWidth() {
        return borderWidth;
    }

    /**
     * Liefert die Rahmenfarbe.
     *
     * @return Hex-Farbe
     */
    public String color() {
        return color;
    }
}
