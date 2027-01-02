package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #6066}: Handgelenk-Panel erscheint beim Drehen der Hand und blendet sich danach aus.
 */
class XrWristMenuTest {

    private static final List<XrWristMenu.Action> ACTIONS = List.of(
            new XrWristMenu.Action("save", "Speichern"),
            new XrWristMenu.Action("log", "Verlauf"));

    @Test
    void panelAppearsWhenWristTurnsTowardHeadHoldsInHysteresisAndFadesOut() {
        XrWristMenu menu = new XrWristMenu(40.0f, 60.0f, 0.25f, 0.05f, ACTIONS);
        menu.setReadingProgress(1.4f);
        assertEquals(1.0f, menu.readingProgress(), 1e-5f);
        menu.setReadingProgress(0.42f);

        XrPose head = XrPose.at(0.0f, 1.6f, 0.0f);

        // Handgelenk zeigt nach unten (weg vom Kopf).
        Quaternionf awayRot = new Quaternionf().rotationX((float) Math.toRadians(180.0));
        XrPose wristAway = new XrPose(0.0f, 1.2f, -0.4f, awayRot.x, awayRot.y, awayRot.z, awayRot.w);
        XrWristMenu.State hidden = menu.update(wristAway, head, 0.1f);
        assertFalse(hidden.visible());
        assertEquals(0.0f, hidden.opacity(), 1e-5f);

        // Handgelenk dreht sich direkt Richtung Kopf (+Y zeigt zu head).
        Quaternionf towardRot = new Quaternionf().rotationX((float) Math.toRadians(45.0));
        XrPose wristToward = new XrPose(0.0f, 1.2f, -0.4f, towardRot.x, towardRot.y, towardRot.z, towardRot.w);
        XrWristMenu.State fadingIn = menu.update(wristToward, head, 0.125f);
        assertTrue(fadingIn.visible());
        assertEquals(0.5f, fadingIn.opacity(), 1e-4f);
        assertEquals(0.42f, fadingIn.readingProgress(), 1e-5f);
        assertEquals(2, fadingIn.actions().size());

        XrWristMenu.State shown = menu.update(wristToward, head, 0.2f);
        assertTrue(shown.visible());
        assertEquals(1.0f, shown.opacity(), 1e-5f);

        // Zwischen 40° und 60° (Hysterese-Band) bleibt das Panel ruhig sichtbar.
        Quaternionf bandRot = new Quaternionf().rotationX((float) Math.toRadians(-5.0));
        XrPose wristBand = new XrPose(0.0f, 1.2f, -0.4f, bandRot.x, bandRot.y, bandRot.z, bandRot.w);
        XrWristMenu.State held = menu.update(wristBand, head, 0.1f);
        assertTrue(held.visible());
        assertEquals(1.0f, held.opacity(), 1e-5f);

        // Handgelenk dreht sich weg (> 60°): blendet aus.
        XrWristMenu.State fadingOut = menu.update(wristAway, head, 0.125f);
        assertFalse(fadingOut.visible());
        assertEquals(0.5f, fadingOut.opacity(), 1e-4f);

        XrWristMenu.State gone = menu.update(wristAway, head, 0.2f);
        assertFalse(gone.visible());
        assertEquals(0.0f, gone.opacity(), 1e-5f);
    }

    @Test
    void rejectsInvalidConfiguration() {
        assertThrows(IllegalArgumentException.class,
                () -> new XrWristMenu(60.0f, 40.0f, 0.2f, 0.05f, ACTIONS));
        XrWristMenu menu = new XrWristMenu(40.0f, 60.0f, 0.2f, 0.05f, ACTIONS);
        assertThrows(IllegalArgumentException.class, () -> menu.setReadingProgress(Float.NaN));
    }
}
