package de.swfdtf.graphics;

import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Text auf einer kubischen Bézier-Kurve ({@code #2716}): Zeichen sitzen nach Bogenlänge und drehen mit der
 * Tangente; in engen Radien wird der Abstand so vergrößert, dass sich die Zeichenkästen nicht schneiden.
 */
public final class BezierPathTextLayout {

    /**
     * Platz eines Zeichens.
     *
     * @param index Zeichen
     * @param position Mitte der Grundlinie
     * @param angle Drehung im Bogenmaß
     * @param length Bogenlänge an dieser Mitte
     */
    public record Placement(int index, Vec2f position, float angle, float length) {
    }

    private static final int SAMPLES = 2048;

    private final float[] xs = new float[SAMPLES + 1];
    private final float[] ys = new float[SAMPLES + 1];
    private final float[] lengths = new float[SAMPLES + 1];

    /**
     * Neue Kurve.
     *
     * @param start Anfang
     * @param control1 erster Kontrollpunkt
     * @param control2 zweiter Kontrollpunkt
     * @param end Ende
     */
    public BezierPathTextLayout(Vec2f start, Vec2f control1, Vec2f control2, Vec2f end) {
        for (int i = 0; i <= SAMPLES; i++) {
            float t = (float) i / SAMPLES;
            float u = 1.0f - t;
            float a = u * u * u;
            float b = 3 * u * u * t;
            float c = 3 * u * t * t;
            float d = t * t * t;
            xs[i] = a * start.x() + b * control1.x() + c * control2.x() + d * end.x();
            ys[i] = a * start.y() + b * control1.y() + c * control2.y() + d * end.y();
            if (i > 0) {
                lengths[i] = lengths[i - 1] + (float) Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
            }
        }
    }

    /**
     * Bogenlänge.
     *
     * @return Länge
     */
    public float length() {
        return lengths[SAMPLES];
    }

    /**
     * Setzt Zeichen entlang der Kurve.
     *
     * @param advances Vorschub je Zeichen
     * @param ascent Höhe über der Grundlinie, für den Abstand in Kurven (Normale zeigt nach oben)
     * @param tracking zusätzlicher Abstand
     * @return Plätze; Zeichen hinter dem Ende fehlen
     */
    public List<Placement> layout(float[] advances, float ascent, float tracking) {
        List<Placement> result = new ArrayList<>();
        float cursor = 0.0f;
        Placement before = null;
        for (int i = 0; i < advances.length; i++) {
            float center = cursor + advances[i] / 2.0f;
            if (before != null) {
                // Bei Biegung zur Oberlänge laufen die Kästen oben zusammen: nachschieben, bis sie frei sind.
                float base = center;
                for (int pass = 0; pass < 8; pass++) {
                    float turn = wrap(at(i, center).angle() - before.angle());
                    if (turn >= 0.0f) {
                        break;
                    }
                    center = base + 2.0f * ascent * (float) Math.tan(Math.min(-turn, 2.6f) / 2.0f);
                }
            }
            if (center + advances[i] / 2.0f > length()) {
                break;
            }
            before = at(i, center);
            result.add(before);
            cursor = center + advances[i] / 2.0f + tracking;
        }
        return result;
    }

    private static float wrap(float angle) {
        return (float) Math.atan2(Math.sin(angle), Math.cos(angle));
    }

    private Placement at(int index, float distance) {
        float clamped = Math.clamp(distance, 0.0f, length());
        int low = 0;
        int high = SAMPLES;
        while (high - low > 1) {
            int mid = (low + high) >>> 1;
            if (lengths[mid] < clamped) {
                low = mid;
            } else {
                high = mid;
            }
        }
        float span = lengths[high] - lengths[low];
        float f = span > 0 ? (clamped - lengths[low]) / span : 0.0f;
        return new Placement(index, new Vec2f(xs[low] + (xs[high] - xs[low]) * f, ys[low] + (ys[high] - ys[low]) * f),
                (float) Math.atan2(ys[high] - ys[low], xs[high] - xs[low]), clamped);
    }
}
