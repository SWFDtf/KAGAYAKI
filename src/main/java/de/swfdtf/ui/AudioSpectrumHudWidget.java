package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.function.Supplier;

/**
 * Reaktive Balken oder Stimmwellenform aus den FFT-Bändern des Audio-Mixers ({@code #1928}), z. B.
 * {@code () -> audio.getMusicSpectrumBands(32)}. Anstieg weich, Abfall linear: auch der höchste Balken ist nach
 * höchstens 0,28 s bei exakt {@code 0.0}.
 */
public final class AudioSpectrumHudWidget extends UiNode {

    /** Darstellung. */
    public enum Style {
        /** Balken vom unteren Rand. */
        BARS,
        /** Symmetrisch um die Mittellinie (Sprachausgabe). */
        WAVEFORM
    }

    private static final float FALL_PER_SECOND = 1.0f / 0.28f;
    private static final double RISE_SECONDS = 0.04;

    private final Supplier<float[]> source;
    private final float[] shown;
    private final UiMeshBatch mesh = new UiMeshBatch();
    private final float[] color = ThemePalette.premultipliedRgba(ThemePalette.ACCENT_HOVER, 1.0f);
    private Style style = Style.BARS;

    /**
     * Erzeugt die Anzeige.
     *
     * @param bands  Balkenzahl
     * @param source liefert Bandpegel in {@code [0, 1]}
     */
    public AudioSpectrumHudWidget(int bands, Supplier<float[]> source) {
        this.shown = new float[bands];
        this.source = source;
        setPreferredSize(320.0f, 80.0f);
    }

    /**
     * Setzt die Darstellung.
     *
     * @param value Stil
     */
    public void setStyle(Style value) {
        this.style = value;
    }

    /**
     * Aktuell angezeigte Pegel.
     *
     * @return Kopie
     */
    public float[] levels() {
        return shown.clone();
    }

    @Override
    public void update(double dt) {
        float[] target = source.get();
        float rise = (float) (1.0 - Math.exp(-dt / RISE_SECONDS));
        for (int i = 0; i < shown.length; i++) {
            float t = target != null && i < target.length ? Math.clamp(target[i], 0.0f, 1.0f) : 0.0f;
            shown[i] = t >= shown[i] ? shown[i] + (t - shown[i]) * rise
                    : Math.max(t, shown[i] - FALL_PER_SECOND * (float) dt);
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
        float step = b.width() / shown.length;
        for (int i = 0; i < shown.length; i++) {
            float h = shown[i] * b.height();
            if (h <= 0.0f) {
                continue;
            }
            float y = style == Style.BARS ? b.y() + b.height() - h : b.y() + (b.height() - h) / 2.0f;
            mesh.rect(b.x() + i * step + 1.0f, y, Math.max(1.0f, step - 2.0f), h, color);
        }
        mesh.flush(pipeline);
    }
}
