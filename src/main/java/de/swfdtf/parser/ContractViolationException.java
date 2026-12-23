package de.swfdtf.parser;

/**
 * Verletzter Vertrag ({@code requires}, {@code ensures}, {@code invariant}) oder Refinement-Guard zur Laufzeit
 * ({@code #1071}, {@code #1114}).
 */
public class ContractViolationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Quelldatei der Klausel. */
    private final String sourceFile;
    /** 1-basierte Quellzeile der Klausel. */
    private final int lineNumber;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param kind       Art der Klausel ({@code requires}, {@code ensures}, {@code invariant}, {@code refinement})
     * @param sourceFile Quelldatei
     * @param lineNumber 1-basierte Zeile
     */
    public ContractViolationException(String kind, String sourceFile, int lineNumber) {
        super("Vertrag verletzt: " + kind + " (" + sourceFile + ":" + lineNumber + ")");
        this.sourceFile = sourceFile;
        this.lineNumber = lineNumber;
    }

    /**
     * Liefert die Quelldatei der verletzten Klausel.
     *
     * @return Quelldatei
     */
    public String getSourceFile() {
        return sourceFile;
    }

    /**
     * Liefert die Quellzeile der verletzten Klausel.
     *
     * @return 1-basierte Zeile
     */
    public int getLineNumber() {
        return lineNumber;
    }
}
