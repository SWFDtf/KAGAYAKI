package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.List;
import java.util.Objects;

/** Split-Screen-Spalte, die die Vorlesetexte des {@link FocusSpeechNarrator} mitlaufen lässt ({@code #1366}). */
public class SpeechPreviewPanel extends UiNode {

    private static final float ROW = 20.0f;

    private final FocusSpeechNarrator narrator;

    /**
     * Erzeugt die Spalte.
     *
     * @param narrator Quelle
     */
    public SpeechPreviewPanel(FocusSpeechNarrator narrator) {
        this.narrator = Objects.requireNonNull(narrator, "narrator");
        setBackgroundColorHex(ThemePalette.PANEL_SURFACE);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        Rect2f b = getBounds();
        List<String> lines = narrator.history();
        int visible = Math.max(0, (int) (b.height() / ROW));
        int first = Math.max(0, lines.size() - visible);
        for (int i = first; i < lines.size(); i++) {
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, lines.get(i), b.x() + 6.0f,
                    b.y() + (i - first) * ROW + 2.0f, 14.0f,
                    i == lines.size() - 1 ? ThemePalette.TEXT_PRIMARY : ThemePalette.TEXT_MUTED, false);
        }
    }
}
