package de.swfdtf.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** {@code #2715}: nur markierte Symbole werden in RTL gespiegelt. */
class Chapter9MirrorOnRtlTest {

    @Test
    void navigationIconsFlipAndOthersStay() {
        ImageButton back = new ImageButton("back.png", "back.png", () -> { }).setMirrorOnRtl(true);
        ImageButton clock = new ImageButton("clock.png", "clock.png", () -> { });
        assertNull(back.uvRect());

        back.setMirrored(true);
        clock.setMirrored(true);

        assertEquals(-1.0f, back.uvRect().width());
        assertNull(clock.uvRect());
    }
}
