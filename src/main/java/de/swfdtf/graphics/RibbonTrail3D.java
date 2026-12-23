package de.swfdtf.graphics;

import de.swfdtf.math.DollySpline;
import de.swfdtf.math.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * 3D-Ribbon-Trail entlang einer Punkt-Historie mit Catmull-Rom-Unterteilung, kamera- oder fest orientiert,
 * mit UV-Scrolling und Taper-Kurve ({@code #1725}).
 */
public final class RibbonTrail3D {

    /**
     * Ein Querschnitt des Bandes.
     *
     * @param left linke Kante
     * @param right rechte Kante
     * @param u Textur-u (Bogenlänge minus Scroll); v ist links 0, rechts 1
     * @param progress Lage im Band, 0 ältester, 1 neuester Punkt
     */
    public record Section(Vec3 left, Vec3 right, double u, double progress) {
    }

    private final int capacity;
    private final double maxBendRadians;
    private final Deque<Vec3> history = new ArrayDeque<>();

    /**
     * Erzeugt ein leeres Band.
     *
     * @param capacity maximale Zahl gespeicherter Punkte (mindestens 2)
     * @param maxBendDegrees maximaler Knick zwischen zwei Bandsegmenten
     */
    public RibbonTrail3D(int capacity, double maxBendDegrees) {
        if (capacity < 2 || !(maxBendDegrees > 0)) {
            throw new IllegalArgumentException("capacity >= 2 und maxBendDegrees > 0 nötig");
        }
        this.capacity = capacity;
        this.maxBendRadians = Math.toRadians(maxBendDegrees);
    }

    /**
     * Hängt den neuesten Punkt an; doppelte Punkte werden verworfen.
     *
     * @param point Punkt
     */
    public void add(Vec3 point) {
        if (!history.isEmpty() && history.peekLast().sub(point).length() < 1e-6) {
            return;
        }
        history.addLast(point);
        if (history.size() > capacity) {
            history.removeFirst();
        }
    }

    /** {@return Anzahl gespeicherter Punkte} */
    public int size() {
        return history.size();
    }

    /**
     * Baut ein kameraorientiertes Band.
     *
     * @param camera Kameraposition
     * @param width volle Breite
     * @param taper Breitenfaktor über den Fortschritt 0..1
     * @param uvScale u je Längeneinheit
     * @param uvOffset Scroll-Versatz
     * @return Querschnitte, leer bei weniger als 2 Punkten
     */
    public List<Section> buildCameraFacing(Vec3 camera, double width, DoubleUnaryOperator taper,
                                           double uvScale, double uvOffset) {
        return build(camera, null, width, taper, uvScale, uvOffset);
    }

    /**
     * Baut ein Band mit fester Normale (z. B. Schwungebene).
     *
     * @param normal Bandnormale
     * @param width volle Breite
     * @param taper Breitenfaktor über den Fortschritt 0..1
     * @param uvScale u je Längeneinheit
     * @param uvOffset Scroll-Versatz
     * @return Querschnitte, leer bei weniger als 2 Punkten
     */
    public List<Section> buildFixedNormal(Vec3 normal, double width, DoubleUnaryOperator taper,
                                          double uvScale, double uvOffset) {
        return build(null, normal, width, taper, uvScale, uvOffset);
    }

    private List<Section> build(Vec3 camera, Vec3 normal, double width, DoubleUnaryOperator taper,
                                double uvScale, double uvOffset) {
        List<Section> out = new ArrayList<>();
        if (history.size() < 2) {
            return out;
        }
        List<Vec3> pts = new ArrayList<>(history);
        double turn = 0.0;
        for (int i = 2; i < pts.size(); i++) {
            Vec3 a = pts.get(i - 1).sub(pts.get(i - 2)).normalize();
            Vec3 b = pts.get(i).sub(pts.get(i - 1)).normalize();
            turn += Math.acos(Math.max(-1.0, Math.min(1.0, a.dot(b))));
        }
        double[] flat = new double[pts.size() * 3];
        for (int i = 0; i < pts.size(); i++) {
            flat[i * 3] = pts.get(i).x();
            flat[i * 3 + 1] = pts.get(i).y();
            flat[i * 3 + 2] = pts.get(i).z();
        }
        DollySpline spline = DollySpline.catmullRom(flat, 3, DollySpline.DEFAULT_SAMPLES);
        // Faktor 2: Reserve für ungleiche Krümmungsverteilung entlang der Bogenlänge.
        int segments = Math.max(pts.size() - 1, (int) Math.ceil(2.0 * turn / maxBendRadians));
        double[] p = new double[3];
        double[] t = new double[3];
        Vec3 previousSide = null;
        for (int i = 0; i <= segments; i++) {
            double progress = (double) i / segments;
            double s = spline.length() * progress;
            spline.positionAtDistance(s, p);
            spline.directionAtDistance(s, t);
            Vec3 center = new Vec3(p[0], p[1], p[2]);
            Vec3 facing = normal != null ? normal : camera.sub(center);
            Vec3 side = new Vec3(t[0], t[1], t[2]).cross(facing);
            if (side.length() < 1e-6) {
                side = previousSide != null ? previousSide : new Vec3(t[0], t[1], t[2]).anyPerpendicular();
            }
            side = side.normalize();
            if (previousSide != null && side.dot(previousSide) < 0) {
                side = side.negate();
            }
            previousSide = side;
            Vec3 half = side.scale(0.5 * width * taper.applyAsDouble(progress));
            out.add(new Section(center.sub(half), center.add(half), s * uvScale - uvOffset, progress));
        }
        return out;
    }
}
