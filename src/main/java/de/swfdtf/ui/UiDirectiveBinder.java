package de.swfdtf.ui;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Regeln und Verdrahtung der Bindungs-Direktiven an Screen-Widgets ({@code #1829}): {@link #check} liefert dem
 * Linter Diagnosen, {@code rewriteTwoWay}/{@code attach} nutzt der {@link ScreenAstBuilder}.
 */
public final class UiDirectiveBinder {

    private static final List<String> TEXT_WIDGETS = List.of("text", "label", "textbutton", "button");

    private UiDirectiveBinder() {
    }

    /**
     * Prüft alle Direktiven eines Screen-Elements (ohne Kinder).
     *
     * @param item   Element
     * @param schema Typ je StateStore-Pfad; {@code null} bedeutet unbekannt
     * @return Fehlermeldungen, leer wenn alles passt
     */
    public static List<String> check(VJavaAst.ScreenItem item, Function<String, UiBindingExpression.Type> schema) {
        List<String> errors = new ArrayList<>();
        String widget = item.keyword().toLowerCase(Locale.ROOT);
        if (TEXT_WIDGETS.contains(widget)) {
            checkValue(widget, "text", item.primaryArg(), schema, errors);
        }
        item.properties().forEach((key, value) -> checkValue(widget, key, value, schema, errors));
        return errors;
    }

    private static void checkValue(String widget, String key, String raw,
            Function<String, UiBindingExpression.Type> schema, List<String> errors) {
        UiBindingExpression.Kind kind = UiBindingExpression.directiveOf(raw);
        if (kind == null) {
            return;
        }
        UiBindingExpression expression;
        try {
            expression = UiBindingExpression.compile(raw);
        } catch (IllegalArgumentException ex) {
            errors.add(ex.getMessage());
            return;
        }
        UiBindingExpression.Type actual = expression.check(schema, errors);
        UiBindingExpression.Type expected = expectedType(widget, key);
        if (expected == null) {
            errors.add("Eigenschaft '" + key + "' von '" + widget + "' unterstützt keine Bindung");
            return;
        }
        if (expected != UiBindingExpression.Type.UNKNOWN && actual != UiBindingExpression.Type.UNKNOWN
                && actual != expected) {
            errors.add("Typfehler: '" + key + "' von '" + widget + "' erwartet " + expected + ", erhalten " + actual);
        }
        if (kind == UiBindingExpression.Kind.TWO_WAY) {
            if (!expression.isSinglePath()) {
                errors.add("twoWay verlangt genau einen $pfad: " + expression);
            }
            if (!"value".equals(key) || !isEditable(widget)) {
                errors.add("twoWay ist nur für 'value' von Eingabe-Widgets erlaubt, nicht '" + key + "' von '"
                        + widget + "'");
            }
        }
    }

    private static boolean isEditable(String widget) {
        return switch (widget) {
            case "slider", "input", "checkbox", "toggleswitch", "selectbox" -> true;
            default -> false;
        };
    }

    /** Erwarteter Typ; {@code UNKNOWN} = jeder, {@code null} = Eigenschaft nicht bindbar. */
    private static UiBindingExpression.Type expectedType(String widget, String key) {
        return switch (key) {
            case "text" -> TEXT_WIDGETS.contains(widget) ? UiBindingExpression.Type.UNKNOWN : null;
            case "visible", "enabled", "sensitive" -> UiBindingExpression.Type.BOOLEAN;
            case "alpha" -> UiBindingExpression.Type.NUMBER;
            case "value" -> switch (widget) {
                    case "bar", "vbar", "slider" -> UiBindingExpression.Type.NUMBER;
                    case "input", "selectbox" -> UiBindingExpression.Type.STRING;
                    case "checkbox", "toggleswitch" -> UiBindingExpression.Type.BOOLEAN;
                    default -> null;
                };
            default -> null;
        };
    }

    /** Übersetzt {@code twoWay($p)} auf die vorhandene Rückschreib-Mechanik des Builders. */
    static Map<String, String> rewriteTwoWay(String widget, Map<String, String> props) {
        String value = props.get("value");
        if (UiBindingExpression.directiveOf(value) != UiBindingExpression.Kind.TWO_WAY) {
            return props;
        }
        UiBindingExpression expression = UiBindingExpression.compile(value);
        if (!expression.isSinglePath()) {
            return props;
        }
        Map<String, String> copy = new HashMap<>(props);
        String path = expression.paths().iterator().next();
        copy.put("value", ("input".equals(widget) ? "VariableInputValue(\"" : "VariableValue(\"") + path + "\")");
        return copy;
    }

    /** Verbindet alle Direktiven von {@code item} mit {@code node}. */
    static void attach(UiNode node, VJavaAst.ScreenItem item, Screen screen, StateStore state) {
        Map<String, String> directives = new HashMap<>();
        if (node instanceof TextWidget || node instanceof TextButton) {
            if (UiBindingExpression.directiveOf(item.primaryArg()) != null) {
                directives.put("text", item.primaryArg());
            }
        }
        item.properties().forEach((key, value) -> {
            if (UiBindingExpression.directiveOf(value) != null) {
                directives.put(key, value);
            }
        });
        directives.forEach((key, raw) -> {
            Consumer<Object> setter = setter(node, key);
            if (setter == null) {
                return;
            }
            UiBindingExpression expression;
            try {
                expression = UiBindingExpression.compile(raw);
            } catch (IllegalArgumentException ex) {
                return;
            }
            Object[] last = {expression.evaluate(state)};
            setter.accept(last[0]);
            if (UiBindingExpression.directiveOf(raw) != UiBindingExpression.Kind.EXPR) {
                screen.addBinding(() -> {
                    Object now = expression.evaluate(state);
                    if (!Objects.equals(now, last[0])) {
                        last[0] = now;
                        setter.accept(now);
                    }
                });
            }
        });
    }

    private static Consumer<Object> setter(UiNode node, String key) {
        return switch (key) {
            case "text" -> {
                if (node instanceof TextWidget text) {
                    yield v -> text.setText(UiBindingExpression.format(v));
                }
                if (node instanceof TextButton button) {
                    yield v -> button.setText(UiBindingExpression.format(v));
                }
                yield null;
            }
            case "visible" -> v -> node.setVisible(Boolean.TRUE.equals(v));
            case "enabled", "sensitive" -> v -> node.setEnabled(Boolean.TRUE.equals(v));
            case "alpha" -> v -> node.setAlpha(v instanceof Number n ? n.floatValue() : 1.0f);
            case "value" -> valueSetter(node);
            default -> null;
        };
    }

    private static Consumer<Object> valueSetter(UiNode node) {
        if (node instanceof Bar bar) {
            return v -> bar.setValue(v instanceof Number n ? n.floatValue() : 0.0f);
        }
        if (node instanceof VBar bar) {
            return v -> bar.setValue(v instanceof Number n ? n.floatValue() : 0.0f);
        }
        if (node instanceof Slider slider) {
            return v -> slider.setValue(v instanceof Number n ? n.floatValue() : 0.0f);
        }
        if (node instanceof TextInput input) {
            return v -> {
                String text = UiBindingExpression.format(v);
                if (!text.equals(input.getText())) {
                    input.setText(text);
                }
            };
        }
        if (node instanceof Checkbox box) {
            return v -> box.setChecked(Boolean.TRUE.equals(v));
        }
        if (node instanceof ToggleSwitch toggle) {
            return v -> toggle.setToggled(Boolean.TRUE.equals(v));
        }
        if (node instanceof SelectBox select) {
            return v -> select.setSelectedOption(UiBindingExpression.format(v));
        }
        return null;
    }
}
