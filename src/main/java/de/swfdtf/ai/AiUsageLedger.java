package de.swfdtf.ai;

import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Token- und Kostenbudget pro Projekt und Monat mit Verbrauchsanzeige je Funktion ({@code #6042}).
 *
 * <p>Ein Projekt ohne gesetztes Budget darf keine Cloud-Anfragen senden. Kosten werden in Mikro-Einheiten
 * (1/1.000.000 der Währungseinheit) geführt und aus der Tokenzahl mit dem Tarif des Budgets berechnet, aufgerundet.
 * Die Klasse ist thread-sicher und liest keine Systemuhr; der Monat wird vom Aufrufer übergeben.</p>
 */
public final class AiUsageLedger {

    /** Tokens pro Tarifeinheit (Tarif gilt je 1000 Tokens). */
    private static final long TARIFF_UNIT = 1000L;

    /**
     * Budget eines Projekts je Monat.
     *
     * @param maxTokens                    maximale Tokenzahl je Monat
     * @param maxCostMicros                maximale Kosten je Monat in Mikro-Einheiten
     * @param costPerThousandTokensMicros  Tarif in Mikro-Einheiten je 1000 Tokens
     */
    public record Budget(long maxTokens, long maxCostMicros, long costPerThousandTokensMicros) {

        /**
         * Prüft die Budgetwerte.
         *
         * @param maxTokens                   maximale Tokenzahl, nicht negativ
         * @param maxCostMicros               maximale Kosten, nicht negativ
         * @param costPerThousandTokensMicros Tarif, nicht negativ
         * @throws IllegalArgumentException wenn ein Wert negativ ist
         */
        public Budget {
            if (maxTokens < 0 || maxCostMicros < 0 || costPerThousandTokensMicros < 0) {
                throw new IllegalArgumentException("Budgetwerte dürfen nicht negativ sein");
            }
        }
    }

    /**
     * Verbrauch in Tokens und Mikro-Kosten.
     *
     * @param tokens      verbrauchte Tokens
     * @param costMicros  verbrauchte Kosten in Mikro-Einheiten
     */
    public record Usage(long tokens, long costMicros) {

        /** Leerer Verbrauch. */
        public static final Usage ZERO = new Usage(0L, 0L);

        /**
         * Addiert zwei Verbräuche.
         *
         * @param other anderer Verbrauch, darf nicht {@code null} sein
         * @return Summe beider Verbräuche
         */
        public Usage plus(Usage other) {
            Objects.requireNonNull(other, "other");
            return new Usage(tokens + other.tokens, costMicros + other.costMicros);
        }
    }

    private final Map<String, Budget> budgets = new HashMap<>();
    private final Map<String, Usage> monthly = new HashMap<>();
    private final Map<String, Map<String, Usage>> byFunction = new HashMap<>();

    /**
     * Legt ein leeres Buch ohne Budgets an.
     */
    public AiUsageLedger() {
        // Felder werden initialisiert; keine weitere Einrichtung nötig.
    }

    /**
     * Setzt oder ersetzt das Budget eines Projekts.
     *
     * @param projectId Projektkennung, darf nicht leer sein
     * @param budget    neues Budget
     * @throws NullPointerException     wenn ein Argument {@code null} ist
     * @throws IllegalArgumentException wenn die Projektkennung leer ist
     */
    public synchronized void setBudget(String projectId, Budget budget) {
        Objects.requireNonNull(projectId, "projectId");
        Objects.requireNonNull(budget, "budget");
        if (projectId.isBlank()) {
            throw new IllegalArgumentException("Projektkennung darf nicht leer sein");
        }
        budgets.put(projectId, budget);
    }

    /**
     * Prüft, ob eine geschätzte Anfrage noch innerhalb des Monatsbudgets liegt.
     *
     * @param projectId       Projektkennung
     * @param month           Abrechnungsmonat
     * @param estimatedTokens geschätzte Tokens der Anfrage
     * @throws AiAccessDeniedException wenn kein Budget gesetzt ist oder das Budget überschritten würde
     */
    public synchronized void requireCapacity(String projectId, YearMonth month, long estimatedTokens) {
        Budget budget = budgetOf(projectId);
        Usage used = usage(projectId, month);
        long cost = costFor(estimatedTokens, budget.costPerThousandTokensMicros());
        if (used.tokens() + estimatedTokens > budget.maxTokens()
                || used.costMicros() + cost > budget.maxCostMicros()) {
            throw new AiAccessDeniedException("Monatsbudget von " + projectId + " für " + month
                    + " erschöpft: weitere Cloud-Anfragen sind blockiert. Lokale Anbieter bleiben nutzbar,"
                    + " oder das Budget im Projekt erhöhen.");
        }
    }

    /**
     * Bucht einen Verbrauch auf das Projekt, den Monat und die Funktion.
     *
     * @param projectId Projektkennung
     * @param month     Abrechnungsmonat
     * @param function  Funktion, die den Verbrauch verursacht hat
     * @param tokens    verbrauchte Tokens
     * @return Gesamtverbrauch des Projekts im Monat nach der Buchung
     * @throws AiAccessDeniedException  wenn kein Budget gesetzt ist
     * @throws IllegalArgumentException wenn {@code tokens} negativ ist
     */
    public synchronized Usage record(String projectId, YearMonth month, String function, long tokens) {
        Objects.requireNonNull(function, "function");
        if (tokens < 0) {
            throw new IllegalArgumentException("Tokenzahl darf nicht negativ sein");
        }
        Budget budget = budgetOf(projectId);
        Usage delta = new Usage(tokens, costFor(tokens, budget.costPerThousandTokensMicros()));
        String key = key(projectId, month);
        Usage total = monthly.merge(key, delta, Usage::plus);
        byFunction.computeIfAbsent(key, k -> new TreeMap<>()).merge(function, delta, Usage::plus);
        return total;
    }

    /**
     * Liefert den Gesamtverbrauch eines Projekts im Monat.
     *
     * @param projectId Projektkennung
     * @param month     Abrechnungsmonat
     * @return Verbrauch, {@link Usage#ZERO} wenn noch nichts gebucht wurde
     */
    public synchronized Usage usage(String projectId, YearMonth month) {
        return monthly.getOrDefault(key(projectId, month), Usage.ZERO);
    }

    /**
     * Liefert den Verbrauch je Funktion eines Projekts im Monat.
     *
     * @param projectId Projektkennung
     * @param month     Abrechnungsmonat
     * @return unveränderliche Sicht, sortiert nach Funktionsname
     */
    public synchronized Map<String, Usage> usageByFunction(String projectId, YearMonth month) {
        Map<String, Usage> functions = byFunction.get(key(projectId, month));
        return functions == null ? Map.of() : Map.copyOf(functions);
    }

    private Budget budgetOf(String projectId) {
        Budget budget = budgets.get(projectId);
        if (budget == null) {
            throw new AiAccessDeniedException("Kein Budget für Projekt " + projectId
                    + " gesetzt: Cloud-Anfragen sind blockiert.");
        }
        return budget;
    }

    private static long costFor(long tokens, long costPerThousandTokensMicros) {
        return (Math.multiplyExact(tokens, costPerThousandTokensMicros) + TARIFF_UNIT - 1) / TARIFF_UNIT;
    }

    private static String key(String projectId, YearMonth month) {
        return projectId + "|" + month;
    }
}
