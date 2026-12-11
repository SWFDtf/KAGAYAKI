package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Objects;

/**
 * Kurven-Editor mit kubischen Bezier- und Hermite-Tangentengriffen auf einer gemeinsamen Wert-Zeit-Achse
 * ({@code #1234}).
 *
 * <p>Alle animierten Spuren der {@link SceneTimeline} liegen auf derselben Achse; Griffe zeigt die gewählte Spur.
 * Im Hermite-Modus liegen die Griffe fest bei einem bzw. zwei Dritteln der Segmentdauer, nur die Steigung ist
 * veränderlich. Bei gleichen Endwerten eines Segments hat der Wertanteil eines Griffs keine Wirkung (ATL
 * interpoliert dort konstant) und bleibt unverändert.</p>
 */
public final class BezierCurveEditor extends UiNode {

    private static final float GRIP = 6.0f;
    private static final int CURVE_STEPS = 48;
    private static final String[] COLORS = {ThemePalette.ACCENT_HOVER, ThemePalette.SUCCESS, ThemePalette.WARNING,
        ThemePalette.ERROR, ThemePalette.ACTIVE_SELECTED};

    private final SceneTimeline timeline;
    private final SceneTimelineEvaluator evaluator;
    private SceneTimeline.Track selected;
    private boolean hermite;
    private double maxTime = 1.0;
    private float minValue;
    private float maxValue = 1.0f;
    private SceneTimeline.Keyframe dragStart;
    private SceneTimeline.Keyframe dragEnd;
    private int dragHandle;
    private Runnable onChange = () -> {
    };

    /**
     * Erzeugt den Editor und passt die Achsen an.
     *
     * @param timeline Zeitleiste
     */
    public BezierCurveEditor(SceneTimeline timeline) {
        this.timeline = Objects.requireNonNull(timeline, "timeline");
        this.evaluator = new SceneTimelineEvaluator(timeline);
        setBackgroundColorHex(ThemePalette.CANVAS_BG);
        fit();
    }

    /** Passt die gemeinsame Achse an alle Keyframes an. */
    public void fit() {
        double time = 0.0;
        float lo = Float.POSITIVE_INFINITY;
        float hi = Float.NEGATIVE_INFINITY;
        for (SceneTimeline.Track track : curves()) {
            for (SceneTimeline.Keyframe key : track.keys()) {
                time = Math.max(time, key.time());
                lo = Math.min(lo, key.value());
                hi = Math.max(hi, key.value());
            }
        }
        maxTime = time > 0.0 ? time : 1.0;
        minValue = lo <= hi ? lo : 0.0f;
        maxValue = hi > minValue ? hi : minValue + 1.0f;
    }

    /**
     * Zoomt die gemeinsame Werteachse, etwa um Kanäle mit kleinem Wertebereich wie {@code alpha} zu bearbeiten.
     *
     * @param lowest  Wert am unteren Rand
     * @param highest Wert am oberen Rand ({@code > lowest})
     */
    public void setValueRange(float lowest, float highest) {
        if (!(highest > lowest)) {
            throw new IllegalArgumentException("highest > lowest erwartet");
        }
        minValue = lowest;
        maxValue = highest;
    }

    /**
     * Wählt die Spur, deren Griffe bearbeitet werden.
     *
     * @param track animierte Spur
     */
    public void select(SceneTimeline.Track track) {
        selected = track;
    }

    /**
     * Schaltet zwischen Bezier- und Hermite-Griffen um.
     *
     * @param enabled {@code true} für Hermite
     */
    public void setHermite(boolean enabled) {
        hermite = enabled;
    }

    /**
     * Registriert eine Reaktion auf Griffbewegungen.
     *
     * @param action Aktion
     */
    public void onChange(Runnable action) {
        onChange = Objects.requireNonNull(action, "action");
    }

    /**
     * Liefert die Pixelposition eines Punktes der gemeinsamen Achse.
     *
     * @param time  Sekunden
     * @param value Wert
     * @return Position
     */
    public Vec2f toScreen(double time, float value) {
        Rect2f c = getContentBounds();
        return new Vec2f(c.x() + (float) (time / maxTime) * c.width(),
                c.bottom() - (value - minValue) / (maxValue - minValue) * c.height());
    }

    /**
     * Liefert die Position eines Tangentengriffs der gewählten Spur.
     *
     * @param segment Segmentindex
     * @param handle  1 oder 2
     * @return Position
     */
    public Vec2f handlePosition(int segment, int handle) {
        SceneTimeline.Keyframe a = selected.keys().get(segment);
        SceneTimeline.Keyframe b = selected.keys().get(segment + 1);
        float x = handle == 1 ? a.x1() : a.x2();
        float y = handle == 1 ? a.y1() : a.y2();
        return toScreen(a.time() + x * (b.time() - a.time()), a.value() + y * (b.value() - a.value()));
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || selected == null) {
            return false;
        }
        List<SceneTimeline.Keyframe> keys = selected.keys();
        for (int i = 0; i + 1 < keys.size(); i++) {
            for (int handle = 1; handle <= 2; handle++) {
                Vec2f p = handlePosition(i, handle);
                if (Math.abs(p.x() - lx) <= GRIP && Math.abs(p.y() - ly) <= GRIP) {
                    dragStart = keys.get(i);
                    dragEnd = keys.get(i + 1);
                    dragHandle = handle;
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragStart == null) {
            return;
        }
        Rect2f c = getContentBounds();
        double time = (lx - c.x()) / c.width() * maxTime;
        float value = minValue + (c.bottom() - ly) / c.height() * (maxValue - minValue);
        float x = (float) ((time - dragStart.time()) / (dragEnd.time() - dragStart.time()));
        if (!Float.isFinite(x)) {
            return;
        }
        if (hermite) {
            x = dragHandle == 1 ? 1.0f / 3.0f : 2.0f / 3.0f;
        }
        float delta = dragEnd.value() - dragStart.value();
        float y = delta != 0.0f ? (value - dragStart.value()) / delta
                : dragHandle == 1 ? dragStart.y1() : dragStart.y2();
        if (dragHandle == 1) {
            dragStart.setEase(x, y, hermite ? 2.0f / 3.0f : dragStart.x2(), dragStart.y2());
        } else {
            dragStart.setEase(hermite ? 1.0f / 3.0f : dragStart.x1(), dragStart.y1(), x, y);
        }
        onChange.run();
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (dragStart == null) {
            return false;
        }
        onMouseMoved(lx, ly, true);
        dragStart = null;
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        int index = 0;
        for (SceneTimeline.Track track : curves()) {
            String color = COLORS[index++ % COLORS.length];
            for (int i = 0; i <= CURVE_STEPS * 4; i++) {
                double t = maxTime * i / (CURVE_STEPS * 4);
                dot(pipeline, toScreen(t, evaluator.sample(track, t)), 2.0f, color);
            }
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, track.target() + "." + track.property(),
                    getBounds().x() + 4.0f, getBounds().y() + index * 14.0f - 10.0f, 12.0f, color, false);
        }
        if (selected != null) {
            for (int i = 0; i + 1 < selected.keys().size(); i++) {
                dot(pipeline, handlePosition(i, 1), GRIP * 2.0f, ThemePalette.TEXT_PRIMARY);
                dot(pipeline, handlePosition(i, 2), GRIP * 2.0f, ThemePalette.TEXT_PRIMARY);
            }
        }
    }

    private static void dot(RenderPipeline2D pipeline, Vec2f at, float size, String color) {
        UiRenderSupport.drawRect(pipeline, at.x() - size * 0.5f, at.y() - size * 0.5f, size, size, color, 1.0f);
    }

    private List<SceneTimeline.Track> curves() {
        return timeline.tracks().stream().filter(t -> t.property() != null && !t.keys().isEmpty()).toList();
    }
}
