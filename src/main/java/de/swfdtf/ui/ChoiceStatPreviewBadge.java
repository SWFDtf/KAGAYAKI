package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PreferencesState;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Konsequenz- bzw. Affinitäts-Hinweis an einer Menü-Entscheidung ({@code #1900}). Die Plakette liegt innerhalb der
 * Schaltfläche und belegt keinen Layout-Platz; die Sichtbarkeit folgt live der Spoiler-Einstellung.
 */
public final class ChoiceStatPreviewBadge extends UiNode {

    private static final float FONT_SIZE = 16.0f;

    /**
     * Angekündigte Wirkung.
     *
     * @param icon  Symbol, z. B. {@code "♥"}
     * @param stat  Name des Werts
     * @param delta Veränderung
     */
    public record Effect(String icon, String stat, int delta) {
    }

    private final List<Effect> effects;
    private final PreferencesState preferences;

    /**
     * Erzeugt die Plakette.
     *
     * @param effects     Wirkungen
     * @param preferences Einstellungen mit dem Spoiler-Schalter
     */
    public ChoiceStatPreviewBadge(List<Effect> effects, PreferencesState preferences) {
        this.effects = List.copyOf(effects);
        this.preferences = Objects.requireNonNull(preferences, "preferences");
    }

    /**
     * Angezeigter Text; dient auch Sprachausgabe und Braille.
     *
     * @return z. B. {@code "♥ Vertrauen +2"}
     */
    public String text() {
        StringBuilder out = new StringBuilder();
        for (Effect e : effects) {
            out.append(out.isEmpty() ? "" : "  ").append(e.icon()).append(' ').append(e.stat()).append(' ')
                    .append(String.format(Locale.ROOT, "%+d", e.delta()));
        }
        return out.toString();
    }

    @Override
    public boolean isVisible() {
        return super.isVisible() && preferences.isChoiceStatHints();
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        float w = UiRenderSupport.measureText(text(), FONT_SIZE, 1.1f, Float.POSITIVE_INFINITY).x();
        CodeTextPainter.draw(pipeline, fontManager, textureManager, text(), b.right() - w, b.y(), FONT_SIZE,
                ThemePalette.ACTIVE_SELECTED, getAlpha());
    }
}
