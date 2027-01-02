package de.swfdtf.core;

import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Dwell-Click- und Fixations-Aktivierungs-Engine für Blick- bzw. Verweilsteuerung ({@code #2447}).
 *
 * <p>Verbleibt der Zeiger/Blickpunkt mindestens {@code dwellSeconds} ({@code 0.3..2.5 s}) innerhalb eines
 * Stabilitätsradius ({@code 12..40 px}), wird abhängig vom Modus ein {@link PointerClick} (Linksklick,
 * Rechtsklick oder Drag-Start/-Ende) ausgelöst und unmittelbar durch eine Cooldown-Sperre (sowie optionales
 * Verlassen des Fixationsradius) gegen Mehrfachauslösung geschützt.</p>
 */
public final class DwellClickController {

    /** Minimal zulässige Verweildauer in Sekunden. */
    public static final double MIN_DWELL_SECONDS = 0.3;
    /** Maximal zulässige Verweildauer in Sekunden. */
    public static final double MAX_DWELL_SECONDS = 2.5;
    /** Standard-Verweildauer in Sekunden (800 ms). */
    public static final double DEFAULT_DWELL_SECONDS = 0.8;

    /** Minimal zulässiger Stabilitätsradius in logischen Pixeln. */
    public static final float MIN_STABILITY_RADIUS_PX = 12.0f;
    /** Maximal zulässiger Stabilitätsradius in logischen Pixeln. */
    public static final float MAX_STABILITY_RADIUS_PX = 40.0f;
    /** Standard-Stabilitätsradius in logischen Pixeln. */
    public static final float DEFAULT_STABILITY_RADIUS_PX = 20.0f;
    /** Standard-Cooldown nach einem ausgelösten Klick in Sekunden. */
    public static final double DEFAULT_COOLDOWN_SECONDS = 0.5;

    /**
     * Aktionsmodus bei Ablauf der Verweildauer.
     */
    public enum DwellMode {
        /** Normaler primärer Linksklick. */
        LEFT_CLICK,
        /** Sekundärer Rechtsklick (Kontextmenü). */
        RIGHT_CLICK,
        /** Umschalten zwischen Drag-Start und Drag-Ende. */
        DRAG
    }

    /**
     * Konkrete Klickart eines ausgelösten {@link PointerClick}.
     */
    public enum ClickKind {
        /** Primärer Mausklick. */
        LEFT_CLICK,
        /** Sekundärer Mausklick. */
        RIGHT_CLICK,
        /** Beginn eines Drag-Vorgangs (Maustaste gedrückt halten). */
        DRAG_START,
        /** Abschluss eines Drag-Vorgangs (Maustaste loslassen). */
        DRAG_END
    }

    /**
     * Ausgelöstes Pointer-Aktivierungsereignis.
     *
     * @param x              logische X-Koordinate des Klicks
     * @param y              logische Y-Koordinate des Klicks
     * @param button         GLFW-Maustasten-Code ({@code 0} = links, {@code 1} = rechts)
     * @param kind           konkrete Aktionsart
     * @param timestampNanos Zeitstempel der Auslösung in ns
     */
    public record PointerClick(float x, float y, int button, ClickKind kind, long timestampNanos) {
    }

    private double dwellSeconds;
    private float stabilityRadiusPx;
    private double cooldownSeconds;
    private DwellMode mode = DwellMode.LEFT_CLICK;
    private Rect2f restZone;
    private BiPredicate<Float, Float> target;
    private boolean sceneAdvanceDwell;
    private boolean requireExitToRearm = true;
    private LongSupplier nanoClock = System::nanoTime;
    private Consumer<PointerClick> clickListener;

    private boolean hasAnchor;
    private float anchorX;
    private float anchorY;
    private float lastGazeX;
    private float lastGazeY;
    private double dwellElapsedSeconds;
    private double cooldownRemainingSeconds;
    private boolean waitingForExit;
    private float lockedCenterX;
    private float lockedCenterY;
    private boolean dragging;
    private long emittedCount;

    /** Erzeugt einen Controller mit Standardwerten (0,8 s Verweilzeit, 20 px Radius, 0,5 s Cooldown). */
    public DwellClickController() {
        this(DEFAULT_DWELL_SECONDS, DEFAULT_STABILITY_RADIUS_PX, DEFAULT_COOLDOWN_SECONDS);
    }

    /**
     * Erzeugt einen konfigurierbaren Dwell-Click-Controller.
     *
     * @param dwellSeconds      Verweildauer in {@code [0.3..2.5]} s
     * @param stabilityRadiusPx Stabilitätsradius in {@code [12..40]} px
     * @param cooldownSeconds   Cooldown-Sperrzeit nach Auslösung in s ({@code >= 0})
     */
    public DwellClickController(double dwellSeconds, float stabilityRadiusPx, double cooldownSeconds) {
        setDwellSeconds(dwellSeconds);
        setStabilityRadiusPx(stabilityRadiusPx);
        setCooldownSeconds(cooldownSeconds);
    }

    /**
     * Verarbeitet eine neue Blick-/Pointer-Position über {@code dtSeconds} und liefert ggf. einen
     * ausgelösten {@link PointerClick}.
     *
     * @param gazeX     aktuelle logische X-Koordinate
     * @param gazeY     aktuelle logische Y-Koordinate
     * @param dtSeconds verstrichene Zeit in Sekunden ({@code >= 0})
     * @return ausgelöster Klick oder leer
     */
    public Optional<PointerClick> update(float gazeX, float gazeY, double dtSeconds) {
        return update(gazeX, gazeY, dtSeconds, nanoClock.getAsLong());
    }

    /**
     * Verarbeitet eine neue Blick-/Pointer-Position mit explizitem Zeitstempel.
     *
     * @param gazeX          aktuelle logische X-Koordinate
     * @param gazeY          aktuelle logische Y-Koordinate
     * @param dtSeconds      verstrichene Zeit in Sekunden ({@code >= 0})
     * @param timestampNanos Zeitstempel in Nanosekunden
     * @return ausgelöster Klick oder leer
     */
    public Optional<PointerClick> update(float gazeX, float gazeY, double dtSeconds, long timestampNanos) {
        if (restZone != null && restZone.contains(gazeX, gazeY)) {
            gazeLost();
            return Optional.empty();
        }
        if (target != null && !sceneAdvanceDwell && !target.test(gazeX, gazeY)) {
            return Optional.empty();
        }
        if (!Float.isFinite(gazeX) || !Float.isFinite(gazeY)
                || !Double.isFinite(dtSeconds) || dtSeconds < 0.0) {
            throw new IllegalArgumentException("Ungültige Blick- oder Zeitparameter");
        }
        this.lastGazeX = gazeX;
        this.lastGazeY = gazeY;

        if (cooldownRemainingSeconds > 0.0) {
            cooldownRemainingSeconds = Math.max(0.0, cooldownRemainingSeconds - dtSeconds);
        }

        if (waitingForExit) {
            if (distance(gazeX, gazeY, lockedCenterX, lockedCenterY) <= stabilityRadiusPx) {
                return Optional.empty();
            }
            waitingForExit = false;
            hasAnchor = false;
            dwellElapsedSeconds = 0.0;
        }

        if (cooldownRemainingSeconds > 0.0) {
            return Optional.empty();
        }

        if (!hasAnchor) {
            anchorX = gazeX;
            anchorY = gazeY;
            hasAnchor = true;
            dwellElapsedSeconds = 0.0;
        } else if (distance(gazeX, gazeY, anchorX, anchorY) > stabilityRadiusPx) {
            anchorX = gazeX;
            anchorY = gazeY;
            dwellElapsedSeconds = 0.0;
            return Optional.empty();
        }

        dwellElapsedSeconds += dtSeconds;
        if (dwellElapsedSeconds + 1e-9 < dwellSeconds) {
            return Optional.empty();
        }

        ClickKind kind;
        int button;
        switch (mode) {
            case LEFT_CLICK -> {
                kind = ClickKind.LEFT_CLICK;
                button = GLFW.GLFW_MOUSE_BUTTON_LEFT;
            }
            case RIGHT_CLICK -> {
                kind = ClickKind.RIGHT_CLICK;
                button = GLFW.GLFW_MOUSE_BUTTON_RIGHT;
            }
            case DRAG -> {
                if (!dragging) {
                    dragging = true;
                    kind = ClickKind.DRAG_START;
                } else {
                    dragging = false;
                    kind = ClickKind.DRAG_END;
                }
                button = GLFW.GLFW_MOUSE_BUTTON_LEFT;
            }
            default -> throw new IllegalStateException("Unbekannter Modus: " + mode);
        }

        PointerClick click = new PointerClick(gazeX, gazeY, button, kind, timestampNanos);
        emittedCount++;
        dwellElapsedSeconds = 0.0;
        hasAnchor = false;
        cooldownRemainingSeconds = cooldownSeconds;
        lockedCenterX = gazeX;
        lockedCenterY = gazeY;
        waitingForExit = requireExitToRearm;

        if (clickListener != null) {
            clickListener.accept(click);
        }
        return Optional.of(click);
    }

    /**
     * Überträgt einen ausgelösten {@link PointerClick} direkt auf einen {@link InputManager}.
     *
     * @param input Ziel-{@link InputManager}
     * @param click ausgelöstes Ereignis
     */
    public static void applyToInputManager(InputManager input, PointerClick click) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(click, "click");
        input.onCursorPos(click.x(), click.y());
        switch (click.kind()) {
            case LEFT_CLICK, RIGHT_CLICK -> {
                input.onMouseButtonWithTimestampNanos(
                        click.button(), GLFW.GLFW_PRESS, 0, click.timestampNanos());
                input.onMouseButtonWithTimestampNanos(
                        click.button(), GLFW.GLFW_RELEASE, 0, click.timestampNanos() + 1L);
            }
            case DRAG_START -> input.onMouseButtonWithTimestampNanos(
                    click.button(), GLFW.GLFW_PRESS, 0, click.timestampNanos());
            case DRAG_END -> input.onMouseButtonWithTimestampNanos(
                    click.button(), GLFW.GLFW_RELEASE, 0, click.timestampNanos());
        }
    }

    /**
     * Legt eine Ruhezone fest, in der der Blick nie klickt ({@code #2591}).
     *
     * @param zone Fläche oder {@code null}
     */
    public void setRestZone(Rect2f zone) {
        restZone = zone;
    }

    /**
     * Beschränkt das Verweilen auf bedienbare Flächen ({@code #2474}): Über leerem Hintergrund steht der Ring still.
     *
     * @param hit ob an einer Position etwas anklickbar ist, oder {@code null} für überall
     */
    public void setTargetTest(BiPredicate<Float, Float> hit) {
        target = hit;
    }

    /**
     * Erlaubt das Weiterschalten der Szene durch Verweilen auf dem Hintergrund.
     *
     * @param enabled eingeschaltet
     */
    public void setSceneAdvanceDwell(boolean enabled) {
        sceneAdvanceDwell = enabled;
    }

    /** Meldet Verlust des Blicksignals (bricht laufende Fixation ab, erhält aber aktiven Cooldown). */
    public void gazeLost() {
        hasAnchor = false;
        dwellElapsedSeconds = 0.0;
    }

    /** Setzt Fixation, Cooldown und Drag-Status vollständig zurück. */
    public void reset() {
        hasAnchor = false;
        dwellElapsedSeconds = 0.0;
        cooldownRemainingSeconds = 0.0;
        waitingForExit = false;
        dragging = false;
    }

    private static double distance(float x1, float y1, float x2, float y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }

    /**
     * Normierter Verweilfortschritt in {@code [0, 1]}.
     *
     * @return Fortschritt
     */
    public double dwellProgress() {
        return Math.min(1.0, Math.max(0.0, dwellElapsedSeconds / dwellSeconds));
    }

    /**
     * Ob eine Cooldown- oder Exit-Sperre aktuell einen erneuten Klick blockiert.
     *
     * @return {@code true}, wenn Sperre aktiv
     */
    public boolean isCooldownActive() {
        return cooldownRemainingSeconds > 0.0 || waitingForExit;
    }

    /**
     * Verbleibende Cooldown-Zeit in Sekunden.
     *
     * @return Restzeit in s
     */
    public double cooldownRemainingSeconds() {
        return cooldownRemainingSeconds;
    }

    /**
     * Ob sich der Controller im aktiven Drag-Zustand befindet.
     *
     * @return {@code true} nach {@code DRAG_START} bis {@code DRAG_END}
     */
    public boolean isDragging() {
        return dragging;
    }

    /**
     * Gesamtzahl bisher ausgelöster Klicks.
     *
     * @return Zähler
     */
    public long emittedCount() {
        return emittedCount;
    }

    /**
     * Konfigurierte Verweildauer in Sekunden.
     *
     * @return Verweildauer
     */
    public double getDwellSeconds() {
        return dwellSeconds;
    }

    /**
     * Setzt die Verweildauer in Sekunden ({@code 0.3..2.5}).
     *
     * @param dwellSeconds Verweildauer
     */
    public void setDwellSeconds(double dwellSeconds) {
        if (!Double.isFinite(dwellSeconds)
                || dwellSeconds < MIN_DWELL_SECONDS || dwellSeconds > MAX_DWELL_SECONDS) {
            throw new IllegalArgumentException(
                    "dwellSeconds muss in [0.3..2.5] liegen: " + dwellSeconds);
        }
        this.dwellSeconds = dwellSeconds;
    }

    /**
     * Konfigurierter Stabilitätsradius in logischen Pixeln.
     *
     * @return Radius
     */
    public float getStabilityRadiusPx() {
        return stabilityRadiusPx;
    }

    /**
     * Setzt den Stabilitätsradius in logischen Pixeln ({@code 12..40}).
     *
     * @param stabilityRadiusPx Radius in px
     */
    public void setStabilityRadiusPx(float stabilityRadiusPx) {
        if (!Float.isFinite(stabilityRadiusPx)
                || stabilityRadiusPx < MIN_STABILITY_RADIUS_PX
                || stabilityRadiusPx > MAX_STABILITY_RADIUS_PX) {
            throw new IllegalArgumentException(
                    "stabilityRadiusPx muss in [12..40] liegen: " + stabilityRadiusPx);
        }
        this.stabilityRadiusPx = stabilityRadiusPx;
    }

    /**
     * Konfigurierte Cooldown-Dauer in Sekunden.
     *
     * @return Cooldown in s
     */
    public double getCooldownSeconds() {
        return cooldownSeconds;
    }

    /**
     * Setzt die Cooldown-Dauer in Sekunden ({@code >= 0}).
     *
     * @param cooldownSeconds Cooldown in s
     */
    public void setCooldownSeconds(double cooldownSeconds) {
        if (!Double.isFinite(cooldownSeconds) || cooldownSeconds < 0.0) {
            throw new IllegalArgumentException("cooldownSeconds muss >= 0 sein: " + cooldownSeconds);
        }
        this.cooldownSeconds = cooldownSeconds;
    }

    /**
     * Aktiver Klickmodus.
     *
     * @return Modus
     */
    public DwellMode getMode() {
        return mode;
    }

    /**
     * Setzt den Klickmodus ({@link DwellMode#LEFT_CLICK}, {@link DwellMode#RIGHT_CLICK}, {@link DwellMode#DRAG}).
     *
     * @param mode neuer Modus
     */
    public void setMode(DwellMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    /**
     * Ob nach einem Klick der Stabilitätsradius verlassen werden muss, bevor erneut ausgelöst wird.
     *
     * @return {@code true}, wenn Exit-Rearm aktiv
     */
    public boolean isRequireExitToRearm() {
        return requireExitToRearm;
    }

    /**
     * Konfiguriert, ob der Punkt zum erneuten Scharfschalten verlassen werden muss.
     *
     * @param requireExitToRearm {@code true} für Exit-Sperre
     */
    public void setRequireExitToRearm(boolean requireExitToRearm) {
        this.requireExitToRearm = requireExitToRearm;
    }

    /**
     * Registriert einen Listener für ausgelöste Klicks.
     *
     * @param clickListener Listener oder {@code null}
     */
    public void setClickListener(Consumer<PointerClick> clickListener) {
        this.clickListener = clickListener;
    }

    /**
     * Setzt die Zeitquelle für Zeitstempel.
     *
     * @param nanoClock Zeitquelle in ns
     */
    public void setClock(LongSupplier nanoClock) {
        this.nanoClock = Objects.requireNonNull(nanoClock, "nanoClock");
    }

    /**
     * Letzte gemeldete X-Position.
     *
     * @return X-Koordinate
     */
    public float getLastGazeX() {
        return lastGazeX;
    }

    /**
     * Letzte gemeldete Y-Position.
     *
     * @return Y-Koordinate
     */
    public float getLastGazeY() {
        return lastGazeY;
    }
}
