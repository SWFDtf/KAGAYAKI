package de.swfdtf.ai;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Übersetzungsfehler der Behavior-DSL mit allen Diagnosen ({@code #4428}).
 */
public final class BtCompileException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient List<BtDiagnostic> diagnostics;

    BtCompileException(List<BtDiagnostic> diagnostics) {
        super(diagnostics.stream().map(BtDiagnostic::toString).collect(Collectors.joining("\n")));
        this.diagnostics = List.copyOf(diagnostics);
    }

    /**
     * Alle Diagnosen.
     *
     * @return Diagnosen
     */
    public List<BtDiagnostic> diagnostics() {
        return diagnostics;
    }
}
