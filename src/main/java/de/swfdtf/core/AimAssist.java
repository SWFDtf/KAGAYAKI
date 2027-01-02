package de.swfdtf.core;

import de.swfdtf.math.Rect2f;
import org.joml.Vector2f;

import java.util.List;
import java.util.Optional;

/**
 * Motorische Zielhilfe: bremst Kamera oder Zeiger über Zielen und kann auf das nächste Ziel springen
 * ({@code #2477}).
 *
 * @param strength    Anteil, um den die Geschwindigkeit auf Zielen sinkt, in {@code [0, 1]}
 * @param competitive {@code true} schaltet die Hilfe für Bestenlisten ab
 */
public record AimAssist(float strength, boolean competitive) {

    /** Begrenzt die Stärke. */
    public AimAssist {
        strength = Float.isFinite(strength) ? Math.clamp(strength, 0.0f, 1.0f) : 0.0f;
    }

    /**
     * Skaliert eine Bewegung.
     *
     * @param delta   Bewegung oder Winkelgeschwindigkeit
     * @param x       Zielpunkt des Fadenkreuzes X
     * @param y       Zielpunkt Y
     * @param targets Trefferflächen
     * @return verlangsamt über einem Ziel, sonst unverändert
     */
    public float slow(float delta, float x, float y, List<Rect2f> targets) {
        if (competitive || targets.stream().noneMatch(t -> t.contains(x, y))) {
            return delta;
        }
        return delta * (1.0f - strength);
    }

    /**
     * Sucht das nächste Ziel für den optionalen Sprung.
     *
     * @param x       Zeiger X
     * @param y       Zeiger Y
     * @param radius  Fangradius
     * @param targets Trefferflächen
     * @return Mittelpunkt des nächsten Ziels im Radius
     */
    public Optional<Vector2f> snap(float x, float y, float radius, List<Rect2f> targets) {
        if (competitive) {
            return Optional.empty();
        }
        return targets.stream()
                .map(t -> new Vector2f(t.centerX(), t.centerY()))
                .filter(c -> c.distance(x, y) <= radius)
                .min((a, b) -> Float.compare(a.distance(x, y), b.distance(x, y)));
    }
}
