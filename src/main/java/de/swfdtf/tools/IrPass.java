package de.swfdtf.tools;

import java.util.Set;

/**
 * Ein KIR-Optimierungs-Pass ({@code #5304}). Passes nummerieren Werte und Blöcke nicht neu, damit Diffs nur die
 * tatsächlichen Änderungen zeigen.
 */
public interface IrPass {

    /**
     * Liefert den Namen, unter dem der Pass konfiguriert wird.
     *
     * @return Pass-Name
     */
    String name();

    /**
     * Transformiert eine Funktion. Ohne Änderung wird eine zur Eingabe gleiche Funktion zurückgegeben.
     *
     * @param function Eingabe
     * @param analyses Analyse-Zugriff mit Cache
     * @return Ergebnis
     */
    KagayakiIr.Function run(KagayakiIr.Function function, IrPassManager.Analyses analyses);

    /**
     * Liefert die Analysen, die auch nach einer Änderung durch diesen Pass gültig bleiben.
     *
     * @return erhaltene Analysen (Standard: keine)
     */
    default Set<IrAnalysis<?>> preservedAnalyses() {
        return Set.of();
    }
}
