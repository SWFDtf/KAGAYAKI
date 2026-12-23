package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

/**
 * Isometrische Buchseiten-Biegung für 3D-Tagebücher (Kapitel 4, {@code #1782}).
 *
 * <p>Die Seite wird als Bogen um die Heftkante (Spine bei {@code s = 0}) gebogen. Der Biegewinkel ist
 * {@code phi = pi * t} für Fortschritt {@code t} in {@code [0, 1]}, der Biegeradius {@code r = W / phi}.
 * Jeder Punkt mit Bogenabstand {@code s} zur Kante liegt damit bei {@code theta = s / r} auf dem Kreisbogen.
 * Die Bogenlänge vom Spine bis zur Kante ist dadurch exakt {@code W} für jedes {@code t}; die Seite dehnt sich
 * nicht. Alle Zeilen der Seite (Parameter {@code y}) folgen derselben Biegung, daher ist die Abbildung
 * zylindrisch, nicht konisch mit zeilenabhängigem Radius.</p>
 *
 * <p>Dies ist das CPU-Referenzmodell der Vertex-Abbildung. Ein GLSL-Vertex-Shader mit GPU-Test ist nicht Teil dieser
 * Klasse.</p>
 */
public final class BookPageCurl3D {

    /** Maximaler Biegewinkel in Radiant, bei {@code t = 1}. */
    public static final double MAX_BEND_RADIANS = Math.PI;

    private BookPageCurl3D() {
    }

    /**
     * Position eines Seitenpunkts nach der Biegung.
     *
     * @param arcFromSpine Bogenabstand zur Heftkante, zwischen 0 und {@code pageWidth}
     * @param y            Höhe auf der Seite, unverändert
     * @param pageWidth    Seitenbreite, positiv
     * @param t            Fortschritt des Umblätterns, zwischen 0 und 1
     * @return Weltposition des Punkts
     * @throws IllegalArgumentException wenn Breite oder Fortschritt außerhalb des gültigen Bereichs liegen
     */
    public static Vec3 bend(double arcFromSpine, double y, double pageWidth, double t) {
        requireArguments(pageWidth, t);
        double s = Math.max(0.0, Math.min(pageWidth, arcFromSpine));
        double phi = MAX_BEND_RADIANS * t;
        if (phi < 1.0e-12) {
            return new Vec3(s, y, 0.0);
        }
        double radius = pageWidth / phi;
        double theta = s / radius;
        return new Vec3(radius * Math.sin(theta), y, radius * (1.0 - Math.cos(theta)));
    }

    /**
     * Bogenlänge vom Spine bis zur Kante, berechnet als Summe feiner Sehnen über {@code samples} Abschnitte.
     *
     * @param pageWidth Seitenbreite, positiv
     * @param t         Fortschritt, zwischen 0 und 1
     * @param y         Höhe der Zeile
     * @param samples   Anzahl der Abschnitte, mindestens 1
     * @return geschätzte Bogenlänge; sie unterschätzt die echte Länge nur um höchstens {@code O(1 / samples^2)}
     * @throws IllegalArgumentException bei ungültigen Argumenten
     */
    public static double arcLength(double pageWidth, double t, double y, int samples) {
        requireArguments(pageWidth, t);
        if (samples < 1) {
            throw new IllegalArgumentException("samples muss mindestens 1 sein");
        }
        double length = 0.0;
        Vec3 previous = bend(0.0, y, pageWidth, t);
        for (int i = 1; i <= samples; i++) {
            double s = pageWidth * i / samples;
            Vec3 current = bend(s, y, pageWidth, t);
            length += current.sub(previous).length();
            previous = current;
        }
        return length;
    }

    private static void requireArguments(double pageWidth, double t) {
        if (!(pageWidth > 0.0) || !Double.isFinite(pageWidth)) {
            throw new IllegalArgumentException("Seitenbreite muss endlich und positiv sein: " + pageWidth);
        }
        if (!(t >= 0.0 && t <= 1.0)) {
            throw new IllegalArgumentException("Fortschritt muss in [0, 1] liegen: " + t);
        }
    }
}
