package de.swfdtf.core;

import de.swfdtf.core.TouchGestureRecognizer.Config;
import de.swfdtf.core.TouchGestureRecognizer.GestureEvent;
import de.swfdtf.core.TouchGestureRecognizer.GesturePhase;
import de.swfdtf.core.TouchGestureRecognizer.LongPressDragEvent;
import de.swfdtf.core.TouchGestureRecognizer.PinchEvent;
import de.swfdtf.core.TouchGestureRecognizer.RotationEvent;
import de.swfdtf.core.TouchGestureRecognizer.SwipeDirection;
import de.swfdtf.core.TouchGestureRecognizer.ThreeFingerSwipeEvent;
import de.swfdtf.platform.PointerFrameStream;
import de.swfdtf.platform.PointerFrameStream.Letterbox;
import de.swfdtf.platform.PointerFrameStream.Phase;
import de.swfdtf.platform.PointerFrameStream.RawPointer;
import de.swfdtf.platform.PointerFrameStream.Units;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link TouchGestureRecognizer} über {@link PointerFrameStream} ({@code #2436}).
 */
class TouchGestureRecognizerTest {

    private static final long MS = 1_000_000L;

    private static PointerFrameStream newStream() {
        return new PointerFrameStream(Units.PIXELS, new Letterbox(1920, 1080, 1920, 1080, 1.0f));
    }

    @Test
    void twoFingerSpread100To220PxReportsPinchScale220WithoutRotation() {
        PointerFrameStream stream = newStream();
        TouchGestureRecognizer recognizer = new TouchGestureRecognizer();

        // Start: Zwei Finger im Abstand von 100 px (910, 540) und (1010, 540)
        stream.submit(RawPointer.touch(1, Phase.DOWN, 910f, 540f, 0L));
        stream.submit(RawPointer.touch(2, Phase.DOWN, 1010f, 540f, 0L));
        assertTrue(stream.drainFrameTo(recognizer).isEmpty());

        // Spread auf 220 px (850, 540) und (1070, 540) — inkl. minimaler Jitter (2 px) unter Rotationsschwelle
        stream.submit(RawPointer.touch(1, Phase.MOVE, 850f, 538f, 16 * MS));
        stream.submit(RawPointer.touch(2, Phase.MOVE, 1070f, 542f, 16 * MS));
        List<GestureEvent> events = stream.drainFrameTo(recognizer);

        List<PinchEvent> pinches = events.stream()
                .filter(PinchEvent.class::isInstance)
                .map(PinchEvent.class::cast)
                .toList();
        List<RotationEvent> rotations = events.stream()
                .filter(RotationEvent.class::isInstance)
                .map(RotationEvent.class::cast)
                .toList();

        assertEquals(1, pinches.size());
        assertEquals(GesturePhase.BEGIN, pinches.get(0).phase());
        assertEquals(2.20f, pinches.get(0).scale(), 1e-3f);
        assertTrue(rotations.isEmpty(), "Kein versehentliches Rotation-Triggering beim Pinch-Spread");

        // Loslassen beendet Pinch sauber ohne Rotation
        stream.submit(RawPointer.touch(1, Phase.UP, 850f, 538f, 32 * MS));
        stream.submit(RawPointer.touch(2, Phase.UP, 1070f, 542f, 32 * MS));
        List<GestureEvent> endEvents = stream.drainFrameTo(recognizer);
        assertTrue(endEvents.stream().anyMatch(e -> e instanceof PinchEvent p && p.phase() == GesturePhase.END));
        assertTrue(endEvents.stream().noneMatch(RotationEvent.class::isInstance));
    }

    @Test
    void twoFingerRotationReportsRadiansWithoutPinch() {
        PointerFrameStream stream = newStream();
        TouchGestureRecognizer recognizer = new TouchGestureRecognizer();

        // Zwei Finger auf Kreis mit Radius 100 px (Abstand 200 px) bei 0 rad
        stream.submit(RawPointer.touch(1, Phase.DOWN, 900f, 540f, 0L));
        stream.submit(RawPointer.touch(2, Phase.DOWN, 1100f, 540f, 0L));
        stream.drainFrameTo(recognizer);

        // Drehung um PI/2 (90°), konstanter Abstand 200 px
        stream.submit(RawPointer.touch(1, Phase.MOVE, 1000f, 440f, 20 * MS));
        stream.submit(RawPointer.touch(2, Phase.MOVE, 1000f, 640f, 20 * MS));
        List<GestureEvent> events = stream.drainFrameTo(recognizer);

        List<RotationEvent> rotations = events.stream()
                .filter(RotationEvent.class::isInstance)
                .map(RotationEvent.class::cast)
                .toList();
        assertEquals(1, rotations.size());
        assertEquals((float) (Math.PI / 2.0), rotations.get(0).angleRad(), 1e-4f);
        assertTrue(events.stream().noneMatch(PinchEvent.class::isInstance),
                "Reine Rotation darf keinen Pinch auslösen");
    }

    @Test
    void threeFingerSwipeAndLongPressDragRespectHysteresis() {
        PointerFrameStream stream = newStream();
        Config cfg = Config.builder()
                .threeFingerSwipeThresholdPx(50.0f)
                .longPressDurationNanos(300 * MS)
                .longPressMoveSlopPx(10.0f)
                .build();
        TouchGestureRecognizer recognizer = new TouchGestureRecognizer(cfg);

        // Drei-Finger-Swipe nach rechts
        stream.submit(RawPointer.touch(1, Phase.DOWN, 500f, 400f, 0L));
        stream.submit(RawPointer.touch(2, Phase.DOWN, 540f, 400f, 0L));
        stream.submit(RawPointer.touch(3, Phase.DOWN, 580f, 400f, 0L));
        stream.drainFrameTo(recognizer);

        stream.submit(RawPointer.touch(1, Phase.MOVE, 570f, 402f, 20 * MS));
        stream.submit(RawPointer.touch(2, Phase.MOVE, 610f, 402f, 20 * MS));
        stream.submit(RawPointer.touch(3, Phase.MOVE, 650f, 402f, 20 * MS));
        List<GestureEvent> swipeEvents = stream.drainFrameTo(recognizer);
        assertEquals(1, swipeEvents.size());
        ThreeFingerSwipeEvent swipe = (ThreeFingerSwipeEvent) swipeEvents.get(0);
        assertEquals(GesturePhase.BEGIN, swipe.phase());
        assertEquals(SwipeDirection.RIGHT, swipe.direction());

        stream.submit(RawPointer.touch(1, Phase.UP, 570f, 402f, 40 * MS));
        stream.submit(RawPointer.touch(2, Phase.UP, 610f, 402f, 40 * MS));
        stream.submit(RawPointer.touch(3, Phase.UP, 650f, 402f, 40 * MS));
        assertTrue(stream.drainFrameTo(recognizer).stream()
                .anyMatch(e -> e instanceof ThreeFingerSwipeEvent s && s.phase() == GesturePhase.END));

        // Long-Press-Drag: vor Schwelle zu weite Bewegung -> disqualifiziert
        stream.submit(RawPointer.touch(10, Phase.DOWN, 200f, 200f, 100 * MS));
        stream.drainFrameTo(recognizer);
        stream.submit(RawPointer.touch(10, Phase.MOVE, 240f, 200f, 200 * MS));
        stream.drainFrameTo(recognizer);
        assertTrue(recognizer.poll(450 * MS).isEmpty());
        stream.submit(RawPointer.touch(10, Phase.UP, 240f, 200f, 460 * MS));
        stream.drainFrameTo(recognizer);

        // Long-Press-Drag: innerhalb Slop bis > 300 ms -> BEGIN, dann MOVE -> UPDATE, dann UP -> END
        stream.submit(RawPointer.touch(11, Phase.DOWN, 300f, 300f, 500 * MS));
        stream.drainFrameTo(recognizer);
        assertTrue(recognizer.poll(790 * MS).isEmpty());
        List<GestureEvent> beginEvents = recognizer.poll(820 * MS);
        assertEquals(1, beginEvents.size());
        assertEquals(GesturePhase.BEGIN, ((LongPressDragEvent) beginEvents.get(0)).phase());

        stream.submit(RawPointer.touch(11, Phase.MOVE, 360f, 330f, 840 * MS));
        List<GestureEvent> dragEvents = stream.drainFrameTo(recognizer);
        assertEquals(1, dragEvents.size());
        LongPressDragEvent drag = (LongPressDragEvent) dragEvents.get(0);
        assertEquals(GesturePhase.UPDATE, drag.phase());
        assertEquals(60f, drag.deltaX(), 1e-3f);
        assertEquals(30f, drag.deltaY(), 1e-3f);

        stream.submit(RawPointer.touch(11, Phase.UP, 360f, 330f, 860 * MS));
        List<GestureEvent> endDrag = stream.drainFrameTo(recognizer);
        assertEquals(GesturePhase.END, ((LongPressDragEvent) endDrag.get(0)).phase());
    }
}
