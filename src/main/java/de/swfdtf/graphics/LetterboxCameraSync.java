package de.swfdtf.graphics;

import de.swfdtf.math.Rect2f;

import java.util.Objects;

/**
 * Koppelt Kinobalken ({@code #1765}) an VirtualCamera-Übergänge: Ein Shot startet Kamerafahrt und Balkenanimation
 * mit derselben Dauer. Dialog-Anker und Skip-Button liegen immer im Bereich zwischen den Balken.
 */
public final class LetterboxCameraSync {

    /** Logische Breite des Referenz-Viewports in Pixeln. */
    public static final float LOGICAL_WIDTH = 1920.0f;

    /** Logische Höhe des Referenz-Viewports in Pixeln. */
    public static final float LOGICAL_HEIGHT = 1080.0f;

    /** Seitenverhältnis des Kinoformats 2.39:1. */
    public static final double CINEMASCOPE_RATIO = 2.39;

    /** Balkenhöhe oben und unten für 2.39:1 bei 1920x1080 in logischen Pixeln. */
    public static final float CINEMASCOPE_BAR_HEIGHT =
            (float) ((LOGICAL_HEIGHT - LOGICAL_WIDTH / CINEMASCOPE_RATIO) / 2.0);

    /** Abstand der Textbox und des Skip-Buttons zum unteren Balken in logischen Pixeln. */
    public static final float SAFE_MARGIN = 16.0f;

    private final CinematicLetterboxController letterbox;
    private final CameraDirectorPresets camera;

    /**
     * Erzeugt die Kopplung um vorhandene Balken- und Kamera-Controller.
     *
     * @param letterbox Balken-Controller
     * @param camera    Kamera-Director
     * @throws NullPointerException wenn ein Argument {@code null} ist
     */
    public LetterboxCameraSync(CinematicLetterboxController letterbox, CameraDirectorPresets camera) {
        this.letterbox = Objects.requireNonNull(letterbox, "letterbox");
        this.camera = Objects.requireNonNull(camera, "camera");
    }

    /**
     * Startet einen Shot: Kamera fährt zum Ziel und die Balken fahren ins 2.39:1-Format, beide über {@code seconds}.
     *
     * @param target  Kamerazustand am Ende des Übergangs
     * @param seconds Dauer des Übergangs in Sekunden ({@code >= 0})
     * @throws IllegalArgumentException wenn {@code seconds} negativ oder nicht endlich ist
     */
    public void startShot(CameraDirectorPresets.CameraState target, double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0.0) {
            throw new IllegalArgumentException("seconds must be finite and >= 0.0, was: " + seconds);
        }
        camera.transitionTo(target, seconds);
        letterbox.engage(CINEMASCOPE_BAR_HEIGHT, seconds);
    }

    /**
     * Treibt Kamera und Balken um {@code deltaSeconds} voran.
     *
     * @param deltaSeconds Zeitschritt in Sekunden
     */
    public void update(double deltaSeconds) {
        camera.update(deltaSeconds);
        letterbox.update(deltaSeconds);
    }

    /**
     * Berechnet die Textbox-Fläche am unteren Rand des freien Bereichs zwischen den aktuellen Balken.
     *
     * @param boxHeight gewünschte Höhe der Textbox in logischen Pixeln
     * @return Rechteck der Textbox; liegt vollständig zwischen den Balken, falls sie hineinpasst
     */
    public Rect2f textBoxRect(float boxHeight) {
        float bar = letterbox.getCurrentBarHeight();
        float bottomEdge = LOGICAL_HEIGHT - bar - SAFE_MARGIN;
        float top = Math.max(bar + SAFE_MARGIN, bottomEdge - boxHeight);
        return new Rect2f(SAFE_MARGIN, top, LOGICAL_WIDTH - 2.0f * SAFE_MARGIN, bottomEdge - top);
    }

    /**
     * Berechnet die Skip-Button-Fläche in der oberen rechten Ecke des freien Bereichs.
     *
     * @param size Kantenlänge des quadratischen Buttons in logischen Pixeln
     * @return Rechteck des Skip-Buttons
     */
    public Rect2f skipButtonRect(float size) {
        float bar = letterbox.getCurrentBarHeight();
        float y = Math.max(bar + SAFE_MARGIN, 0.0f);
        return new Rect2f(LOGICAL_WIDTH - SAFE_MARGIN - size, y, size, size);
    }

    /**
     * Liefert den aktuell gültigen Balken-Controller.
     *
     * @return Balken-Controller
     */
    public CinematicLetterboxController letterbox() {
        return letterbox;
    }
}
