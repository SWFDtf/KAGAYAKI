package de.swfdtf.ai;

import de.swfdtf.ai.AuditorySensor.Hearing;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt das Akzeptanzkriterium von {@code #4439}: Schritt hinter Beton, Schuss im selben Raum. */
final class AuditorySensorTest {

    private static final double THRESHOLD_DB = 10.0;

    /** Hörer bei (0, 1.7, 0); Beton-Wand bei x 1.5 bis 2.0, volle Höhe. */
    private static final double LX = 0.0;
    private static final double LY = 1.7;
    private static final double LZ = 0.0;

    private static AabbSoundOcclusion concreteWall() {
        return new AabbSoundOcclusion().addWall(1.5, 0.0, -10.0, 2.0, 3.0, 10.0, SoundMaterial.CONCRETE);
    }

    @Test
    void footstepBehindConcreteWallFallsBelowHearingThreshold() {
        AuditorySensor sensor = new AuditorySensor(THRESHOLD_DB, concreteWall());

        Hearing hearing = sensor.hear(SoundClass.FOOTSTEP, 3.0, 0.0, 0.0, LX, LY, LZ, PerceptionState.UNAWARE);

        assertFalse(hearing.audible(), "Schritt hinter Beton muss unter der Hörschwelle bleiben");
        assertTrue(hearing.intensityDb() < THRESHOLD_DB, "Pegel " + hearing.intensityDb());
        assertEquals(PerceptionState.UNAWARE, hearing.state());
    }

    @Test
    void sameFootstepWithoutWallIsAboveThresholdSoTheWallCausesTheDrop() {
        AuditorySensor sensor = new AuditorySensor(THRESHOLD_DB, SoundOcclusion.NONE);

        Hearing hearing = sensor.hear(SoundClass.FOOTSTEP, 3.0, 0.0, 0.0, LX, LY, LZ, PerceptionState.UNAWARE);

        assertTrue(hearing.audible(), "Kontrolle ohne Wand muss hörbar sein");
        assertTrue(hearing.intensityDb() >= THRESHOLD_DB, "Pegel " + hearing.intensityDb());
        assertEquals(PerceptionState.SUSPICIOUS, hearing.state());
    }

    @Test
    void gunshotInSameRoomTriggersAlert() {
        AuditorySensor sensor = new AuditorySensor(THRESHOLD_DB, concreteWall());

        Hearing hearing = sensor.hear(SoundClass.GUNSHOT, 8.0, 0.0, 0.0, LX, LY, LZ, PerceptionState.UNAWARE);

        assertTrue(hearing.audible());
        assertEquals(PerceptionState.ALERT, hearing.state(), "Schuss im selben Raum muss Alarm auslösen");
    }

    @Test
    void gunshotBehindWallIsStillHeardButWallsReduceTheLevel() {
        AuditorySensor sensor = new AuditorySensor(THRESHOLD_DB, concreteWall());
        AuditorySensor open = new AuditorySensor(THRESHOLD_DB, SoundOcclusion.NONE);

        Hearing behind = sensor.hear(SoundClass.GUNSHOT, 8.0, 0.0, 0.0, LX, LY, LZ, PerceptionState.UNAWARE);
        Hearing clear = open.hear(SoundClass.GUNSHOT, 8.0, 0.0, 0.0, LX, LY, LZ, PerceptionState.UNAWARE);

        assertEquals(clear.intensityDb() - SoundMaterial.CONCRETE.transmissionLossDb(), behind.intensityDb(), 1e-9);
        assertEquals(PerceptionState.ALERT, behind.state());
    }

    @Test
    void footstepBeyondRangeIsNotHeardAndAlertNeverDowngrades() {
        AuditorySensor sensor = new AuditorySensor(THRESHOLD_DB, SoundOcclusion.NONE);

        Hearing far = sensor.hear(SoundClass.FOOTSTEP, 40.0, 0.0, 0.0, LX, LY, LZ, PerceptionState.UNAWARE);
        assertFalse(far.audible(), "Schritt außerhalb der Reichweite");

        Hearing quiet = sensor.hear(SoundClass.FOOTSTEP, 3.0, 0.0, 0.0, LX, LY, LZ, PerceptionState.ALERT);
        assertEquals(PerceptionState.ALERT, quiet.state(), "ein Schritt darf Alarm nicht zurücksetzen");
    }
}
