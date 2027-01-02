package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4926}: 5000 Statisten zeigen keine synchrone Bewegung zweier benachbarter Figuren.
 */
class CrowdAnimInstancerTest {

    @Test
    void fiveThousandInstancesShowNoSynchronizedNeighbors() {
        int cols = 100;
        int rows = 50;
        CrowdAnimInstancer crowd = new CrowdAnimInstancer(cols, rows, 4, 2.0f, 42L);
        assertEquals(5000, crowd.instanceCount());

        int[] variantCounts = new int[4];
        for (float time : new float[] {0f, 0.7f, 2.3f}) {
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    int idx = r * cols + c;
                    CrowdAnimInstancer.InstanceState cur = crowd.sample(idx, time);
                    if (time == 0f) {
                        variantCounts[cur.variantIndex()]++;
                    }
                    if (c + 1 < cols) {
                        CrowdAnimInstancer.InstanceState right = crowd.sample(idx + 1, time);
                        boolean synced = cur.variantIndex() == right.variantIndex()
                                && CrowdAnimInstancer.phaseDistance(
                                cur.normalizedPhase(), right.normalizedPhase()) < 0.01f;
                        assertTrue(!synced, "Synchroner rechter Nachbar bei (" + c + ", " + r + ") t=" + time);
                    }
                    if (r + 1 < rows) {
                        CrowdAnimInstancer.InstanceState down = crowd.sample(idx + cols, time);
                        boolean synced = cur.variantIndex() == down.variantIndex()
                                && CrowdAnimInstancer.phaseDistance(
                                cur.normalizedPhase(), down.normalizedPhase()) < 0.01f;
                        assertTrue(!synced, "Synchroner unterer Nachbar bei (" + c + ", " + r + ") t=" + time);
                    }
                }
            }
        }
        // Alle Varianten werden genutzt
        for (int v = 0; v < 4; v++) {
            assertTrue(variantCounts[v] > 1000, "Variante " + v + " unterrepräsentiert: " + variantCounts[v]);
        }
    }
}
