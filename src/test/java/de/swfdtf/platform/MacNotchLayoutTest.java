package de.swfdtf.platform;

import de.swfdtf.platform.ImmersiveCutoutLayout.Rect;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5591} nur am Modell-Layout: Im Vollbild-Rechteck mit Aussparung überlappt keine Inhaltsfläche die
 * Aussparung und bleibt innerhalb des Bildschirms. Ein echtes Notch-Gerät mit {@code safeAreaInsets} fehlt.
 */
class MacNotchLayoutTest {

    private static final int SCREEN_WIDTH = 1512;
    private static final int SCREEN_HEIGHT = 982;
    private static final Rect NOTCH = new Rect(656, 0, 200, 32);

    private static void assertInsideScreenAndClearOfNotch(Rect area, Rect notch) {
        assertTrue(area.x() >= 0 && area.y() >= 0, "Inhalt ragt links oder oben heraus");
        assertTrue(area.x() + area.width() <= SCREEN_WIDTH, "Inhalt ragt rechts heraus");
        assertTrue(area.y() + area.height() <= SCREEN_HEIGHT, "Inhalt ragt unten heraus");
        assertTrue(ImmersiveCutoutLayout.clearOfCutouts(area, List.of(notch)),
                "Inhalt überlappt die Aussparung");
    }

    @Test
    void belowNotchStartsAtNotchBottomAndAvoidsIt() {
        MacNotchLayout layout = new MacNotchLayout(SCREEN_WIDTH, SCREEN_HEIGHT, NOTCH);

        Rect area = layout.textArea(MacNotchLayout.Mode.BELOW_NOTCH);

        assertEquals(new Rect(0, 32, SCREEN_WIDTH, SCREEN_HEIGHT - 32), area);
        assertInsideScreenAndClearOfNotch(area, NOTCH);
    }

    @Test
    void aroundNotchUsesWiderSideOverFullHeightAndAvoidsIt() {
        MacNotchLayout layout = new MacNotchLayout(SCREEN_WIDTH, SCREEN_HEIGHT, NOTCH);

        Rect area = layout.textArea(MacNotchLayout.Mode.AROUND_NOTCH);

        assertEquals(SCREEN_HEIGHT, area.height());
        assertInsideScreenAndClearOfNotch(area, NOTCH);
    }

    @Test
    void aroundNotchPicksRightSideWhenItIsWider() {
        Rect offsetNotch = new Rect(100, 0, 200, 32);
        MacNotchLayout layout = new MacNotchLayout(SCREEN_WIDTH, SCREEN_HEIGHT, offsetNotch);

        Rect area = layout.textArea(MacNotchLayout.Mode.AROUND_NOTCH);

        assertEquals(new Rect(300, 0, SCREEN_WIDTH - 300, SCREEN_HEIGHT), area);
        assertInsideScreenAndClearOfNotch(area, offsetNotch);
    }
}
