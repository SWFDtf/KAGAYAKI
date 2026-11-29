package de.swfdtf.ui;

import de.swfdtf.state.SignalBinding;
import de.swfdtf.state.SignalNode;

/**
 * Bindet {@link SignalNode}s aus {@code de.swfdtf.state} an {@link UiNode}-Eigenschaften ({@code #1824}).
 * Die numerischen Bindungen ({@code alpha}, {@code visible}, {@code enabled}, Bar-Wert, bevorzugte Größe) sind
 * im Steady-State allokationsfrei; Textbindungen erzeugen naturgemäß Strings, sofern der Signalwert kein String
 * ist.
 */
public final class UiSignalBindings {

    private UiSignalBindings() {
    }

    /**
     * Bindet {@link UiNode#setAlpha(float)}.
     *
     * @param node   Knoten
     * @param signal Signal (Wert 0..1)
     * @return Binding
     */
    public static SignalBinding bindAlpha(UiNode node, SignalNode signal) {
        return signal.bind(s -> node.setAlpha((float) s.getDouble()));
    }

    /**
     * Bindet {@link UiNode#setVisible(boolean)} (sichtbar bei Wert ≠ 0).
     *
     * @param node   Knoten
     * @param signal Signal
     * @return Binding
     */
    public static SignalBinding bindVisible(UiNode node, SignalNode signal) {
        return signal.bind(s -> node.setVisible(s.getDouble() != 0.0));
    }

    /**
     * Bindet {@link UiNode#setEnabled(boolean)} (aktiv bei Wert ≠ 0).
     *
     * @param node   Knoten
     * @param signal Signal
     * @return Binding
     */
    public static SignalBinding bindEnabled(UiNode node, SignalNode signal) {
        return signal.bind(s -> node.setEnabled(s.getDouble() != 0.0));
    }

    /**
     * Bindet {@link UiNode#setPreferredWidth(float)}.
     *
     * @param node   Knoten
     * @param signal Signal (Pixel)
     * @return Binding
     */
    public static SignalBinding bindPreferredWidth(UiNode node, SignalNode signal) {
        return signal.bind(s -> node.setPreferredWidth((float) s.getDouble()));
    }

    /**
     * Bindet {@link Bar#setValue(float)}.
     *
     * @param bar    Balken
     * @param signal Signal
     * @return Binding
     */
    public static SignalBinding bindBarValue(Bar bar, SignalNode signal) {
        return signal.bind(s -> bar.setValue((float) s.getDouble()));
    }

    /**
     * Bindet {@link TextWidget#setText(String)} an den Objektwert (Rückfall: numerischer Wert).
     *
     * @param text   Text-Widget
     * @param signal Signal
     * @return Binding
     */
    public static SignalBinding bindText(TextWidget text, SignalNode signal) {
        return signal.bind(s -> text.setText(s.getValue() instanceof String str
                ? str
                : String.valueOf(s.getValue() != null ? s.getValue() : s.getDouble())));
    }
}
