package de.swfdtf.ui;

import de.swfdtf.core.AdaptiveTriggerProfile;
import de.swfdtf.core.BlenderViewportPreset;
import de.swfdtf.core.CborControlFrame;
import de.swfdtf.core.ControllerConnectToast;
import de.swfdtf.core.ControllerHeadsetChangedEvent;
import de.swfdtf.core.DwellClickController;
import de.swfdtf.core.EngineEventBus;
import de.swfdtf.core.HeadsetWatcher;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.InputProfile;
import de.swfdtf.core.InputProfileSlots;
import de.swfdtf.core.MicMuteToggle;
import de.swfdtf.core.TrackpadTileGrid;
import de.swfdtf.core.TriggerBatterySaver;
import de.swfdtf.core.VerticalSlashDetector;
import de.swfdtf.math.Rect2f;
import de.swfdtf.platform.DualSenseReportCodec;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch08MenusAndDevicesTest {

    private static RadialMenuWidget wheel(List<String> cast) {
        List<RadialMenuWidget.Item> spells = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            String name = "spell" + i;
            spells.add(new RadialMenuWidget.Item(name, () -> cast.add(name), List.of()));
        }
        return new RadialMenuWidget(List.of(
                new RadialMenuWidget.Item("Attacke", () -> cast.add("attack"), List.of()),
                new RadialMenuWidget.Item("Item", () -> cast.add("item"), List.of()),
                new RadialMenuWidget.Item("Magie", null, spells),
                new RadialMenuWidget.Item("Flucht", () -> cast.add("flee"), List.of())));
    }

    @Test
    void magicSectorOpensSubWheelAndReleasingLbConfirms() {
        List<String> cast = new ArrayList<>();
        RadialMenuWidget menu = wheel(cast);
        menu.setHoldButton(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER);
        InputManager input = new InputManager();
        boolean[] buttons = new boolean[GLFW.GLFW_GAMEPAD_BUTTON_LAST + 1];
        float[] axes = new float[GLFW.GLFW_GAMEPAD_AXIS_LAST + 1];
        buttons[GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER] = true;
        axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y] = 1.0f;
        menu.open();
        input.beginFrame();
        input.updateGamepadState(0, true, buttons, axes);
        menu.pollGamepad(input);
        input.endFrame();
        assertEquals(2, menu.getSelectedIndex());
        for (int i = 0; i < 20; i++) {
            menu.update(1.0 / 60);
        }
        assertTrue(menu.getDepth() > 0, "Unterrad offen");
        assertEquals(6, menu.getCurrentItems().size());
        axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y] = -1.0f;
        input.beginFrame();
        input.updateGamepadState(0, true, buttons, axes);
        menu.pollGamepad(input);
        input.endFrame();
        buttons[GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER] = false;
        input.beginFrame();
        input.updateGamepadState(0, true, buttons, axes);
        menu.pollGamepad(input);
        input.endFrame();
        assertEquals(List.of("spell1"), cast);
        assertFalse(menu.isOpen());
    }

    @Test
    void dragPastSeventyPixelsSelectsOnFingerUp() {
        List<String> cast = new ArrayList<>();
        RadialMenuWidget menu = wheel(cast);
        menu.open();
        menu.dragRelease(40, 0);
        assertTrue(cast.isEmpty());
        menu.dragRelease(80, 0);
        assertEquals(List.of("item"), cast);
    }

    @Test
    void gazeAtBottomEdgeScrollsAt180PixelsPerSecond() {
        VirtualScrollView view = new VirtualScrollView(new VirtualScrollView.RowAdapter() {
            @Override
            public int rowCount() {
                return 100;
            }

            @Override
            public float rowHeight(int row) {
                return 40;
            }

            @Override
            public UiNode createRowWidget() {
                return new InputHistoryOverlay();
            }

            @Override
            public void bindRow(UiNode widget, int row) {
            }
        });
        view.layout(new Rect2f(0, 0, 400, 500));
        GazeEdgeScroller scroller = new GazeEdgeScroller(view);
        scroller.update(200, 250, 1.0);
        assertEquals(0.0, view.getScrollY(), 1e-6);
        scroller.update(200, 480, 0.5);
        assertEquals(90.0, view.getScrollY(), 1e-6);
        scroller.update(200, 10, 0.25);
        assertEquals(45.0, view.getScrollY(), 1e-6);
    }

    @Test
    void dwellStandsStillOverBackgroundAndFillsOverButtons() {
        DwellClickController dwell = new DwellClickController();
        dwell.setTargetTest((x, y) -> x < 100);
        for (int i = 0; i < 200; i++) {
            assertTrue(dwell.update(500, 100, 1.0 / 60).isEmpty());
        }
        assertEquals(0.0, dwell.dwellProgress(), 1e-9);
        int clicks = 0;
        for (int i = 0; i < 70; i++) {
            clicks += dwell.update(50, 100, 1.0 / 60).isPresent() ? 1 : 0;
        }
        assertEquals(1, clicks);
        dwell.reset();
        dwell.setSceneAdvanceDwell(true);
        dwell.update(500, 100, 0.1);
        dwell.update(500, 100, 0.4);
        assertTrue(dwell.dwellProgress() > 0.0);
    }

    @Test
    void heldDownIsOneEntryOfTwentyTicks() {
        InputHistoryOverlay history = new InputHistoryOverlay();
        for (int i = 0; i < 20; i++) {
            history.tick("↓");
        }
        assertEquals(List.of("[↓ 20]"), history.lines());
        for (int i = 0; i < 500; i++) {
            history.tick(i % 2 == 0 ? "A" : "B");
        }
        assertEquals(InputHistoryOverlay.MAX_ENTRIES, history.lines().size());
        assertEquals("[B 1]", history.lines().get(0));
    }

    @Test
    void blenderPresetUsesMiddleButton() {
        int middle = GLFW.GLFW_MOUSE_BUTTON_MIDDLE;
        assertEquals(BlenderViewportPreset.Action.ORBIT, BlenderViewportPreset.resolve(middle, 0));
        assertEquals(BlenderViewportPreset.Action.PAN,
                BlenderViewportPreset.resolve(middle, GLFW.GLFW_MOD_SHIFT));
        assertEquals(BlenderViewportPreset.Action.NONE, BlenderViewportPreset.resolve(0, 0));
    }

    @Test
    void verticalSlashIsRecognisedWithinSixtyMillis() {
        VerticalSlashDetector detector = new VerticalSlashDetector();
        int hitAt = -1;
        int hits = 0;
        for (int ms = 4; ms <= 200; ms += 4) {
            if (detector.sample(-600, 0.004).isPresent()) {
                hits++;
                hitAt = ms;
            }
        }
        assertEquals(1, hits);
        assertTrue(hitAt < 60, "Latenz " + hitAt);
    }

    @Test
    void trackpadAndCborFramesAreDecoded() {
        assertEquals(4, new TrackpadTileGrid(4, 2).tileAt(0.8f, 0.2f));
        byte[] frame = {(byte) 0xA2, 0x63, 'b', 't', 'n', 0x03, 0x63, 'p', 'o', 't', 0x19, 0x02, 0x00};
        CborControlFrame parsed = CborControlFrame.parse(frame);
        assertEquals(3, parsed.button().orElseThrow());
        assertEquals(0.5f, parsed.potentiometer());
    }

    @Test
    void connectToastShowsTwoAndAHalfSeconds() {
        ControllerConnectToast toast = new ControllerConnectToast();
        toast.connected(2, "DualSense", "Action");
        toast.update(2.4);
        assertEquals("P2 DualSense • Profil: Action", toast.text());
        toast.update(0.2);
        assertEquals("", toast.text());
    }

    @Test
    void lowBatteryTurnsTriggersOff() {
        AdaptiveTriggerProfile.Controller controller = new AdaptiveTriggerProfile.Controller();
        controller.apply(AdaptiveTriggerProfile.Trigger.R2, AdaptiveTriggerProfile.feedback(2, 4));
        TriggerBatterySaver saver = new TriggerBatterySaver(controller);
        assertFalse(saver.update(50));
        assertTrue(saver.update(15));
        assertFalse(controller.apply(AdaptiveTriggerProfile.Trigger.R2, AdaptiveTriggerProfile.off()));
    }

    @Test
    void headsetChangeIsPublishedOnce() {
        EngineEventBus bus = new EngineEventBus();
        List<Boolean> events = new ArrayList<>();
        bus.subscribe(ControllerHeadsetChangedEvent.class, e -> events.add(e.plugged()));
        HeadsetWatcher watcher = new HeadsetWatcher(bus);
        watcher.update(false);
        watcher.update(true);
        watcher.update(true);
        watcher.update(false);
        assertEquals(List.of(true, false), events);
    }

    @Test
    void micButtonTogglesAndSetsTheMuteLedBit() {
        MicMuteToggle mute = new MicMuteToggle();
        assertTrue(mute.update(true));
        mute.update(true);
        assertTrue(mute.micMuted());
        byte[] report = DualSenseReportCodec.encodeUsb(
                DualSenseReportCodec.Output.none().withMicMuted(mute.micMuted()));
        assertEquals(0x01, report[9] & 0x01);
        assertEquals(0x01, report[2] & 0x01);
    }

    @Test
    void slotThreeAppliesItsProfileImmediately() {
        List<InputProfile> applied = new ArrayList<>();
        InputProfileSlots slots = new InputProfileSlots(applied::add);
        InputProfile profile = new InputProfile(InputProfile.VERSION, Map.of("jump", 32), 0.2f, 0.5f,
                "linear", "default", Map.of());
        slots.store(3, profile);
        assertFalse(slots.select(2));
        assertTrue(slots.select(3));
        assertEquals(List.of(profile), applied);
    }
}
