package de.swfdtf.ui;

import de.swfdtf.audio.MusicTransitionScheduler;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Zustandsbild der adaptiven Musik ({@code #2091}): Zustände mit ihren Stems, Taktzeiger und, nach dem Auslösen
 * eines Wechsels per Klick, der Countdown bis zur Umschaltung.
 */
public final class MusicStateCanvas extends UiNode {

    private static final float ROW = 32.0f;

    private final MusicTransitionScheduler scheduler;
    private final int sampleRate;
    private final Map<String, MusicTransitionScheduler.MusicSegment> states = new LinkedHashMap<>();
    private final Map<String, List<String>> stems = new LinkedHashMap<>();
    private MusicTransitionScheduler.Quantize quantize = MusicTransitionScheduler.Quantize.NEXT_BAR;
    private long now;

    /**
     * Erzeugt die Ansicht.
     *
     * @param scheduler  laufender Scheduler
     * @param sampleRate seine Abtastrate
     */
    public MusicStateCanvas(MusicTransitionScheduler scheduler, int sampleRate) {
        this.scheduler = scheduler;
        this.sampleRate = sampleRate;
        setPreferredSize(480.0f, 240.0f);
    }

    /**
     * Nimmt einen Zustand auf.
     *
     * @param segment    Segment, dessen {@code id} der Zustandsname ist
     * @param stemNames  Spuren des Zustands
     */
    public void addState(MusicTransitionScheduler.MusicSegment segment, List<String> stemNames) {
        states.put(segment.id(), segment);
        stems.put(segment.id(), List.copyOf(stemNames));
    }

    /**
     * Raster für Wechsel.
     *
     * @param value Modus
     */
    public void setQuantize(MusicTransitionScheduler.Quantize value) {
        quantize = value;
    }

    /**
     * Schreibt die Zeit fort und vollzieht fällige Wechsel.
     *
     * @param frame aktuelle Wiedergabeposition in Frames
     */
    public void advance(long frame) {
        if (frame > now) {
            scheduler.advance(now, frame);
        }
        now = frame;
    }

    /**
     * Löst einen Wechsel aus.
     *
     * @param state Zielzustand
     */
    public void trigger(String state) {
        MusicTransitionScheduler.MusicSegment next = states.get(state);
        if (next != null && !state.equals(scheduler.current().id())) {
            scheduler.schedule(next, quantize, now, 0);
        }
    }

    /**
     * Zeit bis zur Umschaltung.
     *
     * @return Sekunden, oder {@code -1} ohne geplanten Wechsel
     */
    public double countdownSeconds() {
        return scheduler.pending().map(p -> Math.max(0, (p.switchFrame() - now) / (double) sampleRate))
                .orElse(-1.0);
    }

    /**
     * Aktiver Zustand.
     *
     * @return Name
     */
    public String activeState() {
        return scheduler.current().id();
    }

    /**
     * Spuren des aktiven Zustands.
     *
     * @return Namen
     */
    public List<String> activeStems() {
        return stems.getOrDefault(activeState(), List.of());
    }

    /**
     * Takt und Schlag des Zeigers, ab 1 gezählt.
     *
     * @return {@code Takt.Schlag}
     */
    public String cursor() {
        var tempo = scheduler.current().tempoMap();
        long position = Math.max(0, now - scheduler.gridOriginFrame());
        long bar = 0;
        while (tempo.barFrame(bar + 1, sampleRate) <= position) {
            bar++;
        }
        long beat = 0;
        while (tempo.beatFrame(beat, sampleRate) < tempo.barFrame(bar, sampleRate)) {
            beat++;
        }
        int inBar = 1;
        while (tempo.beatFrame(beat + inBar, sampleRate) <= position) {
            inBar++;
        }
        return (bar + 1) + "." + inBar;
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        int row = (int) ((ly - getBounds().y()) / ROW);
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || row < 0 || row >= states.size()) {
            return false;
        }
        trigger(List.copyOf(states.keySet()).get(row));
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float alpha = getAlpha();
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), "#0d1117", alpha);
        int row = 0;
        for (String state : states.keySet()) {
            boolean active = state.equals(activeState());
            boolean next = scheduler.pending().map(p -> p.toId().equals(state)).orElse(false);
            String text = state + "  " + String.join(", ", stems.get(state))
                    + (next ? String.format(Locale.GERMANY, "  in %.2f s", countdownSeconds()) : "");
            UiRenderSupport.drawRect(pipeline, b.x() + 4, b.y() + row * ROW + 2, b.width() - 8, ROW - 4,
                    active ? "#1f6feb" : next ? "#9e6a03" : "#21262d", alpha);
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, text,
                    new Rect2f(b.x() + 10, b.y() + row * ROW + 6, b.width() - 20, ROW - 10), 14.0f, "#e6edf3",
                    alpha);
            row++;
        }
        HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, cursor(),
                new Rect2f(b.x() + 10, b.y() + b.height() - 22, b.width() - 20, 18), 14.0f, "#8b949e", alpha);
    }
}
