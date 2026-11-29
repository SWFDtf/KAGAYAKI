package de.swfdtf.state;

/**
 * Abgeleitetes Signal ({@code #1824}), dessen Wert eine reine Funktion seiner Abhängigkeiten ist. Es wird nur
 * neu berechnet, wenn sich mindestens eine Abhängigkeit tatsächlich geändert hat, und propagiert nur weiter, wenn
 * sich sein eigener Wert ändert (Early Cutoff). Die Eingaben liegen in einem vorab allokierten Array.
 */
public final class ComputedSignal extends SignalNode {

    /** Allokationsfreie Berechnungsfunktion. */
    @FunctionalInterface
    public interface Computation {
        /**
         * Berechnet den Wert.
         *
         * @param inputs aktuelle Werte der Abhängigkeiten in Deklarationsreihenfolge (nicht speichern)
         * @return neuer Wert
         */
        double compute(double[] inputs);
    }

    private final SignalNode[] dependencies;
    private final double[] inputs;
    private final Computation computation;
    private long recomputeCount;

    ComputedSignal(SignalGraph graph, String name, Computation computation, SignalNode[] dependencies) {
        super(graph, name);
        this.computation = computation;
        this.dependencies = dependencies.clone();
        this.inputs = new double[dependencies.length];
        for (SignalNode dep : this.dependencies) {
            dep.addDependent(this);
        }
        this.value = evaluate();
        this.recomputeCount = 0;
    }

    /**
     * Liefert, wie oft der Knoten seit der Erzeugung neu berechnet wurde.
     *
     * @return Anzahl Neuberechnungen
     */
    public long recomputeCount() {
        return recomputeCount;
    }

    /**
     * Liefert die Anzahl der Abhängigkeiten.
     *
     * @return Anzahl
     */
    public int dependencyCount() {
        return dependencies.length;
    }

    private double evaluate() {
        for (int i = 0; i < dependencies.length; i++) {
            inputs[i] = dependencies[i].getDouble();
        }
        recomputeCount++;
        return computation.compute(inputs);
    }

    @Override
    boolean recompute() {
        double next = evaluate();
        if (Double.compare(next, value) == 0) {
            return false;
        }
        value = next;
        return true;
    }
}
