package de.swfdtf.graphics;

/**
 * Differenzierbarer Post-FX-Optimierer ({@code #1608}): passt Verstärkung (Gain) und Helligkeits-Offset (Bias) eines
 * Post-FX-Schritts per Gradientenabstieg so an ein Zielbild an, dass der mittlere quadratische Fehler (L2) unter
 * {@link #TARGET_LOSS} fällt. Das Modell ist {@code gain * source + bias}. Die Klasse ist CPU-seitig und nicht an
 * den Shader-Pfad angebunden.
 */
public final class DiffShaderOptimizer {

    /** Maximale Anzahl Gradientenschritte. */
    public static final int MAX_ITERATIONS = 200;

    /** Zielwert des mittleren quadratischen Fehlers. */
    public static final double TARGET_LOSS = 0.01;

    private final double[] source;
    private final double[] target;
    private final double learningRate;
    private double gain = 1.0;
    private double bias;

    /**
     * Ergebnis der Optimierung.
     *
     * @param gain gefundene Verstärkung
     * @param bias gefundener Helligkeits-Offset
     * @param loss mittlerer quadratischer Fehler nach der Optimierung
     * @param iterations benötigte Gradientenschritte
     * @param converged true, wenn {@code loss < TARGET_LOSS} erreicht wurde
     */
    public record Result(double gain, double bias, double loss, int iterations, boolean converged) {
    }

    /**
     * Erstellt den Optimierer.
     *
     * @param source Eingangsbild (Pixelwerte), Länge &gt; 0
     * @param target Zielbild gleicher Länge
     * @param learningRate Schrittweite in (0, 0.8)
     * @throws IllegalArgumentException bei ungleichen oder leeren Bildern oder ungültiger Schrittweite
     */
    public DiffShaderOptimizer(double[] source, double[] target, double learningRate) {
        if (source == null || target == null || source.length == 0 || source.length != target.length) {
            throw new IllegalArgumentException("Quell- und Zielbild müssen gleich lang und nicht leer sein");
        }
        if (!(learningRate > 0 && learningRate < 0.8)) {
            throw new IllegalArgumentException("learningRate muss in (0, 0.8) liegen");
        }
        this.source = source.clone();
        this.target = target.clone();
        this.learningRate = learningRate;
    }

    /**
     * Mittlerer quadratischer Fehler des aktuellen Modells gegen das Zielbild.
     *
     * @return L2-Fehler je Pixel
     */
    public double loss() {
        double sum = 0;
        for (int i = 0; i < source.length; i++) {
            double e = gain * source[i] + bias - target[i];
            sum += e * e;
        }
        return sum / source.length;
    }

    /**
     * Führt den Gradientenabstieg aus, bis das Ziel erreicht oder {@link #MAX_ITERATIONS} erschöpft ist.
     *
     * @return Ergebnis mit Parametern, Fehler und Iterationszahl
     */
    public Result optimize() {
        int iterations = 0;
        double current = loss();
        while (iterations < MAX_ITERATIONS && current >= TARGET_LOSS) {
            double gradGain = 0;
            double gradBias = 0;
            for (int i = 0; i < source.length; i++) {
                double e = gain * source[i] + bias - target[i];
                gradGain += e * source[i];
                gradBias += e;
            }
            double scale = 2.0 / source.length;
            gain -= learningRate * scale * gradGain;
            bias -= learningRate * scale * gradBias;
            iterations++;
            current = loss();
        }
        return new Result(gain, bias, current, iterations, current < TARGET_LOSS);
    }
}
