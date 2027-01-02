package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.nio.ByteBuffer;

/**
 * Abstands-, Feder-Dämpfer- und Seil-Gelenk ({@code #3656}).
 *
 * <p>Modi:</p>
 * <ul>
 *   <li><b>Starrer Stab</b> ({@code frequencyHz == 0}, {@code minDistance == maxDistance == length}):
 *       hält den Ankerabstand exakt.</li>
 *   <li><b>Feder-Dämpfer</b> ({@code frequencyHz > 0}): konfigurierbare Eigenfrequenz {@code f} (Hz) und
 *       Dämpfungsverhältnis {@code ζ}. Im Standardbereich ({@code ω·dt < 1.5} und {@code ζ·ω·dt < 0.8}) arbeitet der
 *       Löser mit mittelpunktgedämpftem semi-implizitem Euler (exakte Amplitude bei {@code ζ = 0}, O((ζ·ω·dt)²)
 *       Dämpfungsfehler &lt; 0,01 % bei 1 Hz / 60 Hz); für sehr steife oder stark überdämpfte Federn fällt er
 *       stabil auf die implizite Form zurück.</li>
 *   <li><b>Seil-Modus</b> ({@link #setRopeMode(double)} bzw. {@code minDistance = 0}): wirkt nur als Zugkraft bei
 *       Überschreiten von {@code maxDistance}; darunter ist das Seil schlaff.</li>
 * </ul>
 */
public final class DistanceJoint extends Joint {

    private double length;
    private double minDistance;
    private double maxDistance;
    private double frequencyHz;
    private double dampingRatio;

    private Vec3 rA = Vec3.ZERO;
    private Vec3 rB = Vec3.ZERO;
    private Vec3 axis = Vec3.UNIT_X;
    private double currentLength;
    private double effectiveMass;
    private double targetSpeed;
    private boolean springActive;
    private double springImpulse;
    private double lowerImpulse;
    private double upperImpulse;

    /**
     * Erzeugt einen Abstands-Joint mit der aktuellen Welt-Ankerdistanz als Ruhelänge.
     *
     * @param a            Körper A (statisch erlaubt)
     * @param b            Körper B
     * @param localAnchorA Anker im Körperraum von A
     * @param localAnchorB Anker im Körperraum von B
     */
    public DistanceJoint(RigidBody a, RigidBody b, Vec3 localAnchorA, Vec3 localAnchorB) {
        this(a, b, localAnchorA, localAnchorB,
                b.toWorld(localAnchorB).sub(a.toWorld(localAnchorA)).length());
    }

    /**
     * Erzeugt einen Abstands-Joint mit expliziter Ruhelänge.
     *
     * @param a            Körper A (statisch erlaubt)
     * @param b            Körper B
     * @param localAnchorA Anker im Körperraum von A
     * @param localAnchorB Anker im Körperraum von B
     * @param length       Ruhelänge in Metern ({@code >= 0})
     */
    public DistanceJoint(RigidBody a, RigidBody b, Vec3 localAnchorA, Vec3 localAnchorB, double length) {
        super(a, b);
        if (!(length >= 0.0) || Double.isInfinite(length)) {
            throw new IllegalArgumentException("length must be finite and >= 0");
        }
        setAnchors(localAnchorA, localAnchorB);
        this.length = length;
        this.minDistance = length;
        this.maxDistance = length;
    }

    /**
     * Ruhelänge in Metern.
     *
     * @return Ruhelänge
     */
    public double length() {
        return length;
    }

    /**
     * Setzt die Ruhelänge (und zieht bei gleichem {@code min == max} beide Grenzen nach).
     *
     * @param length Ruhelänge in Metern ({@code >= 0})
     */
    public void setLength(double length) {
        if (!(length >= 0.0) || Double.isInfinite(length)) {
            throw new IllegalArgumentException("length must be finite and >= 0");
        }
        boolean locked = minDistance == maxDistance;
        this.length = length;
        if (locked) {
            this.minDistance = length;
            this.maxDistance = length;
        }
    }

    /**
     * Untere Abstandsgrenze ({@code 0} im Seil-Modus).
     *
     * @return Mindestabstand in m
     */
    public double minDistance() {
        return minDistance;
    }

    /**
     * Obere Abstandsgrenze.
     *
     * @return Höchstabstand in m
     */
    public double maxDistance() {
        return maxDistance;
    }

    /**
     * Setzt die Abstandsgrenzen {@code [minDistance, maxDistance]}. Mit {@code minDistance = 0} arbeitet das Gelenk
     * als reines Zugseil.
     *
     * @param minDistance untere Grenze ({@code >= 0})
     * @param maxDistance obere Grenze ({@code >= minDistance})
     */
    public void setLimits(double minDistance, double maxDistance) {
        if (!(minDistance >= 0.0) || !(maxDistance >= minDistance) || Double.isInfinite(maxDistance)) {
            throw new IllegalArgumentException("limits must satisfy 0 <= minDistance <= maxDistance");
        }
        this.minDistance = minDistance;
        this.maxDistance = maxDistance;
        lowerImpulse = 0.0;
        upperImpulse = 0.0;
    }

    /**
     * Schaltet in den reinen Seil-Modus ({@code minDistance = 0}, {@code maxDistance = maxLength}).
     *
     * @param maxLength maximale Seillänge in Metern ({@code >= 0})
     */
    public void setRopeMode(double maxLength) {
        setLimits(0.0, maxLength);
        this.length = maxLength;
    }

    /**
     * Konfigurierte Eigenfrequenz in Hz ({@code 0} = starrer Stab/Seil).
     *
     * @return Frequenz in Hz
     */
    public double frequencyHz() {
        return frequencyHz;
    }

    /**
     * Konfiguriertes Dämpfungsverhältnis {@code ζ} ({@code 0} = ungedämpft, {@code 1} = kritisch gedämpft).
     *
     * @return Dämpfungsverhältnis
     */
    public double dampingRatio() {
        return dampingRatio;
    }

    /**
     * Konfiguriert den Feder-Dämpfer.
     *
     * @param frequencyHz  Eigenfrequenz in Hz ({@code >= 0}; {@code 0} = starr)
     * @param dampingRatio Dämpfungsverhältnis {@code ζ >= 0}
     */
    public void setSpring(double frequencyHz, double dampingRatio) {
        if (!(frequencyHz >= 0.0) || Double.isInfinite(frequencyHz)) {
            throw new IllegalArgumentException("frequencyHz must be finite and >= 0");
        }
        if (!(dampingRatio >= 0.0) || Double.isInfinite(dampingRatio)) {
            throw new IllegalArgumentException("dampingRatio must be finite and >= 0");
        }
        this.frequencyHz = frequencyHz;
        this.dampingRatio = dampingRatio;
    }

    /**
     * Aktueller Weltabstand der beiden Ankerpunkte.
     *
     * @return Abstand in Metern
     */
    public double currentDistance() {
        return worldAnchorB().sub(worldAnchorA()).length();
    }

    private double computeEffectiveMass(Vec3 anchorRA, Vec3 anchorRB, Vec3 dir) {
        Vec3 rnA = anchorRA.cross(dir);
        Vec3 rnB = anchorRB.cross(dir);
        double k = a.inverseMass() + b.inverseMass()
                + rnA.dot(a.inverseInertiaWorld().transform(rnA))
                + rnB.dot(b.inverseInertiaWorld().transform(rnB));
        return inverseOrZero(k);
    }

    private double relativeAxialSpeed() {
        return b.velocityAt(rB).sub(a.velocityAt(rA)).dot(axis);
    }

    private void applyAxial(double lambda) {
        Vec3 impulse = axis.scale(lambda);
        a.applyImpulse(impulse.negate(), rA);
        b.applyImpulse(impulse, rB);
    }

    @Override
    void prepare(double dt) {
        rA = rotate(a, localAnchorA());
        rB = rotate(b, localAnchorB());
        Vec3 delta = b.position().add(rB).sub(a.position().add(rA));
        currentLength = delta.length();
        axis = currentLength > 1e-12 ? delta.scale(1.0 / currentLength) : Vec3.UNIT_X;
        effectiveMass = computeEffectiveMass(rA, rB, axis);
        springActive = false;
        springImpulse = 0.0;
        if (frequencyHz > 0.0) {
            double c;
            if (minDistance == maxDistance) {
                c = currentLength - length;
                springActive = true;
            } else if (currentLength > maxDistance) {
                c = currentLength - maxDistance;
                springActive = true;
            } else if (currentLength < minDistance) {
                c = currentLength - minDistance;
                springActive = true;
            } else {
                c = 0.0;
            }
            if (springActive) {
                double omega = 2.0 * Math.PI * frequencyHz;
                double wDt = omega * dt;
                double u = dampingRatio * wDt;
                double cdot0 = relativeAxialSpeed();
                if (wDt < 1.5 && u < 0.8) {
                    // Mittelpunktgedämpfter semi-impliziter Euler: exakte Amplitude bei zeta=0
                    // und O((zeta*omega*dt)^2).
                    targetSpeed = ((1.0 - u) * cdot0 - omega * wDt * c) / (1.0 + u);
                } else {
                    // Unbedingt stabile implizite Form für sehr steife oder stark überdämpfte Federn.
                    double dCoeff = 2.0 * u;
                    double kCoeff = wDt * wDt;
                    targetSpeed = (cdot0 - omega * wDt * c) / (1.0 + dCoeff + kCoeff);
                }
            }
            lowerImpulse = 0.0;
            upperImpulse = 0.0;
            return;
        }
        if (minDistance == maxDistance) {
            applyAxial(upperImpulse);
        } else {
            applyAxial(lowerImpulse + upperImpulse);
        }
    }

    @Override
    void solveVelocity(double dt) {
        if (frequencyHz > 0.0) {
            if (!springActive) {
                return;
            }
            double dLambda = effectiveMass * (targetSpeed - relativeAxialSpeed());
            double next = springImpulse + dLambda;
            if (minDistance < maxDistance) {
                if (currentLength > maxDistance) {
                    next = Math.min(next, 0.0); // Seil/obere Grenze: nur ziehen
                } else {
                    next = Math.max(next, 0.0); // untere Grenze: nur drücken
                }
            }
            dLambda = next - springImpulse;
            springImpulse = next;
            applyAxial(dLambda);
            return;
        }
        double cdot = relativeAxialSpeed();
        if (minDistance == maxDistance) {
            double dLambda = -effectiveMass * cdot;
            upperImpulse += dLambda;
            applyAxial(dLambda);
            return;
        }
        double invDt = 1.0 / dt;
        // Untere Grenze (drücken, lambda >= 0): verhindert Unterschreiten von minDistance.
        if (minDistance > 0.0) {
            double bias = Math.max(currentLength - minDistance, 0.0) * invDt;
            double dLambda = -effectiveMass * (cdot + bias);
            double next = Math.max(lowerImpulse + dLambda, 0.0);
            dLambda = next - lowerImpulse;
            lowerImpulse = next;
            applyAxial(dLambda);
            cdot = relativeAxialSpeed();
        }
        // Obere Grenze / Seil (ziehen, lambda <= 0): verhindert Überschreiten von maxDistance.
        double bias = Math.max(maxDistance - currentLength, 0.0) * invDt;
        double dLambda = -effectiveMass * (cdot - bias);
        double next = Math.min(upperImpulse + dLambda, 0.0);
        dLambda = next - upperImpulse;
        upperImpulse = next;
        applyAxial(dLambda);
    }

    @Override
    void solvePosition() {
        if (frequencyHz > 0.0) {
            return;
        }
        Vec3 anchorRA = rotate(a, localAnchorA());
        Vec3 anchorRB = rotate(b, localAnchorB());
        Vec3 delta = b.position().add(anchorRB).sub(a.position().add(anchorRA));
        double len = delta.length();
        double target;
        if (minDistance == maxDistance) {
            target = length;
        } else if (len > maxDistance) {
            target = maxDistance;
        } else if (minDistance > 0.0 && len < minDistance) {
            target = minDistance;
        } else {
            return;
        }
        double error = len - target;
        if (Math.abs(error) < 1e-12) {
            return;
        }
        Vec3 dir = len > 1e-12 ? delta.scale(1.0 / len) : Vec3.UNIT_X;
        double correction = Math.max(-MAX_LINEAR_CORRECTION, Math.min(MAX_LINEAR_CORRECTION, -error));
        double lambda = correction * computeEffectiveMass(anchorRA, anchorRB, dir);
        a.correctPose(dir.scale(-lambda * a.inverseMass()),
                a.inverseInertiaWorld().transform(anchorRA.cross(dir)).scale(-lambda));
        b.correctPose(dir.scale(lambda * b.inverseMass()),
                b.inverseInertiaWorld().transform(anchorRB.cross(dir)).scale(lambda));
    }

    @Override
    void writeState(ByteBuffer out) {
        super.writeState(out);
        PhysicsSnapshot.putVec(out, axis);
        out.putDouble(currentLength).putDouble(targetSpeed).putDouble(springImpulse)
                .putDouble(lowerImpulse).putDouble(upperImpulse).put((byte) (springActive ? 1 : 0));
    }

    @Override
    void readState(ByteBuffer in) {
        super.readState(in);
        axis = PhysicsSnapshot.getVec(in);
        currentLength = in.getDouble();
        targetSpeed = in.getDouble();
        springImpulse = in.getDouble();
        lowerImpulse = in.getDouble();
        upperImpulse = in.getDouble();
        springActive = in.get() != 0;
    }
}
