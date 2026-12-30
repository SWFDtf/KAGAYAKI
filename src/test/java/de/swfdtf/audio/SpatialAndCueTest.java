package de.swfdtf.audio;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.SOFTLoopback;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static de.swfdtf.audio.DspTestSupport.amplitude;
import static de.swfdtf.audio.DspTestSupport.db;
import static de.swfdtf.audio.DspTestSupport.sine;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpatialAndCueTest {

    private static final int FS = 48_000;

    @Test
    void halfTurnSwapsFrontAndBackWithoutLevelChange() {
        AmbisonicDecoder decoder = new AmbisonicDecoder();
        float[][] front = {{1f}, {0f}, {0f}, {1f}};
        decoder.setHeadRotation(Math.PI, 0, 0);
        decoder.process(front, new float[1], new float[1], 1);
        assertEquals(-1f, front[3][0], 1e-6);
        assertEquals(0f, front[1][0], 1e-6);
        assertEquals(1f, front[0][0], 1e-6);
        AmbisonicDecoder left = new AmbisonicDecoder();
        float[][] ahead = {{1f}, {0f}, {0f}, {1f}};
        float[] l = new float[1];
        float[] r = new float[1];
        // Kopf nach rechts gedreht: die Quelle vorne liegt nun links.
        left.setHeadRotation(-Math.PI / 2, 0, 0);
        left.process(ahead, l, r, 1);
        assertEquals(1f, l[0], 1e-6);
        assertEquals(0f, r[0], 1e-6);
    }

    @Test
    void nearSourceRaisesTheLevelDifference() {
        double[] ild = new double[2];
        double[] distance = {2.0, 0.2};
        for (int k = 0; k < 2; k++) {
            NearFieldCompensator near = new NearFieldCompensator(FS);
            near.setSource(-(distance[k] + 0.0875), 0);
            float[] l = new float[FS];
            float[] r = new float[FS];
            near.process(sine(1000, 0.3, FS, FS), l, r, FS);
            ild[k] = db(amplitude(l, FS / 2, FS, 1000, FS) / amplitude(r, FS / 2, FS, 1000, FS));
        }
        assertTrue(ild[1] - ild[0] > 12, ild[0] + " / " + ild[1]);
    }

    @Test
    void dopplerIsExactAndIgnoresSpawnJumps() {
        DopplerProcessor doppler = new DopplerProcessor();
        Vector3f listener = new Vector3f();
        double dt = 1.0 / 100;
        float ratio = doppler.update(new Vector3f(-60, 0, 0), listener, dt);
        assertEquals(1f, ratio);
        float x = -60;
        for (int i = 0; i < 100; i++) {
            x += (float) (30 * dt);
            ratio = doppler.update(new Vector3f(x, 0, 0), listener, dt);
        }
        assertEquals(343.0 / 313.0, ratio, 1e-4);
        for (int i = 0; i < 300; i++) {
            x += (float) (30 * dt);
            ratio = doppler.update(new Vector3f(x, 0, 0), listener, dt);
        }
        assertEquals(343.0 / 373.0, ratio, 1e-4);
        assertEquals(ratio, doppler.update(new Vector3f(9000, 0, 0), listener, dt), 1e-4);
    }

    @Test
    void openingADoorSweepsTheLowpass() {
        PortalFilter portal = new PortalFilter(FS, 0.3f);
        assertEquals(450, portal.cutoffHz(), 1e-6);
        portal.moveTo(1, 1.5);
        double previous = portal.cutoffHz();
        float[] block = new float[4800];
        for (int i = 0; i < 16; i++) {
            portal.process(block, new float[4800], 4800);
            assertTrue(portal.cutoffHz() >= previous && portal.cutoffHz() < previous * 1.4);
            previous = portal.cutoffHz();
        }
        assertEquals(20_000, previous, 1);
    }

    @Test
    void smallCellHasShorterReflectionsThanAGym() {
        List<EarlyReflections.Tap> cell = EarlyReflections.compute(new Vector3f(4, 3, 4),
                new Vector3f(1.5f, 1.5f, 1.5f), new Vector3f(2.5f, 1.5f, 2.5f), 0.95);
        List<EarlyReflections.Tap> gym = EarlyReflections.compute(new Vector3f(30, 10, 45),
                new Vector3f(10, 1.5f, 10), new Vector3f(15, 1.6f, 25), 0.9);
        List<EarlyReflections.Tap> first = cell.stream().filter(t -> t.order() == 1).toList();
        assertEquals(6, first.size());
        for (EarlyReflections.Tap tap : first) {
            assertTrue(tap.delaySeconds() > 0.004 && tap.delaySeconds() < 0.018, tap.toString());
        }
        assertTrue(gym.stream().filter(t -> t.order() == 1).mapToDouble(EarlyReflections.Tap::delaySeconds)
                .max().orElse(0) > 0.04);
        assertTrue(gym.getLast().delaySeconds() > 4 * cell.getLast().delaySeconds());
    }

    @Test
    void eachPlayerHearsTheirOwnSide() {
        Vector3f up = new Vector3f(0, 1, 0);
        Vector3f ahead = new Vector3f(0, 0, -1);
        SplitscreenAudioRouter router = new SplitscreenAudioRouter(List.of(
                new SplitscreenAudioRouter.Listener(new Vector3f(), ahead, up),
                new SplitscreenAudioRouter.Listener(new Vector3f(100, 0, 0), ahead, up)));
        Vector3f event = new Vector3f(3, 0, 0);
        SplitscreenAudioRouter.Mix one = router.split(event).get(0);
        assertTrue(one.right() > 0.6 && one.left() < 0.01);
        assertTrue(router.split(event).get(1).left() < 0.03);
        assertTrue(router.shared(event).right() > 10 * router.shared(event).left());
    }

    @Test
    void divingSwitchesToUnderwaterWithin50Ms() {
        MediumAcoustics medium = new MediumAcoustics(FS);
        medium.setWaterLevel(0);
        assertEquals(MediumAcoustics.Medium.AIR, medium.update(new Vector3f(0, 1, 0)));
        assertEquals(MediumAcoustics.Medium.WATER, medium.update(new Vector3f(0, -1, 0)));
        float[] data = sine(4000, 0.5, FS / 10, FS);
        medium.process(data, data.length);
        assertTrue(amplitude(data, FS / 20, FS / 10, 4000, FS) < 0.01);
        medium.addVolume(new Vector3f(-1, 4, -1), new Vector3f(1, 6, 1), MediumAcoustics.Medium.VACUUM);
        medium.update(new Vector3f(0, 5, 0));
        float[] silent = sine(400, 0.5, FS / 10, FS);
        medium.process(silent, silent.length);
        assertEquals(0f, silent[FS / 10 - 1], 1e-6);
    }

    @Test
    void stemsFollowTheirCurves() {
        StemEnergyMapper mapper = new StemEnergyMapper();
        mapper.define("drums", new double[] {0, 0.5, 1}, new double[] {0, 0.8, 1},
                new double[] {500, 4000, 16000});
        mapper.define("pad", new double[] {0, 0.5, 1}, new double[] {1, 0.8, 0.2},
                new double[] {16000, 16000, 16000});
        Map<String, StemEnergyMapper.StemSetting> mid = mapper.evaluate(0.5);
        assertEquals(0.8, mid.get("drums").gain(), 0.005);
        assertEquals(0.8, mid.get("pad").gain(), 0.005);
        assertEquals(4000, mid.get("drums").cutoffHz(), 25);
    }

    @Test
    void fiveHundredLoopsKeepTheirPhaseOn64Sources() {
        Map<Integer, Long> running = new HashMap<>();
        VirtualVoiceSystem system = new VirtualVoiceSystem(new VirtualVoiceSystem.Backend() {
            @Override
            public void start(int voice, int sound, long offset, float gain) {
                running.put(voice, offset);
                assertTrue(running.size() <= 64);
            }

            @Override
            public void gain(int voice, float gain) {
                assertTrue(running.containsKey(voice));
            }

            @Override
            public void stop(int voice) {
                running.remove(voice);
            }
        }, 64);
        for (int i = 0; i < 500; i++) {
            system.play(1, 1000 + i, i, 1f, new Vector3f(i * 10, 0, 0));
        }
        system.update(new Vector3f(), 500);
        assertEquals(64, system.realVoices());
        system.update(new Vector3f(4000, 0, 0), 777_777);
        system.update(new Vector3f(), 987_654);
        assertEquals(64, running.size());
        assertEquals((987_654L - 3) % 1003, running.get(3));
    }

    @Test
    void openAlBackendStartsAtTheVirtualPhase() {
        long device = SOFTLoopback.alcLoopbackOpenDeviceSOFT((ByteBuffer) null);
        long context = 0;
        FloatBuffer block = MemoryUtil.memAllocFloat(512);
        ShortBuffer ramp = MemoryUtil.memAllocShort(FS);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ALCCapabilities alc = ALC.createCapabilities(device);
            IntBuffer attributes = stack.ints(SOFTLoopback.ALC_FORMAT_CHANNELS_SOFT,
                    SOFTLoopback.ALC_MONO_SOFT, SOFTLoopback.ALC_FORMAT_TYPE_SOFT,
                    SOFTLoopback.ALC_FLOAT_SOFT, ALC10.ALC_FREQUENCY, FS, 0);
            context = ALC10.alcCreateContext(device, attributes);
            ALC10.alcMakeContextCurrent(context);
            AL.createCapabilities(alc);
            for (int i = 0; i < FS; i++) {
                ramp.put(i, (short) (i / 2));
            }
            int buffer = AL10.alGenBuffers();
            AL10.alBufferData(buffer, AL10.AL_FORMAT_MONO16, ramp, FS);
            try (OpenAlVoiceBackend backend = new OpenAlVoiceBackend()) {
                backend.start(0, buffer, 20_000, 1f);
                SOFTLoopback.alcRenderSamplesSOFT(device, block, 512);
                assertEquals(10_100 / 32768.0, block.get(200), 0.005);
            }
            AL10.alDeleteBuffers(buffer);
        } finally {
            ALC10.alcMakeContextCurrent(0);
            if (context != 0) {
                ALC10.alcDestroyContext(context);
            }
            ALC10.alcCloseDevice(device);
            MemoryUtil.memFree(block);
            MemoryUtil.memFree(ramp);
        }
    }

    @Test
    void heavyImpactHasMoreLowEndThanALightOne() {
        float[] cue = new float[FS / 2];
        for (int i = 0; i < cue.length; i++) {
            double t = i / (double) FS;
            cue[i] = (float) (0.3 * Math.exp(-t / 0.1)
                    * (Math.sin(2 * Math.PI * 100 * t) + Math.sin(2 * Math.PI * 1000 * t)));
        }
        float[] light = ImpactSoundMapper.render(cue, FS, 2);
        float[] heavy = ImpactSoundMapper.render(cue, FS, 400);
        double lightTilt = db(amplitude(light, 0, 4800, 112, FS) / amplitude(light, 0, 4800, 1117, FS));
        double heavyTilt = db(amplitude(heavy, 0, 4800, 86, FS) / amplitude(heavy, 0, 4800, 862, FS));
        assertTrue(heavyTilt - lightTilt > 6, lightTilt + " / " + heavyTilt);
    }

    @Test
    void narratorDucksNpcByNineDb() {
        VoicePriorityDucker ducker = new VoicePriorityDucker(FS, 9);
        ducker.start(VoicePriorityDucker.Role.NPC);
        ducker.start(VoicePriorityDucker.Role.NARRATOR);
        float[] npc = new float[FS];
        float[] narrator = new float[FS];
        java.util.Arrays.fill(npc, 1f);
        java.util.Arrays.fill(narrator, 1f);
        ducker.process(VoicePriorityDucker.Role.NPC, npc, FS);
        ducker.process(VoicePriorityDucker.Role.NARRATOR, narrator, FS);
        assertEquals(-9, db(npc[FS - 1]), 0.01);
        assertEquals(1f, narrator[FS - 1]);
        ducker.stop(VoicePriorityDucker.Role.NARRATOR);
        assertEquals(1.0, ducker.targetGain(VoicePriorityDucker.Role.NPC));
    }

    @Test
    void shuffleDrawsEveryVariantBeforeRepeating() {
        List<CueContainer.Variant> variants = List.of("a", "b", "c", "d", "e").stream()
                .map(n -> new CueContainer.Variant(n, 1, n)).toList();
        CueContainer shuffle = new CueContainer(CueContainer.Mode.SHUFFLE_NO_REPEAT, variants, 3);
        String last = "";
        for (int round = 0; round < 40; round++) {
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < 5; i++) {
                String asset = shuffle.next(Map.of()).asset();
                assertTrue(seen.add(asset) && !asset.equals(last));
                last = asset;
            }
        }
        CueContainer step = new CueContainer(CueContainer.Mode.STEP_SEQUENCE, variants, 1);
        step.next(Map.of());
        assertEquals("b", step.next(Map.of()).asset());
        CueContainer bySurface = new CueContainer(CueContainer.Mode.SWITCH_BY_VARIABLE, variants, 1);
        bySurface.setSwitchVariable("surface");
        bySurface.setRanges(0.9f, 1.1f, 0.5f, 0.5f);
        CueContainer.Pick pick = bySurface.next(Map.of("surface", "d"));
        assertEquals("d", pick.asset());
        assertTrue(pick.pitch() >= 0.9f && pick.pitch() <= 1.1f);
        assertEquals(0.5f, pick.gain());
    }
}
