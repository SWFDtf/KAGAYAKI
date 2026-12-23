package de.swfdtf.ui;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Rect2f;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.LongSupplier;

/**
 * Vorschau-Popover über Bezeichnern und Pfaden mit Miniatur, Wellenform, Charakterkarte oder Label-Auszug
 * ({@code #1258}). Laden geschieht vollständig auf Hintergrund-Threads; Miniaturen liegen im Cache des
 * {@link AsyncImageStreamer}, dessen {@code beginFrame()} der Render-Thread wie gewohnt aufruft.
 */
public final class HoverPreviewPopover extends UiNode {

    /** Verweildauer bis zur Anzeige in Nanosekunden. */
    public static final long DWELL_NANOS = 300_000_000L;
    private static final float WIDTH = 240.0f;
    private static final float THUMB_HEIGHT = 135.0f;
    private static final float WAVE_HEIGHT = 40.0f;
    private static final float ROW = 18.0f;
    private static final int PEAKS = 64;

    /**
     * Audiovorschau.
     *
     * @param seconds Länge
     * @param peaks   Spitzenwerte in {@code [0, 1]}
     */
    public record Waveform(double seconds, float[] peaks) {
    }

    private final AsyncImageStreamer images;
    private final HoverPreviewResolver resolver;
    private final Executor executor;
    private final LongSupplier clock;
    private HoverPreviewResolver.Target target;
    private long since;
    private AsyncImageStreamer.Entry thumbnail;
    private CompletableFuture<Waveform> waveform;
    private float anchorX;
    private float anchorY;

    /**
     * Erzeugt das Popover.
     *
     * @param images   Bild-Streamer (bestimmt die Miniaturgröße über seine Maximalkante)
     * @param resolver Zielauflösung
     * @param executor Hintergrund-Ausführung für Audio
     * @param clock    Uhr in Nanosekunden
     */
    public HoverPreviewPopover(AsyncImageStreamer images, HoverPreviewResolver resolver, Executor executor,
            LongSupplier clock) {
        this.images = Objects.requireNonNull(images, "images");
        this.resolver = Objects.requireNonNull(resolver, "resolver");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Meldet die Mausposition; ein neues Ziel stößt sofort das Laden im Hintergrund an.
     *
     * @param text   Quelltext
     * @param offset Zeichenindex unter der Maus
     * @param x      logische X-Koordinate
     * @param y      logische Y-Koordinate
     */
    public void pointAt(String text, int offset, float x, float y) {
        Optional<HoverPreviewResolver.Target> found = resolver.resolve(text, offset);
        if (found.isPresent() && found.get().equals(target)) {
            request();
            return;
        }
        target = found.orElse(null);
        thumbnail = null;
        waveform = null;
        since = clock.getAsLong();
        anchorX = x;
        anchorY = y;
        if (target == null) {
            return;
        }
        request();
        if (target.kind() == HoverPreviewResolver.Kind.AUDIO) {
            HoverPreviewResolver.Target audio = target;
            waveform = CompletableFuture.supplyAsync(() -> decode(audio), executor);
        }
    }

    private void request() {
        if (target != null && target.kind() == HoverPreviewResolver.Kind.IMAGE) {
            HoverPreviewResolver.Target image = target;
            thumbnail = images.acquire("hover:" + image.file(), () -> Files.readAllBytes(image.file()));
        }
    }

    private static Waveform decode(HoverPreviewResolver.Target audio) {
        try {
            AudioDecoder.DecodedAudio data = AudioDecoder.decode(audio.file());
            float[] samples = data.monoOrInterleavedFloat();
            float[] peaks = new float[PEAKS];
            for (int i = 0; i < samples.length; i++) {
                int bucket = (int) ((long) i * PEAKS / samples.length);
                peaks[bucket] = Math.max(peaks[bucket], Math.min(1.0f, Math.abs(samples[i])));
            }
            return new Waveform(data.durationSeconds(), peaks);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Liefert das angezeigte Ziel.
     *
     * @return Ziel, sobald die Verweildauer erreicht ist
     */
    public Optional<HoverPreviewResolver.Target> shown() {
        return target != null && clock.getAsLong() - since >= DWELL_NANOS ? Optional.of(target) : Optional.empty();
    }

    /**
     * Liefert die Miniatur.
     *
     * @return Eintrag oder leer
     */
    public Optional<AsyncImageStreamer.Entry> thumbnail() {
        return Optional.ofNullable(thumbnail);
    }

    /**
     * Liefert die Wellenform.
     *
     * @return laufende oder fertige Dekodierung, oder leer
     */
    public Optional<CompletableFuture<Waveform>> waveform() {
        return Optional.ofNullable(waveform);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (shown().isEmpty() || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        request();
        Rect2f box = box();
        setBounds(box);
        UiRenderSupport.drawRect(pipeline, box.x(), box.y(), box.width(), box.height(), ThemePalette.ELEVATED, 1.0f);
        float y = box.y() + 4.0f;
        if (target.kind() == HoverPreviewResolver.Kind.IMAGE) {
            AsyncImageStreamer.GpuImage image = thumbnail != null ? thumbnail.image() : null;
            if (image != null) {
                float scale = Math.min((WIDTH - 8.0f) / image.width(), THUMB_HEIGHT / image.height());
                pipeline.drawTexturedQuad(image.textureId(), box.x() + 4.0f, y, image.width() * scale,
                        image.height() * scale, new Rect2f(0, 0, 1, 1), new float[] {1, 1, 1, 1},
                        ColorMatrix4f.identity());
            }
            y += THUMB_HEIGHT;
        }
        if (waveform != null && waveform.isDone() && !waveform.isCompletedExceptionally()) {
            Waveform wave = waveform.join();
            for (int i = 0; i < PEAKS; i++) {
                float h = Math.max(1.0f, wave.peaks()[i] * WAVE_HEIGHT);
                UiRenderSupport.drawRect(pipeline, box.x() + 4.0f + i * 3.5f, y + (WAVE_HEIGHT - h) / 2.0f, 2.5f, h,
                        ThemePalette.ACCENT_HOVER, 1.0f);
            }
            CodeTextPainter.draw(pipeline, fontManager, textureManager,
                    String.format(Locale.ROOT, "%.1f s", wave.seconds()), box.x() + 4.0f, y + WAVE_HEIGHT, 13.0f,
                    ThemePalette.TEXT_MUTED, 1.0f);
            y += WAVE_HEIGHT + ROW;
        }
        for (String line : target.lines()) {
            CodeTextPainter.draw(pipeline, fontManager, textureManager, line, box.x() + 4.0f, y, 13.0f,
                    ThemePalette.TEXT_PRIMARY, 1.0f);
            y += ROW;
        }
    }

    /** Box unterhalb des Zeigers. */
    private Rect2f box() {
        List<String> lines = target.lines();
        float height = 8.0f + lines.size() * ROW
                + (target.kind() == HoverPreviewResolver.Kind.IMAGE ? THUMB_HEIGHT : 0.0f)
                + (target.kind() == HoverPreviewResolver.Kind.AUDIO ? WAVE_HEIGHT + ROW : 0.0f);
        return new Rect2f(anchorX + 8.0f, anchorY + ROW, WIDTH, height);
    }

    @Override
    public boolean dispatchMouseDown(float lx, float ly, int button) {
        return false;
    }
}
