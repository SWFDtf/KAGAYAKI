package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import org.lwjgl.glfw.GLFW;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Multi-Track-Keyframe-Dope-Sheet mit Box-Selektion, gemeinsamem Verschieben und Scrub-Vorschau ({@code #1233}).
 *
 * <p>Ziehen auf freier Fläche zieht einen Auswahlrahmen auf, Ziehen an einer ausgewählten Raute verschiebt die
 * ganze Auswahl, Ziehen im Lineal bewegt den Abspielkopf. Jede dieser Aktionen wertet die Vorschau sofort neu aus.</p>
 */
public final class DopeSheetView extends UiNode {

    /** Breite der Spurnamen-Spalte. */
    public static final float LABEL_WIDTH = 120.0f;
    /** Höhe des Zeitlineals. */
    public static final float RULER_HEIGHT = 20.0f;
    /** Höhe einer Spur. */
    public static final float ROW_HEIGHT = 22.0f;
    private static final float HALF = 6.0f;

    private enum Drag {
        NONE, BOX, KEYS, SCRUB
    }

    private final SceneTimeline timeline;
    private final SceneTimelineEvaluator evaluator;
    private final Set<SceneTimeline.Keyframe> selection = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<SceneTimeline.Keyframe, Double> origins = new IdentityHashMap<>();
    private final Map<String, Transform2D> previewState = new LinkedHashMap<>();
    private float pixelsPerSecond = 100.0f;
    private double playhead;
    private Drag drag = Drag.NONE;
    private float startX;
    private float startY;
    private float currentX;
    private float currentY;

    /**
     * Erzeugt das Dope-Sheet.
     *
     * @param timeline Zeitleiste
     */
    public DopeSheetView(SceneTimeline timeline) {
        this.timeline = Objects.requireNonNull(timeline, "timeline");
        this.evaluator = new SceneTimelineEvaluator(timeline);
        setBackgroundColorHex(ThemePalette.PANEL_SURFACE);
        setPlayhead(0.0);
    }

    /**
     * Setzt den Zeitmaßstab.
     *
     * @param value Pixel je Sekunde ({@code > 0})
     */
    public void setPixelsPerSecond(float value) {
        pixelsPerSecond = Math.max(1.0f, value);
    }

    /**
     * Liefert die Auswahl.
     *
     * @return ausgewählte Keyframes
     */
    public Set<SceneTimeline.Keyframe> selection() {
        return Collections.unmodifiableSet(selection);
    }

    /**
     * Liefert die Position des Abspielkopfs.
     *
     * @return Sekunden
     */
    public double playhead() {
        return playhead;
    }

    /**
     * Bewegt den Abspielkopf und wertet die Vorschau aus.
     *
     * @param time Sekunden
     */
    public void setPlayhead(double time) {
        playhead = Math.max(0.0, time);
        for (SceneTimeline.Track track : timeline.tracks()) {
            if (track.property() != null) {
                Transform2D state = previewState.computeIfAbsent(track.target(), k -> new Transform2D());
                evaluator.apply(track.target(), playhead, state);
            }
        }
    }

    /**
     * Liefert die Scrub-Vorschau am Abspielkopf.
     *
     * @return Zustand je Zielobjekt
     */
    public Map<String, Transform2D> preview() {
        return Collections.unmodifiableMap(previewState);
    }

    /**
     * Liefert die Mitte der Raute eines Keyframes.
     *
     * @param time Sekunden
     * @return X-Koordinate
     */
    public float keyX(double time) {
        return getBounds().x() + LABEL_WIDTH + (float) (time * pixelsPerSecond);
    }

    /**
     * Liefert die vertikale Mitte einer Spur.
     *
     * @param track Spurindex
     * @return Y-Koordinate
     */
    public float rowY(int track) {
        return getBounds().y() + RULER_HEIGHT + (track + 0.5f) * ROW_HEIGHT;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        startX = lx;
        startY = ly;
        currentX = lx;
        currentY = ly;
        if (ly < getBounds().y() + RULER_HEIGHT) {
            drag = Drag.SCRUB;
            setPlayhead(timeAt(lx));
            return true;
        }
        SceneTimeline.Keyframe hit = keyAt(lx, ly);
        if (hit == null) {
            drag = Drag.BOX;
            selection.clear();
            return true;
        }
        if (!selection.contains(hit)) {
            selection.clear();
            selection.add(hit);
        }
        drag = Drag.KEYS;
        origins.clear();
        selection.forEach(k -> origins.put(k, k.time()));
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        currentX = lx;
        currentY = ly;
        if (drag == Drag.SCRUB) {
            setPlayhead(timeAt(lx));
        } else if (drag == Drag.KEYS) {
            moveSelection((lx - startX) / pixelsPerSecond);
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (drag == Drag.NONE) {
            return false;
        }
        onMouseMoved(lx, ly, true);
        if (drag == Drag.BOX) {
            Rect2f box = box();
            int row = 0;
            for (SceneTimeline.Track track : timeline.tracks()) {
                for (SceneTimeline.Keyframe key : track.keys()) {
                    if (box.contains(keyX(key.time()), rowY(row))) {
                        selection.add(key);
                    }
                }
                row++;
            }
        }
        drag = Drag.NONE;
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        int row = 0;
        for (SceneTimeline.Track track : timeline.tracks()) {
            UiRenderSupport.drawRect(pipeline, b.x(), rowY(row) + ROW_HEIGHT * 0.5f - 1.0f, b.width(), 1.0f,
                    ThemePalette.BORDER, 1.0f);
            StudioWidgetPaint.text(pipeline, fontManager, textureManager,
                    track.target() + (track.property() == null ? "" : "." + track.property()),
                    b.x() + 4.0f, rowY(row) - 8.0f, 12.0f, ThemePalette.TEXT_MUTED, false);
            for (SceneTimeline.Keyframe key : track.keys()) {
                diamond(pipeline, keyX(key.time()), rowY(row),
                        selection.contains(key) ? ThemePalette.ACTIVE_SELECTED : ThemePalette.ACCENT_HOVER);
            }
            row++;
        }
        UiRenderSupport.drawRect(pipeline, keyX(playhead), b.y(), 1.0f, b.height(), ThemePalette.ERROR, 1.0f);
        if (drag == Drag.BOX) {
            Rect2f box = box();
            UiRenderSupport.drawRect(pipeline, box.x(), box.y(), box.width(), box.height(),
                    ThemePalette.ACCENT_IDLE, 0.25f);
        }
    }

    private static void diamond(RenderPipeline2D pipeline, float cx, float cy, String color) {
        for (float dy = -HALF; dy < HALF; dy += 2.0f) {
            float half = HALF - Math.abs(dy + 1.0f);
            UiRenderSupport.drawRect(pipeline, cx - half, cy + dy, half * 2.0f, 2.0f, color, 1.0f);
        }
    }

    private void moveSelection(double delta) {
        double earliest = origins.values().stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        double safe = Math.max(delta, -earliest);
        for (SceneTimeline.Track track : timeline.tracks()) {
            for (SceneTimeline.Keyframe key : track.keys()) {
                Double origin = origins.get(key);
                if (origin != null) {
                    track.setTime(key, origin + safe);
                }
            }
            track.sort();
        }
        setPlayhead(playhead);
    }

    private SceneTimeline.Keyframe keyAt(float lx, float ly) {
        int row = (int) Math.floor((ly - getBounds().y() - RULER_HEIGHT) / ROW_HEIGHT);
        if (row < 0 || row >= timeline.tracks().size()) {
            return null;
        }
        for (SceneTimeline.Keyframe key : timeline.tracks().get(row).keys()) {
            if (Math.abs(lx - keyX(key.time())) <= HALF && Math.abs(ly - rowY(row)) <= HALF) {
                return key;
            }
        }
        return null;
    }

    private double timeAt(float lx) {
        return (lx - getBounds().x() - LABEL_WIDTH) / pixelsPerSecond;
    }

    private Rect2f box() {
        return new Rect2f(Math.min(startX, currentX), Math.min(startY, currentY),
                Math.abs(currentX - startX), Math.abs(currentY - startY));
    }
}
