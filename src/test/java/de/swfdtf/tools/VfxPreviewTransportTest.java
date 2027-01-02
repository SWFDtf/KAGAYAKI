package de.swfdtf.tools;

import de.swfdtf.vfx.EmitterAsset;
import de.swfdtf.vfx.VfxModule;
import de.swfdtf.vfx.VfxModuleType;
import de.swfdtf.vfx.VfxParam;
import de.swfdtf.vfx.VfxSimTarget;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4905}: Einzelschritt zeigt bei deterministischem Seed identische Frames bei Wiederholung.
 */
class VfxPreviewTransportTest {

    private static EmitterAsset sparkEmitter() {
        return new EmitterAsset("sparks", VfxSimTarget.CPU, 10, 200, 1.0f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(50f))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of(
                        "min", new VfxParam.FloatValue(0.4f),
                        "max", new VfxParam.FloatValue(0.8f))),
                VfxModule.of(VfxModuleType.INIT_VELOCITY_CONE),
                VfxModule.of(VfxModuleType.UPDATE_GRAVITY),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
    }

    @Test
    void singleStepProducesIdenticalFramesOnDeterministicReplay() {
        VfxPreviewTransport transport = new VfxPreviewTransport(sparkEmitter(), 12345L);
        VfxPreviewTransport.FrameSnapshot[] firstRun = new VfxPreviewTransport.FrameSnapshot[15];
        for (int i = 0; i < firstRun.length; i++) {
            firstRun[i] = transport.step();
        }
        assertFalse(transport.isPlaying());
        assertTrue(transport.particleCount() > 0);
        assertEquals(15L, transport.frameIndex());

        transport.restart();
        assertEquals(0L, transport.frameIndex());
        for (int i = 0; i < firstRun.length; i++) {
            VfxPreviewTransport.FrameSnapshot replay = transport.step();
            assertTrue(firstRun[i].isIdenticalTo(replay), "Abweichung in Frame " + i);
        }
    }

    @Test
    void playPauseAndSlowMotionControlElapsedTime() {
        VfxPreviewTransport transport = new VfxPreviewTransport(sparkEmitter(), 7L);
        assertEquals(0, transport.tick(1f / 60f));
        transport.setTimeScale(0.5f);
        transport.play();
        assertTrue(transport.isPlaying());
        assertEquals(1, transport.tick(0.1f));
        assertEquals(0.05f, transport.elapsedSeconds(), 1e-6f);
        transport.pause();
        assertEquals(0, transport.tick(0.1f));
        assertEquals(0.05f, transport.elapsedSeconds(), 1e-6f);
    }
}
