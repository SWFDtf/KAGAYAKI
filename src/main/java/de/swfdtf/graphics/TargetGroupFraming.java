package de.swfdtf.graphics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.List;
import java.util.Objects;

/**
 * TargetGroup-Multi-Actor-Kamera-Framing mit dynamischem FOV/Dolly ({@code #1640}).
 *
 * <p>Aus den gewichteten Akteuren ({@link Member}) wird kontinuierlich die gewichtete Bounding-Sphere
 * ({@link #boundingSphere}) gebildet; ihr Mittelpunkt ist der Blickpunkt der Kamera (feste Orientierung, die Kamera
 * sitzt {@code Abstand} hinter dem Mittelpunkt). Die <em>sichtbarkeitsgarantierende</em> Größe wird nicht aus der
 * Kugel geschätzt, sondern exakt je Akteur gelöst: Jeder Akteur samt Radius muss innerhalb des Safe-Frames liegen
 * ({@link Settings#safeFrame()}, z. B. {@code 0,85}), also {@code (|x|+r) / (Tiefe·tan(fov/2)·aspect) ≤ safe} und
 * entsprechend vertikal.</p>
 *
 * <ul>
 *   <li>{@link Mode#DOLLY}: Abstand in {@code [minDistance, maxDistance]} bei festem Basis-FOV; reicht der größte
 *       Abstand nicht, wird zusätzlich das FOV bis {@code maxFov} geweitet.</li>
 *   <li>{@link Mode#FOV}: fester Abstand {@code minDistance}, das FOV wird in {@code [minFov, maxFov]} gelöst.</li>
 * </ul>
 *
 * <p>Vergrößerungen (mehr Abstand, weiteres FOV) werden <em>sofort</em> übernommen, Verkleinerungen mit der
 * Dämpfungszeit {@link Settings#shrinkDamping()} gedämpft, aber nie unter den geforderten Wert; damit bleiben alle
 * Akteure in jedem Tick im Safe-Frame, solange die Grenzen ({@link #saturated()}) nicht erreicht sind.</p>
 */
public final class TargetGroupFraming {

    /** Art der Sichtbarkeitsregelung. */
    public enum Mode {
        /** Abstand regeln (bei Bedarf zusätzlich FOV weiten). */
        DOLLY,
        /** FOV regeln, Abstand fest. */
        FOV
    }

    /**
     * Akteur der Gruppe.
     *
     * @param position Weltposition
     * @param weight   Gewicht für den Blickpunkt ({@code ≥ 0}; die Sichtbarkeit gilt unabhängig vom Gewicht)
     * @param radius   Radius des Akteurs in Metern
     */
    public record Member(Vec3 position, double weight, double radius) {

        /**
         * Prüft die Parameter.
         *
         * @throws IllegalArgumentException bei negativem Gewicht oder Radius
         */
        public Member {
            Objects.requireNonNull(position, "position");
            if (weight < 0.0 || radius < 0.0) {
                throw new IllegalArgumentException("Gewicht und Radius dürfen nicht negativ sein");
            }
        }
    }

    /**
     * Bounding-Sphere der Gruppe.
     *
     * @param center Mittelpunkt (gewichteter Schwerpunkt)
     * @param radius Radius, der alle Akteure samt Radius umschließt
     */
    public record Sphere(Vec3 center, double radius) {
    }

    /**
     * Parameter des Framings.
     *
     * @param mode         Regelung
     * @param rotation     feste Kameraorientierung (blickt entlang lokal {@code −z})
     * @param aspect       Seitenverhältnis
     * @param safeFrame    Anteil des Bildes {@code 0..1}, in dem alle Akteure bleiben (z. B. {@code 0,85})
     * @param minDistance  kleinster Abstand (im {@link Mode#FOV}-Modus der feste Abstand)
     * @param maxDistance  größter Abstand
     * @param baseFov      Basis-FOV in Grad im {@link Mode#DOLLY}-Modus
     * @param minFov       kleinstes FOV in Grad
     * @param maxFov       größtes FOV in Grad
     * @param shrinkDamping Dämpfungszeit in Sekunden beim Verkleinern ({@code 0} = sofort)
     */
    public record Settings(Mode mode, Quat rotation, double aspect, double safeFrame, double minDistance,
                           double maxDistance, double baseFov, double minFov, double maxFov, double shrinkDamping) {

        /**
         * Prüft die Parameter.
         *
         * @throws IllegalArgumentException bei unplausiblen Grenzen
         */
        public Settings {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(rotation, "rotation");
            if (!(aspect > 0.0) || !(safeFrame > 0.0 && safeFrame <= 1.0) || !(minDistance > 0.0)
                    || maxDistance < minDistance || !(minFov > 0.0) || baseFov < minFov || maxFov < baseFov
                    || maxFov >= 179.0 || shrinkDamping < 0.0) {
                throw new IllegalArgumentException("Ungültige Framing-Grenzen");
            }
        }
    }

    private static final double MIN_DEPTH = 0.1;

    private final Settings settings;
    private final double focusAperture;
    private double distance;
    private double fovDegrees;
    private boolean saturated;
    private boolean initialized;
    private boolean depthViolation;

    /**
     * Erzeugt das Framing.
     *
     * @param settings Parameter
     * @param aperture Blendenzahl, die in den Kamerazuständen steht
     */
    public TargetGroupFraming(Settings settings, double aperture) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.focusAperture = aperture;
    }

    /**
     * Berechnet die gewichtete Bounding-Sphere.
     *
     * @param members Akteure (nicht leer)
     * @return Mittelpunkt = gewichteter Schwerpunkt (bei Gesamtgewicht {@code 0} das ungewichtete Mittel), Radius
     *         umschließt alle Akteure samt Radius
     * @throws IllegalArgumentException bei leerer Gruppe
     */
    public static Sphere boundingSphere(List<Member> members) {
        if (members.isEmpty()) {
            throw new IllegalArgumentException("Leere Gruppe");
        }
        double total = 0.0;
        for (Member m : members) {
            total += m.weight();
        }
        Vec3 center = Vec3.ZERO;
        for (Member m : members) {
            double w = total > 0.0 ? m.weight() / total : 1.0 / members.size();
            center = center.addScaled(m.position(), w);
        }
        double radius = 0.0;
        for (Member m : members) {
            radius = Math.max(radius, m.position().sub(center).length() + m.radius());
        }
        return new Sphere(center, radius);
    }

    /**
     * Liefert den aktuellen Abstand Kamera–Blickpunkt.
     *
     * @return Abstand in Metern
     */
    public double distance() {
        return distance;
    }

    /**
     * Liefert das aktuelle FOV.
     *
     * @return vertikales FOV in Grad
     */
    public double fovDegrees() {
        return fovDegrees;
    }

    /**
     * Gibt an, ob die Grenzen für Abstand und FOV erreicht sind und die Gruppe nicht mehr vollständig in den
     * Safe-Frame passt.
     *
     * @return {@code true} bei Sättigung
     */
    public boolean saturated() {
        return saturated;
    }

    /**
     * Führt die Kamera für den aktuellen Zustand der Gruppe nach.
     *
     * @param members Akteure (nicht leer)
     * @param dt      Zeitschritt in Sekunden
     * @return Kamerazustand mit Position, Orientierung, FOV und Fokusabstand
     */
    public VirtualCamera.State update(List<Member> members, double dt) {
        Sphere sphere = boundingSphere(members);
        Quat rot = settings.rotation();
        depthViolation = false;
        double targetDistance;
        if (settings.mode() == Mode.FOV) {
            targetDistance = settings.minDistance();
        } else {
            double tanBase = Math.tan(Math.toRadians(settings.baseFov()) * 0.5);
            targetDistance = Math.clamp(requiredDistance(members, sphere.center(), rot, tanBase),
                    settings.minDistance(), settings.maxDistance());
        }
        double alpha = settings.shrinkDamping() <= 0.0 || dt <= 0.0 ? 1.0
                : 1.0 - Math.exp(-dt / settings.shrinkDamping());
        distance = initialized ? follow(distance, targetDistance, alpha) : targetDistance;
        double floor = settings.mode() == Mode.FOV ? settings.minFov() : settings.baseFov();
        double needed = requiredFov(members, sphere.center(), rot, distance);
        double targetFov = Math.clamp(Math.max(floor, needed), settings.minFov(), settings.maxFov());
        fovDegrees = initialized ? follow(fovDegrees, targetFov, alpha) : targetFov;
        saturated = needed > settings.maxFov() + 1e-9 || depthViolation;
        initialized = true;
        Vec3 forward = rot.rotate(new Vec3(0.0, 0.0, -1.0));
        return new VirtualCamera.State(sphere.center().addScaled(forward, -distance), rot, fovDegrees, distance,
                focusAperture);
    }

    /** Wächst sofort, schrumpft gedämpft und nie unter das Ziel. */
    private static double follow(double current, double target, double alpha) {
        return target >= current ? target : target + (current - target) * (1.0 - alpha);
    }

    /** Kleinster Abstand, bei dem alle Akteure für das gegebene {@code tan(fov/2)} im Safe-Frame liegen. */
    private double requiredDistance(List<Member> members, Vec3 center, Quat rot, double tanHalfY) {
        double tanX = tanHalfY * settings.aspect();
        double best = settings.minDistance();
        for (Member m : members) {
            Vec3 local = rot.inverseRotate(m.position().sub(center));
            double along = -local.z();
            double needX = (Math.abs(local.x()) + m.radius()) / (settings.safeFrame() * tanX);
            double needY = (Math.abs(local.y()) + m.radius()) / (settings.safeFrame() * tanHalfY);
            best = Math.max(best, Math.max(needX, needY) - along);
        }
        return best;
    }

    /** Kleinstes FOV in Grad, bei dem alle Akteure im Abstand {@code dist} im Safe-Frame liegen. */
    private double requiredFov(List<Member> members, Vec3 center, Quat rot, double dist) {
        double tanY = 0.0;
        for (Member m : members) {
            Vec3 local = rot.inverseRotate(m.position().sub(center));
            double depth = dist - local.z();
            if (depth < MIN_DEPTH) {
                depthViolation = true;
                depth = MIN_DEPTH;
            }
            double needX = (Math.abs(local.x()) + m.radius()) / (settings.safeFrame() * depth)
                    / settings.aspect();
            double needY = (Math.abs(local.y()) + m.radius()) / (settings.safeFrame() * depth);
            tanY = Math.max(tanY, Math.max(needX, needY));
        }
        return Math.toDegrees(2.0 * Math.atan(tanY));
    }
}
