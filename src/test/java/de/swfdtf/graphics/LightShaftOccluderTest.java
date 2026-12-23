package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LightShaftOccluderTest {

    @Test
    void merlonsSplitTheSunIntoOneBundlePerGap() {
        float[] castle = new float[100];
        for (int x = 0; x < castle.length; x++) {
            boolean merlon = (x / 10) % 2 == 0;
            castle[x] = merlon ? 1.0f : 0.0f;
        }
        List<LightShaftOccluder.Bundle> bundles = LightShaftOccluder.shaftBundles(castle, 0.5f);
        assertEquals(5, bundles.size());
        for (int i = 0; i < 5; i++) {
            assertEquals(new LightShaftOccluder.Bundle(10 + 20 * i, 20 + 20 * i), bundles.get(i));
        }
    }

    @Test
    void openGapAtTheEdgeEndsTheBundleAtTheRowEnd() {
        float[] row = {1.0f, 0.0f, 0.0f};
        assertEquals(List.of(new LightShaftOccluder.Bundle(1, 3)), LightShaftOccluder.shaftBundles(row, 0.5f));
    }

    @Test
    void nanIsTreatedAsBlocking() {
        float[] row = {Float.NaN, 0.0f};
        assertEquals(List.of(new LightShaftOccluder.Bundle(1, 2)), LightShaftOccluder.shaftBundles(row, 0.5f));
    }

    @Test
    void blockedColumnsAreTheComplementOfTheBundles() {
        float[] row = {1.0f, 0.0f, 0.2f, 0.9f};
        boolean[] blocked = LightShaftOccluder.blockedColumns(row, 0.5f);
        assertArrayEquals(new boolean[] {true, false, false, true}, blocked);
        assertEquals(row.length, blocked.length);
    }

    @Test
    void emptyRowHasNoBundles() {
        assertEquals(List.of(), LightShaftOccluder.shaftBundles(new float[0], 0.5f));
        assertEquals(0, LightShaftOccluder.blockedColumns(new float[0], 0.5f).length);
    }
}
