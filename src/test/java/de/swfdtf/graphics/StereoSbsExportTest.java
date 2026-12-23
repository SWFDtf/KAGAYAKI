package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StereoSbsExportTest {

    private static final double IPD = 0.065;
    private static final double CONVERGENCE = 2.0;
    private static final double FOCAL = 800.0;

    @Test
    void pointsInTheConvergencePlaneHaveExactlyZeroDisparity() {
        StereoSbsExport stereo = new StereoSbsExport(IPD, CONVERGENCE);
        for (double x : new double[] {-1.5, -0.2, 0.0, 0.7, 3.0}) {
            assertEquals(0.0, stereo.disparity(x, CONVERGENCE, FOCAL), 1e-9, "Disparität bei X=" + x);
        }
    }

    @Test
    void disparityMatchesTheConvergenceFormulaAndChangesSignAcrossTheConvergencePlane() {
        StereoSbsExport stereo = new StereoSbsExport(IPD, CONVERGENCE);
        double nearDisparity = stereo.disparity(0.0, 1.0, FOCAL);
        double farDisparity = stereo.disparity(0.0, 4.0, FOCAL);
        assertEquals(FOCAL * IPD * (1.0 / CONVERGENCE - 1.0 / 1.0), nearDisparity, 1e-9);
        assertEquals(FOCAL * IPD * (1.0 / CONVERGENCE - 1.0 / 4.0), farDisparity, 1e-9);
        assertTrue(nearDisparity < 0.0 && farDisparity > 0.0, "Vorne und hinten entgegengesetzte Disparität");
    }

    @Test
    void eyeOffsetsAreSymmetricAroundTheCenter() {
        StereoSbsExport stereo = new StereoSbsExport(IPD, CONVERGENCE);
        assertEquals(-IPD / 2, stereo.eyeOffset(false), 1e-12);
        assertEquals(IPD / 2, stereo.eyeOffset(true), 1e-12);
    }

    @Test
    void sideBySideKeepsEachEyeInItsOwnHalf() {
        int[] left = {1, 2, 3, 4, 5, 6};
        int[] right = {11, 12, 13, 14, 15, 16};
        int[] out = StereoSbsExport.sideBySide(left, right, 3, 2);
        assertArrayEquals(new int[] {1, 2, 3, 11, 12, 13, 4, 5, 6, 14, 15, 16}, out);
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new StereoSbsExport(0.0, CONVERGENCE));
        assertThrows(IllegalArgumentException.class, () -> new StereoSbsExport(IPD, Double.NaN));
        StereoSbsExport stereo = new StereoSbsExport(IPD, CONVERGENCE);
        assertThrows(IllegalArgumentException.class, () -> stereo.projectX(0.0, 0.0, FOCAL, true));
        assertThrows(IllegalArgumentException.class,
                () -> StereoSbsExport.sideBySide(new int[] {1}, new int[] {1, 2}, 1, 1));
    }
}
