package de.swfdtf.world;

import de.swfdtf.math.Vec3;

import java.util.List;
import java.util.Objects;

/**
 * Bidirektionales Portal zwischen zwei {@link WorldSpace}s ({@code #3826}): ein Rechteck mit derselben Orientierung in
 * beiden Räumen, dessen Mittelpunkte sich nur durch eine Translation unterscheiden.
 *
 * <p>Konvention: In Raum {@link #spaceA()} liegt die eigene Welt auf der Vorderseite ({@code +normal}); man
 * durchschreitet das Portal von vorn nach hinten. In Raum {@link #spaceB()} liegt die eigene Welt auf der Rückseite;
 * man kehrt von hinten nach vorn zurück. Da nur verschoben wird, bleiben Richtungen (also Geschwindigkeiten)
 * beim Transfer bitgenau erhalten.</p>
 */
public final class WorldPortal {

    private final int id;
    private final WorldSpace spaceA;
    private final WorldSpace spaceB;
    private final Vec3 centerA;
    private final Vec3 centerB;
    private final Vec3 normal;
    private final Vec3 up;
    private final Vec3 right;
    private final double halfWidth;
    private final double halfHeight;

    WorldPortal(int id, WorldSpace spaceA, Vec3 centerA, WorldSpace spaceB, Vec3 centerB, Vec3 normal, Vec3 up,
                double halfWidth, double halfHeight) {
        if (spaceA.equals(spaceB)) {
            throw new IllegalArgumentException("Portal muss zwei verschiedene Räume verbinden");
        }
        if (!(halfWidth > 0.0) || !(halfHeight > 0.0)) {
            throw new IllegalArgumentException("Portalmaße müssen positiv sein");
        }
        this.id = id;
        this.spaceA = spaceA;
        this.spaceB = spaceB;
        this.centerA = Objects.requireNonNull(centerA, "centerA");
        this.centerB = Objects.requireNonNull(centerB, "centerB");
        this.normal = normal.normalize();
        Vec3 r = up.cross(this.normal);
        if (r.lengthSquared() < 1e-18) {
            throw new IllegalArgumentException("up darf nicht parallel zur Normale sein");
        }
        this.right = r.normalize();
        this.up = this.normal.cross(this.right);
        this.halfWidth = halfWidth;
        this.halfHeight = halfHeight;
    }

    /**
     * Portal-ID.
     *
     * @return ID
     */
    public int id() {
        return id;
    }

    /**
     * Raum A (eigene Welt auf der Vorderseite).
     *
     * @return Raum
     */
    public WorldSpace spaceA() {
        return spaceA;
    }

    /**
     * Raum B (eigene Welt auf der Rückseite).
     *
     * @return Raum
     */
    public WorldSpace spaceB() {
        return spaceB;
    }

    /**
     * Ob das Portal den Raum berührt.
     *
     * @param space Raum
     * @return {@code true} für A oder B
     */
    public boolean touches(WorldSpace space) {
        return spaceA.equals(space) || spaceB.equals(space);
    }

    /**
     * Gegenüberliegender Raum.
     *
     * @param space A oder B
     * @return der andere Raum
     */
    public WorldSpace other(WorldSpace space) {
        return isA(space) ? spaceB : spaceA;
    }

    private boolean isA(WorldSpace space) {
        if (spaceA.equals(space)) {
            return true;
        }
        if (spaceB.equals(space)) {
            return false;
        }
        throw new IllegalArgumentException("Portal " + id + " berührt Raum " + space.name() + " nicht");
    }

    /**
     * Mittelpunkt in Koordinaten eines Raums.
     *
     * @param space A oder B
     * @return Mittelpunkt
     */
    public Vec3 center(WorldSpace space) {
        return isA(space) ? centerA : centerB;
    }

    /**
     * Translation von Koordinaten des Raums {@code from} in den gegenüberliegenden Raum.
     *
     * @param from A oder B
     * @return Versatz
     */
    public Vec3 offsetFrom(WorldSpace from) {
        return isA(from) ? centerB.sub(centerA) : centerA.sub(centerB);
    }

    /**
     * Normale (Vorderseite, Einheitsvektor).
     *
     * @return Normale
     */
    public Vec3 normal() {
        return normal;
    }

    /**
     * Orthonormierter Oben-Vektor in der Portalebene.
     *
     * @return Oben
     */
    public Vec3 up() {
        return up;
    }

    /**
     * Rechts-Vektor in der Portalebene.
     *
     * @return Rechts
     */
    public Vec3 right() {
        return right;
    }

    /**
     * Halbe Breite.
     *
     * @return Breite / 2
     */
    public double halfWidth() {
        return halfWidth;
    }

    /**
     * Halbe Höhe.
     *
     * @return Höhe / 2
     */
    public double halfHeight() {
        return halfHeight;
    }

    /**
     * Vorzeichenbehafteter Abstand zur Portalebene in einem Raum, so orientiert, dass die eigene Welt des Raums
     * positiv ist.
     *
     * @param space A oder B
     * @param p     Punkt in Koordinaten von {@code space}
     * @return Abstand (positiv = eigene Seite)
     */
    public double sideDistance(WorldSpace space, Vec3 p) {
        double d = normal.dot(p.sub(center(space)));
        return isA(space) ? d : -d;
    }

    /**
     * Die vier Ecken der Öffnung in Koordinaten eines Raums.
     *
     * @param space A oder B
     * @return Ecken (konvexes Viereck)
     */
    public List<Vec3> corners(WorldSpace space) {
        Vec3 c = center(space);
        Vec3 rw = right.scale(halfWidth);
        Vec3 uh = up.scale(halfHeight);
        return List.of(c.sub(rw).sub(uh), c.add(rw).sub(uh), c.add(rw).add(uh), c.sub(rw).add(uh));
    }

    /**
     * Ob ein Bewegungssegment das Portal von der eigenen Seite des Raums aus durch die Öffnung durchquert.
     *
     * @param space Raum, in dem sich der Körper befindet
     * @param from  Startpunkt
     * @param to    Endpunkt
     * @return {@code true} bei Durchquerung
     */
    public boolean crossedBy(WorldSpace space, Vec3 from, Vec3 to) {
        double d0 = sideDistance(space, from);
        double d1 = sideDistance(space, to);
        if (!(d0 >= 0.0) || !(d1 < 0.0)) {
            return false;
        }
        double t = d0 / (d0 - d1);
        Vec3 hit = from.lerp(to, t).sub(center(space));
        return Math.abs(hit.dot(right)) <= halfWidth && Math.abs(hit.dot(up)) <= halfHeight;
    }
}
