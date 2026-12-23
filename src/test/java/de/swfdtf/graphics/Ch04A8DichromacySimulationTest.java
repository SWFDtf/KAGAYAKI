package de.swfdtf.graphics;

import de.swfdtf.graphics.DichromacySimulation.Type;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** Tests für {@link DichromacySimulation} (Kapitel 4, Ziel #1796). */
class Ch04A8DichromacySimulationTest {

    private static final Type[] SIMULATED = {Type.PROTANOPIA, Type.DEUTERANOPIA, Type.TRITANOPIA};

    @Test
    void ch04a81796WhiteAndNeutralGreyStayNeutralForEveryDeficiency() {
        for (Type type : SIMULATED) {
            double[] white = DichromacySimulation.simulateLinear(1.0, 1.0, 1.0, type);
            assertArrayEquals(new double[]{1.0, 1.0, 1.0}, white, 1.0e-5, type.name());
            double[] grey = DichromacySimulation.simulateLinear(0.3, 0.3, 0.3, type);
            assertArrayEquals(new double[]{0.3, 0.3, 0.3}, grey, 1.0e-5, type.name());
        }
    }

    @Test
    void ch04a81796NoneLeavesArgbUnchangedAndKeepsAlphaForSimulatedModes() {
        int colour = 0x80C83219;
        assertEquals(colour, DichromacySimulation.simulate(colour, Type.NONE));
        for (Type type : SIMULATED) {
            int out = DichromacySimulation.simulate(colour, type);
            assertEquals(0x80000000, out & 0xFF000000, "Alpha bleibt erhalten: " + type);
        }
    }

    @Test
    void ch04a81796DeficiencyChangesSaturatedRedButNotGreyAndIsDeterministic() {
        int red = 0xFFFF0000;
        assertNotEquals(red, DichromacySimulation.simulate(red, Type.PROTANOPIA));
        assertEquals(DichromacySimulation.simulate(red, Type.PROTANOPIA),
                DichromacySimulation.simulate(red, Type.PROTANOPIA));
        int grey = 0xFF808080;
        assertEquals(grey, DichromacySimulation.simulate(grey, Type.DEUTERANOPIA));
    }

    @Test
    void ch04a81796OutputStaysInUnitRange() {
        for (Type type : SIMULATED) {
            double[] out = DichromacySimulation.simulateLinear(1.0, 0.0, 0.0, type);
            for (double v : out) {
                assertEquals(v, Math.max(0.0, Math.min(1.0, v)), 0.0, type.name());
            }
        }
    }
}
