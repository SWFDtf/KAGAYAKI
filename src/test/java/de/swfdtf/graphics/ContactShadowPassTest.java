package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1651}: Kleinstdetails unterhalb der Shadow-Map-Texelgröße erzeugen sichtbare Kontakt-Verdunklung am
 * Bodenkontakt.
 */
class ContactShadowPassTest {

    static final int W = 64;
    static final int H = 32;
    static final double PPU = 210.0;
    static final double GROUND = 10.0;
    static final double PROP_HEIGHT = 0.06;
    static final int PROP_X = 20;
    static final int PROP_Y = 12;
    static final int PROP_SIZE = 6;
    /** Texelgröße einer typischen Shadow-Map-Kaskade in Metern. */
    static final double SHADOW_TEXEL = 0.05;
    static final double[] LIGHT = {0.6, 0.0, -0.8};

    /** Ebener Boden mit einem kleinen quadratischen Prop (Draufsicht, Oberseite näher an der Kamera). */
    static float[] scene() {
        float[] depth = new float[W * H];
        Arrays.fill(depth, (float) GROUND);
        for (int y = PROP_Y; y < PROP_Y + PROP_SIZE; y++) {
            for (int x = PROP_X; x < PROP_X + PROP_SIZE; x++) {
                depth[y * W + x] = (float) (GROUND - PROP_HEIGHT);
            }
        }
        return depth;
    }

    static ContactShadowPass pass() {
        return new ContactShadowPass(0.1, PPU, 0.005, 0.5, 1.0);
    }

    @Test
    void propBelowShadowMapTexelDarkensTheGroundAtItsContactLine() {
        double propWidth = PROP_SIZE / PPU;
        assertTrue(propWidth < SHADOW_TEXEL, "Prop " + propWidth + " m ist kleiner als der Shadow-Map-Texel");
        // Shadow-Map: Texelzentren im Raster SHADOW_TEXEL; das Prop deckt in Lichtrichtung kein Zentrum ab.
        double propMin = PROP_X / PPU;
        double propMax = (PROP_X + PROP_SIZE) / PPU;
        double firstCenter = (Math.floor(propMin / SHADOW_TEXEL) + 0.5) * SHADOW_TEXEL;
        boolean shadowMapSeesProp = false;
        for (double c = firstCenter; c < propMax + SHADOW_TEXEL; c += SHADOW_TEXEL) {
            shadowMapSeesProp |= c >= propMin && c <= propMax;
        }
        assertTrue(!shadowMapSeesProp, "kein Shadow-Map-Texelzentrum trifft das Prop: es wirft dort keinen Schatten");

        float[] vis = pass().render(scene(), W, H, LIGHT[0], LIGHT[1], LIGHT[2]);
        float contact = vis[(PROP_Y + 2) * W + PROP_X - 1];
        float minAll = 1f;
        int darkened = 0;
        for (float v : vis) {
            minAll = Math.min(minAll, v);
            if (v < 0.95f) {
                darkened++;
            }
        }
        System.out.printf("[#1651] Kontaktpixel Sichtbarkeit %.3f, Minimum %.3f, verdunkelte Pixel %d%n", contact,
                minAll, darkened);
        assertTrue(contact <= 0.6f, "sichtbare Kontakt-Verdunklung direkt am Bodenkontakt: " + contact);
        assertEquals(1.0f, vis[(PROP_Y + 2) * W + 5], 0.0f, "weit entfernter Boden bleibt unverdunkelt");
        assertEquals(1.0f, vis[(PROP_Y + 2) * W + PROP_X + 3], 0.0f, "Propoberseite verschattet sich nicht selbst");
        assertEquals(1.0f, vis[(PROP_Y + 2) * W + PROP_X + PROP_SIZE + 2], 0.0f,
                "lichtzugewandte Seite bleibt hell");
        assertTrue(darkened >= PROP_SIZE, "Schatten ist mehrere Pixel breit: " + darkened);
        // Die Verdunklung klingt mit dem Abstand vom Kontakt monoton ab.
        float prev = 0f;
        for (int x = PROP_X - 1; x >= PROP_X - 10; x--) {
            float v = vis[(PROP_Y + 2) * W + x];
            assertTrue(v >= prev - 1e-6f, "monoton heller mit Abstand");
            prev = v;
        }
    }

    @Test
    void flatGroundNeverShadowsItselfAndEightStepsAreUsed() {
        float[] flat = new float[W * H];
        Arrays.fill(flat, 10f);
        float[] vis = pass().render(flat, W, H, LIGHT[0], LIGHT[1], LIGHT[2]);
        for (float v : vis) {
            assertEquals(1.0f, v, 0.0f);
        }
        assertEquals(8, ContactShadowPass.STEPS);
        assertTrue(ContactShadowPass.FRAGMENT_GLSL.contains("i <= 8"));
    }

    @Test
    void thicknessIgnoresFarForegroundAndStrengthScalesDarkening() {
        float[] depth = scene();
        // Vordergrund extrem nah an der Kamera: Differenz übersteigt die Dicke -> kein Treffer.
        for (int y = PROP_Y; y < PROP_Y + PROP_SIZE; y++) {
            for (int x = PROP_X; x < PROP_X + PROP_SIZE; x++) {
                depth[y * W + x] = 5f;
            }
        }
        float[] far = pass().render(depth, W, H, LIGHT[0], LIGHT[1], LIGHT[2]);
        assertEquals(1.0f, far[(PROP_Y + 2) * W + PROP_X - 1], 0.0f);
        ContactShadowPass half = new ContactShadowPass(0.1, PPU, 0.005, 0.5, 0.5);
        double full = pass().visibility(scene(), W, H, PROP_X - 1, PROP_Y + 2, LIGHT[0], LIGHT[1], LIGHT[2]);
        double soft = half.visibility(scene(), W, H, PROP_X - 1, PROP_Y + 2, LIGHT[0], LIGHT[1], LIGHT[2]);
        assertEquals(1.0 - (1.0 - full) * 0.5, soft, 1e-12);
    }

    @Test
    void borderPixelsDoNotReadOutsideTheBuffer() {
        float[] vis = pass().render(scene(), W, H, 0.6, 0.0, -0.8);
        assertEquals(W * H, vis.length);
        assertThrows(IllegalArgumentException.class, () -> new ContactShadowPass(0, 1, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ContactShadowPass(1, 1, 0.5, 0.5, 1));
        assertThrows(IllegalArgumentException.class, () -> new ContactShadowPass(1, 1, 0, 1, 1.5));
    }
}
