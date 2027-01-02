package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextStylePreset;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.VerticalTextRenderer;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

/**
 * Rich-text UI widget powered by {@link TextTagParser} and {@link StyledTextLayout}, supporting
 * word wrapping, drop shadows, progressive {@link StyledTextLayout.TypewriterController} reveal,
 * and automatic headless {@link FontManager} fallback.
 */
public class TextWidget extends UiNode {

    /** Default text size in logical pixels. */
    public static final float DEFAULT_FONT_SIZE = 24.0f;

    /** Default line height multiplier. */
    public static final float DEFAULT_LINE_SPACING = 1.15f;

    private String text = "";
    private String sourceText = "";
    private ActionGlyphResolver glyphResolver;
    private int glyphRevision;
    private boolean glyphTagged;
    private int previewRevision;
    private double typewriterElapsed;
    private double[] charTimes;
    private boolean overflowFade;
    private boolean marquee;
    private double marqueeSeconds;
    private double revealHold;
    private float fontSize = DEFAULT_FONT_SIZE;
    private float lineSpacing = DEFAULT_LINE_SPACING;
    private String colorHex = ThemePalette.TEXT_PRIMARY;
    private TextStylePreset stylePreset;
    private static final double REVEAL_SECONDS = 0.25;
    private StyledTextLayout.RevealEffect revealEffect = StyledTextLayout.RevealEffect.NONE;
    private final java.util.List<Double> revealedAt = new java.util.ArrayList<>();
    private boolean vertical;
    private boolean dropShadow = false;
    private float typewriterCps = 0.0f;
    private FontManager customFontManager;

    private TextTagParser.ParsedRichText parsedText;
    private StyledTextLayout cachedLayout;
    private StyledTextLayout.TypewriterController typewriter;
    private float cachedMaxWidth = Float.POSITIVE_INFINITY;
    private boolean cachedUploaded;
    private boolean layoutDirty = true;
    private int layoutEpoch;

    /**
     * Creates a {@code TextWidget} displaying the given raw or rich-tagged text.
     *
     * @param text text content (may contain {@code {b}}, {@code {color=...}}, etc.)
     */
    public TextWidget(String text) {
        setText(text);
    }

    /**
     * Replaces the text content and rebuilds the rich-text parse tree and typewriter state.
     *
     * @param text new text (null treated as empty string)
     * @return {@code this}
     */
    public TextWidget setText(String text) {
        // Unveränderte UI-Beschriftungen behalten ihr fertiges Layout (#2720).
        if (typewriterCps <= 0.0f && !glyphTagged && charTimes == null && parsedText != null
                && (text != null ? text : "").equals(sourceText)) {
            return this;
        }
        this.sourceText = text != null ? text : "";
        this.typewriterElapsed = 0.0;
        this.revealHold = 0.0;
        this.charTimes = null;
        applyText();
        return this;
    }

    /**
     * Returns the displayed text with {@code {action:name}} tags already resolved to their current prompt glyphs
     * (identical to {@link #getSourceText()} without a resolver).
     *
     * @return displayed text
     */
    public String getText() {
        return text;
    }

    /**
     * Returns the text as set, including unresolved {@code {action:name}} tags.
     *
     * @return source text
     */
    public String getSourceText() {
        return sourceText;
    }

    /**
     * Binds the resolver that expands {@code {action:name}} tags ({@code #2442}); the text is rebuilt in the next
     * {@link #update(double)} whenever {@link ActionGlyphResolver#revision()} changes.
     *
     * @param resolver resolver or {@code null} to leave tags unresolved
     * @return {@code this}
     */
    public TextWidget setActionGlyphResolver(ActionGlyphResolver resolver) {
        if (resolver != this.glyphResolver) {
            this.glyphResolver = resolver;
            applyText();
        }
        return this;
    }

    /**
     * Returns the bound prompt glyph resolver.
     *
     * @return resolver or {@code null}
     */
    public ActionGlyphResolver getActionGlyphResolver() {
        return glyphResolver;
    }

    /** Text, wie er gerade gezeichnet wird, für Tests. */
    String renderedText() {
        return parsedText.plainText();
    }

    private void applyText() {
        boolean expand = glyphResolver != null && ActionGlyphResolver.containsTag(sourceText);
        if (expand) {
            this.text = glyphResolver.expand(sourceText, false);
            this.parsedText = TextTagParser.parse(PseudoLocPreview.apply(glyphResolver.expand(sourceText, true)));
            this.glyphRevision = glyphResolver.revision();
        } else {
            this.text = sourceText;
            this.parsedText = TextTagParser.parse(PseudoLocPreview.apply(this.text));
        }
        this.previewRevision = PseudoLocPreview.revision();
        this.glyphTagged = expand;
        if (this.typewriterCps > 0.0f) {
            this.typewriter = new StyledTextLayout.TypewriterController(this.parsedText, this.typewriterCps);
            this.typewriter.setCharTimes(charTimes);
            if (typewriterElapsed > 0.0) {
                this.typewriter.advance(typewriterElapsed);
            }
        }
        this.revealedAt.clear();
        layoutDirty = true;
    }

    /**
     * Sets base font size in logical pixels.
     *
     * @param fontSize font size ({@code > 0})
     * @return {@code this}
     */
    public TextWidget setFontSize(float fontSize) {
        if (Float.isFinite(fontSize) && fontSize > 0.0f) {
            this.fontSize = fontSize;
            this.layoutDirty = true;
        }
        return this;
    }

    /**
     * Returns base font size in logical pixels.
     *
     * @return base font size in logical pixels
     */
    public float getFontSize() {
        return fontSize;
    }

    /**
     * Sets line spacing multiplier.
     *
     * @param lineSpacing line spacing multiplier ({@code > 0})
     * @return {@code this}
     */
    public TextWidget setLineSpacing(float lineSpacing) {
        if (Float.isFinite(lineSpacing) && lineSpacing > 0.0f) {
            this.lineSpacing = lineSpacing;
            this.layoutDirty = true;
        }
        return this;
    }

    /**
     * Returns line spacing multiplier.
     *
     * @return line spacing multiplier
     */
    public float getLineSpacing() {
        return lineSpacing;
    }

    /**
     * Sets default foreground text color hex string.
     *
     * @param colorHex hex color (defaults to {@link ThemePalette#TEXT_PRIMARY} if null/blank)
     * @return {@code this}
     */
    public TextWidget setColorHex(String colorHex) {
        this.colorHex = (colorHex == null || colorHex.isBlank()) ? ThemePalette.TEXT_PRIMARY : colorHex;
        this.layoutDirty = true;
        return this;
    }

    /**
     * Returns foreground hex color.
     *
     * @return foreground hex color
     */
    public String getColorHex() {
        return colorHex;
    }

    /**
     * Enables or disables a subtle drop shadow behind rendered glyphs.
     *
     * @param dropShadow {@code true} to enable drop shadow
     * @return {@code this}
     */
    public TextWidget setDropShadow(boolean dropShadow) {
        this.dropShadow = dropShadow;
        if (cachedLayout != null) {
            applyDropShadow(cachedLayout);
        }
        return this;
    }

    /**
     * Returns {@code true} if drop shadow is enabled.
     *
     * @return {@code true} if drop shadow is enabled
     */
    public boolean isDropShadow() {
        return dropShadow;
    }

    /**
     * Configures progressive typewriter reveal speed in characters per second ({@code <= 0} disables).
     *
     * @param cps reveal speed in characters per second
     * @return {@code this}
     */
    public TextWidget setTypewriterCps(float cps) {
        this.typewriterCps = Float.isFinite(cps) ? Math.max(0.0f, cps) : 0.0f;
        if (this.typewriterCps > 0.0f) {
            this.typewriter = new StyledTextLayout.TypewriterController(parsedText, this.typewriterCps);
        } else {
            this.typewriter = null;
        }
        return this;
    }

    /**
     * Returns configured typewriter CPS ({@code 0} when disabled).
     *
     * @return configured typewriter CPS ({@code 0} when disabled)
     */
    public float getTypewriterCps() {
        return typewriterCps;
    }

    /**
     * Sets an explicit {@link FontManager} for layout and rendering (optional).
     *
     * @param fontManager font manager (nullable)
     * @return {@code this}
     */
    public TextWidget setFontManager(FontManager fontManager) {
        this.customFontManager = fontManager;
        this.layoutDirty = true;
        return this;
    }

    /**
     * Textstil aus einem {@code textstyle}-Block ({@code #2671}).
     *
     * @param preset Stil oder {@code null}
     * @return {@code this}
     */
    public TextWidget setStylePreset(TextStylePreset preset) {
        this.stylePreset = preset;
        return this;
    }

    /**
     * Aktiver Textstil.
     *
     * @return Stil oder {@code null}
     */
    public TextStylePreset getStylePreset() {
        return stylePreset;
    }

    /**
     * Einblende-Effekt der Schreibmaschine ({@code #2781}).
     *
     * @param effect Effekt
     * @return {@code this}
     */
    public TextWidget setRevealEffect(StyledTextLayout.RevealEffect effect) {
        this.revealEffect = effect;
        revealedAt.clear();
        return this;
    }

    /**
     * Aktiver Einblende-Effekt.
     *
     * @return Effekt
     */
    public StyledTextLayout.RevealEffect getRevealEffect() {
        return revealEffect;
    }

    /** Merkt je Zeichen, wann es erschienen ist; ein neuer Satz beginnt bei weniger sichtbaren Zeichen neu. */
    private void trackReveal(int visibleChars, double now) {
        int visible = visibleChars < 0 ? Integer.MAX_VALUE : visibleChars;
        int shown = Math.min(visible, parsedText.plainText().length());
        while (revealedAt.size() > shown) {
            revealedAt.remove(revealedAt.size() - 1);
        }
        while (revealedAt.size() < shown) {
            revealedAt.add(now);
        }
    }

    /**
     * Returns active {@link StyledTextLayout.TypewriterController}, or {@code null} if disabled.
     *
     * @return active {@link StyledTextLayout.TypewriterController}, or {@code null} if disabled
     */
    public StyledTextLayout.TypewriterController getTypewriter() {
        return typewriter;
    }

    /**
     * Returns the computed {@link StyledTextLayout}, building it lazily with headless fallback if needed.
     *
     * @return computed {@link StyledTextLayout}
     */
    public StyledTextLayout getLayout() {
        float targetMaxW = cachedMaxWidth;
        if (getBounds().width() > 0.0f) {
            targetMaxW = Math.max(1.0f, getContentBounds().width());
        } else if (getPreferredWidth() > 0.0f) {
            targetMaxW = Math.max(1.0f, getPreferredWidth() - getPaddingLeft() - getPaddingRight());
        }
        return ensureLayout(targetMaxW, customFontManager, false);
    }

    private StyledTextLayout ensureLayout(float maxWidth, FontManager fm, boolean uploadGl) {
        float normalizedMax = (maxWidth > 0.0f && Float.isFinite(maxWidth)) ? maxWidth : Float.POSITIVE_INFINITY;
        // Ein beim Messen ohne Glyphen-Upload gebautes Layout darf nicht gezeichnet werden.
        if (cachedLayout == null || layoutDirty || Math.abs(normalizedMax - cachedMaxWidth) > 0.5f
                || layoutEpoch != UiRenderSupport.typographyEpoch() || uploadGl && !cachedUploaded) {
            cachedUploaded = uploadGl;
            layoutEpoch = UiRenderSupport.typographyEpoch();
            FontManager resolvedFm = UiRenderSupport.resolveFontManager(fm != null ? fm : customFontManager);
            cachedLayout = StyledTextLayout.layout(
                    parsedText,
                    resolvedFm,
                    normalizedMax,
                    fontSize,
                    lineSpacing,
                    colorHex,
                    uploadGl
            );
            applyDropShadow(cachedLayout);
            cachedMaxWidth = normalizedMax;
            layoutDirty = false;
        }
        return cachedLayout;
    }

    private void applyDropShadow(StyledTextLayout layout) {
        if (dropShadow) {
            layout.setDropShadow(2.0f, 2.0f, "#000000b3");
        } else {
            layout.setDropShadow(0.0f, 0.0f, null);
        }
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float wrapWidth;
        if (getPreferredWidth() > 0.0f) {
            wrapWidth = Math.max(1.0f, getPreferredWidth() - getPaddingLeft() - getPaddingRight());
        } else if (availableWidth > 0.0f && Float.isFinite(availableWidth)) {
            wrapWidth = Math.max(1.0f, availableWidth - getPaddingLeft() - getPaddingRight());
        } else {
            wrapWidth = Float.POSITIVE_INFINITY;
        }

        StyledTextLayout layout = ensureLayout(wrapWidth, customFontManager, false);
        float w = getPreferredWidth() > 0.0f
                ? getPreferredWidth()
                : layout.getTotalWidth() + getPaddingLeft() + getPaddingRight();
        float h = getPreferredHeight() > 0.0f
                ? getPreferredHeight()
                : layout.getTotalHeight() + getPaddingTop() + getPaddingBottom();
        if (UiRenderSupport.readingTypographyActive()) {
            if (getPreferredWidth() <= 0.0f) {
                // Rundungsreserve gegen erneuten Umbruch bei exakt gemessener Breite.
                w = (float) Math.ceil(w) + 1.0f;
            }
            h = Math.max(h, layout.getTotalHeight() + getPaddingTop() + getPaddingBottom());
        }
        return new Vec2f(w, h);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f inner = getContentBounds();
        float wrapW = inner.width() > 0.0f ? inner.width() : Float.POSITIVE_INFINITY;
        ensureLayout(wrapW, customFontManager, false);
    }

    /**
     * Shifts the typewriter reveal of the current text against its audio ({@code #2109}).
     *
     * @param seconds positive holds the reveal back, negative starts it that much ahead
     */
    public void shiftReveal(double seconds) {
        revealHold = Math.max(0.0, seconds);
        if (seconds < 0.0 && typewriter != null) {
            typewriter.advance(-seconds);
            typewriterElapsed -= seconds;
        }
    }

    /**
     * Koppelt den Typewriter an Wort-Zeitstempel der Sprachausgabe ({@code #2689}). Nach {@code setText} und
     * {@code setTypewriterCps} aufrufen.
     *
     * @param words Zeitstempel; passen sie nicht zum Text, bleibt es beim Tempo in Zeichen je Sekunde
     */
    public void alignToVoice(java.util.List<de.swfdtf.audio.ForcedAlignment.Word> words) {
        if (typewriter != null && parsedText != null) {
            charTimes = de.swfdtf.audio.ForcedAlignment.charTimes(parsedText.plainText(), words);
            typewriter.setCharTimes(charTimes);
        }
    }

    @Override
    public void update(double dt) {
        if (glyphTagged && glyphResolver != null && glyphResolver.revision() != glyphRevision) {
            applyText();
        } else if (previewRevision != PseudoLocPreview.revision()) {
            applyText();
        }
        if (typewriter != null) {
            double held = Math.min(revealHold, dt);
            revealHold -= held;
            typewriter.advance(dt - held);
            typewriterElapsed += dt - held;
        }
        marqueeSeconds += dt;
        super.update(dt);
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f inner = getContentBounds();
        float wrapW = inner.width() > 0.0f && !overflowFade && !marquee ? inner.width() : Float.POSITIVE_INFINITY;
        StyledTextLayout layout = ensureLayout(wrapW, fontManager, true);
        int visibleChars = typewriter != null ? typewriter.getVisibleCharCount() : -1;
        if (vertical) {
            VerticalTextRenderer.render(pipeline, verticalLayout(fontManager, true), visibleChars, getAlpha());
            return;
        }
        float originX = inner.x();
        if ((overflowFade || marquee) && inner.width() > 0.0f) {
            float textWidth = 0.0f;
            for (StyledTextLayout.GlyphQuad quad : layout.getGlyphQuads()) {
                textWidth = Math.max(textWidth, quad.x() + quad.advance());
            }
            if (marquee) {
                float hidden = Math.max(0, textWidth - inner.width());
                float start = marqueeStart(hidden, isRightToLeft(parsedText.plainText()), marqueeSeconds);
                float band = hidden == 0 ? 0 : Math.min(32.0f, inner.width() / 3);
                originX -= start;
                // Am jeweiligen Ende steht nichts mehr an: dort rückt der Verlauf aus dem Text.
                float left = start > 0.5f ? start : start - band;
                float right = start < hidden - 0.5f ? start + inner.width() : start + inner.width() + band;
                layout.setLeftFade(left, left + band);
                layout.setEdgeFade(right - band, right);
            } else {
                float[] fade = overflowFade(textWidth, inner.width(), parsedText.plainText());
                originX += fade[0];
                layout.setEdgeFade(fade[1], fade[2]);
            }
        }
        layout.setStylePreset(stylePreset);
        if (revealEffect != StyledTextLayout.RevealEffect.NONE) {
            trackReveal(visibleChars, elapsedSeconds);
            layout.setReveal(revealEffect, index -> index < revealedAt.size()
                    ? (elapsedSeconds - revealedAt.get(index)) / REVEAL_SECONDS : 1.0);
        }
        layout.render(pipeline, textureManager, originX, inner.y(), elapsedSeconds, visibleChars, getAlpha());
    }

    /**
     * Senkrechter Satz (Tategaki, {@code #2700}): Spalten laufen im Inhaltsfeld von rechts nach links.
     *
     * @param value senkrecht
     * @return {@code this}
     */
    public TextWidget setVertical(boolean value) {
        this.vertical = value;
        return this;
    }

    /**
     * Ob senkrecht gesetzt wird.
     *
     * @return senkrecht
     */
    public boolean isVertical() {
        return vertical;
    }

    /** Breite aller Spalten bei dieser Spaltenhöhe. */
    float verticalWidth(float height) {
        VerticalTextRenderer.Layout layout = VerticalTextRenderer.layout(parsedText,
                UiRenderSupport.resolveFontManager(customFontManager), fontSize, 0.0f, 0.0f, height, colorHex, false);
        return layout.columns() * layout.pitch();
    }

    VerticalTextRenderer.Layout verticalLayout(FontManager fonts, boolean uploadGl) {
        Rect2f inner = getContentBounds();
        return VerticalTextRenderer.layout(parsedText, UiRenderSupport.resolveFontManager(
                fonts != null ? fonts : customFontManager), fontSize, inner.right(), inner.y(), inner.height(),
                colorHex, uploadGl);
    }

    /**
     * Zeigt den Text einzeilig und blendet Überlänge am Leseende aus, bei Rechts-nach-links-Text also links
     * ({@code #2708}).
     *
     * @param enabled einschalten
     * @return {@code this}
     */
    public TextWidget setOverflowFade(boolean enabled) {
        this.overflowFade = enabled;
        this.layoutDirty = true;
        return this;
    }

    /**
     * Laufschrift für überlange einzeilige Titel ({@code #2783}): Lesepause, dann rollt der Text in Leserichtung
     * bis zum Ende, Pause, von vorn. Rechts-nach-links-Text beginnt rechtsbündig.
     *
     * @param enabled einschalten
     * @return {@code this}
     */
    public TextWidget setMarquee(boolean enabled) {
        this.marquee = enabled;
        this.marqueeSeconds = 0;
        this.layoutDirty = true;
        return this;
    }

    /** Linke Kante des sichtbaren Ausschnitts im Layout. */
    static float marqueeStart(float hidden, boolean rtl, double seconds) {
        double pause = 1.5;
        double run = hidden / 40.0;
        double time = seconds % (2 * pause + run);
        float moved = (float) Math.clamp((time - pause) * 40.0, 0.0, hidden);
        return rtl ? hidden - moved : moved;
    }

    /** Erster Buchstabe aus Hebräisch oder Arabisch; {@code Character.getDirectionality} fehlt im Web-Build. */
    static boolean isRightToLeft(String text) {
        return text.codePoints().filter(Character::isLetter).findFirst().stream()
                .anyMatch(c -> c >= 0x0590 && c <= 0x08FF || c >= 0xFB1D && c <= 0xFDFF || c >= 0xFE70 && c <= 0xFEFF);
    }

    /** Verschiebung des Textes sowie Beginn und Ende des Verlaufs; ohne Überlänge dreimal 0. */
    static float[] overflowFade(float textWidth, float slotWidth, String text) {
        if (textWidth <= slotWidth) {
            return new float[] {0, 0, 0};
        }
        float band = Math.min(32.0f, slotWidth / 3);
        if (!isRightToLeft(text)) {
            return new float[] {0, slotWidth - band, slotWidth};
        }
        float hidden = textWidth - slotWidth;
        return new float[] {-hidden, hidden + band, hidden};
    }
}
