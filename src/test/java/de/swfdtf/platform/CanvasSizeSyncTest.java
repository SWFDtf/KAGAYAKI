package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link CanvasSizeSync} ({@code #5464}) rein rechnerisch; ein echter Browser-Zoom ist nicht Teil davon. */
class CanvasSizeSyncTest {

    @Test
    void zoomTo200PercentDoublesBufferWithoutAspectDistortion() {
        List<CanvasSizeSync.BufferSize> applied = new ArrayList<>();
        CanvasSizeSync sync = new CanvasSizeSync(applied::add);
        sync.onResize(1280, 720, 1.0);
        // Browser-Zoom 200 %: CSS-Fenster halbiert sich, devicePixelRatio verdoppelt sich
        CanvasSizeSync.BufferSize zoomed = sync.onResize(640, 360, 2.0);
        assertEquals(new CanvasSizeSync.BufferSize(1280, 720), zoomed);
        // Zoom 200 % bei unveraendertem CSS-Layout (Retina-Skalierung): Puffer doppelt
        CanvasSizeSync.BufferSize doubled = sync.onResize(1280, 720, 2.0);
        assertEquals(new CanvasSizeSync.BufferSize(2560, 1440), doubled);
        assertEquals(0.0, CanvasSizeSync.aspectError(1280, 720, doubled), 1e-9);
        assertEquals(2, applied.size(), "unveraenderte Groesse loest keinen neuen Aufruf aus");
    }

    @Test
    void fractionalRatioKeepsAspectWithinRounding() {
        for (double dpr : new double[] {1.25, 1.5, 1.75, 2.5, 3.0}) {
            CanvasSizeSync.BufferSize size = CanvasSizeSync.bufferFor(1001, 563, dpr);
            assertTrue(CanvasSizeSync.aspectError(1001, 563, size) < 0.5 / 563 + 1e-9, "dpr " + dpr);
        }
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> CanvasSizeSync.bufferFor(10, 10, 0));
        assertEquals(1, CanvasSizeSync.bufferFor(0, 0, 2).width());
    }
}
