package de.swfdtf.core;

import de.swfdtf.core.ShotPresetRegistry.ActorPose;
import de.swfdtf.core.ShotPresetRegistry.BodyFrameShot;
import de.swfdtf.core.ShotPresetRegistry.ShotPose;
import de.swfdtf.core.ShotPresetRegistry.ShotTemplate;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ShotPresetRegistry} ({@code #1756}). */
class ShotPresetRegistryTest {

    private static final double TOLERANCE = 1e-9;

    @Test
    void defaultsContainNamedShotTemplates() {
        ShotPresetRegistry registry = ShotPresetRegistry.withDefaults();
        assertEquals(Set.of("over_shoulder_left", "low_angle_hero", "dutch_tension"), registry.names());
    }

    @Test
    void switchingActorKeepsExactRelativeShotAngleToBodyForwardAndEyeHeight() {
        ShotPresetRegistry registry = ShotPresetRegistry.withDefaults();
        ActorPose first = new ActorPose(0.0, 0.0, 0.0, 0.0, 1.6);
        ActorPose second = new ActorPose(5.0, 0.2, -3.0, 2.1, 1.45);

        for (String name : registry.names()) {
            ShotPose camFirst = registry.bind(name, first);
            ShotPose camSecond = registry.bind(name, second);
            BodyFrameShot a = ShotPresetRegistry.bodyFrame(first, camFirst);
            BodyFrameShot b = ShotPresetRegistry.bodyFrame(second, camSecond);
            assertEquals(a.forwardMeters(), b.forwardMeters(), TOLERANCE, name + " forward");
            assertEquals(a.sideMeters(), b.sideMeters(), TOLERANCE, name + " side");
            assertEquals(a.heightAboveEye(), b.heightAboveEye(), TOLERANCE, name + " height");
            assertEquals(a.relativeYaw(), b.relativeYaw(), TOLERANCE, name + " yaw");
            assertEquals(a.pitch(), b.pitch(), TOLERANCE, name + " pitch");
            assertEquals(a.roll(), b.roll(), TOLERANCE, name + " roll");
        }
    }

    @Test
    void overShoulderLeftSitsBehindAndLeftOfBodyAtTemplateOffsets() {
        ShotPresetRegistry registry = ShotPresetRegistry.withDefaults();
        ActorPose actor = new ActorPose(2.0, 0.0, -4.0, 1.0, 1.6);
        BodyFrameShot shot = ShotPresetRegistry.bodyFrame(actor, registry.bind("over_shoulder_left", actor));
        assertEquals(-1.1, shot.forwardMeters(), TOLERANCE);
        assertEquals(-0.35, shot.sideMeters(), TOLERANCE);
        assertEquals(-0.1, shot.heightAboveEye(), TOLERANCE);
    }

    @Test
    void customTemplateRegistersAndBindsWithYawOffset() {
        ShotPresetRegistry registry = new ShotPresetRegistry();
        registry.register(new ShotTemplate("tilt_test", 0.0, 0.0, 0.0, 0.25, 0.0, 0.0));
        assertTrue(registry.find("tilt_test").isPresent());
        ActorPose actor = new ActorPose(0.0, 0.0, 0.0, 0.5, 1.6);
        BodyFrameShot shot = ShotPresetRegistry.bodyFrame(actor, registry.bind("tilt_test", actor));
        assertEquals(0.25, shot.relativeYaw(), TOLERANCE);
    }

    @Test
    void unknownTemplateAndDuplicateNameAreRejected() {
        ShotPresetRegistry registry = ShotPresetRegistry.withDefaults();
        ActorPose actor = new ActorPose(0.0, 0.0, 0.0, 0.0, 1.6);
        assertThrows(IllegalArgumentException.class, () -> registry.bind("missing", actor));
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(new ShotTemplate("low_angle_hero", 0, 0, 0, 0, 0, 0)));
    }
}
