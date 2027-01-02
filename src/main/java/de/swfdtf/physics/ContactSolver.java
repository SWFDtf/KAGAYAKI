package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.List;

/**
 * Sequential-Impulse-/Projected-Gauss-Seidel-Kontaktlöser mit Warm-Starting ({@code #3625}).
 *
 * <p>Pro Kontaktpunkt werden eine Normalzeile (akkumuliertes Clamping {@code λ ≥ 0}) und zwei Tangentialzeilen
 * (Coulomb-Reibungskegel {@code |λt| ≤ μ·λn} mit Haft-/Gleitreibung, {@link PhysicsMaterial}) gelöst. Die
 * akkumulierten Impulse des Vorframes werden vor der ersten Iteration aufgebracht (Warm-Start). Positionsfehler
 * werden per Split-Impulse abgebaut: Ein Baumgarte-Term mit Slop wirkt nur auf Pseudo-Geschwindigkeiten, die
 * ausschließlich in die Positionsintegration eingehen – so entsteht kein Rückprall und keine Energiezufuhr.
 * Spekulative Kontakte ({@code separation > 0}) erlauben eine Annäherung bis genau zur Berührung.</p>
 */
public final class ContactSolver {

    /** Standardanzahl der Velocity-Iterationen. */
    public static final int DEFAULT_VELOCITY_ITERATIONS = 8;

    /** Maximale innere Sweeps des lokalen Normal-Blocklösers pro Manifold und Iteration. */
    private static final int BLOCK_SWEEPS = 32;

    /** Tangentialgeschwindigkeit (m/s) nach dem Lösen, ab der ein Kontakt als gleitend gilt. */
    private static final double SLIDE_SPEED = 0.01;

    private int velocityIterations;
    private final double baumgarte;
    private final double linearSlop;

    /**
     * Erzeugt einen Löser.
     *
     * @param velocityIterations Anzahl der PGS-Iterationen (≥ 1)
     * @param baumgarte          Baumgarte-Faktor {@code 0..1}
     * @param linearSlop         tolerierte Eindringtiefe in Metern
     */
    public ContactSolver(int velocityIterations, double baumgarte, double linearSlop) {
        if (velocityIterations < 1) {
            throw new IllegalArgumentException("velocityIterations must be >= 1");
        }
        this.velocityIterations = velocityIterations;
        this.baumgarte = baumgarte;
        this.linearSlop = linearSlop;
    }

    /**
     * Anzahl der Velocity-Iterationen.
     *
     * @return Iterationen
     */
    public int velocityIterations() {
        return velocityIterations;
    }

    /**
     * Setzt die Anzahl der Velocity-Iterationen.
     *
     * @param velocityIterations Iterationen (≥ 1)
     */
    public void setVelocityIterations(int velocityIterations) {
        if (velocityIterations < 1) {
            throw new IllegalArgumentException("velocityIterations must be >= 1");
        }
        this.velocityIterations = velocityIterations;
    }

    /**
     * Löst alle Kontakte für einen Zeitschritt (Vorbereitung, Warm-Start, Iterationen).
     *
     * @param manifolds Manifolds in deterministischer Reihenfolge
     * @param dt        Zeitschritt in Sekunden
     */
    public void solve(List<ContactManifold> manifolds, double dt) {
        solveVelocities(manifolds, dt);
        finalizeSolve(manifolds);
    }

    /** Vorbereitung, Warm-Start und PGS-Iterationen ohne abschließende Restitution/Reibungs-Umschaltung. */
    void solveVelocities(List<ContactManifold> manifolds, double dt) {
        for (ContactManifold m : manifolds) {
            prepare(m, dt);
        }
        for (ContactManifold m : manifolds) {
            warmStart(m);
        }
        iterateAll(manifolds);
    }

    /** Führt alle PGS-Iterationen ohne erneutes Prepare/Warm-Start aus (für gekoppelte Spekulativ-/Gelenk-Pässe). */
    void iterateAll(List<ContactManifold> manifolds) {
        int count = manifolds.size();
        for (int it = 0; it < velocityIterations; it++) {
            // Symmetrischer Gauss-Seidel: abwechselnd vorwärts und rückwärts, um Reihenfolge-Bias auszugleichen.
            boolean forward = (it & 1) == 0;
            for (int k = 0; k < count; k++) {
                iterate(manifolds.get(forward ? k : count - 1 - k), forward);
            }
        }
    }

    /** Restitutions-Impuls und Haft-/Gleit-Umschaltung nach Abschluss der Geschwindigkeitsiterationen. */
    void finalizeSolve(List<ContactManifold> manifolds) {
        for (ContactManifold m : manifolds) {
            applyRestitution(m);
            updateFrictionRegime(m);
        }
    }

    private static double frictionCoefficient(ContactManifold m) {
        return m.sliding ? m.dynamicMu : m.staticMu;
    }

    /**
     * Haft-/Gleit-Umschaltung je Manifold nach dem Lösen: Ein Kontakt haftet (μs), solange seine
     * Tangential-Relativgeschwindigkeit nach dem Lösen unter {@link #SLIDE_SPEED} bleibt. Reicht der Haftkegel nicht,
     * sättigt die Reibung bei μs·λn und der Körper beschleunigt, bis die Schwelle überschritten ist; dann gilt die
     * Gleitreibung μd. Fällt die Geschwindigkeit wieder darunter, haftet der Kontakt erneut. Die Entscheidung
     * stützt sich auf die Geschwindigkeit statt auf die Sättigung, weil unvollständig konvergierte Iterationen die
     * Reibungsimpulse kurzzeitig an den Kegelrand treiben können, ohne dass der Körper rutscht.
     */
    private static void updateFrictionRegime(ContactManifold m) {
        if (m.staticMu == m.dynamicMu) {
            m.sliding = false;
            return;
        }
        double slip = 0.0;
        for (int i = 0; i < m.pointCount(); i++) {
            ContactPoint p = m.point(i);
            if (p.normalImpulse <= 0.0 || p.speculativeSweep) {
                continue;
            }
            Vec3 v = relativeVelocity(m.bodyA(), m.bodyB(), p);
            Vec3 tangential = v.sub(p.normal().scale(v.dot(p.normal())));
            slip = Math.max(slip, tangential.length());
        }
        m.sliding = slip > SLIDE_SPEED;
    }

    /** Restitutionspass nach den Iterationen: Zielgeschwindigkeit {@code -e · v_vor_Löser} entlang der Normale. */
    private static void applyRestitution(ContactManifold m) {
        RigidBody a = m.bodyA();
        RigidBody b = m.bodyB();
        for (int i = 0; i < m.pointCount(); i++) {
            ContactPoint p = m.point(i);
            if (!p.bounce || p.normalImpulse <= 0.0) {
                continue;
            }
            double vn = relativeVelocity(a, b, p).dot(p.normal());
            // Semi-impliziter Euler: v ist die Halbschritt-Geschwindigkeit; reflektiert wird die Vollschritt-
            // Geschwindigkeit v - Δg/2, danach wieder auf den Halbschritt zurückgerechnet (energieneutral).
            double fullApproach = p.preSolveNormalVelocity - 0.5 * p.gravityNormalDelta;
            double target = -p.restitution * fullApproach + 0.5 * p.gravityNormalDelta;
            double delta = -p.normalMass * (vn - target);
            double next = Math.max(p.normalImpulse + delta, 0.0);
            delta = next - p.normalImpulse;
            p.normalImpulse = next;
            apply(a, b, p, p.normal().scale(delta));
        }
    }

    /**
     * Kontaktwerte eines Körperpaars: Ohne explizites Material gilt das geometrische Mittel der einfachen Reibung
     * (Haft = Gleit) und das Maximum der Restitution mit Schwelle 1 m/s; sonst werden die Materialien verschmolzen
     * (ein Körper ohne Material zählt als Material mit seinen einfachen Werten).
     */
    private static PhysicsMaterial.Combined contactValues(RigidBody a, RigidBody b) {
        PhysicsMaterial ma = a.material();
        PhysicsMaterial mb = b.material();
        if (ma == null && mb == null) {
            double mu = Math.sqrt(a.friction() * b.friction());
            return new PhysicsMaterial.Combined(mu, mu, Math.max(a.restitution(), b.restitution()),
                    PhysicsMaterial.DEFAULT_RESTITUTION_THRESHOLD);
        }
        return PhysicsMaterial.combine(ma != null ? ma : implicitMaterial(a), mb != null ? mb : implicitMaterial(b));
    }

    private static PhysicsMaterial implicitMaterial(RigidBody body) {
        return new PhysicsMaterial(body.friction(), body.friction(), body.restitution());
    }

    private void prepare(ContactManifold m, double dt) {
        RigidBody a = m.bodyA();
        RigidBody b = m.bodyB();
        PhysicsMaterial.Combined values = contactValues(a, b);
        m.staticMu = values.staticFriction();
        m.dynamicMu = values.dynamicFriction();
        for (int i = 0; i < m.pointCount(); i++) {
            ContactPoint p = m.point(i);
            Vec3 mid = p.worldA().add(p.worldB()).scale(0.5);
            p.rA = mid.sub(a.position());
            p.rB = mid.sub(b.position());
            Vec3 n = p.normal();
            p.tangent1 = n.anyPerpendicular();
            p.tangent2 = n.cross(p.tangent1);
            p.normalMass = inverse(effectiveMass(a, b, p.rA, p.rB, n));
            p.tangentMass1 = inverse(effectiveMass(a, b, p.rA, p.rB, p.tangent1));
            p.tangentMass2 = inverse(effectiveMass(a, b, p.rA, p.rB, p.tangent2));
            double sep = p.separation();
            p.bias = sep > 0 ? -sep / dt : 0.0;
            p.positionBias = sep > 0 ? 0.0 : baumgarte / dt * Math.max(-sep - linearSlop, 0.0);
            p.pseudoImpulse = 0.0;
            p.restitution = values.restitution();
            p.restitutionThreshold = values.restitutionThreshold();
            p.preSolveNormalVelocity = relativeVelocity(a, b, p).dot(n);
            p.gravityNormalDelta = b.gravityDelta().sub(a.gravityDelta()).dot(n);
            if (p.speculativeSweep) {
                // Spekulative Sweep-Kontakte liegen noch vor der Berührung und übertragen keine Reibung.
                p.tangentImpulse1 = 0.0;
                p.tangentImpulse2 = 0.0;
            }
            p.bounce = !p.speculativeSweep && p.restitution > 0.0
                    && p.preSolveNormalVelocity < -p.restitutionThreshold;
            if (p.bounce) {
                // Elastischer Aufprall: kein spekulatives Abbremsen und keine Positionskorrektur, damit die
                // Rückprallenergie nicht durch Teleportieren verfälscht wird (Energieerhaltung bei e = 1).
                p.bias = sep > 0 ? -1.0e30 : 0.0;
                p.positionBias = 0.0;
            }
        }
        int n = m.pointCount();
        for (int i = 0; i < n; i++) {
            ContactPoint pi = m.point(i);
            Vec3 aI = a.inverseInertiaWorld().transform(pi.rA.cross(pi.normal()));
            Vec3 bI = b.inverseInertiaWorld().transform(pi.rB.cross(pi.normal()));
            for (int j = 0; j < n; j++) {
                ContactPoint pj = m.point(j);
                m.blockK[j * 4 + i] = pi.normal().dot(pj.normal()) * (a.inverseMass() + b.inverseMass())
                        + pj.rA.cross(pj.normal()).dot(aI) + pj.rB.cross(pj.normal()).dot(bI);
            }
        }
    }

    private static double inverse(double k) {
        return k > 0 ? 1.0 / k : 0.0;
    }

    private static double effectiveMass(RigidBody a, RigidBody b, Vec3 rA, Vec3 rB, Vec3 dir) {
        Vec3 raxn = rA.cross(dir);
        Vec3 rbxn = rB.cross(dir);
        return a.inverseMass() + b.inverseMass()
                + raxn.dot(a.inverseInertiaWorld().transform(raxn))
                + rbxn.dot(b.inverseInertiaWorld().transform(rbxn));
    }

    private static void warmStart(ContactManifold m) {
        RigidBody a = m.bodyA();
        RigidBody b = m.bodyB();
        for (int i = 0; i < m.pointCount(); i++) {
            ContactPoint p = m.point(i);
            Vec3 impulse = p.normal().scale(p.normalImpulse)
                    .addScaled(p.tangent1, p.tangentImpulse1)
                    .addScaled(p.tangent2, p.tangentImpulse2);
            a.applyImpulse(impulse.negate(), p.rA);
            b.applyImpulse(impulse, p.rB);
        }
    }

    private static void iterate(ContactManifold m, boolean forward) {
        RigidBody a = m.bodyA();
        RigidBody b = m.bodyB();
        int n = m.pointCount();
        if (n == 0) {
            return;
        }
        // Normalzeilen als lokaler Block (akkumuliertes Clamping lambda >= 0, reihenfolgeunabhängiges Ergebnis).
        double[] vn = new double[n];
        double[] lambda = new double[n];
        double[] bias = new double[n];
        for (int i = 0; i < n; i++) {
            ContactPoint p = m.point(i);
            vn[i] = relativeVelocity(a, b, p).dot(p.normal());
            lambda[i] = p.normalImpulse;
            bias[i] = p.bias;
        }
        solveBlock(m.blockK, n, vn, lambda, bias);
        for (int i = 0; i < n; i++) {
            ContactPoint p = m.point(i);
            double delta = lambda[i] - p.normalImpulse;
            p.normalImpulse = lambda[i];
            if (delta != 0.0) {
                apply(a, b, p, p.normal().scale(delta));
            }
        }
        // Reibungskegel pro Punkt: |Ft| <= mu * lambda_n, mu = mu_s (haftend) bzw. mu_d (gleitend, Manifold-Regime).
        for (int k = 0; k < n; k++) {
            ContactPoint p = m.point(forward ? k : n - 1 - k);
            if (p.speculativeSweep) {
                continue;
            }
            Vec3 v = relativeVelocity(a, b, p);
            double c1 = p.tangentImpulse1 - v.dot(p.tangent1) * p.tangentMass1;
            double c2 = p.tangentImpulse2 - v.dot(p.tangent2) * p.tangentMass2;
            double norm = Math.sqrt(c1 * c1 + c2 * c2);
            double limit = frictionCoefficient(m) * p.normalImpulse;
            if (norm > limit) {
                double scale = limit / norm;
                c1 *= scale;
                c2 *= scale;
            }
            Vec3 delta = p.tangent1.scale(c1 - p.tangentImpulse1).addScaled(p.tangent2, c2 - p.tangentImpulse2);
            p.tangentImpulse1 = c1;
            p.tangentImpulse2 = c2;
            apply(a, b, p, delta);
        }
        // Split-Impulse-Positionskorrektur (nur Pseudo-Geschwindigkeiten, keine Energiezufuhr)
        boolean needsPosition = false;
        for (int i = 0; i < n; i++) {
            ContactPoint p = m.point(i);
            needsPosition |= p.positionBias > 0.0 || p.pseudoImpulse > 0.0;
            vn[i] = b.pseudoVelocityAt(p.rB).sub(a.pseudoVelocityAt(p.rA)).dot(p.normal());
            lambda[i] = p.pseudoImpulse;
            bias[i] = p.positionBias;
        }
        if (!needsPosition) {
            return;
        }
        solveBlock(m.blockK, n, vn, lambda, bias);
        for (int i = 0; i < n; i++) {
            ContactPoint p = m.point(i);
            double delta = lambda[i] - p.pseudoImpulse;
            p.pseudoImpulse = lambda[i];
            if (delta != 0.0) {
                Vec3 pseudo = p.normal().scale(delta);
                a.applyPseudoImpulse(pseudo.negate(), p.rA);
                b.applyPseudoImpulse(pseudo, p.rB);
            }
        }
    }

    /**
     * Löst das lokale Normal-LCP {@code vn + K·Δλ >= bias, λ >= 0, komplementär} eines Manifolds per innerem
     * projiziertem Gauss-Seidel bis zur Konvergenz. Die resultierende Relativgeschwindigkeit ist eindeutig und damit
     * unabhängig von der Punktreihenfolge (kein Rotations-Bias wie beim punktweisen Lösen).
     */
    private static void solveBlock(double[] k, int n, double[] vn, double[] lambda, double[] bias) {
        for (int sweep = 0; sweep < BLOCK_SWEEPS; sweep++) {
            double maxChange = 0.0;
            for (int i = 0; i < n; i++) {
                double kii = k[i * 4 + i];
                if (kii <= 0.0) {
                    continue;
                }
                double next = Math.max(lambda[i] - (vn[i] - bias[i]) / kii, 0.0);
                double d = next - lambda[i];
                if (d != 0.0) {
                    lambda[i] = next;
                    for (int j = 0; j < n; j++) {
                        vn[j] += k[j * 4 + i] * d;
                    }
                    maxChange = Math.max(maxChange, Math.abs(d));
                }
            }
            if (maxChange < 1.0e-12) {
                return;
            }
        }
    }

    private static Vec3 relativeVelocity(RigidBody a, RigidBody b, ContactPoint p) {
        return b.velocityAt(p.rB).sub(a.velocityAt(p.rA));
    }

    private static void apply(RigidBody a, RigidBody b, ContactPoint p, Vec3 impulse) {
        a.applyImpulse(impulse.negate(), p.rA);
        b.applyImpulse(impulse, p.rB);
    }
}
