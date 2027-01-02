package de.swfdtf.gameplay;

import java.util.Objects;

/**
 * Dynamische Shared-Camera mit weichem Auto-Split-Übergang im Co-op ({@code #3064}, {@code COOP_LOCAL_ONLINE}):
 * führt nahe Koop-Spieler in einer gemeinsamen Kamera zusammen (mit dynamischem Herauszoomen bei wachsendem
 * Abstand) und schaltet ab der Eintrittsschwelle weich in den Splitscreen über {@link CoopSplitScreenDirector}
 * um. Ein explizites Hysterese-Band {@code [splitExitDistance, splitEnterDistance]} verhindert Flackern zwischen
 * Einzel- und Splitscreen an der Grenzdistanz.
 */
public final class AdaptiveCoopCamera {

    /** Aktiver Darstellungsmodus der Koop-Kamera. */
    public enum Mode {
        /** Beide Spieler teilen sich eine gemeinsame Kamera. */
        SHARED,
        /** Beide Spieler erhalten eigene Splitscreen-Viewports. */
        SPLITSCREEN
    }

    /**
     * Konfiguration der Kamera-Zoomkurve und Hysterese-Schwellwerte.
     *
     * @param zoomStartDistance         Abstand, ab dem die Shared-Camera herauszoomt ({@code >= 0})
     * @param splitExitDistance         Abstand, unterhalb dessen vom Splitscreen zurückgewechselt wird
     *                                  ({@code > zoomStartDistance})
     * @param splitEnterDistance        Abstand, ab dem in den Splitscreen gewechselt wird
     *                                  ({@code > splitExitDistance})
     * @param minZoom                   kleinster Shared-Zoom vor dem Split ({@code > 0})
     * @param maxZoom                   größter Zoom bei nahen Spielern ({@code >= minZoom})
     * @param transitionDurationSeconds Dauer der weichen Überblendung in Sekunden ({@code > 0})
     */
    public record Config(
            double zoomStartDistance,
            double splitExitDistance,
            double splitEnterDistance,
            double minZoom,
            double maxZoom,
            double transitionDurationSeconds
    ) {
        /** Prüft die Schwellwerte und Zoomgrenzen. */
        public Config {
            if (!Double.isFinite(zoomStartDistance) || zoomStartDistance < 0.0) {
                throw new IllegalArgumentException("zoomStartDistance < 0: " + zoomStartDistance);
            }
            if (!Double.isFinite(splitExitDistance) || splitExitDistance <= zoomStartDistance) {
                throw new IllegalArgumentException("splitExitDistance muss > zoomStartDistance sein");
            }
            if (!Double.isFinite(splitEnterDistance) || splitEnterDistance <= splitExitDistance) {
                throw new IllegalArgumentException("splitEnterDistance muss > splitExitDistance sein (Hysterese)");
            }
            if (!(minZoom > 0.0) || !(maxZoom >= minZoom)) {
                throw new IllegalArgumentException("Ungültiger Zoombereich: " + minZoom + ".." + maxZoom);
            }
            if (!Double.isFinite(transitionDurationSeconds) || transitionDurationSeconds <= 0.0) {
                throw new IllegalArgumentException("transitionDurationSeconds muss > 0 sein");
            }
        }

        /**
         * Standardkonfiguration für 1920×1080-Koop-Arenen mit 120-Pixel-Hystereseband.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(180.0, 480.0, 600.0, 0.55, 1.0, 0.35);
        }
    }

    /**
     * Berechneter Kamerazustand eines Frames.
     *
     * @param mode             aktueller Modus ({@link Mode#SHARED} oder {@link Mode#SPLITSCREEN})
     * @param distance         euklidischer Abstand beider Spieler in Weltkoordinaten
     * @param splitWeight      linearer Übergangsfortschritt ({@code 0.0} = Shared, {@code 1.0} = Splitscreen)
     * @param blendFactor      geglätteter Smoothstep-Übergangsfaktor ({@code 0.0..1.0})
     * @param sharedX          Mittelpunkt-X der gemeinsamen Kamera
     * @param sharedY          Mittelpunkt-Y der gemeinsamen Kamera
     * @param sharedZoom       Zoomfaktor der gemeinsamen Kamera
     * @param splitOrientation aktuelle Teilungsrichtung des {@link CoopSplitScreenDirector}
     * @param modeSwitchCount  Gesamtzahl der Moduswechsel seit Erzeugung/Reset
     */
    public record FrameState(
            Mode mode,
            double distance,
            double splitWeight,
            double blendFactor,
            double sharedX,
            double sharedY,
            double sharedZoom,
            CoopSplitScreenDirector.Split splitOrientation,
            int modeSwitchCount
    ) {
    }

    private final CoopSplitScreenDirector director;
    private final Config config;
    private final Camera2D sharedCamera = new Camera2D();
    private Mode mode = Mode.SHARED;
    private double splitWeight;
    private double lastDistance;
    private int modeSwitchCount;

    /**
     * Erzeugt eine adaptive Koop-Kamera mit Standardkonfiguration.
     *
     * @param director zugeordneter Splitscreen-Director
     */
    public AdaptiveCoopCamera(CoopSplitScreenDirector director) {
        this(director, Config.defaults());
    }

    /**
     * Erzeugt eine adaptive Koop-Kamera mit eigener Konfiguration.
     *
     * @param director zugeordneter Splitscreen-Director
     * @param config   Hysterese- und Zoomkonfiguration
     */
    public AdaptiveCoopCamera(CoopSplitScreenDirector director, Config config) {
        this.director = Objects.requireNonNull(director, "director");
        this.config = Objects.requireNonNull(config, "config");
        this.sharedCamera.setZoom(config.maxZoom());
    }

    /**
     * Aktualisiert gemeinsame Kamera, Hysterese-Modus, weiche Split-Überblendung und Einzelkameras.
     *
     * @param x1 Spieler 1, Welt-X
     * @param y1 Spieler 1, Welt-Y
     * @param x2 Spieler 2, Welt-X
     * @param y2 Spieler 2, Welt-Y
     * @param dt Zeitschritt in Sekunden ({@code >= 0})
     * @return aktueller Frame-Zustand
     */
    public FrameState update(double x1, double y1, double x2, double y2, double dt) {
        if (!Double.isFinite(dt) || dt < 0.0) {
            throw new IllegalArgumentException("dt muss >= 0 sein: " + dt);
        }
        double distance = Math.hypot(x2 - x1, y2 - y1);
        this.lastDistance = distance;

        if (mode == Mode.SHARED && distance >= config.splitEnterDistance()) {
            mode = Mode.SPLITSCREEN;
            modeSwitchCount++;
        } else if (mode == Mode.SPLITSCREEN && distance <= config.splitExitDistance()) {
            mode = Mode.SHARED;
            modeSwitchCount++;
        }

        double targetWeight = mode == Mode.SPLITSCREEN ? 1.0 : 0.0;
        double step = dt / config.transitionDurationSeconds();
        if (splitWeight < targetWeight) {
            splitWeight = Math.min(targetWeight, splitWeight + step);
        } else if (splitWeight > targetWeight) {
            splitWeight = Math.max(targetWeight, splitWeight - step);
        }
        double blend = smoothstep(splitWeight);

        double midX = (x1 + x2) * 0.5;
        double midY = (y1 + y2) * 0.5;
        double sharedZoom = computeSharedZoom(distance);
        sharedCamera.lookAt(midX, midY);
        sharedCamera.setZoom(sharedZoom);

        director.follow(x1, y1, x2, y2);
        double playerZoom = sharedZoom + (config.maxZoom() - sharedZoom) * blend;
        director.camera(CoopSplitScreenDirector.Player.ONE).setZoom(playerZoom);
        director.camera(CoopSplitScreenDirector.Player.TWO).setZoom(playerZoom);

        return new FrameState(mode, distance, splitWeight, blend, midX, midY, sharedZoom,
                director.split(), modeSwitchCount);
    }

    /**
     * Liefert die gemeinsame Kamera.
     *
     * @return gemeinsame Kamera
     */
    public Camera2D sharedCamera() {
        return sharedCamera;
    }

    /**
     * Liefert den eingebundenen {@link CoopSplitScreenDirector}.
     *
     * @return Splitscreen-Director
     */
    public CoopSplitScreenDirector director() {
        return director;
    }

    /**
     * Liefert die aktive Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    /**
     * Liefert den aktuellen Modus.
     *
     * @return Modus
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Liefert den aktuellen Überblendfortschritt ({@code 0.0..1.0}).
     *
     * @return Gewicht
     */
    public double splitWeight() {
        return splitWeight;
    }

    /**
     * Liefert den zuletzt gemessenen Spielerabstand.
     *
     * @return Abstand
     */
    public double lastDistance() {
        return lastDistance;
    }

    /**
     * Liefert die Anzahl der Moduswechsel.
     *
     * @return Wechselzähler
     */
    public int modeSwitchCount() {
        return modeSwitchCount;
    }

    /**
     * Setzt Modus, Übergangsgewicht und Wechselzähler zurück.
     */
    public void reset() {
        mode = Mode.SHARED;
        splitWeight = 0.0;
        lastDistance = 0.0;
        modeSwitchCount = 0;
        sharedCamera.setZoom(config.maxZoom());
    }

    private double computeSharedZoom(double distance) {
        if (distance <= config.zoomStartDistance()) {
            return config.maxZoom();
        }
        if (distance >= config.splitEnterDistance()) {
            return config.minZoom();
        }
        double t = (distance - config.zoomStartDistance())
                / (config.splitEnterDistance() - config.zoomStartDistance());
        return config.maxZoom() - t * (config.maxZoom() - config.minZoom());
    }

    private static double smoothstep(double t) {
        double c = Math.clamp(t, 0.0, 1.0);
        return c * c * (3.0 - 2.0 * c);
    }
}
