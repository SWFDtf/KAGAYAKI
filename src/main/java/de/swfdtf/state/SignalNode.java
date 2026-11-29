package de.swfdtf.state;

import java.util.Arrays;
import java.util.Objects;

/**
 * Knoten im reaktiven Signal-Graphen ({@code #1824}): Basis von {@link UiSignal} (Quelle) und
 * {@link ComputedSignal} (abgeleitet). Ein Knoten kennt seine direkten Abhängigen und Bindings; Änderungen werden
 * von {@link SignalGraph} in topologischer Reihenfolge und nur entlang tatsächlich geänderter Werte propagiert.
 */
public abstract class SignalNode {

    private final SignalGraph graph;
    private final String name;
    private final int index;
    private SignalNode[] dependents = new SignalNode[0];
    private int dependentCount;
    private SignalBinding[] bindings = new SignalBinding[0];
    private int bindingCount;
    boolean queued;
    /** Aktueller numerischer Wert. */
    protected double value;
    /** Aktueller Objektwert ({@code null} bei rein numerischen Knoten). */
    protected Object objectValue;

    /**
     * Registriert den Knoten im Graphen.
     *
     * @param graph Graph
     * @param name  Diagnosename
     */
    SignalNode(SignalGraph graph, String name) {
        this.graph = Objects.requireNonNull(graph, "graph");
        this.name = Objects.requireNonNull(name, "name");
        this.index = graph.register(this);
    }

    /**
     * Liefert den Diagnosenamen (bei Store-Signalen der Pfad).
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Liefert den Graphen.
     *
     * @return Graph
     */
    public SignalGraph graph() {
        return graph;
    }

    /**
     * Liefert den numerischen Wert ({@code NaN}, falls der Objektwert keine Zahl/kein Boolean ist).
     *
     * @return Wert
     */
    public double getDouble() {
        return value;
    }

    /**
     * Liefert den Objektwert (bei {@link ComputedSignal} immer {@code null}).
     *
     * @return Objektwert
     */
    public Object getValue() {
        return objectValue;
    }

    /**
     * Liefert die Anzahl direkter Abhängiger.
     *
     * @return Anzahl
     */
    public int dependentCount() {
        return dependentCount;
    }

    /**
     * Liefert die Anzahl aktiver Bindings.
     *
     * @return Anzahl
     */
    public int bindingCount() {
        return bindingCount;
    }

    /**
     * Bindet eine Senke (z. B. eine {@code UiNode}-Eigenschaft) an diesen Knoten; sie wird sofort einmal mit dem
     * aktuellen Wert und danach bei jeder tatsächlichen Wertänderung aufgerufen.
     *
     * @param sink Senke
     * @return Binding-Handle
     */
    public SignalBinding bind(SignalBinding.Sink sink) {
        SignalBinding binding = new SignalBinding(this, sink);
        if (bindingCount == bindings.length) {
            bindings = Arrays.copyOf(bindings, Math.max(4, bindingCount * 2));
        }
        bindings[bindingCount++] = binding;
        binding.fire();
        return binding;
    }

    final int index() {
        return index;
    }

    final void addDependent(SignalNode node) {
        if (dependentCount == dependents.length) {
            dependents = Arrays.copyOf(dependents, Math.max(4, dependentCount * 2));
        }
        dependents[dependentCount++] = node;
    }

    final SignalNode dependentAt(int i) {
        return dependents[i];
    }

    final void notifyBindings() {
        for (int i = 0; i < bindingCount; i++) {
            bindings[i].fire();
        }
    }

    final void removeBinding(SignalBinding binding) {
        for (int i = 0; i < bindingCount; i++) {
            if (bindings[i] == binding) {
                System.arraycopy(bindings, i + 1, bindings, i, bindingCount - i - 1);
                bindings[--bindingCount] = null;
                return;
            }
        }
    }

    /**
     * Berechnet den Knoten neu.
     *
     * @return {@code true}, wenn sich der Wert geändert hat
     */
    abstract boolean recompute();

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + name + "=" + (objectValue != null ? objectValue : value) + "]";
    }
}
