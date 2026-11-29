package de.swfdtf.platform;

import de.swfdtf.platform.PointerFrameStream.Phase;
import de.swfdtf.platform.PointerFrameStream.PointerEvent;
import de.swfdtf.platform.PointerFrameStream.PointerKind;
import de.swfdtf.platform.PointerFrameStream.RawPointer;
import de.swfdtf.platform.PointerFrameStream.Units;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für die vereinheitlichte Pointer-/Touch-Pipeline ({@code #2425}). */
class PointerFrameStreamTest {

    private static final float[] SCALES = {1.0f, 1.25f, 1.5f, 2.0f, 2.625f, 3.0f};
    private static final float WINDOW_W = 1600.0f;
    private static final float WINDOW_H = 1000.0f;

    /** Ein Rohereignis in Fensterpunkten plus erwartete Phase. */
    private record Step(int finger, Phase phase, float x, float y) {
    }

    /** Fünf Finger, gestaffelt, Lift in anderer Reihenfolge, anschließend Wiederverwendung nativer IDs. */
    private static List<List<Step>> fiveFingerScript() {
        List<List<Step>> frames = new ArrayList<>();
        for (int f = 0; f < 5; f++) {
            frames.add(List.of(new Step(f, Phase.DOWN, 100 + f * 250, 120 + f * 150)));
        }
        for (int t = 1; t <= 30; t++) {
            List<Step> frame = new ArrayList<>();
            for (int f = 0; f < 5; f++) {
                frame.add(new Step(f, Phase.MOVE, 100 + f * 250 + t * 7.3f, 120 + f * 150 + t * 4.1f));
            }
            frames.add(frame);
        }
        int[] liftOrder = {3, 0, 4, 1, 2};
        for (int f : liftOrder) {
            frames.add(List.of(new Step(f, Phase.UP, 100 + f * 250 + 219, 120 + f * 150 + 123)));
            if (f == 0 || f == 4) {
                frames.add(List.of(new Step(f, Phase.DOWN, 50, 60)));
                frames.add(List.of(new Step(f, Phase.MOVE, 55, 70)));
            }
        }
        frames.add(List.of(new Step(0, Phase.UP, 60, 80), new Step(4, Phase.UP, 1500, 990)));
        return frames;
    }

    private static List<PointerEvent> run(Units units, float scale, List<List<Step>> script) {
        PointerFrameStream stream = new PointerFrameStream(units,
                new PointerFrameStream.Letterbox(1920, 1080, WINDOW_W, WINDOW_H, scale));
        List<PointerEvent> all = new ArrayList<>();
        long ts = 0;
        Set<Long> activeIds = new HashSet<>();
        for (List<Step> frame : script) {
            for (Step s : frame) {
                float k = units == Units.PIXELS ? scale : 1.0f;
                assertTrue(stream.submit(RawPointer.touch(s.finger(), s.phase(), s.x() * k, s.y() * k, ts += 1000)));
            }
            PointerFrameStream.PointerFrame pf = stream.drainFrame();
            all.addAll(pf.events());
            Set<Long> ids = new HashSet<>();
            for (PointerEvent a : pf.active()) {
                assertTrue(ids.add(a.pointerId()), "ID-Kollision unter aktiven Kontakten");
            }
            activeIds = ids;
        }
        assertTrue(activeIds.isEmpty());
        assertEquals(0, stream.touchCount());
        return all;
    }

    @Test
    void fiveFingerSequenceIsLosslessAndCollisionFreeAcrossAllHiDpiScales() {
        List<List<Step>> script = fiveFingerScript();
        int expectedEvents = script.stream().mapToInt(List::size).sum();
        List<PointerEvent> reference = null;
        for (Units units : Units.values()) {
            for (float scale : SCALES) {
                List<PointerEvent> events = run(units, scale, script);
                assertEquals(expectedEvents, events.size(), "verlorene Ereignisse bei " + units + "@" + scale);

                Map<Long, List<Phase>> lifecycles = new HashMap<>();
                Map<Long, Integer> nativeOf = new HashMap<>();
                for (PointerEvent e : events) {
                    lifecycles.computeIfAbsent(e.pointerId(), k -> new ArrayList<>()).add(e.phase());
                    Integer prev = nativeOf.put(e.pointerId(), e.nativeId());
                    assertTrue(prev == null || prev == e.nativeId(), "pointerId wechselt den Finger");
                }
                assertEquals(7, lifecycles.size(), "5 Finger + 2 wiederverwendete native IDs = 7 Kontakte");
                for (List<Phase> lc : lifecycles.values()) {
                    assertEquals(Phase.DOWN, lc.get(0));
                    assertEquals(Phase.UP, lc.get(lc.size() - 1));
                    assertTrue(lc.subList(1, lc.size() - 1).stream().allMatch(p -> p == Phase.MOVE));
                }
                assertEquals(7, events.stream().filter(e -> e.phase() == Phase.DOWN).count());
                assertEquals(7, events.stream().filter(e -> e.phase() == Phase.UP).count());
                assertEquals(152, events.stream().filter(e -> e.phase() == Phase.MOVE).count());

                if (reference == null) {
                    reference = events;
                    continue;
                }
                for (int i = 0; i < events.size(); i++) {
                    PointerEvent a = reference.get(i);
                    PointerEvent b = events.get(i);
                    assertEquals(a.pointerId(), b.pointerId());
                    assertEquals(a.phase(), b.phase());
                    assertEquals(a.logicalX(), b.logicalX(), 1e-2f, "HiDPI " + scale + " X");
                    assertEquals(a.logicalY(), b.logicalY(), 1e-2f, "HiDPI " + scale + " Y");
                }
            }
        }
        // Letterbox: 1600x1000 → 1920x1080 skaliert mit 1600/1920, Balken oben/unten je 50 Punkte.
        PointerEvent first = reference.get(0);
        assertEquals(100 * 1920.0f / 1600.0f, first.logicalX(), 1e-3f);
        assertEquals((120 - 50) * 1920.0f / 1600.0f, first.logicalY(), 1e-3f);
        assertTrue(first.insideViewport());
        PointerEvent last = reference.get(reference.size() - 1);
        assertFalse(last.insideViewport(), "Punkt im unteren Letterbox-Balken");
    }

    @Test
    void eleventhFingerIsRejectedAndLostUpBecomesCancel() {
        PointerFrameStream stream = new PointerFrameStream(Units.PIXELS,
                new PointerFrameStream.Letterbox(1920, 1080, 1920, 1080, 1.0f));
        for (int f = 0; f < 10; f++) {
            assertTrue(stream.submit(RawPointer.touch(f, Phase.DOWN, f * 10, 10, f)));
        }
        assertFalse(stream.submit(RawPointer.touch(10, Phase.DOWN, 500, 500, 11)));
        assertFalse(stream.submit(RawPointer.touch(10, Phase.MOVE, 510, 500, 12)));
        assertEquals(1, stream.rejectedContacts());
        assertEquals(10, stream.touchCount());
        long firstId = stream.drainFrame().active().get(0).pointerId();

        assertTrue(stream.submit(RawPointer.touch(0, Phase.DOWN, 1, 1, 13)));
        List<PointerEvent> ev = stream.drainFrame().events();
        assertEquals(Phase.CANCEL, ev.get(0).phase());
        assertEquals(firstId, ev.get(0).pointerId());
        assertEquals(Phase.DOWN, ev.get(1).phase());
        assertNotEquals(firstId, ev.get(1).pointerId());

        stream.cancelAll(14);
        PointerFrameStream.PointerFrame f = stream.drainFrame();
        assertEquals(10, f.events().size());
        assertTrue(f.events().stream().allMatch(e -> e.phase() == Phase.CANCEL));
        assertTrue(f.active().isEmpty());
    }

    @Test
    void mousePenAndTrackpadShareThePipeline() {
        PointerFrameStream stream = new PointerFrameStream(Units.POINTS,
                new PointerFrameStream.Letterbox(1920, 1080, 960, 540, 2.0f));
        stream.submit(new RawPointer(PointerKind.MOUSE, 0, Phase.MOVE, 480, 270, 0, 0, 0, 0, 1));
        stream.submit(new RawPointer(PointerKind.MOUSE, 0, Phase.DOWN, 480, 270, 0, 0, 0, 1, 2));
        stream.submit(new RawPointer(PointerKind.MOUSE, 0, Phase.MOVE, 490, 270, 0, 0, 0, 1, 3));
        stream.submit(new RawPointer(PointerKind.PEN, 7, Phase.HOVER, 100, 100, 0, 10, -5, 0, 4));
        stream.submit(new RawPointer(PointerKind.PEN, 7, Phase.DOWN, 100, 100, 0.4f, 12, -5, 0, 5));
        stream.submit(new RawPointer(PointerKind.PEN, 7, Phase.MOVE, 101, 100, 0.9f, 15, -4, 0, 6));
        stream.submit(new RawPointer(PointerKind.PEN, 7, Phase.UP, 101, 100, 0.0f, 15, -4, 0, 7));
        assertTrue(stream.submitGesture(PointerFrameStream.GestureType.PINCH, Phase.DOWN, 480, 270, 0, 0, 1, 0, 8));
        assertTrue(stream.submitGesture(PointerFrameStream.GestureType.PINCH, Phase.MOVE, 480, 270, 5, 0, 1.1f, 0,
                9));
        assertTrue(stream.submitGesture(PointerFrameStream.GestureType.PINCH, Phase.UP, 480, 270, 0, 0, 1, 0, 10));
        assertFalse(stream.submitGesture(PointerFrameStream.GestureType.ROTATE, Phase.MOVE, 0, 0, 0, 0, 1, 5, 11));

        PointerFrameStream.PointerFrame f = stream.drainFrame();
        List<PointerEvent> e = f.events();
        assertEquals(List.of(Phase.HOVER, Phase.DOWN, Phase.MOVE), e.subList(0, 3).stream()
                .map(PointerEvent::phase).toList());
        assertEquals(1, e.subList(0, 3).stream().map(PointerEvent::pointerId).distinct().count());
        assertEquals(960.0f, e.get(0).logicalX(), 1e-3f);
        assertEquals(540.0f, e.get(0).logicalY(), 1e-3f);
        List<PointerEvent> pen = e.subList(3, 7);
        assertEquals(1, pen.stream().map(PointerEvent::pointerId).distinct().count(), "Hover → Kontakt: gleiche ID");
        assertEquals(0.9f, pen.get(2).pressure(), 1e-6f);
        assertEquals(15.0f, pen.get(2).tiltX(), 1e-6f);
        assertEquals(3, f.gestures().size());
        assertEquals(1, f.gestures().stream().map(PointerFrameStream.GestureEvent::gestureId).distinct().count());
        assertEquals(10.0f, f.gestures().get(1).panX(), 1e-3f, "Pan in logischen Einheiten");
        Set<Long> ids = new HashSet<>();
        ids.add(e.get(0).pointerId());
        ids.add(pen.get(0).pointerId());
        ids.add(f.gestures().get(0).gestureId());
        assertEquals(3, ids.size(), "Maus, Stift und Geste dürfen nicht kollidieren");
    }
}
