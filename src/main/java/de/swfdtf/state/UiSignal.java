package de.swfdtf.state;

import java.util.Objects;

/**
 * Beschreibbares Quell-Signal ({@code #1824}). Setzen eines gleichen Wertes ist ein No-Op; jede echte Änderung
 * markiert nur die direkten Abhängigen als schmutzig und wird allokationsfrei propagiert.
 */
public final class UiSignal extends SignalNode {

    private boolean pending;

    /**
     * Erzeugt ein numerisches Signal.
     *
     * @param graph   Graph
     * @param name    Name
     * @param initial Startwert
     */
    UiSignal(SignalGraph graph, String name, double initial) {
        super(graph, name);
        this.value = initial;
    }

    /**
     * Setzt einen numerischen Wert.
     *
     * @param newValue Wert
     */
    public void setDouble(double newValue) {
        if (Double.compare(value, newValue) == 0 && objectValue == null) {
            return;
        }
        value = newValue;
        objectValue = null;
        changed();
    }

    /**
     * Setzt einen Objektwert; {@link Number} und {@link Boolean} liefern zusätzlich einen numerischen Wert
     * ({@code true = 1}), alle anderen Objekte {@code NaN}.
     *
     * @param newValue Wert oder {@code null}
     */
    public void setValue(Object newValue) {
        if (Objects.equals(objectValue, newValue)) {
            return;
        }
        objectValue = newValue;
        value = toDouble(newValue);
        changed();
    }

    /**
     * Wandelt einen Objektwert in den numerischen Signalwert.
     *
     * @param v Wert
     * @return Zahl, {@code 1}/{@code 0} für Booleans, sonst {@code NaN}
     */
    static double toDouble(Object v) {
        if (v instanceof Number n) {
            return n.doubleValue();
        }
        if (v instanceof Boolean b) {
            return b ? 1.0 : 0.0;
        }
        return Double.NaN;
    }

    private void changed() {
        pending = true;
        graph().sourceChanged(this);
    }

    @Override
    boolean recompute() {
        boolean changed = pending;
        pending = false;
        return changed;
    }
}
