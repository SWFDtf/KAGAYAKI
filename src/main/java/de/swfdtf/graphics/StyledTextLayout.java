package de.swfdtf.graphics;

import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Rect2f;

import java.text.Bidi;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Rich text word-wrapping, layout, animation-aware OpenGL renderer, and progressive
 * {@link TypewriterController} for KAGAYAKI Visual Novel text.
 *
 * <p>Consumes a {@link TextTagParser.ParsedRichText} and lays out positioned {@link GlyphQuad}s,
 * {@link LineDecoration}s (underlines, strikethroughs, drop-shadow/outline metadata),
 * centered Furigana {@link RubyLayout}s, {@link InlineImageLayout}s, and clickable
 * {@link HyperlinkHitbox} bounds without requiring {@code java.awt}.</p>
 */
public final class StyledTextLayout {

    private static final float SMALL_CAPS_SCALE = 0.78f;
    private static final float RUBY_FONT_SCALE = 0.50f;
    private static final float RUBY_GAP_FACTOR = 0.08f;
    private static final float ITALIC_SKEW_FACTOR = 0.20f;
    private static final float BOLD_OFFSET_FACTOR = 0.045f;
    private static final float DEFAULT_SHADOW_OFFSET = 2.0f;
    private static final String DEFAULT_SHADOW_HEX = "#000000b3";
    private static final Rect2f FULL_UV_RECT = new Rect2f(0.0f, 0.0f, 1.0f, 1.0f);
    private static final Set<Integer> KINSOKU_NO_START = Set.of(
            (int) '。', (int) '、', (int) '」', (int) '』', (int) '）',
            (int) '！', (int) '？', (int) '・', (int) 'ー', (int) '】',
            (int) '〕', (int) '〉', (int) '》', (int) '］', (int) '｝',
            (int) '…', (int) '‥', (int) '：', (int) '；'
    );
    /** Kleine Kana und Längezeichen ({@code #2707}): streng nie am Zeilenanfang, locker erlaubt. */
    private static final String KINSOKU_SMALL_KANA = "ぁぃぅぇぉっゃゅょゎァィゥェォッャュョヮー";
    private static final Set<Integer> KINSOKU_NO_END = Set.of(
            (int) '「', (int) '『', (int) '（', (int) '【',
            (int) '〔', (int) '〈', (int) '《', (int) '［', (int) '｛'
    );

    /**
     * Decoration categories generated or applied by {@link StyledTextLayout}.
     */
    public enum DecorationKind {
        /** Underline option. */
        UNDERLINE,
        /** Strikethrough option. */
        STRIKETHROUGH,
        /** Drop Shadow option. */
        DROP_SHADOW,
        /** Outline option. */
        OUTLINE,
        /** Wellenförmige Unterstreichung ({@code #2722}). */
        WAVY_UNDERLINE
    }

    /**
     * Immutable positioned glyph quad ready for rendering or hit-testing.
     *
     * @param atlas           backing {@link FontAtlas}
     * @param codepoint       rendered Unicode codepoint (already uppercased when {@code smallCapsApplied} is true)
     * @param charIndex       0-based character index in {@link TextTagParser.ParsedRichText#plainText()}
     * @param lineIndex       0-based wrapped line index
     * @param x               quad left X in layout-local coordinates
     * @param y               quad top Y in layout-local coordinates
     * @param width           quad width in pixels
     * @param height          quad height in pixels
     * @param advance         horizontal pen advance consumed by this glyph
     * @param baselineY       baseline Y of the owning line in layout-local coordinates
     * @param effectiveSizePx effective font size in pixels
     * @param uvRect          normalized atlas UV sub-rectangle
     * @param colorRgba       straight RGBA color {@code [r, g, b, a]}
     * @param bold            whether bold embolden pass is active
     * @param italic          whether italic slant is active
     * @param smallCaps       whether small-caps transformation was applied to a lowercase letter
     * @param wave            whether {@code {wave}} animation is active
     * @param jitter          whether {@code {jitter}}/{@code {shake}} animation is active
     * @param hasGradient     whether {@code {gradient=...}} was applied to this glyph
     */
    public record GlyphQuad(
            FontAtlas atlas,
            int codepoint,
            int charIndex,
            int lineIndex,
            float x,
            float y,
            float width,
            float height,
            float advance,
            float baselineY,
            float effectiveSizePx,
            Rect2f uvRect,
            float[] colorRgba,
            boolean bold,
            boolean italic,
            boolean smallCaps,
            boolean wave,
            boolean jitter,
            boolean hasGradient
    ) {
        /**
         * Validates and clones the glyph tint array.
         */
        public GlyphQuad {
            colorRgba = colorRgba.clone();
        }

        /**
         * Returns a defensive copy of the straight RGBA color array.
         *
         * @return cloned RGBA array
         */
        @Override
        public float[] colorRgba() {
            return colorRgba.clone();
        }
    }

    /**
     * Immutable line decoration descriptor (underline, strikethrough, drop-shadow, or outline rule).
     *
     * @param kind           decoration type
     * @param lineIndex      0-based wrapped line index
     * @param x              left X coordinate in layout-local space
     * @param y              top Y coordinate in layout-local space
     * @param width          span width in pixels
     * @param thickness      stroke thickness in pixels
     * @param colorRgba      straight RGBA color {@code [r, g, b, a]}
     * @param startCharIndex inclusive start character index in {@code plainText}
     * @param endCharIndex   exclusive end character index in {@code plainText}
     */
    public record LineDecoration(
            DecorationKind kind,
            int lineIndex,
            float x,
            float y,
            float width,
            float thickness,
            float[] colorRgba,
            int startCharIndex,
            int endCharIndex
    ) {
        /**
         * Validates decoration kind and clones the color array.
         */
        public LineDecoration {
            Objects.requireNonNull(kind, "kind must not be null");
            colorRgba = colorRgba.clone();
        }

        /**
         * Returns a defensive copy of the decoration RGBA color array.
         *
         * @return cloned RGBA array
         */
        @Override
        public float[] colorRgba() {
            return colorRgba.clone();
        }
    }

    /**
     * Immutable Furigana/Ruby annotation positioned directly centered above its base text.
     *
     * @param rubyText       phonetic reading text
     * @param atlas          backing {@link FontAtlas}
     * @param lineIndex      0-based wrapped line index
     * @param x              left X of the centered ruby run in layout-local coordinates
     * @param baselineY      baseline Y of the ruby run above the base text
     * @param width          measured width of the ruby run in pixels
     * @param height         line height of the ruby run in pixels
     * @param baseCenterX    exact horizontal center X of the base text span
     * @param fontSize       ruby font size in pixels
     * @param startCharIndex inclusive start character index of the base text in {@code plainText}
     * @param endCharIndex   exclusive end character index of the base text in {@code plainText}
     * @param rubyQuads      immutable list of positioned {@link GlyphQuad}s for the ruby characters
     */
    public record RubyLayout(
            String rubyText,
            FontAtlas atlas,
            int lineIndex,
            float x,
            float baselineY,
            float width,
            float height,
            float baseCenterX,
            float fontSize,
            int startCharIndex,
            int endCharIndex,
            List<GlyphQuad> rubyQuads
    ) {
        /**
         * Stores an immutable copy of the ruby glyph quads.
         */
        public RubyLayout {
            rubyQuads = List.copyOf(rubyQuads);
        }
    }

    /**
     * Immutable positioned inline image slot generated from {@code {image=...}}.
     *
     * @param imagePath asset path of the inline image
     * @param charIndex character index of the {@code \uFFFC} placeholder in {@code plainText}
     * @param lineIndex 0-based wrapped line index
     * @param x         left X in layout-local coordinates
     * @param y         top Y in layout-local coordinates
     * @param width     allocated width in pixels
     * @param height    allocated height in pixels
     * @param alpha     effective straight opacity in {@code [0, 1]}
     */
    public record InlineImageLayout(
            String imagePath,
            int charIndex,
            int lineIndex,
            float x,
            float y,
            float width,
            float height,
            float alpha
    ) {
    }

    /**
     * Immutable clickable hyperlink hitbox produced from {@code {a=target}...{/a}}.
     *
     * @param bounds       axis-aligned bounding rectangle in layout-local coordinates
     * @param actionTarget action/target payload from {@code {a=...}}
     * @param lineIndex    0-based wrapped line index
     */
    public record HyperlinkHitbox(Rect2f bounds, String actionTarget, int lineIndex) {
        /**
         * Validates non-null hyperlink hitbox bounds and action target.
         */
        public HyperlinkHitbox {
            Objects.requireNonNull(bounds, "bounds must not be null");
            Objects.requireNonNull(actionTarget, "actionTarget must not be null");
        }
    }

    /**
     * Immutable metrics for a single wrapped line in the layout.
     *
     * @param lineIndex      0-based line index
     * @param y              top Y of the line in layout-local coordinates
     * @param baselineY      baseline Y in layout-local coordinates
     * @param width          rendered horizontal width of the line in pixels
     * @param height         total vertical line height in pixels (including ruby headroom if present)
     * @param startCharIndex inclusive start character index in {@code plainText}
     * @param endCharIndex   exclusive end character index in {@code plainText}
     */
    public record TextLine(
            int lineIndex,
            float y,
            float baselineY,
            float width,
            float height,
            int startCharIndex,
            int endCharIndex
    ) {
    }

    /**
     * {@code #2669}: Mikro-Pausen des Typewriters nach Satzzeichen.
     *
     * @param comma    Sekunden nach Komma und Doppelpunkt
     * @param period   Sekunden nach Satzende
     * @param ellipsis Sekunden nach Auslassungspunkten
     */
    public record PunctuationPauses(double comma, double period, double ellipsis) {

        /** Keine Pausen. */
        public static final PunctuationPauses NONE = new PunctuationPauses(0, 0, 0);

        /**
         * Liest ein Sprachprofil: {@code true} für 90, 220 und 350 ms, sonst {@code "komma,punkt,auslassung"} in ms.
         *
         * @param value Konfigurationswert
         * @return Pausen, {@link #NONE} bei allem anderen
         */
        public static PunctuationPauses parse(String value) {
            String text = value == null ? "" : value.trim();
            if ("true".equalsIgnoreCase(text)) {
                return new PunctuationPauses(0.09, 0.22, 0.35);
            }
            if (!text.matches("\\d{1,5}\\s*,\\s*\\d{1,5}\\s*,\\s*\\d{1,5}")) {
                return NONE;
            }
            String[] parts = text.split("\\s*,\\s*");
            return new PunctuationPauses(Integer.parseInt(parts[0]) / 1000.0, Integer.parseInt(parts[1]) / 1000.0,
                    Integer.parseInt(parts[2]) / 1000.0);
        }

        double after(String text, int index) {
            char c = text.charAt(index);
            boolean stop = ".!?\u3002\uFF01\uFF1F\u061F\u0964\u2026".indexOf(c) >= 0;
            if (!stop && ",;:\u3001\uFF0C\u060C".indexOf(c) < 0) {
                return 0;
            }
            if (index + 1 < text.length()) {
                char next = text.charAt(index + 1);
                // Nur am Ende einer Zeichenfolge, und nicht in "3.5" oder "a.b".
                if (".!?,;:\u3002\u2026".indexOf(next) >= 0 || c < 128 && Character.isLetterOrDigit(next)) {
                    return 0;
                }
            }
            if (c == '\u2026' || c == '.' && index > 0 && text.charAt(index - 1) == '.') {
                return ellipsis;
            }
            return stop ? period : comma;
        }
    }

    /**
     * Progressive typewriter reveal controller managing {@code {cps=...}}, {@code {fast}},
     * {@code {w}}, {@code {w=t}}, {@code {p}}, {@code {p=t}}, and {@code {nw}} cues.
     */
    public static final class TypewriterController {

        /** Was der Schreibmaschinen-Effekt auf einmal zeigt. */
        public enum RevealUnit {
            /** Zeichen für Zeichen. */
            CHARACTER,
            /** Ganze Wörter; verbundene Schriften wie Arabisch brechen so nicht auf. */
            WORD,
            /** Ganze Zeilen bis zum Umbruch im Text. */
            LINE;

            int snap(String text, int count) {
                int end = count;
                if (this != CHARACTER && count > 0) {
                    while (end < text.length() && text.charAt(end - 1) != '\n'
                            && (this == LINE || !Character.isWhitespace(text.charAt(end - 1)))
                            && (this == LINE ? text.charAt(end) != '\n' : !Character.isWhitespace(text.charAt(end)))) {
                        end++;
                    }
                }
                return end;
            }
        }

        /** Default reveal rate in characters per second when no {@code {cps=...}} tag is active. */
        public static final float DEFAULT_CPS = 40.0f;

        private final TextTagParser.ParsedRichText richText;
        private final float[] perCharCps;
        private final int totalCharCount;

        private static java.util.function.Supplier<PunctuationPauses> pauseSource = () -> PunctuationPauses.NONE;

        private static java.util.function.Supplier<RevealUnit> unitSource = () -> RevealUnit.CHARACTER;

        private final PunctuationPauses pauses = pauseSource.get();
        private final RevealUnit revealUnit = unitSource.get();
        private float defaultCps;
        private double[] charTimes;
        private double elapsedSeconds;
        private int visibleCharCount;
        private double charAccumulator;
        private boolean waiting;
        private boolean waitingTimed;
        private double waitRemainingSeconds;
        private TextTagParser.TextCue activeWaitCue;
        private int nextCueIndex;

        /**
         * Creates a {@code TypewriterController} with the default {@value #DEFAULT_CPS} CPS speed.
         *
         * @param richText parsed rich text to control
         */
        public TypewriterController(TextTagParser.ParsedRichText richText) {
            this(richText, DEFAULT_CPS);
        }

        /**
         * Creates a {@code TypewriterController} with a caller-specified default CPS speed.
         *
         * @param richText   parsed rich text to control
         * @param defaultCps characters per second ({@code <= 0} reveals instantaneously unless paused by cues)
         */
        public TypewriterController(TextTagParser.ParsedRichText richText, float defaultCps) {
            this.richText = Objects.requireNonNull(richText, "richText must not be null");
            this.defaultCps = defaultCps;
            this.totalCharCount = richText.plainText().length();
            this.perCharCps = buildPerCharCps(richText, totalCharCount);
            reset();
        }

        /**
         * Setzt das Pausenprofil für danach erzeugte Controller ({@code #2669}).
         *
         * @param source Profil der aktiven Sprache, {@code null} schaltet die Pausen ab
         */
        public static void setPauseSource(java.util.function.Supplier<PunctuationPauses> source) {
            pauseSource = source == null ? () -> PunctuationPauses.NONE : source;
        }

        /**
         * Setzt die Einblend-Einheit für danach erzeugte Controller ({@code #2800}).
         *
         * @param source Einheit, {@code null} blendet wieder zeichenweise ein
         */
        public static void setRevealUnitSource(java.util.function.Supplier<RevealUnit> source) {
            unitSource = source == null ? () -> RevealUnit.CHARACTER : source;
        }

        private static float[] buildPerCharCps(TextTagParser.ParsedRichText richText, int totalLen) {
            float[] arr = new float[totalLen];
            int cursor = 0;
            for (TextTagParser.TextSpan span : richText.spans()) {
                float spanCps = span.style().cps();
                int len = span.text().length();
                for (int i = 0; i < len && cursor < totalLen; i++) {
                    arr[cursor++] = spanCps;
                }
            }
            while (cursor < totalLen) {
                arr[cursor++] = -1.0f;
            }
            return arr;
        }

        /**
         * Lässt den Text nach festen Zeitpunkten erscheinen statt nach Zeichen je Sekunde ({@code #2689}).
         *
         * @param times Sekunde je Zeichen, aufsteigend; {@code null} oder falsche Länge wird ignoriert
         */
        public void setCharTimes(double[] times) {
            if (times != null && times.length == totalCharCount) {
                this.charTimes = times.clone();
                reset();
            }
        }

        /**
         * Resets the typewriter back to the initial state (immediately revealing any unblocked
         * {@code {fast}} prefix and triggering any cue at index {@code 0}).
         */
        public void reset() {
            this.visibleCharCount = 0;
            this.charAccumulator = 0.0;
            this.elapsedSeconds = 0.0;
            this.waiting = false;
            this.waitingTimed = false;
            this.waitRemainingSeconds = 0.0;
            this.activeWaitCue = null;
            this.nextCueIndex = 0;
            advanceFastAndCues(0.0);
        }

        /**
         * Advances the typewriter simulation by {@code dt} seconds.
         *
         * @param dt elapsed delta time in seconds ({@code >= 0})
         * @throws IllegalArgumentException if {@code dt < 0} or not finite
         */
        public void advance(double dt) {
            if (!Double.isFinite(dt) || dt < 0.0) {
                throw new IllegalArgumentException("dt must be finite and >= 0, got " + dt);
            }
            if (isFinished()) {
                return;
            }
            advanceFastAndCues(dt);
        }

        /**
         * Handles a player click/confirm input:
         * <ul>
         *   <li>If currently paused at a wait cue ({@code {w}}, {@code {w=t}}, {@code {p}}, {@code {p=t}}),
         *       consumes the wait and immediately advances past any {@code {p}} newline and {@code {fast}} prefix.</li>
         *   <li>If currently typing, immediately reveals all characters up to the next blocking wait cue
         *       (entering that wait) or to the end of the text.</li>
         * </ul>
         *
         * @return {@code true} if state changed, {@code false} if already finished
         */
        public boolean clickOrAdvance() {
            if (isFinished()) {
                return false;
            }
            if (waiting) {
                boolean wasParagraph = activeWaitCue != null
                        && activeWaitCue.kind() == TextTagParser.CueKind.PARAGRAPH;
                clearWaitState();
                if (wasParagraph
                        && visibleCharCount < totalCharCount
                        && richText.plainText().charAt(visibleCharCount) == '\n') {
                    visibleCharCount++;
                }
                advanceFastAndCues(0.0);
                return true;
            }

            charAccumulator = 0.0;
            while (visibleCharCount <= totalCharCount) {
                if (triggerBlockingCuesAtCurrentIndex()) {
                    return true;
                }
                if (visibleCharCount >= totalCharCount) {
                    return true;
                }
                visibleCharCount++;
            }
            return true;
        }

        private void advanceFastAndCues(double dt) {
            double remainingDt = dt;

            if (waiting) {
                if (!waitingTimed) {
                    return;
                }
                waitRemainingSeconds -= remainingDt;
                if (waitRemainingSeconds > 1e-9) {
                    return;
                }
                remainingDt = Math.max(0.0, -waitRemainingSeconds);
                boolean wasParagraph = activeWaitCue != null
                        && activeWaitCue.kind() == TextTagParser.CueKind.PARAGRAPH;
                clearWaitState();
                if (wasParagraph
                        && visibleCharCount < totalCharCount
                        && richText.plainText().charAt(visibleCharCount) == '\n') {
                    visibleCharCount++;
                }
            }

            elapsedSeconds += charTimes == null ? 0.0 : remainingDt;
            while (true) {
                if (triggerBlockingCuesAtCurrentIndex()) {
                    return;
                }
                if (visibleCharCount >= totalCharCount) {
                    return;
                }
                if (charTimes != null) {
                    if (charTimes[visibleCharCount] > elapsedSeconds + 1e-9) {
                        return;
                    }
                    visibleCharCount++;
                    continue;
                }
                if (visibleCharCount < richText.fastPrefixEndIndex()) {
                    visibleCharCount++;
                    continue;
                }

                float effectiveCps = resolveEffectiveCps(visibleCharCount);
                if (effectiveCps <= 0.0f) {
                    visibleCharCount++;
                    continue;
                }

                double secondsPerChar = 1.0 / effectiveCps;
                if (remainingDt > 0.0) {
                    charAccumulator += remainingDt;
                    remainingDt = 0.0;
                }
                if (charAccumulator + 1e-12 >= secondsPerChar) {
                    charAccumulator -= secondsPerChar;
                    visibleCharCount++;
                    charAccumulator -= pauses.after(richText.plainText(), visibleCharCount - 1);
                } else {
                    return;
                }
            }
        }

        private boolean triggerBlockingCuesAtCurrentIndex() {
            List<TextTagParser.TextCue> cues = richText.cues();
            while (nextCueIndex < cues.size()) {
                TextTagParser.TextCue cue = cues.get(nextCueIndex);
                if (cue.index() > visibleCharCount) {
                    return false;
                }
                nextCueIndex++;
                if (cue.index() < visibleCharCount) {
                    continue;
                }
                switch (cue.kind()) {
                    case WAIT_CLICK -> {
                        enterClickWait(cue);
                        return true;
                    }
                    case WAIT_TIMED -> {
                        if (cue.seconds() > 0.0) {
                            enterTimedWait(cue, cue.seconds());
                            return true;
                        }
                    }
                    case PARAGRAPH -> {
                        if (cue.seconds() > 0.0) {
                            enterTimedWait(cue, cue.seconds());
                        } else {
                            enterClickWait(cue);
                        }
                        return true;
                    }
                    case NO_WAIT, FAST -> {
                        // Non-blocking cues.
                    }
                }
            }
            return false;
        }

        private void enterClickWait(TextTagParser.TextCue cue) {
            this.waiting = true;
            this.waitingTimed = false;
            this.waitRemainingSeconds = 0.0;
            this.activeWaitCue = cue;
            this.charAccumulator = 0.0;
        }

        private void enterTimedWait(TextTagParser.TextCue cue, double seconds) {
            this.waiting = true;
            this.waitingTimed = true;
            this.waitRemainingSeconds = seconds;
            this.activeWaitCue = cue;
            this.charAccumulator = 0.0;
        }

        private void clearWaitState() {
            this.waiting = false;
            this.waitingTimed = false;
            this.waitRemainingSeconds = 0.0;
            this.activeWaitCue = null;
        }

        private float resolveEffectiveCps(int charIndex) {
            if (charIndex >= 0 && charIndex < perCharCps.length && perCharCps[charIndex] >= 0.0f) {
                return perCharCps[charIndex];
            }
            return defaultCps;
        }

        /**
         * Returns {@code true} if paused at a {@code {w}}, {@code {w=t}}, {@code {p}}, or {@code {p=t}} cue.
         *
         * @return {@code true} if paused at a {@code {w}}, {@code {w=t}}, {@code {p}}, or {@code {p=t}} cue
         */
        public boolean isWaiting() {
            return waiting;
        }

        /**
         * Returns {@code true} if currently paused on a timed wait cue.
         *
         * @return {@code true} if currently paused on a timed wait cue
         */
        public boolean isTimedWait() {
            return waiting && waitingTimed;
        }

        /**
         * Returns remaining seconds on the active timed wait, or {@code 0.0}.
         *
         * @return remaining seconds on the active timed wait, or {@code 0.0}
         */
        public double getWaitRemainingSeconds() {
            return waitingTimed ? Math.max(0.0, waitRemainingSeconds) : 0.0;
        }

        /**
         * Returns currently active wait cue, or {@code null}.
         *
         * @return currently active wait cue, or {@code null}
         */
        public TextTagParser.TextCue getActiveWaitCue() {
            return activeWaitCue;
        }

        /**
         * Returns {@code true} if all characters are visible and no pending wait cues remain.
         *
         * @return {@code true} if all characters are visible and no pending wait cues remain
         */
        public boolean isFinished() {
            return !waiting && visibleCharCount >= totalCharCount && nextCueIndex >= richText.cues().size();
        }

        /**
         * Returns number of characters currently revealed in {@link TextTagParser.ParsedRichText#plainText()}.
         *
         * @return number of characters currently revealed in {@link TextTagParser.ParsedRichText#plainText()}
         */
        public int getVisibleCharCount() {
            return revealUnit.snap(richText.plainText(), visibleCharCount);
        }

        /**
         * Returns total character count in {@link TextTagParser.ParsedRichText#plainText()}.
         *
         * @return total character count in {@link TextTagParser.ParsedRichText#plainText()}
         */
        public int getTotalCharCount() {
            return totalCharCount;
        }

        /**
         * Returns {@code true} if the parsed rich text contained {@code {nw}}.
         *
         * @return {@code true} if the parsed rich text contained {@code {nw}}
         */
        public boolean hasNoWait() {
            return richText.hasNoWait();
        }

        /**
         * Returns {@code true} if finished and {@code {nw}} requests immediate auto-advance.
         *
         * @return {@code true} if finished and {@code {nw}} requests immediate auto-advance
         */
        public boolean shouldAutoAdvance() {
            return isFinished() && richText.hasNoWait();
        }

        /**
         * Returns configured default CPS speed.
         *
         * @return configured default CPS speed
         */
        public float getDefaultCps() {
            return defaultCps;
        }

        /**
         * Updates the default CPS speed used when no local {@code {cps=...}} tag overrides it.
         *
         * @param defaultCps characters per second ({@code <= 0} means instant)
         */
        public void setDefaultCps(float defaultCps) {
            this.defaultCps = defaultCps;
        }
    }

    private final TextTagParser.ParsedRichText richText;
    private final float maxWidth;
    private final float baseFontSize;
    private final float lineSpacing;
    private final float[] baseColorRgba;

    private final List<GlyphQuad> glyphQuads;
    private final List<LineDecoration> decorations;
    private final List<RubyLayout> rubyLayouts;
    private final List<InlineImageLayout> inlineImages;
    private final List<HyperlinkHitbox> hyperlinkHitboxes;
    private final List<TextLine> lines;
    private final float totalWidth;
    private final float totalHeight;

    private float fadeFrom;
    private float fadeTo;
    private float leadFrom;
    private float leadTo;
    private float shadowOffsetX = DEFAULT_SHADOW_OFFSET;
    private float shadowOffsetY = DEFAULT_SHADOW_OFFSET;
    private float[] shadowColorRgba = SceneNode.parseHexRgba(DEFAULT_SHADOW_HEX);
    private float outlineThickness = 0.0f;
    private RevealEffect revealEffect = RevealEffect.NONE;
    private TextStylePreset preset;
    private java.util.function.IntToDoubleFunction revealProgress;
    private float[] outlineColorRgba = new float[]{0.0f, 0.0f, 0.0f, 1.0f};

    /**
     * Lays out and word-wraps {@code richText} using {@code fontManager}.
     *
     * @param richText     parsed rich text model
     * @param fontManager  font atlas provider and accessibility settings
     * @param maxWidth     maximum line width in pixels ({@code <= 0} or {@code Infinite} disables wrapping)
     * @param baseFontSize base pixel font size ({@code > 0})
     * @param lineSpacing  line height multiplier ({@code > 0}, e.g. {@code 1.2f})
     * @param baseColorHex default hex color (e.g. {@code "#f0f6fc"}), or {@code null} for white
     * @param uploadGl     whether requested font atlases should be uploaded to OpenGL
     */
    public StyledTextLayout(
            TextTagParser.ParsedRichText richText,
            FontManager fontManager,
            float maxWidth,
            float baseFontSize,
            float lineSpacing,
            String baseColorHex,
            boolean uploadGl
    ) {
        this.richText = Objects.requireNonNull(richText, "richText must not be null");
        Objects.requireNonNull(fontManager, "fontManager must not be null");
        if (!Float.isFinite(baseFontSize) || baseFontSize <= 0.0f) {
            throw new IllegalArgumentException("baseFontSize must be finite and > 0, got " + baseFontSize);
        }
        this.maxWidth = (maxWidth > 0.0f && Float.isFinite(maxWidth)) ? maxWidth : Float.POSITIVE_INFINITY;
        this.baseFontSize = baseFontSize;
        this.lineSpacing = (lineSpacing > 0.0f && Float.isFinite(lineSpacing)) ? lineSpacing : 1.0f;
        this.baseColorRgba = (baseColorHex != null && !baseColorHex.isBlank())
                ? SceneNode.parseHexRgba(baseColorHex)
                : new float[]{1.0f, 1.0f, 1.0f, 1.0f};

        LayoutBuilder builder = new LayoutBuilder(
                richText,
                fontManager,
                this.maxWidth,
                this.baseFontSize,
                this.lineSpacing,
                this.baseColorRgba,
                uploadGl
        );
        long started = System.nanoTime();
        builder.build();
        TextPerfStats.shaping(System.nanoTime() - started - builder.breakingNanos);
        TextPerfStats.breaking(builder.breakingNanos);

        this.glyphQuads = Collections.unmodifiableList(builder.glyphQuads);
        this.decorations = Collections.unmodifiableList(builder.decorations);
        this.rubyLayouts = Collections.unmodifiableList(builder.rubyLayouts);
        this.inlineImages = Collections.unmodifiableList(builder.inlineImages);
        this.hyperlinkHitboxes = Collections.unmodifiableList(builder.hyperlinkHitboxes);
        this.lines = Collections.unmodifiableList(builder.lines);
        this.totalWidth = builder.totalWidth;
        this.totalHeight = builder.totalHeight;
    }

    /**
     * Convenience factory delegating to {@link #StyledTextLayout}.
     *
     * @param richText     parsed rich text model
     * @param fontManager  font atlas provider
     * @param maxWidth     maximum line width in pixels
     * @param baseFontSize base pixel font size
     * @param lineSpacing  line height multiplier
     * @param baseColorHex default hex color
     * @param uploadGl     whether to upload atlases to OpenGL
     * @return computed {@link StyledTextLayout}
     */
    public static StyledTextLayout layout(
            TextTagParser.ParsedRichText richText,
            FontManager fontManager,
            float maxWidth,
            float baseFontSize,
            float lineSpacing,
            String baseColorHex,
            boolean uploadGl
    ) {
        return new StyledTextLayout(richText, fontManager, maxWidth, baseFontSize, lineSpacing, baseColorHex, uploadGl);
    }

    /**
     * Configures drop-shadow rendering offset and color (set offsets to {@code 0} to disable).
     *
     * @param offsetX        horizontal shadow offset in pixels
     * @param offsetY        vertical shadow offset in pixels
     * @param shadowColorHex hex shadow color (e.g. {@code "#000000b3"})
     * @return {@code this} for fluent chaining
     */
    public StyledTextLayout setDropShadow(float offsetX, float offsetY, String shadowColorHex) {
        this.shadowOffsetX = offsetX;
        this.shadowOffsetY = offsetY;
        this.shadowColorRgba = shadowColorHex != null
                ? SceneNode.parseHexRgba(shadowColorHex)
                : new float[]{0.0f, 0.0f, 0.0f, 0.0f};
        return this;
    }

    /**
     * Wie neu erscheinende Zeichen einblenden ({@code #2781}).
     */
    public enum RevealEffect {
        /** Sofort da. */
        NONE,
        /** Tinte, die in die Form zieht. */
        INK,
        /** Anschlag einer Schreibmaschine. */
        STAMP,
        /** Davonstiebende Funken. */
        SPARKS
    }

    /**
     * Setzt den Einblende-Effekt.
     *
     * @param effect   Effekt
     * @param progress Fortschritt 0..1 je Zeichenindex
     * @return {@code this}
     */
    public StyledTextLayout setReveal(RevealEffect effect, java.util.function.IntToDoubleFunction progress) {
        this.revealEffect = effect == null ? RevealEffect.NONE : effect;
        this.revealProgress = progress;
        return this;
    }

    /**
     * Configures character outline rendering thickness and color (set {@code thickness <= 0} to disable).
     *
     * @param thickness       outline offset radius in pixels ({@code >= 0})
     * @param outlineColorHex hex outline color (e.g. {@code "#0d0e15"})
     * @return {@code this} for fluent chaining
     */
    public StyledTextLayout setOutline(float thickness, String outlineColorHex) {
        this.outlineThickness = Math.max(0.0f, thickness);
        this.outlineColorRgba = outlineColorHex != null
                ? SceneNode.parseHexRgba(outlineColorHex)
                : new float[]{0.0f, 0.0f, 0.0f, 1.0f};
        return this;
    }

    /**
     * Renders the complete layout (all characters visible at full opacity).
     *
     * @param pipeline           active 2D render pipeline
     * @param textureManager     texture manager for inline images (may be {@code null})
     * @param originX            top-left canvas X coordinate
     * @param originY            top-left canvas Y coordinate
     * @param elapsedTimeSeconds total elapsed animation clock in seconds
     */
    public void render(
            RenderPipeline2D pipeline,
            TextureManager textureManager,
            float originX,
            float originY,
            double elapsedTimeSeconds
    ) {
        render(pipeline, textureManager, originX, originY, elapsedTimeSeconds, Integer.MAX_VALUE, 1.0f);
    }

    /**
     * Renders visible glyphs, drop shadows/outlines, decorations, Furigana, and inline images
     * through {@link RenderPipeline2D}, applying real-time {@code {wave}}, {@code {jitter}}, and
     * {@code {gradient}} effects.
     *
     * @param pipeline           initialized 2D render pipeline
     * @param textureManager     texture manager for {@code {image=...}} inline icons (may be {@code null})
     * @param originX            top-left X origin on the logical canvas
     * @param originY            top-left Y origin on the logical canvas
     * @param elapsedTimeSeconds elapsed animation time in seconds for {@code {wave}} / {@code {jitter}}
     * @param visibleCharLimit   maximum visible character index ({@code < 0} reveals all characters)
     * @param globalAlpha        global opacity multiplier in {@code [0, 1]}
     */
    public void render(
            RenderPipeline2D pipeline,
            TextureManager textureManager,
            float originX,
            float originY,
            double elapsedTimeSeconds,
            int visibleCharLimit,
            float globalAlpha
    ) {
        if (pipeline == null || !pipeline.isInitialized()) {
            return;
        }
        float clampedGlobalAlpha = Math.clamp(globalAlpha, 0.0f, 1.0f);
        if (clampedGlobalAlpha <= 0.0f || visibleCharLimit == 0) {
            return;
        }
        int effectiveLimit = visibleCharLimit < 0 ? Integer.MAX_VALUE : visibleCharLimit;
        long started = System.nanoTime();

        for (GlyphQuad quad : glyphQuads) {
            if (quad.charIndex() >= effectiveLimit) {
                continue;
            }
            renderGlyphQuad(pipeline, quad, originX, originY, elapsedTimeSeconds,
                    clampedGlobalAlpha * edgeFadeAlpha(quad.x() + quad.width() / 2));
        }

        for (RubyLayout ruby : rubyLayouts) {
            if (effectiveLimit <= ruby.startCharIndex()) {
                continue;
            }
            for (GlyphQuad rubyQuad : ruby.rubyQuads()) {
                renderGlyphQuad(pipeline, rubyQuad, originX, originY, elapsedTimeSeconds, clampedGlobalAlpha);
            }
        }

        for (LineDecoration dec : decorations) {
            if (effectiveLimit <= dec.startCharIndex()) {
                continue;
            }
            float visibleWidth = computeVisibleDecorationWidth(dec, effectiveLimit);
            if (visibleWidth <= 0.0f) {
                continue;
            }
            float[] color = dec.colorRgba();
            float effAlpha = color[3] * clampedGlobalAlpha;
            if (effAlpha <= 0.0f) {
                continue;
            }
            if ((shadowOffsetX != 0.0f || shadowOffsetY != 0.0f) && shadowColorRgba[3] > 0.0f) {
                pipeline.drawRect(
                        originX + dec.x() + shadowOffsetX,
                        originY + dec.y() + shadowOffsetY,
                        visibleWidth,
                        dec.thickness(),
                        shadowColorRgba[0],
                        shadowColorRgba[1],
                        shadowColorRgba[2],
                        shadowColorRgba[3] * effAlpha
                );
            }
            if (dec.kind() == DecorationKind.WAVY_UNDERLINE) {
                for (Rect2f part : waveSegments(visibleWidth, dec.thickness())) {
                    pipeline.drawRect(originX + dec.x() + part.x(), originY + dec.y() + part.y(), part.width(),
                            part.height(), color[0], color[1], color[2], effAlpha);
                }
                continue;
            }
            pipeline.drawRect(
                    originX + dec.x(),
                    originY + dec.y(),
                    visibleWidth,
                    dec.thickness(),
                    color[0],
                    color[1],
                    color[2],
                    effAlpha
            );
        }

        if (textureManager != null) {
            for (InlineImageLayout img : inlineImages) {
                if (effectiveLimit <= img.charIndex()) {
                    continue;
                }
                Texture tex = textureManager.loadTexture(img.imagePath());
                if (tex == null || tex.getTextureId() == 0) {
                    continue;
                }
                float texAspect = tex.getWidth() / (float) tex.getHeight();
                float boxAspect = img.width() / img.height();
                float drawW = img.width();
                float drawH = img.height();
                if (texAspect > boxAspect) {
                    drawH = drawW / texAspect;
                } else {
                    drawW = drawH * texAspect;
                }
                float drawX = originX + img.x() + (img.width() - drawW) * 0.5f;
                float drawY = originY + img.y() + (img.height() - drawH) * 0.5f;
                float imgAlpha = Math.clamp(img.alpha() * clampedGlobalAlpha, 0.0f, 1.0f);
                if (imgAlpha > 0.0f) {
                    pipeline.drawTexturedQuad(
                            tex.getTextureId(),
                            drawX,
                            drawY,
                            drawW,
                            drawH,
                            FULL_UV_RECT,
                            new float[]{1.0f, 1.0f, 1.0f, imgAlpha},
                            ColorMatrix4f.identity()
                    );
                }
            }
        }
        TextPerfStats.raster(System.nanoTime() - started);
    }

    /**
     * Blendet Glyphen zum Rand hin aus ({@code #2708}): voll bis {@code from}, unsichtbar ab {@code to}.
     * Liegt {@code to} links von {@code from}, geht der Verlauf nach links. Gleiche Werte schalten ihn ab.
     *
     * @param from x im Layout, ab dem ausgeblendet wird
     * @param to   x im Layout, ab dem nichts mehr zu sehen ist
     */
    public void setEdgeFade(float from, float to) {
        this.fadeFrom = from;
        this.fadeTo = to;
    }

    /**
     * Zweiter Verlauf am linken Rand, für Laufschrift ({@code #2783}). Gleiche Werte schalten ihn ab.
     *
     * @param from x im Layout, links davon ist nichts zu sehen
     * @param to x im Layout, ab dem alles zu sehen ist
     */
    public void setLeftFade(float from, float to) {
        this.leadFrom = from;
        this.leadTo = to;
    }

    /**
     * Deckkraft des Randverlaufs.
     *
     * @param x Mitte einer Glyphe im Layout
     * @return Faktor von 0 bis 1
     */
    public float edgeFadeAlpha(float x) {
        float right = fadeFrom == fadeTo ? 1.0f : Math.clamp((fadeTo - x) / (fadeTo - fadeFrom), 0.0f, 1.0f);
        return leadFrom == leadTo ? right : right * Math.clamp((x - leadFrom) / (leadTo - leadFrom), 0.0f, 1.0f);
    }

    /**
     * Versatz durch {@code {wave}} und {@code {jitter}}. Akzente und andere kombinierende Zeichen bewegen sich wie
     * ihr Grundzeichen ({@code #2717}).
     */
    static float[] animationOffset(String text, int charIndex, boolean wave, boolean jitter, float sizePx,
                                   double elapsedTimeSeconds) {
        int base = Math.min(charIndex, text.length() - 1);
        while (base > 0 && isAttached(text.charAt(base))) {
            base--;
        }
        float dx = 0.0f;
        float dy = 0.0f;
        if (wave) {
            float amp = Math.max(2.0f, sizePx * 0.14f);
            dy += (float) Math.sin(elapsedTimeSeconds * 5.0 + base * 0.65) * amp;
        }
        if (jitter) {
            float amp = Math.max(1.0f, sizePx * 0.06f);
            double phase = Math.floor(elapsedTimeSeconds * 45.0);
            dx += (float) Math.sin(phase * 12.9898 + base * 78.233) * amp;
            dy += (float) Math.cos(phase * 93.9898 + base * 37.719) * amp;
        }
        return new float[] {dx, dy};
    }

    private static boolean isThaiLaoTone(int cp) {
        return cp >= 0x0E48 && cp <= 0x0E4C || cp >= 0x0EC8 && cp <= 0x0ECC;
    }

    private static boolean isThaiLaoUpperVowel(int cp) {
        return cp == 0x0E31 || cp >= 0x0E34 && cp <= 0x0E37 || cp == 0x0E47 || cp == 0x0E4D
                || cp == 0x0EB1 || cp >= 0x0EB4 && cp <= 0x0EB7 || cp == 0x0EBB || cp == 0x0ECD;
    }

    private static boolean isAttached(char c) {
        int type = Character.getType(c);
        return type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK || c == '\u200D';
    }

    /**
     * Sinuswelle als 1 px breite Säulen; die Höhe wächst mit der Steigung, damit der Strich quer zur Kurve gleich
     * dick bleibt ({@code #2722}). Periode und Ausschlag hängen nur an der Strichstärke.
     */
    static List<Rect2f> waveSegments(float width, float thickness) {
        double period = thickness * 6.0;
        double amplitude = thickness;
        double k = 2.0 * Math.PI / period;
        List<Rect2f> parts = new ArrayList<>();
        for (float x = 0.0f; x < width; x += 1.0f) {
            float step = Math.min(1.0f, width - x);
            double at = x + step / 2.0;
            double slope = amplitude * k * Math.cos(k * at);
            float height = (float) (thickness * Math.sqrt(1.0 + slope * slope));
            parts.add(new Rect2f(x, (float) (amplitude * Math.sin(k * at)) - height / 2.0f + thickness / 2.0f,
                    step, height));
        }
        return parts;
    }

    private void renderGlyphQuad(
            RenderPipeline2D pipeline,
            GlyphQuad quad,
            float originX,
            float originY,
            double elapsedTimeSeconds,
            float globalAlpha
    ) {
        if (quad.width() <= 0.0f || quad.height() <= 0.0f) {
            return;
        }
        FontAtlas atlas = quad.atlas();
        if (atlas.getGlTextureId() == 0) {
            atlas.uploadToOpenGl();
        }
        int texId = atlas.getGlTextureId();
        if (texId == 0) {
            return;
        }

        quad = current(quad);

        float[] offset = animationOffset(richText.plainText(), quad.charIndex(), quad.wave(), quad.jitter(),
                quad.effectiveSizePx(), elapsedTimeSeconds);
        float dx = offset[0];
        float dy = offset[1];

        float baseX = originX + quad.x() + dx;
        float baseY = originY + quad.y() + dy;
        float[] fg = quad.colorRgba();
        fg[3] *= globalAlpha;
        if (fg[3] <= 0.0f) {
            return;
        }

        if (preset != null) {
            drawPreset(pipeline, atlas, texId, baseX, baseY, quad, fg, globalAlpha);
            return;
        }

        if (outlineThickness > 0.0f && outlineColorRgba[3] > 0.0f) {
            float[] outColor = new float[]{
                    outlineColorRgba[0],
                    outlineColorRgba[1],
                    outlineColorRgba[2],
                    outlineColorRgba[3] * fg[3]
            };
            float d = Math.clamp(outlineThickness, 0.5f, 3.0f);
            float diag = d * 0.70710677f;
            drawStyledGlyph(pipeline, texId, baseX - d, baseY, quad, outColor);
            drawStyledGlyph(pipeline, texId, baseX + d, baseY, quad, outColor);
            drawStyledGlyph(pipeline, texId, baseX, baseY - d, quad, outColor);
            drawStyledGlyph(pipeline, texId, baseX, baseY + d, quad, outColor);
            drawStyledGlyph(pipeline, texId, baseX - diag, baseY - diag, quad, outColor);
            drawStyledGlyph(pipeline, texId, baseX + diag, baseY - diag, quad, outColor);
            drawStyledGlyph(pipeline, texId, baseX - diag, baseY + diag, quad, outColor);
            drawStyledGlyph(pipeline, texId, baseX + diag, baseY + diag, quad, outColor);
        }

        if ((shadowOffsetX != 0.0f || shadowOffsetY != 0.0f) && shadowColorRgba[3] > 0.0f) {
            float[] shColor = new float[]{
                    shadowColorRgba[0],
                    shadowColorRgba[1],
                    shadowColorRgba[2],
                    shadowColorRgba[3] * fg[3]
            };
            drawStyledGlyph(pipeline, texId, baseX + shadowOffsetX, baseY + shadowOffsetY, quad, shColor);
        }

        float progress = revealEffect == RevealEffect.NONE || revealProgress == null ? 1.0f
                : Math.clamp((float) revealProgress.applyAsDouble(quad.charIndex()), 0.0f, 1.0f);
        if (progress >= 1.0f) {
            drawStyledGlyph(pipeline, texId, baseX, baseY, quad, fg);
        } else {
            drawRevealed(pipeline, texId, baseX, baseY, quad, fg, progress);
        }
    }

    private void drawPreset(RenderPipeline2D pipeline, FontAtlas atlas, int texId, float x, float y, GlyphQuad quad,
            float[] fg, float globalAlpha) {
        for (TextStylePreset.Shadow shadow : preset.shadows()) {
            drawStyledGlyph(pipeline, texId, x + shadow.dx(), y + shadow.dy(), quad, faded(shadow.color(), fg[3]));
        }
        if (preset.outlineWidth() > 0.0f) {
            float[] color = faded(preset.outlineColor(), fg[3]);
            // Ringe im Abstand von höchstens 1,5 px, damit auch dicke Konturen geschlossen bleiben.
            int rings = (int) Math.ceil(preset.outlineWidth() / 1.5f);
            for (int ring = 1; ring <= rings; ring++) {
                float d = preset.outlineWidth() * ring / rings;
                int steps = Math.max(8, (int) (d * 4));
                for (int i = 0; i < steps; i++) {
                    double angle = 2 * Math.PI * i / steps;
                    drawStyledGlyph(pipeline, texId, x + d * (float) Math.cos(angle), y + d * (float) Math.sin(angle),
                            quad, color);
                }
            }
        }
        float[] fill = fg;
        if (preset.gradient() != null && totalWidth > 0.0f) {
            float t = Math.clamp((quad.x() + quad.width() / 2) / totalWidth, 0.0f, 1.0f);
            float[] from = preset.gradient()[0];
            float[] to = preset.gradient()[1];
            fill = new float[] {from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t,
                from[2] + (to[2] - from[2]) * t, fg[3] * globalAlpha};
        }
        drawStyledGlyph(pipeline, texId, x, y, quad, fill);
        if (preset.glowWidth() > 0) {
            drawStyledGlyph(pipeline, atlas.innerEdgeTexture(preset.glowWidth()), x, y, quad,
                    faded(preset.glowColor(), fg[3]));
        }
    }

    private static float[] faded(float[] color, float alpha) {
        return new float[] {color[0], color[1], color[2], color[3] * alpha};
    }

    /**
     * Legt einen Textstil über die Glyphen; er ersetzt Schatten und Kontur.
     *
     * @param value Stil oder {@code null}
     * @return {@code this}
     */
    public StyledTextLayout setStylePreset(TextStylePreset value) {
        this.preset = value;
        return this;
    }

    /**
     * Wächst der Atlas nach dem Bau eines Layouts (viele CJK-Zeichen), verschieben sich die Texturkoordinaten; das
     * Quad holt sie darum beim Zeichnen ({@code #2756}).
     */
    private static GlyphQuad current(GlyphQuad quad) {
        FontAtlas.GlyphMetrics gm = quad.atlas().getGlyph(quad.codepoint());
        Rect2f uv = quad.uvRect();
        if (gm.u0() == uv.x() && gm.v0() == uv.y()) {
            return quad;
        }
        return new GlyphQuad(quad.atlas(), quad.codepoint(), quad.charIndex(), quad.lineIndex(), quad.x(), quad.y(),
                quad.width(), quad.height(), quad.advance(), quad.baselineY(), quad.effectiveSizePx(),
                new Rect2f(gm.u0(), gm.v0(), gm.u1() - gm.u0(), gm.v1() - gm.v0()), quad.colorRgba(), quad.bold(),
                quad.italic(), quad.smallCaps(), quad.wave(), quad.jitter(), quad.hasGradient());
    }

    /** Einblende-Effekt: nur zusätzliche Quads derselben Atlas-Textur, also kein weiterer Draw-Call. */
    private void drawRevealed(RenderPipeline2D pipeline, int texId, float x, float y, GlyphQuad quad, float[] fg,
            float p) {
        float rest = 1.0f - p;
        float size = quad.effectiveSizePx();
        switch (revealEffect) {
            case INK -> {
                float[] bleed = {fg[0], fg[1], fg[2], fg[3] * rest * 0.4f};
                float radius = rest * size * 0.12f;
                drawStyledGlyph(pipeline, texId, x - radius, y, quad, bleed);
                drawStyledGlyph(pipeline, texId, x + radius, y, quad, bleed);
                drawStyledGlyph(pipeline, texId, x, y - radius, quad, bleed);
                drawStyledGlyph(pipeline, texId, x, y + radius, quad, bleed);
                drawStyledGlyph(pipeline, texId, x, y, quad, new float[] {fg[0], fg[1], fg[2], fg[3] * p});
            }
            case STAMP -> {
                float scale = 1.0f + rest * rest * 0.6f;
                float w = quad.width() * scale;
                float h = quad.height() * scale;
                pipeline.drawTexturedQuad(texId, x - (w - quad.width()) / 2, y - (h - quad.height()) / 2, w, h,
                        quad.uvRect(), fg, ColorMatrix4f.identity());
            }
            case SPARKS -> {
                drawStyledGlyph(pipeline, texId, x, y, quad, fg);
                float[] spark = {1.0f, 0.75f * fg[3], 0.25f * fg[3], fg[3] * rest};
                float reach = p * size * 0.7f;
                float small = quad.width() * 0.25f;
                for (int i = 0; i < 4; i++) {
                    pipeline.drawTexturedQuad(texId, x + quad.width() / 2 + (i < 2 ? -reach : reach),
                            y + quad.height() / 2 + (i % 2 == 0 ? -reach : reach), small, quad.height() * 0.25f,
                            quad.uvRect(), spark, ColorMatrix4f.identity());
                }
            }
            case NONE -> drawStyledGlyph(pipeline, texId, x, y, quad, fg);
        }
    }

    private static void drawStyledGlyph(
            RenderPipeline2D pipeline,
            int texId,
            float x,
            float y,
            GlyphQuad quad,
            float[] tintRgba
    ) {
        if (quad.smallCaps()) {
            drawWeighted(pipeline, x, y, quad, tintRgba);
        } else {
            drawSinglePassGlyph(pipeline, texId, x, y, quad, tintRgba);
        }
        if (quad.bold()) {
            float boldDx = Math.max(0.75f, quad.effectiveSizePx() * BOLD_OFFSET_FACTOR);
            drawSinglePassGlyph(pipeline, texId, x + boldDx, y, quad, tintRgba);
        }
    }

    /**
     * Synthetisches Kapitälchen ({@code #2719}): Verkleinern macht die Striche um 0,78 dünner. Gezeichnet wird aus
     * einer um genau diesen Betrag verbreiterten Deckung; der Quad wächst dafür um ein Texel.
     */
    private static void drawWeighted(RenderPipeline2D pipeline, float x, float y, GlyphQuad quad, float[] tintRgba) {
        FontAtlas atlas = quad.atlas();
        int texture = atlas.emboldenedTexture(atlas.stemWidth() * (1.0f / SMALL_CAPS_SCALE - 1.0f));
        Rect2f uv = quad.uvRect();
        float texelU = 1.0f / atlas.getAtlasWidth();
        float texelV = 1.0f / atlas.getAtlasHeight();
        float w = quad.width() * (uv.width() + texelU) / uv.width();
        float h = quad.height() * (uv.height() + texelV) / uv.height();
        pipeline.drawTexturedQuad(texture, x + (quad.italic() ? quad.height() * ITALIC_SKEW_FACTOR / 2 : 0.0f), y, w,
                h, new Rect2f(uv.x(), uv.y(), uv.width() + texelU, uv.height() + texelV), tintRgba,
                ColorMatrix4f.identity());
    }

    private static void drawSinglePassGlyph(
            RenderPipeline2D pipeline,
            int texId,
            float x,
            float y,
            GlyphQuad quad,
            float[] tintRgba
    ) {
        if (!quad.italic()) {
            pipeline.drawTexturedQuad(
                    texId,
                    x,
                    y,
                    quad.width(),
                    quad.height(),
                    quad.uvRect(),
                    tintRgba,
                    ColorMatrix4f.identity()
            );
            return;
        }

        // Etwa 2 px je Streifen, sonst zeigt die schräge Kante bei großer Schrift Stufen (#2719).
        int slices = Math.max(4, Math.round(quad.height() / 2.0f));
        float skewTotal = quad.height() * ITALIC_SKEW_FACTOR;
        float sliceH = quad.height() / slices;
        Rect2f uv = quad.uvRect();
        float sliceVh = uv.height() / slices;
        for (int s = 0; s < slices; s++) {
            float tTop = s / (float) slices;
            float skewOffset = skewTotal * (1.0f - tTop - (0.5f / slices));
            float sy = y + s * sliceH;
            float sh = (s == slices - 1) ? (quad.height() - s * sliceH) : sliceH;
            float sv = uv.y() + s * sliceVh;
            float svh = (s == slices - 1) ? (uv.height() - s * sliceVh) : sliceVh;
            pipeline.drawTexturedQuad(
                    texId,
                    x + skewOffset,
                    sy,
                    quad.width(),
                    sh,
                    new Rect2f(uv.x(), sv, uv.width(), svh),
                    tintRgba,
                    ColorMatrix4f.identity()
            );
        }
    }

    private float computeVisibleDecorationWidth(LineDecoration dec, int effectiveLimit) {
        if (effectiveLimit >= dec.endCharIndex()) {
            return dec.width();
        }
        float maxRight = dec.x();
        for (GlyphQuad quad : glyphQuads) {
            int idx = quad.charIndex();
            if (quad.lineIndex() == dec.lineIndex()
                    && idx >= dec.startCharIndex()
                    && idx < effectiveLimit) {
                float right = quad.x() + quad.advance();
                if (right > maxRight) {
                    maxRight = right;
                }
            }
        }
        for (InlineImageLayout img : inlineImages) {
            int idx = img.charIndex();
            if (img.lineIndex() == dec.lineIndex()
                    && idx >= dec.startCharIndex()
                    && idx < effectiveLimit) {
                float right = img.x() + img.width();
                if (right > maxRight) {
                    maxRight = right;
                }
            }
        }
        return Math.max(0.0f, Math.min(dec.width(), maxRight - dec.x()));
    }

    /**
     * Tests whether a point in layout-local coordinates hits any hyperlink hitbox.
     *
     * @param localX X coordinate relative to layout origin
     * @param localY Y coordinate relative to layout origin
     * @return matching hyperlink target string, or empty if no link was hit
     */
    public Optional<String> hitTestHyperlink(float localX, float localY) {
        for (HyperlinkHitbox hitbox : hyperlinkHitboxes) {
            if (hitbox.bounds().contains(localX, localY)) {
                return Optional.of(hitbox.actionTarget());
            }
        }
        return Optional.empty();
    }

    /**
     * Tests whether a canvas point hits any hyperlink hitbox given layout origin {@code (originX, originY)}.
     *
     * @param canvasX X coordinate in logical canvas space
     * @param canvasY Y coordinate in logical canvas space
     * @param originX layout top-left X in logical canvas space
     * @param originY layout top-left Y in logical canvas space
     * @return matching hyperlink target string, or empty if no link was hit
     */
    public Optional<String> hitTestHyperlink(float canvasX, float canvasY, float originX, float originY) {
        return hitTestHyperlink(canvasX - originX, canvasY - originY);
    }

    /**
     * Returns source {@link TextTagParser.ParsedRichText}.
     *
     * @return source {@link TextTagParser.ParsedRichText}
     */
    public TextTagParser.ParsedRichText getRichText() {
        return richText;
    }

    /**
     * Returns configured maximum wrapping width ({@link Float#POSITIVE_INFINITY} if unwrapped).
     *
     * @return configured maximum wrapping width ({@link Float#POSITIVE_INFINITY} if unwrapped)
     */
    public float getMaxWidth() {
        return maxWidth;
    }

    /**
     * Returns configured unscaled base font size.
     *
     * @return configured unscaled base font size
     */
    public float getBaseFontSize() {
        return baseFontSize;
    }

    /**
     * Returns configured line spacing multiplier.
     *
     * @return configured line spacing multiplier
     */
    public float getLineSpacing() {
        return lineSpacing;
    }

    /**
     * Returns immutable list of all positioned glyph quads.
     *
     * @return immutable list of all positioned glyph quads
     */
    public List<GlyphQuad> getGlyphQuads() {
        return glyphQuads;
    }

    /**
     * Returns immutable list of all underline/strikethrough line decorations.
     *
     * @return immutable list of all underline/strikethrough line decorations
     */
    public List<LineDecoration> getDecorations() {
        return decorations;
    }

    /**
     * Returns immutable list of all Furigana {@link RubyLayout}s.
     *
     * @return immutable list of all Furigana {@link RubyLayout}s
     */
    public List<RubyLayout> getRubyLayouts() {
        return rubyLayouts;
    }

    /**
     * Returns immutable list of all positioned {@link InlineImageLayout}s.
     *
     * @return immutable list of all positioned {@link InlineImageLayout}s
     */
    public List<InlineImageLayout> getInlineImages() {
        return inlineImages;
    }

    /**
     * Returns immutable list of clickable {@link HyperlinkHitbox} bounds.
     *
     * @return immutable list of clickable {@link HyperlinkHitbox} bounds
     */
    public List<HyperlinkHitbox> getHyperlinkHitboxes() {
        return hyperlinkHitboxes;
    }

    /**
     * Returns immutable list of wrapped {@link TextLine} metrics.
     *
     * @return immutable list of wrapped {@link TextLine} metrics
     */
    public List<TextLine> getLines() {
        return lines;
    }

    /**
     * Returns number of wrapped lines.
     *
     * @return number of wrapped lines
     */
    public int getLineCount() {
        return lines.size();
    }

    /**
     * Returns widest wrapped line width in pixels.
     *
     * @return widest wrapped line width in pixels
     */
    public float getTotalWidth() {
        return totalWidth;
    }

    /**
     * Returns total vertical layout height in pixels.
     *
     * @return total vertical layout height in pixels
     */
    public float getTotalHeight() {
        return totalHeight;
    }

    /**
     * Returns configured drop shadow horizontal offset.
     *
     * @return configured drop shadow horizontal offset
     */
    public float getShadowOffsetX() {
        return shadowOffsetX;
    }

    /**
     * Returns configured drop shadow vertical offset.
     *
     * @return configured drop shadow vertical offset
     */
    public float getShadowOffsetY() {
        return shadowOffsetY;
    }

    /**
     * Returns configured outline radius in pixels.
     *
     * @return configured outline radius in pixels
     */
    public float getOutlineThickness() {
        return outlineThickness;
    }

    // -------------------------------------------------------------------------
    // Internal layout builder
    // -------------------------------------------------------------------------

    private record StyledChar(
            int codepoint,
            int charIndex,
            TextTagParser.TextStyle style,
            float[] resolvedColorRgba,
            boolean hasGradient
    ) {
    }

    private sealed interface LayoutAtom permits WordAtom, SpaceAtom, NewlineAtom, RubyAtom,
            ImageAtom, WarichuAtom {
        float width();
    }

    private record WordAtom(List<StyledChar> chars, float width) implements LayoutAtom {
    }

    private record SpaceAtom(StyledChar ch, float width) implements LayoutAtom {
    }

    private record NewlineAtom(int charIndex, TextTagParser.TextStyle style) implements LayoutAtom {
        @Override
        public float width() {
            return 0.0f;
        }
    }

    private record RubyAtom(
            List<StyledChar> baseChars,
            String rubyText,
            float baseWidth,
            float rubyWidth,
            float rubyFontSize,
            FontAtlas rubyAtlas,
            float totalWidth,
            float leftHang,
            float rightHang
    ) implements LayoutAtom {
        @Override
        public float width() {
            return totalWidth;
        }
    }

    /** Anmerkung in zwei halbhohen Zeilen ({@code #2658}); {@code split} Zeichen stehen oben. */
    private record WarichuAtom(List<StyledChar> chars, int split, float width) implements LayoutAtom {
    }

    private record ImageAtom(
            String imagePath,
            int charIndex,
            float width,
            float height,
            float alpha
    ) implements LayoutAtom {
    }

    private static final class LayoutBuilder {
        private final TextTagParser.ParsedRichText richText;
        private final FontManager fontManager;
        private final float maxWidth;
        private final float baseFontSize;
        private final float lineSpacing;
        private final float[] baseColorRgba;
        private final boolean uploadGl;

        final List<GlyphQuad> glyphQuads = new ArrayList<>();
        final List<LineDecoration> decorations = new ArrayList<>();
        final List<RubyLayout> rubyLayouts = new ArrayList<>();
        final List<InlineImageLayout> inlineImages = new ArrayList<>();
        final List<HyperlinkHitbox> hyperlinkHitboxes = new ArrayList<>();
        final List<TextLine> lines = new ArrayList<>();

        float totalWidth = 0.0f;
        float totalHeight = 0.0f;

        /** Initiale ({@code #2668}): Zeilenzahl, eingerückte Breite und das Zeichen; {@code 0} ohne. */
        private int dropLines;
        private float dropWidth;
        private StyledChar dropChar;

        /** Geformte Zeichen je Index ({@code #1883}); {@code null} ohne RTL-Zeichen. */
        private final char[] bidiGlyphs;

        LayoutBuilder(
                TextTagParser.ParsedRichText richText,
                FontManager fontManager,
                float maxWidth,
                float baseFontSize,
                float lineSpacing,
                float[] baseColorRgba,
                boolean uploadGl
        ) {
            this.richText = richText;
            this.fontManager = fontManager;
            this.maxWidth = maxWidth;
            this.baseFontSize = baseFontSize;
            this.lineSpacing = lineSpacing;
            this.baseColorRgba = baseColorRgba;
            this.uploadGl = uploadGl;
            String plain = richText.plainText();
            this.bidiGlyphs = Bidi.requiresBidi(plain.toCharArray(), 0, plain.length())
                    ? BiDiRtlTextEngine.glyphs(plain) : null;
        }

        private long breakingNanos;

        void build() {
            List<LayoutAtom> atoms = buildAtoms();
            placeDropCap();
            long breakStart = System.nanoTime();
            List<List<LayoutAtom>> wrappedLines = wrapAtoms(atoms);
            breakingNanos += System.nanoTime() - breakStart;
            positionLines(wrappedLines);
        }

        private List<LayoutAtom> buildAtoms() {
            List<TextTagParser.TextSpan> spans = richText.spans();
            int totalChars = richText.plainText().length();
            float[][] gradientColors = resolvePerCharGradientColors(spans, totalChars);

            List<LayoutAtom> atoms = new ArrayList<>();
            List<StyledChar> currentWord = new ArrayList<>();
            int globalCharIdx = 0;

            int spanIdx = 0;
            while (spanIdx < spans.size()) {
                TextTagParser.TextSpan span = spans.get(spanIdx);

                if (span.inlineImagePath() != null) {
                    flushWord(atoms, currentWord);
                    float effSize = fontManager.scaleFontSize(span.style().resolveFontSize(baseFontSize));
                    float imgSize = Math.max(8.0f, effSize * 1.10f);
                    atoms.add(new ImageAtom(
                            span.inlineImagePath(),
                            globalCharIdx,
                            imgSize,
                            imgSize,
                            span.style().alpha()
                    ));
                    globalCharIdx += span.text().length();
                    spanIdx++;
                    continue;
                }

                if (span.rubyReading() != null && span.rubyReading().startsWith(TextTagParser.DROPCAP_MARK)) {
                    if (globalCharIdx == 0) {
                        dropLines = span.rubyReading().charAt(TextTagParser.DROPCAP_MARK.length()) - '0';
                    }
                    spanIdx++;
                    continue;
                }

                if (TextTagParser.WARICHU_MARK.equals(span.rubyReading())) {
                    flushWord(atoms, currentWord);
                    List<StyledChar> small = new ArrayList<>();
                    while (spanIdx < spans.size()
                            && TextTagParser.WARICHU_MARK.equals(spans.get(spanIdx).rubyReading())) {
                        TextTagParser.TextSpan part = spans.get(spanIdx++);
                        TextTagParser.TextStyle half = halved(part.style());
                        for (int cp : part.text().codePoints().toArray()) {
                            small.add(makeStyledChar(cp, globalCharIdx, half, gradientColors));
                            globalCharIdx += Character.charCount(cp);
                        }
                    }
                    int split = (small.size() + 1) / 2;
                    atoms.add(new WarichuAtom(small, split, Math.max(measureStyledCharsWidth(small.subList(0, split)),
                            measureStyledCharsWidth(small.subList(split, small.size())))));
                    continue;
                }

                if (span.rubyReading() != null && !span.rubyReading().isEmpty()) {
                    flushWord(atoms, currentWord);
                    String rubyReading = span.rubyReading();
                    List<StyledChar> rubyBaseChars = new ArrayList<>();
                    TextTagParser.TextStyle firstStyle = span.style();

                    // Betonungspunkte (#2657) bleiben je Zeichen getrennt, Lesungen werden zusammengefasst.
                    boolean emphasis = TextTagParser.EMPHASIS_MARKS.containsValue(rubyReading);
                    int first = spanIdx;
                    while (spanIdx < spans.size()
                            && (spanIdx == first || !emphasis)
                            && spans.get(spanIdx).inlineImagePath() == null
                            && rubyReading.equals(spans.get(spanIdx).rubyReading())) {
                        TextTagParser.TextSpan rSpan = spans.get(spanIdx);
                        String txt = rSpan.text();
                        for (int i = 0; i < txt.length(); ) {
                            int cp = txt.codePointAt(i);
                            int count = Character.charCount(cp);
                            rubyBaseChars.add(makeStyledChar(cp, globalCharIdx, rSpan.style(), gradientColors));
                            globalCharIdx += count;
                            i += count;
                        }
                        spanIdx++;
                    }

                    // Quer gesetzt stehen Marke und Doppellesung (#2655, #2712) als eine Zeile über der Basis.
                    rubyReading = rubyReading.replace(TextTagParser.KUNTEN_MARK, "").replace("|", " · ");
                    float baseW = measureStyledCharsWidth(rubyBaseChars);
                    float effBaseSize = fontManager.scaleFontSize(firstStyle.resolveFontSize(baseFontSize));
                    float rubySize = Math.max(6.0f, effBaseSize * RUBY_FONT_SCALE);
                    FontAtlas rubyAtlas = atlasFor(firstStyle.fontPath(), rubySize, rubyReading);
                    rubyAtlas.ensureCodepoints(rubyReading);
                    float extraK = firstStyle.kerning() + fontManager.getAccessibilityExtraKerning();
                    float rubyW = rubyAtlas.measureTextWidth(rubyReading, rubySize, extraK);
                    // Überbreite Lesung ragt über benachbarte Kana (#2656), höchstens ein Ruby-Geviert je Seite.
                    String plain = richText.plainText();
                    int from = rubyBaseChars.get(0).charIndex();
                    float hang = Math.min(rubySize, Math.max(0.0f, rubyW - baseW) * 0.5f);
                    float leftHang = from > 0 && from <= plain.length() && isKana(plain.codePointBefore(from))
                            ? hang : 0.0f;
                    float rightHang = globalCharIdx < plain.length() && isKana(plain.codePointAt(globalCharIdx))
                            ? hang : 0.0f;
                    float slotW = Math.max(baseW, rubyW - leftHang - rightHang);
                    atoms.add(new RubyAtom(rubyBaseChars, rubyReading, baseW, rubyW, rubySize, rubyAtlas, slotW,
                            leftHang, rightHang));
                    continue;
                }

                String text = span.text();
                boolean fraction = hasFeature(span.style(), TextTagParser.FRACTION_FEATURE);
                int slash = fraction ? text.indexOf('/') : -1;
                for (int i = 0; i < text.length(); ) {
                    int cp = text.codePointAt(i);
                    int count = Character.charCount(cp);
                    if (cp != '\n' && cp != '\r' && isRaw(span.style())) {
                        // Leerzeichen gehören zum Bild und dürfen weder umbrechen noch wegfallen.
                        currentWord.add(makeStyledChar(cp, globalCharIdx, span.style(), gradientColors));
                    } else if (cp == '\n') {
                        flushWord(atoms, currentWord);
                        atoms.add(new NewlineAtom(globalCharIdx, span.style()));
                    } else if (cp == '\r') {
                        // Ignore carriage returns cleanly.
                    } else if (cp == ' ' || cp == '\t' || cp == '\u00A0') {
                        flushWord(atoms, currentWord);
                        StyledChar sc = makeStyledChar(cp, globalCharIdx, span.style(), gradientColors);
                        float w = measureStyledCharsWidth(List.of(sc)) + fontManager.getAccessibilityWordSpacing();
                        atoms.add(new SpaceAtom(sc, w));
                    } else if (isCjkBreakable(cp) && !(fontManager.isKoreanKeepAll() && isHangul(cp))) {
                        flushWord(atoms, currentWord);
                        StyledChar sc = makeStyledChar(cp, globalCharIdx, span.style(), gradientColors);
                        atoms.add(new WordAtom(List.of(sc), measureStyledCharsWidth(List.of(sc))));
                    } else if (fraction && slash > 0) {
                        // Zähler hoch, schräger Bruchstrich (U+2044), Nenner auf der Grundlinie.
                        TextTagParser.TextStyle part = i == slash ? span.style()
                                : fractionPart(span.style(), i < slash);
                        currentWord.add(makeStyledChar(i == slash ? '\u2044' : cp, globalCharIdx, part,
                                gradientColors));
                    } else if (dropLines > 0 && dropChar == null && globalCharIdx == 0) {
                        dropChar = makeStyledChar(cp, globalCharIdx, span.style(), gradientColors);
                    } else {
                        currentWord.add(makeStyledChar(cp, globalCharIdx, span.style(), gradientColors));
                    }
                    globalCharIdx += count;
                    i += count;
                }
                spanIdx++;
            }

            flushWord(atoms, currentWord);
            return atoms;
        }

        private static boolean hasFeature(TextTagParser.TextStyle style, String feature) {
            return style.otFeatures() != null && style.otFeatures().contains(feature);
        }

        private TextTagParser.TextStyle fractionPart(TextTagParser.TextStyle s, boolean numerator) {
            String features = numerator ? s.otFeatures() + "," + TextTagParser.NUMERATOR_FEATURE : s.otFeatures();
            return new TextTagParser.TextStyle(s.bold(), s.italic(), s.underline(), s.strikethrough(), s.smallCaps(),
                    s.colorHex(), s.alpha(), s.resolveFontSize(baseFontSize) * 0.62f, 0.0f, s.fontPath(), s.kerning(),
                    s.cps(), s.wave(), s.jitter(), s.gradientStartHex(), s.gradientEndHex(), s.hyperlinkTarget(),
                    features, s.axisSettings());
        }

        private TextTagParser.TextStyle halved(TextTagParser.TextStyle s) {
            return new TextTagParser.TextStyle(s.bold(), s.italic(), s.underline(), s.strikethrough(), s.smallCaps(),
                    s.colorHex(), s.alpha(), s.resolveFontSize(baseFontSize) * 0.5f, 0.0f, s.fontPath(), s.kerning(),
                    s.cps(), s.wave(), s.jitter(), s.gradientStartHex(), s.gradientEndHex(), s.hyperlinkTarget(),
                    s.otFeatures(), s.axisSettings());
        }

        /** Zeilenhöhe ohne Besonderheiten, Grundlage für die Initiale. */
        private float plainLineHeight(FontAtlas atlas, float size) {
            float scale = size / atlas.getBaseSize();
            return (atlas.getAscent(size) + Math.abs(atlas.getDescent()) * scale + atlas.getLineGap() * scale)
                    * Math.max(lineSpacing * fontManager.getAccessibilityLineSpacingMultiplier(),
                    fontManager.getAccessibilityMinimumLineHeight());
        }

        /**
         * Setzt die Initiale: Oberkante an der ersten Oberlänge, Unterkante auf der N-ten Grundlinie.
         * Legt dabei die Einrückung der ersten N Zeilen fest.
         */
        private void placeDropCap() {
            if (dropChar == null) {
                return;
            }
            float size = fontManager.scaleFontSize(dropChar.style().resolveFontSize(baseFontSize));
            FontAtlas atlas = atlasFor(dropChar.style().fontPath(), size, Character.toString(dropChar.codepoint()));
            float height = atlas.getAscent(size) + (dropLines - 1) * plainLineHeight(atlas, size);
            FontAtlas.GlyphMetrics small = atlas.getGlyph(dropChar.codepoint());
            if (small.height() <= 0) {
                dropChar = null;
                return;
            }
            float big = Math.min(256.0f, height * atlas.getBaseSize() / small.height());
            FontAtlas large = atlasFor(dropChar.style().fontPath(), big, Character.toString(dropChar.codepoint()));
            FontAtlas.GlyphMetrics gm = large.getGlyph(dropChar.codepoint());
            float scale = height / gm.height();
            float width = gm.width() * scale;
            glyphQuads.add(new GlyphQuad(large, dropChar.codepoint(), dropChar.charIndex(), 0, 0.0f, 0.0f, width,
                    height, width, height, height, new Rect2f(gm.u0(), gm.v0(), gm.u1() - gm.u0(), gm.v1() - gm.v0()),
                    dropChar.resolvedColorRgba(), dropChar.style().bold(), dropChar.style().italic(), false,
                    dropChar.style().wave(), dropChar.style().jitter(), dropChar.hasGradient()));
            dropWidth = width + size * 0.2f;
        }

        private float lineLimit(int line) {
            return line < dropLines ? Math.max(1.0f, maxWidth - dropWidth) : maxWidth;
        }

        private float[][] resolvePerCharGradientColors(List<TextTagParser.TextSpan> spans, int totalChars) {
            float[][] result = new float[totalChars][];
            int cursor = 0;
            int idx = 0;
            while (idx < spans.size()) {
                TextTagParser.TextSpan s = spans.get(idx);
                String gStart = s.style().gradientStartHex();
                String gEnd = s.style().gradientEndHex();
                if (gStart == null || gEnd == null) {
                    cursor += s.text().length();
                    idx++;
                    continue;
                }
                int runStart = cursor;
                int runLen = 0;
                while (idx < spans.size()
                        && gStart.equals(spans.get(idx).style().gradientStartHex())
                        && gEnd.equals(spans.get(idx).style().gradientEndHex())) {
                    runLen += spans.get(idx).text().length();
                    idx++;
                }
                float[] c0 = SceneNode.parseHexRgba(gStart);
                float[] c1 = SceneNode.parseHexRgba(gEnd);
                for (int k = 0; k < runLen && (runStart + k) < totalChars; k++) {
                    float t = runLen > 1 ? k / (float) (runLen - 1) : 0.0f;
                    result[runStart + k] = new float[]{
                            c0[0] + (c1[0] - c0[0]) * t,
                            c0[1] + (c1[1] - c0[1]) * t,
                            c0[2] + (c1[2] - c0[2]) * t,
                            c0[3] + (c1[3] - c0[3]) * t
                    };
                }
                cursor += runLen;
            }
            return result;
        }

        private StyledChar makeStyledChar(
                int codepoint,
                int charIndex,
                TextTagParser.TextStyle style,
                float[][] gradientColors
        ) {
            float[] grad = (charIndex >= 0 && charIndex < gradientColors.length) ? gradientColors[charIndex] : null;
            float[] rgba;
            boolean hasGrad = grad != null;
            if (hasGrad) {
                rgba = new float[]{grad[0], grad[1], grad[2], grad[3] * style.alpha()};
            } else if (style.colorHex() != null) {
                float[] parsed = SceneNode.parseHexRgba(style.colorHex());
                rgba = new float[]{parsed[0], parsed[1], parsed[2], parsed[3] * style.alpha()};
            } else {
                rgba = new float[]{
                        baseColorRgba[0],
                        baseColorRgba[1],
                        baseColorRgba[2],
                        baseColorRgba[3] * style.alpha()
                };
            }
            float tracking = fontManager.getScriptTypographyProfile().trackingOf(codepoint);
            TextTagParser.TextStyle spaced = tracking == 0 ? style : style.withKerning(style.kerning()
                    + tracking * fontManager.scaleFontSize(style.resolveFontSize(baseFontSize)));
            return new StyledChar(codepoint, charIndex, spaced, rgba, hasGrad);
        }

        /** Größte Zeilenhöhe der Schriftsysteme einer Zeile in Pixeln, {@code 0} ohne Angabe ({@code #2759}). */
        private float scriptLineHeight(List<LayoutAtom> line) {
            float height = 0;
            for (LayoutAtom atom : line) {
                List<StyledChar> chars = atom instanceof WordAtom word ? word.chars()
                        : atom instanceof RubyAtom ruby ? ruby.baseChars() : List.of();
                for (StyledChar sc : chars) {
                    height = Math.max(height, fontManager.getScriptTypographyProfile().lineHeight(sc.codepoint())
                            * fontManager.scaleFontSize(sc.style().resolveFontSize(baseFontSize)));
                }
            }
            return height;
        }

        private void flushWord(List<LayoutAtom> atoms, List<StyledChar> currentWord) {
            if (currentWord.isEmpty()) {
                return;
            }
            longS(currentWord);
            List<StyledChar> copy = fontManager.isBionicReading() && !isRaw(currentWord.get(0).style())
                    ? bionic(currentWord) : List.copyOf(currentWord);
            currentWord.clear();
            atoms.add(new WordAtom(copy, measureStyledCharsWidth(copy)));
        }

        /** {@code {ot=hist}}: langes s nach {@link LongS}; ohne {@code ſ} in der Schrift bleibt es rund. */
        private void longS(List<StyledChar> word) {
            int[] codepoints = word.stream().mapToInt(StyledChar::codepoint).toArray();
            for (int i = 0; i < codepoints.length; i++) {
                StyledChar c = word.get(i);
                if (!c.style().featureSet().isEnabled("hist") || LongS.apply(codepoints, i) == codepoints[i]) {
                    continue;
                }
                word.set(i, new StyledChar(LongS.LONG_S, c.charIndex(), c.style(), c.resolvedColorRgba(),
                        c.hasGradient()));
            }
        }

        /** Die erste Hälfte der Buchstaben eines Wortes fett, aufgerundet ({@code #2773}). */
        private static List<StyledChar> bionic(List<StyledChar> word) {
            int left = (int) (word.stream().filter(c -> Character.isLetter(c.codepoint())).count() + 1) / 2;
            // Verbundene Schriften bleiben unangetastet: ein Stilwechsel würde sie trennen.
            if (word.stream().anyMatch(c -> c.codepoint() >= 0x0530 && Character.isLetter(c.codepoint()))) {
                return List.copyOf(word);
            }
            List<StyledChar> result = new ArrayList<>(word.size());
            for (StyledChar c : word) {
                boolean bold = left > 0 && Character.isLetter(c.codepoint());
                if (bold) {
                    left--;
                }
                result.add(bold ? new StyledChar(c.codepoint(), c.charIndex(), c.style().asBold(),
                        c.resolvedColorRgba(), c.hasGradient()) : c);
            }
            return result;
        }

        /** UAX #14 ({@code #2629}): Teile eines Wortes, z. B. nach Bindestrich oder Schrägstrich. */
        private List<WordAtom> breakParts(WordAtom word) {
            List<StyledChar> chars = word.chars();
            boolean[] breaks = WordBreaks.inside(chars.stream().mapToInt(StyledChar::codepoint).toArray());
            List<WordAtom> parts = new ArrayList<>();
            int start = 0;
            for (int i = 1; i <= chars.size(); i++) {
                if (i == chars.size() || breaks[i] && !(fontManager.isKoreanKeepAll()
                        && isHangul(chars.get(i - 1).codepoint()) && isHangul(chars.get(i).codepoint()))) {
                    List<StyledChar> part = chars.subList(start, i);
                    parts.add(new WordAtom(part, measureStyledCharsWidth(part)));
                    start = i;
                }
            }
            return parts;
        }

        private float measureStyledCharsWidth(List<StyledChar> chars) {
            float w = 0.0f;
            int prevCp = -1;
            FontAtlas prevAtlas = null;
            for (StyledChar sc : chars) {
                ResolvedGlyph rg = resolveGlyph(sc);
                if (prevCp != -1 && prevAtlas == rg.atlas() && !tabularPair(sc.style(), prevCp, rg.renderCp())
                        && !isRaw(sc.style())) {
                    w += rg.atlas().getKerning(prevCp, rg.renderCp(), rg.effectiveSizePx());
                }
                if (prevCp != -1 && !isRaw(sc.style())) {
                    w += sc.style().kerning() + fontManager.getAccessibilityExtraKerning();
                }
                w += rg.advance();
                prevCp = rg.renderCp();
                prevAtlas = rg.atlas();
            }
            return w;
        }

        private record ResolvedGlyph(
                FontAtlas atlas,
                FontAtlas.GlyphMetrics metrics,
                int renderCp,
                float effectiveSizePx,
                float scale,
                float advance,
                boolean smallCapsApplied
        ) {
        }

        /** Tabellenziffern ({@code {ot=tnum}}): gleiche Zelle je Ziffer und kein Kerning neben Ziffern (#1919). */
        private static boolean isRaw(TextTagParser.TextStyle style) {
            return style.otFeatures() != null && style.otFeatures().contains(TextTagParser.RAW_FEATURE);
        }

        private boolean tabularPair(TextTagParser.TextStyle style, int prevCp, int cp) {
            return (isDigit(prevCp) || isDigit(cp)) && style.featureSet().isEnabled("tnum");
        }

        private static boolean isDigit(int cp) {
            return cp >= '0' && cp <= '9';
        }

        private float widestDigit(FontAtlas atlas) {
            float widest = 0.0f;
            for (int cp = '0'; cp <= '9'; cp++) {
                widest = Math.max(widest, atlas.getGlyph(cp).advanceWidth());
            }
            return widest;
        }

        /** Projektschrift, außer ihr fehlt ein Glyph aus {@code text}: dann der Fallback für diesen (#5503). */
        private FontAtlas atlasFor(String fontPath, float size, String text) {
            FontAtlas atlas = fontManager.getAtlas(fontPath, size, uploadGl);
            if (atlas.isBuiltinFallback()) {
                return atlas;
            }
            return text.codePoints()
                    .filter(cp -> cp >= 0x80 && !atlas.supportsCodepoint(cp))
                    .mapToObj(cp -> fontManager.resolveAtlasForCodepoint(fontPath, size, cp, uploadGl))
                    .findFirst()
                    .orElse(atlas);
        }

        private ResolvedGlyph resolveGlyph(StyledChar sc) {
            TextTagParser.TextStyle style = sc.style();
            float fullSize = fontManager.scaleFontSize(style.resolveFontSize(baseFontSize));
            boolean isLowerSc = style.smallCaps() && Character.isLowerCase(sc.codepoint());
            int renderCp = isLowerSc ? Character.toUpperCase(sc.codepoint()) : sc.codepoint();
            boolean absorbed = false;
            if (bidiGlyphs != null && !Character.isSupplementaryCodePoint(sc.codepoint())
                    && bidiGlyphs[sc.charIndex()] != richText.plainText().charAt(sc.charIndex())) {
                absorbed = bidiGlyphs[sc.charIndex()] == 0;
                renderCp = absorbed ? renderCp : bidiGlyphs[sc.charIndex()];
            }
            float effSize = isLowerSc ? Math.max(6.0f, fullSize * SMALL_CAPS_SCALE) : fullSize;
            FontAtlas atlas = atlasFor(style.fontPath(), effSize, Character.toString(renderCp));
            FontAtlas.GlyphMetrics metrics = atlas.getGlyph(renderCp);
            if (uploadGl && atlas.getGlTextureId() != 0) {
                atlas.ensureCodepoints(Character.toString(renderCp));
            }
            float scale = effSize / atlas.getBaseSize();
            float boldExtra = style.bold() ? Math.max(0.75f, effSize * BOLD_OFFSET_FACTOR) : 0.0f;
            float cell = isDigit(renderCp) && style.featureSet().isEnabled("tnum") ? widestDigit(atlas)
                    : isRaw(style) ? atlas.getGlyph('M').advanceWidth() : metrics.advanceWidth();
            float adv = absorbed ? 0.0f : cell * scale + boldExtra;
            return new ResolvedGlyph(atlas, metrics, renderCp, effSize, scale, adv, isLowerSc);
        }

        /**
         * Gleichmäßiger Umbruch über {@link OptimalParagraphBreaker}; {@code null}, wenn ein Wort nicht in die
         * Zeile passt und deshalb Wort für Wort gebrochen werden muss.
         */
        private List<List<LayoutAtom>> wrapOptimally(List<LayoutAtom> atoms) {
            List<List<LayoutAtom>> wrapped = new ArrayList<>();
            List<List<LayoutAtom>> words = new ArrayList<>();
            List<LayoutAtom> word = new ArrayList<>();
            List<SpaceAtom> spaces = new ArrayList<>();
            for (int i = 0; i <= atoms.size(); i++) {
                LayoutAtom atom = i < atoms.size() ? atoms.get(i) : null;
                if (atom != null && !(atom instanceof SpaceAtom) && !(atom instanceof NewlineAtom)) {
                    word.add(atom);
                    continue;
                }
                if (!word.isEmpty()) {
                    words.add(word);
                    word = new ArrayList<>();
                }
                if (atom instanceof SpaceAtom space) {
                    // Mehrfache Leerzeichen zählen wie eines.
                    if (spaces.size() < words.size()) {
                        spaces.add(space);
                    }
                    continue;
                }
                if (words.stream().anyMatch(w -> recomputeAtomsWidth(w) > maxWidth)) {
                    return null;
                }
                if (!words.isEmpty()) {
                    List<List<LayoutAtom>> segment = words;
                    float space = spaces.isEmpty() ? 0.0f : spaces.get(0).width();
                    StringBuilder keys = new StringBuilder();
                    for (int w = 0; w < segment.size(); w++) {
                        keys.append(w).append(' ');
                    }
                    java.util.function.ToDoubleFunction<String> measure = key -> " ".equals(key) ? space
                            : recomputeAtomsWidth(segment.get(Integer.parseInt(key)));
                    List<List<String>> lines = fontManager.isJustifyText()
                            ? OptimalParagraphBreaker.justify(keys.toString(), maxWidth, measure,
                            OptimalParagraphBreaker.Justification.DEFAULT).stream()
                            .map(OptimalParagraphBreaker.Line::words).toList()
                            : OptimalParagraphBreaker.wrap(keys.toString(), maxWidth, measure);
                    for (List<String> line : lines) {
                        List<LayoutAtom> out = new ArrayList<>();
                        for (String key : line) {
                            int w = Integer.parseInt(key);
                            if (!out.isEmpty() && w - 1 < spaces.size()) {
                                out.add(spaces.get(w - 1));
                            }
                            out.addAll(segment.get(w));
                        }
                        wrapped.add(out);
                    }
                }
                if (atom != null) {
                    if (words.isEmpty()) {
                        wrapped.add(new ArrayList<>());
                    }
                    wrapped.get(wrapped.size() - 1).add(atom);
                }
                words = new ArrayList<>();
                spaces = new ArrayList<>();
            }
            return wrapped.isEmpty() ? null : wrapped;
        }

        private float justifySlack(List<LayoutAtom> line) {
            List<LayoutAtom> trimmed = new ArrayList<>(line);
            trimTrailingSpaces(trimmed);
            return Math.max(0.0f, maxWidth - recomputeAtomsWidth(trimmed));
        }

        /** Zusatzbreite je Wortabstand im Blocksatz; Abschluss- und einzeilige Absätze bleiben linksbündig. */
        private float justifyExtra(List<LayoutAtom> line, boolean last) {
            if (!fontManager.isJustifyText() || last || !Float.isFinite(maxWidth)
                    || !line.isEmpty() && line.get(line.size() - 1) instanceof NewlineAtom) {
                return 0.0f;
            }
            List<LayoutAtom> trimmed = new ArrayList<>(line);
            trimTrailingSpaces(trimmed);
            long gaps = trimmed.stream().filter(a -> a instanceof SpaceAtom).count();
            if (gaps == 0) {
                return 0.0f;
            }
            float space = (float) trimmed.stream().filter(a -> a instanceof SpaceAtom)
                    .mapToDouble(LayoutAtom::width).average().orElse(0.0);
            float extra = (maxWidth - recomputeAtomsWidth(trimmed)) / gaps;
            return Math.clamp(extra, -0.25f * space, 0.8f * space);
        }

        private List<List<LayoutAtom>> wrapAtoms(List<LayoutAtom> atoms) {
            if (fontManager.isOptimalWrap() && Float.isFinite(maxWidth) && dropLines == 0) {
                List<List<LayoutAtom>> optimal = wrapOptimally(atoms);
                if (optimal != null) {
                    return optimal;
                }
            }
            List<List<LayoutAtom>> wrapped = new ArrayList<>();
            List<LayoutAtom> currentLine = new ArrayList<>();
            float currentLineWidth = 0.0f;

            Deque<LayoutAtom> pending = new ArrayDeque<>(atoms);
            while (!pending.isEmpty()) {
                LayoutAtom atom = pending.poll();
                if (atom instanceof NewlineAtom) {
                    currentLine.add(atom);
                    wrapped.add(currentLine);
                    currentLine = new ArrayList<>();
                    currentLineWidth = 0.0f;
                    continue;
                }

                float gap = computeInterAtomGap(currentLine, atom);
                if (atom instanceof SpaceAtom) {
                    if (currentLine.isEmpty()) {
                        continue;
                    }
                    if (Float.isFinite(maxWidth) && currentLineWidth + gap + atom.width() > lineLimit(wrapped.size())) {
                        wrapped.add(currentLine);
                        currentLine = new ArrayList<>();
                        currentLineWidth = 0.0f;
                    } else {
                        currentLine.add(atom);
                        currentLineWidth += gap + atom.width();
                    }
                    continue;
                }

                float atomW = atom.width();
                if (Float.isFinite(maxWidth) && !(atom instanceof WordAtom raw && isRaw(raw.chars().get(0).style()))
                        && currentLineWidth + gap + atomW - hangingWidth(atom) > lineLimit(wrapped.size())) {
                    // Ein Wort erst dann an seinen Umbruchstellen teilen, wenn es nicht mehr passt.
                    List<WordAtom> pieces = atom instanceof WordAtom whole ? breakParts(whole) : List.of();
                    if (pieces.size() > 1) {
                        for (int p = pieces.size() - 1; p >= 0; p--) {
                            pending.addFirst(pieces.get(p));
                        }
                        continue;
                    }
                    if (!currentLine.isEmpty()) {
                        trimTrailingSpaces(currentLine);
                        if (!currentLine.isEmpty()) {
                            List<LayoutAtom> carryOver = extractKinsokuCarryOver(currentLine, atom);
                            wrapped.add(currentLine);
                            currentLine = new ArrayList<>(carryOver);
                            currentLineWidth = recomputeAtomsWidth(currentLine);
                            gap = computeInterAtomGap(currentLine, atom);
                        } else {
                            gap = 0.0f;
                        }
                    }

                    if (currentLine.isEmpty() && atom instanceof WordAtom word
                            && word.width() > lineLimit(wrapped.size())) {
                        List<WordAtom> splitParts = splitOversizedWord(word);
                        for (int p = 0; p < splitParts.size(); p++) {
                            WordAtom part = splitParts.get(p);
                            if (p < splitParts.size() - 1) {
                                List<LayoutAtom> forcedLine = new ArrayList<>();
                                forcedLine.add(part);
                                wrapped.add(forcedLine);
                            } else {
                                currentLine.add(part);
                                currentLineWidth = part.width();
                            }
                        }
                        continue;
                    }
                }

                currentLine.add(atom);
                currentLineWidth += gap + atomW;
            }

            if (!currentLine.isEmpty() || wrapped.isEmpty()) {
                trimTrailingSpaces(currentLine);
                wrapped.add(currentLine);
            }
            return wrapped;
        }

        private float computeInterAtomGap(List<LayoutAtom> currentLine, LayoutAtom nextAtom) {
            if (currentLine.isEmpty()) {
                return 0.0f;
            }
            StyledChar nextFirst = firstStyledChar(nextAtom);
            if (nextFirst == null) {
                return 0.0f;
            }
            return nextFirst.style().kerning() + fontManager.getAccessibilityExtraKerning();
        }

        private static StyledChar firstStyledChar(LayoutAtom atom) {
            if (atom instanceof WordAtom w && !w.chars().isEmpty()) {
                return w.chars().get(0);
            }
            if (atom instanceof SpaceAtom s) {
                return s.ch();
            }
            if (atom instanceof RubyAtom r && !r.baseChars().isEmpty()) {
                return r.baseChars().get(0);
            }
            return null;
        }

        private List<WordAtom> splitOversizedWord(WordAtom word) {
            List<WordAtom> pieces = new ArrayList<>();
            List<StyledChar> buf = new ArrayList<>();
            float bufWidth = 0.0f;
            for (StyledChar sc : word.chars()) {
                float cw = measureStyledCharsWidth(List.of(sc));
                if (!buf.isEmpty() && bufWidth + cw > maxWidth) {
                    pieces.add(new WordAtom(List.copyOf(buf), bufWidth));
                    buf.clear();
                    bufWidth = 0.0f;
                }
                buf.add(sc);
                bufWidth += cw;
            }
            if (!buf.isEmpty()) {
                pieces.add(new WordAtom(List.copyOf(buf), bufWidth));
            }
            return pieces;
        }

        private static void trimTrailingSpaces(List<LayoutAtom> line) {
            while (!line.isEmpty() && line.get(line.size() - 1) instanceof SpaceAtom) {
                line.remove(line.size() - 1);
            }
        }

        private void positionLines(List<List<LayoutAtom>> wrappedLines) {
            float cursorY = 0.0f;
            float spacingMult = Math.max(lineSpacing * fontManager.getAccessibilityLineSpacingMultiplier(),
                    fontManager.getAccessibilityMinimumLineHeight());
            float defaultSize = fontManager.scaleFontSize(baseFontSize);
            FontAtlas defaultAtlas = fontManager.getAtlas(null, defaultSize, uploadGl);

            for (int lineIdx = 0; lineIdx < wrappedLines.size(); lineIdx++) {
                List<LayoutAtom> lineAtoms = wrappedLines.get(lineIdx);
                LineMetrics lm = computeLineMetrics(lineAtoms, defaultAtlas, defaultSize);

                float lineBaselineY = cursorY + lm.rubyHeadroom + lm.ascent;
                float scripted = scriptLineHeight(lineAtoms);
                float bodyHeight = scripted > 0 ? scripted * fontManager.getAccessibilityLineSpacingMultiplier()
                        : (lm.ascent + lm.descentAbs + lm.lineGap) * spacingMult;
                float lineTotalHeight = lm.rubyHeadroom + bodyHeight;

                float cursorX = lineIdx < dropLines ? dropWidth : 0.0f;
                float extraSpace = justifyExtra(lineAtoms, lineIdx == wrappedLines.size() - 1);
                Set<Integer> kashidas = extraSpace > 0 ? kashidaPoints(lineAtoms) : Set.of();
                float stretch = 0.0f;
                if (!kashidas.isEmpty()) {
                    // Abstände wachsen höchstens um 8 %, den Rest tragen die Fugen.
                    long gaps = lineAtoms.stream().filter(a -> a instanceof SpaceAtom).count();
                    float space = (float) lineAtoms.stream().filter(a -> a instanceof SpaceAtom)
                            .mapToDouble(LayoutAtom::width).average().orElse(0.0);
                    float slack = justifySlack(lineAtoms);
                    extraSpace = Math.min(slack / Math.max(1, gaps), 0.08f * space);
                    stretch = Math.max(0.0f, slack - extraSpace * gaps) / kashidas.size();
                }
                int prevCp = -1;
                FontAtlas prevAtlas = null;

                int lineStartChar = Integer.MAX_VALUE;
                int lineEndChar = 0;

                // Track open decorations & hyperlinks on this line.
                DecorationTracker underlineTracker = new DecorationTracker(DecorationKind.UNDERLINE, lineIdx);
                DecorationTracker strikeTracker = new DecorationTracker(DecorationKind.STRIKETHROUGH, lineIdx);
                HyperlinkTracker linkTracker = new HyperlinkTracker(lineIdx);

                List<BidiItem> items = new ArrayList<>();
                boolean reorder = bidiGlyphs != null && dropLines == 0
                        && lineAtoms.stream().noneMatch(a -> a instanceof RubyAtom || a instanceof WarichuAtom);
                int firstDecoration = decorations.size();
                int firstLink = hyperlinkHitboxes.size();

                for (LayoutAtom atom : lineAtoms) {
                    if (atom instanceof NewlineAtom nl) {
                        lineStartChar = Math.min(lineStartChar, nl.charIndex());
                        lineEndChar = Math.max(lineEndChar, nl.charIndex() + 1);
                        continue;
                    }
                    if (atom instanceof SpaceAtom sp) {
                        StyledChar sc = sp.ch();
                        lineStartChar = Math.min(lineStartChar, sc.charIndex());
                        lineEndChar = Math.max(lineEndChar, sc.charIndex() + 1);
                        ResolvedGlyph rg = resolveGlyph(sc);
                        float kern = computeInterGlyphAdvance(prevCp, prevAtlas, rg, sc.style());
                        float startX = cursorX + kern;
                        float endX = startX + rg.advance() + fontManager.getAccessibilityWordSpacing() + extraSpace;
                        updateTrackers(
                                underlineTracker, strikeTracker, linkTracker,
                                sc.style(), sc.resolvedColorRgba(),
                                startX, endX, lineBaselineY, rg.effectiveSizePx(),
                                cursorY + lm.rubyHeadroom, bodyHeight, sc.charIndex()
                        );
                        items.add(new BidiItem(sc, sc.charIndex(), cursorX, endX, rg.effectiveSizePx(),
                                cursorY + lm.rubyHeadroom, bodyHeight, -1, -1, -1));
                        cursorX = endX;
                        prevCp = rg.renderCp();
                        prevAtlas = rg.atlas();
                        continue;
                    }
                    if (atom instanceof WordAtom word) {
                        for (StyledChar sc : word.chars()) {
                            lineStartChar = Math.min(lineStartChar, sc.charIndex());
                            lineEndChar = Math.max(lineEndChar, sc.charIndex() + 1);
                            ResolvedGlyph rg = resolveGlyph(sc);
                            float kern = computeInterGlyphAdvance(prevCp, prevAtlas, rg, sc.style());
                            float penX = cursorX + kern;
                            if (bidiGlyphs != null && bidiGlyphs[sc.charIndex()] == 0) {
                                continue;
                            }
                            float extra = kashidas.contains(sc.charIndex()) ? stretch : 0.0f;
                            // Das Tatweel liegt links vom Buchstaben, dort folgt in Leserichtung der nächste.
                            GlyphQuad quad = emitGlyphQuad(sc, rg, lineIdx, penX + extra, lineBaselineY);
                            int letterQuad = glyphQuads.size() - 1;
                            if (extra > 0) {
                                emitKashida(sc, rg, lineIdx, penX, lineBaselineY, extra);
                            }
                            float endX = penX + rg.advance() + extra;
                            updateTrackers(
                                    underlineTracker, strikeTracker, linkTracker,
                                    sc.style(), sc.resolvedColorRgba(),
                                    penX, endX, lineBaselineY, rg.effectiveSizePx(),
                                    quad.y(), Math.max(rg.effectiveSizePx(), quad.height()), sc.charIndex()
                            );
                            items.add(new BidiItem(sc, sc.charIndex(), cursorX, endX, rg.effectiveSizePx(), quad.y(),
                                    Math.max(rg.effectiveSizePx(), quad.height()), letterQuad, -1,
                                    extra > 0 ? glyphQuads.size() - 1 : -1));
                            cursorX = endX;
                            prevCp = rg.renderCp();
                            prevAtlas = rg.atlas();
                        }
                        continue;
                    }
                    if (atom instanceof RubyAtom ruby) {
                        float slotStartX = cursorX + (prevCp != -1
                                ? ruby.baseChars().get(0).style().kerning() + fontManager.getAccessibilityExtraKerning()
                                : 0.0f);
                        if (prevCp == -1) {
                            // Am Zeilenanfang ragt nichts in den Rand.
                            slotStartX += ruby.leftHang();
                        }
                        float slotEndX = slotStartX + ruby.totalWidth();
                        float slotCenterX = slotStartX + ruby.totalWidth() * 0.5f;
                        float baseOffsetX = Math.max(0.0f, (ruby.totalWidth() - ruby.baseWidth()) * 0.5f);

                        float basePenX = slotStartX + baseOffsetX;
                        int rPrevCp = -1;
                        FontAtlas rPrevAtlas = null;
                        int rStartChar = Integer.MAX_VALUE;
                        int rEndChar = 0;

                        for (StyledChar sc : ruby.baseChars()) {
                            rStartChar = Math.min(rStartChar, sc.charIndex());
                            rEndChar = Math.max(rEndChar, sc.charIndex() + 1);
                            lineStartChar = Math.min(lineStartChar, sc.charIndex());
                            lineEndChar = Math.max(lineEndChar, sc.charIndex() + 1);

                            ResolvedGlyph rg = resolveGlyph(sc);
                            float kern = computeInterGlyphAdvance(rPrevCp, rPrevAtlas, rg, sc.style());
                            float penX = basePenX + kern;
                            GlyphQuad quad = emitGlyphQuad(sc, rg, lineIdx, penX, lineBaselineY);
                            float endX = penX + rg.advance();
                            updateTrackers(
                                    underlineTracker, strikeTracker, linkTracker,
                                    sc.style(), sc.resolvedColorRgba(),
                                    penX, endX, lineBaselineY, rg.effectiveSizePx(),
                                    quad.y(), Math.max(rg.effectiveSizePx(), quad.height()), sc.charIndex()
                            );
                            basePenX = endX;
                            rPrevCp = rg.renderCp();
                            rPrevAtlas = rg.atlas();
                        }

                        // Position ruby reading centered directly above base text.
                        // Ohne Überhang bleibt die Lesung mittig; sonst zählt, auf welcher Seite Platz ist.
                        float rubyX = slotCenterX - ruby.rubyWidth() * 0.5f
                                + (ruby.rightHang() - ruby.leftHang()) * 0.5f;
                        float rubyDescentAbs = Math.abs(ruby.rubyAtlas().getDescent())
                                * (ruby.rubyFontSize() / ruby.rubyAtlas().getBaseSize());
                        float rubyBaselineY = lineBaselineY - lm.ascent - rubyDescentAbs
                                - Math.max(2.0f, ruby.rubyFontSize() * RUBY_GAP_FACTOR);
                        List<GlyphQuad> rQuads = buildRubyGlyphQuads(
                                ruby, lineIdx, rubyX, rubyBaselineY,
                                ruby.baseChars().get(0), rStartChar
                        );
                        rubyLayouts.add(new RubyLayout(
                                ruby.rubyText(),
                                ruby.rubyAtlas(),
                                lineIdx,
                                rubyX,
                                rubyBaselineY,
                                ruby.rubyWidth(),
                                ruby.rubyAtlas().getLineHeight(ruby.rubyFontSize()),
                                slotCenterX,
                                ruby.rubyFontSize(),
                                rStartChar,
                                rEndChar,
                                rQuads
                        ));

                        cursorX = slotEndX;
                        prevCp = rPrevCp;
                        prevAtlas = rPrevAtlas;
                        continue;
                    }
                    if (atom instanceof WarichuAtom note) {
                        float slot = (lm.ascent + lm.descentAbs) * 0.5f;
                        float start = cursorX + (prevCp != -1 ? fontManager.getAccessibilityExtraKerning() : 0.0f);
                        float penX = start;
                        for (int i = 0; i < note.chars().size(); i++) {
                            StyledChar sc = note.chars().get(i);
                            if (i == note.split()) {
                                penX = start;
                            }
                            lineStartChar = Math.min(lineStartChar, sc.charIndex());
                            lineEndChar = Math.max(lineEndChar, sc.charIndex() + 1);
                            ResolvedGlyph rg = resolveGlyph(sc);
                            float rowTop = lineBaselineY - lm.ascent + (i < note.split() ? 0.0f : slot);
                            emitGlyphQuad(sc, rg, lineIdx, penX, rowTop + slot * 0.8f);
                            penX += rg.advance() + sc.style().kerning();
                        }
                        cursorX = start + note.width();
                        prevCp = -1;
                        prevAtlas = null;
                        continue;
                    }
                    if (atom instanceof ImageAtom img) {
                        float gap = prevCp != -1 ? fontManager.getAccessibilityExtraKerning() : 0.0f;
                        float imgX = cursorX + gap;
                        float imgY = lineBaselineY - img.height() * 0.85f;
                        inlineImages.add(new InlineImageLayout(
                                img.imagePath(),
                                img.charIndex(),
                                lineIdx,
                                imgX,
                                imgY,
                                img.width(),
                                img.height(),
                                img.alpha()
                        ));
                        lineStartChar = Math.min(lineStartChar, img.charIndex());
                        lineEndChar = Math.max(lineEndChar, img.charIndex() + 1);
                        items.add(new BidiItem(null, img.charIndex(), cursorX, imgX + img.width(), 0.0f, 0.0f, 0.0f,
                                -1, inlineImages.size() - 1, -1));
                        cursorX = imgX + img.width();
                        prevCp = -1;
                        prevAtlas = null;
                    }
                }

                underlineTracker.flush(decorations);
                strikeTracker.flush(decorations);
                linkTracker.flush(hyperlinkHitboxes);

                if (reorder && !items.isEmpty()) {
                    decorations.subList(firstDecoration, decorations.size()).clear();
                    hyperlinkHitboxes.subList(firstLink, hyperlinkHitboxes.size()).clear();
                    reorderLine(items, lineIdx, lineBaselineY, cursorX);
                }

                if (lineStartChar == Integer.MAX_VALUE) {
                    lineStartChar = 0;
                    lineEndChar = 0;
                }
                lines.add(new TextLine(
                        lineIdx, cursorY, lineBaselineY, cursorX, lineTotalHeight, lineStartChar, lineEndChar));
                totalWidth = Math.max(totalWidth, cursorX);
                cursorY += lineTotalHeight;
            }
            totalHeight = cursorY;
            if (dropChar != null) {
                totalHeight = Math.max(totalHeight, glyphQuads.get(0).height());
                totalWidth = Math.max(totalWidth, dropWidth);
            }
        }

        private record BidiItem(StyledChar ch, int charIndex, float start, float end, float size, float boxTop,
                float boxHeight, int quad, int image, int kashida) {
        }

        /**
         * Arabischer Blocksatz ({@code #2659}): Zeichen, hinter denen ein Tatweel stehen darf, je Wort die letzte
         * Fuge. Nie hinter Buchstaben, die sich nach vorn nicht verbinden, und nie in Lam-Alef.
         */
        private Set<Integer> kashidaPoints(List<LayoutAtom> line) {
            Set<Integer> points = new HashSet<>();
            String plain = richText.plainText();
            for (LayoutAtom atom : line) {
                if (!(atom instanceof WordAtom word)) {
                    continue;
                }
                for (int i = word.chars().size() - 1; i >= 0; i--) {
                    int at = word.chars().get(i).charIndex();
                    if (joinsForward(plain, at)) {
                        points.add(at);
                        break;
                    }
                }
            }
            return points;
        }

        static boolean joinsForward(String text, int index) {
            char letter = text.charAt(index);
            int next = index + 1;
            while (next < text.length() && Character.getType(text.charAt(next)) == Character.NON_SPACING_MARK) {
                next++;
            }
            if (!isArabicLetter(letter) || next >= text.length() || !isArabicLetter(text.charAt(next))
                    || text.charAt(next) == '\u0621') {
                return false;
            }
            // Hamza, Alef-Formen, Teh Marbuta, Dal, Dhal, Reh, Zain, Waw und persische Verwandte
            boolean rightOnly = ("\u0621\u0622\u0623\u0624\u0625\u0627\u0629\u062F\u0630\u0631\u0632\u0648"
                    + "\u0671\u0698\u0688\u0691").indexOf(letter) >= 0;
            boolean lamAlef = letter == '\u0644' && "\u0622\u0623\u0625\u0627".indexOf(text.charAt(next)) >= 0;
            return !rightOnly && !lamAlef;
        }

        private static boolean isArabicLetter(char c) {
            return c >= 0x0621 && c <= 0x06D3 && c != 0x0640 && Character.isLetter(c);
        }

        /** Stellt eine logisch gesetzte Zeile nach UAX #9 in Anzeigereihenfolge um ({@code #1883}). */
        private void reorderLine(List<BidiItem> items, int lineIdx, float baselineY, float lineWidth) {
            String plain = richText.plainText();
            int first = items.get(0).charIndex();
            int from = plain.lastIndexOf('\n', first - 1) + 1;
            int to = plain.indexOf('\n', first);
            to = to < 0 ? plain.length() : to;
            Bidi paragraph = new Bidi(plain.substring(from, to), Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT);
            Bidi line = paragraph.createLineBidi(first - from, items.get(items.size() - 1).charIndex() + 1 - from);
            // Kombinierende Zeichen wandern mit ihrem Grundbuchstaben.
            List<List<BidiItem>> clusters = new ArrayList<>();
            for (BidiItem item : items) {
                if (!clusters.isEmpty() && item.ch() != null
                        && Character.getType(item.ch().codepoint()) == Character.NON_SPACING_MARK) {
                    clusters.get(clusters.size() - 1).add(item);
                } else {
                    clusters.add(new ArrayList<>(List.of(item)));
                }
            }
            byte[] levels = new byte[clusters.size()];
            for (int i = 0; i < levels.length; i++) {
                levels[i] = (byte) line.getLevelAt(clusters.get(i).get(0).charIndex() - first);
            }
            Object[] ordered = clusters.toArray();
            Bidi.reorderVisually(levels, 0, ordered, 0, ordered.length);
            // RTL-Absätze stehen rechtsbündig.
            float x = !paragraph.baseIsLeftToRight() && Float.isFinite(maxWidth)
                    ? Math.max(0.0f, maxWidth - lineWidth) : 0.0f;
            DecorationTracker underline = new DecorationTracker(DecorationKind.UNDERLINE, lineIdx);
            DecorationTracker strike = new DecorationTracker(DecorationKind.STRIKETHROUGH, lineIdx);
            HyperlinkTracker link = new HyperlinkTracker(lineIdx);
            for (Object entry : ordered) {
                @SuppressWarnings("unchecked")
                List<BidiItem> cluster = (List<BidiItem>) entry;
                float start = cluster.get(0).start();
                float shift = x - start;
                for (BidiItem item : cluster) {
                    if (item.quad() >= 0) {
                        glyphQuads.set(item.quad(), shifted(glyphQuads.get(item.quad()), shift));
                    }
                    if (item.kashida() >= 0) {
                        glyphQuads.set(item.kashida(), shifted(glyphQuads.get(item.kashida()), shift));
                    }
                    if (item.image() >= 0) {
                        InlineImageLayout img = inlineImages.get(item.image());
                        inlineImages.set(item.image(), new InlineImageLayout(img.imagePath(), img.charIndex(),
                                img.lineIndex(), img.x() + shift, img.y(), img.width(), img.height(), img.alpha()));
                    } else {
                        updateTrackers(underline, strike, link, item.ch().style(), item.ch().resolvedColorRgba(),
                                item.start() + shift, item.end() + shift, baselineY, item.size(), item.boxTop(),
                                item.boxHeight(), item.charIndex());
                    }
                }
                x += cluster.get(cluster.size() - 1).end() - start;
            }
            underline.flush(decorations);
            strike.flush(decorations);
            link.flush(hyperlinkHitboxes);
        }

        private static GlyphQuad shifted(GlyphQuad q, float dx) {
            return new GlyphQuad(q.atlas(), q.codepoint(), q.charIndex(), q.lineIndex(), q.x() + dx, q.y(), q.width(),
                    q.height(), q.advance(), q.baselineY(), q.effectiveSizePx(), q.uvRect(), q.colorRgba(), q.bold(),
                    q.italic(), q.smallCaps(), q.wave(), q.jitter(), q.hasGradient());
        }

        /** Waagrecht gedehntes Tatweel, mit etwas Überlappung in beide Nachbarn. */
        private void emitKashida(StyledChar sc, ResolvedGlyph rg, int lineIdx, float x, float baselineY, float width) {
            FontAtlas.GlyphMetrics gm = rg.atlas().getGlyph(0x0640);
            float scale = rg.scale();
            float overlap = rg.effectiveSizePx() * 0.04f;
            glyphQuads.add(new GlyphQuad(rg.atlas(), 0x0640, sc.charIndex(), lineIdx, x - overlap,
                    baselineY + gm.y0() * scale, width + 2 * overlap, gm.height() * scale, width, baselineY,
                    rg.effectiveSizePx(), new Rect2f(gm.u0(), gm.v0(), gm.u1() - gm.u0(), gm.v1() - gm.v0()),
                    sc.resolvedColorRgba(), sc.style().bold(), sc.style().italic(), false, sc.style().wave(),
                    sc.style().jitter(), sc.hasGradient()));
        }

        private GlyphQuad emitGlyphQuad(
                StyledChar sc,
                ResolvedGlyph rg,
                int lineIdx,
                float penX,
                float baselineY
        ) {
            FontAtlas.GlyphMetrics gm = rg.metrics();
            float scale = rg.scale();
            if (hasFeature(sc.style(), TextTagParser.NUMERATOR_FEATURE)) {
                // Zähler auf Höhe der Oberlänge: um 0,38 der vollen Größe angehoben.
                baselineY -= rg.effectiveSizePx() / 0.62f * 0.34f;
            }
            float qx = penX + gm.x0() * scale;
            float qy = baselineY + gm.y0() * scale;
            float qw = gm.width() * scale;
            float qh = gm.height() * scale;
            // Thai und Lao (#2661): ein Tonzeichen über einem oberen Vokal rückt über ihn.
            GlyphQuad before = glyphQuads.isEmpty() ? null : glyphQuads.get(glyphQuads.size() - 1);
            if (before != null && isThaiLaoTone(rg.renderCp()) && isThaiLaoUpperVowel(before.codepoint())) {
                qy = Math.min(qy, before.y() - qh);
            }
            GlyphQuad quad = new GlyphQuad(
                    rg.atlas(),
                    rg.renderCp(),
                    sc.charIndex(),
                    lineIdx,
                    qx,
                    qy,
                    qw,
                    qh,
                    rg.advance(),
                    baselineY,
                    rg.effectiveSizePx(),
                    new Rect2f(gm.u0(), gm.v0(), gm.u1() - gm.u0(), gm.v1() - gm.v0()),
                    sc.resolvedColorRgba(),
                    sc.style().bold(),
                    sc.style().italic(),
                    rg.smallCapsApplied(),
                    sc.style().wave(),
                    sc.style().jitter(),
                    sc.hasGradient()
            );
            glyphQuads.add(quad);
            return quad;
        }

        private List<GlyphQuad> buildRubyGlyphQuads(
                RubyAtom ruby,
                int lineIdx,
                float startX,
                float baselineY,
                StyledChar baseAnchor,
                int rubyCharIndex
        ) {
            List<GlyphQuad> quads = new ArrayList<>();
            FontAtlas atlas = ruby.rubyAtlas();
            float scale = ruby.rubyFontSize() / atlas.getBaseSize();
            float extraK = baseAnchor.style().kerning() + fontManager.getAccessibilityExtraKerning();
            float penX = startX;
            int prevCp = -1;
            String text = ruby.rubyText();

            for (int i = 0; i < text.length(); ) {
                int cp = text.codePointAt(i);
                i += Character.charCount(cp);
                if (prevCp != -1) {
                    penX += atlas.getKerning(prevCp, cp, ruby.rubyFontSize()) + extraK;
                }
                FontAtlas.GlyphMetrics gm = atlas.getGlyph(cp);
                float qx = penX + gm.x0() * scale;
                float qy = baselineY + gm.y0() * scale;
                float qw = gm.width() * scale;
                float qh = gm.height() * scale;
                float adv = gm.advanceWidth() * scale;
                quads.add(new GlyphQuad(
                        atlas,
                        cp,
                        rubyCharIndex,
                        lineIdx,
                        qx,
                        qy,
                        qw,
                        qh,
                        adv,
                        baselineY,
                        ruby.rubyFontSize(),
                        new Rect2f(gm.u0(), gm.v0(), gm.u1() - gm.u0(), gm.v1() - gm.v0()),
                        baseAnchor.resolvedColorRgba(),
                        false,
                        false,
                        false,
                        baseAnchor.style().wave(),
                        baseAnchor.style().jitter(),
                        baseAnchor.hasGradient()
                ));
                penX += adv;
                prevCp = cp;
            }
            return quads;
        }

        private float computeInterGlyphAdvance(
                int prevCp,
                FontAtlas prevAtlas,
                ResolvedGlyph current,
                TextTagParser.TextStyle style
        ) {
            if (isRaw(style)) {
                return 0.0f;
            }
            // Mojikumi (JIS X 4051, #2652): halbe Geviertbreite am Zeilenanfang und zwischen Klammerpaaren.
            float squeeze = isFullwidthOpening(current.renderCp())
                    && (prevCp == -1 || isFullwidthClosing(prevCp)) ? -0.5f * current.effectiveSizePx() : 0.0f;
            if (prevCp == -1) {
                return squeeze;
            }
            // Shirorekha (#2660): Sperrung und Kerning würden die durchgehende Kopflinie aufreißen.
            if (hasHeadline(prevCp) && hasHeadline(current.renderCp())) {
                return 0.0f;
            }
            float kern = (prevAtlas == current.atlas() && !tabularPair(style, prevCp, current.renderCp()))
                    ? current.atlas().getKerning(prevCp, current.renderCp(), current.effectiveSizePx())
                    : 0.0f;
            return squeeze + kern + style.kerning() + fontManager.getAccessibilityExtraKerning();
        }

        private static boolean isKana(int cp) {
            return cp >= 0x3041 && cp <= 0x30FF && cp != 0x30FB;
        }

        private static boolean hasHeadline(int cp) {
            return cp >= 0x0900 && cp <= 0x09FF || cp >= 0x0A00 && cp <= 0x0A7F;
        }

        private static boolean isFullwidthOpening(int cp) {
            return "「『（〔［｛〈《【".indexOf(cp) >= 0;
        }

        private static boolean isFullwidthClosing(int cp) {
            return "」』）〕］｝〉》】、。，．".indexOf(cp) >= 0;
        }

        /** Breite der Satzzeichen am Wortende, die über den Rand ragen dürfen ({@code #2653}). */
        private float hangingWidth(LayoutAtom atom) {
            if (!fontManager.isOpticalMarginAlignment() || !(atom instanceof WordAtom word)) {
                return 0.0f;
            }
            int from = word.chars().size();
            while (from > 0 && "。、，．,.-".indexOf(word.chars().get(from - 1).codepoint()) >= 0) {
                from--;
            }
            return from == word.chars().size() ? 0.0f
                    : measureStyledCharsWidth(word.chars().subList(from, word.chars().size()));
        }

        private void updateTrackers(
                DecorationTracker underline,
                DecorationTracker strike,
                HyperlinkTracker link,
                TextTagParser.TextStyle style,
                float[] rgba,
                float startX,
                float endX,
                float baselineY,
                float effSizePx,
                float boxTopY,
                float boxHeight,
                int charIndex
        ) {
            float thickness = Math.max(1.0f, effSizePx * 0.07f);
            if (style.underline()) {
                float uY = baselineY + Math.max(1.5f, effSizePx * 0.10f);
                boolean wavy = style.otFeatures() != null && style.otFeatures().contains(TextTagParser.WAVY_FEATURE);
                underline.extend(decorations, wavy ? DecorationKind.WAVY_UNDERLINE : DecorationKind.UNDERLINE,
                        startX, endX, uY, thickness, rgba, charIndex);
            } else {
                underline.flush(decorations);
            }

            if (style.strikethrough()) {
                float sY = baselineY - effSizePx * 0.30f;
                strike.extend(decorations, DecorationKind.STRIKETHROUGH, startX, endX, sY, thickness, rgba,
                        charIndex);
            } else {
                strike.flush(decorations);
            }

            if (style.hyperlinkTarget() != null) {
                link.extend(hyperlinkHitboxes, style.hyperlinkTarget(), startX, boxTopY, endX - startX, boxHeight);
            } else {
                link.flush(hyperlinkHitboxes);
            }
        }

        private record LineMetrics(float ascent, float descentAbs, float lineGap, float rubyHeadroom) {
        }

        private LineMetrics computeLineMetrics(
                List<LayoutAtom> lineAtoms,
                FontAtlas defaultAtlas,
                float defaultSize
        ) {
            float maxAscent = defaultAtlas.getAscent(defaultSize);
            float maxDescentAbs = Math.abs(defaultAtlas.getDescent()) * (defaultSize / defaultAtlas.getBaseSize());
            float maxLineGap = defaultAtlas.getLineGap() * (defaultSize / defaultAtlas.getBaseSize());
            float maxRuby = 0.0f;

            boolean hasStyledMetrics = false;
            for (LayoutAtom atom : lineAtoms) {
                if (atom instanceof WordAtom word) {
                    for (StyledChar sc : word.chars()) {
                        ResolvedGlyph rg = resolveGlyph(sc);
                        float scale = rg.effectiveSizePx() / rg.atlas().getBaseSize();
                        if (!hasStyledMetrics) {
                            maxAscent = 0.0f;
                            maxDescentAbs = 0.0f;
                            maxLineGap = 0.0f;
                            hasStyledMetrics = true;
                        }
                        maxAscent = Math.max(maxAscent, rg.atlas().getAscent() * scale);
                        maxDescentAbs = Math.max(maxDescentAbs, Math.abs(rg.atlas().getDescent()) * scale);
                        maxLineGap = Math.max(maxLineGap, rg.atlas().getLineGap() * scale);
                    }
                } else if (atom instanceof RubyAtom ruby) {
                    for (StyledChar sc : ruby.baseChars()) {
                        ResolvedGlyph rg = resolveGlyph(sc);
                        float scale = rg.effectiveSizePx() / rg.atlas().getBaseSize();
                        if (!hasStyledMetrics) {
                            maxAscent = 0.0f;
                            maxDescentAbs = 0.0f;
                            maxLineGap = 0.0f;
                            hasStyledMetrics = true;
                        }
                        maxAscent = Math.max(maxAscent, rg.atlas().getAscent() * scale);
                        maxDescentAbs = Math.max(maxDescentAbs, Math.abs(rg.atlas().getDescent()) * scale);
                        maxLineGap = Math.max(maxLineGap, rg.atlas().getLineGap() * scale);
                    }
                    float rubyH = ruby.rubyAtlas().getLineHeight(ruby.rubyFontSize())
                            + Math.max(2.0f, ruby.rubyFontSize() * RUBY_GAP_FACTOR);
                    maxRuby = Math.max(maxRuby, rubyH);
                } else if (atom instanceof ImageAtom img) {
                    if (!hasStyledMetrics) {
                        maxAscent = Math.max(maxAscent, img.height() * 0.85f);
                        maxDescentAbs = Math.max(maxDescentAbs, img.height() * 0.15f);
                        hasStyledMetrics = true;
                    } else {
                        maxAscent = Math.max(maxAscent, img.height() * 0.85f);
                        maxDescentAbs = Math.max(maxDescentAbs, img.height() * 0.15f);
                    }
                }
            }
            return new LineMetrics(maxAscent, maxDescentAbs, maxLineGap, maxRuby);
        }

        private static boolean isHangul(int cp) {
            return cp >= 0xAC00 && cp <= 0xD7AF;
        }

        private static boolean isCjkBreakable(int cp) {
            return (cp >= 0x3000 && cp <= 0x30FF)
                    || (cp >= 0x4E00 && cp <= 0x9FFF)
                    || (cp >= 0xAC00 && cp <= 0xD7AF)
                    || (cp >= 0xFF00 && cp <= 0xFF60)
                    || (cp >= 0xFFE0 && cp <= 0xFFE6);
        }

        private List<LayoutAtom> extractKinsokuCarryOver(List<LayoutAtom> currentLine, LayoutAtom incomingAtom) {
            List<LayoutAtom> carryOver = new ArrayList<>();
            if (isKinsokuNoStartAtom(incomingAtom)) {
                for (int splitIdx = currentLine.size() - 1; splitIdx >= 1; splitIdx--) {
                    LayoutAtom candidateStart = currentLine.get(splitIdx);
                    LayoutAtom prevAtom = currentLine.get(splitIdx - 1);
                    if (!isKinsokuNoStartAtom(candidateStart) && !isKinsokuNoEndAtom(prevAtom)) {
                        for (int k = splitIdx; k < currentLine.size(); k++) {
                            carryOver.add(currentLine.get(k));
                        }
                        currentLine.subList(splitIdx, currentLine.size()).clear();
                        return carryOver;
                    }
                }
            }
            while (currentLine.size() > 1 && isKinsokuNoEndAtom(currentLine.get(currentLine.size() - 1))) {
                carryOver.add(0, currentLine.remove(currentLine.size() - 1));
            }
            return carryOver;
        }

        private float recomputeAtomsWidth(List<LayoutAtom> lineAtoms) {
            float total = 0.0f;
            for (int i = 0; i < lineAtoms.size(); i++) {
                if (i > 0) {
                    StyledChar sc = firstStyledChar(lineAtoms.get(i));
                    if (sc != null) {
                        total += sc.style().kerning() + fontManager.getAccessibilityExtraKerning();
                    }
                }
                total += lineAtoms.get(i).width();
            }
            return total;
        }

        private boolean isKinsokuNoStartAtom(LayoutAtom atom) {
            StyledChar sc = firstStyledChar(atom);
            if (sc == null) {
                return false;
            }
            if (KINSOKU_SMALL_KANA.indexOf(sc.codepoint()) >= 0) {
                return !fontManager.isLooseKinsoku();
            }
            return KINSOKU_NO_START.contains(sc.codepoint());
        }

        private static boolean isKinsokuNoEndAtom(LayoutAtom atom) {
            if (atom instanceof WordAtom w && !w.chars().isEmpty()) {
                return KINSOKU_NO_END.contains(w.chars().get(w.chars().size() - 1).codepoint());
            }
            return false;
        }
    }

    private static final class DecorationTracker {
        private DecorationKind kind;
        private final int lineIndex;
        private boolean active = false;
        private float startX;
        private float endX;
        private float y;
        private float thickness;
        private float[] colorRgba;
        private int startChar;
        private int endChar;

        DecorationTracker(DecorationKind kind, int lineIndex) {
            this.kind = kind;
            this.lineIndex = lineIndex;
        }

        void extend(List<LineDecoration> out, DecorationKind next, float x0, float x1, float lineY, float thick,
                float[] rgba, int charIdx) {
            if (active && (kind != next || !sameColor(colorRgba, rgba) || Math.abs(y - lineY) > 1.0f)) {
                flush(out);
            }
            if (!active) {
                kind = next;
                active = true;
                startX = x0;
                endX = x1;
                y = lineY;
                thickness = thick;
                colorRgba = rgba.clone();
                startChar = charIdx;
                endChar = charIdx + 1;
            } else {
                endX = x1;
                thickness = Math.max(thickness, thick);
                startChar = Math.min(startChar, charIdx);
                endChar = Math.max(endChar, charIdx + 1);
            }
        }

        private static boolean sameColor(float[] a, float[] b) {
            return Math.abs(a[0] - b[0]) < 1e-3f
                    && Math.abs(a[1] - b[1]) < 1e-3f
                    && Math.abs(a[2] - b[2]) < 1e-3f
                    && Math.abs(a[3] - b[3]) < 1e-3f;
        }

        void flush(List<LineDecoration> out) {
            if (active && endX > startX) {
                out.add(new LineDecoration(
                        kind, lineIndex, startX, y, endX - startX, thickness, colorRgba, startChar, endChar
                ));
            }
            active = false;
        }
    }

    private static final class HyperlinkTracker {
        private final int lineIndex;
        private String target;
        private float minX;
        private float minY;
        private float maxX;
        private float maxY;

        HyperlinkTracker(int lineIndex) {
            this.lineIndex = lineIndex;
        }

        void extend(List<HyperlinkHitbox> out, String nextTarget, float x, float y, float w, float h) {
            if (target != null && !target.equals(nextTarget)) {
                flush(out);
            }
            if (target == null) {
                target = nextTarget;
                minX = x;
                minY = y;
                maxX = x + w;
                maxY = y + h;
            } else {
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x + w);
                maxY = Math.max(maxY, y + h);
            }
        }

        void flush(List<HyperlinkHitbox> out) {
            if (target != null && maxX > minX && maxY > minY) {
                out.add(new HyperlinkHitbox(new Rect2f(minX, minY, maxX - minX, maxY - minY), target, lineIndex));
            }
            target = null;
        }
    }
}
