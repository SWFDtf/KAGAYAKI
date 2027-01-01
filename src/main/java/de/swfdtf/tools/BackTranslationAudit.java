package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Plausibilitätsprüfung über Rückübersetzung ({@code #2684}). Den Übersetzer in die Quellsprache liefert der
 * Aufrufer (Dienst oder Wörterbuch); die Engine selbst übersetzt nicht und greift nicht ins Netz.
 */
public final class BackTranslationAudit {

    private BackTranslationAudit() {
    }

    /**
     * Vergleicht eine Rückübersetzung mit der Quelle.
     *
     * @param id Zeilen-ID
     * @param source Quelltext
     * @param target Übersetzung
     * @param backTranslate Rückübersetzung in die Quellsprache
     * @return Befunde für den LQA-Bericht
     */
    public static List<QaFinding> audit(String id, String source, String target, UnaryOperator<String> backTranslate) {
        String back = Objects.requireNonNull(backTranslate.apply(target), "backTranslate lieferte null");
        List<QaFinding> out = new ArrayList<>();
        for (QaFinding finding : NumericUnitQaCheck.check(source, back)) {
            out.add(new QaFinding("BACK_" + finding.code(), VJavaLinter.Severity.ERROR,
                    id + ": " + finding.message() + " (Rückübersetzung: \"" + back + "\")"));
        }
        return out;
    }
}
