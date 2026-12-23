package de.swfdtf.tools;

import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SplittableRandom;
import java.util.TreeMap;

/**
 * Monte-Carlo-Analyse einer Story ({@code #5408}): spielt das Projekt viele Male mit gleichverteilt zufälligen
 * Menüentscheidungen in der echten {@link ScriptRuntime} und schätzt End-Häufigkeiten und Pfadlängen. Flags und
 * Bedingungen wirken wie im Spiel.
 *
 * <p>Für die ersten {@value #QUASI_DIMENSIONS} Entscheidungen kommt eine zufällig verschobene Halton-Folge zum
 * Einsatz (randomisiertes Quasi-Monte-Carlo, deutlich kleinerer Schätzfehler als unabhängige Ziehungen), danach
 * Pseudozufall. Ein „Ende“ ist das Label, in dem die Story endet. Eingaben erhalten den Vorgabewert, Zeitlimits
 * laufen nicht ab.</p>
 */
public final class StoryPathSampler {

    /** Anzahl der Entscheidungen mit Halton-Folge. */
    public static final int QUASI_DIMENSIONS = 16;
    private static final int[] PRIMES = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53};
    private static final int MAX_DECISIONS = 1_000;

    private final VJavaAst.ProjectAst project;
    private final String entryLabel;

    /**
     * Erzeugt den Sampler.
     *
     * @param project    geladenes Projekt
     * @param entryLabel Startlabel
     */
    public StoryPathSampler(VJavaAst.ProjectAst project, String entryLabel) {
        this.project = Objects.requireNonNull(project, "project");
        this.entryLabel = Objects.requireNonNull(entryLabel, "entryLabel");
    }

    /**
     * Schätzung aus einer Stichprobe.
     *
     * @param samples            Anzahl gespielter Durchläufe
     * @param endFrequencies     End-Label auf relative Häufigkeit
     * @param meanDecisions      mittlere Zahl der Entscheidungen
     * @param meanSteps          mittlere Zahl gezeigter Dialoge, Menüs und Eingaben
     * @param maxSteps           längster Pfad in Schritten
     * @param unfinished         Durchläufe, die das Entscheidungslimit erreichten (in keiner Häufigkeit enthalten)
     */
    public record Report(int samples, Map<String, Double> endFrequencies, double meanDecisions, double meanSteps,
                         int maxSteps, int unfinished) {
    }

    /**
     * Zieht Stichproben.
     *
     * @param samples Anzahl Durchläufe (mindestens 1)
     * @param seed    Startwert; gleiche Werte liefern gleiche Ergebnisse
     * @return Schätzung
     */
    public Report sample(int samples, long seed) {
        if (samples < 1) {
            throw new IllegalArgumentException("samples < 1");
        }
        SplittableRandom random = new SplittableRandom(seed);
        double[] shift = random.doubles(QUASI_DIMENSIONS).toArray();
        Map<String, Integer> ends = new TreeMap<>();
        long decisions = 0;
        long steps = 0;
        int maxSteps = 0;
        int unfinished = 0;
        for (int run = 0; run < samples; run++) {
            StoryDriver driver = new StoryDriver(project, entryLabel, random.nextLong());
            int depth = 0;
            while (driver.runtime().getStatus() != ScriptRuntime.Status.ENDED && depth < MAX_DECISIONS) {
                if (driver.runtime().getStatus() == ScriptRuntime.Status.WAITING_INPUT) {
                    driver.apply(StoryDecision.input(null));
                } else {
                    List<Integer> options = driver.selectable();
                    if (options.isEmpty()) {
                        break;
                    }
                    double u = depth < QUASI_DIMENSIONS
                            ? (radicalInverse(run + 1, PRIMES[depth]) + shift[depth]) % 1.0
                            : random.nextDouble();
                    driver.apply(StoryDecision.choice(options.get((int) (u * options.size()))));
                }
                depth++;
            }
            if (driver.runtime().getStatus() == ScriptRuntime.Status.ENDED) {
                ends.merge(driver.runtime().getCurrentLabel(), 1, Integer::sum);
            } else {
                unfinished++;
            }
            decisions += depth;
            steps += driver.steps();
            maxSteps = Math.max(maxSteps, driver.steps());
        }
        Map<String, Double> frequencies = new TreeMap<>();
        ends.forEach((label, count) -> frequencies.put(label, count / (double) samples));
        return new Report(samples, frequencies, decisions / (double) samples, steps / (double) samples, maxSteps,
                unfinished);
    }

    private static double radicalInverse(int index, int base) {
        double result = 0;
        double fraction = 1.0 / base;
        for (int i = index; i > 0; i /= base) {
            result += fraction * (i % base);
            fraction /= base;
        }
        return result;
    }
}
