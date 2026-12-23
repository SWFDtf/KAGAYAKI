package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Geschwindigkeitsprofil mit Ease-Zonen entlang eines normierten Kurvenparameters {@code s in [0, 1]}
 * ({@code #1078}).
 *
 * <p>Jede Zone hat eine Zielgeschwindigkeit. Übergänge sind Rampen mit konstanter Beschleunigung, die vollständig in
 * der schnelleren Zone liegen, sodass keine Zielgeschwindigkeit überschritten wird. Damit ist {@code v²} stückweise
 * linear im Weg und die Gesamtdauer exakt berechenbar.</p>
 */
public final class SpeedEnvelope {

    /**
     * Zone mit Zielgeschwindigkeit.
     *
     * @param from  Anfang in {@code s}
     * @param to    Ende in {@code s}
     * @param speed Zielgeschwindigkeit in Weglänge je Sekunde (positiv)
     */
    public record Zone(double from, double to, double speed) {
    }

    private record Phase(double startTime, double duration, double start, double v0, double acceleration) {
    }

    private final double length;
    private final List<Phase> phases = new ArrayList<>();
    private final double duration;

    /**
     * Erzeugt ein Profil.
     *
     * @param pathLength   Länge der Bahn (positiv)
     * @param zones        lückenlose Zonen von 0 bis 1
     * @param acceleration Betrag der Rampenbeschleunigung (positiv)
     * @throws IllegalArgumentException bei ungültigen Werten oder lückenhaften Zonen
     */
    public SpeedEnvelope(double pathLength, List<Zone> zones, double acceleration) {
        double expected = 0.0;
        for (Zone z : zones) {
            if (z.from() != expected || !(z.to() > z.from()) || !(z.speed() > 0.0)) {
                throw new IllegalArgumentException("Zonen müssen lückenlos sein und positive Werte haben: " + z);
            }
            expected = z.to();
        }
        if (expected != 1.0 || !(pathLength > 0.0) || !(acceleration > 0.0)) {
            throw new IllegalArgumentException("Zonen bis 1, positive Länge und Beschleunigung erforderlich");
        }
        length = pathLength;
        double time = 0.0;
        for (Zone zone : zones) {
            List<double[]> lines = lines(zone, zones, acceleration);
            List<Double> cuts = cuts(lines, zone.from() * length, zone.to() * length);
            for (int i = 0; i + 1 < cuts.size(); i++) {
                double a = cuts.get(i);
                double b = cuts.get(i + 1);
                double v0 = Math.sqrt(minimum(lines, a));
                double v1 = Math.sqrt(minimum(lines, b));
                double dt = 2.0 * (b - a) / (v0 + v1);
                phases.add(new Phase(time, dt, a, v0, (v1 - v0) / dt));
                time += dt;
            }
        }
        duration = time;
    }

    /** Geraden {@code v² = m * x + c} (als {@code {m, c}}), deren Minimum in der Zone gilt. */
    private List<double[]> lines(Zone zone, List<Zone> zones, double acceleration) {
        List<double[]> lines = new ArrayList<>();
        for (Zone other : zones) {
            double v2 = other.speed() * other.speed();
            if (other == zone) {
                lines.add(new double[] {0.0, v2});
            } else if (other.to() <= zone.from()) {
                lines.add(new double[] {2.0 * acceleration, v2 - 2.0 * acceleration * other.to() * length});
            } else {
                lines.add(new double[] {-2.0 * acceleration, v2 + 2.0 * acceleration * other.from() * length});
            }
        }
        return lines;
    }

    private static List<Double> cuts(List<double[]> lines, double from, double to) {
        List<Double> cuts = new ArrayList<>(List.of(from, to));
        for (int i = 0; i < lines.size(); i++) {
            for (int j = i + 1; j < lines.size(); j++) {
                double slope = lines.get(i)[0] - lines.get(j)[0];
                double x = slope == 0.0 ? from : (lines.get(j)[1] - lines.get(i)[1]) / slope;
                if (x > from + 1.0e-9 && x < to - 1.0e-9) {
                    cuts.add(x);
                }
            }
        }
        cuts.sort(Double::compare);
        return cuts;
    }

    private static double minimum(List<double[]> lines, double x) {
        double min = Double.POSITIVE_INFINITY;
        for (double[] line : lines) {
            min = Math.min(min, line[0] * x + line[1]);
        }
        return min;
    }

    /**
     * Berechnete Gesamtdauer.
     *
     * @return Sekunden
     */
    public double totalDuration() {
        return duration;
    }

    /**
     * Geschwindigkeit zu einem Zeitpunkt.
     *
     * @param time Zeit in Sekunden, wird auf die Gesamtdauer geklemmt
     * @return Weglänge je Sekunde
     */
    public double speedAt(double time) {
        double t = Math.max(0.0, Math.min(duration, time));
        Phase p = phaseAt(t);
        return p.v0() + p.acceleration() * (t - p.startTime());
    }

    /**
     * Kurvenparameter zu einem Zeitpunkt.
     *
     * @param time Zeit in Sekunden, wird auf die Gesamtdauer geklemmt
     * @return {@code s in [0, 1]}
     */
    public double positionAt(double time) {
        double t = Math.max(0.0, Math.min(duration, time));
        Phase p = phaseAt(t);
        double dt = t - p.startTime();
        return Math.min(1.0, (p.start() + p.v0() * dt + 0.5 * p.acceleration() * dt * dt) / length);
    }

    private Phase phaseAt(double time) {
        for (Phase p : phases) {
            if (time <= p.startTime() + p.duration()) {
                return p;
            }
        }
        return phases.get(phases.size() - 1);
    }
}
