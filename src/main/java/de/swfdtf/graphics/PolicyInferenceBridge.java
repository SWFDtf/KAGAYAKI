package de.swfdtf.graphics;

/**
 * Deterministische Policy-Inferenz für 2D-Bewegungsagenten mit einem flachen Mehrschicht-Perzeptron (Ziel
 * {@code #1211}).
 *
 * <p>Gewichte liegen als flache Arrays vor (Zeilen = Ausgabe, Spalten = Eingabe, Schichten hintereinander).
 * Verborgene Schichten nutzen ReLU, die Ausgabe ist linear. Die Auswertung ist sequenziell und ohne Allokation
 * pro Tick; gleiche Eingaben liefern bitgleiche Ausgaben. Ein Import von ONNX-Dateien ist nicht Teil dieser
 * Klasse; Gewichte werden direkt übergeben.
 */
public final class PolicyInferenceBridge {

    private final int[] layerSizes;
    private final float[] weights;
    private final float[] biases;
    private final float[] bufferA;
    private final float[] bufferB;

    /**
     * Erzeugt die Brücke aus Schichtgrößen und flachen Gewichten.
     *
     * @param layerSizes Größen aller Schichten inklusive Eingabe und Ausgabe, mindestens zwei Einträge
     * @param weights Gewichte aller Schichten hintereinander, je Schicht zeilenweise
     * @param biases Verschiebungen aller Schichten hintereinander
     * @throws IllegalArgumentException bei unpassenden Längen oder ungültigen Größen
     */
    public PolicyInferenceBridge(int[] layerSizes, float[] weights, float[] biases) {
        if (layerSizes == null || layerSizes.length < 2) {
            throw new IllegalArgumentException("Mindestens Eingabe- und Ausgabeschicht erforderlich");
        }
        int weightCount = 0;
        int biasCount = 0;
        int widest = 0;
        for (int l = 0; l < layerSizes.length; l++) {
            if (layerSizes[l] <= 0) {
                throw new IllegalArgumentException("Schichtgrößen müssen positiv sein");
            }
            widest = Math.max(widest, layerSizes[l]);
            if (l > 0) {
                weightCount += layerSizes[l] * layerSizes[l - 1];
                biasCount += layerSizes[l];
            }
        }
        if (weights.length != weightCount || biases.length != biasCount) {
            throw new IllegalArgumentException("Gewichts- oder Biaslänge passt nicht zu den Schichtgrößen");
        }
        this.layerSizes = layerSizes.clone();
        this.weights = weights.clone();
        this.biases = biases.clone();
        this.bufferA = new float[widest];
        this.bufferB = new float[widest];
    }

    /**
     * Liefert die Eingabegröße.
     *
     * @return Anzahl der Eingabewerte
     */
    public int inputSize() {
        return layerSizes[0];
    }

    /**
     * Liefert die Ausgabegröße.
     *
     * @return Anzahl der Ausgabewerte
     */
    public int outputSize() {
        return layerSizes[layerSizes.length - 1];
    }

    /**
     * Wertet das Netz für einen Agenten aus.
     *
     * @param observation Eingabevektor der Länge {@link #inputSize()}
     * @param output Ausgabevektor der Länge {@link #outputSize()}, wird überschrieben
     * @throws IllegalArgumentException bei falschen Feldlängen
     */
    public void infer(float[] observation, float[] output) {
        if (observation.length < inputSize() || output.length < outputSize()) {
            throw new IllegalArgumentException("Eingabe- oder Ausgabefeld zu klein");
        }
        System.arraycopy(observation, 0, bufferA, 0, inputSize());
        int weightOffset = 0;
        int biasOffset = 0;
        float[] in = bufferA;
        float[] out = bufferB;
        int layers = layerSizes.length - 1;
        for (int l = 0; l < layers; l++) {
            int nIn = layerSizes[l];
            int nOut = layerSizes[l + 1];
            boolean relu = l < layers - 1;
            for (int r = 0; r < nOut; r++) {
                float sum = biases[biasOffset + r];
                int row = weightOffset + r * nIn;
                for (int c = 0; c < nIn; c++) {
                    sum += weights[row + c] * in[c];
                }
                out[r] = relu && sum < 0f ? 0f : sum;
            }
            weightOffset += nIn * nOut;
            biasOffset += nOut;
            float[] swap = in;
            in = out;
            out = swap;
        }
        System.arraycopy(in, 0, output, 0, outputSize());
    }

    /**
     * Wertet das Netz für mehrere Agenten nacheinander aus; Eingaben und Ausgaben liegen flach hintereinander.
     *
     * @param observations Eingaben aller Agenten, je {@link #inputSize()} Werte
     * @param agents Anzahl der Agenten
     * @param outputs Ausgaben aller Agenten, je {@link #outputSize()} Werte
     * @throws IllegalArgumentException bei zu kleinen Feldern
     */
    public void inferBatch(float[] observations, int agents, float[] outputs) {
        int in = inputSize();
        int out = outputSize();
        if (observations.length < agents * in || outputs.length < agents * out) {
            throw new IllegalArgumentException("Batch-Felder zu klein");
        }
        float[] single = new float[in];
        float[] result = new float[out];
        for (int a = 0; a < agents; a++) {
            System.arraycopy(observations, a * in, single, 0, in);
            infer(single, result);
            System.arraycopy(result, 0, outputs, a * out, out);
        }
    }
}
