package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SpanDisplayProjector} (#1588). */
class SpanDisplayProjectorTest {

    /** Akzeptanz #1588: der Übergang zwischen Monitor 1 und 2 überspringt genau die Rahmenbreite. */
    @Test
    void movingSpriteSkipsExactlyTheBezelWidthWhenCrossingDisplays() {
        SpanDisplayProjector projector = new SpanDisplayProjector(new int[] {1920, 1920}, new int[] {40}, false);
        assertEquals(3880, projector.panoramaWidth());
        int hidden = 0;
        Optional<SpanDisplayProjector.Position> firstAfterGap = Optional.empty();
        boolean inGap = false;
        for (int x = 1915; x <= 1960; x++) {
            Optional<SpanDisplayProjector.Position> p = projector.project(x);
            if (p.isEmpty()) {
                hidden++;
                inGap = true;
            } else if (inGap && firstAfterGap.isEmpty()) {
                firstAfterGap = p;
            }
        }
        assertEquals(40, hidden, "Rahmenbreite");
        assertEquals(new SpanDisplayProjector.Position(1, 0), firstAfterGap.orElseThrow());
        assertEquals(new SpanDisplayProjector.Position(0, 1919), projector.project(1919).orElseThrow());
    }

    /** Mit Kompensation läuft die Panorama-Koordinate ohne Lücke weiter. */
    @Test
    void compensatedBezelLeavesNoHiddenPixels() {
        SpanDisplayProjector projector = new SpanDisplayProjector(new int[] {1920, 1920}, new int[] {40}, true);
        assertEquals(3840, projector.panoramaWidth());
        for (int x = 0; x < projector.panoramaWidth(); x++) {
            assertTrue(projector.project(x).isPresent(), "Lücke bei " + x);
        }
        assertEquals(new SpanDisplayProjector.Position(1, 0), projector.project(1920).orElseThrow());
    }

    /** Ungültige Konfigurationen werden abgelehnt. */
    @Test
    void invalidConfigurationIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SpanDisplayProjector(new int[0], new int[0], false));
        assertThrows(IllegalArgumentException.class,
                () -> new SpanDisplayProjector(new int[] {10, 10}, new int[] {}, false));
        SpanDisplayProjector projector = new SpanDisplayProjector(new int[] {10}, new int[] {}, false);
        assertFalse(projector.project(9).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> projector.project(10));
    }
}
