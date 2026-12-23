package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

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
    private static final float TOGGLE_WIDTH = 14.0f;

    private enum Drag {
        NONE, BOX, KEYS, STRETCH, SCRUB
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
    private double beatSeconds;
    private int beatsPerBar = 4;
    private TimelineWaveform waveform;
    private TimelineCues cues;
    private Consumer<TimelineCues.Cue> cueSink;
    private boolean playing;
    private double firedUpTo;
    private SceneTimeline.Keyframe grabbed;
    private boolean ripple;
    private double snapSeconds = 0.05;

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
     * Blendet ein Takt-Raster ein, auf dessen Viertelnoten verschobene Keyframes einrasten ({@code #1267}).
     *
     * @param bpm     Schläge je Minute; {@code 0} schaltet das Raster ab
     * @param perBar  Schläge je Takt
     */
    public void setBeatGrid(double bpm, int perBar) {
        beatSeconds = bpm > 0.0 ? 60.0 / bpm : 0.0;
        beatsPerBar = Math.max(1, perBar);
    }

    /**
     * Setzt die Wellenform der aktiven Musikspur als Hintergrund ({@code #1267}).
     *
     * @param value Wellenform oder {@code null}
     */
    public void setWaveform(TimelineWaveform value) {
        waveform = value;
    }

    /**
     * Verbindet Marker mit dem Empfänger ihrer Ereignisse ({@code #1271}).
     *
     * @param markers Marker
     * @param sink    Empfänger, z. B. {@code bus::publish}
     */
    public void setCues(TimelineCues markers, Consumer<TimelineCues.Cue> sink) {
        cues = Objects.requireNonNull(markers, "markers");
        cueSink = Objects.requireNonNull(sink, "sink");
    }

    /** Startet die Wiedergabe am Abspielkopf. */
    public void play() {
        playing = true;
        firedUpTo = playhead == 0.0 ? -1.0 : playhead;
    }

    /** Hält die Wiedergabe an. */
    public void pause() {
        playing = false;
    }

    /**
     * Rückt die Wiedergabe weiter und feuert die durchlaufenen Marker.
     *
     * @param seconds vergangene Zeit
     */
    public void tick(double seconds) {
        if (!playing || seconds <= 0.0) {
            return;
        }
        double to = playhead + seconds;
        setPlayhead(to);
        if (cues != null) {
            cues.fire(firedUpTo, to, cueSink);
        }
        firedUpTo = to;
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
        previewState.clear();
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
     * Schaltet den Ripple-Modus: Folge-Keys rücken beim Verschieben und Strecken nach ({@code #1268}).
     *
     * @param value neuer Zustand
     */
    public void setRippleMode(boolean value) {
        ripple = value;
    }

    /**
     * Setzt den Fangbereich für Nachbar-Keys und Marker.
     *
     * @param seconds Sekunden; {@code 0} schaltet das Einrasten aus
     */
    public void setSnapSeconds(double seconds) {
        snapSeconds = Math.max(0.0, seconds);
    }

    /**
     * Liefert das Rechteck eines Spur-Schalters ({@code #1269}).
     *
     * @param track  Spurindex
     * @param toggle {@code 0} Mute, {@code 1} Solo, {@code 2} Lock
     * @return Rechteck
     */
    public Rect2f toggleBounds(int track, int toggle) {
        float x = getBounds().x() + LABEL_WIDTH - HALF - 2.0f - (3 - toggle) * (TOGGLE_WIDTH + 2.0f);
        return new Rect2f(x, rowY(track) - 7.0f, TOGGLE_WIDTH, 14.0f);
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
        for (int i = 0; i < timeline.tracks().size(); i++) {
            SceneTimeline.Track track = timeline.tracks().get(i);
            if (toggleBounds(i, 0).contains(lx, ly)) {
                track.setMuted(!track.isMuted());
            } else if (toggleBounds(i, 1).contains(lx, ly)) {
                track.setSolo(!track.isSolo());
            } else if (toggleBounds(i, 2).contains(lx, ly)) {
                track.setLocked(!track.isLocked());
            } else {
                continue;
            }
            setPlayhead(playhead);
            return true;
        }
        if (ly < getBounds().y() + RULER_HEIGHT) {
            drag = Drag.SCRUB;
            setPlayhead(timeAt(lx));
            return true;
        }
        SceneTimeline.Keyframe hit = keyAt(lx, ly);
        if (hit == null) {
            drag = Drag.BOX;
            if ((activeModifiers() & GLFW.GLFW_MOD_SHIFT) == 0) {
                selection.clear();
            }
            return true;
        }
        if (!selection.contains(hit)) {
            selection.clear();
            selection.add(hit);
        }
        drag = (activeModifiers() & GLFW.GLFW_MOD_ALT) != 0 ? Drag.STRETCH : Drag.KEYS;
        grabbed = hit;
        origins.clear();
        timeline.tracks().forEach(t -> t.keys().forEach(k -> origins.put(k, k.time())));
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        currentX = lx;
        currentY = ly;
        if (drag == Drag.SCRUB) {
            setPlayhead(timeAt(lx));
        } else if (drag == Drag.KEYS || drag == Drag.STRETCH) {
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
        renderBackdrop(pipeline, b);
        int row = 0;
        for (SceneTimeline.Track track : timeline.tracks()) {
            UiRenderSupport.drawRect(pipeline, b.x(), rowY(row) + ROW_HEIGHT * 0.5f - 1.0f, b.width(), 1.0f,
                    ThemePalette.BORDER, 1.0f);
            StudioWidgetPaint.text(pipeline, fontManager, textureManager,
                    track.target() + (track.property() == null ? "" : "." + track.property()),
                    b.x() + 4.0f, rowY(row) - 8.0f, 12.0f, ThemePalette.TEXT_MUTED, false);
            boolean[] state = {track.isMuted(), track.isSolo(), track.isLocked()};
            for (int t = 0; t < state.length; t++) {
                Rect2f r = toggleBounds(row, t);
                UiRenderSupport.drawRect(pipeline, r.x(), r.y(), r.width(), r.height(),
                        state[t] ? ThemePalette.ACTIVE_SELECTED : ThemePalette.ELEVATED, 1.0f);
                StudioWidgetPaint.text(pipeline, fontManager, textureManager, "MSL".substring(t, t + 1),
                        r.x() + 3.0f, r.y() - 1.0f, 11.0f, ThemePalette.TEXT_PRIMARY, false);
            }
            for (SceneTimeline.Keyframe key : track.keys()) {
                diamond(pipeline, keyX(key.time()), rowY(row),
                        selection.contains(key) ? ThemePalette.ACTIVE_SELECTED : ThemePalette.ACCENT_HOVER);
            }
            row++;
        }
        if (cues != null) {
            for (TimelineCues.Cue cue : cues.cues()) {
                UiRenderSupport.drawRect(pipeline, keyX(cue.time()), b.y(), 2.0f, RULER_HEIGHT,
                        ThemePalette.ACCENT_IDLE, 1.0f);
                StudioWidgetPaint.text(pipeline, fontManager, textureManager, cue.name(), keyX(cue.time()) + 4.0f,
                        b.y() + 2.0f, 11.0f, ThemePalette.TEXT_MUTED, false);
            }
        }
        UiRenderSupport.drawRect(pipeline, keyX(playhead), b.y(), 1.0f, b.height(), ThemePalette.ERROR, 1.0f);
        if (drag == Drag.BOX) {
            Rect2f box = box();
            UiRenderSupport.drawRect(pipeline, box.x(), box.y(), box.width(), box.height(),
                    ThemePalette.ACCENT_IDLE, 0.25f);
        }
    }

    private void renderBackdrop(RenderPipeline2D pipeline, Rect2f b) {
        float left = b.x() + LABEL_WIDTH;
        float right = b.x() + b.width();
        if (waveform != null) {
            float laneHeight = (b.height() - RULER_HEIGHT) / waveform.channels();
            for (int c = 0; c < waveform.channels(); c++) {
                float mid = b.y() + RULER_HEIGHT + (c + 0.5f) * laneHeight;
                for (float x = left; x < right; x += 1.0f) {
                    int bucket = (int) ((x - left) / pixelsPerSecond * TimelineWaveform.BUCKETS_PER_SECOND);
                    if (bucket >= waveform.buckets()) {
                        break;
                    }
                    float top = mid - waveform.max(c, bucket) * laneHeight * 0.5f;
                    float height = (waveform.max(c, bucket) - waveform.min(c, bucket)) * laneHeight * 0.5f;
                    UiRenderSupport.drawRect(pipeline, x, top, 1.0f, height, ThemePalette.ACCENT_IDLE, 0.25f);
                }
            }
        }
        if (beatSeconds > 0.0) {
            for (int beat = 0; keyX(beat * beatSeconds) < right; beat++) {
                UiRenderSupport.drawRect(pipeline, keyX(beat * beatSeconds), b.y(), 1.0f, b.height(),
                        ThemePalette.BORDER, beat % beatsPerBar == 0 ? 1.0f : 0.5f);
            }
        }
    }

    private static void diamond(RenderPipeline2D pipeline, float cx, float cy, String color) {
        for (float dy = -HALF; dy < HALF; dy += 2.0f) {
            float half = HALF - Math.abs(dy + 1.0f);
            UiRenderSupport.drawRect(pipeline, cx - half, cy + dy, half * 2.0f, 2.0f, color, 1.0f);
        }
    }

    private void moveSelection(double delta) {
        double origin = origins.get(grabbed);
        double target = delta == 0.0 ? origin : snapTarget(origin + delta);
        if (drag == Drag.STRETCH) {
            double first = selection.stream().mapToDouble(origins::get).min().orElse(origin);
            double pivot = origin > first ? first : selection.stream().mapToDouble(origins::get).max().orElse(origin);
            if (origin != pivot) {
                KeyframeEditing.stretch(timeline, origins, selection, pivot, (target - pivot) / (origin - pivot),
                        ripple);
            }
        } else {
            KeyframeEditing.move(timeline, origins, selection, target - origin, ripple);
        }
        // Ripple und Strecken bleiben starr bzw. proportional: dort rastet nur der gezogene Key ein.
        if (delta != 0.0 && drag == Drag.KEYS && !ripple) {
            snapToBeat();
        }
        setPlayhead(playhead);
    }

    /** Das Takt-Raster hat Vorrang vor dem Einrasten an Nachbar-Keys ({@code #1267}). */
    private double snapTarget(double time) {
        return beatSeconds > 0.0 ? Math.round(time / beatSeconds) * beatSeconds
                : KeyframeEditing.snap(time, snapCandidates(), snapSeconds);
    }

    /** Rastet beim gemeinsamen Verschieben jeden ausgewählten Key auf das Raster ({@code #1267}). */
    private void snapToBeat() {
        if (beatSeconds <= 0.0) {
            return;
        }
        for (SceneTimeline.Track track : timeline.tracks()) {
            for (SceneTimeline.Keyframe key : List.copyOf(track.keys())) {
                if (selection.contains(key)) {
                    track.setTime(key, Math.round(key.time() / beatSeconds) * beatSeconds);
                }
            }
            track.sort();
        }
    }

    /** Fangpunkte aus den Ausgangszeiten, damit nachgeschobene Keys nicht an sich selbst einrasten. */
    private List<Double> snapCandidates() {
        List<Double> times = new ArrayList<>(timeline.markers());
        origins.forEach((key, time) -> {
            if (!selection.contains(key)) {
                times.add(time);
            }
        });
        return times;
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
