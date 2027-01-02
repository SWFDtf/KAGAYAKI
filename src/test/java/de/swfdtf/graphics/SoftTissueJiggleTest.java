package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4921}: Schwingung klingt nach Stopp innerhalb der konfigurierten Dämpfungszeit ab.
 */
class SoftTissueJiggleTest {

    @Test
    void jiggleSettlesWithinConfiguredDampingTimeAfterStop() {
        Vector3f[] offsets = {
            new Vector3f(0.05f, 0.0f, 0.0f),
            new Vector3f(-0.05f, 0.0f, 0.0f),
            new Vector3f(0.0f, 0.05f, 0.05f)
        };
        float settlingTime = 0.4f;
        SoftTissueJiggle jiggle = new SoftTissueJiggle(offsets, settlingTime, 0.65f);

        Vector3f anchor = new Vector3f(0f, 0f, 0f);
        Quaternionf rot = new Quaternionf();
        jiggle.reset(anchor, rot);

        // Plötzlicher Bewegungssprung -> sekundäre Nachschwingung
        anchor.set(0.25f, 0f, 0f);
        jiggle.update(1f / 60f, anchor, rot);
        float peakDisplacement = jiggle.maxDisplacement(anchor, rot);
        assertTrue(peakDisplacement > 0.05f, "Es soll eine spürbare Schwingung entstehen: " + peakDisplacement);

        // Stopp und Abklingen über genau die konfigurierte Dämpfungszeit
        int steps = Math.round(settlingTime * 60f);
        for (int i = 0; i < steps; i++) {
            jiggle.update(1f / 60f, anchor, rot);
        }
        float remaining = jiggle.maxDisplacement(anchor, rot);
        assertTrue(remaining < peakDisplacement * 0.02f,
                "Restschwingung nach " + settlingTime + " s: " + remaining + " vs. Peak " + peakDisplacement);
    }
}
