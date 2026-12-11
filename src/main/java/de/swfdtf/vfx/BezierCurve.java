package de.swfdtf.vfx;

import java.util.List;

/**
 * Kubische Bezier-Kurve über die normierte Lebenszeit ({@code #4845}). Die Zeitkoordinaten der Kontrollpunkte
 * liegen bei {@code 0, 1/3, 2/3, 1}, die Kurvenzeit entspricht daher exakt der Lebenszeit; mehrere Segmente werden
 * gleich lang aneinandergereiht.
 *
 * @param segments Segmente (mindestens eines)
 */
public record BezierCurve(List<Segment> segments) {

    /**
     * Ein Segment als vier Kontrollwerte.
     *
     * @param p0 Startwert
     * @param p1 erster Kontrollwert
     * @param p2 zweiter Kontrollwert
     * @param p3 Endwert
     */
    public record Segment(float p0, float p1, float p2, float p3) {
    }

    /**
     * Prüft die Segmente.
     *
     * @param segments Segmente
     */
    public BezierCurve {
        segments = List.copyOf(segments);
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("Kurve ohne Segmente");
        }
    }

    /**
     * Konstante Kurve.
     *
     * @param value Wert
     * @return Kurve
     */
    public static BezierCurve constant(float value) {
        return of(value, value, value, value);
    }

    /**
     * Kurve mit einem Segment.
     *
     * @param p0 Startwert
     * @param p1 erster Kontrollwert
     * @param p2 zweiter Kontrollwert
     * @param p3 Endwert
     * @return Kurve
     */
    public static BezierCurve of(float p0, float p1, float p2, float p3) {
        return new BezierCurve(List.of(new Segment(p0, p1, p2, p3)));
    }

    /**
     * Wertet die Kurve aus.
     *
     * @param t normierte Lebenszeit (wird auf {@code 0..1} geklemmt)
     * @return Wert
     */
    public float evaluate(float t) {
        float x = Math.max(0f, Math.min(1f, t)) * segments.size();
        int i = Math.min(segments.size() - 1, (int) x);
        Segment s = segments.get(i);
        float u = x - i;
        float v = 1f - u;
        return v * v * v * s.p0() + 3f * v * v * u * s.p1() + 3f * v * u * u * s.p2() + u * u * u * s.p3();
    }
}
