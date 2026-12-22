package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt den pure-Java-Anteil von {@code #5529}: Im Tabletop-Modus liegt die Textbox in der unteren Displayhälfte.
 * Die Prüfung im Tabletop-Emulator ist nicht Teil dieses Tests.
 */
class FoldPostureListenerTest {

    private static final int WIDTH = 2208;
    private static final int HEIGHT = 1840;

    @Test
    void tabletopTextBoxLiesInLowerHalfForScatteredHingePositions() {
        for (int hinge : new int[] {1, 100, HEIGHT / 2, 1200, HEIGHT - 1}) {
            FoldPostureListener.Layout layout = FoldPostureListener.layout(FoldPostureListener.Posture.TABLETOP,
                    new FoldPostureListener.Hinge(FoldPostureListener.Orientation.HORIZONTAL, true, hinge),
                    WIDTH, HEIGHT);

            assertTrue(layout.textBox().y() >= HEIGHT / 2, "Textbox nicht in unterer Hälfte bei Scharnier " + hinge);
            assertEquals(HEIGHT, layout.textBox().y() + layout.textBox().height());
            assertEquals(layout.textBox().y(), layout.stage().height());
        }
    }

    @Test
    void postureDerivedFromHingeAndNotifiesListenersOnChange() {
        FoldPostureListener listener = new FoldPostureListener();
        List<FoldPostureListener.Posture> seen = new ArrayList<>();
        listener.addListener(seen::add);

        listener.update(new FoldPostureListener.Hinge(FoldPostureListener.Orientation.HORIZONTAL, true, 900));
        listener.update(new FoldPostureListener.Hinge(FoldPostureListener.Orientation.HORIZONTAL, true, 800));
        listener.update(new FoldPostureListener.Hinge(FoldPostureListener.Orientation.HORIZONTAL, false, 800));

        assertEquals(List.of(FoldPostureListener.Posture.TABLETOP, FoldPostureListener.Posture.FLAT), seen);
        assertEquals(FoldPostureListener.Posture.FLAT, listener.current());
    }

    @Test
    void bookPostureSplitsWidthInsteadOfHeight() {
        FoldPostureListener.Layout layout = FoldPostureListener.layout(FoldPostureListener.Posture.BOOK,
                new FoldPostureListener.Hinge(FoldPostureListener.Orientation.VERTICAL, true, WIDTH / 2),
                WIDTH, HEIGHT);

        assertEquals(WIDTH / 2, layout.stage().width());
        assertEquals(WIDTH / 2, layout.textBox().x());
        assertEquals(HEIGHT, layout.textBox().height());
    }
}
