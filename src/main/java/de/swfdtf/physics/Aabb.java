package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

/**
 * Unveränderliche achsenparallele 3D-Bounding-Box (für 2D-Anwendungen {@code minZ = maxZ = 0} setzen).
 *
 * @param minX minimale x-Koordinate
 * @param minY minimale y-Koordinate
 * @param minZ minimale z-Koordinate
 * @param maxX maximale x-Koordinate
 * @param maxY maximale y-Koordinate
 * @param maxZ maximale z-Koordinate
 */
public record Aabb(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

    /**
     * Erzeugt eine Box aus Mittelpunkt und halben Ausdehnungen.
     *
     * @param center Mittelpunkt
     * @param half   halbe Ausdehnungen (nicht negativ)
     * @return neue Box
     */
    public static Aabb ofCenter(Vec3 center, Vec3 half) {
        return new Aabb(center.x() - half.x(), center.y() - half.y(), center.z() - half.z(),
                center.x() + half.x(), center.y() + half.y(), center.z() + half.z());
    }

    /**
     * Prüft auf Überlappung (Berührung zählt als Überlappung).
     *
     * @param o andere Box
     * @return {@code true} bei Überlappung
     */
    public boolean overlaps(Aabb o) {
        return minX <= o.maxX && maxX >= o.minX
                && minY <= o.maxY && maxY >= o.minY
                && minZ <= o.maxZ && maxZ >= o.minZ;
    }

    /**
     * Prüft, ob {@code o} vollständig in dieser Box liegt.
     *
     * @param o andere Box
     * @return {@code true}, wenn enthalten
     */
    public boolean contains(Aabb o) {
        return minX <= o.minX && minY <= o.minY && minZ <= o.minZ
                && maxX >= o.maxX && maxY >= o.maxY && maxZ >= o.maxZ;
    }

    /**
     * Vereinigungsbox.
     *
     * @param o andere Box
     * @return kleinste Box, die beide enthält
     */
    public Aabb union(Aabb o) {
        return new Aabb(Math.min(minX, o.minX), Math.min(minY, o.minY), Math.min(minZ, o.minZ),
                Math.max(maxX, o.maxX), Math.max(maxY, o.maxY), Math.max(maxZ, o.maxZ));
    }

    /**
     * Vergrößert die Box in alle Richtungen.
     *
     * @param margin Rand
     * @return vergrößerte Box
     */
    public Aabb fatten(double margin) {
        return new Aabb(minX - margin, minY - margin, minZ - margin, maxX + margin, maxY + margin, maxZ + margin);
    }

    /**
     * Oberfläche (Kostenmaß der Surface-Area-Heuristic).
     *
     * @return Oberfläche {@code 2(xy + yz + zx)}
     */
    public double surfaceArea() {
        double dx = maxX - minX;
        double dy = maxY - minY;
        double dz = maxZ - minZ;
        return 2.0 * (dx * dy + dy * dz + dz * dx);
    }

    /**
     * Mittelpunkt.
     *
     * @return Mittelpunkt der Box
     */
    public Vec3 center() {
        return new Vec3((minX + maxX) * 0.5, (minY + maxY) * 0.5, (minZ + maxZ) * 0.5);
    }
}
