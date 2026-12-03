package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Zusammengesetzte Form aus mehreren konvexen Sub-Collidern unter einem einzigen {@link RigidBody} ({@code #3635}).
 *
 * <p>Jedes {@link Child} trägt Form, Lage im Autorenraum (Position und Orientierung) und Masse. Gesamtmasse und
 * Schwerpunkt ergeben sich als Summe bzw. massengewichtetes Mittel; der Trägheitstensor um den Schwerpunkt ist
 * {@code Σ (R·I_i·Rᵀ + m_i·(|d|²·E − d·dᵀ))} mit {@code d = p_i − COM} (Parallel-Axis-Theorem, vollständig inklusive
 * Deviationsmomenten).</p>
 *
 * <p><b>Körperraum:</b> Der Körperursprung ist der Schwerpunkt; {@link #localSupport(Vec3)} und alle Kind-Lagen sind
 * auf ihn bezogen. Beim Anlegen mit {@code PhysicsWorld.createBody(compound, mass, comPosition, orientation)} ist
 * {@code comPosition} also die Weltposition des Schwerpunkts, die Masse skaliert den Tensor ({@code mass/totalMass}).
 * Die Kontakterzeugung ({@link ContactGenerator}) prüft Compounds kindweise; {@link #localSupport(Vec3)} liefert nur
 * die konvexe Hülle der Vereinigung (für Broadphase-AABB und Hüllradius).</p>
 */
public final class CompoundShape implements ConvexShape {

    /**
     * Sub-Collider.
     *
     * @param shape       konvexe Form im Kindraum
     * @param position    Kindursprung im Autorenraum
     * @param orientation Kindorientierung im Autorenraum
     * @param mass        Masse des Kinds in kg (positiv)
     */
    public record Child(ConvexShape shape, Vec3 position, Quat orientation, double mass) {

        /**
         * Validiert das Kind.
         *
         * @param shape       konvexe Form im Kindraum
         * @param position    Kindursprung im Autorenraum
         * @param orientation Kindorientierung im Autorenraum
         * @param mass        Masse des Kinds in kg (positiv)
         */
        public Child {
            if (shape instanceof CompoundShape) {
                throw new IllegalArgumentException("nested compounds are not supported");
            }
            if (!(mass > 0.0) || Double.isInfinite(mass)) {
                throw new IllegalArgumentException("mass must be finite and positive");
            }
            orientation = orientation.normalize();
        }
    }

    private final List<Child> children;
    private final double totalMass;
    private final Vec3 centerOfMass;
    private final Mat3 inertia;

    /**
     * Erzeugt die Compound-Form und berechnet Masse, Schwerpunkt und Trägheit.
     *
     * @param children mindestens ein Sub-Collider
     */
    public CompoundShape(List<Child> children) {
        if (children.isEmpty()) {
            throw new IllegalArgumentException("compound needs at least one child");
        }
        double mass = 0.0;
        Vec3 weighted = Vec3.ZERO;
        for (Child c : children) {
            mass += c.mass();
            weighted = weighted.addScaled(c.position(), c.mass());
        }
        Vec3 com = weighted.scale(1.0 / mass);
        List<Child> shifted = new ArrayList<>(children.size());
        Mat3 tensor = Mat3.ZERO;
        for (Child c : children) {
            Vec3 d = c.position().sub(com);
            Mat3 own = Mat3.worldTensor(c.orientation(), c.shape().localInertia(c.mass()));
            double dd = d.dot(d);
            Mat3 offset = new Mat3(
                    dd - d.x() * d.x(), -d.x() * d.y(), -d.x() * d.z(),
                    -d.y() * d.x(), dd - d.y() * d.y(), -d.y() * d.z(),
                    -d.z() * d.x(), -d.z() * d.y(), dd - d.z() * d.z()).scale(c.mass());
            tensor = tensor.add(own).add(offset);
            shifted.add(new Child(c.shape(), d, c.orientation(), c.mass()));
        }
        this.children = List.copyOf(shifted);
        this.totalMass = mass;
        this.centerOfMass = com;
        this.inertia = tensor;
    }

    /**
     * Sub-Collider mit auf den Schwerpunkt bezogenen Positionen (Körperraum).
     *
     * @return unveränderliche Liste
     */
    public List<Child> children() {
        return children;
    }

    /**
     * Gesamtmasse (Summe der Kindmassen).
     *
     * @return Masse in kg
     */
    public double totalMass() {
        return totalMass;
    }

    /**
     * Schwerpunkt im Autorenraum.
     *
     * @return Schwerpunkt
     */
    public Vec3 centerOfMass() {
        return centerOfMass;
    }

    /**
     * Trägheitstensor um den Schwerpunkt für die Gesamtmasse (Achsen des Autorenraums).
     *
     * @return Tensor
     */
    public Mat3 inertiaAboutCenterOfMass() {
        return inertia;
    }

    @Override
    public Vec3 localSupport(Vec3 direction) {
        Vec3 best = null;
        double bestDot = -Double.MAX_VALUE;
        for (Child c : children) {
            Vec3 p = c.position().add(c.orientation().rotate(c.shape().localSupport(
                    c.orientation().inverseRotate(direction))));
            double dot = p.dot(direction);
            if (dot > bestDot) {
                bestDot = dot;
                best = p;
            }
        }
        return best;
    }

    @Override
    public Mat3 localInertia(double mass) {
        return inertia.scale(mass / totalMass);
    }
}
