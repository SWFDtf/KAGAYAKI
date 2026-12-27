package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.Framebuffer;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.UiLayerPass;
import de.swfdtf.math.Rect2f;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Container, der auf seinen Teilbaum einen Post-Effekt legt ({@code #1922}). Bei reduzierten Effekten werden die
 * Kinder direkt gezeichnet; das Layout ist in beiden Fällen dasselbe.
 */
public class UiShaderEffectNode extends UiNode implements AutoCloseable {

    private final UiLayerPass.Effect effect;
    private final BooleanSupplier reducedEffects;
    private UiLayerPass layer;

    /**
     * Erzeugt den Effekt-Container.
     *
     * @param effect         Effekt
     * @param reducedEffects live gelesen, z. B. {@code preferences::isReduceMotion}
     */
    public UiShaderEffectNode(UiLayerPass.Effect effect, BooleanSupplier reducedEffects) {
        this.effect = Objects.requireNonNull(effect, "effect");
        this.reducedEffects = Objects.requireNonNull(reducedEffects, "reducedEffects");
    }

    /**
     * Fügt ein Kind hinzu.
     *
     * @param child Kind
     * @return {@code this}
     */
    public UiShaderEffectNode add(UiNode child) {
        addChild(child);
        return this;
    }

    /**
     * Textur für {@link UiLayerPass.Effect#MASK}.
     *
     * @return Textur-ID oder {@code 0}
     */
    protected int maskTexture() {
        return 0;
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        Rect2f b = getBounds();
        if (!isVisible() || reducedEffects.getAsBoolean() || pipeline == null || !pipeline.isInitialized()
                || b.width() <= 0.0f || b.height() <= 0.0f) {
            super.render(pipeline, fontManager, textureManager, elapsedSeconds);
            return;
        }
        Framebuffer target = pipeline.getOffscreenFramebuffer();
        if (layer == null || !layer.fits(target.getWidth(), target.getHeight())) {
            close();
            layer = new UiLayerPass(target.getWidth(), target.getHeight());
        }
        float density = target.getWidth() / (float) pipeline.getLogicalWidth();
        int previous = layer.begin();
        super.render(pipeline, fontManager, textureManager, elapsedSeconds);
        layer.end(previous, b.x() * density, b.y() * density, b.width() * density, b.height() * density, effect,
                maskTexture(), elapsedSeconds);
    }

    @Override
    public void close() {
        if (layer != null) {
            layer.close();
            layer = null;
        }
    }
}
