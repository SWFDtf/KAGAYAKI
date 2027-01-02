package de.swfdtf.ui;

import de.swfdtf.core.ClipRecorder;
import de.swfdtf.core.EngineEventBus;
import de.swfdtf.core.HapticClip;
import de.swfdtf.core.HybridAimRouter;
import de.swfdtf.core.InputActionSet;
import de.swfdtf.core.InputActionStack;
import de.swfdtf.core.InputFrameSnapshot;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.InputReplayStream;
import de.swfdtf.core.InputStreamCompressor;
import de.swfdtf.core.InputUsageStats;
import de.swfdtf.core.OneStickComboNav;
import de.swfdtf.core.ReplayScrubber;
import de.swfdtf.core.StudioAssetDropHandler;
import de.swfdtf.core.VoiceActionTrigger;
import de.swfdtf.core.W3cGamepadBridge;
import de.swfdtf.math.Rect2f;
import org.joml.Vector2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch08DataAndLayoutTest {

    private static VirtualTouchOverlay overlay(int width, int height) {
        VirtualTouchOverlay overlay = new VirtualTouchOverlay();
        for (String id : List.of("a", "b", "x", "y")) {
            overlay.addActionButton(id, id);
        }
        overlay.setBounds(new Rect2f(0, 0, width, height));
        return overlay;
    }

    @Test
    void layoutRoundTripsAcrossResolutions() {
        VirtualTouchOverlay first = overlay(1920, 1080);
        first.setFixedOrigin(192, 864);
        first.setButtonAnchor(1728, 810);
        VirtualTouchOverlay.Layout layout = first.exportLayout();
        VirtualTouchOverlay same = overlay(1920, 1080);
        same.importLayout(layout);
        assertEquals(first.buttonCenter("a"), same.buttonCenter("a"));
        VirtualTouchOverlay wide = overlay(2400, 1080);
        wide.importLayout(layout);
        assertEquals(layout, wide.exportLayout());
    }

    @Test
    void safeInsetsMoveStickAndButtonsInwardSymmetrically() {
        VirtualTouchOverlay overlay = overlay(1920, 1080);
        VirtualTouchOverlay.Layout before = overlay.exportLayout();
        overlay.applySafeInsets(48, 20);
        VirtualTouchOverlay.Layout after = overlay.exportLayout();
        assertEquals(48 / 1920f, after.stickX() - before.stickX(), 1e-5f);
        assertEquals(48 / 1920f, before.buttonX() - after.buttonX(), 1e-5f);
        overlay.applySafeInsets(0, 0);
        assertEquals(before.stickX(), overlay.exportLayout().stickX(), 1e-5f);
    }

    @Test
    void vhapEnvelopeIsInterpolatedOver350Millis() {
        HapticClip clip = HapticClip.parse(
                "{\"keys\":[{\"ms\":0,\"low\":1,\"high\":0},{\"ms\":100,\"low\":0.5,\"high\":1},"
                        + "{\"ms\":350,\"low\":0,\"high\":0}]}");
        assertEquals(350, clip.durationMillis());
        assertArrayEquals(new float[] {0.75f, 0.5f}, clip.sample(50), 1e-5f);
        assertArrayEquals(new float[] {0.25f, 0.5f}, clip.sample(225), 1e-5f);
        assertArrayEquals(new float[2], clip.sample(351));
        assertThrows(IllegalArgumentException.class, () -> HapticClip.parse("{\"keys\":[]}"));
        assertThrows(IllegalArgumentException.class, () -> HapticClip.parse("{"));
    }

    @Test
    void w3cFrameProducesTheSameActionStateAsGlfw() {
        InputActionStack stack = new InputActionStack();
        stack.pushSet(InputActionSet.builder("game")
                .bind("jump", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_A)).build());
        InputManager web = new InputManager();
        InputManager desktop = new InputManager();
        boolean[] w3c = new boolean[17];
        w3c[0] = true;
        boolean[] glfw = new boolean[GLFW.GLFW_GAMEPAD_BUTTON_LAST + 1];
        glfw[GLFW.GLFW_GAMEPAD_BUTTON_A] = true;
        web.beginFrame();
        W3cGamepadBridge.apply(web, 0, w3c, new float[17], new float[4]);
        desktop.beginFrame();
        desktop.updateGamepadState(0, true, glfw, new float[] {0, 0, 0, 0, -1, -1});
        assertEquals(desktop.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_A),
                web.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_A));
        assertTrue(web.isGamepadConnected());
        assertTrue(web.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_A));
        assertEquals(-1.0f, web.getRawGamepadAxis(0, GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER));
    }

    @Test
    void tenMinutesOfVisualNovelInputStayBelow25KilobytesLossless() {
        Random random = new Random(4);
        List<InputFrameSnapshot> frames = new ArrayList<>();
        long mask = 0;
        short[] axes = new short[6];
        for (int tick = 0; tick < 36_000; tick++) {
            if (tick % 90 == 0) {
                mask = random.nextBoolean() ? 1 : 0;
                axes[0] = (short) random.nextInt(3);
            }
            frames.add(InputFrameSnapshot.of(tick, mask, axes));
        }
        byte[] packed = InputStreamCompressor.compress(frames);
        assertTrue(packed.length < 25_000, "Bytes " + packed.length);
        List<InputFrameSnapshot> back = InputStreamCompressor.decompress(packed);
        assertEquals(frames.size(), back.size());
        for (int i = 0; i < frames.size(); i++) {
            assertEquals(frames.get(i).crc32(), back.get(i).crc32());
        }
    }

    @Test
    void dropPassesPathAndPreviewPosition() {
        List<String> drops = new ArrayList<>();
        new StudioAssetDropHandler((path, at) -> drops.add(path + " " + at.x + "," + at.y))
                .drop(List.of("art/hero.png"), 40, 50);
        assertEquals(List.of(Path.of("art/hero.png") + " 40.0,50.0"), drops);
    }

    @Test
    void confidentVoiceTokenChoosesOptionTwo() {
        List<Integer> chosen = new ArrayList<>();
        VoiceActionTrigger voice = new VoiceActionTrigger(chosen::add);
        assertTrue(voice.recognized("choice_2", 0.79).isEmpty());
        assertTrue(voice.recognized("choice_x", 0.99).isEmpty());
        assertEquals(2, voice.recognized("choice_2", 0.80).orElseThrow());
        assertEquals(List.of(2), chosen);
    }

    @Test
    void focusChangeIsAStructuredEvent() {
        EngineEventBus bus = new EngineEventBus();
        List<AccessibilityFocusEvent> events = new ArrayList<>();
        bus.subscribe(AccessibilityFocusEvent.class, events::add);
        bus.publish(new AccessibilityFocusEvent("choice_3", AccessibilityRole.BUTTON));
        assertEquals("choice_3", events.get(0).id());
        assertEquals(AccessibilityRole.BUTTON, events.get(0).role());
    }

    @Test
    void scrubbingToTick420RestoresHeldInputs() {
        InputReplayStream stream = new InputReplayStream(1);
        stream.recordInput(10, 1, 1);
        stream.recordInput(400, 2, -32000);
        stream.recordInput(415, 1, 0);
        stream.recordInput(430, 2, 0);
        ReplayScrubber scrubber = new ReplayScrubber(stream);
        assertEquals(Map.of(2, -32000), scrubber.stateAt(420));
        assertEquals(Map.of(1, 1), scrubber.stateAt(20));
    }

    @Test
    void usageStatisticsCountExactlyAndListTopFive() {
        InputUsageStats stats = new InputUsageStats();
        String[] actions = {"a", "b", "c", "d", "e", "f"};
        for (int i = 0; i < actions.length; i++) {
            for (int n = 0; n <= i; n++) {
                stats.activated(actions[i]);
            }
        }
        assertEquals(List.of("f 6", "e 5", "d 4", "c 3", "b 2"), stats.topLines());
        assertTrue(stats.toCsv().contains("a,1\n"));
    }

    @Test
    void standingBeforeAnNpcOffersA() {
        OneStickComboNav nav = new OneStickComboNav();
        assertEquals("", nav.update(0.8f, true, 1.0));
        assertEquals("", nav.update(0.0f, true, 0.2));
        assertEquals("A", nav.update(0.0f, true, 0.3));
        assertEquals("", nav.update(0.0f, false, 0.3));
    }

    @Test
    void shareChordSavesImageAndLast300Frames(@TempDir Path dir) throws IOException {
        ClipRecorder clips = new ClipRecorder();
        for (int tick = 0; tick < 400; tick++) {
            clips.record(InputFrameSnapshot.of(tick, tick, new short[0]));
        }
        Path image = clips.save(dir, "clip-1", new byte[] {1, 2});
        assertEquals(dir.resolve("clips").resolve("clip-1.png"), image);
        List<InputFrameSnapshot> frames = InputStreamCompressor.decompress(
                Files.readAllBytes(image.resolveSibling("clip-1.vinput")));
        assertEquals(ClipRecorder.FRAMES, frames.size());
        assertEquals(100, frames.get(0).tick());
        assertThrows(IllegalArgumentException.class, () -> clips.save(dir, "../x", new byte[0]));
    }

    @Test
    void touchMovesAndStylusAimsIndependently() {
        HybridAimRouter router = new HybridAimRouter();
        router.down(0, HybridAimRouter.Tool.TOUCH, 100, 100);
        router.down(1, HybridAimRouter.Tool.STYLUS, 900, 500);
        router.move(0, 210, 100);
        router.move(1, 930, 490);
        assertEquals(1.0f, router.movement().x, 1e-5f);
        assertEquals(0.0f, router.movement().y, 1e-5f);
        assertEquals(new Vector2f(30, -10), router.consumeAimDelta());
        router.up(0);
        router.move(1, 940, 490);
        assertEquals(new Vector2f(), router.movement());
        assertEquals(new Vector2f(10, 0), router.consumeAimDelta());
    }

    @Test
    void highContrastScanSwitchesFrameAndSpeaksTheLabel() {
        List<String> spoken = new ArrayList<>();
        ScanHighlightStyle style = new ScanHighlightStyle(spoken::add);
        style.focus("Start");
        style.highContrast("Laden");
        assertEquals(6.0f, style.borderWidth());
        assertEquals("#FFD600", style.color());
        assertEquals(List.of("Laden"), spoken);
    }

    @Test
    void rolloverNeedsAllFourKeysAtOnce() {
        InputManager input = new InputManager();
        KeyRolloverTestWidget widget = new KeyRolloverTestWidget();
        input.beginFrame();
        for (int key : new int[] {GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_SPACE}) {
            input.onKey(key, 0, GLFW.GLFW_PRESS, 0);
        }
        widget.observe(input);
        assertFalse(widget.warning().isEmpty());
        input.onKey(GLFW.GLFW_KEY_LEFT_SHIFT, 0, GLFW.GLFW_PRESS, 0);
        widget.observe(input);
        for (int i = 0; i < 4; i++) {
            assertTrue(widget.isGreen(i));
        }
        assertEquals("", widget.warning());
    }
}
