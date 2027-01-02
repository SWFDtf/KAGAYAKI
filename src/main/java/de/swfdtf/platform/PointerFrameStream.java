package de.swfdtf.platform;

import de.swfdtf.core.TouchGestureRecognizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Vereinheitlichte Multi-Pointer- und Touch-Pipeline v2 ({@code #2425}).
 *
 * <p>Fasst Maus, Multi-Touch (bis {@link #MAX_TOUCH_CONTACTS} Finger), Stift (Druck, Tilt, Hover) und
 * Trackpad-Gesten zu einem Ereignisstrom zusammen. Jeder Kontakt erhält eine sitzungsweit eindeutige, nie
 * wiederverwendete {@code pointerId} (die nativen IDs der Plattform werden oft recycelt). Koordinaten werden je nach
 * {@link Units} von Fenster-Punkten oder physischen Pixeln über die HiDPI-Skalierung in den Framebuffer und über die
 * Letterbox-Viewport-Rückrechnung in logische Koordinaten überführt.</p>
 *
 * <p>Lebenszyklus je Kontakt: {@code DOWN → MOVE* → UP|CANCEL}; Maus und Stift liefern ohne Kontakt
 * {@code HOVER}. Ereignisse werden gesammelt und pro Frame mit {@link #drainFrame()} abgeholt.</p>
 */
public final class PointerFrameStream {

    /** Maximal gleichzeitig verfolgte Touch-Kontakte. */
    public static final int MAX_TOUCH_CONTACTS = 10;

    /** Touch-Kontakte mit größerer Ausdehnung (logische Pixel) gelten als Handballen ({@code #2466}). */
    public static final float PALM_MAJOR_AXIS = 45.0f;

    /** Randstreifen (logische Pixel), in dem während der Stiftnutzung kein Finger zählt ({@code #2466}). */
    public static final float EDGE_MARGIN = 24.0f;

    /** Geräteart eines Pointers. */
    public enum PointerKind {
        /** Maus (eine persistente pointerId je Sitzung). */
        MOUSE,
        /** Finger auf einem Touchscreen. */
        TOUCH,
        /** Stift mit Druck, Tilt und Hover. */
        PEN,
        /** Trackpad (nur Gesten). */
        TRACKPAD
    }

    /** Phase eines Pointer- oder Gesten-Ereignisses. */
    public enum Phase {
        /** Kontakt beginnt bzw. Geste startet. */
        DOWN,
        /** Kontakt bewegt sich bzw. Geste aktualisiert. */
        MOVE,
        /** Kontakt endet bzw. Geste endet. */
        UP,
        /** Kontakt wurde abgebrochen (z. B. verlorenes UP, Systemgeste). */
        CANCEL,
        /** Bewegung ohne Kontakt (Maus, Stift in Reichweite). */
        HOVER
    }

    /** Einheit der Rohkoordinaten. */
    public enum Units {
        /** Fenster-Punkte (GLFW-Cursor, macOS/Windows-Points); werden mit dem Content-Scale multipliziert. */
        POINTS,
        /** Physische Pixel (Android/iOS-Touch in Pixeln, Web mit devicePixelRatio). */
        PIXELS
    }

    /** Art einer Trackpad-Geste. */
    public enum GestureType {
        /** Zwei-Finger-Verschieben/Scrollen. */
        PAN,
        /** Zoomen per Pinch. */
        PINCH,
        /** Rotieren. */
        ROTATE
    }

    /**
     * Rohes Plattform-Ereignis.
     *
     * @param kind           Geräteart
     * @param nativeId       native Kontakt-ID der Plattform (darf recycelt werden)
     * @param phase          Phase ({@code HOVER} nur Maus/Stift)
     * @param x              X in {@link Units}
     * @param y              Y in {@link Units}
     * @param pressure       Druck {@code 0..1}
     * @param tiltX          Neigung X in Grad
     * @param tiltY          Neigung Y in Grad
     * @param buttons        Tastenmaske (Maus/Stift)
     * @param timestampNanos Zeitstempel
     * @param majorAxis      größte Ausdehnung der Kontaktfläche in {@link Units}, 0 = unbekannt
     */
    public record RawPointer(PointerKind kind, int nativeId, Phase phase, float x, float y, float pressure,
                             float tiltX, float tiltY, int buttons, long timestampNanos, float majorAxis) {

        /**
         * Ereignis ohne Kontaktfläche.
         *
         * @param kind           Geräteart
         * @param nativeId       native ID
         * @param phase          Phase
         * @param x              X
         * @param y              Y
         * @param pressure       Druck
         * @param tiltX          Neigung X
         * @param tiltY          Neigung Y
         * @param buttons        Tastenmaske
         * @param timestampNanos Zeitstempel
         */
        public RawPointer(PointerKind kind, int nativeId, Phase phase, float x, float y, float pressure,
                          float tiltX, float tiltY, int buttons, long timestampNanos) {
            this(kind, nativeId, phase, x, y, pressure, tiltX, tiltY, buttons, timestampNanos, 0.0f);
        }

        /**
         * Kurzform für Finger-Ereignisse (Druck 1, kein Tilt).
         *
         * @param nativeId       native ID
         * @param phase          Phase
         * @param x              X
         * @param y              Y
         * @param timestampNanos Zeitstempel
         * @return Rohereignis
         */
        public static RawPointer touch(int nativeId, Phase phase, float x, float y, long timestampNanos) {
            return new RawPointer(PointerKind.TOUCH, nativeId, phase, x, y, 1.0f, 0.0f, 0.0f, 0, timestampNanos);
        }
    }

    /**
     * Normalisiertes Pointer-Ereignis.
     *
     * @param pointerId      sitzungsweit eindeutige ID
     * @param kind           Geräteart
     * @param phase          Phase
     * @param nativeId       ursprüngliche native ID
     * @param logicalX       logisches X (Spielauflösung)
     * @param logicalY       logisches Y
     * @param insideViewport ob der Punkt innerhalb des Letterbox-Viewports liegt
     * @param pressure       Druck {@code 0..1}
     * @param tiltX          Neigung X in Grad
     * @param tiltY          Neigung Y in Grad
     * @param buttons        Tastenmaske
     * @param timestampNanos Zeitstempel
     */
    public record PointerEvent(long pointerId, PointerKind kind, Phase phase, int nativeId, float logicalX,
                               float logicalY, boolean insideViewport, float pressure, float tiltX, float tiltY,
                               int buttons, long timestampNanos) {
    }

    /**
     * Normalisierte Trackpad-Geste.
     *
     * @param gestureId      eindeutige ID der Geste
     * @param type           Gestenart
     * @param phase          {@code DOWN} (Beginn), {@code MOVE}, {@code UP} (Ende)
     * @param logicalX       logisches X des Fokuspunkts
     * @param logicalY       logisches Y des Fokuspunkts
     * @param panX           Verschiebung X in logischen Einheiten
     * @param panY           Verschiebung Y in logischen Einheiten
     * @param scale          relativer Zoomfaktor dieses Updates
     * @param rotationDeg    Rotation dieses Updates in Grad
     * @param timestampNanos Zeitstempel
     */
    public record GestureEvent(long gestureId, GestureType type, Phase phase, float logicalX, float logicalY,
                               float panX, float panY, float scale, float rotationDeg, long timestampNanos) {
    }

    /**
     * Ereignisse eines Frames.
     *
     * @param frameIndex fortlaufende Frame-Nummer
     * @param events     Pointer-Ereignisse in Eingangsreihenfolge
     * @param gestures   Gesten in Eingangsreihenfolge
     * @param active     am Frame-Ende aktive Kontakte (letzter Zustand je pointerId)
     */
    public record PointerFrame(long frameIndex, List<PointerEvent> events, List<GestureEvent> gestures,
                               List<PointerEvent> active) {

        /**
         * Kopiert die Listen unveränderlich.
         *
         * @param frameIndex Frame-Nummer
         * @param events     Ereignisse
         * @param gestures   Gesten
         * @param active     aktive Kontakte
         */
        public PointerFrame {
            events = List.copyOf(events);
            gestures = List.copyOf(gestures);
            active = List.copyOf(active);
        }
    }

    /**
     * Letterbox-Abbildung Fenster → Framebuffer → logische Auflösung.
     *
     * @param logicalWidth  logische Breite
     * @param logicalHeight logische Höhe
     * @param windowWidth   Fensterbreite in Punkten
     * @param windowHeight  Fensterhöhe in Punkten
     * @param contentScale  HiDPI-Faktor (Pixel je Punkt)
     */
    public record Letterbox(int logicalWidth, int logicalHeight, float windowWidth, float windowHeight,
                            float contentScale) {

        /**
         * Validiert die Abbildung.
         *
         * @param logicalWidth  logische Breite
         * @param logicalHeight logische Höhe
         * @param windowWidth   Fensterbreite
         * @param windowHeight  Fensterhöhe
         * @param contentScale  HiDPI-Faktor
         */
        public Letterbox {
            if (logicalWidth <= 0 || logicalHeight <= 0 || !(windowWidth > 0) || !(windowHeight > 0)
                    || !(contentScale > 0)) {
                throw new IllegalArgumentException("Ungültige Letterbox-Abbildung");
            }
        }

        /**
         * Framebuffer-Breite in Pixeln.
         *
         * @return Pixel
         */
        public double framebufferWidth() {
            return (double) windowWidth * contentScale;
        }

        /**
         * Framebuffer-Höhe in Pixeln.
         *
         * @return Pixel
         */
        public double framebufferHeight() {
            return (double) windowHeight * contentScale;
        }

        /**
         * Viewport {@code [x, y, w, h]} in Framebuffer-Pixeln (zentrierte Letterbox/Pillarbox).
         *
         * @return Viewport
         */
        public double[] viewport() {
            double scale = Math.min(framebufferWidth() / logicalWidth, framebufferHeight() / logicalHeight);
            double w = logicalWidth * scale;
            double h = logicalHeight * scale;
            return new double[]{(framebufferWidth() - w) * 0.5, (framebufferHeight() - h) * 0.5, w, h};
        }
    }

    private static final class Contact {
        final long pointerId;
        PointerEvent last;

        Contact(long pointerId) {
            this.pointerId = pointerId;
        }
    }

    private final Units units;
    private Letterbox letterbox;
    private double vpX;
    private double vpY;
    private double vpScale;
    private long nextId = 1;
    private long frameIndex;
    private final Map<Long, Contact> contacts = new HashMap<>();
    private final Map<GestureType, Long> activeGestures = new HashMap<>();
    private final List<PointerEvent> pending = new ArrayList<>();
    private final List<GestureEvent> pendingGestures = new ArrayList<>();
    private long mousePointerId;
    private int rejectedContacts;

    /**
     * Erzeugt die Pipeline.
     *
     * @param units     Einheit der Rohkoordinaten
     * @param letterbox Anfangs-Abbildung
     */
    public PointerFrameStream(Units units, Letterbox letterbox) {
        this.units = Objects.requireNonNull(units, "units");
        setLetterbox(letterbox);
    }

    /**
     * Aktualisiert Fenstergröße/HiDPI-Faktor (z. B. beim Wechsel auf einen anderen Monitor). Laufende Kontakte
     * behalten ihre pointerId.
     *
     * @param value neue Abbildung
     */
    public void setLetterbox(Letterbox value) {
        this.letterbox = Objects.requireNonNull(value, "letterbox");
        double[] vp = value.viewport();
        vpX = vp[0];
        vpY = vp[1];
        vpScale = vp[2] / value.logicalWidth();
    }

    /**
     * Aktuelle Abbildung.
     *
     * @return Letterbox
     */
    public Letterbox letterbox() {
        return letterbox;
    }

    /**
     * Rechnet Rohkoordinaten in logische Koordinaten um.
     *
     * @param x X in {@link Units}
     * @param y Y in {@link Units}
     * @return {@code [logicalX, logicalY]}
     */
    public double[] toLogical(double x, double y) {
        double s = units == Units.POINTS ? letterbox.contentScale() : 1.0;
        return new double[]{(x * s - vpX) / vpScale, (y * s - vpY) / vpScale};
    }

    /**
     * Speist ein Rohereignis ein.
     *
     * @param raw Rohereignis
     * @return {@code false}, wenn es verworfen wurde (11. Finger, MOVE/UP ohne DOWN)
     */
    public boolean submit(RawPointer raw) {
        Objects.requireNonNull(raw, "raw");
        if (raw.kind() == PointerKind.TRACKPAD) {
            throw new IllegalArgumentException("Trackpad liefert Gesten: submitGesture verwenden");
        }
        if (raw.kind() == PointerKind.MOUSE) {
            return submitMouse(raw);
        }
        long key = ((long) raw.kind().ordinal() << 32) | (raw.nativeId() & 0xFFFFFFFFL);
        Contact c = contacts.get(key);
        if (raw.kind() == PointerKind.TOUCH && isRejectedTouch(raw, c)) {
            if (c != null) {
                emit(c, raw, Phase.CANCEL);
                contacts.remove(key);
            } else if (raw.phase() == Phase.DOWN) {
                rejectedContacts++;
            }
            return false;
        }
        switch (raw.phase()) {
            case HOVER -> {
                if (raw.kind() != PointerKind.PEN) {
                    return false;
                }
                if (c == null) {
                    c = new Contact(nextId++);
                    contacts.put(key, c);
                }
                emit(c, raw, Phase.HOVER);
                return true;
            }
            case DOWN -> {
                if (c != null && c.last.phase() != Phase.HOVER) {
                    emit(c, raw, Phase.CANCEL);
                    contacts.remove(key);
                    c = null;
                }
                if (raw.kind() == PointerKind.TOUCH && c == null && touchCount() >= MAX_TOUCH_CONTACTS) {
                    rejectedContacts++;
                    return false;
                }
                if (c == null) {
                    c = new Contact(nextId++);
                    contacts.put(key, c);
                }
                emit(c, raw, Phase.DOWN);
                return true;
            }
            case MOVE -> {
                if (c == null || c.last.phase() == Phase.HOVER) {
                    return false;
                }
                emit(c, raw, Phase.MOVE);
                return true;
            }
            default -> {
                if (c == null) {
                    return false;
                }
                emit(c, raw, raw.phase());
                contacts.remove(key);
                return true;
            }
        }
    }

    /** Handballen (jederzeit) und neue Randberührungen bei aktivem Stift. */
    private boolean isRejectedTouch(RawPointer raw, Contact existing) {
        double scale = units == Units.POINTS ? letterbox.contentScale() : 1.0;
        if (raw.majorAxis() * scale / vpScale > PALM_MAJOR_AXIS) {
            return true;
        }
        if (existing != null || contacts.values().stream().noneMatch(c -> c.last.kind() == PointerKind.PEN)) {
            return false;
        }
        double[] p = toLogical(raw.x(), raw.y());
        return p[0] < EDGE_MARGIN || p[1] < EDGE_MARGIN
                || p[0] > letterbox.logicalWidth() - EDGE_MARGIN || p[1] > letterbox.logicalHeight() - EDGE_MARGIN;
    }

    private boolean submitMouse(RawPointer raw) {
        if (mousePointerId == 0) {
            mousePointerId = nextId++;
        }
        Phase phase = raw.phase();
        if (phase == Phase.MOVE && raw.buttons() == 0) {
            phase = Phase.HOVER;
        }
        pending.add(event(mousePointerId, raw, phase));
        return true;
    }

    /**
     * Speist ein Trackpad-Gesten-Update ein ({@code DOWN} beginnt, {@code MOVE} aktualisiert, {@code UP} beendet).
     *
     * @param type           Gestenart
     * @param phase          Phase
     * @param x              Fokuspunkt X in {@link Units}
     * @param y              Fokuspunkt Y in {@link Units}
     * @param panX           Verschiebung X in {@link Units}
     * @param panY           Verschiebung Y in {@link Units}
     * @param scale          relativer Zoomfaktor
     * @param rotationDeg    Rotation in Grad
     * @param timestampNanos Zeitstempel
     * @return {@code false}, wenn Update/Ende ohne Beginn
     */
    public boolean submitGesture(GestureType type, Phase phase, float x, float y, float panX, float panY,
                                 float scale, float rotationDeg, long timestampNanos) {
        Long id = activeGestures.get(type);
        if (phase == Phase.DOWN) {
            id = nextId++;
            activeGestures.put(type, id);
        } else if (id == null) {
            return false;
        }
        double s = units == Units.POINTS ? letterbox.contentScale() : 1.0;
        double[] p = toLogical(x, y);
        pendingGestures.add(new GestureEvent(id, type, phase, (float) p[0], (float) p[1],
                (float) (panX * s / vpScale), (float) (panY * s / vpScale), scale, rotationDeg, timestampNanos));
        if (phase == Phase.UP || phase == Phase.CANCEL) {
            activeGestures.remove(type);
        }
        return true;
    }

    /**
     * Holt alle seit dem letzten Aufruf gesammelten Ereignisse als Frame ab.
     *
     * @return Frame
     */
    public PointerFrame drainFrame() {
        List<PointerEvent> active = new ArrayList<>();
        for (Contact c : contacts.values()) {
            if (c.last.phase() != Phase.HOVER) {
                active.add(c.last);
            }
        }
        active.sort((a, b) -> Long.compare(a.pointerId(), b.pointerId()));
        PointerFrame f = new PointerFrame(frameIndex++, pending, pendingGestures, active);
        pending.clear();
        pendingGestures.clear();
        return f;
    }

    /**
     * Überführt die Touch-Kontakte eines {@link PointerFrame}s in ein {@link TouchGestureRecognizer.TouchFrame}.
     *
     * @param frame abgeholter Pointer-Frame
     * @return Touch-Frame für {@link TouchGestureRecognizer}
     */
    public static TouchGestureRecognizer.TouchFrame toTouchFrame(PointerFrame frame) {
        Objects.requireNonNull(frame, "frame");
        List<TouchGestureRecognizer.TouchPoint> events = new ArrayList<>();
        for (PointerEvent e : frame.events()) {
            if (e.kind() == PointerKind.TOUCH) {
                TouchGestureRecognizer.PointerPhase phase = toTouchPhase(e.phase());
                if (phase != null) {
                    events.add(new TouchGestureRecognizer.TouchPoint(
                            e.pointerId(), phase, e.logicalX(), e.logicalY(), e.timestampNanos()));
                }
            }
        }
        List<TouchGestureRecognizer.TouchPoint> active = new ArrayList<>();
        for (PointerEvent e : frame.active()) {
            if (e.kind() == PointerKind.TOUCH) {
                TouchGestureRecognizer.PointerPhase phase = toTouchPhase(e.phase());
                if (phase != null) {
                    active.add(new TouchGestureRecognizer.TouchPoint(
                            e.pointerId(), phase, e.logicalX(), e.logicalY(), e.timestampNanos()));
                }
            }
        }
        return new TouchGestureRecognizer.TouchFrame(frame.frameIndex(), events, active);
    }

    /**
     * Holt den nächsten Frame ab und wertet seine Touch-Ereignisse direkt im {@link TouchGestureRecognizer} aus.
     *
     * @param recognizer Multi-Touch-Gestenerkenner
     * @return erkannte Gestenereignisse dieses Frames
     */
    public List<TouchGestureRecognizer.GestureEvent> drainFrameTo(TouchGestureRecognizer recognizer) {
        Objects.requireNonNull(recognizer, "recognizer");
        return recognizer.process(toTouchFrame(drainFrame()));
    }

    private static TouchGestureRecognizer.PointerPhase toTouchPhase(Phase phase) {
        return switch (phase) {
            case DOWN -> TouchGestureRecognizer.PointerPhase.DOWN;
            case MOVE -> TouchGestureRecognizer.PointerPhase.MOVE;
            case UP -> TouchGestureRecognizer.PointerPhase.UP;
            case CANCEL -> TouchGestureRecognizer.PointerPhase.CANCEL;
            case HOVER -> null;
        };
    }

    /**
     * Anzahl aktiver Touch-Kontakte.
     *
     * @return Anzahl
     */
    public int touchCount() {
        int n = 0;
        for (Contact c : contacts.values()) {
            if (c.last.kind() == PointerKind.TOUCH) {
                n++;
            }
        }
        return n;
    }

    /**
     * Anzahl wegen des Kontaktlimits verworfener Finger.
     *
     * @return Anzahl
     */
    public int rejectedContacts() {
        return rejectedContacts;
    }

    /**
     * Bricht alle Kontakte und Gesten ab (z. B. Fokusverlust) und erzeugt {@code CANCEL}-Ereignisse.
     *
     * @param timestampNanos Zeitstempel
     */
    public void cancelAll(long timestampNanos) {
        List<Contact> all = new ArrayList<>(contacts.values());
        all.sort((a, b) -> Long.compare(a.pointerId, b.pointerId));
        for (Contact c : all) {
            PointerEvent l = c.last;
            pending.add(new PointerEvent(c.pointerId, l.kind(), Phase.CANCEL, l.nativeId(), l.logicalX(),
                    l.logicalY(), l.insideViewport(), 0.0f, l.tiltX(), l.tiltY(), 0, timestampNanos));
        }
        contacts.clear();
        for (Map.Entry<GestureType, Long> g : activeGestures.entrySet()) {
            pendingGestures.add(new GestureEvent(g.getValue(), g.getKey(), Phase.CANCEL, 0, 0, 0, 0, 1, 0,
                    timestampNanos));
        }
        activeGestures.clear();
    }

    private void emit(Contact c, RawPointer raw, Phase phase) {
        PointerEvent e = event(c.pointerId, raw, phase);
        c.last = e;
        pending.add(e);
    }

    private PointerEvent event(long id, RawPointer raw, Phase phase) {
        double[] p = toLogical(raw.x(), raw.y());
        boolean inside = p[0] >= 0 && p[1] >= 0 && p[0] <= letterbox.logicalWidth()
                && p[1] <= letterbox.logicalHeight();
        float pressure = Math.max(0.0f, Math.min(1.0f, raw.pressure()));
        return new PointerEvent(id, raw.kind(), phase, raw.nativeId(), (float) p[0], (float) p[1], inside,
                pressure, raw.tiltX(), raw.tiltY(), raw.buttons(), raw.timestampNanos());
    }
}
