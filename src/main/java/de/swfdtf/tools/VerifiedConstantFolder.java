package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Translation Validation für KIR-Optimierungen ({@code #5406}). Ein Pass wird auf eine Funktion angewendet, danach
 * werden Original und Ergebnis im echten {@link IrInterpreter} auf einem Gitter ganzzahliger Eingaben verglichen.
 * Eine Abweichung lehnt die Optimierung mit Gegenbeispiel ab. Das ist eine bounded Prüfung, kein SMT-Beweis: es
 * gibt keinen SMT-Solver im Projekt.
 */
public final class VerifiedConstantFolder {

    /** Schwelle für Parameter, damit das Gitter klein bleibt. */
    private static final int MAX_PARAMS = 4;
    private static final List<Long> GRID = List.of(-3L, -2L, -1L, 0L, 1L, 2L, 3L, 7L, 1000003L);
    private static final String ORIGINAL = "original";
    private static final String OPTIMIZED = "optimized";

    /**
     * Ergebnis einer Prüfung.
     *
     * @param accepted       {@code true}, wenn alle geprüften Eingaben übereinstimmen
     * @param counterexample Gegenbeispiel bei Ablehnung, sonst leer
     */
    public record Verdict(boolean accepted, String counterexample) {
    }

    private final IrPass pass;

    /**
     * Erzeugt einen Validator für einen Optimierungs-Pass.
     *
     * @param pass zu prüfender Pass
     */
    public VerifiedConstantFolder(IrPass pass) {
        this.pass = Objects.requireNonNull(pass, "pass");
    }

    /**
     * Liefert den Validator für den Standard-Pass {@code constfold}.
     *
     * @return Validator für {@code constfold}
     */
    public static VerifiedConstantFolder standard() {
        return new VerifiedConstantFolder(IrStandardPasses.all().stream()
                .filter(p -> "constfold".equals(p.name()))
                .findFirst()
                .orElseThrow());
    }

    /**
     * Wendet den Pass an und prüft das Ergebnis gegen das Original.
     *
     * @param original Eingabefunktion
     * @return Prüfergebnis
     */
    public Verdict check(KagayakiIr.Function original) {
        KagayakiIr.Function optimized = pass.run(original, new IrPassManager().analyses());
        return validate(original, optimized);
    }

    /**
     * Vergleicht zwei Funktionen auf dem Eingabegitter.
     *
     * @param original  Eingabefunktion
     * @param optimized Ergebnis der Optimierung
     * @return Prüfergebnis
     * @throws IllegalArgumentException bei Parametern, die nicht {@code int} sind, oder zu vielen Parametern
     */
    public static Verdict validate(KagayakiIr.Function original, KagayakiIr.Function optimized) {
        if (!original.params().equals(optimized.params()) || original.returnType() != optimized.returnType()) {
            return new Verdict(false, "Signatur verändert");
        }
        int n = original.params().size();
        if (n > MAX_PARAMS) {
            throw new IllegalArgumentException("höchstens " + MAX_PARAMS + " Parameter");
        }
        for (KagayakiIr.Param p : original.params()) {
            if (p.type() != KagayakiIr.Type.INT) {
                throw new IllegalArgumentException("nur int-Parameter werden geprüft");
            }
        }
        KagayakiIr.Module module = new KagayakiIr.Module("verify", null, List.of(
                new KagayakiIr.Function(ORIGINAL, original.params(), original.returnType(),
                        original.anchor(), original.blocks()),
                new KagayakiIr.Function(OPTIMIZED, optimized.params(), optimized.returnType(),
                        optimized.anchor(), optimized.blocks())));
        for (long[] args : grid(n)) {
            String a = outcome(module, ORIGINAL, args);
            String b = outcome(module, OPTIMIZED, args);
            if (!a.equals(b)) {
                return new Verdict(false, "args=" + Arrays.toString(args) + ": original=" + a
                        + ", optimized=" + b);
            }
        }
        return new Verdict(true, "");
    }

    private static String outcome(KagayakiIr.Module module, String function, long[] args) {
        Object[] boxed = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            boxed[i] = args[i];
        }
        try {
            return String.valueOf(new IrInterpreter(module).setStepLimit(100_000).call(function, boxed));
        } catch (IrInterpreter.IrExecutionException e) {
            return "error(" + e.getMessage() + ")";
        }
    }

    private static List<long[]> grid(int n) {
        int total = 1;
        for (int i = 0; i < n; i++) {
            total *= GRID.size();
        }
        List<long[]> out = new ArrayList<>(total);
        for (int k = 0; k < total; k++) {
            long[] args = new long[n];
            int rest = k;
            for (int i = 0; i < n; i++) {
                args[i] = GRID.get(rest % GRID.size());
                rest /= GRID.size();
            }
            out.add(args);
        }
        return out;
    }
}
