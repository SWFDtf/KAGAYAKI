package de.swfdtf.tools;

import java.util.Objects;

/**
 * Benannte, cachebare Analyse einer KIR-Funktion ({@code #5304}). Gleichheit ist die Objektidentität der
 * Berechnung plus Name; Analysen werden deshalb als Konstanten angelegt.
 *
 * @param name    eindeutiger Name
 * @param compute Berechnung aus der Funktion; das Ergebnis darf nicht verändert werden
 * @param <R>     Ergebnistyp
 */
public record IrAnalysis<R>(String name, java.util.function.Function<KagayakiIr.Function, R> compute) {

    /**
     * Prüft die Komponenten.
     *
     * @param name    Name
     * @param compute Berechnung
     */
    public IrAnalysis {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(compute, "compute");
    }
}
