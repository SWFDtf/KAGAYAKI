package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * 2D-Ragdoll aus starren Gliedmaßen mit Drehgelenken, Winkelgrenzen, Motoren und Reißschwelle ({@code #1137}).
 * Sequenzielle Impulse, stets paarweise an einem gemeinsamen Punkt, erhalten linearen Impuls und Drehimpuls.
 * Ein Gelenk reißt, wenn sein Gesamtimpuls eines Schritts geteilt durch {@code dt} {@code breakForce} übersteigt.
 * {@link #activate} übernimmt ein {@link Skeleton2D} samt Geschwindigkeiten, {@link #applyTo} blendet zurück.
 * Koordinaten: Y nach unten.
 */
public final class Ragdoll2D {

    private static final int ITERATIONS = 20;
    private static final double BETA = 0.2;

    /** Starre Gliedmaße (dünner Stab). */
    public static final class Limb {
        private double x;
        private double y;
        private double angle;
        private double vx;
        private double vy;
        private double omega;
        private final double length;
        private final double invMass;
        private final double invInertia;

        private Limb(double x, double y, double angle, double length, double mass) {
            this.x = x;
            this.y = y;
            this.angle = angle;
            this.length = length;
            this.invMass = 1 / mass;
            this.invInertia = 12 / (mass * Math.max(length * length, 1e-6));
        }

        /**
         * Schwerpunkt X.
         *
         * @return X
         */
        public double x() {
            return x;
        }

        /**
         * Schwerpunkt Y.
         *
         * @return Y
         */
        public double y() {
            return y;
        }

        /**
         * Weltwinkel.
         *
         * @return rad
         */
        public double angle() {
            return angle;
        }

        /**
         * Geschwindigkeit X.
         *
         * @return vx
         */
        public double vx() {
            return vx;
        }

        /**
         * Geschwindigkeit Y.
         *
         * @return vy
         */
        public double vy() {
            return vy;
        }

        /**
         * Drehrate.
         *
         * @return rad/s
         */
        public double omega() {
            return omega;
        }

        /**
         * Masse.
         *
         * @return Masse
         */
        public double mass() {
            return 1 / invMass;
        }

        /**
         * Trägheitsmoment um den Schwerpunkt.
         *
         * @return Trägheit
         */
        public double inertia() {
            return 1 / invInertia;
        }

        /**
         * Trifft die Gliedmaße mit einem Impuls an einem Weltpunkt.
         *
         * @param ix Impuls X
         * @param iy Impuls Y
         * @param px Angriffspunkt X
         * @param py Angriffspunkt Y
         */
        public void applyImpulse(double ix, double iy, double px, double py) {
            vx += ix * invMass;
            vy += iy * invMass;
            omega += ((px - x) * iy - (py - y) * ix) * invInertia;
        }
    }

    /** Drehgelenk zwischen Eltern- und Kindgliedmaße. */
    public static final class Joint {
        private final Limb a;
        private final Limb b;
        private final double ax;
        private final double ay;
        private final double bx;
        private final double by;
        private double min = Double.NEGATIVE_INFINITY;
        private double max = Double.POSITIVE_INFINITY;
        private double motorSpeed;
        private double motorTorque;
        private double breakForce = Double.POSITIVE_INFINITY;
        private boolean broken;
        private double impulseX;
        private double impulseY;
        private double motorImpulse;
        private double limitImpulse;

        private Joint(Limb a, Limb b, double px, double py) {
            this.a = a;
            this.b = b;
            double[] la = local(a, px, py);
            double[] lb = local(b, px, py);
            this.ax = la[0];
            this.ay = la[1];
            this.bx = lb[0];
            this.by = lb[1];
        }

        private static double[] local(Limb l, double px, double py) {
            double c = Math.cos(l.angle);
            double s = Math.sin(l.angle);
            double dx = px - l.x;
            double dy = py - l.y;
            return new double[] {c * dx + s * dy, -s * dx + c * dy};
        }

        /**
         * Grenzen des Relativwinkels (Kind minus Eltern).
         *
         * @param lower Untergrenze in rad
         * @param upper Obergrenze in rad
         * @return {@code this}
         */
        public Joint limits(double lower, double upper) {
            this.min = lower;
            this.max = upper;
            return this;
        }

        /**
         * Motor, der eine relative Drehrate anstrebt.
         *
         * @param speed Zielrate in rad/s
         * @param maxTorque größtes Drehmoment
         * @return {@code this}
         */
        public Joint motor(double speed, double maxTorque) {
            this.motorSpeed = speed;
            this.motorTorque = maxTorque;
            return this;
        }

        /**
         * Reißschwelle.
         *
         * @param force Kraft
         * @return {@code this}
         */
        public Joint breakForce(double force) {
            this.breakForce = force;
            return this;
        }

        /**
         * Gerissen?
         *
         * @return {@code true} nach dem Reißen
         */
        public boolean isBroken() {
            return broken;
        }

        /**
         * Relativwinkel Kind minus Eltern.
         *
         * @return rad
         */
        public double relativeAngle() {
            return b.angle - a.angle;
        }
    }

    private final List<Limb> limbs = new ArrayList<>();
    private final List<Joint> joints = new ArrayList<>();
    private final Map<BoneNode2D, Limb> bound = new IdentityHashMap<>();
    private double gravity;
    private double elapsed;

    /** Erzeugt eine leere Ragdoll ohne Schwerkraft. */
    public Ragdoll2D() {
    }

    /**
     * Setzt die Fallbeschleunigung.
     *
     * @param g nach unten positiv
     */
    public void setGravity(double g) {
        this.gravity = g;
    }

    /**
     * Fügt eine Gliedmaße hinzu.
     *
     * @param x Schwerpunkt X
     * @param y Schwerpunkt Y
     * @param angle Weltwinkel
     * @param length Länge
     * @param mass Masse (positiv)
     * @return Gliedmaße
     */
    public Limb addLimb(double x, double y, double angle, double length, double mass) {
        Limb l = new Limb(x, y, angle, length, mass);
        limbs.add(l);
        return l;
    }

    /**
     * Verbindet zwei Gliedmaßen am Weltpunkt.
     *
     * @param parent Eltern
     * @param child Kind
     * @param px Ankerpunkt X
     * @param py Ankerpunkt Y
     * @return Gelenk
     */
    public Joint connect(Limb parent, Limb child, double px, double py) {
        Joint j = new Joint(parent, child, px, py);
        joints.add(j);
        return j;
    }

    /**
     * Gelenke in Erzeugungsreihenfolge.
     *
     * @return unveränderliche Sicht
     */
    public List<Joint> joints() {
        return Collections.unmodifiableList(joints);
    }

    /**
     * Gliedmaße eines übernommenen Knochens.
     *
     * @param bone Knochen
     * @return Gliedmaße oder {@code null}
     */
    public Limb limbOf(BoneNode2D bone) {
        return bound.get(bone);
    }

    /**
     * Übernimmt ein animiertes Skelett: Gliedmaßen je Knochen, Gelenke zum Elternknochen, Geschwindigkeiten aus
     * der Änderung gegenüber der vorherigen Pose.
     *
     * @param previous Skelett der Vorpose (gleicher Aufbau, aktualisiert)
     * @param current aktuelles Skelett (aktualisiert)
     * @param dt Abstand der Posen in Sekunden
     * @param massPerLength Masse je Längeneinheit
     * @return Ragdoll
     */
    public static Ragdoll2D activate(Skeleton2D previous, Skeleton2D current, double dt, double massPerLength) {
        Ragdoll2D doll = new Ragdoll2D();
        for (BoneNode2D bone : current.topologicalOrder()) {
            BoneNode2D old = previous.bone(bone.name());
            double angle = Math.atan2(bone.tipY() - bone.worldY(), bone.tipX() - bone.worldX());
            double oldAngle = Math.atan2(old.tipY() - old.worldY(), old.tipX() - old.worldX());
            double x = (bone.worldX() + bone.tipX()) / 2;
            double y = (bone.worldY() + bone.tipY()) / 2;
            double length = Math.hypot(bone.tipX() - bone.worldX(), bone.tipY() - bone.worldY());
            Limb l = doll.addLimb(x, y, angle, length, Math.max(1e-3, length * massPerLength));
            l.vx = (x - (old.worldX() + old.tipX()) / 2) / dt;
            l.vy = (y - (old.worldY() + old.tipY()) / 2) / dt;
            l.omega = Math.IEEEremainder(angle - oldAngle, 2 * Math.PI) / dt;
            doll.bound.put(bone, l);
            if (bone.parent() != null) {
                doll.connect(doll.bound.get(bone.parent()), l, bone.worldX(), bone.worldY());
            }
        }
        return doll;
    }

    /**
     * Schreibt Winkel und Wurzelposition in das übernommene Skelett zurück, über {@code blendTime} weich eingeblendet.
     *
     * @param skeleton das bei {@link #activate} übergebene aktuelle Skelett
     * @param blendTime Überblenddauer in Sekunden
     */
    public void applyTo(Skeleton2D skeleton, double blendTime) {
        double w = blendTime <= 0 ? 1 : Math.min(1, elapsed / blendTime);
        for (BoneNode2D bone : skeleton.topologicalOrder()) {
            Limb l = bound.get(bone);
            if (l != null) {
                Limb p = bone.parent() == null ? null : bound.get(bone.parent());
                double local = l.angle - (p == null ? 0 : p.angle);
                double rotation = bone.rotation() + w * Math.IEEEremainder(local - bone.rotation(), 2 * Math.PI);
                if (p == null) {
                    // Wurzel: auch die Position blenden (unskalierte Wurzel vorausgesetzt).
                    double rx = l.x - Math.cos(l.angle) * l.length / 2;
                    double ry = l.y - Math.sin(l.angle) * l.length / 2;
                    bone.setLocal(bone.worldX() + w * (rx - bone.worldX()),
                            bone.worldY() + w * (ry - bone.worldY()), rotation, 1, 1);
                } else {
                    bone.setRotation(rotation);
                }
            }
        }
        skeleton.update();
    }

    /**
     * Simuliert einen Schritt.
     *
     * @param dt Schrittweite
     */
    public void step(double dt) {
        for (Limb l : limbs) {
            l.vy += gravity * dt;
        }
        for (Joint j : joints) {
            j.impulseX = 0;
            j.impulseY = 0;
            j.motorImpulse = 0;
            j.limitImpulse = 0;
        }
        for (int i = 0; i < ITERATIONS; i++) {
            for (Joint j : joints) {
                if (!j.broken) {
                    solveAngular(j, dt);
                    solvePoint(j, dt);
                    if (Math.hypot(j.impulseX, j.impulseY) / dt > j.breakForce) {
                        // Überschuss zurücknehmen: der Stoß über der Schwelle wird nicht mehr übertragen.
                        double keep = j.breakForce * dt / Math.hypot(j.impulseX, j.impulseY);
                        apply(j, -j.impulseX * (1 - keep), -j.impulseY * (1 - keep));
                        j.broken = true;
                    }
                }
            }
        }
        for (Limb l : limbs) {
            l.x += l.vx * dt;
            l.y += l.vy * dt;
            l.angle += l.omega * dt;
        }
        elapsed += dt;
    }

    private void solveAngular(Joint j, double dt) {
        double inv = j.a.invInertia + j.b.invInertia;
        if (j.motorTorque > 0) {
            double impulse = (j.motorSpeed - (j.b.omega - j.a.omega)) / inv;
            double limit = j.motorTorque * dt;
            double total = Math.max(-limit, Math.min(limit, j.motorImpulse + impulse));
            twist(j, total - j.motorImpulse);
            j.motorImpulse = total;
        }
        double angle = j.relativeAngle();
        double rate = j.b.omega - j.a.omega;
        if (angle + rate * dt < j.min) {
            double impulse = ((j.min - angle) * (angle < j.min ? BETA : 1) / dt - rate) / inv;
            twist(j, Math.max(0, impulse));
        } else if (angle + rate * dt > j.max) {
            double impulse = ((j.max - angle) * (angle > j.max ? BETA : 1) / dt - rate) / inv;
            twist(j, Math.min(0, impulse));
        }
    }

    private static void twist(Joint j, double impulse) {
        j.a.omega -= impulse * j.a.invInertia;
        j.b.omega += impulse * j.b.invInertia;
    }

    /** Ankerpunkte, gemeinsamer Angriffspunkt und Hebelarme. */
    private static double[] arms(Joint j) {
        double pax = j.a.x + Math.cos(j.a.angle) * j.ax - Math.sin(j.a.angle) * j.ay;
        double pay = j.a.y + Math.sin(j.a.angle) * j.ax + Math.cos(j.a.angle) * j.ay;
        double pbx = j.b.x + Math.cos(j.b.angle) * j.bx - Math.sin(j.b.angle) * j.by;
        double pby = j.b.y + Math.sin(j.b.angle) * j.bx + Math.cos(j.b.angle) * j.by;
        double px = (pax + pbx) / 2;
        double py = (pay + pby) / 2;
        return new double[] {px - j.a.x, py - j.a.y, px - j.b.x, py - j.b.y, pbx - pax, pby - pay};
    }

    private static void solvePoint(Joint j, double dt) {
        double[] r = arms(j);
        Limb a = j.a;
        Limb b = j.b;
        double cx = b.vx - b.omega * r[3] - a.vx + a.omega * r[1] + BETA / dt * r[4];
        double cy = b.vy + b.omega * r[2] - a.vy - a.omega * r[0] + BETA / dt * r[5];
        double k11 = a.invMass + b.invMass + a.invInertia * r[1] * r[1] + b.invInertia * r[3] * r[3];
        double k12 = -a.invInertia * r[0] * r[1] - b.invInertia * r[2] * r[3];
        double k22 = a.invMass + b.invMass + a.invInertia * r[0] * r[0] + b.invInertia * r[2] * r[2];
        double det = k11 * k22 - k12 * k12;
        double ix = -(k22 * cx - k12 * cy) / det;
        double iy = -(k11 * cy - k12 * cx) / det;
        apply(j, ix, iy);
        j.impulseX += ix;
        j.impulseY += iy;
    }

    private static void apply(Joint j, double ix, double iy) {
        double[] r = arms(j);
        j.a.applyImpulse(-ix, -iy, j.a.x + r[0], j.a.y + r[1]);
        j.b.applyImpulse(ix, iy, j.b.x + r[2], j.b.y + r[3]);
    }
}
