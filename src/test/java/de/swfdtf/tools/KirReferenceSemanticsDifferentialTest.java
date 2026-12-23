package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Differentialtest der Referenzsemantik gegen den {@link IrInterpreter} über 1000 zufällige Programme ({@code #5405}).
 */
class KirReferenceSemanticsDifferentialTest {

    private static final long[][] INPUTS = {{0, 0}, {1, -1}, {7, 3}, {-4, 9}, {123456, -987654}};

    @Test
    void thousandRandomProgramsAgreeWithInterpreter() {
        for (long seed = 0; seed < 1000; seed++) {
            KagayakiIr.Function f = KirRandomPrograms.generate(5405L * 1000 + seed);
            KagayakiIr.Module module = new KagayakiIr.Module("diff", null, List.of(f));
            for (long[] args : INPUTS) {
                long expected = KirReferenceSemantics.evaluate(f, args[0], args[1]);
                Object actual = new IrInterpreter(module).call("f", args[0], args[1]);
                assertEquals(expected, actual, "Abweichung bei Seed " + seed + " für Eingabe "
                        + args[0] + "," + args[1]);
            }
        }
    }
}
