package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.List;

/**
 * 2D-Druckwellenfeld aus Schallquellen für sichtbare Schock- und Resonanzeffekte ({@code #1620}).
 *
 * <p>Jede Quelle ist eine ebene Kreiswelle {@code p = a · cos(k·r − ω·t)} mit {@code k = 2πf / c} und
 * {@code ω = 2πf}. Die Quellen addieren sich linear, synchrone Quellen gleicher Frequenz erzeugen daher die
 * klassischen Interferenzknoten (Gangunterschied {@code λ/2}, dort ist der Druck null) und Bäuche (Gangunterschied
 * null). Die Amplitude einer Quelle kommt aus {@link #setLevel(int, float)}, dem Pegel der Schallquelle. Die
 * Anbindung an OpenAL-Quellen ist nicht enthalten; die Klasse ist die CPU-Referenz des Feldes.</p>
 */
public final class AcousticRippleField {

    private final float waveSpeed;
    private final List<float[]> sources = new ArrayList<>();

    /**
     * Erstellt das Feld.
     *
     * @param waveSpeed Ausbreitungsgeschwindigkeit in Pixeln je Sekunde ({@code > 0})
     * @throws IllegalArgumentException bei {@code waveSpeed <= 0}
     */
    public AcousticRippleField(float waveSpeed) {
        if (!(waveSpeed > 0f)) {
            throw new IllegalArgumentException("waveSpeed muss > 0 sein");
        }
        this.waveSpeed = waveSpeed;
    }

    /**
     * Fügt eine Schallquelle hinzu; ihr Pegel beginnt bei {@code 1}.
     *
     * @param x X-Position in Pixeln
     * @param y Y-Position in Pixeln
     * @param frequencyHz Frequenz in Hertz ({@code > 0})
     * @return Index der Quelle
     * @throws IllegalArgumentException bei ungültiger Frequenz oder nicht endlicher Position
     */
    public int addSource(float x, float y, float frequencyHz) {
        if (!(frequencyHz > 0f) || !Float.isFinite(x) || !Float.isFinite(y)) {
            throw new IllegalArgumentException("Position und Frequenz müssen gültig sein");
        }
        sources.add(new float[] {x, y, frequencyHz, 1f});
        return sources.size() - 1;
    }

    /**
     * Setzt den Pegel einer Quelle (Amplitude).
     *
     * @param index Index der Quelle
     * @param level Pegel in {@code [0, 1]}
     * @throws IndexOutOfBoundsException bei ungültigem Index
     * @throws IllegalArgumentException bei Pegel außerhalb von {@code [0, 1]}
     */
    public void setLevel(int index, float level) {
        if (!(level >= 0f && level <= 1f)) {
            throw new IllegalArgumentException("Pegel muss in [0, 1] liegen");
        }
        sources.get(index)[3] = level;
    }

    /**
     * Druck an einer Stelle zu einer Zeit.
     *
     * @param x X-Position in Pixeln
     * @param y Y-Position in Pixeln
     * @param t Zeit in Sekunden
     * @return Summe der Quellbeiträge
     */
    public float pressure(float x, float y, float t) {
        double sum = 0;
        for (float[] s : sources) {
            double r = Math.hypot(x - s[0], y - s[1]);
            double omega = 2 * Math.PI * s[2];
            double k = omega / waveSpeed;
            sum += s[3] * Math.cos(k * r - omega * t);
        }
        return (float) sum;
    }
}
