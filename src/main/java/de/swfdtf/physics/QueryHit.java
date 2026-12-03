package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

/**
 * Wiederverwendbares, veränderliches Trefferergebnis für Strahl- und Shape-Abfragen ({@code #3636}, {@code #3637}).
 *
 * <p>Die Felder werden von {@link SceneQuery} überschrieben; wer das Ergebnis behalten will, kopiert es mit
 * {@link #copyFrom(QueryHit)}. Zugriffe über primitive Getter erzeugen keine Objekte.</p>
 */
public final class QueryHit {

    private RigidBody body;
    private double distance;
    private double pointX;
    private double pointY;
    private double pointZ;
    private double normalX;
    private double normalY;
    private double normalZ;
    private double u;
    private double v;
    private boolean startedInside;

    /** Erzeugt ein leeres Ergebnis (ohne Treffer). */
    public QueryHit() {
        clear();
    }

    /**
     * Getroffener Körper.
     *
     * @return Körper oder {@code null} ohne Treffer
     */
    public RigidBody body() {
        return body;
    }

    /**
     * Distanz entlang der normierten Richtung (Strahl: Eintrittsabstand; Shape-Cast: Time-of-Impact-Distanz).
     *
     * @return Distanz in Metern
     */
    public double distance() {
        return distance;
    }

    /**
     * Trefferpunkt x (Oberflächenpunkt des getroffenen Körpers).
     *
     * @return Weltkoordinate
     */
    public double pointX() {
        return pointX;
    }

    /**
     * Trefferpunkt y.
     *
     * @return Weltkoordinate
     */
    public double pointY() {
        return pointY;
    }

    /**
     * Trefferpunkt z.
     *
     * @return Weltkoordinate
     */
    public double pointZ() {
        return pointZ;
    }

    /**
     * Oberflächennormale x (Einheitsvektor, vom getroffenen Körper weg zur Abfrage hin).
     *
     * @return Komponente
     */
    public double normalX() {
        return normalX;
    }

    /**
     * Oberflächennormale y.
     *
     * @return Komponente
     */
    public double normalY() {
        return normalY;
    }

    /**
     * Oberflächennormale z.
     *
     * @return Komponente
     */
    public double normalZ() {
        return normalZ;
    }

    /**
     * Textur-Koordinate u (Quader: {@code [0, 1]} je Fläche; Kugel: Längengrad {@code [0, 1]}; sonst planare
     * Projektion in Metern, siehe {@link SceneQuery}). Bei Shape-Casts 0.
     *
     * @return u
     */
    public double u() {
        return u;
    }

    /**
     * Textur-Koordinate v (Kugel: Breitengrad {@code [0, 1]}).
     *
     * @return v
     */
    public double v() {
        return v;
    }

    /**
     * Gibt an, ob die Abfrage bereits im Inneren des Körpers begann (Distanz 0, Normale gegen die Richtung).
     *
     * @return {@code true} bei Start im Inneren
     */
    public boolean startedInside() {
        return startedInside;
    }

    /**
     * Trefferpunkt als Vektor (allokiert).
     *
     * @return Punkt
     */
    public Vec3 point() {
        return new Vec3(pointX, pointY, pointZ);
    }

    /**
     * Normale als Vektor (allokiert).
     *
     * @return Normale
     */
    public Vec3 normal() {
        return new Vec3(normalX, normalY, normalZ);
    }

    /**
     * Kopiert alle Felder.
     *
     * @param other Quelle
     */
    public void copyFrom(QueryHit other) {
        body = other.body;
        distance = other.distance;
        pointX = other.pointX;
        pointY = other.pointY;
        pointZ = other.pointZ;
        normalX = other.normalX;
        normalY = other.normalY;
        normalZ = other.normalZ;
        u = other.u;
        v = other.v;
        startedInside = other.startedInside;
    }

    /** Setzt alle Felder (paketintern). */
    void set(RigidBody hitBody, double hitDistance, double px, double py, double pz,
             double nx, double ny, double nz, double hitU, double hitV, boolean inside) {
        body = hitBody;
        distance = hitDistance;
        pointX = px;
        pointY = py;
        pointZ = pz;
        normalX = nx;
        normalY = ny;
        normalZ = nz;
        u = hitU;
        v = hitV;
        startedInside = inside;
    }

    /** Setzt den Treffer zurück. */
    void clear() {
        body = null;
        distance = Double.POSITIVE_INFINITY;
        startedInside = false;
    }
}
