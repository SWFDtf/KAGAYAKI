package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Erzeugt Kontaktpunkte für ein Körperpaar aus GJK/EPA ({@code #3624}) und – für Quader – Flächen-Clipping mit
 * Feature-IDs ({@code #3626}).
 *
 * <p>Die GJK/EPA-Normale bestimmt Referenz- und Inzidenzfläche (mit Hysterese zugunsten von A). Die Inzidenzfläche
 * wird nach Sutherland-Hodgman gegen die Seitenebenen der Referenzfläche geclippt; jeder Punkt erhält eine
 * Feature-ID aus Referenzfläche, Inzidenzfläche und Ecken-/Clip-Kennung. Kanten-Kanten-Kontakte und allgemeine
 * Hüllen liefern einen einzelnen EPA-Punkt ohne Feature-ID, der persistent im Manifold akkumuliert wird.</p>
 */
public final class ContactGenerator {

    /** Mindest-Ausrichtung (Kosinus) zwischen EPA-Normale und Flächennormale für Flächen-Clipping. */
    private static final double FACE_ALIGNMENT = 0.9;

    /** Hysterese zugunsten von A bei der Wahl der Referenzfläche. */
    private static final double REFERENCE_HYSTERESIS = 1.0e-3;

    /** Toleranz (m) der Clip-Ebenen gegen Rundungsartefakte bei exakt fluchtenden Kanten. */
    private static final double CLIP_TOLERANCE = 1.0e-6;

    private ContactGenerator() {
    }

    /**
     * Ergebnis der Kontakterzeugung.
     *
     * @param points   Kontaktpunkte (ggf. leer)
     * @param complete {@code true}, wenn der Satz vollständig ist (Clipping) und den Cache ersetzt
     */
    public record Result(List<ContactPoint> points, boolean complete) {
    }

    /**
     * Erzeugt Kontakte für {@code (a, b)}.
     *
     * @param a                 Körper A
     * @param b                 Körper B
     * @param speculativeMargin maximaler positiver Abstand, bis zu dem (spekulative) Kontakte erzeugt werden
     * @return Kontakte
     */
    public static Result generate(RigidBody a, RigidBody b, double speculativeMargin) {
        if (a.shape() instanceof TerrainShape || b.shape() instanceof TerrainShape) {
            return TerrainContacts.generate(a, b, speculativeMargin);
        }
        if (a.shape() instanceof CompoundShape || b.shape() instanceof CompoundShape) {
            return generateCompound(a, b, speculativeMargin);
        }
        ContactInfo info = GjkEpa.collide(a.support(), b.support());
        if (info.separation() > speculativeMargin || !info.normal().isFinite()) {
            return new Result(List.of(), true);
        }
        if (a.shape() instanceof BoxShape boxA && b.shape() instanceof BoxShape boxB) {
            List<ContactPoint> clipped = clipBoxes(a, boxA, b, boxB, info.normal(), speculativeMargin);
            if (clipped != null) {
                return new Result(ContactManifold.reduce(clipped), true);
            }
        }
        List<ContactPoint> single = new ArrayList<>(1);
        single.add(new ContactPoint(ContactPoint.NO_FEATURE, a, b, info.pointA(), info.pointB(), info.normal()));
        return new Result(single, false);
    }

    /**
     * Kontakte für Paare mit {@link CompoundShape}: jedes Kind wird als eigener, statischer Pseudo-Körper in
     * Weltlage gegen die Kinder des Partners geprüft (Konvex-gegen-Konvex); die Punkte werden an die echten Körper
     * gebunden. Die Feature-ID kombiniert Kind-Indizes und die Feature-ID des Kindpaars.
     */
    private static Result generateCompound(RigidBody a, RigidBody b, double margin) {
        List<RigidBody> partsA = parts(a);
        List<RigidBody> partsB = parts(b);
        List<ContactPoint> all = new ArrayList<>();
        for (int i = 0; i < partsA.size(); i++) {
            RigidBody pa = partsA.get(i);
            Aabb boundsA = pa.worldBounds().fatten(margin);
            for (int j = 0; j < partsB.size(); j++) {
                RigidBody pb = partsB.get(j);
                if (!boundsA.overlaps(pb.worldBounds())) {
                    continue;
                }
                for (ContactPoint p : generate(pa, pb, margin).points()) {
                    int feature = p.featureId() == ContactPoint.NO_FEATURE ? ContactPoint.NO_FEATURE
                            : (p.featureId() * 31 + i * 7 + j) & 0x7FFF_FFFF;
                    all.add(new ContactPoint(feature, a, b, p.worldA(), p.worldB(), p.normal()));
                }
            }
        }
        return new Result(ContactManifold.reduce(all), true);
    }

    private static List<RigidBody> parts(RigidBody body) {
        if (!(body.shape() instanceof CompoundShape compound)) {
            return List.of(body);
        }
        List<RigidBody> parts = new ArrayList<>(compound.children().size());
        for (CompoundShape.Child c : compound.children()) {
            parts.add(new RigidBody(-1, c.shape(), 0.0, body.toWorld(c.position()),
                    body.orientation().mul(c.orientation())));
        }
        return parts;
    }

    private static List<ContactPoint> clipBoxes(RigidBody a, BoxShape boxA, RigidBody b, BoxShape boxB, Vec3 n,
                                                double margin) {
        int faceA = bestFace(a.orientation(), n);
        int faceB = bestFace(b.orientation(), n.negate());
        double dotA = a.orientation().rotate(BoxShape.faceNormal(faceA)).dot(n);
        double dotB = b.orientation().rotate(BoxShape.faceNormal(faceB)).dot(n.negate());
        if (Math.max(dotA, dotB) < FACE_ALIGNMENT) {
            return null;
        }
        boolean refIsA = dotA >= dotB - REFERENCE_HYSTERESIS;
        RigidBody ref = refIsA ? a : b;
        BoxShape refBox = refIsA ? boxA : boxB;
        RigidBody inc = refIsA ? b : a;
        BoxShape incBox = refIsA ? boxB : boxA;
        int refFace = refIsA ? faceA : faceB;
        Vec3 refNormal = ref.orientation().rotate(BoxShape.faceNormal(refFace));
        int incFace = bestFace(inc.orientation(), refNormal.negate());

        Vec3[] refVerts = refBox.faceVertices(refFace);
        for (int i = 0; i < 4; i++) {
            refVerts[i] = ref.toWorld(refVerts[i]);
        }
        Vec3[] incLocal = incBox.faceVertices(incFace);
        List<Vec3> poly = new ArrayList<>(8);
        List<Integer> ids = new ArrayList<>(8);
        for (int i = 0; i < 4; i++) {
            poly.add(inc.toWorld(incLocal[i]));
            ids.add(i);
        }
        for (int k = 0; k < 4 && !poly.isEmpty(); k++) {
            Vec3 p0 = refVerts[k];
            Vec3 edge = refVerts[(k + 1) & 3].sub(p0);
            Vec3 outward = edge.cross(refNormal).normalize();
            List<Vec3> outPoly = new ArrayList<>(8);
            List<Integer> outIds = new ArrayList<>(8);
            int size = poly.size();
            for (int i = 0; i < size; i++) {
                Vec3 p = poly.get(i);
                Vec3 q = poly.get((i + 1) % size);
                int idP = ids.get(i);
                int idQ = ids.get((i + 1) % size);
                // Toleranz: Kanten, die (bis auf Rundung) auf der Clip-Ebene liegen, gelten als innen.
                double dp = p.sub(p0).dot(outward) - CLIP_TOLERANCE;
                double dq = q.sub(p0).dot(outward) - CLIP_TOLERANCE;
                if (dp <= 0) {
                    outPoly.add(p);
                    outIds.add(idP);
                }
                if ((dp <= 0) != (dq <= 0)) {
                    double t = dp / (dp - dq);
                    outPoly.add(p.lerp(q, t));
                    outIds.add(((k + 1) * 0x1F + (idP & 0x3FF) * 0x3FF + (idQ & 0x3FF)) & 0x3F_FFFF);
                }
            }
            poly = outPoly;
            ids = outIds;
        }
        int prefix = ((refIsA ? 1 : 0) << 30) | (refFace << 26) | (incFace << 22);
        List<ContactPoint> out = new ArrayList<>(poly.size());
        Vec3 contactNormal = refIsA ? refNormal : refNormal.negate();
        for (int i = 0; i < poly.size(); i++) {
            Vec3 p = poly.get(i);
            double sep = p.sub(refVerts[0]).dot(refNormal);
            if (sep > margin) {
                continue;
            }
            Vec3 onRef = p.addScaled(refNormal, -sep);
            int feature = prefix | (ids.get(i) & 0x3F_FFFF);
            if (refIsA) {
                out.add(new ContactPoint(feature, a, b, onRef, p, contactNormal));
            } else {
                out.add(new ContactPoint(feature, a, b, p, onRef, contactNormal));
            }
        }
        return out;
    }

    private static int bestFace(Quat orientation, Vec3 worldDir) {
        Vec3 local = orientation.inverseRotate(worldDir);
        int best = 0;
        double bestDot = -Double.MAX_VALUE;
        for (int f = 0; f < BoxShape.FACE_COUNT; f++) {
            double d = BoxShape.faceNormal(f).dot(local);
            if (d > bestDot + 1e-12) {
                bestDot = d;
                best = f;
            }
        }
        return best;
    }
}
