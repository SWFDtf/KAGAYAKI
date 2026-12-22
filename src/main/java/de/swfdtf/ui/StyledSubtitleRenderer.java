package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Layout und Darstellung gestalteter ASS/SSA- und TTML-Untertitel ({@code #2046}).
 *
 * <p>{@link #layout(SubtitleTrack, long, int, int)} löst zu einem Zeitpunkt alle aktiven Ereignisse in
 * ganzzahlige Pixelrechtecke auf: Skalierung von der Skriptauflösung auf die Zielauflösung (Schrift und
 * Vertikales mit {@code H/PlayResY}, Horizontales mit {@code W/PlayResX}), Ausrichtung {@code \an1..9}, feste
 * Positionen ({@code \pos}, {@code \move}), Ränder, Umbruch an Leerzeichen, Karaoke ({@code \k}, {@code \kf},
 * {@code \ko}), {@code \t}-Farbverläufe, Vier-Ecken-Verläufe ({@code \1vc}), Ein-/Ausblenden und
 * Kollisionsvermeidung wie in libass: Ereignisse ohne feste Position weichen in derselben Ebene bereits
 * platzierten Blöcken in Ausrichtungsrichtung aus (unten: nach oben, sonst nach unten), Ereignisse mit
 * {@code \pos} bleiben exakt an ihrer Position und dürfen überlappen. Der Zeitpunkt ist rein funktional, es gibt
 * keinen verborgenen Zustand.</p>
 *
 * <p>{@link #rasterize(Frame)} zeichnet die Zellen deterministisch in einen {@code 0xAARRGGBB}-Puffer
 * (Schatten, Kontur, Füllung je Ereignis; Quelle-über-Ziel in Ganzzahlarithmetik) und ist die Grundlage der
 * pixelgenauen Konformitätstests; {@link #draw} zeichnet dasselbe Ergebnis mit Engine-Schrift. Nicht
 * umgesetzt: Glyph-Konturen/Weichzeichnung ({@code \blur}), {@code \clip}, Rotationen, {@code BorderStyle=3}
 * und das ausgleichende Umbruchverfahren von {@code WrapStyle=0} (es wird gierig umgebrochen).</p>
 */
public final class StyledSubtitleRenderer {

    /** Textmessung; austauschbar, damit Tests und Engine dieselbe Geometrie ableiten können. */
    public interface TextMetrics {

        /**
         * Liefert die Breite eines Textes.
         *
         * @param text   Text
         * @param sizePx Schriftgröße in Pixeln
         * @param bold   fett
         * @param italic kursiv
         * @return Breite in Pixeln
         */
        float advance(String text, float sizePx, boolean bold, boolean italic);

        /**
         * Liefert die Zeilenhöhe.
         *
         * @param sizePx Schriftgröße in Pixeln
         * @return Höhe in Pixeln
         */
        float lineHeight(float sizePx);
    }

    /** Deterministische Metrik: Breite {@code 0,5 em} je Zeichen, Zeilenhöhe {@code 1 em}. */
    public static final class MonospaceMetrics implements TextMetrics {

        /** Erzeugt die Standardmetrik. */
        public MonospaceMetrics() {
        }

        @Override
        public float advance(String text, float sizePx, boolean bold, boolean italic) {
            return text.codePointCount(0, text.length()) * sizePx * 0.5f;
        }

        @Override
        public float lineHeight(float sizePx) {
            return sizePx;
        }
    }

    /** Metrik der Engine-Schrift (Kopfloser Rückfall inklusive). */
    public static final class EngineTextMetrics implements TextMetrics {

        /** Erzeugt die Engine-Metrik. */
        public EngineTextMetrics() {
        }

        @Override
        public float advance(String text, float sizePx, boolean bold, boolean italic) {
            return UiRenderSupport.measureText(text.replace("{", "{{").replace("[", "[["), sizePx, 1.0f,
                    Float.POSITIVE_INFINITY).x();
        }

        @Override
        public float lineHeight(float sizePx) {
            return UiRenderSupport.measureText("Ag", sizePx, 1.0f, Float.POSITIVE_INFINITY).y();
        }
    }

    /**
     * Ein Textstück mit Pixelgeometrie.
     *
     * @param text         Text
     * @param x            linke Kante
     * @param y            obere Kante
     * @param width        Breite
     * @param height       Höhe
     * @param fill         Füllfarbe (ARGB)
     * @param secondary    Farbe des noch nicht gefüllten Karaoke-Anteils
     * @param outlineColor Konturfarbe
     * @param shadowColor  Schattenfarbe
     * @param outlinePx    Konturbreite in Pixeln
     * @param shadowPx     Schattenversatz in Pixeln
     * @param filledWidth  Breite des mit {@code fill} gefüllten Anteils von links ({@code 0..width})
     * @param gradient     Vier-Ecken-Verlauf der Füllung oder {@code null}
     */
    public record RunItem(String text, int x, int y, int width, int height, int fill, int secondary,
                          int outlineColor, int shadowColor, int outlinePx, int shadowPx, int filledWidth,
                          int[] gradient) {

        /**
         * Kopiert den Verlauf defensiv.
         *
         * @param text         Text
         * @param x            linke Kante
         * @param y            obere Kante
         * @param width        Breite
         * @param height       Höhe
         * @param fill         Füllfarbe
         * @param secondary    Sekundärfarbe
         * @param outlineColor Konturfarbe
         * @param shadowColor  Schattenfarbe
         * @param outlinePx    Konturbreite
         * @param shadowPx     Schattenversatz
         * @param filledWidth  gefüllte Breite
         * @param gradient     Verlauf oder {@code null}
         */
        public RunItem {
            gradient = gradient == null ? null : gradient.clone();
        }
    }

    /**
     * Eine gesetzte Zeile.
     *
     * @param cueIndex Index des Ereignisses in {@link SubtitleTrack#cues()}
     * @param layer    Ebene
     * @param x        linke Kante
     * @param y        obere Kante
     * @param width    Breite
     * @param height   Höhe
     * @param runs     Textstücke von links nach rechts
     */
    public record LineItem(int cueIndex, int layer, int x, int y, int width, int height, List<RunItem> runs) {

        /**
         * Kopiert die Liste defensiv.
         *
         * @param cueIndex Ereignisindex
         * @param layer    Ebene
         * @param x        linke Kante
         * @param y        obere Kante
         * @param width    Breite
         * @param height   Höhe
         * @param runs     Textstücke
         */
        public LineItem {
            runs = List.copyOf(runs);
        }

        /**
         * Liefert den zusammengesetzten Zeilentext.
         *
         * @return Text der Stücke
         */
        public String text() {
            StringBuilder sb = new StringBuilder();
            for (RunItem run : runs) {
                sb.append(run.text());
            }
            return sb.toString();
        }
    }

    /**
     * Ergebnis eines Layoutlaufs.
     *
     * @param width  Zielbreite in Pixeln
     * @param height Zielhöhe in Pixeln
     * @param lines  Zeilen in Zeichenreihenfolge (Ebene, dann Dateireihenfolge)
     */
    public record Frame(int width, int height, List<LineItem> lines) {

        /**
         * Kopiert die Liste defensiv.
         *
         * @param width  Zielbreite
         * @param height Zielhöhe
         * @param lines  Zeilen
         */
        public Frame {
            lines = List.copyOf(lines);
        }
    }

    /** Wirksame Werte eines Spans zum Zeitpunkt (nach {@code \t}, Skalierung und Ausblenden). */
    private static final class Eff {
        private SubtitleTrack.Span span;
        private String text;
        private float sizePx;
        private int primary;
        private int outlineColor;
        private float outlinePx;
        private float shadowPx;
        private float spacingPx;
        private float fade;
        private float width;
        private float height;
    }

    private record Block(float x, float y, float width, float height) {

        boolean overlaps(Block o) {
            return x < o.x + o.width && o.x < x + width && y < o.y + o.height && o.y < y + height;
        }
    }

    private final TextMetrics metrics;

    /** Erzeugt einen Renderer mit {@link MonospaceMetrics}. */
    public StyledSubtitleRenderer() {
        this(new MonospaceMetrics());
    }

    /**
     * Erzeugt einen Renderer mit eigener Metrik.
     *
     * @param metrics Textmessung
     */
    public StyledSubtitleRenderer(TextMetrics metrics) {
        this.metrics = Objects.requireNonNull(metrics, "metrics");
    }

    /**
     * Löst alle zum Zeitpunkt aktiven Ereignisse in Pixelgeometrie auf.
     *
     * @param track  Spur
     * @param timeMs Zeitpunkt in Millisekunden
     * @param width  Zielbreite in Pixeln
     * @param height Zielhöhe in Pixeln
     * @return Frame mit Zeilen in Zeichenreihenfolge
     */
    public Frame layout(SubtitleTrack track, long timeMs, int width, int height) {
        Objects.requireNonNull(track, "track");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Zielgröße muss positiv sein");
        }
        float sx = width / (float) Math.max(1, track.playResX());
        float sy = height / (float) Math.max(1, track.playResY());
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < track.cues().size(); i++) {
            SubtitleTrack.Cue cue = track.cues().get(i);
            if (timeMs >= cue.startMs() && timeMs < cue.endMs()) {
                order.add(i);
            }
        }
        order.sort(Comparator.comparingInt((Integer i) -> track.cues().get(i).layer()).thenComparingInt(i -> i));
        List<LineItem> out = new ArrayList<>();
        List<List<Block>> placedByLayer = new ArrayList<>();
        List<Integer> layers = new ArrayList<>();
        for (int index : order) {
            SubtitleTrack.Cue cue = track.cues().get(index);
            int slot = layers.indexOf(cue.layer());
            if (slot < 0) {
                layers.add(cue.layer());
                placedByLayer.add(new ArrayList<>());
                slot = layers.size() - 1;
            }
            layoutCue(track, cue, index, timeMs, width, height, sx, sy, placedByLayer.get(slot), out);
        }
        return new Frame(width, height, out);
    }

    private void layoutCue(SubtitleTrack track, SubtitleTrack.Cue cue, int cueIndex, long timeMs, int width,
            int height, float sx, float sy, List<Block> placed, List<LineItem> out) {
        long rel = timeMs - cue.startMs();
        long duration = cue.endMs() - cue.startMs();
        float fade = fadeFactor(cue, timeMs);
        float maxWidth = track.wrapStyle() == 2 ? Float.POSITIVE_INFINITY
                : cue.wrapWidth() > 0.0f ? cue.wrapWidth() * sx
                : Math.max(1.0f, width - (cue.marginL() + cue.marginR()) * sx);
        List<List<Eff>> lines = new ArrayList<>();
        for (List<SubtitleTrack.Span> sourceLine : cue.lines()) {
            List<Eff> effs = new ArrayList<>();
            for (SubtitleTrack.Span span : sourceLine) {
                effs.add(effective(span, rel, sx, sy, track.scaledBorderAndShadow(), fade));
            }
            wrap(effs, maxWidth, lines);
        }
        float[] lineWidth = new float[lines.size()];
        float[] lineHeight = new float[lines.size()];
        float blockWidth = 0.0f;
        float blockHeight = 0.0f;
        for (int i = 0; i < lines.size(); i++) {
            for (Eff e : lines.get(i)) {
                lineWidth[i] += e.width;
                lineHeight[i] = Math.max(lineHeight[i], e.height);
            }
            blockWidth = Math.max(blockWidth, lineWidth[i]);
            blockHeight += lineHeight[i];
        }
        int hAlign = (cue.alignment() - 1) % 3;
        int vAlign = (cue.alignment() - 1) / 3;
        float left;
        float top;
        if (cue.isPositioned()) {
            float px;
            float py;
            if (cue.move() != null) {
                SubtitleTrack.Move m = cue.move();
                long t1 = m.endMs() <= m.startMs() ? 0 : m.startMs();
                long t2 = m.endMs() <= m.startMs() ? duration : m.endMs();
                float p = t2 <= t1 ? 1.0f : Math.clamp((rel - t1) / (float) (t2 - t1), 0.0f, 1.0f);
                px = m.x1() + (m.x2() - m.x1()) * p;
                py = m.y1() + (m.y2() - m.y1()) * p;
            } else {
                px = cue.posX();
                py = cue.posY();
            }
            left = px * sx - hAlign * 0.5f * blockWidth;
            top = vAlign == 0 ? py * sy - blockHeight : vAlign == 1 ? py * sy - blockHeight * 0.5f : py * sy;
        } else {
            float marginL = cue.marginL() * sx;
            float marginR = cue.marginR() * sx;
            float marginV = cue.marginV() * sy;
            left = switch (hAlign) {
                case 0 -> marginL;
                case 1 -> marginL + (width - marginL - marginR) * 0.5f - blockWidth * 0.5f;
                default -> width - marginR - blockWidth;
            };
            top = switch (vAlign) {
                case 0 -> height - marginV - blockHeight;
                case 1 -> (height - blockHeight) * 0.5f;
                default -> marginV;
            };
            top = avoidCollisions(placed, left, top, blockWidth, blockHeight, vAlign);
        }
        placed.add(new Block(left, top, blockWidth, blockHeight));
        float lineTop = top;
        for (int i = 0; i < lines.size(); i++) {
            float lineLeft = switch (hAlign) {
                case 0 -> left;
                case 1 -> left + (blockWidth - lineWidth[i]) * 0.5f;
                default -> left + blockWidth - lineWidth[i];
            };
            out.add(buildLine(cue, cueIndex, lines.get(i), lineLeft, lineTop, lineWidth[i], lineHeight[i], rel));
            lineTop += lineHeight[i];
        }
    }

    private static float avoidCollisions(List<Block> placed, float left, float top, float width, float height,
            int vAlign) {
        float y = top;
        for (int guard = 0; guard <= placed.size(); guard++) {
            Block candidate = new Block(left, y, width, height);
            Block hit = null;
            for (Block other : placed) {
                if (candidate.overlaps(other)) {
                    hit = other;
                    break;
                }
            }
            if (hit == null) {
                return y;
            }
            y = vAlign == 0 ? hit.y - height : hit.y + hit.height;
        }
        return y;
    }

    private LineItem buildLine(SubtitleTrack.Cue cue, int cueIndex, List<Eff> effs, float lineLeft, float lineTop,
            float lineWidth, float lineHeight, long rel) {
        List<RunItem> runs = new ArrayList<>();
        float cursor = lineLeft;
        int yTop = Math.round(lineTop);
        int yBottom = Math.round(lineTop + lineHeight);
        for (Eff e : effs) {
            int x0 = Math.round(cursor);
            int x1 = Math.round(cursor + e.width);
            int w = x1 - x0;
            SubtitleTrack.Span span = e.span;
            int filled = w;
            int outlinePx = Math.round(e.outlinePx);
            if (span.karaoke() != SubtitleTrack.KaraokeKind.NONE) {
                long start = span.karaokeStart();
                long length = span.karaokeLength();
                if (span.karaoke() == SubtitleTrack.KaraokeKind.KF) {
                    float f = length <= 0 ? (rel >= start ? 1.0f : 0.0f)
                            : Math.clamp((rel - start) / (float) length, 0.0f, 1.0f);
                    filled = Math.round(w * f);
                } else {
                    filled = rel >= start ? w : 0;
                    if (span.karaoke() == SubtitleTrack.KaraokeKind.KO && rel < start) {
                        outlinePx = 0;
                    }
                }
            }
            runs.add(new RunItem(e.text, x0, yTop, w, yBottom - yTop, e.primary,
                    scaleAlpha(span.secondary(), e.fade), e.outlineColor, scaleAlpha(span.backColor(), e.fade),
                    outlinePx, Math.round(e.shadowPx), filled, span.gradient()));
            cursor += e.width;
        }
        int lx = Math.round(lineLeft);
        return new LineItem(cueIndex, cue.layer(), lx, yTop, Math.round(lineLeft + lineWidth) - lx,
                yBottom - yTop, runs);
    }

    private Eff effective(SubtitleTrack.Span span, long rel, float sx, float sy, boolean scaledBorder, float fade) {
        float size = span.fontSize();
        int primary = span.primary();
        int outlineColor = span.outlineColor();
        float outline = span.outline();
        float shadow = span.shadow();
        for (SubtitleTrack.Transform t : span.transforms()) {
            float p;
            if (t.endMs() <= t.startMs()) {
                p = rel >= t.startMs() ? 1.0f : 0.0f;
            } else {
                p = Math.clamp((rel - t.startMs()) / (float) (t.endMs() - t.startMs()), 0.0f, 1.0f);
            }
            if (t.accel() != 1.0f && t.accel() > 0.0f) {
                p = (float) Math.pow(p, t.accel());
            }
            if (t.primary() != null) {
                primary = lerpColor(primary, t.primary(), p);
            }
            if (t.outlineColor() != null) {
                outlineColor = lerpColor(outlineColor, t.outlineColor(), p);
            }
            if (t.fontSize() != null) {
                size += (t.fontSize() - size) * p;
            }
            if (t.outline() != null) {
                outline += (t.outline() - outline) * p;
            }
            if (t.shadow() != null) {
                shadow += (t.shadow() - shadow) * p;
            }
        }
        Eff e = new Eff();
        e.span = span;
        e.text = span.text();
        e.sizePx = size * sy;
        e.primary = scaleAlpha(primary, fade);
        e.outlineColor = scaleAlpha(outlineColor, fade);
        e.outlinePx = scaledBorder ? outline * sy : outline;
        e.shadowPx = scaledBorder ? shadow * sy : shadow;
        e.spacingPx = span.spacing() * sx;
        e.fade = fade;
        measureText(e);
        e.height = metrics.lineHeight(e.sizePx) * span.scaleY() / 100.0f;
        return e;
    }

    /** Bricht eine Quellzeile gierig an Leerzeichen um und hängt die Ergebniszeilen an {@code lines}. */
    private void wrap(List<Eff> source, float maxWidth, List<List<Eff>> lines) {
        List<List<Eff>> result = new ArrayList<>();
        List<Eff> current = new ArrayList<>();
        float currentWidth = 0.0f;
        for (Eff piece : source) {
            for (String token : splitKeepingSpaces(piece.text)) {
                Eff part = copyWithText(piece, token);
                boolean space = token.equals(" ");
                if (space && current.isEmpty()) {
                    continue;
                }
                if (!space && currentWidth + part.width > maxWidth && hasNonSpace(current)) {
                    trimTrailingSpaces(current);
                    result.add(current);
                    current = new ArrayList<>();
                    currentWidth = 0.0f;
                }
                current.add(part);
                currentWidth += part.width;
            }
        }
        trimTrailingSpaces(current);
        if (!current.isEmpty()) {
            result.add(current);
        }
        for (List<Eff> line : result) {
            lines.add(merge(line));
        }
    }

    private static boolean hasNonSpace(List<Eff> pieces) {
        for (Eff e : pieces) {
            if (!e.text.isBlank()) {
                return true;
            }
        }
        return false;
    }

    private static void trimTrailingSpaces(List<Eff> pieces) {
        while (!pieces.isEmpty() && pieces.get(pieces.size() - 1).text.equals(" ")) {
            pieces.remove(pieces.size() - 1);
        }
    }

    private static List<String> splitKeepingSpaces(String text) {
        List<String> tokens = new ArrayList<>();
        StringBuilder word = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == ' ') {
                if (word.length() > 0) {
                    tokens.add(word.toString());
                    word.setLength(0);
                }
                tokens.add(" ");
            } else {
                word.append(c);
            }
        }
        if (word.length() > 0) {
            tokens.add(word.toString());
        }
        return tokens;
    }

    private Eff copyWithText(Eff source, String text) {
        Eff copy = new Eff();
        copy.span = source.span;
        copy.text = text;
        copy.sizePx = source.sizePx;
        copy.primary = source.primary;
        copy.outlineColor = source.outlineColor;
        copy.outlinePx = source.outlinePx;
        copy.shadowPx = source.shadowPx;
        copy.spacingPx = source.spacingPx;
        copy.fade = source.fade;
        copy.height = source.height;
        measureText(copy);
        return copy;
    }

    private void measureText(Eff e) {
        SubtitleTrack.Span span = e.span;
        e.width = metrics.advance(e.text, e.sizePx, span.bold(), span.italic()) * span.scaleX() / 100.0f
                + e.spacingPx * e.text.codePointCount(0, e.text.length());
    }

    /** Verschmilzt benachbarte Stücke desselben Spans zu einem Textstück. */
    private List<Eff> merge(List<Eff> pieces) {
        List<Eff> merged = new ArrayList<>();
        for (Eff e : pieces) {
            Eff last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
            if (last != null && last.span == e.span) {
                last.text = last.text + e.text;
                last.width += e.width;
            } else {
                Eff copy = copyWithText(e, e.text);
                copy.width = e.width;
                merged.add(copy);
            }
        }
        return merged;
    }

    private static float fadeFactor(SubtitleTrack.Cue cue, long timeMs) {
        float f = 1.0f;
        if (cue.fadeInMs() > 0 && timeMs - cue.startMs() < cue.fadeInMs()) {
            f = Math.min(f, (timeMs - cue.startMs()) / (float) cue.fadeInMs());
        }
        if (cue.fadeOutMs() > 0 && cue.endMs() - timeMs < cue.fadeOutMs()) {
            f = Math.min(f, (cue.endMs() - timeMs) / (float) cue.fadeOutMs());
        }
        return Math.clamp(f, 0.0f, 1.0f);
    }

    private static int scaleAlpha(int argb, float factor) {
        int a = Math.round((argb >>> 24) * Math.clamp(factor, 0.0f, 1.0f));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    private static int lerpColor(int from, int to, float p) {
        int out = 0;
        for (int shift = 24; shift >= 0; shift -= 8) {
            int a = (from >>> shift) & 0xFF;
            int b = (to >>> shift) & 0xFF;
            out |= Math.clamp(Math.round(a + (b - a) * p), 0, 255) << shift;
        }
        return out;
    }

    /**
     * Zeichnet einen Frame deterministisch in einen Puffer: je Ereignis Schatten, Kontur, Füllung (Zellrechtecke
     * der Textstücke; Kontur = Rechteck um {@code outlinePx} erweitert, Schatten = Kontur um {@code shadowPx}
     * versetzt). Quelle-über-Ziel in Ganzzahlarithmetik, Ebenen und Dateireihenfolge wie in {@link Frame}.
     *
     * @param frame Frame
     * @return {@code width * height} Pixel als {@code 0xAARRGGBB} (nicht vormultipliziert, Start transparent)
     */
    public int[] rasterize(Frame frame) {
        int[] pixels = new int[frame.width() * frame.height()];
        int i = 0;
        List<LineItem> lines = frame.lines();
        while (i < lines.size()) {
            int cue = lines.get(i).cueIndex();
            int end = i;
            while (end < lines.size() && lines.get(end).cueIndex() == cue) {
                end++;
            }
            for (int pass = 0; pass < 3; pass++) {
                for (int k = i; k < end; k++) {
                    for (RunItem run : lines.get(k).runs()) {
                        paintRun(pixels, frame.width(), frame.height(), run, pass);
                    }
                }
            }
            i = end;
        }
        return pixels;
    }

    private static void paintRun(int[] pixels, int w, int h, RunItem run, int pass) {
        if (pass == 0) {
            if (run.shadowPx() > 0) {
                fill(pixels, w, h, run.x() - run.outlinePx() + run.shadowPx(), run.y() - run.outlinePx()
                        + run.shadowPx(), run.width() + 2 * run.outlinePx(), run.height() + 2 * run.outlinePx(),
                        run.shadowColor(), null, run);
            }
        } else if (pass == 1) {
            if (run.outlinePx() > 0) {
                fill(pixels, w, h, run.x() - run.outlinePx(), run.y() - run.outlinePx(),
                        run.width() + 2 * run.outlinePx(), run.height() + 2 * run.outlinePx(), run.outlineColor(),
                        null, run);
            }
        } else {
            if (run.filledWidth() > 0) {
                fill(pixels, w, h, run.x(), run.y(), run.filledWidth(), run.height(), run.fill(), run.gradient(),
                        run);
            }
            if (run.filledWidth() < run.width()) {
                fill(pixels, w, h, run.x() + run.filledWidth(), run.y(), run.width() - run.filledWidth(),
                        run.height(), run.secondary(), null, run);
            }
        }
    }

    private static void fill(int[] pixels, int w, int h, int x, int y, int width, int height, int color,
            int[] gradient, RunItem run) {
        for (int py = Math.max(0, y); py < Math.min(h, y + height); py++) {
            for (int px = Math.max(0, x); px < Math.min(w, x + width); px++) {
                int src = color;
                if (gradient != null) {
                    src = gradientColor(gradient, px - run.x(), py - run.y(), run.width(), run.height());
                    src = scaleAlpha(src, (color >>> 24) / 255.0f);
                }
                int index = py * w + px;
                pixels[index] = over(src, pixels[index]);
            }
        }
    }

    private static int gradientColor(int[] c, int px, int py, int width, int height) {
        float u = width <= 1 ? 0.0f : px / (float) (width - 1);
        float v = height <= 1 ? 0.0f : py / (float) (height - 1);
        return lerpColor(lerpColor(c[0], c[1], u), lerpColor(c[2], c[3], u), v);
    }

    /** Quelle-über-Ziel für nicht vormultiplizierte ARGB-Werte in Ganzzahlarithmetik. */
    static int over(int src, int dst) {
        int sa = src >>> 24;
        if (sa == 255) {
            return src;
        }
        if (sa == 0) {
            return dst;
        }
        int da = dst >>> 24;
        int outA = sa + (da * (255 - sa) + 127) / 255;
        if (outA == 0) {
            return 0;
        }
        int out = outA << 24;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int sc = (src >>> shift) & 0xFF;
            int dc = (dst >>> shift) & 0xFF;
            int num = sc * sa * 255 + dc * da * (255 - sa);
            int den = outA * 255;
            out |= Math.min(255, (num + den / 2) / den) << shift;
        }
        return out;
    }

    /**
     * Zeichnet einen Frame mit der Engine-Schrift: Schatten, Kontur (acht Versätze) und Füllung je Textstück,
     * Karaoke-Teilfüllung per Scissor.
     *
     * @param pipeline       2D-Pipeline
     * @param fontManager    Schriften (kopflos {@code null})
     * @param textureManager Texturen
     * @param frame          Frame aus {@link #layout}
     */
    public void draw(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            Frame frame) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        for (LineItem line : frame.lines()) {
            for (RunItem run : line.runs()) {
                float size = run.height();
                if (run.shadowPx() > 0) {
                    text(pipeline, fontManager, textureManager, run, run.x() + run.shadowPx(),
                            run.y() + run.shadowPx(), size, run.shadowColor());
                }
                if (run.outlinePx() > 0) {
                    int o = run.outlinePx();
                    int[][] offsets = {{-o, -o}, {0, -o}, {o, -o}, {-o, 0}, {o, 0}, {-o, o}, {0, o}, {o, o}};
                    for (int[] d : offsets) {
                        text(pipeline, fontManager, textureManager, run, run.x() + d[0], run.y() + d[1], size,
                                run.outlineColor());
                    }
                }
                if (run.filledWidth() < run.width()) {
                    text(pipeline, fontManager, textureManager, run, run.x(), run.y(), size, run.secondary());
                }
                if (run.filledWidth() > 0) {
                    UiRenderSupport.ScissorState clip = UiRenderSupport.pushScissor(pipeline,
                            new Rect2f(run.x(), run.y(), run.filledWidth(), run.height() + 4.0f));
                    try {
                        text(pipeline, fontManager, textureManager, run, run.x(), run.y(), size, run.fill());
                    } finally {
                        UiRenderSupport.popScissor(pipeline, clip);
                    }
                }
            }
        }
    }

    private static void text(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures, RunItem run,
            float x, float y, float size, int argb) {
        String hex = String.format(Locale.ROOT, "#%06x%02x", argb & 0xFFFFFF, argb >>> 24);
        StudioWidgetPaint.text(pipeline, fonts, textures, run.text(), x, y, size, hex, false);
    }
}
