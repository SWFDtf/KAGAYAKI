package de.swfdtf.tools;

import java.util.List;
import java.util.Map;

/** Erlaubte Textausdehnung je Widget-Art gegenüber dem Quelltext ({@code #2736}). */
public final class WidgetBudgetPolicy {

    private static final Map<String, Double> EXPANSION = Map.of(
            "NavButton", 0.25, "TabButton", 0.25, "Tooltip", 0.60, "DialogBox", 1.00, "ChoiceButton", 0.40);
    private static final double DEFAULT_EXPANSION = 0.35;

    private WidgetBudgetPolicy() {
    }

    /**
     * Prüft die Ausdehnung gegen das Widget-Budget.
     *
     * @param widget Widget-Art, z. B. {@code TabButton}; unbekannte bekommen 35 %
     * @param source Quelltext
     * @param target Übersetzung
     * @return höchstens ein Befund {@code WIDGET_BUDGET_EXCEEDED}
     */
    public static List<QaFinding> check(String widget, String source, String target) {
        int from = source.codePointCount(0, source.length());
        int to = target.codePointCount(0, target.length());
        double allowed = EXPANSION.getOrDefault(widget, DEFAULT_EXPANSION);
        if (from == 0 || to <= Math.floor(from * (1 + allowed))) {
            return List.of();
        }
        return List.of(new QaFinding("WIDGET_BUDGET_EXCEEDED", VJavaLinter.Severity.WARNING,
                widget + ": +" + Math.round(100.0 * (to - from) / from) + " % statt höchstens +"
                        + Math.round(100 * allowed) + " %"));
    }
}
