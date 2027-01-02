package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.core.InputTiming;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Einbindung der Kapitel-8-Bausteine in Spiel und Studio. */
class Ch08WiringTest {

    @AfterEach
    void resetTiming() {
        InputTiming.apply(0, 0, 0, 0);
    }

    @Test
    void holdDeleteTakesExactlyTheConfiguredTimeAndAbortsOnRelease() {
        InputTiming.apply(0, 0, 0, 1500);
        AtomicInteger deleted = new AtomicInteger();
        HoldDeleteButton button = new HoldDeleteButton("Delete", deleted::incrementAndGet);
        button.setBounds(new de.swfdtf.math.Rect2f(0, 0, 100, 34));
        button.dispatchMouseDown(10, 10, 0);
        frames(button, 14);
        button.dispatchMouseUp(10, 10, 0);
        frames(button, 20);
        assertEquals(0, deleted.get(), "losgelassen nach 1,4 s");

        button.dispatchMouseDown(10, 10, 0);
        frames(button, 14);
        assertEquals(0, deleted.get(), "1400 ms reichen nicht");
        frames(button, 1);
        assertEquals(1, deleted.get(), "bei 1500 ms");
    }

    @Test
    void holdDeleteReleasesWhenTheKeyIsNoLongerDown() {
        AtomicInteger deleted = new AtomicInteger();
        HoldDeleteButton button = new HoldDeleteButton("Delete", deleted::incrementAndGet);
        button.setFocused(true);
        button.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        button.releaseUnlessKeyDown(new InputManager());
        frames(button, 20);
        assertEquals(0, deleted.get());
        assertEquals(0.0, button.progress());
    }

    // Ein Frame = 100 ms, mehr zählt der Knopf nicht je Frame.
    private static void frames(UiNode node, int count) {
        for (int i = 0; i < count; i++) {
            node.update(0.1);
        }
    }
}
