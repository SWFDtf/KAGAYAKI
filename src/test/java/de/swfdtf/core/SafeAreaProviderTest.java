package de.swfdtf.core;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link SafeAreaProvider} ({@code #5444}).
 */
class SafeAreaProviderTest {

    private static final Rect2f TEXTBOX = new Rect2f(140, 790, 1640, 250);

    @Test
    void desktopHasFullCanvasAsSafeArea() {
        SafeAreaProvider desktop = new SafeAreaProvider(SafeAreaProvider.DESKTOP_1080P);

        assertEquals(new Rect2f(0, 0, 1920, 1080), desktop.safeRectLogical());
        assertEquals(TEXTBOX, desktop.fit(TEXTBOX));
        assertFalse(desktop.overlapsUnsafe(TEXTBOX));
    }

    @Test
    void canonicalTextboxOverlapsHomeIndicatorAndGestureBarWithoutSafeArea() {
        assertTrue(new SafeAreaProvider(SafeAreaProvider.IPHONE_15_PRO).overlapsUnsafe(TEXTBOX));
        assertTrue(new SafeAreaProvider(SafeAreaProvider.PIXEL_8).overlapsUnsafe(TEXTBOX));
    }

    @Test
    void fittedRectsAvoidInsetsCutoutsAndRoundedCorners() {
        for (SafeAreaProvider.DeviceProfile profile
                : new SafeAreaProvider.DeviceProfile[] {SafeAreaProvider.IPHONE_15_PRO, SafeAreaProvider.PIXEL_8}) {
            SafeAreaProvider provider = new SafeAreaProvider(profile);
            Rect2f safe = provider.safeRectLogical();
            // Volle Canvas-Fläche und alle vier Ecken: angepasst darf nichts Unsicheres überlappen.
            Rect2f[] probes = {
                TEXTBOX, new Rect2f(0, 0, 1920, 1080), new Rect2f(0, 0, 300, 200),
                new Rect2f(1700, 900, 220, 180), new Rect2f(0, 900, 200, 180), new Rect2f(1700, 0, 220, 100)
            };
            for (Rect2f r : probes) {
                Rect2f fitted = provider.fit(r);
                assertFalse(provider.overlapsUnsafe(fitted), profile.id() + " " + r + " -> " + fitted);
                assertTrue(fitted.x() >= safe.x() && fitted.bottom() <= safe.bottom() + 1e-3f);
            }
            assertEquals(TEXTBOX.width(), provider.fit(TEXTBOX).width(), 1e-3f, "Textbox wird nur verschoben");
        }
    }

    @Test
    void cutoutAndCornerDetectionWorksOnFullScreenDevicePixels() {
        SafeAreaProvider.DeviceProfile notchOnly = new SafeAreaProvider.DeviceProfile("t",
                SafeAreaProvider.Platform.IOS, 1920, 1080, SafeAreaProvider.Insets.NONE, 100.0f,
                java.util.List.of(new Rect2f(0, 500, 50, 80)));
        SafeAreaProvider p = new SafeAreaProvider(notchOnly);

        assertTrue(p.overlapsUnsafe(new Rect2f(0, 400, 100, 300)), "Notch");
        assertTrue(p.overlapsUnsafe(new Rect2f(5, 5, 100, 100)), "abgerundete Ecke");
        assertFalse(p.overlapsUnsafe(new Rect2f(100, 100, 300, 300)));
        Rect2f safe = p.safeRectLogical();
        assertEquals(50.0f, safe.x(), 1e-3f);
        assertFalse(p.overlapsUnsafe(safe), safe.toString());
    }
}
