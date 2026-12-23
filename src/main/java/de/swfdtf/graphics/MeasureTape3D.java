package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Messband und Winkelmesser für den 3D-Szenen-Viewport (Kapitel 4, {@code #1779}).
 *
 * <p>Misst metrische Abstände, Höhen und Neigungswinkel zwischen Raycast-Treffern auf orientierte Quader.
 * Quader besitzen orthonormale Achsen und positive Halbkantenlängen, damit sind Rotation und Skalierung
 * abgedeckt. Alle Rechnungen laufen in doppelter Genauigkeit; die Einheit ist Meter.</p>
 */
public final class MeasureTape3D {

    /** Toleranz in Metern, mit der gemessene Abstände zwischen Raycast-Treffern exakt sein müssen. */
    public static final double EXACT_TOLERANCE_METERS = 1.0e-3;

    private static final double PARALLEL_EPSILON = 1.0e-12;
    private static final double AXIS_TOLERANCE = 1.0e-6;

    private MeasureTape3D() {
    }

    /**
     * Orientierter Quader als Messziel.
     *
     * @param center Mittelpunkt in Weltkoordinaten
     * @param axisX  normierte lokale X-Achse
     * @param axisY  normierte lokale Y-Achse
     * @param axisZ  normierte lokale Z-Achse
     * @param halfExtents positive Halbkantenlängen entlang der drei Achsen
     */
    public record Box(Vec3 center, Vec3 axisX, Vec3 axisY, Vec3 axisZ, Vec3 halfExtents) {

        /**
         * Prüft Achsen und Halbkanten.
         *
         * @throws NullPointerException     wenn ein Argument {@code null} ist
         * @throws IllegalArgumentException wenn die Achsen nicht orthonormal oder die Halbkanten nicht positiv sind
         */
        public Box {
            Objects.requireNonNull(center, "center");
            Objects.requireNonNull(axisX, "axisX");
            Objects.requireNonNull(axisY, "axisY");
            Objects.requireNonNull(axisZ, "axisZ");
            Objects.requireNonNull(halfExtents, "halfExtents");
            requireUnit(axisX, "axisX");
            requireUnit(axisY, "axisY");
            requireUnit(axisZ, "axisZ");
            if (Math.abs(axisX.dot(axisY)) > AXIS_TOLERANCE
                    || Math.abs(axisX.dot(axisZ)) > AXIS_TOLERANCE
                    || Math.abs(axisY.dot(axisZ)) > AXIS_TOLERANCE) {
                throw new IllegalArgumentException("Quaderachsen müssen orthogonal sein");
            }
            if (!(halfExtents.x() > 0.0 && halfExtents.y() > 0.0 && halfExtents.z() > 0.0)) {
                throw new IllegalArgumentException("Halbkanten müssen positiv sein: " + halfExtents);
            }
        }

        /**
         * Achsenparalleler Quader.
         *
         * @param center      Mittelpunkt
         * @param halfExtents Halbkanten
         * @return der Quader
         */
        public static Box axisAligned(Vec3 center, Vec3 halfExtents) {
            return new Box(center, Vec3.UNIT_X, Vec3.UNIT_Y, Vec3.UNIT_Z, halfExtents);
        }

        /**
         * Quader, um die Welt-Y-Achse gedreht.
         *
         * @param center      Mittelpunkt
         * @param yawRadians  Drehung um die Y-Achse in Radiant
         * @param halfExtents Halbkanten in lokalen Koordinaten
         * @return der Quader
         */
        public static Box yawRotated(Vec3 center, double yawRadians, Vec3 halfExtents) {
            double c = Math.cos(yawRadians);
            double s = Math.sin(yawRadians);
            return new Box(center, new Vec3(c, 0.0, -s), Vec3.UNIT_Y, new Vec3(s, 0.0, c), halfExtents);
        }

        private static void requireUnit(Vec3 axis, String name) {
            if (Math.abs(axis.length() - 1.0) > AXIS_TOLERANCE) {
                throw new IllegalArgumentException(name + " muss normiert sein: " + axis);
            }
        }
    }

    /**
     * Strahl für den Viewport-Raycast. Die Richtung wird beim Erzeugen normiert.
     *
     * @param origin    Startpunkt in Weltkoordinaten
     * @param direction Richtung, darf nicht null-lang sein
     */
    public record Ray(Vec3 origin, Vec3 direction) {

        /**
         * Normiert die Richtung.
         *
         * @throws NullPointerException     wenn ein Argument {@code null} ist
         * @throws IllegalArgumentException wenn die Richtung die Länge null hat
         */
        public Ray {
            Objects.requireNonNull(origin, "origin");
            Objects.requireNonNull(direction, "direction");
            if (direction.length() == 0.0) {
                throw new IllegalArgumentException("Strahlrichtung darf nicht null sein");
            }
            direction = direction.normalize();
        }
    }

    /**
     * Raycast-Treffer auf einem Quader.
     *
     * @param box      getroffener Quader
     * @param distance Abstand entlang des Strahls ab dessen Ursprung in Metern
     * @param point    Trefferpunkt in Weltkoordinaten
     * @param normal   Flächennormale am Treffer, zeigt vom Quader weg
     */
    public record Hit(Box box, double distance, Vec3 point, Vec3 normal) {
    }

    /**
     * Schneidet einen Strahl mit einem orientierten Quader (Slab-Test im lokalen Quadersystem).
     *
     * <p>Nur Treffer vor dem Strahlursprung zählen. Liegt der Ursprung im Quader oder
     * verfehlt der Strahl ihn, ist das Ergebnis leer.</p>
     *
     * @param ray Strahl
     * @param box Quader
     * @return der vorderste Treffer, falls vorhanden
     */
    public static Optional<Hit> raycast(Ray ray, Box box) {
        Objects.requireNonNull(ray, "ray");
        Objects.requireNonNull(box, "box");
        Vec3 p = ray.origin().sub(box.center());
        Vec3 d = ray.direction();
        Vec3[] axes = {box.axisX(), box.axisY(), box.axisZ()};
        double[] half = {box.halfExtents().x(), box.halfExtents().y(), box.halfExtents().z()};

        double tEnter = Double.NEGATIVE_INFINITY;
        double tExit = Double.POSITIVE_INFINITY;
        int enterAxis = -1;
        for (int i = 0; i < 3; i++) {
            double origin = p.dot(axes[i]);
            double dir = d.dot(axes[i]);
            if (Math.abs(dir) < PARALLEL_EPSILON) {
                if (Math.abs(origin) > half[i]) {
                    return Optional.empty();
                }
                continue;
            }
            double t1 = (-half[i] - origin) / dir;
            double t2 = (half[i] - origin) / dir;
            double near = Math.min(t1, t2);
            double far = Math.max(t1, t2);
            if (near > tEnter) {
                tEnter = near;
                enterAxis = i;
            }
            tExit = Math.min(tExit, far);
            if (tEnter > tExit) {
                return Optional.empty();
            }
        }
        if (enterAxis < 0 || tEnter < 0.0) {
            return Optional.empty();
        }
        double dirOnEnterAxis = d.dot(axes[enterAxis]);
        Vec3 normal = dirOnEnterAxis > 0.0 ? axes[enterAxis].negate() : axes[enterAxis];
        Vec3 point = ray.origin().addScaled(d, tEnter);
        return Optional.of(new Hit(box, tEnter, point, normal));
    }

    /**
     * Liefert den vordersten Treffer über mehrere Quader.
     *
     * @param ray   Strahl
     * @param boxes Messziele
     * @return der nächste Treffer, falls vorhanden
     */
    public static Optional<Hit> nearestHit(Ray ray, List<Box> boxes) {
        Objects.requireNonNull(boxes, "boxes");
        Optional<Hit> best = Optional.empty();
        for (Box box : boxes) {
            Optional<Hit> hit = raycast(ray, box);
            if (hit.isPresent() && (best.isEmpty() || hit.get().distance() < best.get().distance())) {
                best = hit;
            }
        }
        return best;
    }

    /**
     * Euklidischer Abstand zweier Punkte in Metern.
     *
     * @param a erster Punkt
     * @param b zweiter Punkt
     * @return Abstand
     */
    public static double distance(Vec3 a, Vec3 b) {
        return b.sub(a).length();
    }

    /**
     * Höhenunterschied entlang der Welt-Y-Achse, etwa für Türhöhen.
     *
     * @param from unterer Punkt
     * @param to   oberer Punkt
     * @return absoluter Höhenunterschied in Metern
     */
    public static double height(Vec3 from, Vec3 to) {
        return Math.abs(to.y() - from.y());
    }

    /**
     * Winkel am Scheitelpunkt zwischen den Strecken zu {@code a} und {@code c}.
     *
     * @param a      erster Endpunkt
     * @param vertex Scheitelpunkt
     * @param c      zweiter Endpunkt
     * @return Winkel in Grad im Bereich 0 bis 180
     */
    public static double angleDegrees(Vec3 a, Vec3 vertex, Vec3 c) {
        Vec3 u = a.sub(vertex);
        Vec3 v = c.sub(vertex);
        return Math.toDegrees(Math.atan2(u.cross(v).length(), u.dot(v)));
    }

    /**
     * Neigungswinkel einer Strecke gegen die horizontale Ebene (XZ).
     *
     * @param from Startpunkt
     * @param to   Endpunkt
     * @return Neigung in Grad im Bereich 0 bis 90
     */
    public static double inclinationDegrees(Vec3 from, Vec3 to) {
        Vec3 delta = to.sub(from);
        double horizontal = Math.hypot(delta.x(), delta.z());
        return Math.toDegrees(Math.atan2(Math.abs(delta.y()), horizontal));
    }
}
