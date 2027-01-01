package de.swfdtf.ui;

import de.swfdtf.audio.LipSyncAnalyzer;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.function.Supplier;

/**
 * Vereinfachtes Gesicht neben der Wellenform ({@code #2158}), das die Mundform an der Abspielposition zeigt.
 */
public final class LipSyncPreviewPuppet extends UiNode {

    private final Supplier<LipSyncAnalyzer.BakedLipSync> track;
    private LipSyncAnalyzer.MouthShape shape = LipSyncAnalyzer.MouthShape.CLOSED;

    /**
     * Erzeugt die Puppe.
     *
     * @param track liefert die aktuelle Spur, z. B. {@link LipSyncTimelineEditor#timeline()}
     */
    public LipSyncPreviewPuppet(Supplier<LipSyncAnalyzer.BakedLipSync> track) {
        this.track = track;
        setPreferredSize(120.0f, 120.0f);
    }

    /**
     * Zeigt die Mundform eines Zeitpunkts.
     *
     * @param seconds Position in der Aufnahme
     */
    public void showAt(double seconds) {
        LipSyncAnalyzer.BakedLipSync baked = track.get();
        int frame = (int) Math.floor(seconds * baked.fps() + 1e-9);
        shape = frame >= 0 && frame < baked.frames().size() ? baked.frames().get(frame)
                : LipSyncAnalyzer.MouthShape.CLOSED;
    }

    /**
     * Angezeigte Mundform.
     *
     * @return Mundform
     */
    public LipSyncAnalyzer.MouthShape shape() {
        return shape;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float alpha = getAlpha();
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), "#f2c9a0", alpha);
        float eye = b.width() / 10;
        UiRenderSupport.drawRect(pipeline, b.x() + b.width() * 0.25f, b.y() + b.height() * 0.3f, eye, eye,
                "#0d1117", alpha);
        UiRenderSupport.drawRect(pipeline, b.x() + b.width() * 0.65f, b.y() + b.height() * 0.3f, eye, eye,
                "#0d1117", alpha);
        float mouth = b.height() * (0.03f + 0.11f * shape.ordinal());
        UiRenderSupport.drawRect(pipeline, b.x() + b.width() * 0.3f, b.y() + b.height() * 0.68f - mouth / 2,
                b.width() * 0.4f, mouth, "#7a1f1f", alpha);
    }
}
