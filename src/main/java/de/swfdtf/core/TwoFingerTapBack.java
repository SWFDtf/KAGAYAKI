package de.swfdtf.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Zwei Finger kurz und ohne Bewegung aufgesetzt bedeuten „Zurück" ({@code #2551}).
 */
public final class TwoFingerTapBack {

    private static final long MAX_OFFSET_NANOS = 40_000_000L;
    private static final long MAX_HOLD_NANOS = 300_000_000L;
    private static final float MAX_MOVE_PX = 12.0f;

    private final Runnable menuBack;
    private final Map<Long, TouchGestureRecognizer.TouchPoint> down = new HashMap<>();
    private long firstDownNanos;
    private int fingers;
    private boolean valid = true;

    /**
     * Erzeugt die Instanz.
     *
     * @param menuBack Aktion, etwa {@code screens::popSubScreen}
     */
    public TwoFingerTapBack(Runnable menuBack) {
        this.menuBack = Objects.requireNonNull(menuBack, "menuBack");
    }

    /**
     * Verarbeitet einen Kontakt.
     *
     * @param point Kontaktpunkt
     */
    public void handle(TouchGestureRecognizer.TouchPoint point) {
        switch (point.phase()) {
            case DOWN -> {
                if (down.isEmpty()) {
                    firstDownNanos = point.timestampNanos();
                    fingers = 0;
                    valid = true;
                } else if (point.timestampNanos() - firstDownNanos >= MAX_OFFSET_NANOS) {
                    valid = false;
                }
                down.put(point.pointerId(), point);
                fingers++;
            }
            case MOVE -> checkMove(point);
            case UP -> {
                checkMove(point);
                if (down.remove(point.pointerId()) != null && down.isEmpty() && valid && fingers == 2
                        && point.timestampNanos() - firstDownNanos <= MAX_HOLD_NANOS) {
                    menuBack.run();
                }
            }
            case CANCEL -> {
                down.remove(point.pointerId());
                valid = false;
            }
        }
    }

    private void checkMove(TouchGestureRecognizer.TouchPoint point) {
        TouchGestureRecognizer.TouchPoint start = down.get(point.pointerId());
        if (start != null && Math.hypot(point.x() - start.x(), point.y() - start.y()) >= MAX_MOVE_PX) {
            valid = false;
        }
    }
}
