package de.swfdtf.ui;

import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

/**
 * Numerisches Eingabefeld, das beim Bestätigen Rechenausdrücke wie {@code 1920/2} oder {@code (100+50)/2} auswertet
 * ({@code #1959}). Pfeil hoch und runter ändern den Wert um eine Schrittweite. Ungültige Eingaben stellen den
 * bisherigen Wert wieder her.
 */
public final class MathExpressionSpinBox extends TextInput {

    private static final CssExpression.Context NO_UNITS = new CssExpression.Context(0.0f, 0.0f, 0.0f);

    private final float min;
    private final float max;
    private final Consumer<Float> onCommit;
    private float step = 1.0f;
    private float value;

    /**
     * Erzeugt das Feld.
     *
     * @param value    Startwert
     * @param min      Untergrenze
     * @param max      Obergrenze
     * @param onCommit Empfänger des bestätigten Werts (darf {@code null} sein)
     */
    public MathExpressionSpinBox(float value, float min, float max, Consumer<Float> onCommit) {
        super("", null);
        this.min = min;
        this.max = max;
        this.onCommit = onCommit;
        setValue(value);
    }

    /**
     * Gebundener Wert.
     *
     * @return Wert
     */
    public float getValue() {
        return value;
    }

    /**
     * Setzt Wert und Anzeige ohne Rückruf.
     *
     * @param newValue Wert, wird auf die Grenzen geklemmt
     */
    public void setValue(float newValue) {
        value = Math.clamp(newValue, min, max);
        setText(value == Math.rint(value) && Math.abs(value) < 1e9f
                ? Long.toString((long) value) : Float.toString(value));
    }

    /**
     * Schrittweite der Pfeiltasten.
     *
     * @param newStep Schritt
     */
    public void setStep(float newStep) {
        step = newStep;
    }

    /**
     * Wertet den Text aus und übernimmt das Ergebnis.
     *
     * @return {@code false}, wenn der Ausdruck ungültig war
     */
    public boolean commit() {
        float result;
        try {
            result = (float) CssExpression.parse(getText()).evaluateRaw(NO_UNITS);
        } catch (IllegalArgumentException ex) {
            result = Float.NaN;
        }
        if (!Float.isFinite(result)) {
            setValue(value);
            return false;
        }
        apply(result);
        return true;
    }

    private void apply(float next) {
        setValue(next);
        if (onCommit != null) {
            onCommit.accept(value);
        }
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isEnabled() || !isFocused()) {
            return false;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            commit();
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            apply(value + (key == GLFW.GLFW_KEY_UP ? step : -step));
            return true;
        }
        return super.onKeyPressed(key, mods);
    }
}
