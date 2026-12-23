package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Prozedurales Foot-Planting für Zwei- und Vierbeiner ({@code #1136}): Jedes Bein läuft phasenversetzt durch
 * Stand und Schwung; die Fußsohle (Ferse bis Spitze) wird per vertikaler Strahlabfrage auf das Gelände gesetzt und
 * das Knie analytisch gelöst. Koordinaten wie {@link SolidWorld2D}: Y zeigt nach unten, Boden ist eine Polylinie
 * ({@code x0, y0, x1, y1, …}, x nicht fallend; gleiches x = senkrechte Stufe).
 */
public final class FootPlanting2D {

    /**
     * Bein.
     *
     * @param hipOffset Abstand der Hüfte vom Körperbezugspunkt in X
     * @param thigh Oberschenkellänge
     * @param shin Unterschenkellänge
     * @param footLength Sohlenlänge (Knöchel mittig)
     * @param phase Phasenversatz im Schrittzyklus {@code [0, 1)}
     */
    public record Leg(double hipOffset, double thigh, double shin, double footLength, double phase) {
    }

    /**
     * Gelöste Beinpose.
     *
     * @param hipX Hüfte X
     * @param hipY Hüfte Y
     * @param kneeX Knie X
     * @param kneeY Knie Y
     * @param heelX Ferse X
     * @param heelY Ferse Y
     * @param toeX Spitze X
     * @param toeY Spitze Y
     * @param planted {@code true} in der Standphase
     */
    public record Pose(double hipX, double hipY, double kneeX, double kneeY,
                       double heelX, double heelY, double toeX, double toeY, boolean planted) {
    }

    private final double[] ground;
    private final List<Leg> legs;
    private final double stride;
    private final double stepHeight;
    private final double duty;

    /**
     * Erzeugt das Laufmodell.
     *
     * @param ground Bodenpolylinie
     * @param legs Beine
     * @param stride Schrittlänge je Zyklus
     * @param stepHeight Hubhöhe im Schwung
     * @param duty Standanteil des Zyklus {@code (0, 1)}
     */
    public FootPlanting2D(double[] ground, List<Leg> legs, double stride, double stepHeight, double duty) {
        if (ground.length < 4 || ground.length % 2 != 0 || !(duty > 0 && duty < 1) || !(stride > 0)) {
            throw new IllegalArgumentException("Ungültige Parameter");
        }
        this.ground = ground.clone();
        this.legs = List.copyOf(legs);
        this.stride = stride;
        this.stepHeight = stepHeight;
        this.duty = duty;
    }

    /**
     * Vertikale Strahlabfrage: oberste Bodenhöhe (kleinstes Y) an {@code x}.
     *
     * @param x X
     * @return Boden-Y
     */
    public double groundAt(double x) {
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i + 3 < ground.length; i += 2) {
            double x0 = ground[i];
            double x1 = ground[i + 2];
            if (x >= x0 && x <= x1) {
                double y = x1 == x0 ? Math.min(ground[i + 1], ground[i + 3])
                        : ground[i + 1] + (ground[i + 3] - ground[i + 1]) * (x - x0) / (x1 - x0);
                best = Math.min(best, y);
            }
        }
        if (best == Double.POSITIVE_INFINITY) {
            return x < ground[0] ? ground[1] : ground[ground.length - 1];
        }
        return best;
    }

    /**
     * Berechnet alle Beine. Die Hüfte sinkt nur so weit, dass die Standfüße erreichbar bleiben; ein nicht
     * erreichbarer Fuß wird zur Hüfte hin angezogen und damit höchstens angehoben.
     *
     * @param bodyX Körperposition X (bestimmt auch die Phase)
     * @param bodyY gewünschtes Hüft-Y
     * @return Posen in Bein-Reihenfolge
     */
    public List<Pose> update(double bodyX, double bodyY) {
        double hipY = bodyY;
        List<double[]> feet = new ArrayList<>();
        for (Leg leg : legs) {
            double[] foot = foot(leg, bodyX);
            feet.add(foot);
            double dx = foot[0] - (bodyX + leg.hipOffset());
            double reach = (leg.thigh() + leg.shin()) * 0.999;
            if (foot[3] == 1 && Math.abs(dx) < reach) {
                hipY = Math.max(hipY, foot[1] - Math.sqrt(reach * reach - dx * dx));
            }
        }
        List<Pose> result = new ArrayList<>();
        for (int i = 0; i < legs.size(); i++) {
            result.add(solve(legs.get(i), bodyX + legs.get(i).hipOffset(), hipY, feet.get(i)));
        }
        return result;
    }

    /** Liefert Knöchel x, y, Sohlensteigung, Standflag. */
    private double[] foot(Leg leg, double bodyX) {
        double cycles = bodyX / stride + leg.phase();
        double n = Math.floor(cycles);
        double p = cycles - n;
        double anchor = leg.hipOffset() + (n - leg.phase() + duty / 2) * stride;
        if (p < duty) {
            double[] sole = place(anchor, leg.footLength(), 0);
            return new double[] {anchor, sole[0], sole[1], 1};
        }
        double t = (p - duty) / (1 - duty);
        double ease = t * t * (3 - 2 * t);
        double x = anchor + stride * ease;
        double lift = Math.sin(Math.PI * t) * stepHeight;
        double[] sole = place(x, leg.footLength(), lift);
        return new double[] {x, sole[0], sole[1], 0};
    }

    /**
     * Setzt die Sohle mittig bei {@code x}: Neigung nach dem Gelände an Ferse und Spitze, danach so hoch, dass
     * kein Punkt unter dem Boden liegt. Der Abstand ist stückweise linear, also reichen Enden und Eckpunkte.
     */
    private double[] place(double x, double length, double lift) {
        double half = length / 2;
        double slope = (groundAt(x + half) - groundAt(x - half)) / length;
        slope = Math.max(-1, Math.min(1, slope));
        double y = Math.min(groundAt(x - half) + slope * half, groundAt(x + half) - slope * half);
        for (int i = 0; i < ground.length; i += 2) {
            double dx = ground[i] - x;
            if (Math.abs(dx) <= half) {
                y = Math.min(y, ground[i + 1] - slope * dx);
            }
        }
        return new double[] {y - lift, slope};
    }

    private Pose solve(Leg leg, double hipX, double hipY, double[] foot) {
        double ax = foot[0];
        double ay = foot[1];
        double dx = ax - hipX;
        double dy = ay - hipY;
        double d = Math.hypot(dx, dy);
        double reach = leg.thigh() + leg.shin();
        double half = leg.footLength() / 2;
        if (d > reach) {
            // Nur anheben, nie absenken: der Fuß folgt dem Strahl zur Hüfte, die Sohle wird neu aufgesetzt.
            ax = hipX + dx / d * reach;
            double[] sole = place(ax, leg.footLength(), 0);
            ay = Math.min(sole[0], hipY + dy / d * reach);
            foot = new double[] {ax, ay, sole[1], 0};
            dx = ax - hipX;
            dy = ay - hipY;
            d = Math.hypot(dx, dy);
        }
        double clamped = Math.max(Math.abs(leg.thigh() - leg.shin()) + 1e-9, Math.min(reach, d));
        double cos = (leg.thigh() * leg.thigh() + clamped * clamped - leg.shin() * leg.shin())
                / (2 * leg.thigh() * clamped);
        double angle = Math.atan2(dy, dx) - Math.acos(Math.max(-1, Math.min(1, cos)));
        double slope = foot[2];
        return new Pose(hipX, hipY, hipX + leg.thigh() * Math.cos(angle), hipY + leg.thigh() * Math.sin(angle),
                ax - half, ay - slope * half, ax + half, ay + slope * half, foot[3] == 1);
    }
}
