package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Kontakterzeugung zwischen einem {@link TerrainShape} und einem konvexen Körper ({@code #3645}, {@code #3646}).
 *
 * <p>Je Dreieck im Bereich der Körper-AABB wird GJK/EPA gegen das Dreieck ausgeführt. Anschließend wird die
 * <b>Internal-Edge-Normal-Welding</b>-Regel angewandt: Liegt der Kontaktpunkt auf einer inneren Kante, ist die
 * EPA-Normale nur dann zulässig, wenn sie im Normalenkegel der beiden angrenzenden Flächen einer konvexen Kante
 * liegt; bei ebenen oder konkaven Kanten gilt allein die Flächennormale. Unzulässige Normalen („Geisterkontakte“, die
 * gleitende Körper an Dreieckskanten hängen lassen) werden durch die Flächennormale ersetzt und der Kontakt neu
 * berechnet. Für Quader, die flach auf dem Dreieck aufliegen, entstehen zusätzlich Kontakte an den Ecken der
 * Auflagefläche.</p>
 */
final class TerrainContacts {

    /** Abstand zu einer Dreieckskante (m), ab dem ein Kontakt als „auf der Kante“ gilt. */
    private static final double EDGE_TOLERANCE = 2.0e-3;

    /** Mindest-Kosinus zwischen Quaderfläche und Auflagenormale für Eckkontakte. */
    private static final double FACE_ALIGNMENT = 0.95;

    private TerrainContacts() {
    }

    static ContactGenerator.Result generate(RigidBody a, RigidBody b, double margin) {
        boolean terrainIsA = a.shape() instanceof TerrainShape;
        RigidBody terrainBody = terrainIsA ? a : b;
        RigidBody other = terrainIsA ? b : a;
        if (other.shape() instanceof TerrainShape) {
            return new ContactGenerator.Result(List.of(), true);
        }
        TerrainShape terrain = (TerrainShape) terrainBody.shape();
        Aabb local = toLocalBounds(terrainBody, other.worldBounds().fatten(margin));
        List<Integer> ids = new ArrayList<>();
        terrain.query(local, ids::add);
        ids.sort(null);
        SupportFunction otherSupport = other.support();
        List<ContactPoint> points = new ArrayList<>();
        for (int id : ids) {
            triangleContacts(a, b, terrainIsA, terrainBody, other, terrain, id, otherSupport, margin, points);
        }
        if (points.isEmpty()) {
            return new ContactGenerator.Result(List.of(), true);
        }
        return new ContactGenerator.Result(ContactManifold.reduce(points), true);
    }

    private static Aabb toLocalBounds(RigidBody body, Aabb world) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            Vec3 c = body.toLocal(new Vec3((i & 1) == 0 ? world.minX() : world.maxX(),
                    (i & 2) == 0 ? world.minY() : world.maxY(), (i & 4) == 0 ? world.minZ() : world.maxZ()));
            minX = Math.min(minX, c.x());
            minY = Math.min(minY, c.y());
            minZ = Math.min(minZ, c.z());
            maxX = Math.max(maxX, c.x());
            maxY = Math.max(maxY, c.y());
            maxZ = Math.max(maxZ, c.z());
        }
        return new Aabb(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static Vec3[] worldTriangle(RigidBody body, TerrainShape terrain, int id) {
        return new Vec3[] {body.toWorld(terrain.vertex(id, 0)), body.toWorld(terrain.vertex(id, 1)),
            body.toWorld(terrain.vertex(id, 2))};
    }

    private static Vec3 faceNormal(Vec3[] t) {
        Vec3 n = t[1].sub(t[0]).cross(t[2].sub(t[0]));
        double l = n.length();
        return l < 1e-12 ? null : n.scale(1.0 / l);
    }

    private static void triangleContacts(RigidBody a, RigidBody b, boolean terrainIsA, RigidBody terrainBody,
                                         RigidBody other, TerrainShape terrain, int id, SupportFunction otherSupport,
                                         double margin, List<ContactPoint> out) {
        Vec3[] tri = worldTriangle(terrainBody, terrain, id);
        Vec3 face0 = faceNormal(tri);
        if (face0 == null) {
            return;
        }
        SupportFunction triSupport = d -> {
            Vec3 best = tri[0];
            double bestDot = best.dot(d);
            for (int i = 1; i < 3; i++) {
                double dot = tri[i].dot(d);
                if (dot > bestDot) {
                    bestDot = dot;
                    best = tri[i];
                }
            }
            return best;
        };
        ContactInfo info = GjkEpa.collide(triSupport, otherSupport);
        if (info.separation() > margin || !info.normal().isFinite()) {
            return;
        }
        Vec3 n = info.normal();
        Vec3 pointT = info.pointA();
        Vec3 pointO = info.pointB();
        // Kontaktseite: Lage des Körpermittelpunkts zur Dreiecksebene (robust gegen EPA bei exakter Berührung).
        double side = other.position().sub(tri[0]).dot(face0) >= 0 ? 1.0 : -1.0;
        Vec3 nT = face0.scale(side);
        if (n.dot(nT) < 0.0 || needsWelding(terrainBody, terrain, id, tri, nT, side, n, pointT)) {
            n = nT;
            pointO = otherSupport.support(nT.negate());
            double separation = pointO.sub(tri[0]).dot(nT);
            if (separation > margin) {
                return;
            }
            pointT = pointO.sub(nT.scale(separation));
        }
        Vec3 smooth = terrain.smoothedNormal(id, terrainBody.toLocal(pointT),
                terrainBody.orientation().inverseRotate(n));
        Vec3 contactNormal = smooth == null ? n : terrainBody.orientation().rotate(smooth);
        int found = 0;
        if (other.shape() instanceof BoxShape box) {
            found = boxCornerContacts(a, b, terrainIsA, other, box, tri, nT, contactNormal, margin, id, out);
        }
        if (found == 0) {
            add(a, b, terrainIsA, (id * 8 + 4) & 0x7FFF_FFFF, pointT, pointO, contactNormal, out);
        }
    }

    /** Prüft die Internal-Edge-Regel: {@code true}, wenn die EPA-Normale durch die Flächennormale ersetzt gehört. */
    private static boolean needsWelding(RigidBody terrainBody, TerrainShape terrain, int id, Vec3[] tri, Vec3 nT,
                                        double side, Vec3 n, Vec3 pointT) {
        for (int e = 0; e < 3; e++) {
            Vec3 p0 = tri[e];
            Vec3 p1 = tri[(e + 1) % 3];
            if (distanceToSegment(pointT, p0, p1) > EDGE_TOLERANCE) {
                continue;
            }
            int nb = terrain.neighbor(id, e);
            if (nb < 0) {
                continue;
            }
            Vec3[] nbTri = worldTriangle(terrainBody, terrain, nb);
            Vec3 nbFace = faceNormal(nbTri);
            if (nbFace == null) {
                continue;
            }
            Vec3 nN = nbFace.scale(side);
            Vec3 opposite = nbTri[0];
            for (int c = 0; c < 3; c++) {
                Vec3 v = nbTri[c];
                if (v.sub(p0).lengthSquared() > 1e-18 && v.sub(p1).lengthSquared() > 1e-18) {
                    opposite = v;
                    break;
                }
            }
            boolean convex = opposite.sub(p0).dot(nT) < -1e-9;
            Vec3 d = p1.sub(p0).normalize();
            double c1 = nT.cross(nN).dot(d);
            if (!convex || Math.abs(c1) < 1e-9) {
                if (n.dot(nT) < 1.0 - 1e-9) {
                    return true;
                }
                continue;
            }
            Vec3 perp = n.sub(d.scale(n.dot(d)));
            if (perp.lengthSquared() < 1e-18) {
                return true;
            }
            double sign = Math.signum(c1);
            double c2 = nT.cross(perp).dot(d) * sign;
            double c3 = perp.cross(nN).dot(d) * sign;
            if (c2 < -1e-9 || c3 < -1e-9) {
                return true;
            }
        }
        return false;
    }

    private static int boxCornerContacts(RigidBody a, RigidBody b, boolean terrainIsA, RigidBody other, BoxShape box,
                                         Vec3[] tri, Vec3 nT, Vec3 contactNormal, double margin, int id,
                                         List<ContactPoint> out) {
        Vec3 localDir = other.orientation().inverseRotate(nT.negate());
        int axis = 0;
        double best = Math.abs(localDir.x());
        if (Math.abs(localDir.y()) > best) {
            axis = 1;
            best = Math.abs(localDir.y());
        }
        if (Math.abs(localDir.z()) > best) {
            axis = 2;
            best = Math.abs(localDir.z());
        }
        if (best < FACE_ALIGNMENT) {
            return 0;
        }
        int face = axis * 2 + (localDir.component(axis) >= 0 ? 0 : 1);
        Vec3[] corners = box.faceVertices(face);
        int found = 0;
        for (int i = 0; i < 4; i++) {
            Vec3 v = other.toWorld(corners[i]);
            double separation = v.sub(tri[0]).dot(nT);
            if (separation > margin) {
                continue;
            }
            Vec3 projected = v.sub(nT.scale(separation));
            if (!insideTriangle(projected, tri, nT)) {
                continue;
            }
            add(a, b, terrainIsA, (id * 8 + i) & 0x7FFF_FFFF, projected, v, contactNormal, out);
            found++;
        }
        return found;
    }

    private static boolean insideTriangle(Vec3 p, Vec3[] t, Vec3 n) {
        double tolerance = -1e-9;
        for (int i = 0; i < 3; i++) {
            Vec3 edge = t[(i + 1) % 3].sub(t[i]);
            if (edge.cross(p.sub(t[i])).dot(n) * Math.signum(faceNormal(t).dot(n)) < tolerance) {
                return false;
            }
        }
        return true;
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.sub(a);
        double l2 = ab.lengthSquared();
        double t = l2 == 0 ? 0 : Math.max(0.0, Math.min(1.0, p.sub(a).dot(ab) / l2));
        return p.sub(a.add(ab.scale(t))).length();
    }

    private static void add(RigidBody a, RigidBody b, boolean terrainIsA, int feature, Vec3 onTerrain, Vec3 onOther,
                            Vec3 normalTerrainToOther, List<ContactPoint> out) {
        out.add(terrainIsA
                ? new ContactPoint(feature, a, b, onTerrain, onOther, normalTerrainToOther)
                : new ContactPoint(feature, a, b, onOther, onTerrain, normalTerrainToOther.negate()));
    }
}
