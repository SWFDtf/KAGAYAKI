package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.Objects;

/**
 * Asynchrones Textur-Streaming-Bildwidget ({@code #1848}) für Galerie-Karten, Thumbnails und CG-Karten.
 *
 * <p>Das Widget fordert sein Bild nur an, solange es gezeichnet wird. Bis die Textur bereitsteht, zeigt es einen
 * BlurHash-Platzhalter ({@link BlurHash}); danach blendet es das Bild mit weichem Alpha-Fade darüber
 * ({@link #setFadeSeconds(float)}). Dekodierung, Skalierung, Upload-Zeitbudget und LRU-VRAM-Budget übernimmt der
 * gemeinsame {@link AsyncImageStreamer}. Das Bild füllt die Inhaltsfläche im {@code cover}-Modus (Seitenverhältnis
 * bleibt erhalten, Überstand wird abgeschnitten).</p>
 */
public class AsyncImageWidget extends UiNode {

    /** Standarddauer des Einblendens in Sekunden. */
    public static final float DEFAULT_FADE_SECONDS = 0.25f;

    private final AsyncImageStreamer streamer;
    private String key;
    private AsyncImageStreamer.ImageSource source;
    private String blurHash;
    private float fadeSeconds = DEFAULT_FADE_SECONDS;
    private float fade;
    private AsyncImageStreamer.Entry shown;
    private boolean requested;

    /**
     * Erzeugt ein Widget ohne Bild.
     *
     * @param streamer gemeinsamer Streamer
     */
    public AsyncImageWidget(AsyncImageStreamer streamer) {
        this.streamer = Objects.requireNonNull(streamer, "streamer");
        setCornerRadius(6.0f);
    }

    /**
     * Setzt Bildquelle und Platzhalter; ein neuer Schlüssel startet den Einblendevorgang neu.
     *
     * @param imageKey  Cache-Schlüssel (z. B. Dateipfad)
     * @param imageData Quelle der kodierten Bytes
     * @param hash      BlurHash-Platzhalter (darf {@code null} sein)
     * @return {@code this}
     */
    public AsyncImageWidget setImage(String imageKey, AsyncImageStreamer.ImageSource imageData, String hash) {
        if (!Objects.equals(this.key, imageKey)) {
            this.fade = 0.0f;
            this.shown = null;
        }
        this.key = imageKey;
        this.source = imageData;
        this.blurHash = hash;
        return this;
    }

    /**
     * Setzt die Dauer des Einblendens.
     *
     * @param seconds Sekunden ({@code >= 0}; {@code 0} blendet sofort ein)
     * @return {@code this}
     */
    public AsyncImageWidget setFadeSeconds(float seconds) {
        this.fadeSeconds = Math.max(0.0f, seconds);
        return this;
    }

    /**
     * Liefert den aktuellen Einblendegrad des Bildes über dem Platzhalter.
     *
     * @return Wert in {@code [0, 1]}
     */
    public float getFadeProgress() {
        return fade;
    }

    /**
     * Liefert, ob die Bildtextur bereitsteht.
     *
     * @return {@code true} im Zustand {@link AsyncImageStreamer.State#READY}
     */
    public boolean isImageReady() {
        return shown != null && shown.state() == AsyncImageStreamer.State.READY && shown.image() != null;
    }

    /**
     * Liefert, ob das Widget im letzten Frame ein Bild angefordert hat.
     *
     * @return {@code true}, wenn angefordert
     */
    public boolean isRequested() {
        return requested;
    }

    /**
     * Fordert das Bild an und liefert den Eintrag; wird beim Zeichnen aufgerufen und ist für Layout-Tests offen.
     *
     * @return Eintrag oder {@code null} ohne Quelle
     */
    public AsyncImageStreamer.Entry touch() {
        if (key == null || source == null) {
            requested = false;
            return null;
        }
        requested = true;
        shown = streamer.acquire(key, source);
        return shown;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (requested && isImageReady() && fade < 1.0f) {
            fade = fadeSeconds <= 0.0f ? 1.0f : Math.min(1.0f, fade + (float) dt / fadeSeconds);
        }
        // Wer im nächsten Frame nicht gezeichnet wird, fordert nichts mehr an.
        requested = false;
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        AsyncImageStreamer.Entry entry = touch();
        Rect2f area = getContentBounds();
        if (!UiRenderSupport.isPipelineReady(pipeline) || area.width() <= 0.0f || area.height() <= 0.0f) {
            return;
        }
        boolean ready = isImageReady();
        AsyncImageStreamer.GpuImage placeholder = !ready || fade < 1.0f ? streamer.placeholder(blurHash) : null;
        if (placeholder != null) {
            pipeline.drawTexturedQuad(placeholder.textureId(), area.x(), area.y(), area.width(), area.height(),
                    null, getAlpha());
        } else if (!ready) {
            UiRenderSupport.drawRoundedRect(pipeline, area.x(), area.y(), area.width(), area.height(),
                    getCornerRadius(), ThemePalette.ELEVATED, 0.0f, null, getAlpha());
        }
        if (ready) {
            AsyncImageStreamer.GpuImage image = entry.image();
            if (image != null) {
                pipeline.drawTexturedQuad(image.textureId(), area.x(), area.y(), area.width(), area.height(),
                        coverUv(image.width(), image.height(), area), getAlpha() * fade);
            }
        }
    }

    /**
     * Berechnet das UV-Rechteck für den {@code cover}-Modus.
     *
     * @param imageWidth  Bildbreite
     * @param imageHeight Bildhöhe
     * @param area        Zielfläche
     * @return UV-Rechteck im Bereich {@code [0, 1]}
     */
    static Rect2f coverUv(int imageWidth, int imageHeight, Rect2f area) {
        float imageAspect = imageWidth / (float) imageHeight;
        float areaAspect = area.width() / area.height();
        if (imageAspect > areaAspect) {
            float w = areaAspect / imageAspect;
            return new Rect2f((1.0f - w) * 0.5f, 0.0f, w, 1.0f);
        }
        float h = imageAspect / areaAspect;
        return new Rect2f(0.0f, (1.0f - h) * 0.5f, 1.0f, h);
    }
}
