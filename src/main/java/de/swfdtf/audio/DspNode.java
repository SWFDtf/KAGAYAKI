package de.swfdtf.audio;

/**
 * Modularer DSP-Knoten eines {@link AudioGraphCompiler}-Graphen ({@code #2022}).
 *
 * <p>Implementierungen müssen {@link #process(float[], float[], int)} und
 * {@link #setParameter(int, float)} allokationsfrei halten, da beide auf dem
 * High-Priority-Render-Thread ({@link AudioRenderThread}) laufen.</p>
 */
public interface DspNode {

    /**
     * Verarbeitet einen Block: {@code input} enthält die Summe aller Vorgänger-Ausgaben
     * (bei Quellknoten nur Nullen), {@code output} wird vollständig überschrieben.
     *
     * @param input  summierter Eingangspuffer (nur lesen)
     * @param output Ausgangspuffer des Knotens
     * @param frames Anzahl gültiger Frames im Block
     */
    void process(float[] input, float[] output, int frames);

    /**
     * Setzt einen knotenspezifischen Parameter (z. B. Gain, Frequenz, Cutoff).
     *
     * @param paramId knotenspezifische Parameter-ID
     * @param value   neuer Wert
     */
    void setParameter(int paramId, float value);

    /**
     * Liefert den aktuellen Wert eines Parameters (für Tests und Inspektoren).
     *
     * @param paramId knotenspezifische Parameter-ID
     * @return aktueller Wert oder {@code NaN}, wenn der Parameter unbekannt ist
     */
    float getParameter(int paramId);
}
