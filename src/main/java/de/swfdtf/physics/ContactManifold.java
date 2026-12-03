package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistentes Contact-Manifold eines Körperpaars mit bis zu vier Punkten ({@code #3626}).
 *
 * <p>Neue Kontaktpunkte werden über ihre Feature-ID (Fallback: räumliche Nähe) mit dem Vorframe abgeglichen und
 * übernehmen bei Treffer die akkumulierten Impulse (Warm-Start). Gecachte Punkte, deren lokale Anker in Normal- oder
 * Tangentialrichtung zu weit gedriftet sind, werden automatisch verworfen. Mehr als vier Kandidaten werden mit einer
 * Maximal-Aufspannflächen-Heuristik reduziert (tiefster Punkt, entferntester Punkt, maximale Dreiecksfläche, maximal
 * außerhalb des Dreiecks liegender vierter Punkt).</p>
 */
public final class ContactManifold {

    /** Maximale Punktanzahl. */
    public static final int MAX_POINTS = 4;

    /** Standard-Drift-Schwelle (m) für Invalidierung und Nähe-Abgleich. */
    public static final double DEFAULT_BREAKING_THRESHOLD = 0.02;

    private final RigidBody bodyA;
    private final RigidBody bodyB;
    private final double breakingThreshold;
    private final List<ContactPoint> points = new ArrayList<>(MAX_POINTS + 1);

    /** Kopplungsmatrix der Normalzeilen (4×4, Spaltenindex = Impulspunkt), vom Löser pro Tick befüllt. */
    final double[] blockK = new double[MAX_POINTS * MAX_POINTS];

    /** Haft-/Gleitreibung des Kontakts, vom Löser pro Tick aus den Materialien befüllt (`#3651`). */
    double staticMu;
    double dynamicMu;

    /** Reibungsregime: {@code true} = Gleitreibung (μd), {@code false} = Haftreibung (μs); persistent (`#3651`). */
    boolean sliding;

    /**
     * Erzeugt ein leeres Manifold.
     *
     * @param bodyA             Körper A
     * @param bodyB             Körper B
     * @param breakingThreshold Drift-Schwelle in Metern
     */
    public ContactManifold(RigidBody bodyA, RigidBody bodyB, double breakingThreshold) {
        this.bodyA = bodyA;
        this.bodyB = bodyB;
        this.breakingThreshold = breakingThreshold;
    }

    double breakingThreshold() {
        return breakingThreshold;
    }

    /** Ersetzt die Punkte unverändert (Snapshot-Wiederherstellung, {@code #3648}). */
    void restorePoints(List<ContactPoint> restored) {
        points.clear();
        points.addAll(restored);
    }

    /**
     * Körper A.
     *
     * @return Körper A
     */
    public RigidBody bodyA() {
        return bodyA;
    }

    /**
     * Körper B.
     *
     * @return Körper B
     */
    public RigidBody bodyB() {
        return bodyB;
    }

    /**
     * Anzahl der Punkte.
     *
     * @return {@code 0..MAX_POINTS}
     */
    public int pointCount() {
        return points.size();
    }

    /**
     * Liefert einen Punkt.
     *
     * @param index Index
     * @return Kontaktpunkt
     */
    public ContactPoint point(int index) {
        return points.get(index);
    }

    /**
     * Verwirft alle gecachten Punkte.
     */
    public void clear() {
        points.clear();
    }

    /**
     * Aktualisiert die gecachten Punkte auf die aktuellen Posen und verwirft gedriftete Punkte.
     *
     * @return Anzahl verworfener Punkte
     */
    public int refresh() {
        int removed = 0;
        for (int i = points.size() - 1; i >= 0; i--) {
            ContactPoint p = points.get(i);
            double tangential = p.refresh(bodyA, bodyB);
            if (p.separation() > breakingThreshold || tangential > breakingThreshold) {
                points.remove(i);
                removed++;
            }
        }
        return removed;
    }

    /**
     * Übernimmt neue Kontaktpunkte und gleicht sie mit dem Cache ab.
     *
     * @param fresh      neue Punkte des aktuellen Ticks
     * @param replaceAll {@code true}: vollständiger Satz (Clipping) ersetzt den Cache; {@code false}: Punkte werden
     *                   persistent hinzugefügt (z. B. Einzelpunkte aus EPA)
     * @return Anzahl der Cache-Treffer (warm gestartete Punkte)
     */
    public int update(List<ContactPoint> fresh, boolean replaceAll) {
        int hits = 0;
        List<ContactPoint> matchedOld = new ArrayList<>(MAX_POINTS);
        for (ContactPoint p : fresh) {
            ContactPoint match = findMatch(p, matchedOld);
            if (match != null) {
                p.inheritFrom(match);
                matchedOld.add(match);
                hits++;
            }
        }
        if (replaceAll) {
            points.clear();
            points.addAll(fresh);
        } else {
            points.removeAll(matchedOld);
            points.addAll(fresh);
        }
        if (points.size() > MAX_POINTS) {
            List<ContactPoint> reduced = reduce(points);
            points.clear();
            points.addAll(reduced);
        }
        return hits;
    }

    private ContactPoint findMatch(ContactPoint p, List<ContactPoint> taken) {
        if (p.featureId() != ContactPoint.NO_FEATURE) {
            for (ContactPoint old : points) {
                if (old.featureId() == p.featureId() && !taken.contains(old)) {
                    return old;
                }
            }
        }
        ContactPoint best = null;
        double bestSq = breakingThreshold * breakingThreshold;
        for (ContactPoint old : points) {
            if (taken.contains(old)) {
                continue;
            }
            double dSq = old.worldA().sub(p.worldA()).lengthSquared();
            if (dSq <= bestSq) {
                bestSq = dSq;
                best = old;
            }
        }
        return best;
    }

    /**
     * Reduziert eine Kandidatenmenge auf höchstens vier Punkte mit maximaler Aufspannfläche.
     *
     * @param candidates Kandidaten (mindestens ein Punkt)
     * @return höchstens vier Punkte in deterministischer Reihenfolge
     */
    public static List<ContactPoint> reduce(List<ContactPoint> candidates) {
        if (candidates.size() <= MAX_POINTS) {
            return new ArrayList<>(candidates);
        }
        Vec3 n = candidates.get(0).normal();
        ContactPoint p0 = candidates.get(0);
        for (ContactPoint c : candidates) {
            if (c.separation() < p0.separation()) {
                p0 = c;
            }
        }
        ContactPoint p1 = null;
        double best = -1;
        for (ContactPoint c : candidates) {
            double d = c.worldA().sub(p0.worldA()).lengthSquared();
            if (c != p0 && d > best) {
                best = d;
                p1 = c;
            }
        }
        ContactPoint p2 = null;
        best = -1;
        double sign = 1;
        for (ContactPoint c : candidates) {
            if (c == p0 || c == p1) {
                continue;
            }
            double area = signedArea(p0, p1, c, n);
            if (Math.abs(area) > best) {
                best = Math.abs(area);
                p2 = c;
                sign = Math.signum(area) == 0 ? 1 : Math.signum(area);
            }
        }
        ContactPoint p3 = null;
        best = -Double.MAX_VALUE;
        for (ContactPoint c : candidates) {
            if (c == p0 || c == p1 || c == p2) {
                continue;
            }
            // Je negativer die vorzeichenbehaftete Fläche gegenüber einer Dreieckskante, desto weiter außen.
            double outside = Math.max(-sign * signedArea(p0, p1, c, n),
                    Math.max(-sign * signedArea(p1, p2, c, n), -sign * signedArea(p2, p0, c, n)));
            if (outside > best) {
                best = outside;
                p3 = c;
            }
        }
        List<ContactPoint> out = new ArrayList<>(MAX_POINTS);
        for (ContactPoint c : candidates) {
            if (c == p0 || c == p1 || c == p2 || c == p3) {
                out.add(c);
            }
        }
        return out;
    }

    private static double signedArea(ContactPoint a, ContactPoint b, ContactPoint c, Vec3 n) {
        return b.worldA().sub(a.worldA()).cross(c.worldA().sub(a.worldA())).dot(n);
    }
}
