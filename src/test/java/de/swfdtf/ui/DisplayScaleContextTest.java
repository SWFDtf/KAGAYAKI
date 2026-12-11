package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Ziel {@code #1828}: Snapping-Rechnung (Pixelbild siehe {@code DisplayScaleSnappingGpuTest}). */
class DisplayScaleContextTest {

    @Test
    void edgesAndStrokesLandOnPhysicalPixels() {
        for (float scale : new float[]{1.25f, 1.5f, 2.0f}) {
            DisplayScaleContext context = DisplayScaleContext.of(scale);
            Rect2f r = context.snap(new Rect2f(10.3f, 7.7f, 101.2f, 33.4f));
            for (float edge : new float[]{r.x(), r.y(), r.x() + r.width(), r.y() + r.height(),
                    context.strokeWidth(1.0f)}) {
                assertEquals(Math.round(edge * scale), edge * scale, 1e-3f);
            }
            assertEquals(Math.max(1, Math.round(scale)), context.strokeWidth(1.0f) * scale, 1e-3f);
            assertEquals(1.0f, context.strokeWidth(0.1f) * scale, 1e-3f);
            assertEquals(0.0f, context.strokeWidth(0.0f));
        }
        assertThrows(IllegalArgumentException.class, () -> DisplayScaleContext.of(0.0f));
    }

    @Test
    void activationIsScoped() {
        DisplayScaleContext outer = DisplayScaleContext.of(1.5f);
        try (var a = outer.activate()) {
            try (var b = DisplayScaleContext.of(2.0f).activate()) {
                assertEquals(2.0f, DisplayScaleContext.current().scale());
            }
            assertSame(outer, DisplayScaleContext.current());
        }
        assertNull(DisplayScaleContext.current());
    }
}
