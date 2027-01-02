package de.swfdtf.ai;

import java.util.List;

/**
 * Zweistufige Utility-Bewertung ({@code #4432}). Der Score einer Aktion ist das Gewicht mal dem geometrischen Mittel
 * ihrer Consideration-Antworten; das Mittel kompensiert die Abwertung von Aktionen mit vielen Considerations, die ein
 * reines Produkt hätte. Eine Antwort {@code 0} schließt die Aktion aus. Gewählt wird die Aktion mit dem höchsten Rang,
 * darin mit dem höchsten Score; bei Gleichstand die zuerst definierte. {@link #select} allokiert nicht.
 */
public final class UtilityScorer {

    private static final double MOMENTUM = 1.12;
    private static final double MOMENTUM_SECONDS = 2.0;

    private final List<UtilityAction> actions;
    private final int[] offset;
    private final int[] input;
    private final double[] min;
    private final double[] scale;
    private final UtilityCurve.Type[] type;
    private final double[] slope;
    private final double[] shift;
    private final double[] bias;
    private double lastScore;

    /**
     * Baut die flache Auswertungstabelle auf.
     *
     * @param actions Kandidaten in Definitionsreihenfolge
     */
    public UtilityScorer(List<UtilityAction> actions) {
        this.actions = List.copyOf(actions);
        int n = this.actions.size();
        offset = new int[n + 1];
        for (int a = 0; a < n; a++) {
            offset[a + 1] = offset[a] + this.actions.get(a).considerations().size();
        }
        int total = offset[n];
        input = new int[total];
        min = new double[total];
        scale = new double[total];
        type = new UtilityCurve.Type[total];
        slope = new double[total];
        shift = new double[total];
        bias = new double[total];
        int i = 0;
        for (UtilityAction action : this.actions) {
            for (UtilityAction.Consideration c : action.considerations()) {
                input[i] = c.input();
                min[i] = c.min();
                scale[i] = 1.0 / (c.max() - c.min());
                type[i] = c.curve().type();
                slope[i] = c.curve().slope();
                shift[i] = c.curve().shift();
                bias[i] = c.curve().bias();
                i++;
            }
        }
    }

    /**
     * Bewertet eine Aktion.
     *
     * @param action Aktionsindex
     * @param inputs Eingabevektor
     * @return Score ({@code 0} = ausgeschlossen)
     */
    public double score(int action, double[] inputs) {
        int from = offset[action];
        int to = offset[action + 1];
        double logSum = 0;
        for (int i = from; i < to; i++) {
            double x = (inputs[input[i]] - min[i]) * scale[i];
            double y = UtilityCurve.evaluate(type[i], slope[i], shift[i], bias[i], x);
            if (y == 0) {
                return 0;
            }
            logSum += StrictMath.log(y);
        }
        double mean = to == from ? 1.0 : StrictMath.exp(logSum / (to - from));
        return actions.get(action).weight() * mean;
    }

    /**
     * Wählt wie {@link #select(double[])}, gibt aber der laufenden Aktion in den ersten zwei Sekunden einen
     * Trägheitsbonus ({@code #4456}): Ein anderer Kandidat gleichen Rangs muss ihren Score um mehr als 12 %
     * übertreffen.
     *
     * @param inputs         Eingangswerte
     * @param current        laufende Aktion oder {@code -1}
     * @param runningSeconds wie lange sie schon läuft
     * @return Index der gewählten Aktion oder {@code -1}
     */
    public int select(double[] inputs, int current, double runningSeconds) {
        return choose(inputs, runningSeconds < MOMENTUM_SECONDS ? current : -1);
    }

    /**
     * Wählt die beste Aktion.
     *
     * @param inputs Eingabevektor
     * @return Aktionsindex oder {@code -1}, wenn alle ausgeschlossen sind
     */
    public int select(double[] inputs) {
        return choose(inputs, -1);
    }

    private int choose(double[] inputs, int held) {
        int best = -1;
        int bestRank = 0;
        double bestScore = 0;
        for (int a = 0; a < actions.size(); a++) {
            int rank = actions.get(a).rank();
            if (best >= 0 && rank < bestRank) {
                continue;
            }
            double s = score(a, inputs) * (a == held ? MOMENTUM : 1.0);
            if (s > 0 && (best < 0 || rank > bestRank || s > bestScore)) {
                best = a;
                bestRank = rank;
                bestScore = s;
            }
        }
        lastScore = bestScore;
        return best;
    }

    /**
     * Score der zuletzt gewählten Aktion.
     *
     * @return Score
     */
    public double lastScore() {
        return lastScore;
    }

    /**
     * Die Kandidaten.
     *
     * @return Aktionen
     */
    public List<UtilityAction> actions() {
        return actions;
    }
}
