package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Spring-Bone-Sekundärphysik ({@code #1081}): gedämpfte Drehfedern an Knochen eines {@link Skeleton2D} (Umhänge,
 * Haare, Accessoires), angetrieben von der Geschwindigkeitsänderung der Figur und vom Wind.
 *
 * <p>Die Ruhepose ist die lokale Rotation beim Anhängen. Knochen, die näher an der Wurzel liegen, sollten zuerst
 * angehängt werden. Die Integration läuft in festen Teilschritten von höchstens {@code 1/240} s; unterhalb der
 * Ruheschwelle rastet ein Knochen exakt in die Ruhepose ein.</p>
 */
public final class SpringBoneSystem2D {

    private static final double SUBSTEP = 1.0 / 240.0;
    private static final double REST_ANGLE = 1.0e-3;
    private static final double REST_SPEED = 1.0e-2;
    private static final double MAX_SPEED = 20.0;

    /**
     * Federparameter eines Knochens.
     *
     * @param stiffness Federsteifigkeit in 1/s²
     * @param damping   Dämpfung in 1/s
     * @param inertia   Anteil, mit dem Geschwindigkeitsänderungen der Figur wirken
     * @param windScale Anteil, mit dem der Wind wirkt
     * @param maxOffset größte Auslenkung in Radiant
     */
    public record Params(double stiffness, double damping, double inertia, double windScale, double maxOffset) {

        /**
         * Standardwerte: unterkritisch gedämpft mit deutlichem Nachschwingen.
         *
         * @return Parameter
         */
        public static Params defaults() {
            return new Params(120.0, 12.0, 1.0, 1.0, 1.2);
        }
    }

    private static final class Spring {
        private final BoneNode2D bone;
        private final Params params;
        private final double rest;
        private double offset;
        private double speed;

        private Spring(BoneNode2D bone, Params params) {
            this.bone = bone;
            this.params = params;
            this.rest = bone.rotation();
        }
    }

    private final Skeleton2D skeleton;
    private final List<Spring> springs = new ArrayList<>();
    private double lastVx;
    private double lastVy;

    /**
     * Erzeugt das System.
     *
     * @param skeleton Skelett, dessen Knochen bewegt werden
     */
    public SpringBoneSystem2D(Skeleton2D skeleton) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
    }

    /**
     * Hängt eine Feder an einen Knochen.
     *
     * @param bone   Knochen mit positiver Länge
     * @param params Federparameter
     * @throws IllegalArgumentException bei Länge 0
     */
    public void attach(BoneNode2D bone, Params params) {
        if (!(bone.length() > 0.0)) {
            throw new IllegalArgumentException("Federknochen braucht eine positive Länge: " + bone.name());
        }
        springs.add(new Spring(bone, Objects.requireNonNull(params, "params")));
    }

    /**
     * Simuliert einen Frame und aktualisiert das Skelett.
     *
     * @param dt    Frame-Dauer in Sekunden
     * @param vx    Geschwindigkeit der Figur, X
     * @param vy    Geschwindigkeit der Figur, Y
     * @param windX Wind, X
     * @param windY Wind, Y
     */
    public void update(double dt, double vx, double vy, double windX, double windY) {
        double dvx = vx - lastVx;
        double dvy = vy - lastVy;
        lastVx = vx;
        lastVy = vy;
        skeleton.update();
        for (Spring s : springs) {
            double direction = Math.atan2(s.bone.worldMatrix().m10, s.bone.worldMatrix().m00);
            double cos = Math.cos(direction);
            double sin = Math.sin(direction);
            double length = s.bone.length();
            s.speed -= s.params.inertia() * (cos * dvy - sin * dvx) / length;
            s.speed = Math.max(-MAX_SPEED, Math.min(MAX_SPEED, s.speed));
            double drive = s.params.windScale() * (cos * windY - sin * windX) / length;
            int steps = Math.max(1, (int) Math.ceil(dt / SUBSTEP));
            double h = dt / steps;
            for (int i = 0; i < steps; i++) {
                s.speed += (drive - s.params.stiffness() * s.offset - s.params.damping() * s.speed) * h;
                s.offset += s.speed * h;
                double max = s.params.maxOffset();
                if (Math.abs(s.offset) > max) {
                    s.offset = Math.copySign(max, s.offset);
                    s.speed = 0.0;
                }
            }
            if (drive == 0.0 && Math.abs(s.offset) < REST_ANGLE && Math.abs(s.speed) < REST_SPEED) {
                s.offset = 0.0;
                s.speed = 0.0;
            }
            s.bone.setRotation(s.rest + s.offset);
            skeleton.update();
        }
    }

    /**
     * Prüft, ob alle Federn exakt ruhen.
     *
     * @return {@code true}, wenn keine Auslenkung und keine Drehgeschwindigkeit mehr besteht
     */
    public boolean isAtRest() {
        return springs.stream().allMatch(s -> s.offset == 0.0 && s.speed == 0.0);
    }
}
