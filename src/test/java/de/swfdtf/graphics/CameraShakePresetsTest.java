package de.swfdtf.graphics;

import de.swfdtf.math.ScreenShake;
import de.swfdtf.math.Vec2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CameraShakePresetsTest {

    @Test
    void everyPresetIsAvailableAtFullIntensityWithItsBaseAmplitude() {
        CameraShakePresets presets = new CameraShakePresets(1.0);
        for (CameraShakePresets.Preset preset : CameraShakePresets.Preset.values()) {
            ScreenShake shake = presets.create(preset);
            assertEquals(preset.baseAmplitudeX(), shake.getAmplitudeX(), 1e-6f, preset.name());
            assertEquals(preset.baseAmplitudeY(), shake.getAmplitudeY(), 1e-6f, preset.name());
        }
    }

    @Test
    void globalIntensityScalesEveryPresetAmplitude() {
        CameraShakePresets presets = new CameraShakePresets(0.5);
        for (CameraShakePresets.Preset preset : CameraShakePresets.Preset.values()) {
            ScreenShake shake = presets.create(preset);
            assertEquals(preset.baseAmplitudeX() * 0.5f, shake.getAmplitudeX(), 1e-6f, preset.name());
            assertEquals(preset.baseAmplitudeY() * 0.5f, shake.getAmplitudeY(), 1e-6f, preset.name());
        }
    }

    @Test
    void zeroIntensityProducesNoOffsetAtAnyTime() {
        CameraShakePresets presets = new CameraShakePresets(0.0);
        for (CameraShakePresets.Preset preset : CameraShakePresets.Preset.values()) {
            ScreenShake shake = presets.create(preset);
            for (int i = 0; i < 40; i++) {
                shake.update(0.05f);
                Vec2f offset = shake.getOffset();
                assertEquals(0.0f, offset.x(), 0.0f, preset.name());
                assertEquals(0.0f, offset.y(), 0.0f, preset.name());
            }
        }
    }

    @Test
    void intensityIsClampedAndNonFiniteValuesAreRejected() {
        CameraShakePresets presets = new CameraShakePresets(2.0);
        assertEquals(1.0, presets.intensity(), 0.0);
        presets.setIntensity(-1.0);
        assertEquals(0.0, presets.intensity(), 0.0);
        assertThrows(IllegalArgumentException.class, () -> presets.setIntensity(Double.NaN));
        assertThrows(NullPointerException.class, () -> presets.create(null));
    }
}
