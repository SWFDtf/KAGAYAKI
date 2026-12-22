package de.swfdtf.lsp;

import de.swfdtf.parser.ScriptDebugger;
import de.swfdtf.parser.ScriptRuntime;

/**
 * Laufende Skriptumgebung, an die der {@link VJavaDebugAdapter} angeschlossen ist ({@code #5279}).
 *
 * <p>Implementierungen bestimmen, auf welchem Thread die Laufzeit arbeitet: In der Engine ist das der Engine-Thread
 * (die Studio-Bridge reicht Aufgaben dorthin weiter), im {@link HeadlessDebugTarget} ein eigener Thread.</p>
 */
public interface DebugTarget extends AutoCloseable {

    /**
     * Liefert die Laufzeit, die debuggt wird.
     *
     * @return Laufzeit
     */
    ScriptRuntime runtime();

    /**
     * Liefert den mit der Laufzeit verbundenen Debugger.
     *
     * @return Debugger, bereits an {@link #runtime()} angehängt
     */
    ScriptDebugger debugger();

    /**
     * Führt Code auf dem Thread der Laufzeit aus und kehrt zurück, wenn er fertig ist.
     *
     * @param task Aufgabe
     */
    void execute(Runnable task);

    /**
     * Gibt an, ob der Adapter die Laufzeit selbst durch Dialoge, Menüs und Pausen treiben muss. Eine laufende Engine
     * treibt sie selbst ({@code false}); das {@link HeadlessDebugTarget} nicht.
     *
     * @return {@code true}, wenn der Adapter nach jedem Fortsetzen Dialoge automatisch weiterschalten soll
     */
    boolean autoAdvance();

    /**
     * Startet die Skriptausführung bei Bedarf (nur für Ziele, die nicht schon laufen).
     *
     * @param entryLabel Startlabel oder {@code null} für das Projektstandardlabel
     */
    default void startScript(String entryLabel) {
    }

    @Override
    void close();
}
