package de.swfdtf.ai;

/**
 * Fehlermeldung des Behavior-DSL-Compilers ({@code #4428}).
 *
 * @param code       Fehlercode ({@code KAG-AI-001}: ungültige Kind-Kardinalität, {@code KAG-AI-002}: sonstiger Fehler)
 * @param sourceFile Quelldatei
 * @param line       Zeile (1-basiert)
 * @param message    Beschreibung
 */
public record BtDiagnostic(String code, String sourceFile, int line, String message) {

    @Override
    public String toString() {
        return sourceFile + ":" + line + ": " + code + " " + message;
    }
}
