package de.swfdtf.ui;

import de.swfdtf.core.TouchGestureRecognizer;
import de.swfdtf.core.TouchGestureRecognizer.GestureEvent;
import de.swfdtf.core.TouchGestureRecognizer.TouchFrame;
import de.swfdtf.core.TouchGestureRecognizer.TouchPoint;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gesten-Arena vor Scroll-Containern ({@code #1929}). Pinch, Rotation und Long-Press kommen aus
 * {@link TouchGestureRecognizer}; hier entscheidet ein Schwellenwinkel deterministisch zwischen Zoom/Drehen und
 * Scrollen, dazu Rand-Wischgesten und Maus (Ziehen als ein Finger, Strg+Rad als Zoom). Die Entscheidung bleibt bis zum
 * Loslassen aller Finger bestehen.
 */
public final class UiGestureRecognizer {

    /** Sieger der Arena. */
    public enum Verdict {
        /** Noch offen. */
        UNDECIDED,
        /** Der Scroll-Container erhält die Bewegung. */
        SCROLL,
        /** Zoom oder Drehung. */
        ZOOM,
        /** Wischen vom Rand. */
        EDGE_SWIPE
    }

    /** Rand, an dem eine Wischgeste beginnt. */
    public enum Edge {
        /** Links. */
        LEFT,
        /** Rechts. */
        RIGHT,
        /** Oben. */
        TOP,
        /** Unten. */
        BOTTOM
    }

    /** Empfänger der Ergebnisse. */
    public interface Listener {
        /**
         * Scrollbewegung.
         *
         * @param dx Pixel
         * @param dy Pixel
         */
        default void onScroll(float dx, float dy) {
        }

        /**
         * Erkannte Multi-Touch-Geste (Pinch, Rotation, Long-Press).
         *
         * @param event Ereignis
         */
        default void onGesture(GestureEvent event) {
        }

        /**
         * Abgeschlossene Rand-Wischgeste.
         *
         * @param edge Ausgangsrand
         */
        default void onEdgeSwipe(Edge edge) {
        }

        /**
         * Zoom per Maus.
         *
         * @param factor Faktor
         * @param x      Zentrum X
         * @param y      Zentrum Y
         */
        default void onWheelZoom(float factor, float x, float y) {
        }
    }

    private static final float SLOP = 12.0f;
    private static final float EDGE_BAND = 24.0f;
    private static final float SWIPE_DISTANCE = 64.0f;

    private static final class Finger {
        private final float startX;
        private final float startY;
        private float x;
        private float y;

        private Finger(float x, float y) {
            this.startX = x;
            this.startY = y;
            this.x = x;
            this.y = y;
        }
    }

    private TouchGestureRecognizer core = new TouchGestureRecognizer();
    private long longPressNanos = 400_000_000L;
    private final Map<Long, Finger> fingers = new LinkedHashMap<>();
    private final Listener listener;
    private Rect2f area;
    private double thresholdDegrees = 30.0;
    private Verdict verdict = Verdict.UNDECIDED;
    private Edge edge;
    private long frame;

    /**
     * Erzeugt die Arena.
     *
     * @param area     Fläche (für Randgesten)
     * @param listener Empfänger
     */
    public UiGestureRecognizer(Rect2f area, Listener listener) {
        this.area = area;
        this.listener = listener;
    }

    /**
     * Setzt die Fläche.
     *
     * @param bounds Fläche
     */
    public void setArea(Rect2f bounds) {
        this.area = bounds;
    }

    /**
     * Schwellenwinkel: Zwei Finger, deren Bewegungsrichtungen weniger voneinander abweichen, scrollen; darüber wird
     * gezoomt oder gedreht.
     *
     * @param degrees Grad in {@code (0, 180)}
     */
    public void setThresholdDegrees(double degrees) {
        this.thresholdDegrees = degrees;
    }

    /**
     * Aktueller Sieger.
     *
     * @return Verdict
     */
    public Verdict verdict() {
        return verdict;
    }

    /**
     * Verarbeitet einen Zeigerpunkt.
     *
     * @param point Zeiger
     */
    public void process(TouchPoint point) {
        if (fingers.isEmpty()) {
            applyLongPress();
        }
        List<GestureEvent> events = core.process(new TouchFrame(frame++, List.of(point), List.of()));
        switch (point.phase()) {
            case DOWN -> down(point);
            case MOVE -> move(point);
            case UP, CANCEL -> up(point);
        }
        forward(events);
    }

    // Neue Long-Press-Dauer (#1996) gilt ab der nächsten Berührung.
    private void applyLongPress() {
        long wanted = Math.round(de.swfdtf.core.InputTiming.longPressSeconds(0.4) * 1.0e9);
        if (wanted != longPressNanos) {
            longPressNanos = wanted;
            core = new TouchGestureRecognizer(TouchGestureRecognizer.Config.builder()
                    .longPressDurationNanos(wanted).build());
        }
    }

    /**
     * Prüft zeitbasierte Gesten (Long-Press).
     *
     * @param timestampNanos Zeit
     */
    public void poll(long timestampNanos) {
        forward(core.poll(timestampNanos));
    }

    /**
     * Mausrad: mit Strg Zoom, sonst Scrollen.
     *
     * @param x       Zeiger X
     * @param y       Zeiger Y
     * @param scrollY Rad
     * @param control Strg gedrückt
     */
    public void mouseWheel(float x, float y, double scrollY, boolean control) {
        if (control) {
            listener.onWheelZoom((float) Math.pow(1.1, scrollY), x, y);
        } else {
            listener.onScroll(0.0f, (float) scrollY * 40.0f);
        }
    }

    private void forward(List<GestureEvent> events) {
        for (GestureEvent e : new ArrayList<>(events)) {
            boolean twoFinger = e instanceof TouchGestureRecognizer.PinchEvent
                    || e instanceof TouchGestureRecognizer.RotationEvent;
            if (!twoFinger || verdict == Verdict.ZOOM) {
                listener.onGesture(e);
            }
        }
    }

    private void down(TouchPoint p) {
        if (fingers.isEmpty()) {
            verdict = Verdict.UNDECIDED;
            edge = edgeAt(p.x(), p.y());
        } else {
            edge = null;
            if (verdict == Verdict.EDGE_SWIPE) {
                verdict = Verdict.UNDECIDED;
            }
        }
        fingers.put(p.pointerId(), new Finger(p.x(), p.y()));
    }

    private Edge edgeAt(float x, float y) {
        if (x - area.x() <= EDGE_BAND) {
            return Edge.LEFT;
        }
        if (area.x() + area.width() - x <= EDGE_BAND) {
            return Edge.RIGHT;
        }
        if (y - area.y() <= EDGE_BAND) {
            return Edge.TOP;
        }
        return area.y() + area.height() - y <= EDGE_BAND ? Edge.BOTTOM : null;
    }

    private void move(TouchPoint p) {
        Finger f = fingers.get(p.pointerId());
        if (f == null) {
            return;
        }
        float dx = p.x() - f.x;
        float dy = p.y() - f.y;
        f.x = p.x();
        f.y = p.y();
        if (verdict == Verdict.UNDECIDED) {
            decide();
            if (verdict == Verdict.SCROLL) {
                dx = f.x - f.startX;
                dy = f.y - f.startY;
            }
        }
        if (verdict == Verdict.SCROLL) {
            listener.onScroll(dx / fingers.size(), dy / fingers.size());
        }
    }

    private void decide() {
        if (fingers.size() == 1) {
            Finger f = fingers.values().iterator().next();
            float dx = f.x - f.startX;
            float dy = f.y - f.startY;
            if (Math.hypot(dx, dy) < SLOP) {
                return;
            }
            verdict = edge != null && angle(inwardX(edge), inwardY(edge), dx, dy) <= thresholdDegrees
                    ? Verdict.EDGE_SWIPE : Verdict.SCROLL;
            return;
        }
        var it = fingers.values().iterator();
        Finger a = it.next();
        Finger b = it.next();
        float ax = a.x - a.startX;
        float ay = a.y - a.startY;
        float bx = b.x - b.startX;
        float by = b.y - b.startY;
        double al = Math.hypot(ax, ay);
        double bl = Math.hypot(bx, by);
        if (Math.max(al, bl) < SLOP) {
            return;
        }
        if (Math.min(al, bl) < SLOP / 3.0) {
            // Ein Finger ruht: Drehen oder Zoomen um ihn, sobald der andere deutlich gewandert ist.
            if (Math.max(al, bl) >= SLOP * 2.0) {
                verdict = Verdict.ZOOM;
            }
            return;
        }
        verdict = angle(ax, ay, bx, by) > thresholdDegrees ? Verdict.ZOOM : Verdict.SCROLL;
    }

    private static double angle(float ax, float ay, float bx, float by) {
        return Math.toDegrees(Math.abs(Math.atan2(ax * by - ay * bx, ax * bx + ay * by)));
    }

    private static float inwardX(Edge e) {
        return e == Edge.LEFT ? 1.0f : e == Edge.RIGHT ? -1.0f : 0.0f;
    }

    private static float inwardY(Edge e) {
        return e == Edge.TOP ? 1.0f : e == Edge.BOTTOM ? -1.0f : 0.0f;
    }

    private void up(TouchPoint p) {
        Finger f = fingers.remove(p.pointerId());
        if (f != null && verdict == Verdict.EDGE_SWIPE && p.phase() == TouchGestureRecognizer.PointerPhase.UP
                && (p.x() - f.startX) * inwardX(edge) + (p.y() - f.startY) * inwardY(edge) >= SWIPE_DISTANCE) {
            listener.onEdgeSwipe(edge);
        }
    }
}
