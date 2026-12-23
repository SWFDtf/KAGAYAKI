package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Confiner ({@code #1663}): verschiebt eine Kamera so, dass Auge und alle vier Ecken der Near-Plane in einem konvexen
 * Volumen (Halbräume) liegen. Die Position ist die Projektion auf den Schnitt der eingerückten Halbräume (Dykstra).
 * Passt die Near-Plane nicht in den Raum, wird das Sichtfeld verkleinert.
 */
public final class CameraConfiner {

    private static final double EPSILON = 1e-7;

    private record Plane(Vec3 normal, double limit) {
    }

    private final List<Plane> planes;

    private CameraConfiner(List<Plane> planes) {
        this.planes = List.copyOf(planes);
    }

    /**
     * Achsenparallele Raumbox.
     *
     * @param min Minimum
     * @param max Maximum
     * @return Confiner
     */
    public static CameraConfiner box(Vec3 min, Vec3 max) {
        return new CameraConfiner(List.of(
                new Plane(new Vec3(1, 0, 0), max.x()), new Plane(new Vec3(-1, 0, 0), -min.x()),
                new Plane(new Vec3(0, 1, 0), max.y()), new Plane(new Vec3(0, -1, 0), -min.y()),
                new Plane(new Vec3(0, 0, 1), max.z()), new Plane(new Vec3(0, 0, -1), -min.z())));
    }

    /**
     * Konvexes Polygon in der XY-Ebene (2D-Szenen; Z bleibt frei).
     *
     * @param xy Eckpunkte {@code x0, y0, x1, y1, …} in beliebigem Umlaufsinn
     * @return Confiner
     */
    public static CameraConfiner polygon(double[] xy) {
        int n = xy.length / 2;
        if (n < 3 || xy.length % 2 != 0) {
            throw new IllegalArgumentException("Mindestens drei Eckpunkte");
        }
        double area = 0.0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            area += xy[2 * i] * xy[2 * j + 1] - xy[2 * j] * xy[2 * i + 1];
        }
        double sign = Math.signum(area);
        List<Plane> planes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            Vec3 normal = new Vec3(sign * (xy[2 * j + 1] - xy[2 * i + 1]), -sign * (xy[2 * j] - xy[2 * i]), 0.0)
                    .normalize();
            planes.add(new Plane(normal, normal.x() * xy[2 * i] + normal.y() * xy[2 * i + 1]));
        }
        return new CameraConfiner(planes);
    }

    /**
     * Klemmt einen Kamerazustand ein.
     *
     * @param state  Zustand
     * @param aspect Seitenverhältnis
     * @param near   Near-Distanz
     * @return Zustand, dessen Near-Plane vollständig im Volumen liegt
     * @throws IllegalStateException wenn selbst bei minimalem Sichtfeld kein Platz ist
     */
    public VirtualCamera.State confine(VirtualCamera.State state, double aspect, double near) {
        double fov = state.fovDegrees();
        Vec3 position = solve(state, aspect, near, fov);
        if (position == null) {
            double low = 1e-3;
            double high = fov;
            if (solve(state, aspect, near, low) == null) {
                throw new IllegalStateException("Volumen kleiner als die Near-Distanz");
            }
            for (int i = 0; i < 24; i++) {
                double mid = 0.5 * (low + high);
                if (solve(state, aspect, near, mid) == null) {
                    high = mid;
                } else {
                    low = mid;
                }
            }
            fov = low;
            position = solve(state, aspect, near, fov);
        }
        return new VirtualCamera.State(position, state.rotation(), fov, state.focusDistance(), state.aperture());
    }

    private Vec3 solve(VirtualCamera.State state, double aspect, double near, double fov) {
        double hh = near * Math.tan(Math.toRadians(fov) * 0.5);
        double hw = hh * aspect;
        Vec3[] corners = new Vec3[4];
        for (int i = 0; i < 4; i++) {
            corners[i] = state.rotation().rotate(new Vec3((i & 1) == 0 ? -hw : hw, (i & 2) == 0 ? -hh : hh, -near));
        }
        int n = planes.size();
        double[] limits = new double[n];
        for (int i = 0; i < n; i++) {
            double support = 0.0;
            for (Vec3 corner : corners) {
                support = Math.max(support, planes.get(i).normal().dot(corner));
            }
            limits[i] = planes.get(i).limit() - support - EPSILON;
        }
        Vec3 x = state.position();
        Vec3[] correction = new Vec3[n];
        java.util.Arrays.fill(correction, Vec3.ZERO);
        for (int round = 0; round < 5000; round++) {
            double change = 0.0;
            for (int i = 0; i < n; i++) {
                Vec3 normal = planes.get(i).normal();
                Vec3 y = x.add(correction[i]);
                Vec3 projected = y.addScaled(normal, -Math.max(0.0, normal.dot(y) - limits[i]));
                Vec3 next = y.sub(projected);
                change += next.sub(correction[i]).lengthSquared() + projected.sub(x).lengthSquared();
                correction[i] = next;
                x = projected;
            }
            if (change < 1e-20) {
                break;
            }
        }
        for (int i = 0; i < n; i++) {
            if (planes.get(i).normal().dot(x) > limits[i] + 0.5 * EPSILON) {
                return null;
            }
        }
        return x;
    }
}
