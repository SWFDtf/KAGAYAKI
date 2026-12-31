package de.swfdtf.ui;

import de.swfdtf.audio.AudioOcclusionPipeline;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.Locale;

/**
 * Draufsicht, wie laut eine Schallquelle rundum ankommt ({@code #2133}): je röter eine Zelle, desto weniger dämpfen
 * die Wände. Lecks erscheinen als helle rote Durchbrüche im Schallschatten.
 */
public final class OcclusionHeatmapOverlay extends UiNode {

    private final float[][] gain;

    /**
     * Berechnet die Karte in der x/z-Ebene auf Höhe der Quelle.
     *
     * @param occlusion Geometrie
     * @param source    Schallquelle in der Mitte
     * @param extent    halbe Kantenlänge in Metern
     * @param cells     Zellen je Richtung
     */
    public OcclusionHeatmapOverlay(AudioOcclusionPipeline occlusion, Vector3fc source, float extent, int cells) {
        gain = new float[cells][cells];
        for (int z = 0; z < cells; z++) {
            for (int x = 0; x < cells; x++) {
                Vector3f listener = new Vector3f(source.x() - extent + (x + 0.5f) * 2 * extent / cells, source.y(),
                        source.z() - extent + (z + 0.5f) * 2 * extent / cells);
                gain[z][x] = (float) occlusion.evaluate(listener, source).gainAt1kHz();
            }
        }
        setPreferredSize(400.0f, 400.0f);
    }

    /**
     * Durchlass einer Zelle.
     *
     * @param x Spalte
     * @param z Zeile
     * @return {@code 0..1}
     */
    public float gainAt(int x, int z) {
        return gain[z][x];
    }

    /**
     * Farbe einer Zelle von dunkelblau (abgeschirmt) bis hellrot (frei).
     *
     * @param x Spalte
     * @param z Zeile
     * @return {@code #rrggbb}
     */
    public String colorAt(int x, int z) {
        float g = Math.clamp(gain[z][x], 0, 1);
        return String.format(Locale.ROOT, "#%02x20%02x", Math.round(255 * g), Math.round(90 * (1 - g)));
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float width = b.width() / gain.length;
        float height = b.height() / gain.length;
        for (int z = 0; z < gain.length; z++) {
            for (int x = 0; x < gain.length; x++) {
                UiRenderSupport.drawRect(pipeline, b.x() + x * width, b.y() + z * height, width, height,
                        colorAt(x, z), getAlpha() * 0.6f);
            }
        }
    }
}
