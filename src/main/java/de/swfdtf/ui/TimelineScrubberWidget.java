package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Keyframe-Timeline mit Scrubber ({@code #1916}) über {@link SceneTimeline}: Spuren, Keyframe-Rauten, Loop-Marker,
 * Abspielkopf mit Einrasten. Die Vorschau wird noch innerhalb des Maus-Ereignisses, also vor dem nächsten Frame,
 * aktualisiert.
 */
public final class TimelineScrubberWidget extends UiNode {

    private static final float HEADER = 20.0f;
    private static final float ROW = 22.0f;
    private static final float LABELS = 120.0f;
    private static final float SNAP_PIXELS = 6.0f;

    private final SceneTimeline timeline;
    private final SceneTimelineEvaluator evaluator;
    private final UiMeshBatch mesh = new UiMeshBatch();
    private final double duration;
    private double playhead;
    private double loopStart;
    private double loopEnd;
    private boolean playing;
    private boolean dragging;
    private boolean snapEnabled = true;
    private double[] snapTimes = new double[0];
    private BiConsumer<Double, Map<String, Transform2D>> preview = (t, m) -> {
    };

    /**
     * Erzeugt das Widget.
     *
     * @param timeline Timeline
     * @param duration Dauer in Sekunden ({@code > 0})
     */
    public TimelineScrubberWidget(SceneTimeline timeline, double duration) {
        if (!(duration > 0.0)) {
            throw new IllegalArgumentException("Dauer muss positiv sein: " + duration);
        }
        this.timeline = timeline;
        this.evaluator = new SceneTimelineEvaluator(timeline);
        this.duration = duration;
        this.loopEnd = duration;
        setPreferredSize(800.0f, 200.0f);
    }

    /**
     * Meldet jede Positionsänderung mit den ausgewerteten Transformationen je Ziel.
     *
     * @param listener Vorschau
     */
    public void setPreview(BiConsumer<Double, Map<String, Transform2D>> listener) {
        this.preview = listener;
    }

    /**
     * Setzt die Loop-Marker.
     *
     * @param start Anfang
     * @param end   Ende
     */
    public void setLoop(double start, double end) {
        loopStart = Math.clamp(start, 0.0, duration);
        loopEnd = Math.clamp(end, loopStart, duration);
    }

    /**
     * Schaltet das Einrasten.
     *
     * @param enabled an oder aus
     */
    public void setSnapEnabled(boolean enabled) {
        this.snapEnabled = enabled;
    }

    /**
     * Startet oder stoppt die Wiedergabe.
     *
     * @param value abspielen
     */
    public void setPlaying(boolean value) {
        this.playing = value;
    }

    /**
     * Abspielposition.
     *
     * @return Sekunden
     */
    public double playhead() {
        return playhead;
    }

    /**
     * Setzt die Position und aktualisiert die Vorschau.
     *
     * @param time Sekunden
     */
    public void seek(double time) {
        playhead = Math.clamp(time, 0.0, duration);
        Map<String, Transform2D> values = new LinkedHashMap<>();
        for (SceneTimeline.Track track : timeline.tracks()) {
            if (track.keys().isEmpty() || values.containsKey(track.target())) {
                continue;
            }
            Transform2D out = new Transform2D();
            evaluator.apply(track.target(), playhead, out);
            values.put(track.target(), out);
        }
        preview.accept(playhead, values);
    }

    /**
     * Bildschirm-X eines Zeitpunkts.
     *
     * @param time Sekunden
     * @return X
     */
    public float toX(double time) {
        Rect2f b = getBounds();
        return (float) (b.x() + LABELS + time / duration * (b.width() - LABELS));
    }

    private double toTime(float x) {
        Rect2f b = getBounds();
        return (x - b.x() - LABELS) / (b.width() - LABELS) * duration;
    }

    private void collectSnapTimes() {
        double[] all = new double[16];
        int n = 0;
        for (SceneTimeline.Track track : timeline.tracks()) {
            for (SceneTimeline.Keyframe key : track.keys()) {
                if (n == all.length) {
                    all = Arrays.copyOf(all, n * 2);
                }
                all[n++] = key.time();
            }
        }
        for (double marker : timeline.markers()) {
            if (n == all.length) {
                all = Arrays.copyOf(all, n * 2);
            }
            all[n++] = marker;
        }
        snapTimes = Arrays.copyOf(all, n);
        Arrays.sort(snapTimes);
    }

    private double snap(double time) {
        if (!snapEnabled || snapTimes.length == 0) {
            return time;
        }
        int i = Arrays.binarySearch(snapTimes, time);
        if (i >= 0) {
            return time;
        }
        int at = -i - 1;
        double best = time;
        double limit = SNAP_PIXELS / (getBounds().width() - LABELS) * duration;
        for (int k = Math.max(0, at - 1); k <= Math.min(snapTimes.length - 1, at); k++) {
            if (Math.abs(snapTimes[k] - time) <= limit) {
                best = snapTimes[k];
                limit = Math.abs(snapTimes[k] - time);
            }
        }
        return best;
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || lx < getBounds().x() + LABELS) {
            return false;
        }
        collectSnapTimes();
        dragging = true;
        playing = false;
        seek(snap(toTime(lx)));
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragging) {
            seek(snap(Math.clamp(toTime(lx), 0.0, duration)));
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean was = dragging;
        dragging = false;
        return was;
    }

    @Override
    public void update(double dt) {
        if (playing && !dragging) {
            double next = playhead + dt;
            if (loopEnd > loopStart && next >= loopEnd) {
                next = loopStart + (next - loopStart) % (loopEnd - loopStart);
            }
            seek(next);
        }
        super.update(dt);
    }

    /** Gibt GL-Ressourcen frei. */
    public void dispose() {
        mesh.dispose();
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float[] bg = ThemePalette.premultipliedRgba(ThemePalette.PANEL_SURFACE, 1.0f);
        float[] line = ThemePalette.premultipliedRgba(ThemePalette.BORDER, 1.0f);
        float[] diamond = ThemePalette.premultipliedRgba(ThemePalette.ACCENT_HOVER, 1.0f);
        float[] loop = ThemePalette.premultipliedRgba(ThemePalette.SUCCESS, 1.0f);
        float[] head = ThemePalette.premultipliedRgba(ThemePalette.ACTIVE_SELECTED, 1.0f);
        mesh.rect(b.x(), b.y(), b.width(), b.height(), bg);
        float y = b.y() + HEADER;
        for (SceneTimeline.Track track : timeline.tracks()) {
            mesh.rect(b.x(), y + ROW - 1.0f, b.width(), 1.0f, line);
            float cy = y + ROW / 2.0f;
            float last = -10.0f;
            for (SceneTimeline.Keyframe key : track.keys()) {
                float x = toX(key.time());
                if (x - last < 1.0f) {
                    continue;
                }
                last = x;
                mesh.triangle(x - 5.0f, cy, x, cy - 5.0f, x + 5.0f, cy, diamond);
                mesh.triangle(x - 5.0f, cy, x + 5.0f, cy, x, cy + 5.0f, diamond);
            }
            y += ROW;
        }
        for (double t : new double[] {loopStart, loopEnd}) {
            float x = toX(t);
            mesh.rect(x - 1.0f, b.y(), 2.0f, b.height(), loop);
            float dir = t == loopStart ? 8.0f : -8.0f;
            mesh.triangle(x, b.y(), x + dir, b.y(), x, b.y() + 8.0f, loop);
        }
        float hx = toX(playhead);
        mesh.rect(hx - 1.0f, b.y(), 2.0f, b.height(), head);
        mesh.circle(hx, b.y() + 8.0f, dragging ? 8.0f : 6.0f, 16, head);
        mesh.flush(pipeline);
        y = b.y() + HEADER;
        for (SceneTimeline.Track track : timeline.tracks()) {
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds,
                    track.target() + "." + track.property(), new Rect2f(b.x() + 6.0f, y + 3.0f, LABELS - 8.0f, 16.0f),
                    12.0f, ThemePalette.TEXT_MUTED, getAlpha());
            y += ROW;
        }
    }
}
