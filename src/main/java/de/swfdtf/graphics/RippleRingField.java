package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Interferenz-Ringe auf Wasser-Normalmaps bei Tropfeneinschlag (Kapitel 4, {@code #1783}).
 *
 * <p>Jeder Ring wächst mit konstanter Geschwindigkeit, sein Radius ist also linear in der Zeit. Seine
 * Normal-Stärke fällt quadratisch auf null: {@code (1 - age / lifetime)^2}, und genau am Ende der Lebensdauer ist
 * sie null. Normalen entstehen aus der Summe der Höhengradienten, nicht aus der Summe der Normalen. Die Distanz
 * wird auf einer gekachelten Fläche mit Periode {@code tilePeriod} umlaufend berechnet, sodass ein Ring über die
 * Textur-Naht ohne Schnitt weiterläuft.</p>
 *
 * <p>Dies ist das CPU-Referenzmodell. Die GPU-Anbindung an Pfützen-Normalmaps ist nicht Teil dieser Klasse.</p>
 */
public final class RippleRingField {

    private final double speed;
    private final double lifetime;
    private final double ringWidth;
    private final double amplitude;
    private final double tilePeriod;

    /**
     * Ring mit Ursprung und Einschlagzeit.
     *
     * @param x         Ursprung in Kachelkoordinaten
     * @param y         Ursprung in Kachelkoordinaten
     * @param spawnTime Einschlagzeit in Sekunden
     */
    public record Ring(double x, double y, double spawnTime) {
    }

    /**
     * Erzeugt ein Ringfeld.
     *
     * @param speed      Ausbreitungsgeschwindigkeit in Einheiten pro Sekunde, positiv
     * @param lifetime   Lebensdauer in Sekunden, positiv
     * @param ringWidth  Breite des Ringwulsts, positiv
     * @param amplitude  Höhenamplitude des Wulsts
     * @param tilePeriod Kachelperiode in beiden Achsen, positiv
     * @throws IllegalArgumentException wenn ein Parameter nicht positiv ist
     */
    public RippleRingField(double speed, double lifetime, double ringWidth, double amplitude, double tilePeriod) {
        if (!(speed > 0.0 && lifetime > 0.0 && ringWidth > 0.0 && tilePeriod > 0.0)) {
            throw new IllegalArgumentException("Geschwindigkeit, Lebensdauer, Breite und Periode müssen positiv sein");
        }
        this.speed = speed;
        this.lifetime = lifetime;
        this.ringWidth = ringWidth;
        this.amplitude = amplitude;
        this.tilePeriod = tilePeriod;
    }

    /**
     * Radius des Rings zur Zeit {@code time}.
     *
     * @param ring Ring
     * @param time Zeit in Sekunden
     * @return Radius, null vor dem Einschlag
     */
    public double radius(Ring ring, double time) {
        return Math.max(0.0, time - ring.spawnTime()) * speed;
    }

    /**
     * Normal-Stärke des Rings. Sie fällt quadratisch und ist genau am Ende der Lebensdauer null.
     *
     * @param ring Ring
     * @param time Zeit in Sekunden
     * @return Stärke zwischen 0 und 1
     */
    public double normalStrength(Ring ring, double time) {
        double age = time - ring.spawnTime();
        if (age <= 0.0 || age >= lifetime) {
            return 0.0;
        }
        double remaining = 1.0 - age / lifetime;
        return remaining * remaining;
    }

    /**
     * Entfernt Ringe, deren Lebensdauer abgelaufen ist.
     *
     * @param rings Ringe
     * @param time  Zeit in Sekunden
     * @return neue Liste der noch lebenden Ringe
     */
    public List<Ring> pruned(List<Ring> rings, double time) {
        List<Ring> alive = new ArrayList<>(rings.size());
        for (Ring ring : rings) {
            if (time - ring.spawnTime() < lifetime) {
                alive.add(ring);
            }
        }
        return alive;
    }

    /**
     * Summe der Höhengradienten aller Ringe an einem Punkt.
     *
     * @param x     Punkt in Kachelkoordinaten
     * @param y     Punkt in Kachelkoordinaten
     * @param time  Zeit in Sekunden
     * @param rings lebende Ringe
     * @return Gradient {@code {dh/dx, dh/dy}}
     */
    public double[] gradient(double x, double y, double time, List<Ring> rings) {
        double gx = 0.0;
        double gy = 0.0;
        for (Ring ring : rings) {
            double strength = normalStrength(ring, time);
            if (strength == 0.0) {
                continue;
            }
            double dx = wrap(x - ring.x());
            double dy = wrap(y - ring.y());
            double dist = Math.hypot(dx, dy);
            if (dist == 0.0) {
                continue;
            }
            double r = radius(ring, time);
            double u = (dist - r) / ringWidth;
            double dhdDist = amplitude * strength * (-2.0 * u / ringWidth) * Math.exp(-u * u);
            gx += dhdDist * dx / dist;
            gy += dhdDist * dy / dist;
        }
        return new double[]{gx, gy};
    }

    /**
     * Höhe aller Ringe an einem Punkt.
     *
     * @param x     Punkt in Kachelkoordinaten
     * @param y     Punkt in Kachelkoordinaten
     * @param time  Zeit in Sekunden
     * @param rings lebende Ringe
     * @return Höhe
     */
    public double height(double x, double y, double time, List<Ring> rings) {
        double h = 0.0;
        for (Ring ring : rings) {
            double strength = normalStrength(ring, time);
            if (strength == 0.0) {
                continue;
            }
            double dist = Math.hypot(wrap(x - ring.x()), wrap(y - ring.y()));
            double u = (dist - radius(ring, time)) / ringWidth;
            h += amplitude * strength * Math.exp(-u * u);
        }
        return h;
    }

    /**
     * Abbildung auf den Bereich {@code [-P/2, P/2)}, damit der Abstand über die Kachelgrenze umläuft.
     *
     * @param v Differenz
     * @return umlaufend abgebildete Differenz
     */
    private double wrap(double v) {
        return v - tilePeriod * Math.rint(v / tilePeriod);
    }
}
