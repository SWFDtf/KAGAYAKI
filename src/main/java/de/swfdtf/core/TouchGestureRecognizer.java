package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Multi-Touch-Gestenerkennung für {@code PointerFrameStream}-Daten mit konfigurierbaren Hysterese-Schwellen
 * ({@code #2436}).
 *
 * <p>Erkennt Pinch-Zoom-Faktor ({@link PinchEvent}), Zwei-Finger-Rotation in Radiant ({@link RotationEvent}),
 * Drei-Finger-Swipe ({@link ThreeFingerSwipeEvent}) sowie Long-Press-Drag ({@link LongPressDragEvent}).
 * Die Eingaben werden paketunabhängig über {@link TouchFrame} entgegengenommen; {@code platform.PointerFrameStream}
 * liefert entsprechende Konvertierungs- und Drain-Methoden.</p>
 */
@Deterministic
public final class TouchGestureRecognizer {

    /**
     * Phase eines eingehenden Touch-Kontakts.
     */
    public enum PointerPhase {
        /** Kontakt beginnt. */
        DOWN,
        /** Kontakt bewegt sich. */
        MOVE,
        /** Kontakt endet regulär. */
        UP,
        /** Kontakt wurde abgebrochen. */
        CANCEL
    }

    /**
     * Normalisierter Touch-Kontaktpunkt eines Frames.
     *
     * @param pointerId      eindeutige Pointer-ID
     * @param phase          Kontaktphase
     * @param x              logische X-Koordinate
     * @param y              logische Y-Koordinate
     * @param timestampNanos Zeitstempel in Nanosekunden
     */
    public record TouchPoint(long pointerId, PointerPhase phase, float x, float y, long timestampNanos) {

        /**
         * Validiert die Kontaktphase.
         *
         * @param pointerId      Pointer-ID
         * @param phase          Phase
         * @param x              X-Koordinate
         * @param y              Y-Koordinate
         * @param timestampNanos Zeitstempel
         */
        public TouchPoint {
            Objects.requireNonNull(phase, "phase");
        }
    }

    /**
     * Frame-Ausschnitt aller Touch-Ereignisse.
     *
     * @param frameIndex fortlaufende Frame-Nummer
     * @param events     Ereignisse des Frames in Eingangsreihenfolge
     * @param active     derzeit aktive Kontakte
     */
    public record TouchFrame(long frameIndex, List<TouchPoint> events, List<TouchPoint> active) {

        /**
         * Kopiert die Listen unveränderlich.
         *
         * @param frameIndex Frame-Nummer
         * @param events     Ereignisse
         * @param active     aktive Kontakte
         */
        public TouchFrame {
            events = List.copyOf(events);
            active = List.copyOf(active);
        }
    }

    /**
     * Lebenszyklusphase einer erkannten Geste.
     */
    public enum GesturePhase {
        /** Geste wurde erstmals ausgelöst. */
        BEGIN,
        /** Geste wird fortgeführt. */
        UPDATE,
        /** Geste wurde regulär beendet. */
        END,
        /** Geste wurde abgebrochen. */
        CANCEL
    }

    /**
     * Richtung eines Drei-Finger-Swipes.
     */
    public enum SwipeDirection {
        /** Nach oben. */
        UP,
        /** Nach unten. */
        DOWN,
        /** Nach links. */
        LEFT,
        /** Nach rechts. */
        RIGHT
    }

    /**
     * Gemeinsamer Vertrag aller erkannten Multi-Touch-Gesten.
     */
    public sealed interface GestureEvent
            permits PinchEvent, RotationEvent, ThreeFingerSwipeEvent, LongPressDragEvent {

        /**
         * Phase der Geste.
         *
         * @return Gestenphase
         */
        GesturePhase phase();

        /**
         * Zeitstempel der Erkennung in Nanosekunden.
         *
         * @return Zeitstempel
         */
        long timestampNanos();
    }

    /**
     * Zwei-Finger-Pinch-Zoom-Ereignis.
     *
     * @param phase          Gestenphase
     * @param scale          aktueller Zoomfaktor relativ zur Startdistanz ({@code distancePx / initialDistancePx})
     * @param deltaScale     Veränderung des Zoomfaktors seit der letzten Meldung
     * @param focusX         Mittelpunkt X zwischen den beiden Fingern
     * @param focusY         Mittelpunkt Y zwischen den beiden Fingern
     * @param distancePx     aktueller Fingerabstand in Pixeln
     * @param timestampNanos Zeitstempel
     */
    public record PinchEvent(GesturePhase phase, float scale, float deltaScale, float focusX, float focusY,
                             float distancePx, long timestampNanos) implements GestureEvent {
    }

    /**
     * Zwei-Finger-Rotationsereignis in Radiant.
     *
     * @param phase          Gestenphase
     * @param angleRad       kumulierter Drehwinkel in Radiant seit Gestenstart
     * @param deltaAngleRad  Winkeländerung seit der letzten Meldung in Radiant
     * @param focusX         Mittelpunkt X
     * @param focusY         Mittelpunkt Y
     * @param timestampNanos Zeitstempel
     */
    public record RotationEvent(GesturePhase phase, float angleRad, float deltaAngleRad, float focusX, float focusY,
                                long timestampNanos) implements GestureEvent {
    }

    /**
     * Drei-Finger-Wischgeste.
     *
     * @param phase            Gestenphase
     * @param direction        dominante Wischrichtung
     * @param deltaX           Verschiebung X des Schwerpunkts seit Beginn
     * @param deltaY           Verschiebung Y des Schwerpunkts seit Beginn
     * @param velocityPxPerSec Geschwindigkeit in Pixel pro Sekunde
     * @param timestampNanos   Zeitstempel
     */
    public record ThreeFingerSwipeEvent(GesturePhase phase, SwipeDirection direction, float deltaX, float deltaY,
                                        float velocityPxPerSec, long timestampNanos) implements GestureEvent {
    }

    /**
     * Ein-Finger-Long-Press-Drag-Ereignis.
     *
     * @param phase             Gestenphase
     * @param pointerId         Pointer-ID des Fingers
     * @param startX            Start-X beim Aufsetzen
     * @param startY            Start-Y beim Aufsetzen
     * @param currentX          aktuelle X-Position
     * @param currentY          aktuelle Y-Position
     * @param deltaX            Verschiebung X seit der letzten Meldung
     * @param deltaY            Verschiebung Y seit der letzten Meldung
     * @param holdDurationNanos Haltedauer seit Aufsetzen in Nanosekunden
     * @param timestampNanos    Zeitstempel
     */
    public record LongPressDragEvent(GesturePhase phase, long pointerId, float startX, float startY, float currentX,
                                     float currentY, float deltaX, float deltaY, long holdDurationNanos,
                                     long timestampNanos) implements GestureEvent {
    }

    /**
     * Konfigurierbare Hysterese- und Erkennungsschwellen.
     *
     * @param pinchStartThresholdPx       Abstandsänderung (px) bis zum Auslösen von Pinch
     * @param pinchContinueThresholdPx    weitere Abstandsänderung (px) für {@code UPDATE}-Meldungen
     * @param rotationStartThresholdRad   Winkeländerung (rad) bis zum Auslösen von Rotation
     * @param rotationContinueThresholdRad weitere Winkeländerung (rad) für {@code UPDATE}-Meldungen
     * @param threeFingerSwipeThresholdPx Schwerpunktverschiebung (px) bis zum Auslösen des 3-Finger-Swipes
     * @param threeFingerCoherenceCos     minimaler Kosinus zwischen Fingerbewegung und Schwerpunktbewegung
     * @param longPressDurationNanos      Haltedauer bis Long-Press-Beginn in Nanosekunden
     * @param longPressMoveSlopPx         maximal erlaubter Bewegungsradius vor Ablauf der Long-Press-Dauer
     * @param minPinchSpanPx              minimaler Ausgangsabstand (px) zwischen zwei Fingern für Pinch
     */
    public record Config(float pinchStartThresholdPx, float pinchContinueThresholdPx,
                         float rotationStartThresholdRad, float rotationContinueThresholdRad,
                         float threeFingerSwipeThresholdPx, float threeFingerCoherenceCos,
                         long longPressDurationNanos, float longPressMoveSlopPx, float minPinchSpanPx) {

        /**
         * Validiert alle Schwellwerte.
         *
         * @param pinchStartThresholdPx        Pinch-Startschwelle
         * @param pinchContinueThresholdPx     Pinch-Folgeschwelle
         * @param rotationStartThresholdRad    Rotations-Startschwelle
         * @param rotationContinueThresholdRad Rotations-Folgeschwelle
         * @param threeFingerSwipeThresholdPx  3-Finger-Swipe-Schwelle
         * @param threeFingerCoherenceCos      Kohärenz-Kosinus in {@code [-1, 1]}
         * @param longPressDurationNanos       Long-Press-Dauer
         * @param longPressMoveSlopPx          Long-Press-Bewegungstoleranz
         * @param minPinchSpanPx               minimaler Ausgangsabstand
         */
        public Config {
            if (pinchStartThresholdPx < 0f || pinchContinueThresholdPx < 0f
                    || rotationStartThresholdRad < 0f || rotationContinueThresholdRad < 0f
                    || threeFingerSwipeThresholdPx <= 0f
                    || threeFingerCoherenceCos < -1.0f || threeFingerCoherenceCos > 1.0f
                    || longPressDurationNanos <= 0L || longPressMoveSlopPx < 0f || minPinchSpanPx <= 0f) {
                throw new IllegalArgumentException("Ungültige Gesten-Konfiguration");
            }
        }

        /**
         * Standardkonfiguration mit ausgewogener Hysterese gegen versehentliche Quertrigger.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(12.0f, 2.0f, 0.15f, 0.02f, 48.0f, 0.5f, 400_000_000L, 12.0f, 10.0f);
        }

        /**
         * Startet einen Builder mit Standardwerten.
         *
         * @return Builder
         */
        public static Builder builder() {
            return new Builder();
        }

        /**
         * Fluent-Builder für {@link Config}.
         */
        public static final class Builder {

            private float pinchStartThresholdPx = 12.0f;
            private float pinchContinueThresholdPx = 2.0f;
            private float rotationStartThresholdRad = 0.15f;
            private float rotationContinueThresholdRad = 0.02f;
            private float threeFingerSwipeThresholdPx = 48.0f;
            private float threeFingerCoherenceCos = 0.5f;
            private long longPressDurationNanos = 400_000_000L;
            private float longPressMoveSlopPx = 12.0f;
            private float minPinchSpanPx = 10.0f;

            private Builder() {
            }

            /**
             * Setzt die Pinch-Startschwelle in Pixeln.
             *
             * @param value Schwelle in px
             * @return dieser Builder
             */
            public Builder pinchStartThresholdPx(float value) {
                this.pinchStartThresholdPx = value;
                return this;
            }

            /**
             * Setzt die Pinch-Folgeschwelle in Pixeln.
             *
             * @param value Schwelle in px
             * @return dieser Builder
             */
            public Builder pinchContinueThresholdPx(float value) {
                this.pinchContinueThresholdPx = value;
                return this;
            }

            /**
             * Setzt die Rotations-Startschwelle in Radiant.
             *
             * @param value Schwelle in rad
             * @return dieser Builder
             */
            public Builder rotationStartThresholdRad(float value) {
                this.rotationStartThresholdRad = value;
                return this;
            }

            /**
             * Setzt die Rotations-Folgeschwelle in Radiant.
             *
             * @param value Schwelle in rad
             * @return dieser Builder
             */
            public Builder rotationContinueThresholdRad(float value) {
                this.rotationContinueThresholdRad = value;
                return this;
            }

            /**
             * Setzt die Schwelle für Drei-Finger-Swipes in Pixeln.
             *
             * @param value Schwelle in px
             * @return dieser Builder
             */
            public Builder threeFingerSwipeThresholdPx(float value) {
                this.threeFingerSwipeThresholdPx = value;
                return this;
            }

            /**
             * Setzt den minimalen Richtungskosinus für kohärente Drei-Finger-Swipes.
             *
             * @param value Kosinus in {@code [-1, 1]}
             * @return dieser Builder
             */
            public Builder threeFingerCoherenceCos(float value) {
                this.threeFingerCoherenceCos = value;
                return this;
            }

            /**
             * Setzt die Long-Press-Haltedauer in Nanosekunden.
             *
             * @param value Dauer in ns
             * @return dieser Builder
             */
            public Builder longPressDurationNanos(long value) {
                this.longPressDurationNanos = value;
                return this;
            }

            /**
             * Setzt die zulässige Bewegung während des Long-Press-Wartens.
             *
             * @param value Toleranz in px
             * @return dieser Builder
             */
            public Builder longPressMoveSlopPx(float value) {
                this.longPressMoveSlopPx = value;
                return this;
            }

            /**
             * Setzt den minimalen Startabstand für Pinch-Gesten.
             *
             * @param value Abstand in px
             * @return dieser Builder
             */
            public Builder minPinchSpanPx(float value) {
                this.minPinchSpanPx = value;
                return this;
            }

            /**
             * Erzeugt die unveränderliche Konfiguration.
             *
             * @return Konfiguration
             */
            public Config build() {
                return new Config(pinchStartThresholdPx, pinchContinueThresholdPx, rotationStartThresholdRad,
                        rotationContinueThresholdRad, threeFingerSwipeThresholdPx, threeFingerCoherenceCos,
                        longPressDurationNanos, longPressMoveSlopPx, minPinchSpanPx);
            }
        }
    }

    private static final class Contact {
        final long pointerId;
        final float startX;
        final float startY;
        final long downNanos;
        float x;
        float y;
        float threeStartX;
        float threeStartY;
        long lastNanos;
        boolean longPressDisqualified;
        boolean longPressActive;
        float lastReportedX;
        float lastReportedY;

        Contact(long pointerId, float x, float y, long timestampNanos) {
            this.pointerId = pointerId;
            this.startX = x;
            this.startY = y;
            this.x = x;
            this.y = y;
            this.downNanos = timestampNanos;
            this.lastNanos = timestampNanos;
            this.lastReportedX = x;
            this.lastReportedY = y;
        }
    }

    private final Config config;
    private final Map<Long, Contact> contacts = new LinkedHashMap<>();

    private boolean twoFingerReady;
    private boolean twoFingerDirty;
    private float twoInitialSpan;
    private float twoPrevAngleRad;
    private float twoCumulativeAngleRad;
    private boolean pinchActive;
    private float lastPinchScale = 1.0f;
    private float lastPinchSpan;
    private float lastFocusX;
    private float lastFocusY;
    private boolean rotationActive;
    private float lastReportedRotRad;

    private boolean threeFingerReady;
    private boolean threeFingerDirty;
    private float threeStartCentroidX;
    private float threeStartCentroidY;
    private long threeStartNanos;
    private boolean threeSwipeActive;
    private SwipeDirection threeSwipeDirection;
    private float threeLastDx;
    private float threeLastDy;
    private float threeLastVelocity;

    private long lastTimestampNanos;

    /**
     * Erzeugt einen Gestenerkenner mit Standard-Hysterese.
     */
    public TouchGestureRecognizer() {
        this(Config.defaults());
    }

    /**
     * Erzeugt einen Gestenerkenner mit eigener Konfiguration.
     *
     * @param config Schwellwerte
     */
    public TouchGestureRecognizer(Config config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Aktuelle Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    /**
     * Anzahl derzeit verfolgter Touch-Kontakte.
     *
     * @return Kontaktzahl
     */
    public int activeContactCount() {
        return contacts.size();
    }

    /**
     * Setzt sämtliche aktiven Kontakte und laufenden Gestenzustände zurück.
     */
    public void reset() {
        contacts.clear();
        twoFingerReady = false;
        twoFingerDirty = false;
        pinchActive = false;
        rotationActive = false;
        threeFingerReady = false;
        threeFingerDirty = false;
        threeSwipeActive = false;
        threeSwipeDirection = null;
        lastTimestampNanos = 0L;
    }

    /**
     * Verarbeitet ein komplettes {@link TouchFrame} und liefert alle ausgelösten Gestenereignisse.
     *
     * @param frame Eingabe-Frame
     * @return Liste erkannter Gestenereignisse in chronologischer Reihenfolge
     */
    public List<GestureEvent> process(TouchFrame frame) {
        Objects.requireNonNull(frame, "frame");
        List<GestureEvent> out = new ArrayList<>();
        boolean singleMoved = false;

        for (TouchPoint pt : frame.events()) {
            lastTimestampNanos = Math.max(lastTimestampNanos, pt.timestampNanos());
            switch (pt.phase()) {
                case DOWN -> singleMoved |= handleDown(pt, out);
                case MOVE -> singleMoved |= handleMove(pt, out);
                case UP -> handleUpOrCancel(pt, false, out);
                case CANCEL -> handleUpOrCancel(pt, true, out);
            }
        }

        evaluateEndOfFrame(singleMoved, out);
        return out;
    }

    /**
     * Prüft zeitbasierte Gesten (Long-Press) auch ohne neue Pointer-Events.
     *
     * @param timestampNanos aktueller Zeitstempel in Nanosekunden
     * @return neu ausgelöste Gestenereignisse
     */
    public List<GestureEvent> poll(long timestampNanos) {
        lastTimestampNanos = Math.max(lastTimestampNanos, timestampNanos);
        List<GestureEvent> out = new ArrayList<>();
        if (contacts.size() == 1) {
            Contact only = contacts.values().iterator().next();
            checkLongPressActivation(only, timestampNanos, out);
        }
        return out;
    }

    private boolean handleDown(TouchPoint pt, List<GestureEvent> out) {
        int prevCount = contacts.size();
        if (prevCount == 1) {
            Contact existing = contacts.values().iterator().next();
            if (existing.longPressActive) {
                emitLongPress(existing, GesturePhase.CANCEL, pt.timestampNanos(), out);
                existing.longPressActive = false;
            }
            existing.longPressDisqualified = true;
        } else if (prevCount == 2) {
            flushTwoFingerIfDirty(pt.timestampNanos(), out);
            finishTwoFinger(true, pt.timestampNanos(), out);
        } else if (prevCount == 3) {
            flushThreeFingerIfDirty(pt.timestampNanos(), out);
            finishThreeFinger(true, pt.timestampNanos(), out);
        }

        Contact created = new Contact(pt.pointerId(), pt.x(), pt.y(), pt.timestampNanos());
        contacts.put(pt.pointerId(), created);

        int count = contacts.size();
        if (count == 2) {
            initTwoFingerBaseline();
        } else if (count == 3) {
            initThreeFingerBaseline(pt.timestampNanos());
        }
        return false;
    }

    private boolean handleMove(TouchPoint pt, List<GestureEvent> out) {
        Contact c = contacts.get(pt.pointerId());
        if (c == null) {
            return false;
        }
        c.x = pt.x();
        c.y = pt.y();
        c.lastNanos = pt.timestampNanos();

        int count = contacts.size();
        if (count == 1) {
            if (!c.longPressActive && !c.longPressDisqualified) {
                double moved = StrictMath.hypot(c.x - c.startX, c.y - c.startY);
                if (moved > config.longPressMoveSlopPx()) {
                    c.longPressDisqualified = true;
                } else {
                    checkLongPressActivation(c, pt.timestampNanos(), out);
                }
            }
            return c.longPressActive;
        }
        if (count == 2) {
            twoFingerDirty = true;
        } else if (count == 3) {
            threeFingerDirty = true;
        }
        return false;
    }

    private void handleUpOrCancel(TouchPoint pt, boolean cancelled, List<GestureEvent> out) {
        Contact existing = contacts.get(pt.pointerId());
        if (existing == null) {
            return;
        }
        int count = contacts.size();
        if (count == 2) {
            flushTwoFingerIfDirty(pt.timestampNanos(), out);
            finishTwoFinger(cancelled, pt.timestampNanos(), out);
        } else if (count == 3) {
            flushThreeFingerIfDirty(pt.timestampNanos(), out);
            finishThreeFinger(cancelled, pt.timestampNanos(), out);
        } else if (count == 1 && existing.longPressActive) {
            GesturePhase phase = cancelled ? GesturePhase.CANCEL : GesturePhase.END;
            emitLongPress(existing, phase, pt.timestampNanos(), out);
            existing.longPressActive = false;
        }

        contacts.remove(pt.pointerId());
        int remaining = contacts.size();
        if (remaining == 2) {
            initTwoFingerBaseline();
        } else if (remaining == 3) {
            initThreeFingerBaseline(pt.timestampNanos());
        }
    }

    private void evaluateEndOfFrame(boolean singleMoved, List<GestureEvent> out) {
        int count = contacts.size();
        if (count == 1) {
            Contact only = contacts.values().iterator().next();
            long refTime = Math.max(lastTimestampNanos, only.lastNanos);
            checkLongPressActivation(only, refTime, out);
            if (only.longPressActive && singleMoved
                    && (only.x != only.lastReportedX || only.y != only.lastReportedY)) {
                emitLongPress(only, GesturePhase.UPDATE, refTime, out);
            }
        } else if (count == 2) {
            flushTwoFingerIfDirty(lastTimestampNanos, out);
        } else if (count == 3) {
            flushThreeFingerIfDirty(lastTimestampNanos, out);
        }
    }

    private void checkLongPressActivation(Contact c, long timestampNanos, List<GestureEvent> out) {
        if (c.longPressActive || c.longPressDisqualified) {
            return;
        }
        long held = timestampNanos - c.downNanos;
        if (held >= config.longPressDurationNanos()) {
            c.longPressActive = true;
            c.lastReportedX = c.x;
            c.lastReportedY = c.y;
            out.add(new LongPressDragEvent(GesturePhase.BEGIN, c.pointerId, c.startX, c.startY, c.x, c.y,
                    c.x - c.startX, c.y - c.startY, held, timestampNanos));
        }
    }

    private static void emitLongPress(Contact c, GesturePhase phase, long timestampNanos, List<GestureEvent> out) {
        float dx = c.x - c.lastReportedX;
        float dy = c.y - c.lastReportedY;
        c.lastReportedX = c.x;
        c.lastReportedY = c.y;
        out.add(new LongPressDragEvent(phase, c.pointerId, c.startX, c.startY, c.x, c.y, dx, dy,
                timestampNanos - c.downNanos, timestampNanos));
    }

    private List<Contact> sortedContacts() {
        List<Contact> list = new ArrayList<>(contacts.values());
        list.sort(Comparator.comparingLong(c -> c.pointerId));
        return list;
    }

    private void initTwoFingerBaseline() {
        List<Contact> pair = sortedContacts();
        if (pair.size() != 2) {
            twoFingerReady = false;
            return;
        }
        Contact a = pair.get(0);
        Contact b = pair.get(1);
        float dx = b.x - a.x;
        float dy = b.y - a.y;
        twoInitialSpan = (float) StrictMath.hypot(dx, dy);
        twoPrevAngleRad = (float) StrictMath.atan2(dy, dx);
        twoCumulativeAngleRad = 0.0f;
        lastPinchScale = 1.0f;
        lastPinchSpan = twoInitialSpan;
        lastFocusX = (a.x + b.x) * 0.5f;
        lastFocusY = (a.y + b.y) * 0.5f;
        lastReportedRotRad = 0.0f;
        pinchActive = false;
        rotationActive = false;
        twoFingerDirty = false;
        twoFingerReady = true;
    }

    private void flushTwoFingerIfDirty(long timestampNanos, List<GestureEvent> out) {
        if (!twoFingerReady || !twoFingerDirty) {
            return;
        }
        twoFingerDirty = false;
        List<Contact> pair = sortedContacts();
        if (pair.size() != 2) {
            return;
        }
        Contact a = pair.get(0);
        Contact b = pair.get(1);
        float dx = b.x - a.x;
        float dy = b.y - a.y;
        float span = (float) StrictMath.hypot(dx, dy);
        float angle = (float) StrictMath.atan2(dy, dx);
        float stepAngle = wrapAngleRad(angle - twoPrevAngleRad);
        twoPrevAngleRad = angle;
        twoCumulativeAngleRad += stepAngle;

        lastFocusX = (a.x + b.x) * 0.5f;
        lastFocusY = (a.y + b.y) * 0.5f;
        long eventTime = Math.max(timestampNanos, Math.max(a.lastNanos, b.lastNanos));

        if (twoInitialSpan >= config.minPinchSpanPx()) {
            float scale = span / twoInitialSpan;
            if (!pinchActive) {
                if (StrictMath.abs(span - twoInitialSpan) >= config.pinchStartThresholdPx()) {
                    pinchActive = true;
                    float deltaScale = scale - 1.0f;
                    lastPinchScale = scale;
                    lastPinchSpan = span;
                    out.add(new PinchEvent(GesturePhase.BEGIN, scale, deltaScale, lastFocusX, lastFocusY, span,
                            eventTime));
                }
            } else if (StrictMath.abs(span - lastPinchSpan) >= config.pinchContinueThresholdPx()) {
                float deltaScale = scale - lastPinchScale;
                lastPinchScale = scale;
                lastPinchSpan = span;
                out.add(new PinchEvent(GesturePhase.UPDATE, scale, deltaScale, lastFocusX, lastFocusY, span,
                        eventTime));
            }
        }

        if (!rotationActive) {
            if (StrictMath.abs(twoCumulativeAngleRad) >= config.rotationStartThresholdRad()) {
                rotationActive = true;
                lastReportedRotRad = twoCumulativeAngleRad;
                out.add(new RotationEvent(GesturePhase.BEGIN, twoCumulativeAngleRad, twoCumulativeAngleRad,
                        lastFocusX, lastFocusY, eventTime));
            }
        } else if (StrictMath.abs(twoCumulativeAngleRad - lastReportedRotRad)
                >= config.rotationContinueThresholdRad()) {
            float delta = twoCumulativeAngleRad - lastReportedRotRad;
            lastReportedRotRad = twoCumulativeAngleRad;
            out.add(new RotationEvent(GesturePhase.UPDATE, twoCumulativeAngleRad, delta, lastFocusX, lastFocusY,
                    eventTime));
        }
    }

    private void finishTwoFinger(boolean cancelled, long timestampNanos, List<GestureEvent> out) {
        GesturePhase phase = cancelled ? GesturePhase.CANCEL : GesturePhase.END;
        if (pinchActive) {
            out.add(new PinchEvent(phase, lastPinchScale, 0.0f, lastFocusX, lastFocusY, lastPinchSpan,
                    timestampNanos));
            pinchActive = false;
        }
        if (rotationActive) {
            out.add(new RotationEvent(phase, lastReportedRotRad, 0.0f, lastFocusX, lastFocusY, timestampNanos));
            rotationActive = false;
        }
        twoFingerReady = false;
        twoFingerDirty = false;
    }

    private void initThreeFingerBaseline(long timestampNanos) {
        List<Contact> trio = sortedContacts();
        if (trio.size() != 3) {
            threeFingerReady = false;
            return;
        }
        float sumX = 0.0f;
        float sumY = 0.0f;
        for (Contact c : trio) {
            c.threeStartX = c.x;
            c.threeStartY = c.y;
            sumX += c.x;
            sumY += c.y;
        }
        threeStartCentroidX = sumX / 3.0f;
        threeStartCentroidY = sumY / 3.0f;
        threeStartNanos = timestampNanos;
        threeSwipeActive = false;
        threeSwipeDirection = null;
        threeLastDx = 0.0f;
        threeLastDy = 0.0f;
        threeLastVelocity = 0.0f;
        threeFingerDirty = false;
        threeFingerReady = true;
    }

    private void flushThreeFingerIfDirty(long timestampNanos, List<GestureEvent> out) {
        if (!threeFingerReady || !threeFingerDirty) {
            return;
        }
        threeFingerDirty = false;
        List<Contact> trio = sortedContacts();
        if (trio.size() != 3) {
            return;
        }
        float sumX = 0.0f;
        float sumY = 0.0f;
        long eventTime = timestampNanos;
        for (Contact c : trio) {
            sumX += c.x;
            sumY += c.y;
            eventTime = Math.max(eventTime, c.lastNanos);
        }
        float dx = (sumX / 3.0f) - threeStartCentroidX;
        float dy = (sumY / 3.0f) - threeStartCentroidY;
        float dist = (float) StrictMath.hypot(dx, dy);
        if (dist < config.threeFingerSwipeThresholdPx()) {
            return;
        }
        if (!isCoherentThreeFingerMove(trio, dx, dy, dist)) {
            return;
        }

        double seconds = Math.max(1e-6, (eventTime - threeStartNanos) / 1_000_000_000.0);
        float velocity = (float) (dist / seconds);
        SwipeDirection dir = dominantDirection(dx, dy);

        if (!threeSwipeActive) {
            threeSwipeActive = true;
            threeSwipeDirection = dir;
            threeLastDx = dx;
            threeLastDy = dy;
            threeLastVelocity = velocity;
            out.add(new ThreeFingerSwipeEvent(GesturePhase.BEGIN, dir, dx, dy, velocity, eventTime));
        } else {
            threeSwipeDirection = dir;
            threeLastDx = dx;
            threeLastDy = dy;
            threeLastVelocity = velocity;
            out.add(new ThreeFingerSwipeEvent(GesturePhase.UPDATE, dir, dx, dy, velocity, eventTime));
        }
    }

    private boolean isCoherentThreeFingerMove(List<Contact> trio, float centroidDx, float centroidDy, float dist) {
        float ux = centroidDx / dist;
        float uy = centroidDy / dist;
        for (Contact c : trio) {
            float fdx = c.x - c.threeStartX;
            float fdy = c.y - c.threeStartY;
            float fDist = (float) StrictMath.hypot(fdx, fdy);
            if (fDist < config.threeFingerSwipeThresholdPx() * 0.25f) {
                return false;
            }
            float cos = (fdx * ux + fdy * uy) / fDist;
            if (cos < config.threeFingerCoherenceCos()) {
                return false;
            }
        }
        return true;
    }

    private void finishThreeFinger(boolean cancelled, long timestampNanos, List<GestureEvent> out) {
        if (threeSwipeActive) {
            GesturePhase phase = cancelled ? GesturePhase.CANCEL : GesturePhase.END;
            out.add(new ThreeFingerSwipeEvent(phase, threeSwipeDirection, threeLastDx, threeLastDy,
                    threeLastVelocity, timestampNanos));
            threeSwipeActive = false;
            threeSwipeDirection = null;
        }
        threeFingerReady = false;
        threeFingerDirty = false;
    }

    private static SwipeDirection dominantDirection(float dx, float dy) {
        if (StrictMath.abs(dx) >= StrictMath.abs(dy)) {
            return dx >= 0.0f ? SwipeDirection.RIGHT : SwipeDirection.LEFT;
        }
        return dy >= 0.0f ? SwipeDirection.DOWN : SwipeDirection.UP;
    }

    private static float wrapAngleRad(float angle) {
        double a = angle;
        while (a > StrictMath.PI) {
            a -= 2.0 * StrictMath.PI;
        }
        while (a <= -StrictMath.PI) {
            a += 2.0 * StrictMath.PI;
        }
        return (float) a;
    }
}
