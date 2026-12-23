package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Safe-Area-Maske {@code #1347}. */
class SafeAreaMaskScreenTest {

    @Test
    void framesAreNinetyAndEightyPercentForAnyContentSize() {
        ScreenManager screens = new ScreenManager();
        SafeAreaMaskScreen mask = new SafeAreaMaskScreen();
        screens.showScreen(mask);
        for (float[] size : new float[][] {{1920, 1080}, {1280, 800}, {640, 960}}) {
            mask.layout(size[0], size[1]);
            Rect2f content = mask.getRoot().getBounds();
            for (float fraction : new float[] {SafeAreaMaskScreen.ACTION_SAFE, SafeAreaMaskScreen.TITLE_SAFE}) {
                Rect2f frame = SafeAreaMaskScreen.frame(content, fraction);
                assertEquals(size[0] * fraction, frame.width(), 0.01f);
                assertEquals(size[1] * fraction, frame.height(), 0.01f);
                assertEquals(size[0] * (1 - fraction) / 2, frame.x(), 0.01f);
                assertEquals(size[1] * (1 - fraction) / 2, frame.y(), 0.01f);
            }
        }
        screens.hideScreenImmediate(SafeAreaMaskScreen.SCREEN_NAME);
    }
}
