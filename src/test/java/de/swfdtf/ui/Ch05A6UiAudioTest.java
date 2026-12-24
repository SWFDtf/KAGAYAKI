package de.swfdtf.ui;

import de.swfdtf.audio.AudioChannel;
import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.audio.AudioEngine;
import de.swfdtf.tools.OpenAlLoopbackMixdown;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.SOFTLoopback;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** {@code #1938} und {@code #1946}. */
class Ch05A6UiAudioTest {

    private static final int RATE = 48000;
    private static final int FRAMES = 1024;

    private record Played(String cue, float volume, float pan, float pitch, float duck) {
    }

    private final List<Played> played = new ArrayList<>();
    private final UiAudioThemeSheet theme = new UiAudioThemeSheet();
    private final SpatialUiAudioCueEngine engine = new SpatialUiAudioCueEngine(theme,
            (cue, volume, pan, pitch, duck, seconds) -> played.add(new Played(cue, volume, pan, pitch, duck)),
            1920.0f, 1080.0f);

    private static ScreenManager managerWith(TextButton left, TextButton right) {
        Fixed root = new Fixed();
        root.addChildAt(left, 0.0f, 500.0f, 192.0f, 60.0f);
        root.addChildAt(right, 1728.0f, 500.0f, 192.0f, 60.0f);
        Screen screen = new Screen("s", 10, false);
        screen.setRoot(root);
        ScreenManager manager = new ScreenManager();
        manager.setLogicalSize(1920.0f, 1080.0f);
        manager.showScreen(screen);
        return manager;
    }

    @Test
    void outerButtonsPlayWithPanOfSixtyFivePercentThroughTheScreenManager() {
        ScreenManager manager = managerWith(new TextButton("L", null), new TextButton("R", null));
        manager.setUiAudio(engine);
        manager.dispatchMouseDown(96.0f, 530.0f, 0);
        manager.dispatchMouseDown(1824.0f, 530.0f, 0);
        assertEquals(-0.65f, played.get(0).pan(), 1e-6f);
        assertEquals(0.65f, played.get(1).pan(), 1e-6f);
        assertEquals(0.0f, engine.panFor(960.0f), 1e-6f);
        assertTrue(engine.pitchFor(0.0f) > engine.pitchFor(1080.0f));
    }

    @Test
    void openAlOutputOfTheUiChannelMatchesSourcesAtPlusMinusSixtyFivePercent() {
        AudioDecoder.DecodedAudio tone = AudioDecoder.synthesizeTone(880.0, 0.04, RATE, 0.35f);
        assumeTrue(OpenAlLoopbackMixdown.isSupported(RATE), "kein OpenAL-Loopback");
        for (float pan : new float[] {-SpatialUiAudioCueEngine.MAX_PAN, SpatialUiAudioCueEngine.MAX_PAN}) {
            float[] actual = renderChannel(tone, pan);
            float[] expected = OpenAlLoopbackMixdown.render(
                    List.of(new OpenAlLoopbackMixdown.Voice(tone, 1.0f, pan)), RATE, FRAMES);
            double left = 0.0;
            double right = 0.0;
            for (int i = 0; i < FRAMES; i++) {
                left += actual[2 * i] * actual[2 * i];
                right += actual[2 * i + 1] * actual[2 * i + 1];
            }
            assertTrue(pan < 0 ? left > right * 2 : right > left * 2, pan + ": " + left + "/" + right);
            for (int i = 0; i < expected.length; i++) {
                assertEquals(expected[i], actual[i], 1e-4f, "Sample " + i + " bei pan " + pan);
            }
        }
    }

    @Test
    void uiTicksStayOutOfRollbackSnapshots(@TempDir Path project) {
        try (AudioEngine audio = new AudioEngine(project, true)) {
            audio.init();
            audio.playUiCue("tone:880", 0.5f, 0.0f, 1.0f, 1.0f, 0.0);
            assertEquals("tone:880", audio.getChannel("ui").getAssetPath());
            assertFalse(audio.snapshotAllChannels().containsKey("ui"));
        }
    }

    private static float[] renderChannel(AudioDecoder.DecodedAudio tone, float pan) {
        long device = SOFTLoopback.alcLoopbackOpenDeviceSOFT((ByteBuffer) null);
        ALCCapabilities caps = ALC.createCapabilities(device);
        long context;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer attrs = stack.ints(SOFTLoopback.ALC_FORMAT_CHANNELS_SOFT, SOFTLoopback.ALC_STEREO_SOFT,
                    SOFTLoopback.ALC_FORMAT_TYPE_SOFT, SOFTLoopback.ALC_FLOAT_SOFT, ALC10.ALC_FREQUENCY, RATE,
                    org.lwjgl.openal.SOFTHRTF.ALC_HRTF_SOFT, ALC10.ALC_FALSE,
                    org.lwjgl.openal.SOFTOutputLimiter.ALC_OUTPUT_LIMITER_SOFT, ALC10.ALC_FALSE, 0);
            context = ALC10.alcCreateContext(device, attrs);
        }
        ALC10.alcMakeContextCurrent(context);
        AL.createCapabilities(caps);
        AudioChannel channel = new AudioChannel("ui", true);
        FloatBuffer block = MemoryUtil.memAllocFloat(FRAMES * 2);
        try {
            channel.playPanned("tick", tone, 1.0f, pan, 1.0f);
            SOFTLoopback.alcRenderSamplesSOFT(device, block, FRAMES);
            float[] out = new float[FRAMES * 2];
            block.get(out);
            return out;
        } finally {
            MemoryUtil.memFree(block);
            channel.dispose();
            ALC10.alcMakeContextCurrent(MemoryUtil.NULL);
            ALC10.alcDestroyContext(context);
            ALC10.alcCloseDevice(device);
        }
    }

    @Test
    void overridingARoleTokenTakesEffectForAllWidgetsOfThatRole() {
        TextButton left = new TextButton("L", null);
        TextButton right = new TextButton("R", null);
        ScreenManager manager = managerWith(left, right);
        manager.setUiAudio(engine);
        manager.dispatchMouseDown(96.0f, 530.0f, 0);
        assertEquals("tone:880", played.get(0).cue());
        theme.override(UiAudioThemeSheet.BUTTON_PRIMARY,
                new UiAudioThemeSheet.Token("tone:200", 0.5f, 0.0f, 0.4f, 0.1));
        played.clear();
        manager.dispatchMouseDown(96.0f, 530.0f, 0);
        manager.dispatchMouseDown(1824.0f, 530.0f, 0);
        assertEquals(List.of("tone:200", "tone:200"), played.stream().map(Played::cue).toList());
        assertEquals(0.4f, played.get(1).duck(), 1e-6f);
    }
}
