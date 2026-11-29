package de.swfdtf.world;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Konvexes Sichtvolumen aus Halbräumen für das Portal-Clipping ({@code #3826}). Ein Punkt liegt innen, wenn für alle
 * Ebenen {@code n·p + d >= 0} gilt.
 */
public final class PortalFrustum {

    /**
     * Halbraum-Ebene {@code n·p + d >= 0}.
     *
     * @param normal Einheitsnormale (zeigt ins Innere)
     * @param d      Abstandsterm
     */
    public record Plane(Vec3 normal, double d) {

        /**
         * Prüft die Normale.
         *
         * @param normal Normale
         * @param d      Abstandsterm
         */
        public Plane {
            Objects.requireNonNull(normal, "normal");
        }

        /**
         * Ebene durch einen Punkt.
         *
         * @param normal Einheitsnormale ins Innere
         * @param point  Punkt auf der Ebene
         * @return Ebene
         */
        public static Plane through(Vec3 normal, Vec3 point) {
            return new Plane(normal, -normal.dot(point));
        }

        /**
         * Vorzeichenbehafteter Abstand.
         *
         * @param p Punkt
         * @return Abstand (positiv = innen)
         */
        public double distance(Vec3 p) {
            return normal.dot(p) + d;
        }
    }

    private static final double EPS = 1e-9;

    private final List<Plane> planes;

    /**
     * Erzeugt ein Sichtvolumen aus Ebenen.
     *
     * @param planes Ebenen
     */
    public PortalFrustum(List<Plane> planes) {
        this.planes = List.copyOf(planes);
    }

    /**
     * Perspektivisches Kamera-Frustum.
     *
     * @param eye         Kameraposition
     * @param forward     Blickrichtung
     * @param up          Oben-Vektor
     * @param fovYRadians vertikaler Öffnungswinkel
     * @param aspect      Seitenverhältnis Breite/Höhe
     * @param near        Nahebene
     * @param far         Fernebene
     * @return Frustum
     */
    public static PortalFrustum perspective(Vec3 eye, Vec3 forward, Vec3 up, double fovYRadians, double aspect,
                                            double near, double far) {
        Vec3 f = forward.normalize();
        Vec3 r = f.cross(up).normalize();
        Vec3 u = r.cross(f);
        double ty = Math.tan(fovYRadians * 0.5);
        double tx = ty * aspect;
        List<Plane> planes = new ArrayList<>(6);
        planes.add(Plane.through(f, eye.addScaled(f, near)));
        planes.add(Plane.through(f.negate(), eye.addScaled(f, far)));
        planes.add(Plane.through(r.negate().addScaled(f, tx).normalize(), eye));
        planes.add(Plane.through(r.addScaled(f, tx).normalize(), eye));
        planes.add(Plane.through(u.negate().addScaled(f, ty).normalize(), eye));
        planes.add(Plane.through(u.addScaled(f, ty).normalize(), eye));
        return new PortalFrustum(planes);
    }

    /**
     * Sichtvolumen vom Auge durch ein konvexes Polygon (Portalöffnung), begrenzt durch eine Nahebene.
     *
     * @param eye     Auge
     * @param polygon konvexes Polygon (mindestens 3 Punkte)
     * @param near    Nahebene (typisch die Portalebene, Innenseite hinter dem Portal)
     * @return Frustum
     */
    public static PortalFrustum throughPolygon(Vec3 eye, List<Vec3> polygon, Plane near) {
        Vec3 centroid = Vec3.ZERO;
        for (Vec3 p : polygon) {
            centroid = centroid.add(p);
        }
        centroid = centroid.scale(1.0 / polygon.size());
        List<Plane> planes = new ArrayList<>(polygon.size() + 1);
        planes.add(near);
        for (int i = 0; i < polygon.size(); i++) {
            Vec3 a = polygon.get(i).sub(eye);
            Vec3 b = polygon.get((i + 1) % polygon.size()).sub(eye);
            Vec3 n = a.cross(b);
            double len = n.length();
            if (len < EPS) {
                continue;
            }
            n = n.scale(1.0 / len);
            Plane plane = Plane.through(n, eye);
            if (plane.distance(centroid) < 0.0) {
                plane = Plane.through(n.negate(), eye);
            }
            planes.add(plane);
        }
        return new PortalFrustum(planes);
    }

    /**
     * Ebenen.
     *
     * @return unveränderliche Liste
     */
    public List<Plane> planes() {
        return planes;
    }

    /**
     * Ob ein Punkt innen liegt.
     *
     * @param p Punkt
     * @return {@code true} innen (inklusive Rand)
     */
    public boolean contains(Vec3 p) {
        for (Plane plane : planes) {
            if (plane.distance(p) < -EPS) {
                return false;
            }
        }
        return true;
    }

    /**
     * Konservativer Kugeltest.
     *
     * @param center Mittelpunkt
     * @param radius Radius
     * @return {@code false}, wenn die Kugel sicher außerhalb liegt
     */
    public boolean intersectsSphere(Vec3 center, double radius) {
        for (Plane plane : planes) {
            if (plane.distance(center) < -radius) {
                return false;
            }
        }
        return true;
    }

    /**
     * Schneidet ein konvexes Polygon gegen alle Ebenen (Sutherland-Hodgman).
     *
     * @param polygon Polygon
     * @return geclipptes Polygon (leer oder mindestens 3 Punkte)
     */
    public List<Vec3> clip(List<Vec3> polygon) {
        List<Vec3> current = new ArrayList<>(polygon);
        for (Plane plane : planes) {
            if (current.size() < 3) {
                return List.of();
            }
            List<Vec3> next = new ArrayList<>(current.size() + 2);
            for (int i = 0; i < current.size(); i++) {
                Vec3 a = current.get(i);
                Vec3 b = current.get((i + 1) % current.size());
                double da = plane.distance(a);
                double db = plane.distance(b);
                if (da >= 0.0) {
                    next.add(a);
                }
                if ((da >= 0.0) != (db >= 0.0)) {
                    double t = da / (da - db);
                    next.add(a.lerp(b, t));
                }
            }
            current = next;
        }
        return current.size() < 3 ? List.of() : current;
    }

    /**
     * Verschiebt das Sichtvolumen (z. B. in das Koordinatensystem eines Ziel-Sublevels).
     *
     * @param offset Verschiebung
     * @return verschobenes Frustum
     */
    public PortalFrustum translated(Vec3 offset) {
        List<Plane> moved = new ArrayList<>(planes.size());
        for (Plane p : planes) {
            moved.add(new Plane(p.normal(), p.d() - p.normal().dot(offset)));
        }
        return new PortalFrustum(moved);
    }
}
