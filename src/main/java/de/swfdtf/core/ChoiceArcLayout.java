package de.swfdtf.core;

import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Ordnet Auswahlmöglichkeiten für Einhandbedienung auf einem 110°-Bogen in einer unteren Ecke an ({@code #2594}).
 */
public final class ChoiceArcLayout {

    /** Bogenweite in Grad. */
    public static final float ARC_DEGREES = 110.0f;

    private ChoiceArcLayout() {
    }

    /**
     * Berechnet die Mittelpunkte.
     *
     * @param count      Anzahl der Möglichkeiten
     * @param width      Breite der Fläche
     * @param height     Höhe der Fläche
     * @param radius     Bogenradius
     * @param rightThumb ob rechts unten angeordnet wird
     * @return Mittelpunkte vom waagerechten zum senkrechten Ende
     */
    public static List<Vector2f> positions(int count, float width, float height, float radius, boolean rightThumb) {
        float inset = radius * 0.25f;
        float cx = rightThumb ? width - inset : inset;
        float cy = height - inset;
        List<Vector2f> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            float t = count == 1 ? 0.5f : i / (float) (count - 1);
            double angle = Math.toRadians(170.0 + ARC_DEGREES * t);
            float dx = (float) Math.cos(angle) * radius;
            result.add(new Vector2f(cx + (rightThumb ? dx : -dx), cy + (float) Math.sin(angle) * radius));
        }
        return result;
    }
}
