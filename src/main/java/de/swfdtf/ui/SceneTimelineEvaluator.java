package de.swfdtf.ui;

import de.swfdtf.math.Easing;
import de.swfdtf.math.Transform2D;

import java.util.List;
import java.util.Objects;

/**
 * Wertet eine {@link SceneTimeline} zu einem Zeitpunkt aus und exportiert sie als ATL-Transform ({@code #1234}).
 *
 * <p>Der Auswerter hält keinen Cache: Änderungen an Keyframes oder Tangenten wirken beim nächsten Aufruf. Er
 * rechnet wie die ATL-Laufzeit ({@code Easing.cubicBezier} auf {@code float}-Fortschritt), und der Export schreibt
 * dieselben {@code float}-Kontrollpunkte als {@code warp cubic_bezier(...)}.</p>
 */
public final class SceneTimelineEvaluator {

    /** Animierbare Eigenschaften. */
    public static final List<String> PROPERTIES = List.of("xpos", "ypos", "zoom", "alpha", "rotate");

    private final SceneTimeline timeline;

    /**
     * Erzeugt einen Auswerter.
     *
     * @param timeline Zeitleiste
     */
    public SceneTimelineEvaluator(SceneTimeline timeline) {
        this.timeline = Objects.requireNonNull(timeline, "timeline");
    }

    /**
     * Liefert den Wert einer Spur.
     *
     * @param track Spur mit mindestens einem Keyframe
     * @param time  Sekunden
     * @return interpolierter Wert; vor dem ersten bzw. nach dem letzten Keyframe dessen Wert
     */
    public float sample(SceneTimeline.Track track, double time) {
        List<SceneTimeline.Keyframe> keys = track.keys();
        SceneTimeline.Keyframe previous = keys.get(0);
        if (time <= previous.time()) {
            return previous.value();
        }
        for (int i = 1; i < keys.size(); i++) {
            SceneTimeline.Keyframe next = keys.get(i);
            if (time < next.time()) {
                float duration = (float) (next.time() - previous.time());
                float raw = (float) Math.clamp((time - previous.time()) / duration, 0.0, 1.0);
                float eased = Easing.cubicBezier(raw, previous.x1(), previous.y1(), previous.x2(), previous.y2());
                return previous.value() + (next.value() - previous.value()) * eased;
            }
            previous = next;
        }
        return previous.value();
    }

    /**
     * Überträgt alle animierten Eigenschaften eines Ziels auf eine Transformation.
     *
     * @param target Zielobjekt
     * @param time   Sekunden
     * @param out    Transformation
     */
    public void apply(String target, double time, Transform2D out) {
        for (SceneTimeline.Track track : timeline.tracks()) {
            if (track.property() == null || track.keys().isEmpty() || !track.target().equals(target)
                    || !timeline.isAudible(track)) {
                continue;
            }
            float v = sample(track, time);
            switch (track.property()) {
                case "xpos" -> out.setXpos(v);
                case "ypos" -> out.setYpos(v);
                case "zoom" -> out.setZoom(v);
                case "alpha" -> out.setAlpha(v);
                default -> out.setRotate(v);
            }
        }
    }

    /**
     * Exportiert die Spuren eines Ziels als vJava-ATL.
     *
     * @param transformName Name des Transforms
     * @param target        Zielobjekt
     * @return {@code transform}-Definition mit je einem parallelen Block pro Eigenschaft
     */
    public String exportAtl(String transformName, String target) {
        StringBuilder out = new StringBuilder("transform ").append(transformName).append(":\n    parallel:\n");
        for (SceneTimeline.Track track : timeline.tracks()) {
            if (track.property() == null || track.keys().isEmpty() || !track.target().equals(target)) {
                continue;
            }
            SceneTimeline.Keyframe previous = track.keys().get(0);
            out.append("        block:\n            ")
                    .append(track.property()).append(' ').append(previous.value()).append('\n');
            if (previous.time() > 0.0) {
                out.append("            pause ").append((float) previous.time()).append('\n');
            }
            for (SceneTimeline.Keyframe next : track.keys().subList(1, track.keys().size())) {
                out.append("            warp cubic_bezier(").append(previous.x1()).append(',')
                        .append(previous.y1()).append(',').append(previous.x2()).append(',').append(previous.y2())
                        .append(") ").append((float) (next.time() - previous.time())).append(' ')
                        .append(track.property()).append(' ').append(next.value()).append('\n');
                previous = next;
            }
        }
        return out.toString();
    }
}
