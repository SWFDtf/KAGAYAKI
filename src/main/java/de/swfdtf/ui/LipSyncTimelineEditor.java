package de.swfdtf.ui;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.audio.ForcedAligner;
import de.swfdtf.audio.LipSyncAnalyzer;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;

/**
 * Lip-Sync-Zeitleiste ({@code #2093}): Wellenform, Phoneme und Mundform-Spur auf einer gemeinsamen Zeitachse. Durch
 * Ziehen in der unteren Spur werden Mundformen von Hand gesetzt (oben offen, Mitte halb, unten zu).
 */
public final class LipSyncTimelineEditor extends UiNode {

    private final float[] wave;
    private final int sampleRate;
    private final int fps;
    private final List<LipSyncAnalyzer.MouthShape> frames;
    private final List<ForcedAligner.PhonemeSpan> phonemes;
    private boolean dragging;
    private boolean scrubbing;
    private DoubleConsumer onScrub = seconds -> { };

    /**
     * Erzeugt die Zeitleiste.
     *
     * @param audio    Sprachaufnahme
     * @param baked    automatische oder geladene Mundformen
     * @param phonemes erkannte Phoneme, darf leer sein
     */
    public LipSyncTimelineEditor(AudioDecoder.DecodedAudio audio, LipSyncAnalyzer.BakedLipSync baked,
                                 List<ForcedAligner.PhonemeSpan> phonemes) {
        this.wave = audio.toMonoFloat();
        this.sampleRate = audio.sampleRate();
        this.fps = baked.fps();
        this.frames = new ArrayList<>(baked.frames());
        this.phonemes = List.copyOf(phonemes);
        setPreferredSize(640.0f, 180.0f);
    }

    /**
     * Aktueller Stand einschließlich Handkorrekturen.
     *
     * @return Mundform-Spur
     */
    public LipSyncAnalyzer.BakedLipSync timeline() {
        return new LipSyncAnalyzer.BakedLipSync(fps, frames);
    }

    /**
     * Speichert die Spur als {@code .lipsync.json}; diese Datei hat beim Laden Vorrang vor der Analyse.
     *
     * @param file Zieldatei
     * @throws IOException wenn nicht geschrieben werden kann
     */
    public void save(Path file) throws IOException {
        Files.writeString(file, LipSyncAnalyzer.toJson(timeline()), StandardCharsets.UTF_8);
    }

    /**
     * Meldet die Position, wenn über Wellenform oder Phoneme gezogen wird.
     *
     * @param listener Empfänger in Sekunden
     */
    public void setOnScrub(DoubleConsumer listener) {
        onScrub = listener;
    }

    private double duration() {
        return (double) wave.length / sampleRate;
    }

    /**
     * Horizontale Position eines Zeitpunkts, für alle Spuren gleich.
     *
     * @param seconds Zeit
     * @return x in Widget-Koordinaten
     */
    public float xOf(double seconds) {
        Rect2f b = getBounds();
        return (float) (b.x() + b.width() * seconds / duration());
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        Rect2f b = getBounds();
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        if (ly < b.y() + b.height() * 2 / 3) {
            scrubbing = true;
            scrub(lx);
            return true;
        }
        dragging = true;
        paint(lx, ly);
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragging) {
            paint(lx, ly);
        }
        if (scrubbing) {
            scrub(lx);
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean was = dragging || scrubbing;
        dragging = false;
        scrubbing = false;
        return was;
    }

    private void scrub(float lx) {
        Rect2f b = getBounds();
        onScrub.accept(Math.clamp((lx - b.x()) / b.width() * duration(), 0, duration()));
    }

    private void paint(float lx, float ly) {
        Rect2f b = getBounds();
        int frame = (int) Math.floor((lx - b.x()) / b.width() * duration() * fps);
        if (frame < 0 || frame >= frames.size()) {
            return;
        }
        float lane = (ly - b.y() - b.height() * 2 / 3) / (b.height() / 3);
        frames.set(frame, lane < 1.0f / 3 ? LipSyncAnalyzer.MouthShape.OPEN
                : lane < 2.0f / 3 ? LipSyncAnalyzer.MouthShape.HALF_OPEN : LipSyncAnalyzer.MouthShape.CLOSED);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float alpha = getAlpha();
        float third = b.height() / 3;
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), "#0d1117", alpha);
        int columns = Math.max(1, (int) b.width());
        for (int c = 0; c < columns; c++) {
            float max = 0;
            int end = (int) Math.min(wave.length, (c + 1L) * wave.length / columns);
            for (int i = (int) ((long) c * wave.length / columns); i < end; i++) {
                max = Math.max(max, Math.abs(wave[i]));
            }
            UiRenderSupport.drawRect(pipeline, b.x() + c, b.y() + third / 2 * (1 - max), 1, third * max,
                    "#58a6ff", alpha);
        }
        for (ForcedAligner.PhonemeSpan span : phonemes) {
            float x = xOf(span.startSec());
            UiRenderSupport.drawRect(pipeline, x, b.y() + third, 1, third, "#8b949e", alpha);
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds,
                    span.phoneme().name().toLowerCase(Locale.ROOT),
                    new Rect2f(x + 2, b.y() + third, Math.max(8, xOf(span.endSec()) - x), third), 12.0f,
                    "#e6edf3", alpha);
        }
        for (int i = 0; i < frames.size(); i++) {
            float height = third * frames.get(i).ordinal() / 2.0f;
            float x = xOf((double) i / fps);
            UiRenderSupport.drawRect(pipeline, x, b.y() + b.height() - height, xOf((i + 1.0) / fps) - x, height,
                    "#3fb950", alpha);
        }
    }
}
