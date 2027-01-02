package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

/**
 * Interactive Dark-Slate button widget displaying rich text and reacting to mouse clicks as well
 * as keyboard {@code Enter}/{@code Space} activation when focused.
 */
public class TextButton extends UiNode {

    /** Default label font size in logical pixels. */
    public static final float DEFAULT_FONT_SIZE = 22.0f;

    /** Default corner radius in logical pixels. */
    public static final float DEFAULT_CORNER_RADIUS = 6.0f;

    private String text = "";
    private int previewRevision;
    private Runnable onClick;
    private boolean selected = false;
    private boolean armed = false;
    private float fontSize = DEFAULT_FONT_SIZE;
    private float hoverScale = 1.0f;
    private boolean reduceMotion = false;
    private boolean capHeightCentering;

    private StyledTextLayout cachedLabelLayout;
    private boolean labelDirty = true;
    private int labelEpoch;
    private static final float READING_MARGIN = 2.0f;

    /**
     * Creates a {@code TextButton} with the given label and click handler.
     *
     * @param label   button label text
     * @param onClick click callback (nullable)
     */
    public TextButton(String label, Runnable onClick) {
        this.onClick = onClick;
        setText(label);
        setFocusable(true);
        setCornerRadius(DEFAULT_CORNER_RADIUS);
        setBorderThickness(1.0f);
        setPadding(16.0f, 10.0f);
    }

    /**
     * Updates the button label text.
     *
     * @param text new label text (null treated as empty string)
     * @return {@code this}
     */
    public TextButton setText(String text) {
        this.text = text != null ? text : "";
        this.labelDirty = true;
        return this;
    }

    /**
     * Returns button label text.
     *
     * @return button label text
     */
    public String getText() {
        return text;
    }

    /**
     * Updates the click callback invoked on mouse click or focused Enter/Space key press.
     *
     * @param onClick callback (nullable)
     * @return {@code this}
     */
    public TextButton setOnClick(Runnable onClick) {
        this.onClick = onClick;
        return this;
    }

    /**
     * Returns configured click callback.
     *
     * @return configured click callback
     */
    public Runnable getOnClick() {
        return onClick;
    }

    /**
     * Sets the active/selected toggle state (styled with {@link ThemePalette#ACTIVE_SELECTED}).
     *
     * @param selected {@code true} when selected
     * @return {@code this}
     */
    public TextButton setSelected(boolean selected) {
        this.selected = selected;
        return this;
    }

    /**
     * Returns {@code true} if selected.
     *
     * @return {@code true} if selected
     */
    public boolean isSelected() {
        return selected;
    }

    /**
     * Sets the label font size in logical pixels.
     *
     * @param fontSize font size ({@code > 0})
     * @return {@code this}
     */
    public TextButton setFontSize(float fontSize) {
        if (Float.isFinite(fontSize) && fontSize > 0.0f) {
            this.fontSize = fontSize;
            this.labelDirty = true;
        }
        return this;
    }

    /**
     * Returns label font size.
     *
     * @return label font size
     */
    public float getFontSize() {
        return fontSize;
    }

    /**
     * Enables or disables reduced motion for button hover scaling ({@code #0396}).
     *
     * @param reduceMotion {@code true} to keep hover scale pinned at {@code 1.0}
     * @return {@code this}
     */
    public TextButton setReduceMotion(boolean reduceMotion) {
        this.reduceMotion = reduceMotion;
        if (reduceMotion) {
            this.hoverScale = 1.0f;
        }
        return this;
    }

    /**
     * Returns whether reduced-motion hover snap is enabled.
     *
     * @return {@code true} if reduced motion is active
     */
    public boolean isReduceMotion() {
        return reduceMotion;
    }

    /**
     * Zentriert eine einzeilige Beschriftung an der Versalhöhe statt an der Zeilenbox ({@code #2709}).
     *
     * @param capHeightCentering {@code true} für die optische Mitte
     * @return {@code this}
     */
    public TextButton setCapHeightCentering(boolean capHeightCentering) {
        this.capHeightCentering = capHeightCentering;
        return this;
    }

    /** Oberkante des Textblocks im Innenbereich: mittig, auf Wunsch an der Versalhöhe. */
    float labelTop(StyledTextLayout layout, Rect2f inner) {
        if (capHeightCentering && layout.getLines().size() == 1 && !layout.getGlyphQuads().isEmpty()) {
            StyledTextLayout.GlyphQuad first = layout.getGlyphQuads().get(0);
            float capHeight = -first.atlas().getGlyph('H').y0()
                    * first.effectiveSizePx() / first.atlas().getBaseSize();
            return inner.y() + (inner.height() + capHeight) * 0.5f - layout.getLines().get(0).baselineY();
        }
        return inner.y() + Math.max(0.0f, (inner.height() - layout.getTotalHeight()) * 0.5f);
    }

    /**
     * Returns current animated hover scale factor in {@code [1.0, 1.04]} ({@code #0396}).
     *
     * @return hover scale multiplier
     */
    public float getHoverScale() {
        return hoverScale;
    }

    /**
     * Advances hover scale interpolation over {@code dt} seconds.
     *
     * @param dt delta seconds
     */
    public void updateHoverAnimation(double dt) {
        if (reduceMotion || !isEnabled()) {
            hoverScale = 1.0f;
            return;
        }
        float target = (isHovered() || isFocused()) ? 1.04f : 1.0f;
        if (dt <= 0.0) {
            return;
        }
        float alpha = Math.min(1.0f, (float) (dt * 12.0));
        hoverScale += (target - hoverScale) * alpha;
    }

    @Override
    public void update(double dt) {
        updateHoverAnimation(dt);
        super.update(dt);
    }

    /**
     * Returns the resolved Dark-Slate {@link ThemePalette} surface hex color for the current state:
     * {@link ThemePalette#DISABLED}, {@link ThemePalette#ACTIVE_SELECTED},
     * {@link ThemePalette#ACCENT_HOVER}, or {@link ThemePalette#ELEVATED}.
     *
     * @return active surface hex color
     */
    public String getCurrentSurfaceColorHex() {
        if (!isEnabled()) {
            return ThemePalette.DISABLED;
        }
        if (selected || isPressed() || armed) {
            return ThemePalette.ACTIVE_SELECTED;
        }
        if (isHovered() || isFocused()) {
            return ThemePalette.ACCENT_HOVER;
        }
        return ThemePalette.ELEVATED;
    }

    /**
     * Returns the resolved {@link ThemePalette} border hex color for the current interaction state.
     *
     * @return active border hex color
     */
    public String getCurrentBorderColorHex() {
        if (!isEnabled()) {
            return ThemePalette.DISABLED;
        }
        if (selected || isPressed() || armed) {
            return ThemePalette.ACTIVE_SELECTED;
        }
        if (isHovered() || isFocused()) {
            return ThemePalette.ACCENT_HOVER;
        }
        return ThemePalette.BORDER;
    }

    /**
     * Returns the resolved {@link ThemePalette} label text hex color for the current state.
     *
     * @return active text hex color
     */
    public String getCurrentTextColorHex() {
        String base = isEnabled() ? ThemePalette.TEXT_PRIMARY : ThemePalette.DISABLED;
        return getStateStyles() == null ? base : getStateStyles().resolve(this, UiStateStyles.COLOR, base);
    }

    /**
     * Triggers the configured {@code onClick} action if the button is enabled.
     */
    public void click() {
        if (isEnabled() && onClick != null) {
            onClick.run();
        }
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button == 0 && isEnabled() && getBounds().contains(lx, ly)) {
            armed = true;
            return true;
        }
        return false;
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (button == 0 && armed) {
            armed = false;
            if (isEnabled() && getBounds().contains(lx, ly)) {
                click();
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isEnabled() || !isFocused()) {
            return false;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE) {
            click();
            return true;
        }
        return false;
    }

    private StyledTextLayout ensureLabelLayout(FontManager fm, boolean uploadGl) {
        if (cachedLabelLayout == null || labelDirty || labelEpoch != UiRenderSupport.typographyEpoch()
                || previewRevision != PseudoLocPreview.revision()) {
            previewRevision = PseudoLocPreview.revision();
            labelEpoch = UiRenderSupport.typographyEpoch();
            cachedLabelLayout = StyledTextLayout.layout(
                    TextTagParser.parse(PseudoLocPreview.apply(text)),
                    UiRenderSupport.resolveFontManager(fm),
                    Float.POSITIVE_INFINITY,
                    fontSize,
                    1.1f,
                    getCurrentTextColorHex(),
                    uploadGl
            );
            labelDirty = false;
        }
        return cachedLabelLayout;
    }

    /** Im Lesbarkeitsprofil darf das größere Label den senkrechten Innenrand mitnutzen ({@code #1835}). */
    @Override
    public Rect2f getContentBounds() {
        Rect2f content = super.getContentBounds();
        if (!UiRenderSupport.readingTypographyActive()) {
            return content;
        }
        Rect2f b = getBounds();
        return new Rect2f(content.x(), b.y() + READING_MARGIN, content.width(),
                Math.max(0.0f, b.height() - 2 * READING_MARGIN));
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        StyledTextLayout layout = ensureLabelLayout(null, false);
        float minW = layout.getTotalWidth() + getPaddingLeft() + getPaddingRight();
        float minH = Math.max(40.0f, layout.getTotalHeight() + getPaddingTop() + getPaddingBottom());
        float w = getPreferredWidth() > 0.0f ? getPreferredWidth() : minW;
        float h = getPreferredHeight() > 0.0f ? getPreferredHeight() : minH;
        if (UiRenderSupport.readingTypographyActive()) {
            // Lesbarkeitsprofil: erst verbreitern, dann umbrechen; vorgegebene Größen sind Mindestmaße.
            float limit = availableWidth > 0.0f ? availableWidth : Float.POSITIVE_INFINITY;
            // +1: Rundungsreserve, sonst bricht ein auf die Messbreite gelayoutetes Label erneut um.
            w = Math.max(getPreferredWidth(), Math.min((float) Math.ceil(minW) + 1.0f, limit));
            float wrapWidth = Math.max(1.0f, w - getPaddingLeft() - getPaddingRight());
            float textH = UiRenderSupport.measureText(text, fontSize, 1.1f, wrapWidth).y();
            h = Math.max(getPreferredHeight() > 0.0f ? getPreferredHeight() : 40.0f, textH + 2 * READING_MARGIN);
        }
        return new Vec2f(w, h);
    }

    @Override
    protected void drawBackgroundBox(RenderPipeline2D pipeline, float effectiveAlpha) {
        Rect2f b = getBounds();
        String fillHex = getBackgroundColorHex() != null ? getBackgroundColorHex() : getCurrentSurfaceColorHex();
        String borderHex = getBorderColorHex() != null ? getBorderColorHex() : getCurrentBorderColorHex();
        UiRenderSupport.drawRoundedRect(
                pipeline,
                b.x(), b.y(), b.width(), b.height(),
                getCornerRadius(),
                fillHex,
                getBorderThickness(),
                borderHex,
                effectiveAlpha
        );
    }

    /** Grundlinie der ersten Zeile relativ zur Oberkante, zentriert wie beim Zeichnen ({@code #1910}). */
    float firstBaseline() {
        StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse(PseudoLocPreview.apply(text)),
                UiRenderSupport.resolveFontManager(null), Math.max(1.0f, getContentBounds().width()), fontSize, 1.1f,
                getCurrentTextColorHex(), false);
        if (layout.getLines().isEmpty()) {
            return Float.NaN;
        }
        return labelTop(layout, getContentBounds()) - getBounds().y() + layout.getLines().get(0).baselineY();
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (!UiRenderSupport.isPipelineReady(pipeline) || text.isEmpty()) {
            return;
        }
        StyledTextLayout layout = StyledTextLayout.layout(
                TextTagParser.parse(PseudoLocPreview.apply(
                        isMirrored() ? RtlLayoutMirror.mirrorNavigationGlyphs(text) : text)),
                UiRenderSupport.resolveFontManager(fontManager),
                Math.max(1.0f, getContentBounds().width()),
                fontSize,
                1.1f,
                getCurrentTextColorHex(),
                true
        );
        Rect2f inner = getContentBounds();
        float tx = inner.x() + Math.max(0.0f, (inner.width() - layout.getTotalWidth()) * 0.5f);
        float ty = labelTop(layout, inner);
        layout.render(pipeline, textureManager, tx, ty, elapsedSeconds, -1, getAlpha());
    }
}
