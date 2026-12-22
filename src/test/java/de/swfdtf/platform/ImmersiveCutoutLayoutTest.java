package de.swfdtf.platform;

import de.swfdtf.platform.ImmersiveCutoutLayout.Insets;
import de.swfdtf.platform.ImmersiveCutoutLayout.Rect;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link ImmersiveCutoutLayout} ({@code #5472}) mit simulierten Insets; kein echtes Gerät. */
class ImmersiveCutoutLayoutTest {

    @Test
    void rendersFullScreenWhileTextAvoidsCameraCutout() {
        int[] hides = {0};
        ImmersiveCutoutLayout layout = new ImmersiveCutoutLayout(2400, 1080, () -> hides[0]++);
        assertEquals(1, hides[0]);
        // Landscape, Kamera-Aussparung links (Notch 120 px breit) mitten oben im Querformat
        layout.onCutoutInsets(new Insets(120, 0, 0, 0));
        Rect cutout = new Rect(0, 400, 120, 200);
        assertEquals(new Rect(0, 0, 2400, 1080), layout.renderArea());
        Rect text = layout.safeArea();
        assertTrue(ImmersiveCutoutLayout.clearOfCutouts(text, List.of(cutout)));
        assertFalse(ImmersiveCutoutLayout.clearOfCutouts(layout.renderArea(), List.of(cutout)));
    }

    @Test
    void swipeShowsBarsThenControllerHidesThemAgain() {
        int[] hides = {0};
        ImmersiveCutoutLayout layout = new ImmersiveCutoutLayout(1080, 2400, () -> hides[0]++);
        layout.onCutoutInsets(new Insets(0, 90, 0, 0));
        layout.onSystemBarsVisibilityChanged(true, new Insets(0, 63, 0, 126));
        assertEquals(2, hides[0]);
        assertEquals(new Rect(0, 90, 1080, 2400 - 90 - 126), layout.safeArea());
        layout.onSystemBarsVisibilityChanged(false, Insets.NONE);
        assertEquals(new Rect(0, 90, 1080, 2310), layout.safeArea());
        assertEquals(new Rect(0, 0, 1080, 2400), layout.renderArea());
    }
}
