package de.swfdtf.graphics;

import de.swfdtf.math.DollySpline;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * Kameraschiene mit Geschwindigkeitskurve und Roll-Winkel je Wegpunkt sowie gewichteten
 * Blickziel-Keyframes ({@code #1729}).
 */
public final class DollyTrack {

    /**
     * Wegpunkt.
     *
     * @param position Position
     * @param speed Tempo am Wegpunkt (Einheiten je Sekunde, größer 0)
     * @param rollDegrees Dutch Angle
     * @param speedCurve Verlauf 0..1 des Tempowechsels zum nächsten Wegpunkt
     */
    public record Waypoint(Vec3 position, double speed, double rollDegrees, DoubleUnaryOperator speedCurve) {
    }

    /**
     * Blickziel-Keyframe.
     *
     * @param waypoint Wegpunktindex
     * @param target Blickziel
     * @param weight 0 = Blick in Fahrtrichtung, 1 = voll auf das Ziel
     */
    public record LookKey(int waypoint, Vec3 target, double weight) {
    }

    private final List<Waypoint> waypoints;
    private final List<LookKey> keys;
    private final DollySpline spline;
    private final double[] distances;

    /**
     * Baut die Schiene.
     *
     * @param waypoints mindestens 2 Wegpunkte
     * @param keys Blickziele (leer = Fahrtrichtung)
     */
    public DollyTrack(List<Waypoint> waypoints, List<LookKey> keys) {
        if (waypoints.size() < 2 || waypoints.stream().anyMatch(w -> !(w.speed() > 0))) {
            throw new IllegalArgumentException("Mindestens 2 Wegpunkte mit speed > 0 nötig");
        }
        this.waypoints = List.copyOf(waypoints);
        List<LookKey> sorted = new ArrayList<>(keys);
        sorted.sort(Comparator.comparingInt(LookKey::waypoint));
        this.keys = List.copyOf(sorted);
        int n = waypoints.size();
        double[] p = new double[n * 3];
        double[] m = new double[n * 3];
        for (int i = 0; i < n; i++) {
            Vec3 a = waypoints.get(Math.max(0, i - 1)).position();
            Vec3 b = waypoints.get(Math.min(n - 1, i + 1)).position();
            Vec3 tangent = b.sub(a).scale(i == 0 || i == n - 1 ? 1.0 : 0.5);
            for (int d = 0; d < 3; d++) {
                p[i * 3 + d] = waypoints.get(i).position().component(d);
                m[i * 3 + d] = tangent.component(d);
            }
        }
        spline = DollySpline.hermite(p, m, 3, DollySpline.DEFAULT_SAMPLES);
        distances = new double[n];
        for (int i = 0; i < n; i++) {
            distances[i] = spline.arcLengthTable().lengthAt(i);
        }
    }

    /** {@return Gesamtlänge} */
    public double length() {
        return spline.length();
    }

    /**
     * Bogenlänge bis zu einem Wegpunkt.
     *
     * @param index Wegpunkt
     * @return Strecke
     */
    public double distanceOfWaypoint(int index) {
        return distances[index];
    }

    private int segment(double s) {
        int i = 0;
        while (i < distances.length - 2 && s >= distances[i + 1]) {
            i++;
        }
        return i;
    }

    private double fraction(int seg, double s) {
        double span = distances[seg + 1] - distances[seg];
        return span <= 0 ? 0 : Math.max(0, Math.min(1, (s - distances[seg]) / span));
    }

    /**
     * Tempo an einer Strecke.
     *
     * @param s Bogenlänge
     * @return Einheiten je Sekunde
     */
    public double speedAt(double s) {
        int i = segment(s);
        Waypoint a = waypoints.get(i);
        double f = a.speedCurve().applyAsDouble(fraction(i, s));
        return a.speed() + (waypoints.get(i + 1).speed() - a.speed()) * f;
    }

    /**
     * Fährt die Schiene weiter.
     *
     * @param s bisherige Bogenlänge
     * @param dt Zeitschritt
     * @return neue Bogenlänge, höchstens {@link #length()}
     */
    public double advance(double s, double dt) {
        double half = s + 0.5 * dt * speedAt(s);
        return Math.min(length(), s + dt * speedAt(half));
    }

    /**
     * Kamerazustand an einer Strecke.
     *
     * @param s Bogenlänge
     * @param fovDegrees Öffnungswinkel
     * @return Zustand
     */
    public VirtualCamera.State stateAt(double s, double fovDegrees) {
        double clamped = Math.max(0, Math.min(length(), s));
        double[] p = spline.positionAtDistance(clamped, new double[3]);
        Vec3 position = new Vec3(p[0], p[1], p[2]);
        Vec3 look = lookDirection(clamped);
        double yaw = Math.atan2(-look.x(), -look.z());
        double pitch = Math.asin(Math.max(-1, Math.min(1, look.y())));
        int i = segment(clamped);
        double f = smoother(fraction(i, clamped));
        double roll = waypoints.get(i).rollDegrees()
                + (waypoints.get(i + 1).rollDegrees() - waypoints.get(i).rollDegrees()) * f;
        Quat rotation = Quat.fromAxisAngle(Vec3.UNIT_Y, yaw)
                .mul(Quat.fromAxisAngle(Vec3.UNIT_X, pitch))
                .mul(Quat.fromAxisAngle(Vec3.UNIT_Z, Math.toRadians(roll)));
        return new VirtualCamera.State(position, rotation, fovDegrees, 10.0, 2.8);
    }

    /**
     * Blickrichtung an einer Strecke.
     *
     * @param s Bogenlänge
     * @return normierter Vektor
     */
    public Vec3 lookDirection(double s) {
        double[] d = spline.directionAtDistance(s, new double[3]);
        Vec3 travel = new Vec3(d[0], d[1], d[2]);
        if (keys.isEmpty()) {
            return travel;
        }
        LookKey a = keys.get(0);
        LookKey b = a;
        for (LookKey k : keys) {
            if (distances[k.waypoint()] <= s) {
                a = k;
                b = k;
            } else {
                b = k;
                break;
            }
        }
        double[] p = spline.positionAtDistance(s, new double[3]);
        Vec3 position = new Vec3(p[0], p[1], p[2]);
        Vec3 from = keyDirection(a, position, travel);
        if (a == b || distances[a.waypoint()] > s) {
            return from;
        }
        double span = distances[b.waypoint()] - distances[a.waypoint()];
        double t = smoother((s - distances[a.waypoint()]) / span);
        return slerp(from, keyDirection(b, position, travel), t);
    }

    private static Vec3 keyDirection(LookKey key, Vec3 position, Vec3 travel) {
        return slerp(travel, key.target().sub(position).normalize(), key.weight());
    }

    private static double smoother(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static Vec3 slerp(Vec3 a, Vec3 b, double t) {
        double angle = Math.acos(Math.max(-1, Math.min(1, a.dot(b))));
        if (angle < 1e-6) {
            return a.lerp(b, t).normalize();
        }
        double sin = Math.sin(angle);
        return a.scale(Math.sin((1 - t) * angle) / sin).add(b.scale(Math.sin(t * angle) / sin)).normalize();
    }
}
