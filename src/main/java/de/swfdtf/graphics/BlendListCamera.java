package de.swfdtf.graphics;

import java.util.List;
import java.util.Objects;

/**
 * BlendList-Kamera ({@code #1665}): spielt eine Liste von Shots mit Haltezeit und Blend-Kurve ab. Der Zustand ergibt
 * sich allein aus der Gesamtzeit, große und kleine Zeitschritte liefern daher dasselbe Ergebnis.
 */
public final class BlendListCamera {

    private static final double EPSILON = 1e-9;

    /**
     * Ein Eintrag der Sequenz.
     *
     * @param camera       Kamera
     * @param hold         Haltezeit in Sekunden
     * @param curve        Kurve der Überblendung vom Vorgänger ({@code CUT} = harter Schnitt)
     * @param blendSeconds Dauer der Überblendung (beim ersten Shot und bei {@code CUT} ohne Wirkung)
     */
    public record Shot(VirtualCamera camera, double hold, CameraBrain.BlendCurve curve, double blendSeconds) {

        /**
         * Validiert den Shot.
         *
         * @param camera       Kamera
         * @param hold         Haltezeit
         * @param curve        Kurve
         * @param blendSeconds Blenddauer
         */
        public Shot {
            Objects.requireNonNull(camera, "camera");
            Objects.requireNonNull(curve, "curve");
            if (!(hold >= 0.0) || !(blendSeconds >= 0.0)) {
                throw new IllegalArgumentException("Zeiten müssen >= 0 sein");
            }
        }
    }

    private final List<Shot> shots;
    private final Runnable onEnd;
    private double time;
    private boolean finished;

    /**
     * Erzeugt die Sequenz.
     *
     * @param shots Shots (mindestens einer)
     * @param onEnd End-Signal, wird genau einmal ausgelöst
     */
    public BlendListCamera(List<Shot> shots, Runnable onEnd) {
        this.shots = List.copyOf(shots);
        this.onEnd = Objects.requireNonNull(onEnd, "onEnd");
        if (this.shots.isEmpty()) {
            throw new IllegalArgumentException("Leere Sequenz");
        }
    }

    /**
     * Gesamtdauer der Sequenz.
     *
     * @return Sekunden
     */
    public double duration() {
        double sum = 0.0;
        for (int i = 0; i < shots.size(); i++) {
            sum += shots.get(i).hold() + blend(i);
        }
        return sum;
    }

    /**
     * Gibt an, ob das Ende erreicht ist.
     *
     * @return {@code true} nach dem End-Signal
     */
    public boolean isFinished() {
        return finished;
    }

    /**
     * Schreitet fort und liefert den Kamerazustand.
     *
     * @param dt Zeitschritt in Sekunden
     * @return Zustand
     */
    public VirtualCamera.State update(double dt) {
        time += Math.max(0.0, dt);
        VirtualCamera.State state = sample(time);
        if (!finished && time >= duration() - EPSILON) {
            finished = true;
            onEnd.run();
        }
        return state;
    }

    private double blend(int index) {
        Shot s = shots.get(index);
        return index == 0 || s.curve() == CameraBrain.BlendCurve.CUT ? 0.0 : s.blendSeconds();
    }

    private VirtualCamera.State sample(double t) {
        double start = 0.0;
        for (int i = 0; i < shots.size(); i++) {
            Shot shot = shots.get(i);
            double blend = blend(i);
            if (t < start + blend - EPSILON) {
                return shots.get(i - 1).camera().state()
                        .blend(shot.camera().state(), shot.curve().apply((t - start) / blend));
            }
            start += blend + shot.hold();
            if (t < start - EPSILON) {
                return shot.camera().state();
            }
        }
        return shots.getLast().camera().state();
    }
}
