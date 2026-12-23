package de.swfdtf.graphics;

import de.swfdtf.core.GameClock;

import java.util.Objects;

/**
 * Spieler-Fotomodus: Pause, eingeschränkter Free-Orbit, Blende, Drittel-Raster und Vollauflösungs-Export
 * (Kapitel 4, {@code #1781}).
 *
 * <p>Die Aktivierung friert die echte Simulationsuhr ({@link GameClock}) ein, nicht eine Attrappe. Beim Verlassen
 * wird der vorherige Pausenzustand wiederhergestellt. Die Orbit-Kamera umkreist den Spieler mit begrenztem
 * Neigungswinkel und Abstand. Der Export nutzt immer die volle Renderauflösung und niemals die Viewportgröße,
 * und das HUD ist im Export ausgeschaltet.</p>
 */
public final class PhotoModeController {

    /** Minimaler Neigungswinkel in Radiant, etwa -80 Grad. */
    public static final double MIN_PITCH = Math.toRadians(-80.0);

    /** Maximaler Neigungswinkel in Radiant, etwa 80 Grad. */
    public static final double MAX_PITCH = Math.toRadians(80.0);

    /** Minimaler Orbit-Abstand in Metern. */
    public static final double MIN_RADIUS = 1.0;

    /** Maximaler Orbit-Abstand in Metern. */
    public static final double MAX_RADIUS = 12.0;

    /** Kleinste Blendenzahl (größte Öffnung). */
    public static final double MIN_F_STOP = 1.4;

    /** Größte Blendenzahl (kleinste Öffnung). */
    public static final double MAX_F_STOP = 22.0;

    /**
     * Auftrag für den Foto-Export.
     *
     * @param width  Breite in Pixeln, volle Renderauflösung
     * @param height Höhe in Pixeln, volle Renderauflösung
     * @param hud    {@code true} nur, wenn das HUD im Bild liegen soll; im Fotomodus ist das immer {@code false}
     */
    public record CaptureRequest(int width, int height, boolean hud) {
    }

    private final GameClock clock;
    private boolean active;
    private boolean clockWasPaused;
    private double yaw;
    private double pitch;
    private double radius = 4.0;
    private double fStop = 2.8;

    /**
     * Erzeugt einen Controller für die Simulationsuhr.
     *
     * @param clock echte Simulationsuhr des Spiels
     */
    public PhotoModeController(GameClock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Aktiviert den Fotomodus und friert die Simulationszeit ein. Mehrfache Aufrufe sind folgenlos. */
    public void enter() {
        if (!active) {
            clockWasPaused = clock.isPaused();
            clock.setPaused(true);
            active = true;
        }
    }

    /** Verlässt den Fotomodus und stellt den vorherigen Pausenzustand der Simulationsuhr wieder her. */
    public void exit() {
        if (active) {
            clock.setPaused(clockWasPaused);
            active = false;
        }
    }

    /**
     * Ob der Fotomodus aktiv ist.
     *
     * @return {@code true}, wenn aktiv
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Dreht die Orbit-Kamera. Der Neigungswinkel wird begrenzt, der Gierwinkel umläuft frei.
     *
     * @param yawDelta   Änderung des Gierwinkels in Radiant
     * @param pitchDelta Änderung des Neigungswinkels in Radiant
     */
    public void orbit(double yawDelta, double pitchDelta) {
        if (!active) {
            return;
        }
        yaw = wrapAngle(yaw + yawDelta);
        pitch = clamp(pitch + pitchDelta, MIN_PITCH, MAX_PITCH);
    }

    /**
     * Ändert den Orbit-Abstand, begrenzt auf {@link #MIN_RADIUS} bis {@link #MAX_RADIUS}.
     *
     * @param delta Änderung in Metern
     */
    public void zoom(double delta) {
        if (active) {
            radius = clamp(radius + delta, MIN_RADIUS, MAX_RADIUS);
        }
    }

    /**
     * Setzt die Blendenzahl, begrenzt auf {@link #MIN_F_STOP} bis {@link #MAX_F_STOP}.
     *
     * @param value Blendenzahl
     */
    public void setFStop(double value) {
        fStop = clamp(value, MIN_F_STOP, MAX_F_STOP);
    }

    /**
     * Aktuelle Blendenzahl.
     *
     * @return Blendenzahl
     */
    public double fStop() {
        return fStop;
    }

    /**
     * Position der Kamera relativ zum Spieler (Ursprung am Spieler, Blick zum Spieler).
     *
     * @return {@code {x, y, z}} in Metern
     */
    public double[] orbitOffset() {
        return new double[]{
            radius * Math.cos(pitch) * Math.sin(yaw),
            radius * Math.sin(pitch),
            radius * Math.cos(pitch) * Math.cos(yaw)
        };
    }

    /**
     * Positionen der beiden vertikalen und beiden horizontalen Drittel-Linien in Pixeln.
     *
     * @param width  Bildbreite in Pixeln
     * @param height Bildhöhe in Pixeln
     * @return {@code {x1, x2, y1, y2}}
     */
    public static double[] thirdsGrid(int width, int height) {
        return new double[]{width / 3.0, 2.0 * width / 3.0, height / 3.0, 2.0 * height / 3.0};
    }

    /**
     * Auftrag für den Export. Maßgeblich ist die volle Renderauflösung, die Viewportgröße ist ohne Einfluss.
     *
     * @param renderWidth  volle Renderbreite in Pixeln, positiv
     * @param renderHeight volle Renderhöhe in Pixeln, positiv
     * @return Exportauftrag ohne HUD
     * @throws IllegalArgumentException wenn eine Größe nicht positiv ist
     */
    public static CaptureRequest captureRequest(int renderWidth, int renderHeight) {
        if (renderWidth <= 0 || renderHeight <= 0) {
            throw new IllegalArgumentException("Renderauflösung muss positiv sein");
        }
        return new CaptureRequest(renderWidth, renderHeight, false);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double wrapAngle(double a) {
        double twoPi = 2.0 * Math.PI;
        double r = a % twoPi;
        return r < 0.0 ? r + twoPi : r;
    }
}
