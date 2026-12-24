package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.graphics.stage3d.Stage3D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/** Ohne aktive Buehne entsteht nichts, was GL braucht. */
class Stage3DBackdropTest {

    @Test
    void staysIdleUntilStageIsActive() {
        Stage3D stage = new Stage3D();
        Stage3DBackdrop backdrop = new Stage3DBackdrop(() -> stage, () -> fail("GL ohne aktive Buehne"), null,
                message -> { });
        assertFalse(backdrop.active());
        assertFalse(backdrop.started());
        backdrop.dispose();
        stage.setActive(true);
        assertTrue(backdrop.active());
    }
}
