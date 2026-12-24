package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.core.TouchGestureRecognizer;
import de.swfdtf.core.TouchGestureRecognizer.PointerPhase;
import de.swfdtf.core.TouchGestureRecognizer.TouchPoint;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch05A5InputTest {

    private static final class Log implements UiGestureRecognizer.Listener {
        private float scrollY;
        private final List<TouchGestureRecognizer.GestureEvent> events = new ArrayList<>();
        private final List<UiGestureRecognizer.Edge> swipes = new ArrayList<>();
        private float wheel = 1;

        @Override
        public void onScroll(float dx, float dy) {
            scrollY += dy;
        }

        @Override
        public void onGesture(TouchGestureRecognizer.GestureEvent event) {
            events.add(event);
        }

        @Override
        public void onEdgeSwipe(UiGestureRecognizer.Edge edge) {
            swipes.add(edge);
        }

        @Override
        public void onWheelZoom(float factor, float x, float y) {
            wheel = factor;
        }
    }

    private static TouchPoint point(long id, PointerPhase phase, float x, float y, long millis) {
        return new TouchPoint(id, phase, x, y, millis * 1_000_000L);
    }

    private static UiGestureRecognizer.Verdict twoFingers(Log log, double degrees, boolean swapped) {
        UiGestureRecognizer arena = new UiGestureRecognizer(new Rect2f(0, 0, 1000, 1000), log);
        long first = swapped ? 2 : 1;
        long second = swapped ? 1 : 2;
        arena.process(point(first, PointerPhase.DOWN, 300, 500, 0));
        arena.process(point(second, PointerPhase.DOWN, 700, 500, 1));
        double rad = Math.toRadians(degrees);
        for (int i = 1; i <= 8; i++) {
            float d = i * 8;
            arena.process(point(first, PointerPhase.MOVE, 300, 500 - d, i * 16));
            arena.process(point(second, PointerPhase.MOVE, 700 + (float) Math.sin(rad) * d,
                    500 - (float) Math.cos(rad) * d, i * 16 + 1));
        }
        return arena.verdict();
    }

    @Test
    void arenaDecidesZoomOrScrollByThresholdAngleIndependentOfPointerOrder() {
        for (boolean swapped : new boolean[] {false, true}) {
            Log below = new Log();
            assertEquals(UiGestureRecognizer.Verdict.SCROLL, twoFingers(below, 25, swapped));
            assertTrue(below.scrollY < -30);
            assertTrue(below.events.isEmpty(), "Scrollen löst keinen Zoom aus");
            Log above = new Log();
            assertEquals(UiGestureRecognizer.Verdict.ZOOM, twoFingers(above, 40, swapped));
            assertEquals(0.0f, above.scrollY);
        }
        Log pinch = new Log();
        assertEquals(UiGestureRecognizer.Verdict.ZOOM, twoFingers(pinch, 180, false));
        assertTrue(pinch.events.stream().anyMatch(e -> e instanceof TouchGestureRecognizer.PinchEvent));
        assertTrue(pinch.events.stream().anyMatch(e -> e instanceof TouchGestureRecognizer.RotationEvent));
    }

    @Test
    void edgeSwipeLongPressAndMouseWheelAreRecognised() {
        Log log = new Log();
        UiGestureRecognizer arena = new UiGestureRecognizer(new Rect2f(0, 0, 1000, 1000), log);
        arena.process(point(1, PointerPhase.DOWN, 5, 500, 0));
        arena.process(point(1, PointerPhase.MOVE, 40, 505, 16));
        arena.process(point(1, PointerPhase.UP, 160, 505, 32));
        assertEquals(List.of(UiGestureRecognizer.Edge.LEFT), log.swipes);
        arena.process(point(1, PointerPhase.DOWN, 5, 500, 100));
        arena.process(point(1, PointerPhase.MOVE, 8, 560, 116));
        assertEquals(UiGestureRecognizer.Verdict.SCROLL, arena.verdict(), "senkrecht am Rand scrollt");
        arena.process(point(1, PointerPhase.UP, 8, 560, 132));
        arena.process(point(3, PointerPhase.DOWN, 500, 500, 1000));
        arena.poll(1_600_000_000L);
        assertTrue(log.events.stream().anyMatch(e -> e instanceof TouchGestureRecognizer.LongPressDragEvent));
        arena.mouseWheel(10, 10, 1, true);
        assertTrue(log.wheel > 1);
    }

    private static int presses;

    private static void wheel(OnScreenVirtualKeyboard keys, char ch) {
        boolean upper = Character.isUpperCase(ch);
        char base = Character.toLowerCase(ch);
        int back = keys.page();
        if (upper) {
            keys.pressShift();
            presses++;
        }
        for (int i = 0; keys.wheelCharacters().indexOf(base) < 0; i++) {
            assertTrue(i < keys.pageCount(), "Zeichen fehlt: " + base);
            int distance = (i / 2) + 1;
            while (keys.page() != back) {
                keys.previousPage();
            }
            for (int s = 0; s < distance; s++) {
                if (i % 2 == 0) {
                    keys.nextPage();
                } else {
                    keys.previousPage();
                }
            }
        }
        presses += Math.min(Math.floorMod(keys.page() - back, keys.pageCount()),
                Math.floorMod(back - keys.page(), keys.pageCount()));
        int at = keys.wheelCharacters().indexOf(base);
        double angle = (at / 4) * Math.PI / 4;
        keys.stick((float) Math.sin(angle), (float) -Math.cos(angle));
        presses++;
        assertTrue(keys.face(at % 4));
        presses++;
    }

    @Test
    void namingSaveSlotNeedsFewerThanFivePressesPerCharacter(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Hallo.\"\n    return\n");
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        api.setProjectDescriptor(new ProjectDescriptor(
                "Test", "1.0", "Studio", "2D", 1280, 720, "start", "deutsch", "ADV", "Kagayaki", ""));
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir), api);
        session.start("start");
        SaveLoadScreen screen = new SaveLoadScreen(session, new ScreenManager());
        screen.setMode(SaveLoadScreen.Mode.SAVE);
        TextInput input = screen.getCustomNameInput();
        input.setText("");
        OnScreenVirtualKeyboard keys = new OnScreenVirtualKeyboard(input,
                OnScreenVirtualKeyboard.layoutFor("de-DE"));
        keys.setInputMode(OnScreenVirtualKeyboard.InputMode.DAISYWHEEL);
        String name = "Über den Fluß 27!";
        int worst = 0;
        for (char ch : name.toCharArray()) {
            presses = 0;
            wheel(keys, ch);
            worst = Math.max(worst, presses);
        }
        assertEquals(name, input.getText());
        assertTrue(worst < 5, "Tastendrücke je Zeichen: " + worst);
        screen.handleSlotAction("slot_1");
        assertEquals(name, session.getSaveManager().loadSlot("slot_1").metadata().customName());
    }

    @Test
    void kanaTouchShiftLockAndRepeatingDelete() {
        TextInput input = new TextInput("", null);
        OnScreenVirtualKeyboard kana = new OnScreenVirtualKeyboard(input, OnScreenVirtualKeyboard.layoutFor("ja"));
        int worst = 0;
        for (char ch : "ひみつぽー".toCharArray()) {
            presses = 0;
            wheel(kana, ch);
            worst = Math.max(worst, presses);
        }
        assertEquals("ひみつぽー", input.getText());
        assertTrue(worst < 5, "Kana: " + worst);
        input.setText("");
        OnScreenVirtualKeyboard touch = new OnScreenVirtualKeyboard(input, OnScreenVirtualKeyboard.Layout.QWERTY);
        touch.layout(new Rect2f(0, 0, 576, 240));
        touch.pressShift();
        touch.pressShift();
        for (char ch : "ab".toCharArray()) {
            Rect2f key = touch.keyBounds(ch);
            touch.dispatchMouseDown(key.centerX(), key.centerY(), 0);
            touch.dispatchMouseUp(key.centerX(), key.centerY(), 0);
        }
        assertEquals("AB", input.getText());
        input.setText("eins zwei drei vier");
        touch.pressDelete();
        assertEquals("eins zwei drei vie", input.getText());
        for (int i = 0; i < 100; i++) {
            touch.update(1.0 / 60.0);
        }
        touch.releaseDelete();
        assertTrue(input.getText().length() < 9, input.getText());
    }
}
