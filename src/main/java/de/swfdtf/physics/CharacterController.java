package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

/**
 * Kinematischer Character-Controller-Kern ({@code #3643}) auf Basis von Kapsel-Sweeps ({@link SceneQuery}).
 *
 * <p>Die Kapsel ist an der Y-Achse ausgerichtet; {@link #position()} ist ihr Mittelpunkt. Bewegung folgt der
 * Collide-and-Slide-Schleife: Die Kapsel wird entlang der Restbewegung geschwenkt, bis auf die {@linkplain
 * #skinWidth() Skin-Width} vor die Fläche gefahren, die Restbewegung wird an der Fläche projiziert und der Vorgang bis
 * zu {@link #maxIterations()}-mal wiederholt. Horizontal- und Vertikalanteil werden getrennt behandelt:</p>
 * <ul>
 *   <li><b>begehbare Flächen</b> (Winkel zur Senkrechten {@code <= maxSlopeAngle}): horizontale Bewegung läuft mit
 *   erhaltener Geschwindigkeit an der Schräge entlang; die Gravitations-Projektion bricht an begehbaren Flächen ab,
 *   der Charakter rutscht nicht ab;</li>
 *   <li><b>zu steile Flächen</b>: die Restbewegung wird projiziert und nie nach oben gelenkt (kein Erklimmen), die
 *   Gravitation gleitet an ihnen ab;</li>
 *   <li><b>spitze Ecken</b>: bei zwei einander zugewandten Flächen wird entlang der Kreuzungslinie (Crease)
 *   weitergeglitten, statt zwischen den Flächen hin- und herzuspringen.</li>
 * </ul>
 */
public final class CharacterController {

    /** Standard-Skin-Width in Metern. */
    public static final double DEFAULT_SKIN_WIDTH = 0.02;

    private static final double EPSILON = 1.0e-9;

    private final SceneQuery query;
    private final double radius;
    private final double halfSegment;
    private final QueryHit hit = new QueryHit();
    private Vec3 position;
    private double maxSlopeAngle = Math.toRadians(45.0);
    private double skinWidth = DEFAULT_SKIN_WIDTH;
    private double groundSnapDistance = 0.25;
    private int maxIterations = 5;
    private int layerMask = -1;
    private double gravity = 9.81;
    private double verticalVelocity;
    private boolean grounded;
    private Vec3 groundNormal = Vec3.UNIT_Y;

    /**
     * Erzeugt einen Controller.
     *
     * @param query    Szenenabfrage der Welt, gegen die geschwenkt wird
     * @param radius   Kapselradius (positiv)
     * @param height   Gesamthöhe der Kapsel (mindestens {@code 2 * radius})
     * @param position Startposition des Kapselmittelpunkts
     */
    public CharacterController(SceneQuery query, double radius, double height, Vec3 position) {
        if (!(radius > 0.0) || !(height >= 2.0 * radius)) {
            throw new IllegalArgumentException("radius must be positive and height >= 2 * radius");
        }
        this.query = query;
        this.radius = radius;
        this.halfSegment = height * 0.5 - radius;
        this.position = position;
    }

    /**
     * Mittelpunkt der Kapsel.
     *
     * @return aktuelle Position
     */
    public Vec3 position() {
        return position;
    }

    /**
     * Setzt die Position (Teleport) und verwirft Fall-Geschwindigkeit und Bodenkontakt.
     *
     * @param position neue Position
     */
    public void setPosition(Vec3 position) {
        this.position = position;
        this.verticalVelocity = 0.0;
        this.grounded = false;
    }

    /**
     * Steilster begehbarer Neigungswinkel.
     *
     * @return Winkel in rad
     */
    public double maxSlopeAngle() {
        return maxSlopeAngle;
    }

    /**
     * Setzt den steilsten begehbaren Neigungswinkel.
     *
     * @param radians Winkel zwischen Fläche und Horizontale in rad ({@code 0 < radians < π/2})
     */
    public void setMaxSlopeAngle(double radians) {
        if (!(radians > 0.0 && radians < Math.PI / 2.0)) {
            throw new IllegalArgumentException("maxSlopeAngle must be in (0, pi/2)");
        }
        this.maxSlopeAngle = radians;
    }

    /**
     * Abstand, den die Kapsel zu Flächen einhält.
     *
     * @return Skin-Width in Metern
     */
    public double skinWidth() {
        return skinWidth;
    }

    /**
     * Setzt die Skin-Width.
     *
     * @param skinWidth Abstand zu Flächen in Metern (positiv)
     */
    public void setSkinWidth(double skinWidth) {
        if (!(skinWidth > 0.0)) {
            throw new IllegalArgumentException("skinWidth must be positive");
        }
        this.skinWidth = skinWidth;
    }

    /**
     * Maximale Slide-Iterationen je Bewegung.
     *
     * @return Iterationszahl
     */
    public int maxIterations() {
        return maxIterations;
    }

    /**
     * Setzt die maximale Zahl der Slide-Iterationen.
     *
     * @param maxIterations mindestens 1
     */
    public void setMaxIterations(int maxIterations) {
        if (maxIterations < 1) {
            throw new IllegalArgumentException("maxIterations must be >= 1");
        }
        this.maxIterations = maxIterations;
    }

    /**
     * Setzt die Layer-Maske der Sweeps.
     *
     * @param layerMask Maske ({@code -1} = alle)
     */
    public void setLayerMask(int layerMask) {
        this.layerMask = layerMask;
    }

    /**
     * Setzt die Fallbeschleunigung für {@link #update(Vec3, double)}.
     *
     * @param gravity Beschleunigung in m/s² (positiv = nach unten)
     */
    public void setGravity(double gravity) {
        this.gravity = gravity;
    }

    /**
     * Ob die Kapsel auf einer begehbaren Fläche steht.
     *
     * @return {@code true} bei Bodenkontakt
     */
    public boolean isGrounded() {
        return grounded;
    }

    /**
     * Normale der Standfläche (Senkrechte, solange nicht {@link #isGrounded()}).
     *
     * @return Einheitsnormale
     */
    public Vec3 groundNormal() {
        return groundNormal;
    }

    /**
     * Aktuelle Fall-Geschwindigkeit (nach oben positiv).
     *
     * @return Vertikalgeschwindigkeit in m/s
     */
    public double verticalVelocity() {
        return verticalVelocity;
    }

    /**
     * Setzt die Vertikalgeschwindigkeit (z. B. Sprung) und löst den Bodenkontakt.
     *
     * @param verticalVelocity Geschwindigkeit in m/s (nach oben positiv)
     */
    public void setVerticalVelocity(double verticalVelocity) {
        this.verticalVelocity = verticalVelocity;
        if (verticalVelocity > 0.0) {
            grounded = false;
        }
    }

    /**
     * Ein Zeitschritt: Gravitation integrieren und {@code horizontalVelocity * dt} plus Fallbewegung ausführen.
     *
     * @param horizontalVelocity gewünschte Horizontalgeschwindigkeit (die Y-Komponente wird ignoriert)
     * @param dt                 Schrittweite in Sekunden
     * @return tatsächliche Verschiebung
     */
    public Vec3 update(Vec3 horizontalVelocity, double dt) {
        if (grounded && verticalVelocity < 0.0) {
            verticalVelocity = 0.0;
        } else if (!grounded) {
            verticalVelocity -= gravity * dt;
        }
        Vec3 wanted = new Vec3(horizontalVelocity.x() * dt, grounded ? 0.0 : verticalVelocity * dt,
                horizontalVelocity.z() * dt);
        return move(wanted);
    }

    /**
     * Bewegt den Charakter um {@code displacement} mit Collide-and-Slide.
     *
     * @param displacement gewünschte Verschiebung
     * @return tatsächliche Verschiebung
     */
    public Vec3 move(Vec3 displacement) {
        Vec3 start = position;
        boolean wasGrounded = grounded;
        Vec3 horizontal = new Vec3(displacement.x(), 0.0, displacement.z());
        if (horizontal.lengthSquared() > EPSILON * EPSILON) {
            slide(horizontal, false);
        }
        if (Math.abs(displacement.y()) > EPSILON) {
            slide(new Vec3(0.0, displacement.y(), 0.0), true);
        }
        if (wasGrounded && displacement.y() <= 0.0) {
            snapToGround();
        }
        probeGround();
        return position.sub(start);
    }

    private boolean sweep(Vec3 dir, double distance) {
        return query.capsuleCast(position.x(), position.y() - halfSegment, position.z(), position.x(),
                position.y() + halfSegment, position.z(), radius, dir.x(), dir.y(), dir.z(), distance, layerMask, hit);
    }

    private boolean walkable(Vec3 normal) {
        return Math.acos(Math.max(-1.0, Math.min(1.0, normal.y()))) <= maxSlopeAngle + 1e-9;
    }

    /** Collide-and-Slide-Schleife für eine Teilbewegung ({@code gravityPass}: reine Vertikalbewegung). */
    private void slide(Vec3 motion, boolean gravityPass) {
        Vec3 remaining = motion;
        Vec3 previousNormal = null;
        for (int iteration = 0; iteration < maxIterations; iteration++) {
            double distance = remaining.length();
            if (distance < EPSILON) {
                return;
            }
            Vec3 dir = remaining.scale(1.0 / distance);
            if (!sweep(dir, distance + skinWidth)) {
                position = position.add(remaining);
                return;
            }
            double travel = Math.max(0.0, hit.distance() - skinWidth);
            if (travel > distance) {
                travel = distance;
            }
            position = position.addScaled(dir, travel);
            Vec3 leftover = remaining.sub(dir.scale(travel));
            Vec3 normal = hit.normal();
            if (gravityPass) {
                if (motion.y() > 0.0) {
                    verticalVelocity = Math.min(verticalVelocity, 0.0);
                    return;
                }
                if (walkable(normal)) {
                    return; // Standfläche: nicht abrutschen
                }
            }
            boolean walkable = walkable(normal);
            Vec3 projected = leftover.sub(normal.scale(leftover.dot(normal)));
            if (previousNormal != null && previousNormal.dot(normal) < -EPSILON) {
                // Spitze Ecke: entlang der Kreuzungslinie beider Flächen weitergleiten.
                Vec3 crease = previousNormal.cross(normal);
                double length = crease.length();
                projected = length < EPSILON ? Vec3.ZERO : crease.scale(leftover.dot(crease) / (length * length));
            } else if (walkable && !gravityPass && projected.lengthSquared() > EPSILON * EPSILON) {
                // Begehbare Schräge: Geschwindigkeit entlang der Fläche erhalten.
                projected = projected.scale(leftover.length() / projected.length());
            } else if (!walkable && !gravityPass) {
                // Steile Wand: wie eine senkrechte Wand behandeln (nur horizontal entlang), nie erklimmen.
                Vec3 horizontalNormal = new Vec3(normal.x(), 0.0, normal.z());
                double length = horizontalNormal.length();
                Vec3 flat = new Vec3(leftover.x(), 0.0, leftover.z());
                projected = length < EPSILON ? Vec3.ZERO
                        : flat.sub(horizontalNormal.scale(flat.dot(horizontalNormal) / (length * length)));
            }
            previousNormal = normal;
            remaining = projected;
        }
    }

    /** Hält die Kapsel beim Bergab-Gehen auf dem Boden (kurzer Sweep nach unten). */
    private void snapToGround() {
        if (sweep(new Vec3(0.0, -1.0, 0.0), groundSnapDistance + skinWidth)) {
            double travel = Math.max(0.0, hit.distance() - skinWidth);
            if (walkable(hit.normal())) {
                position = position.add(new Vec3(0.0, -travel, 0.0));
            }
        }
    }

    private void probeGround() {
        if (verticalVelocity > 0.0 && !grounded) {
            groundNormal = Vec3.UNIT_Y;
            return;
        }
        if (sweep(new Vec3(0.0, -1.0, 0.0), skinWidth * 2.0 + 0.01) && walkable(hit.normal())) {
            grounded = true;
            groundNormal = hit.normal();
            if (verticalVelocity < 0.0) {
                verticalVelocity = 0.0;
            }
        } else {
            grounded = false;
            groundNormal = Vec3.UNIT_Y;
        }
    }
}
