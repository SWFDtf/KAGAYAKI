package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4951}: Abgespielter Cache stimmt bitgenau mit Live-Simulation überein.
 */
class VfxSimCacheTest {

    private static EmitterAsset emitter() {
        return new EmitterAsset("cached", VfxSimTarget.CPU, 10, 128, 1f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(30f))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of(
                        "min", new VfxParam.FloatValue(0.5f),
                        "max", new VfxParam.FloatValue(1.0f))),
                VfxModule.of(VfxModuleType.INIT_VELOCITY_CONE),
                VfxModule.of(VfxModuleType.UPDATE_GRAVITY),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
    }

    @Test
    void cachedReplayAndScrubbingMatchLiveSimulationBitwise() {
        EmitterAsset asset = emitter();
        float dt = 1f / 60f;
        int frames = 30;

        VfxWorld recordedWorld = new VfxWorld(10_000, 10_000, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), 99L);
        int hRec = recordedWorld.spawn(asset, 0f, 0f, 0f, 99L);
        VfxSimCache cache = new VfxSimCache(dt);
        cache.record(recordedWorld, hRec, 128, frames);
        assertEquals(frames, cache.frameCount());

        // Neue Live-Welt mit identischem Seed bitgenau gegen den Cache prüfen
        VfxWorld liveWorld = new VfxWorld(10_000, 10_000, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), 99L);
        int hLive = liveWorld.spawn(asset, 0f, 0f, 0f, 99L);
        for (int f = 0; f < frames; f++) {
            liveWorld.update(dt);
            assertTrue(cache.matchesLiveBitwise(f, liveWorld, hLive, 128), "Mismatch in Frame " + f);
        }

        // Scrubbing zu t = 0.25 s (Frame 14)
        VfxSimCache.CachedFrame scrubbed = cache.sampleAtTime(15 * dt);
        assertEquals(14, scrubbed.frameIndex());
        assertTrue(scrubbed.isBitIdenticalTo(cache.frame(14)));
    }
}
