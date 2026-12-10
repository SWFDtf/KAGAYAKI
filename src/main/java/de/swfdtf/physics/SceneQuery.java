package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.List;

/**
 * Räumliche Abfragen über den Dynamic-AABB-Tree einer {@link PhysicsWorld} ({@code #3636}, {@code #3637}).
 *
 * <p><b>Strahlen</b> ({@code #3636}): {@link #raycastFirst}, {@link #raycastAll} und {@link #raycastAny} traversieren
 * den BVH entlang des Strahls (nahe Knoten zuerst), beschneiden Teilbäume jenseits der besten Distanz (Early-Exit,
 * Distanz-Grenze) und filtern per {@link LayerSource} gegen eine Layer-Maske. Quader und Kugeln werden analytisch
 * getroffen (Slab-Test bzw. quadratische Gleichung), alle übrigen konvexen Formen über einen GJK-Strahltest
 * ({@link GjkRay}); die Normale ist exakt, die UV-Koordinaten sind: Quader {@code [0, 1]} je Fläche (Achsenreihenfolge
 * {@code (a+1) mod 3, (a+2) mod 3} der getroffenen Achse {@code a} im Körperraum), Kugel (Längen-/Breitengrad
 * {@code [0, 1]} im Körperraum), sonst planare Projektion des Körperraum-Trefferpunkts in Metern auf die beiden
 * Nebenachsen der dominanten Normalenachse. Beginnt ein Strahl im Inneren, ist die Distanz 0 und
 * {@link QueryHit#startedInside()} gesetzt. Bei gleicher Distanz gewinnt die kleinere Körper-ID.</p>
 *
 * <p><b>Shape-Casts</b> ({@code #3637}): {@link #sphereCast}, {@link #boxCast} und {@link #capsuleCast} liefern die
 * exakte Time-of-Impact-Distanz und die Normale (vom getroffenen Körper zur gecasteten Form hin) über denselben
 * GJK-Sweep gegen die Minkowski-Differenz. {@link #overlapSphere}, {@link #overlapBox} und {@link #overlapAabb}
 * liefern alle Körper, deren Form die Abfrageform berührt oder durchdringt (exakte Form, nicht nur AABB).</p>
 *
 * <p>Alle Abfragen laufen mit {@code double}-Primitiven und wiederverwendbaren Ergebnisobjekten ({@link QueryHit},
 * {@link QueryHitList}, {@link BodyList}) ohne Heap-Allokation für Quader, Kugeln und {@link ConvexHullShape}; für
 * andere {@link ConvexShape}-Typen fällt die Stützfunktion auf eine allokierende Variante zurück. Die Abfragen sehen
 * den Stand des letzten {@link PhysicsWorld#step(double)} (fette Broadphase-Boxen) plus direkt angelegte/entfernte
 * Körper; die exakten Formtests nutzen die aktuelle Pose. Eine Instanz ist nicht thread-sicher; mehrere Instanzen
 * (je Thread eine) dürfen dieselbe Welt gleichzeitig abfragen, solange sie nicht gleichzeitig verändert wird.</p>
 */
public final class SceneQuery {

    /** Liefert die Layer-Bits eines Körpers (Bit gesetzt = Körper gehört zu dieser Layer). */
    @FunctionalInterface
    public interface LayerSource {
        /**
         * Layer-Bits des Körpers.
         *
         * @param body Körper
         * @return 32-Bit-Layer-Maske
         */
        int layerBits(RigidBody body);
    }

    private static final int MODE_FIRST = 0;
    private static final int MODE_ANY = 1;
    private static final int MODE_ALL = 2;
    private static final int MODE_CAST = 3;
    private static final int MODE_OVERLAP = 4;

    private final PhysicsWorld world;
    private final Visitor visitor = new Visitor();
    private final DynamicAabbTree.RayCursor cursor = new DynamicAabbTree.RayCursor();
    private final GjkRay gjk = new GjkRay();
    private final ConvexSupport.Box colliderBox = new ConvexSupport.Box();
    private final ConvexSupport.Sphere colliderSphere = new ConvexSupport.Sphere();
    private final ConvexSupport.Hull colliderHull = new ConvexSupport.Hull();
    private final ConvexSupport.Generic colliderGeneric = new ConvexSupport.Generic();
    private final ConvexSupport.Sphere castSphere = new ConvexSupport.Sphere();
    private final ConvexSupport.Box castBox = new ConvexSupport.Box();
    private final ConvexSupport.Capsule castCapsule = new ConvexSupport.Capsule();
    private final QueryHit scratch = new QueryHit();
    private final double[] localOrigin = new double[3];
    private final double[] localDirection = new double[3];
    private final double[] halfExtents = new double[3];
    private final double[] tmp = new double[3];
    private LayerSource layerSource = RigidBody::categoryBits;
    private RigidBody[] bodiesById = new RigidBody[0];
    private int version = -1;

    private double rayOx;
    private double rayOy;
    private double rayOz;
    private double rayDx;
    private double rayDy;
    private double rayDz;
    private ConvexSupport caster;
    private double casterRefX;
    private double casterRefY;
    private double casterRefZ;
    private double casterEx;
    private double casterEy;
    private double casterEz;
    private final ConvexSupport.Triangle terrainTriangle = new ConvexSupport.Triangle();

    /**
     * Erzeugt die Abfrage-Engine für eine Welt.
     *
     * @param world Welt, deren Broadphase-Tree benutzt wird
     */
    public SceneQuery(PhysicsWorld world) {
        this.world = world;
    }

    /**
     * Setzt die Quelle der Layer-Bits (Standard: {@link RigidBody#categoryBits()}, Standard-Kategorie 1).
     *
     * @param source Layer-Quelle, z. B. die Kategorie-Bits des Kollisionsfilters
     */
    public void setLayerSource(LayerSource source) {
        this.layerSource = source;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Strahlen
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Nächster Strahltreffer.
     *
     * @param origin      Ursprung
     * @param direction   Richtung (wird normiert)
     * @param maxDistance maximale Distanz
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @param out         Ergebnis (wird überschrieben)
     * @return {@code true} bei Treffer
     */
    public boolean raycastFirst(Vec3 origin, Vec3 direction, double maxDistance, int layerMask, QueryHit out) {
        return raycastFirst(origin.x(), origin.y(), origin.z(), direction.x(), direction.y(), direction.z(),
                maxDistance, layerMask, out);
    }

    /**
     * Nächster Strahltreffer (primitive Variante).
     *
     * @param ox          Ursprung x
     * @param oy          Ursprung y
     * @param oz          Ursprung z
     * @param dx          Richtung x (wird normiert)
     * @param dy          Richtung y
     * @param dz          Richtung z
     * @param maxDistance maximale Distanz (nicht negativ)
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @param out         Ergebnis (wird überschrieben)
     * @return {@code true} bei Treffer
     */
    public boolean raycastFirst(double ox, double oy, double oz, double dx, double dy, double dz,
                                double maxDistance, int layerMask, QueryHit out) {
        out.clear();
        if (!beginRay(ox, oy, oz, dx, dy, dz, maxDistance)) {
            return false;
        }
        visitor.begin(MODE_FIRST, layerMask, out, null);
        runRay(maxDistance, 0.0, 0.0, 0.0);
        return out.body() != null;
    }

    /**
     * Beliebiger Strahltreffer (bricht beim ersten Treffer ab, z. B. für Sichtlinien-Tests).
     *
     * @param ox          Ursprung x
     * @param oy          Ursprung y
     * @param oz          Ursprung z
     * @param dx          Richtung x (wird normiert)
     * @param dy          Richtung y
     * @param dz          Richtung z
     * @param maxDistance maximale Distanz
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @return {@code true}, wenn irgendein Körper getroffen wird
     */
    public boolean raycastAny(double ox, double oy, double oz, double dx, double dy, double dz,
                              double maxDistance, int layerMask) {
        if (!beginRay(ox, oy, oz, dx, dy, dz, maxDistance)) {
            return false;
        }
        visitor.begin(MODE_ANY, layerMask, null, null);
        runRay(maxDistance, 0.0, 0.0, 0.0);
        return visitor.found;
    }

    /**
     * Beliebiger Strahltreffer (Vektor-Variante).
     *
     * @param origin      Ursprung
     * @param direction   Richtung (wird normiert)
     * @param maxDistance maximale Distanz
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @return {@code true}, wenn irgendein Körper getroffen wird
     */
    public boolean raycastAny(Vec3 origin, Vec3 direction, double maxDistance, int layerMask) {
        return raycastAny(origin.x(), origin.y(), origin.z(), direction.x(), direction.y(), direction.z(),
                maxDistance, layerMask);
    }

    /**
     * Alle Strahltreffer, aufsteigend nach Distanz sortiert.
     *
     * @param ox          Ursprung x
     * @param oy          Ursprung y
     * @param oz          Ursprung z
     * @param dx          Richtung x (wird normiert)
     * @param dy          Richtung y
     * @param dz          Richtung z
     * @param maxDistance maximale Distanz
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @param out         Ergebnisliste (wird zuerst geleert)
     * @return Zahl der Treffer
     */
    public int raycastAll(double ox, double oy, double oz, double dx, double dy, double dz,
                          double maxDistance, int layerMask, QueryHitList out) {
        out.clear();
        if (!beginRay(ox, oy, oz, dx, dy, dz, maxDistance)) {
            return 0;
        }
        visitor.begin(MODE_ALL, layerMask, null, out);
        runRay(maxDistance, 0.0, 0.0, 0.0);
        out.sort();
        return out.size();
    }

    /**
     * Alle Strahltreffer (Vektor-Variante).
     *
     * @param origin      Ursprung
     * @param direction   Richtung (wird normiert)
     * @param maxDistance maximale Distanz
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @param out         Ergebnisliste (wird zuerst geleert)
     * @return Zahl der Treffer
     */
    public int raycastAll(Vec3 origin, Vec3 direction, double maxDistance, int layerMask, QueryHitList out) {
        return raycastAll(origin.x(), origin.y(), origin.z(), direction.x(), direction.y(), direction.z(),
                maxDistance, layerMask, out);
    }

    /**
     * Lineare Referenzsuche (ohne BVH) für den nächsten Treffer; dient Vergleichen und Tests.
     *
     * @param ox          Ursprung x
     * @param oy          Ursprung y
     * @param oz          Ursprung z
     * @param dx          Richtung x (wird normiert)
     * @param dy          Richtung y
     * @param dz          Richtung z
     * @param maxDistance maximale Distanz
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @param out         Ergebnis (wird überschrieben)
     * @return {@code true} bei Treffer
     */
    public boolean raycastFirstLinear(double ox, double oy, double oz, double dx, double dy, double dz,
                                      double maxDistance, int layerMask, QueryHit out) {
        out.clear();
        if (!beginRay(ox, oy, oz, dx, dy, dz, maxDistance)) {
            return false;
        }
        List<RigidBody> bodies = world.bodies();
        for (int i = 0, n = bodies.size(); i < n; i++) {
            RigidBody body = bodies.get(i);
            if ((layerSource.layerBits(body) & layerMask) == 0) {
                continue;
            }
            double limit = out.body() == null ? maxDistance : Math.min(maxDistance, out.distance());
            if (rayBody(body, limit, scratch) && better(scratch, out)) {
                out.copyFrom(scratch);
            }
        }
        return out.body() != null;
    }

    private boolean beginRay(double ox, double oy, double oz, double dx, double dy, double dz, double maxDistance) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!(len > 0.0) || !(maxDistance >= 0.0)) {
            return false;
        }
        refresh();
        rayOx = ox;
        rayOy = oy;
        rayOz = oz;
        rayDx = dx / len;
        rayDy = dy / len;
        rayDz = dz / len;
        return true;
    }

    private void runRay(double maxT, double ex, double ey, double ez) {
        world.tree().raycast(cursor, rayOx, rayOy, rayOz, rayDx, rayDy, rayDz, maxT, ex, ey, ez, visitor);
    }

    // ---------------------------------------------------------------------------------------------------------
    // Shape-Casts
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Kugel-Cast: bewegt eine Kugel entlang einer Richtung und liefert den ersten Kontakt.
     *
     * @param cx          Mittelpunkt x
     * @param cy          Mittelpunkt y
     * @param cz          Mittelpunkt z
     * @param radius      Radius (positiv)
     * @param dx          Richtung x (wird normiert)
     * @param dy          Richtung y
     * @param dz          Richtung z
     * @param maxDistance maximale Distanz
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @param out         Ergebnis: TOI-Distanz, Normale zur Kugel hin, Kontaktpunkt auf dem Körper
     * @return {@code true} bei Treffer
     */
    public boolean sphereCast(double cx, double cy, double cz, double radius, double dx, double dy, double dz,
                              double maxDistance, int layerMask, QueryHit out) {
        castSphere.px = cx;
        castSphere.py = cy;
        castSphere.pz = cz;
        castSphere.radius = radius;
        return cast(castSphere, cx, cy, cz, radius, radius, radius, dx, dy, dz, maxDistance, layerMask, out);
    }

    /**
     * Quader-Cast mit beliebiger Orientierung.
     *
     * @param cx          Mittelpunkt x
     * @param cy          Mittelpunkt y
     * @param cz          Mittelpunkt z
     * @param hx          halbe Kante x (Körperraum der Box)
     * @param hy          halbe Kante y
     * @param hz          halbe Kante z
     * @param orientation Orientierung der Box
     * @param dx          Richtung x (wird normiert)
     * @param dy          Richtung y
     * @param dz          Richtung z
     * @param maxDistance maximale Distanz
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @param out         Ergebnis
     * @return {@code true} bei Treffer
     */
    public boolean boxCast(double cx, double cy, double cz, double hx, double hy, double hz, Quat orientation,
                           double dx, double dy, double dz, double maxDistance, int layerMask, QueryHit out) {
        castBox.px = cx;
        castBox.py = cy;
        castBox.pz = cz;
        castBox.setRotation(orientation.x(), orientation.y(), orientation.z(), orientation.w());
        castBox.setHalf(hx, hy, hz);
        double[] r = castBox.rot;
        double ex = Math.abs(r[0]) * hx + Math.abs(r[1]) * hy + Math.abs(r[2]) * hz;
        double ey = Math.abs(r[3]) * hx + Math.abs(r[4]) * hy + Math.abs(r[5]) * hz;
        double ez = Math.abs(r[6]) * hx + Math.abs(r[7]) * hy + Math.abs(r[8]) * hz;
        return cast(castBox, cx, cy, cz, ex, ey, ez, dx, dy, dz, maxDistance, layerMask, out);
    }

    /**
     * Kapsel-Cast.
     *
     * @param x0          Segmentanfang x
     * @param y0          Segmentanfang y
     * @param z0          Segmentanfang z
     * @param x1          Segmentende x
     * @param y1          Segmentende y
     * @param z1          Segmentende z
     * @param radius      Radius (positiv)
     * @param dx          Richtung x (wird normiert)
     * @param dy          Richtung y
     * @param dz          Richtung z
     * @param maxDistance maximale Distanz
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @param out         Ergebnis
     * @return {@code true} bei Treffer
     */
    public boolean capsuleCast(double x0, double y0, double z0, double x1, double y1, double z1, double radius,
                               double dx, double dy, double dz, double maxDistance, int layerMask, QueryHit out) {
        castCapsule.x0 = x0;
        castCapsule.y0 = y0;
        castCapsule.z0 = z0;
        castCapsule.x1 = x1;
        castCapsule.y1 = y1;
        castCapsule.z1 = z1;
        castCapsule.radius = radius;
        double ex = Math.abs(x1 - x0) * 0.5 + radius;
        double ey = Math.abs(y1 - y0) * 0.5 + radius;
        double ez = Math.abs(z1 - z0) * 0.5 + radius;
        return cast(castCapsule, (x0 + x1) * 0.5, (y0 + y1) * 0.5, (z0 + z1) * 0.5, ex, ey, ez,
                dx, dy, dz, maxDistance, layerMask, out);
    }

    private boolean cast(ConvexSupport shape, double rx, double ry, double rz, double ex, double ey, double ez,
                         double dx, double dy, double dz, double maxDistance, int layerMask, QueryHit out) {
        out.clear();
        if (!beginRay(rx, ry, rz, dx, dy, dz, maxDistance)) {
            return false;
        }
        caster = shape;
        casterRefX = rx;
        casterRefY = ry;
        casterRefZ = rz;
        casterEx = ex;
        casterEy = ey;
        casterEz = ez;
        visitor.begin(MODE_CAST, layerMask, out, null);
        runRay(maxDistance, ex, ey, ez);
        return out.body() != null;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Überlappungen
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Alle Körper, die eine Kugel berühren oder durchdringen.
     *
     * @param cx        Mittelpunkt x
     * @param cy        Mittelpunkt y
     * @param cz        Mittelpunkt z
     * @param radius    Radius (positiv)
     * @param layerMask Layer-Maske ({@code -1} = alle)
     * @param out       Ergebnisliste (wird zuerst geleert), aufsteigend nach Körper-ID
     * @return Zahl der Körper
     */
    public int overlapSphere(double cx, double cy, double cz, double radius, int layerMask, BodyList out) {
        castSphere.px = cx;
        castSphere.py = cy;
        castSphere.pz = cz;
        castSphere.radius = radius;
        return overlap(castSphere, cx, cy, cz, cx - radius, cy - radius, cz - radius,
                cx + radius, cy + radius, cz + radius, layerMask, out);
    }

    /**
     * Alle Körper, die einen orientierten Quader berühren oder durchdringen.
     *
     * @param cx          Mittelpunkt x
     * @param cy          Mittelpunkt y
     * @param cz          Mittelpunkt z
     * @param hx          halbe Kante x
     * @param hy          halbe Kante y
     * @param hz          halbe Kante z
     * @param orientation Orientierung der Box
     * @param layerMask   Layer-Maske ({@code -1} = alle)
     * @param out         Ergebnisliste (wird zuerst geleert), aufsteigend nach Körper-ID
     * @return Zahl der Körper
     */
    public int overlapBox(double cx, double cy, double cz, double hx, double hy, double hz, Quat orientation,
                          int layerMask, BodyList out) {
        castBox.px = cx;
        castBox.py = cy;
        castBox.pz = cz;
        castBox.setRotation(orientation.x(), orientation.y(), orientation.z(), orientation.w());
        castBox.setHalf(hx, hy, hz);
        double[] r = castBox.rot;
        double ex = Math.abs(r[0]) * hx + Math.abs(r[1]) * hy + Math.abs(r[2]) * hz;
        double ey = Math.abs(r[3]) * hx + Math.abs(r[4]) * hy + Math.abs(r[5]) * hz;
        double ez = Math.abs(r[6]) * hx + Math.abs(r[7]) * hy + Math.abs(r[8]) * hz;
        return overlap(castBox, cx, cy, cz, cx - ex, cy - ey, cz - ez, cx + ex, cy + ey, cz + ez, layerMask, out);
    }

    /**
     * Alle Körper, die eine achsenparallele Box berühren oder durchdringen (exakter Formtest, nicht nur AABB).
     *
     * @param minX      Minimum x
     * @param minY      Minimum y
     * @param minZ      Minimum z
     * @param maxX      Maximum x
     * @param maxY      Maximum y
     * @param maxZ      Maximum z
     * @param layerMask Layer-Maske ({@code -1} = alle)
     * @param out       Ergebnisliste (wird zuerst geleert), aufsteigend nach Körper-ID
     * @return Zahl der Körper
     */
    public int overlapAabb(double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
                           int layerMask, BodyList out) {
        double cx = (minX + maxX) * 0.5;
        double cy = (minY + maxY) * 0.5;
        double cz = (minZ + maxZ) * 0.5;
        castBox.px = cx;
        castBox.py = cy;
        castBox.pz = cz;
        castBox.setRotation(0.0, 0.0, 0.0, 1.0);
        castBox.setHalf((maxX - minX) * 0.5, (maxY - minY) * 0.5, (maxZ - minZ) * 0.5);
        return overlap(castBox, cx, cy, cz, minX, minY, minZ, maxX, maxY, maxZ, layerMask, out);
    }

    private int overlap(ConvexSupport shape, double rx, double ry, double rz,
                        double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
                        int layerMask, BodyList out) {
        out.clear();
        refresh();
        caster = shape;
        casterRefX = rx;
        casterRefY = ry;
        casterRefZ = rz;
        casterEx = (maxX - minX) * 0.5;
        casterEy = (maxY - minY) * 0.5;
        casterEz = (maxZ - minZ) * 0.5;
        visitor.beginOverlap(layerMask, out);
        world.tree().query(minX, minY, minZ, maxX, maxY, maxZ, visitor);
        out.sortById();
        return out.size();
    }

    // ---------------------------------------------------------------------------------------------------------
    // Innenleben
    // ---------------------------------------------------------------------------------------------------------

    /** Baut die Id-Tabelle neu, wenn Körper hinzukamen oder entfernt wurden. */
    private void refresh() {
        int current = world.structureVersion();
        if (current == version) {
            return;
        }
        List<RigidBody> bodies = world.bodies();
        int max = -1;
        for (int i = 0, n = bodies.size(); i < n; i++) {
            max = Math.max(max, bodies.get(i).id());
        }
        bodiesById = new RigidBody[max + 1];
        for (int i = 0, n = bodies.size(); i < n; i++) {
            RigidBody b = bodies.get(i);
            bodiesById[b.id()] = b;
        }
        version = current;
    }

    private static boolean better(QueryHit candidate, QueryHit best) {
        if (best.body() == null) {
            return true;
        }
        return candidate.distance() < best.distance()
                || (candidate.distance() == best.distance() && candidate.body().id() < best.body().id());
    }

    /** Stützfunktion des ruhenden Kolliders {@code body} in der aktuellen Pose. */
    private ConvexSupport colliderSupport(RigidBody body) {
        ConvexShape shape = body.shape();
        ConvexSupport support;
        if (shape instanceof BoxShape box) {
            colliderBox.setHalf(box.halfExtents().x(), box.halfExtents().y(), box.halfExtents().z());
            support = colliderBox;
        } else if (shape instanceof SphereShape sphere) {
            colliderSphere.radius = sphere.radius();
            support = colliderSphere;
        } else if (shape instanceof ConvexHullShape hull) {
            colliderHull.shape = hull;
            support = colliderHull;
        } else {
            colliderGeneric.shape = shape;
            support = colliderGeneric;
        }
        support.setPose(body.position(), body.orientation());
        return support;
    }

    private boolean castBody(RigidBody body, double maxT, QueryHit out) {
        if (body.shape() instanceof TerrainShape terrain) {
            return castTerrain(body, terrain, maxT, false, out);
        }
        ConvexSupport collider = colliderSupport(body);
        if (!gjk.cast(collider, caster, casterRefX, casterRefY, casterRefZ, rayDx, rayDy, rayDz, maxT)) {
            return false;
        }
        out.set(body, gjk.distance, gjk.pointX, gjk.pointY, gjk.pointZ, gjk.normalX, gjk.normalY, gjk.normalZ,
                0.0, 0.0, gjk.startsInside);
        return true;
    }

    /**
     * Shape-Cast bzw. Überlappung gegen die Dreiecke eines Terrains ({@code #3839}): statt der konvexen Hülle des
     * Geländes wird jedes Dreieck der überstrichenen Box einzeln getestet, sodass Loch-Zellen
     * ({@link HeightfieldShape#setHoleCells}) und Täler für Charakter-Collider und Kamera korrekt sind.
     */
    private boolean castTerrain(RigidBody body, TerrainShape terrain, double maxT, boolean overlapOnly,
                                QueryHit out) {
        double t = overlapOnly ? 0.0 : maxT;
        double wx0 = casterRefX - casterEx + Math.min(0.0, rayDx * t);
        double wy0 = casterRefY - casterEy + Math.min(0.0, rayDy * t);
        double wz0 = casterRefZ - casterEz + Math.min(0.0, rayDz * t);
        double wx1 = casterRefX + casterEx + Math.max(0.0, rayDx * t);
        double wy1 = casterRefY + casterEy + Math.max(0.0, rayDy * t);
        double wz1 = casterRefZ + casterEz + Math.max(0.0, rayDz * t);
        Quat q = body.orientation();
        Vec3 p = body.position();
        double[] lo = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] hi = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (int c = 0; c < 8; c++) {
            invRotate(q, ((c & 1) == 0 ? wx0 : wx1) - p.x(), ((c & 2) == 0 ? wy0 : wy1) - p.y(),
                    ((c & 4) == 0 ? wz0 : wz1) - p.z(), tmp);
            for (int k = 0; k < 3; k++) {
                lo[k] = Math.min(lo[k], tmp[k]);
                hi[k] = Math.max(hi[k], tmp[k]);
            }
        }
        double[] best = {Double.MAX_VALUE, 0, 0, 0, 0, 0, 0, 0};
        boolean[] inside = {false};
        double[] corner = new double[3];
        terrain.query(new Aabb(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]), tri -> {
            for (int c = 0; c < 3; c++) {
                Vec3 v = terrain.vertex(tri, c);
                rotate(q, v.x(), v.y(), v.z(), corner);
                terrainTriangle.v[3 * c] = p.x() + corner[0];
                terrainTriangle.v[3 * c + 1] = p.y() + corner[1];
                terrainTriangle.v[3 * c + 2] = p.z() + corner[2];
            }
            if (overlapOnly) {
                if (gjk.cast(terrainTriangle, caster, casterRefX, casterRefY, casterRefZ, 1.0, 0.0, 0.0, 0.0)) {
                    best[0] = 0.0;
                }
                return;
            }
            if (gjk.cast(terrainTriangle, caster, casterRefX, casterRefY, casterRefZ, rayDx, rayDy, rayDz,
                    Math.min(maxT, best[0]))) {
                if (gjk.distance < best[0]) {
                    best[0] = gjk.distance;
                    best[1] = gjk.pointX;
                    best[2] = gjk.pointY;
                    best[3] = gjk.pointZ;
                    best[4] = gjk.normalX;
                    best[5] = gjk.normalY;
                    best[6] = gjk.normalZ;
                    inside[0] = gjk.startsInside;
                }
            }
        });
        if (best[0] == Double.MAX_VALUE) {
            return false;
        }
        if (!overlapOnly) {
            out.set(body, best[0], best[1], best[2], best[3], best[4], best[5], best[6], 0.0, 0.0, inside[0]);
        }
        return true;
    }

    private boolean overlapsBody(RigidBody body) {
        if (body.shape() instanceof TerrainShape terrain) {
            return castTerrain(body, terrain, 0.0, true, scratch);
        }
        ConvexSupport collider = colliderSupport(body);
        return gjk.cast(collider, caster, casterRefX, casterRefY, casterRefZ, 1.0, 0.0, 0.0, 0.0);
    }

    /** Exakter Strahltest gegen einen Körper; schreibt bei Treffer in {@code out}. */
    private boolean rayBody(RigidBody body, double maxT, QueryHit out) {
        ConvexShape shape = body.shape();
        if (shape instanceof BoxShape box) {
            return rayBox(body, box, maxT, out);
        }
        if (shape instanceof SphereShape sphere) {
            return raySphere(body, sphere.radius(), maxT, out);
        }
        if (shape instanceof TerrainShape terrain) {
            return rayTerrain(body, terrain, maxT, out);
        }
        return rayConvex(body, maxT, out);
    }

    /**
     * Strahl gegen die Dreiecksfläche eines Terrains (Möller-Trumbore je Dreieck, {@code #3838}); die konvexe
     * Ersatzform des {@link TerrainShape} würde dagegen die konvexe Hülle des Geländes treffen.
     */
    private boolean rayTerrain(RigidBody body, TerrainShape terrain, double maxT, QueryHit out) {
        Quat q = body.orientation();
        Vec3 p = body.position();
        invRotate(q, rayOx - p.x(), rayOy - p.y(), rayOz - p.z(), localOrigin);
        invRotate(q, rayDx, rayDy, rayDz, localDirection);
        Aabb bounds = terrain.localBounds();
        double[] lo = {bounds.minX(), bounds.minY(), bounds.minZ()};
        double[] hi = {bounds.maxX(), bounds.maxY(), bounds.maxZ()};
        double t0 = 0.0;
        double t1 = maxT;
        for (int axis = 0; axis < 3; axis++) {
            double o = localOrigin[axis];
            double d = localDirection[axis];
            if (Math.abs(d) < 1e-12) {
                if (o < lo[axis] || o > hi[axis]) {
                    return false;
                }
                continue;
            }
            double ta = (lo[axis] - o) / d;
            double tb = (hi[axis] - o) / d;
            t0 = Math.max(t0, Math.min(ta, tb));
            t1 = Math.min(t1, Math.max(ta, tb));
            if (t0 > t1) {
                return false;
            }
        }
        double ox = localOrigin[0];
        double oy = localOrigin[1];
        double oz = localOrigin[2];
        double dx = localDirection[0];
        double dy = localDirection[1];
        double dz = localDirection[2];
        double eps = 1e-9;
        Aabb segment = new Aabb(
                Math.min(ox + t0 * dx, ox + t1 * dx) - eps, Math.min(oy + t0 * dy, oy + t1 * dy) - eps,
                Math.min(oz + t0 * dz, oz + t1 * dz) - eps, Math.max(ox + t0 * dx, ox + t1 * dx) + eps,
                Math.max(oy + t0 * dy, oy + t1 * dy) + eps, Math.max(oz + t0 * dz, oz + t1 * dz) + eps);
        double[] best = {Double.MAX_VALUE, 0, 0, 0, 0, 0};
        final double tMin = t0;
        final double tMax = t1;
        terrain.query(segment, tri -> {
            Vec3 a = terrain.vertex(tri, 0);
            Vec3 b = terrain.vertex(tri, 1);
            Vec3 c = terrain.vertex(tri, 2);
            double e1x = b.x() - a.x();
            double e1y = b.y() - a.y();
            double e1z = b.z() - a.z();
            double e2x = c.x() - a.x();
            double e2y = c.y() - a.y();
            double e2z = c.z() - a.z();
            double px = dy * e2z - dz * e2y;
            double py = dz * e2x - dx * e2z;
            double pz = dx * e2y - dy * e2x;
            double det = e1x * px + e1y * py + e1z * pz;
            if (Math.abs(det) < 1e-14) {
                return;
            }
            double inv = 1.0 / det;
            double sx = ox - a.x();
            double sy = oy - a.y();
            double sz = oz - a.z();
            double u = (sx * px + sy * py + sz * pz) * inv;
            if (u < -1e-9 || u > 1.0 + 1e-9) {
                return;
            }
            double qx = sy * e1z - sz * e1y;
            double qy = sz * e1x - sx * e1z;
            double qz = sx * e1y - sy * e1x;
            double v = (dx * qx + dy * qy + dz * qz) * inv;
            if (v < -1e-9 || u + v > 1.0 + 1e-9) {
                return;
            }
            double t = (e2x * qx + e2y * qy + e2z * qz) * inv;
            if (t < tMin - eps || t > tMax + eps || t >= best[0]) {
                return;
            }
            double nx = e1y * e2z - e1z * e2y;
            double ny = e1z * e2x - e1x * e2z;
            double nz = e1x * e2y - e1y * e2x;
            double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
            double sign = (nx * dx + ny * dy + nz * dz) > 0.0 ? -1.0 : 1.0;
            best[0] = t;
            best[1] = sign * nx / len;
            best[2] = sign * ny / len;
            best[3] = sign * nz / len;
            best[4] = u;
            best[5] = v;
        });
        if (best[0] == Double.MAX_VALUE) {
            return false;
        }
        rotate(q, best[1], best[2], best[3], tmp);
        double t = Math.max(0.0, best[0]);
        out.set(body, t, rayOx + t * rayDx, rayOy + t * rayDy, rayOz + t * rayDz, tmp[0], tmp[1], tmp[2], best[4],
                best[5], false);
        return true;
    }

    private boolean rayBox(RigidBody body, BoxShape box, double maxT, QueryHit out) {
        Quat q = body.orientation();
        Vec3 p = body.position();
        invRotate(q, rayOx - p.x(), rayOy - p.y(), rayOz - p.z(), localOrigin);
        invRotate(q, rayDx, rayDy, rayDz, localDirection);
        halfExtents[0] = box.halfExtents().x();
        halfExtents[1] = box.halfExtents().y();
        halfExtents[2] = box.halfExtents().z();
        double tmin = Double.NEGATIVE_INFINITY;
        double tmax = Double.POSITIVE_INFINITY;
        int axisIn = -1;
        double signIn = 0.0;
        for (int axis = 0; axis < 3; axis++) {
            double o = localOrigin[axis];
            double d = localDirection[axis];
            double h = halfExtents[axis];
            if (d == 0.0) {
                if (o < -h || o > h) {
                    return false;
                }
                continue;
            }
            double inv = 1.0 / d;
            double t1 = (-h - o) * inv;
            double t2 = (h - o) * inv;
            double sign = -1.0;
            if (t1 > t2) {
                double swap = t1;
                t1 = t2;
                t2 = swap;
                sign = 1.0;
            }
            if (t1 > tmin) {
                tmin = t1;
                axisIn = axis;
                signIn = sign;
            }
            tmax = Math.min(tmax, t2);
            if (tmin > tmax) {
                return false;
            }
        }
        if (tmax < 0.0) {
            return false;
        }
        if (tmin <= 0.0) {
            out.set(body, 0.0, rayOx, rayOy, rayOz, -rayDx, -rayDy, -rayDz, 0.0, 0.0, true);
            return true;
        }
        if (tmin > maxT) {
            return false;
        }
        double nxl = axisIn == 0 ? signIn : 0.0;
        double nyl = axisIn == 1 ? signIn : 0.0;
        double nzl = axisIn == 2 ? signIn : 0.0;
        int a1 = (axisIn + 1) % 3;
        int a2 = (axisIn + 2) % 3;
        double u = clamp01((localOrigin[a1] + tmin * localDirection[a1]) / halfExtents[a1] * 0.5 + 0.5);
        double v = clamp01((localOrigin[a2] + tmin * localDirection[a2]) / halfExtents[a2] * 0.5 + 0.5);
        rotate(q, nxl, nyl, nzl, tmp);
        out.set(body, tmin, rayOx + tmin * rayDx, rayOy + tmin * rayDy, rayOz + tmin * rayDz,
                tmp[0], tmp[1], tmp[2], u, v, false);
        return true;
    }

    private boolean raySphere(RigidBody body, double radius, double maxT, QueryHit out) {
        Vec3 p = body.position();
        double ox = rayOx - p.x();
        double oy = rayOy - p.y();
        double oz = rayOz - p.z();
        double c = ox * ox + oy * oy + oz * oz - radius * radius;
        if (c <= 0.0) {
            out.set(body, 0.0, rayOx, rayOy, rayOz, -rayDx, -rayDy, -rayDz, 0.0, 0.0, true);
            return true;
        }
        double b = ox * rayDx + oy * rayDy + oz * rayDz;
        if (b >= 0.0) {
            return false;
        }
        double disc = b * b - c;
        if (disc < 0.0) {
            return false;
        }
        double t = -b - Math.sqrt(disc);
        if (t > maxT) {
            return false;
        }
        double nx = (ox + t * rayDx) / radius;
        double ny = (oy + t * rayDy) / radius;
        double nz = (oz + t * rayDz) / radius;
        invRotate(body.orientation(), nx, ny, nz, tmp);
        double u = Math.atan2(tmp[2], tmp[0]) / (2.0 * Math.PI) + 0.5;
        double v = Math.acos(Math.max(-1.0, Math.min(1.0, tmp[1]))) / Math.PI;
        out.set(body, t, rayOx + t * rayDx, rayOy + t * rayDy, rayOz + t * rayDz, nx, ny, nz, u, v, false);
        return true;
    }

    private boolean rayConvex(RigidBody body, double maxT, QueryHit out) {
        ConvexSupport collider = colliderSupport(body);
        if (!gjk.cast(collider, null, rayOx, rayOy, rayOz, rayDx, rayDy, rayDz, maxT)) {
            return false;
        }
        if (gjk.startsInside) {
            out.set(body, 0.0, rayOx, rayOy, rayOz, -rayDx, -rayDy, -rayDz, 0.0, 0.0, true);
            return true;
        }
        // Planare Projektion des Körperraum-Trefferpunkts auf die Nebenachsen der dominanten Normalenachse.
        Quat q = body.orientation();
        Vec3 p = body.position();
        invRotate(q, gjk.normalX, gjk.normalY, gjk.normalZ, localDirection);
        invRotate(q, gjk.pointX - p.x(), gjk.pointY - p.y(), gjk.pointZ - p.z(), localOrigin);
        int axis = 0;
        double best = Math.abs(localDirection[0]);
        for (int i = 1; i < 3; i++) {
            if (Math.abs(localDirection[i]) > best) {
                best = Math.abs(localDirection[i]);
                axis = i;
            }
        }
        out.set(body, gjk.distance, gjk.pointX, gjk.pointY, gjk.pointZ, gjk.normalX, gjk.normalY, gjk.normalZ,
                localOrigin[(axis + 1) % 3], localOrigin[(axis + 2) % 3], false);
        return true;
    }

    private static double clamp01(double v) {
        return v < 0.0 ? 0.0 : Math.min(v, 1.0);
    }

    /** Rotiert {@code v} mit dem Einheitsquaternion {@code q}. */
    private static void rotate(Quat q, double vx, double vy, double vz, double[] out) {
        double tx = 2.0 * (q.y() * vz - q.z() * vy);
        double ty = 2.0 * (q.z() * vx - q.x() * vz);
        double tz = 2.0 * (q.x() * vy - q.y() * vx);
        out[0] = vx + q.w() * tx + (q.y() * tz - q.z() * ty);
        out[1] = vy + q.w() * ty + (q.z() * tx - q.x() * tz);
        out[2] = vz + q.w() * tz + (q.x() * ty - q.y() * tx);
    }

    /** Rotiert {@code v} mit dem Inversen von {@code q}. */
    private static void invRotate(Quat q, double vx, double vy, double vz, double[] out) {
        double qx = -q.x();
        double qy = -q.y();
        double qz = -q.z();
        double tx = 2.0 * (qy * vz - qz * vy);
        double ty = 2.0 * (qz * vx - qx * vz);
        double tz = 2.0 * (qx * vy - qy * vx);
        out[0] = vx + q.w() * tx + (qy * tz - qz * ty);
        out[1] = vy + q.w() * ty + (qz * tx - qx * tz);
        out[2] = vz + q.w() * tz + (qx * ty - qy * tx);
    }

    /** Baum-Callback für alle Abfragemodi (wird als Feld gehalten, damit keine Lambdas allokiert werden). */
    private final class Visitor implements DynamicAabbTree.RayCallback, DynamicAabbTree.ProxyCallback {
        private int mode;
        private int mask;
        private QueryHit best;
        private QueryHitList list;
        private BodyList bodies;
        private boolean found;

        void begin(int newMode, int layerMask, QueryHit out, QueryHitList all) {
            mode = newMode;
            mask = layerMask;
            best = out;
            list = all;
            found = false;
        }

        void beginOverlap(int layerMask, BodyList out) {
            mode = MODE_OVERLAP;
            mask = layerMask;
            bodies = out;
        }

        @Override
        public double hit(int proxyId, double maxT) {
            RigidBody body = bodiesById[world.tree().userData(proxyId)];
            if ((layerSource.layerBits(body) & mask) == 0) {
                return maxT;
            }
            boolean hit = mode == MODE_CAST ? castBody(body, maxT, scratch) : rayBody(body, maxT, scratch);
            if (!hit) {
                return maxT;
            }
            switch (mode) {
                case MODE_ANY -> {
                    found = true;
                    return -1.0;
                }
                case MODE_ALL -> {
                    list.next().copyFrom(scratch);
                    return maxT;
                }
                default -> {
                    if (better(scratch, best)) {
                        best.copyFrom(scratch);
                    }
                    return Math.min(maxT, best.distance());
                }
            }
        }

        @Override
        public boolean hit(int proxyId) {
            RigidBody body = bodiesById[world.tree().userData(proxyId)];
            if ((layerSource.layerBits(body) & mask) != 0 && overlapsBody(body)) {
                bodies.add(body);
            }
            return true;
        }
    }
}
