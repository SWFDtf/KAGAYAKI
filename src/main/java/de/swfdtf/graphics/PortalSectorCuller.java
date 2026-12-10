package de.swfdtf.graphics;

import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Portal- und Sektor-basiertes Occlusion-Culling für Innenarchitektur ({@code #1648}).
 *
 * <p>Geschlossene Räume sind {@linkplain #addSector Sektoren}; sie sind über rechteckige
 * {@linkplain #addPortal Portal-Öffnungen} (Türen, Fenster) verbunden. Ausgehend vom Sektor der Kamera wird der
 * Sichtkegel rekursiv beschnitten: Für jedes offene Portal, das im aktuellen Kegel liegt, entsteht ein engerer Kegel
 * aus den vier Ebenen durch Kameraposition und Portalkante sowie der Portalebene selbst. Nur Meshes, deren
 * Hüllquader alle Ebenen des jeweiligen Kegels schneidet, gelten als sichtbar. Ein geschlossenes Portal
 * ({@link #setPortalOpen(int, boolean) open = false}) beendet die Rekursion; Zyklen werden pro Pfad verhindert.</p>
 */
public final class PortalSectorCuller {

    private static final double EPS = 1e-9;

    /**
     * Achsparalleler Hüllquader.
     *
     * @param minX kleinste X-Koordinate
     * @param minY kleinste Y-Koordinate
     * @param minZ kleinste Z-Koordinate
     * @param maxX größte X-Koordinate
     * @param maxY größte Y-Koordinate
     * @param maxZ größte Z-Koordinate
     */
    public record Aabb(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

        /**
         * Prüft, ob ein Punkt im Quader liegt (Ränder eingeschlossen).
         *
         * @param x X
         * @param y Y
         * @param z Z
         * @return {@code true}, wenn enthalten
         */
        public boolean contains(double x, double y, double z) {
            return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
        }
    }

    /**
     * Ergebnis eines Culling-Durchlaufs.
     *
     * @param cameraSector Index des Kamera-Sektors oder {@code -1}, wenn die Kamera in keinem Sektor liegt
     * @param visibleMeshes sichtbare Mesh-Kennungen je Sektor (Index = Sektor-Index, nie {@code null})
     */
    public record Result(int cameraSector, List<List<String>> visibleMeshes) {

        /**
         * Zählt die sichtbaren Meshes eines Sektors.
         *
         * @param sector Sektor-Index
         * @return Anzahl
         */
        public int visibleCount(int sector) {
            return visibleMeshes.get(sector).size();
        }

        /**
         * Zählt alle sichtbaren Meshes.
         *
         * @return Anzahl über alle Sektoren
         */
        public int totalVisible() {
            int sum = 0;
            for (List<String> list : visibleMeshes) {
                sum += list.size();
            }
            return sum;
        }
    }

    private record Mesh(String id, Aabb bounds) {
    }

    private record Sector(String id, Aabb bounds, List<Mesh> meshes) {
    }

    private static final class Portal {
        private final int a;
        private final int b;
        private final double[][] corners;
        private boolean open = true;

        private Portal(int a, int b, double[][] corners) {
            this.a = a;
            this.b = b;
            this.corners = corners;
        }
    }

    private final List<Sector> sectors = new ArrayList<>();
    private final List<Portal> portals = new ArrayList<>();
    private final int maxDepth;

    /** Erzeugt den Culler mit einer maximalen Portal-Rekursionstiefe von 32. */
    public PortalSectorCuller() {
        this(32);
    }

    /**
     * Erzeugt den Culler.
     *
     * @param maxDepth maximale Anzahl durchquerter Portale entlang eines Sichtpfads
     * @throws IllegalArgumentException wenn {@code maxDepth < 1}
     */
    public PortalSectorCuller(int maxDepth) {
        if (maxDepth < 1) {
            throw new IllegalArgumentException("maxDepth muss >= 1 sein");
        }
        this.maxDepth = maxDepth;
    }

    /**
     * Legt einen Raum-Sektor an.
     *
     * @param id     Name des Sektors
     * @param bounds Raumvolumen (dient der Zuordnung der Kamera)
     * @return Sektor-Index
     */
    public int addSector(String id, Aabb bounds) {
        sectors.add(new Sector(Objects.requireNonNull(id, "id"), Objects.requireNonNull(bounds, "bounds"),
                new ArrayList<>()));
        return sectors.size() - 1;
    }

    /**
     * Ordnet einem Sektor ein Mesh zu.
     *
     * @param sector Sektor-Index
     * @param id     Mesh-Kennung
     * @param bounds Hüllquader des Meshes
     */
    public void addMesh(int sector, String id, Aabb bounds) {
        sectors.get(sector).meshes().add(new Mesh(Objects.requireNonNull(id, "id"),
                Objects.requireNonNull(bounds, "bounds")));
    }

    /**
     * Verbindet zwei Sektoren über eine rechteckige Öffnung. Das Portal ist anfangs offen.
     *
     * @param sectorA Sektor-Index A
     * @param sectorB Sektor-Index B
     * @param corners vier Eckpunkte {@code [4][3]} des Rechtecks in Umlaufreihenfolge
     * @return Portal-Index
     * @throws IllegalArgumentException wenn nicht genau vier Ecken mit je drei Koordinaten übergeben werden
     */
    public int addPortal(int sectorA, int sectorB, double[][] corners) {
        if (corners.length != 4 || corners[0].length != 3 || corners[1].length != 3 || corners[2].length != 3
                || corners[3].length != 3) {
            throw new IllegalArgumentException("Ein Portal braucht vier Ecken mit je drei Koordinaten");
        }
        sectors.get(sectorA);
        sectors.get(sectorB);
        double[][] copy = new double[4][];
        for (int i = 0; i < 4; i++) {
            copy[i] = corners[i].clone();
        }
        portals.add(new Portal(sectorA, sectorB, copy));
        return portals.size() - 1;
    }

    /**
     * Öffnet oder schließt ein Portal (z. B. eine Tür).
     *
     * @param portal Portal-Index
     * @param open   {@code true} = offen
     */
    public void setPortalOpen(int portal, boolean open) {
        portals.get(portal).open = open;
    }

    /**
     * Ermittelt die sichtbaren Meshes.
     *
     * @param viewProjection View-Projektions-Matrix (OpenGL-Clip-Raum, {@code −w ≤ z ≤ w})
     * @param eyeX           Kameraposition X
     * @param eyeY           Kameraposition Y
     * @param eyeZ           Kameraposition Z
     * @return sichtbare Meshes je Sektor
     */
    public Result cull(Matrix4f viewProjection, double eyeX, double eyeY, double eyeZ) {
        List<Set<String>> visible = new ArrayList<>();
        for (int i = 0; i < sectors.size(); i++) {
            visible.add(new LinkedHashSet<>());
        }
        int cameraSector = -1;
        for (int i = 0; i < sectors.size(); i++) {
            if (sectors.get(i).bounds().contains(eyeX, eyeY, eyeZ)) {
                cameraSector = i;
                break;
            }
        }
        if (cameraSector >= 0) {
            List<double[]> planes = new ArrayList<>(frustumPlanes(viewProjection));
            visit(cameraSector, planes, new double[]{eyeX, eyeY, eyeZ}, new boolean[portals.size()], 0, visible);
        }
        List<List<String>> out = new ArrayList<>();
        for (Set<String> set : visible) {
            out.add(List.copyOf(set));
        }
        return new Result(cameraSector, List.copyOf(out));
    }

    /** Besucher der Portal-Durchquerung (paketintern, für {@link PortalFrustumClipper}). */
    interface PassVisitor {

        /**
         * Wird je besuchtem Sektor aufgerufen.
         *
         * @param sector        Sektor-Index
         * @param viaPortal     durchquertes Portal oder {@code -1} beim Kamera-Sektor
         * @param depth         Anzahl durchquerter Portale
         * @param visibleMeshes im engeren Sichtkegel liegende Meshes des Sektors
         */
        void pass(int sector, int viaPortal, int depth, List<String> visibleMeshes);
    }

    /**
     * Durchläuft die Portalkette wie {@link #cull} und meldet jeden besuchten Sektor samt Sichtkegel-Ergebnis.
     *
     * @param viewProjection View-Projektions-Matrix
     * @param eyeX           Kameraposition X
     * @param eyeY           Kameraposition Y
     * @param eyeZ           Kameraposition Z
     * @param visitor        Empfänger
     */
    void walk(Matrix4f viewProjection, double eyeX, double eyeY, double eyeZ, PassVisitor visitor) {
        for (int i = 0; i < sectors.size(); i++) {
            if (sectors.get(i).bounds().contains(eyeX, eyeY, eyeZ)) {
                walkSector(i, -1, new ArrayList<>(frustumPlanes(viewProjection)),
                        new double[]{eyeX, eyeY, eyeZ}, new boolean[portals.size()], 0, visitor);
                return;
            }
        }
    }

    private void walkSector(int sectorIndex, int viaPortal, List<double[]> planes, double[] eye, boolean[] onPath,
                            int depth, PassVisitor visitor) {
        List<String> inside = new ArrayList<>();
        for (Mesh mesh : sectors.get(sectorIndex).meshes()) {
            if (intersectsAll(mesh.bounds(), planes)) {
                inside.add(mesh.id());
            }
        }
        visitor.pass(sectorIndex, viaPortal, depth, List.copyOf(inside));
        if (depth >= maxDepth) {
            return;
        }
        for (int p = 0; p < portals.size(); p++) {
            Portal portal = portals.get(p);
            if (!portal.open || onPath[p] || portal.a != sectorIndex && portal.b != sectorIndex) {
                continue;
            }
            List<double[]> narrowed = narrow(portal, planes, eye);
            if (narrowed == null) {
                continue;
            }
            onPath[p] = true;
            walkSector(portal.a == sectorIndex ? portal.b : portal.a, p, narrowed, eye, onPath, depth + 1, visitor);
            onPath[p] = false;
        }
    }

    /**
     * Liefert die Kennungen aller registrierten Meshes (paketintern).
     *
     * @return Kennungen in Registrierungsreihenfolge
     */
    List<String> allMeshIds() {
        List<String> ids = new ArrayList<>();
        for (Sector s : sectors) {
            for (Mesh m : s.meshes()) {
                ids.add(m.id());
            }
        }
        return ids;
    }

    private void visit(int sectorIndex, List<double[]> planes, double[] eye, boolean[] onPath, int depth,
                       List<Set<String>> visible) {
        Sector sector = sectors.get(sectorIndex);
        for (Mesh mesh : sector.meshes()) {
            if (intersectsAll(mesh.bounds(), planes)) {
                visible.get(sectorIndex).add(mesh.id());
            }
        }
        if (depth >= maxDepth) {
            return;
        }
        for (int p = 0; p < portals.size(); p++) {
            Portal portal = portals.get(p);
            if (!portal.open || onPath[p] || portal.a != sectorIndex && portal.b != sectorIndex) {
                continue;
            }
            int other = portal.a == sectorIndex ? portal.b : portal.a;
            List<double[]> narrowed = narrow(portal, planes, eye);
            if (narrowed == null) {
                continue;
            }
            onPath[p] = true;
            visit(other, narrowed, eye, onPath, depth + 1, visible);
            onPath[p] = false;
        }
    }

    /** Liefert den engeren Kegel durch das Portal oder {@code null}, wenn es nicht sichtbar ist. */
    private static List<double[]> narrow(Portal portal, List<double[]> planes, double[] eye) {
        double[][] c = portal.corners;
        for (double[] plane : planes) {
            boolean allOutside = true;
            for (double[] corner : c) {
                if (distance(plane, corner) >= -EPS) {
                    allOutside = false;
                    break;
                }
            }
            if (allOutside) {
                return null;
            }
        }
        double[] centroid = new double[3];
        for (double[] corner : c) {
            for (int k = 0; k < 3; k++) {
                centroid[k] += corner[k] / 4.0;
            }
        }
        List<double[]> result = new ArrayList<>(planes);
        double[] toCentroid = sub(centroid, eye);
        for (int i = 0; i < 4; i++) {
            double[] u = sub(c[i], eye);
            double[] v = sub(c[(i + 1) % 4], eye);
            double[] n = cross(u, v);
            double len = Math.sqrt(dot(n, n));
            if (len < EPS) {
                return null;
            }
            double side = dot(n, toCentroid) / len;
            if (Math.abs(side) < EPS) {
                return null;
            }
            double sign = side > 0 ? 1.0 : -1.0;
            result.add(plane(n[0] * sign / len, n[1] * sign / len, n[2] * sign / len, eye));
        }
        double[] pn = cross(sub(c[1], c[0]), sub(c[3], c[0]));
        double plen = Math.sqrt(dot(pn, pn));
        if (plen < EPS) {
            return null;
        }
        double eyeSide = dot(pn, sub(eye, c[0])) / plen;
        if (Math.abs(eyeSide) < EPS) {
            return null;
        }
        double sign = eyeSide > 0 ? -1.0 : 1.0;
        result.add(plane(pn[0] * sign / plen, pn[1] * sign / plen, pn[2] * sign / plen, c[0]));
        return result;
    }

    private static boolean intersectsAll(Aabb box, List<double[]> planes) {
        for (double[] p : planes) {
            double x = p[0] >= 0 ? box.maxX() : box.minX();
            double y = p[1] >= 0 ? box.maxY() : box.minY();
            double z = p[2] >= 0 ? box.maxZ() : box.minZ();
            if (p[0] * x + p[1] * y + p[2] * z + p[3] < -EPS) {
                return false;
            }
        }
        return true;
    }

    private static double distance(double[] plane, double[] point) {
        return plane[0] * point[0] + plane[1] * point[1] + plane[2] * point[2] + plane[3];
    }

    private static double[] plane(double nx, double ny, double nz, double[] through) {
        return new double[]{nx, ny, nz, -(nx * through[0] + ny * through[1] + nz * through[2])};
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    /** Extrahiert die sechs normierten Frustum-Ebenen (Normalen zeigen nach innen). */
    private static List<double[]> frustumPlanes(Matrix4f m) {
        double[][] rows = {
            {m.m00(), m.m10(), m.m20(), m.m30()},
            {m.m01(), m.m11(), m.m21(), m.m31()},
            {m.m02(), m.m12(), m.m22(), m.m32()},
            {m.m03(), m.m13(), m.m23(), m.m33()}};
        List<double[]> out = new ArrayList<>();
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                double[] pl = new double[4];
                for (int k = 0; k < 4; k++) {
                    pl[k] = rows[3][k] + sign * rows[axis][k];
                }
                double len = Math.sqrt(pl[0] * pl[0] + pl[1] * pl[1] + pl[2] * pl[2]);
                for (int k = 0; k < 4; k++) {
                    pl[k] /= len;
                }
                out.add(pl);
            }
        }
        return out;
    }

    /**
     * Liefert die Anzahl der Sektoren.
     *
     * @return Anzahl
     */
    public int sectorCount() {
        return sectors.size();
    }

    /**
     * Liefert die Anzahl aller registrierten Meshes.
     *
     * @return Anzahl
     */
    public int meshCount() {
        int sum = 0;
        for (Sector s : sectors) {
            sum += s.meshes().size();
        }
        return sum;
    }
}
