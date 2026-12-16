package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Parser für ASS- und SSA-Skripte ({@code #2046}) in das {@link SubtitleTrack}-Modell.
 *
 * <p>Unterstützt {@code [Script Info]} ({@code PlayResX/Y}, {@code WrapStyle}, {@code ScaledBorderAndShadow}),
 * {@code [V4+ Styles]}/{@code [V4 Styles]} und {@code [Events]} (Format-getrieben, {@code Layer} oder
 * {@code Marked}) sowie die Override-Tags {@code pos}, {@code move}, {@code an}/{@code a}, {@code fad},
 * {@code c}/{@code 1c} bis {@code 4c}, {@code 1a} bis {@code 4a}/{@code alpha}, {@code bord}, {@code shad},
 * {@code fs}, {@code fscx}/{@code fscy}, {@code fsp}, {@code b}/{@code i}/{@code u}/{@code s}, {@code k},
 * {@code kf}/{@code K}, {@code ko}, {@code t(...)} (Farben, Größe, Kontur, Schatten), {@code 1vc(...)}
 * (Vier-Ecken-Farbverlauf) und {@code r} (jeweils mit führendem Backslash). Nicht ausgewertete Tags
 * (z. B. {@code clip}, {@code frz}, {@code blur}) werden ignoriert.</p>
 */
public final class AssSubtitleParser {

    private static final int DEFAULT_PLAY_RES_X = 384;
    private static final int DEFAULT_PLAY_RES_Y = 288;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;

    private AssSubtitleParser() {
    }

    /** Veränderlicher Gestaltungszustand beim Lesen eines Ereignistextes. */
    private static final class State {
        private float fontSize;
        private boolean bold;
        private boolean italic;
        private boolean underline;
        private boolean strikeOut;
        private float scaleX;
        private float scaleY;
        private float spacing;
        private int primary;
        private int secondary;
        private int outlineColor;
        private int backColor;
        private float outline;
        private float shadow;
        private int[] gradient;
        private SubtitleTrack.KaraokeKind karaoke = SubtitleTrack.KaraokeKind.NONE;
        private long karaokeStart;
        private long karaokeLength;
        private long karaokeClock;
        private List<SubtitleTrack.Transform> transforms = new ArrayList<>();

        State(SubtitleTrack.Style style) {
            reset(style);
        }

        void reset(SubtitleTrack.Style style) {
            fontSize = style.fontSize();
            bold = style.bold();
            italic = style.italic();
            underline = style.underline();
            strikeOut = style.strikeOut();
            scaleX = style.scaleX();
            scaleY = style.scaleY();
            spacing = style.spacing();
            primary = style.primary();
            secondary = style.secondary();
            outlineColor = style.outlineColor();
            backColor = style.backColor();
            outline = style.outline();
            shadow = style.shadow();
            gradient = null;
            karaoke = SubtitleTrack.KaraokeKind.NONE;
            transforms = new ArrayList<>();
        }

        SubtitleTrack.Span span(String text) {
            return new SubtitleTrack.Span(text, fontSize, bold, italic, underline, strikeOut, scaleX, scaleY,
                    spacing, primary, secondary, outlineColor, backColor, outline, shadow, gradient, karaoke,
                    karaokeStart, karaokeLength, transforms);
        }
    }

    /** Während des Lesens gesammelte Ereignis-Eigenschaften. */
    private static final class CueDraft {
        private Integer alignment;
        private Float posX;
        private Float posY;
        private SubtitleTrack.Move move;
        private long fadeIn;
        private long fadeOut;
    }

    /**
     * Liest ein ASS-/SSA-Skript.
     *
     * @param script Skripttext (beliebige Zeilenenden, optionale BOM)
     * @return Spur; ohne {@code [Events]} mit leerer Ereignisliste
     * @throws IllegalArgumentException wenn {@code script} {@code null} ist
     */
    public static SubtitleTrack parse(String script) {
        if (script == null) {
            throw new IllegalArgumentException("script darf nicht null sein");
        }
        String text = script.startsWith("﻿") ? script.substring(1) : script;
        Map<String, String> info = new LinkedHashMap<>();
        Map<String, SubtitleTrack.Style> styles = new LinkedHashMap<>();
        List<String> eventLines = new ArrayList<>();
        List<String> styleFormat = List.of();
        List<String> eventFormat = List.of();
        String section = "";
        boolean legacy = false;
        List<String[]> styleRows = new ArrayList<>();
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith(";") || line.startsWith("!:")) {
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.toLowerCase(Locale.ROOT);
                legacy |= "[v4 styles]".equals(section);
                continue;
            }
            int colon = line.indexOf(':');
            if (colon < 0) {
                continue;
            }
            String key = line.substring(0, colon).strip();
            String value = line.substring(colon + 1).strip();
            switch (section) {
                case "[script info]" -> info.put(key.toLowerCase(Locale.ROOT), value);
                case "[v4+ styles]", "[v4 styles]" -> {
                    if ("Format".equalsIgnoreCase(key)) {
                        styleFormat = splitFormat(value);
                    } else if ("Style".equalsIgnoreCase(key)) {
                        styleRows.add(value.split(",", Math.max(1, styleFormat.size())));
                    }
                }
                case "[events]" -> {
                    if ("Format".equalsIgnoreCase(key)) {
                        eventFormat = splitFormat(value);
                    } else if ("Dialogue".equalsIgnoreCase(key)) {
                        eventLines.add(value);
                    }
                }
                default -> {
                }
            }
        }
        String scriptType = info.getOrDefault("scripttype", "");
        legacy |= scriptType.toLowerCase(Locale.ROOT).startsWith("v4.00") && !scriptType.contains("+");
        for (String[] row : styleRows) {
            SubtitleTrack.Style style = parseStyle(styleFormat, row, legacy);
            styles.put(style.name(), style);
        }
        if (styles.isEmpty()) {
            styles.put("Default", defaultStyle());
        }
        int playResX = (int) number(info.get("playresx"), DEFAULT_PLAY_RES_X);
        int playResY = (int) number(info.get("playresy"), DEFAULT_PLAY_RES_Y);
        int wrapStyle = (int) number(info.get("wrapstyle"), 0);
        boolean scaledBorder = "yes".equalsIgnoreCase(info.getOrDefault("scaledborderandshadow", "no"));
        List<SubtitleTrack.Cue> cues = new ArrayList<>();
        for (String line : eventLines) {
            SubtitleTrack.Cue cue = parseEvent(eventFormat, line, styles);
            if (cue != null) {
                cues.add(cue);
            }
        }
        return new SubtitleTrack(playResX, playResY, scaledBorder, wrapStyle, styles, cues);
    }

    private static List<String> splitFormat(String value) {
        List<String> out = new ArrayList<>();
        for (String part : value.split(",")) {
            out.add(part.strip().toLowerCase(Locale.ROOT));
        }
        return out;
    }

    private static SubtitleTrack.Style defaultStyle() {
        return new SubtitleTrack.Style("Default", "Arial", 20.0f, WHITE, 0xFFFF0000, BLACK, BLACK, false, false,
                false, false, 100.0f, 100.0f, 0.0f, 2.0f, 2.0f, 2, 10, 10, 10);
    }

    private static SubtitleTrack.Style parseStyle(List<String> format, String[] row, boolean legacy) {
        SubtitleTrack.Style base = defaultStyle();
        Map<String, String> f = new LinkedHashMap<>();
        for (int i = 0; i < format.size() && i < row.length; i++) {
            f.put(format.get(i), row[i].strip());
        }
        int alignment = (int) number(f.get("alignment"), 2);
        if (legacy) {
            alignment = legacyAlignment(alignment);
        }
        int outlineFallback = parseColor(f.get("tertiarycolour"), base.outlineColor());
        return new SubtitleTrack.Style(
                f.getOrDefault("name", "Default"),
                f.getOrDefault("fontname", base.fontName()),
                (float) number(f.get("fontsize"), base.fontSize()),
                parseColor(f.get("primarycolour"), base.primary()),
                parseColor(f.get("secondarycolour"), base.secondary()),
                parseColor(f.get("outlinecolour"), outlineFallback),
                parseColor(f.get("backcolour"), base.backColor()),
                number(f.get("bold"), 0) != 0.0, number(f.get("italic"), 0) != 0.0,
                number(f.get("underline"), 0) != 0.0, number(f.get("strikeout"), 0) != 0.0,
                (float) number(f.get("scalex"), 100.0), (float) number(f.get("scaley"), 100.0),
                (float) number(f.get("spacing"), 0.0), (float) number(f.get("outline"), base.outline()),
                (float) number(f.get("shadow"), base.shadow()), alignment,
                (int) number(f.get("marginl"), base.marginL()), (int) number(f.get("marginr"), base.marginR()),
                (int) number(f.get("marginv"), base.marginV()));
    }

    private static int legacyAlignment(int value) {
        if (value >= 9 && value <= 11) {
            return value - 5;
        }
        if (value >= 5 && value <= 7) {
            return value + 2;
        }
        return value >= 1 && value <= 3 ? value : 2;
    }

    private static SubtitleTrack.Cue parseEvent(List<String> format, String value,
            Map<String, SubtitleTrack.Style> styles) {
        List<String> fmt = format.isEmpty()
                ? List.of("layer", "start", "end", "style", "name", "marginl", "marginr", "marginv", "effect", "text")
                : format;
        String[] parts = value.split(",", fmt.size());
        Map<String, String> f = new LinkedHashMap<>();
        for (int i = 0; i < fmt.size() && i < parts.length; i++) {
            f.put(fmt.get(i), i == fmt.size() - 1 ? parts[i] : parts[i].strip());
        }
        Long start = parseTime(f.get("start"));
        Long end = parseTime(f.get("end"));
        if (start == null || end == null || end <= start) {
            return null;
        }
        String styleName = f.getOrDefault("style", "Default").replaceFirst("^\\*", "");
        SubtitleTrack.Style style = styles.get(styleName);
        if (style == null) {
            style = styles.getOrDefault("Default", styles.values().iterator().next());
        }
        int layer = (int) number(f.getOrDefault("layer", f.get("marked")), 0);
        int marginL = (int) number(f.get("marginl"), 0);
        int marginR = (int) number(f.get("marginr"), 0);
        int marginV = (int) number(f.get("marginv"), 0);
        CueDraft draft = new CueDraft();
        List<List<SubtitleTrack.Span>> lines = parseText(f.getOrDefault("text", ""), style, draft,
                end - start);
        if (lines.isEmpty()) {
            return null;
        }
        return new SubtitleTrack.Cue(layer, start, end, style.name(),
                draft.alignment != null ? draft.alignment : style.alignment(),
                marginL != 0 ? marginL : style.marginL(), marginR != 0 ? marginR : style.marginR(),
                marginV != 0 ? marginV : style.marginV(), draft.posX, draft.posY, draft.move, draft.fadeIn,
                draft.fadeOut, 0.0f, lines);
    }

    private static List<List<SubtitleTrack.Span>> parseText(String text, SubtitleTrack.Style style, CueDraft draft,
            long durationMs) {
        State state = new State(style);
        List<List<SubtitleTrack.Span>> lines = new ArrayList<>();
        List<SubtitleTrack.Span> current = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            char ch = text.charAt(i);
            if (ch == '{') {
                int close = text.indexOf('}', i + 1);
                if (close > 0) {
                    flush(run, state, current);
                    applyBlock(text.substring(i + 1, close), state, style, draft, durationMs);
                    i = close + 1;
                    continue;
                }
            }
            if (ch == '\\' && i + 1 < text.length()) {
                char next = text.charAt(i + 1);
                if (next == 'N') {
                    flush(run, state, current);
                    lines.add(current);
                    current = new ArrayList<>();
                    i += 2;
                    continue;
                }
                if (next == 'n') {
                    run.append(' ');
                    i += 2;
                    continue;
                }
                if (next == 'h') {
                    run.append(' ');
                    i += 2;
                    continue;
                }
            }
            run.append(ch);
            i++;
        }
        flush(run, state, current);
        lines.add(current);
        lines.removeIf(List::isEmpty);
        return lines;
    }

    private static void flush(StringBuilder run, State state, List<SubtitleTrack.Span> line) {
        if (run.length() > 0) {
            line.add(state.span(run.toString()));
            run.setLength(0);
        }
    }

    private static void applyBlock(String block, State state, SubtitleTrack.Style style, CueDraft draft,
            long durationMs) {
        for (String tag : splitTags(block)) {
            applyTag(tag, state, style, draft, durationMs);
        }
    }

    /** Teilt einen Override-Block an Backslashes außerhalb von Klammern. */
    static List<String> splitTags(String block) {
        List<String> tags = new ArrayList<>();
        int depth = 0;
        int begin = -1;
        for (int i = 0; i < block.length(); i++) {
            char c = block.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth = Math.max(0, depth - 1);
            } else if (c == '\\' && depth == 0) {
                if (begin >= 0) {
                    tags.add(block.substring(begin, i));
                }
                begin = i + 1;
            }
        }
        if (begin >= 0) {
            tags.add(block.substring(begin));
        }
        return tags;
    }

    private static void applyTag(String tag, State s, SubtitleTrack.Style style, CueDraft draft, long durationMs) {
        String t = tag.strip();
        if (t.isEmpty()) {
            return;
        }
        if (t.startsWith("pos(")) {
            float[] a = args(t);
            if (a.length >= 2 && draft.posX == null) {
                draft.posX = a[0];
                draft.posY = a[1];
            }
        } else if (t.startsWith("move(")) {
            float[] a = args(t);
            if (a.length >= 4 && draft.move == null) {
                draft.move = new SubtitleTrack.Move(a[0], a[1], a[2], a[3], a.length >= 6 ? (long) a[4] : 0L,
                        a.length >= 6 ? (long) a[5] : 0L);
            }
        } else if (t.startsWith("fad(")) {
            float[] a = args(t);
            if (a.length >= 2) {
                draft.fadeIn = (long) a[0];
                draft.fadeOut = (long) a[1];
            }
        } else if (t.startsWith("t(")) {
            SubtitleTrack.Transform transform = parseTransform(t, s, durationMs);
            if (transform != null) {
                s.transforms.add(transform);
            }
        } else if (t.startsWith("1vc(")) {
            applyGradient(t, s);
        } else if (t.startsWith("an") && t.length() == 3 && Character.isDigit(t.charAt(2))) {
            if (draft.alignment == null && t.charAt(2) != '0') {
                draft.alignment = t.charAt(2) - '0';
            }
        } else if (t.startsWith("alpha")) {
            Integer a = parseAlpha(t.substring(5));
            if (a != null) {
                s.primary = withAlpha(s.primary, a);
                s.secondary = withAlpha(s.secondary, a);
                s.outlineColor = withAlpha(s.outlineColor, a);
                s.backColor = withAlpha(s.backColor, a);
            }
        } else if (t.startsWith("fscx")) {
            s.scaleX = (float) number(t.substring(4), style.scaleX());
        } else if (t.startsWith("fscy")) {
            s.scaleY = (float) number(t.substring(4), style.scaleY());
        } else if (t.startsWith("fsp")) {
            s.spacing = (float) number(t.substring(3), style.spacing());
        } else if (t.startsWith("fs") && t.length() > 2 && (Character.isDigit(t.charAt(2)) || t.charAt(2) == '.')) {
            s.fontSize = (float) number(t.substring(2), style.fontSize());
        } else if (t.startsWith("bord")) {
            s.outline = (float) number(t.substring(4), style.outline());
        } else if (t.startsWith("shad")) {
            s.shadow = (float) number(t.substring(4), style.shadow());
        } else if (t.startsWith("kf") || t.startsWith("ko") || t.startsWith("k") || t.startsWith("K")) {
            applyKaraoke(t, s);
        } else if (t.startsWith("r")) {
            s.reset(style);
        } else if (t.length() >= 2 && (t.charAt(0) == '1' || t.charAt(0) == '2' || t.charAt(0) == '3'
                || t.charAt(0) == '4') && (t.charAt(1) == 'c' || t.charAt(1) == 'a')) {
            applyIndexedColor(t, s);
        } else if (t.equals("c") || t.startsWith("c&")) {
            s.primary = t.length() == 1 ? style.primary() : orElse(parseTagColor(t.substring(1), s.primary),
                    s.primary);
        } else if (t.startsWith("a") && t.length() >= 2 && Character.isDigit(t.charAt(1))) {
            if (draft.alignment == null) {
                draft.alignment = legacyAlignment((int) number(t.substring(1), 2));
            }
        } else {
            applyFlag(t, s, style);
        }
    }

    private static void applyFlag(String t, State s, SubtitleTrack.Style style) {
        char c = t.charAt(0);
        String rest = t.substring(1);
        boolean on = rest.isEmpty() ? false : number(rest, 0) != 0.0;
        boolean explicit = !rest.isEmpty();
        switch (c) {
            case 'b' -> {
                if (!t.startsWith("be") && !t.startsWith("blur") && !t.startsWith("bord")) {
                    s.bold = explicit ? number(rest, 0) > 0.0 : style.bold();
                }
            }
            case 'i' -> s.italic = explicit ? on : style.italic();
            case 'u' -> s.underline = explicit ? on : style.underline();
            case 's' -> s.strikeOut = explicit ? on : style.strikeOut();
            default -> {
            }
        }
    }

    private static void applyKaraoke(String t, State s) {
        SubtitleTrack.KaraokeKind kind;
        String digits;
        if (t.startsWith("kf")) {
            kind = SubtitleTrack.KaraokeKind.KF;
            digits = t.substring(2);
        } else if (t.startsWith("ko")) {
            kind = SubtitleTrack.KaraokeKind.KO;
            digits = t.substring(2);
        } else if (t.charAt(0) == 'K') {
            kind = SubtitleTrack.KaraokeKind.KF;
            digits = t.substring(1);
        } else {
            kind = SubtitleTrack.KaraokeKind.K;
            digits = t.substring(1);
        }
        if (digits.isEmpty() || !(Character.isDigit(digits.charAt(0)) || digits.charAt(0) == '.')) {
            return;
        }
        long length = Math.round(number(digits, 0) * 10.0);
        s.karaoke = kind;
        s.karaokeStart = s.karaokeClock;
        s.karaokeLength = length;
        s.karaokeClock += length;
    }

    private static void applyIndexedColor(String t, State s) {
        char index = t.charAt(0);
        String value = t.substring(2);
        if (t.charAt(1) == 'c') {
            if (value.isBlank()) {
                return;
            }
            switch (index) {
                case '1' -> s.primary = orElse(parseTagColor(value, s.primary), s.primary);
                case '2' -> s.secondary = orElse(parseTagColor(value, s.secondary), s.secondary);
                case '3' -> s.outlineColor = orElse(parseTagColor(value, s.outlineColor), s.outlineColor);
                default -> s.backColor = orElse(parseTagColor(value, s.backColor), s.backColor);
            }
            return;
        }
        Integer a = parseAlpha(value);
        if (a == null) {
            return;
        }
        switch (index) {
            case '1' -> s.primary = withAlpha(s.primary, a);
            case '2' -> s.secondary = withAlpha(s.secondary, a);
            case '3' -> s.outlineColor = withAlpha(s.outlineColor, a);
            default -> s.backColor = withAlpha(s.backColor, a);
        }
    }

    private static void applyGradient(String t, State s) {
        int open = t.indexOf('(');
        int close = t.lastIndexOf(')');
        if (open < 0 || close <= open) {
            return;
        }
        String[] colors = t.substring(open + 1, close).split(",");
        if (colors.length != 4) {
            return;
        }
        int[] corners = new int[4];
        for (int k = 0; k < 4; k++) {
            Integer c = parseTagColor(colors[k].strip(), s.primary);
            if (c == null) {
                return;
            }
            corners[k] = c;
        }
        s.gradient = corners;
    }

    private static SubtitleTrack.Transform parseTransform(String t, State s, long durationMs) {
        int open = t.indexOf('(');
        int close = t.lastIndexOf(')');
        if (open < 0 || close <= open) {
            return null;
        }
        String inner = t.substring(open + 1, close);
        int firstTag = inner.indexOf('\\');
        if (firstTag < 0) {
            return null;
        }
        String[] numbers = inner.substring(0, firstTag).split(",");
        List<Double> values = new ArrayList<>();
        for (String n : numbers) {
            if (!n.isBlank()) {
                values.add(number(n, 0));
            }
        }
        long start = 0;
        long end = durationMs;
        float accel = 1.0f;
        if (values.size() == 1) {
            accel = values.get(0).floatValue();
        } else if (values.size() == 2) {
            start = Math.round(values.get(0));
            end = Math.round(values.get(1));
        } else if (values.size() >= 3) {
            start = Math.round(values.get(0));
            end = Math.round(values.get(1));
            accel = values.get(2).floatValue();
        }
        Integer primary = null;
        Integer outlineColor = null;
        Float fontSize = null;
        Float outline = null;
        Float shadow = null;
        for (String tag : splitTags(inner.substring(firstTag))) {
            String x = tag.strip();
            if (x.startsWith("1c") || (x.startsWith("c") && !x.startsWith("clip"))) {
                primary = parseTagColor(x.startsWith("1c") ? x.substring(2) : x.substring(1), s.primary);
            } else if (x.startsWith("3c")) {
                outlineColor = parseTagColor(x.substring(2), s.outlineColor);
            } else if (x.startsWith("bord")) {
                outline = (float) number(x.substring(4), s.outline);
            } else if (x.startsWith("shad")) {
                shadow = (float) number(x.substring(4), s.shadow);
            } else if (x.startsWith("fs") && x.length() > 2 && Character.isDigit(x.charAt(2))) {
                fontSize = (float) number(x.substring(2), s.fontSize);
            }
        }
        return new SubtitleTrack.Transform(start, end, accel, primary, outlineColor, fontSize, outline, shadow);
    }

    private static float[] args(String tag) {
        int open = tag.indexOf('(');
        int close = tag.lastIndexOf(')');
        if (open < 0 || close <= open) {
            return new float[0];
        }
        String[] parts = tag.substring(open + 1, close).split(",");
        float[] out = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            out[i] = (float) number(parts[i], 0);
        }
        return out;
    }

    private static int orElse(Integer value, int fallback) {
        return value != null ? value : fallback;
    }

    private static int withAlpha(int argb, int assAlpha) {
        return ((255 - assAlpha) << 24) | (argb & 0x00FFFFFF);
    }

    /** Liest {@code &HAA&}; liefert den ASS-Wert (0 = deckend). */
    private static Integer parseAlpha(String value) {
        String v = value.strip().replace("&", "");
        if (v.regionMatches(true, 0, "H", 0, 1)) {
            v = v.substring(1);
        }
        try {
            return Integer.parseInt(v, 16) & 0xFF;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** Liest {@code &HBBGGRR&} und behält die Transparenz von {@code current}. */
    private static Integer parseTagColor(String value, int current) {
        String v = value.strip().replace("&", "");
        if (v.regionMatches(true, 0, "H", 0, 1)) {
            v = v.substring(1);
        }
        if (v.isEmpty()) {
            return null;
        }
        try {
            int bgr = Integer.parseInt(v, 16) & 0xFFFFFF;
            return (current & 0xFF000000) | ((bgr & 0xFF) << 16) | (bgr & 0xFF00) | ((bgr >> 16) & 0xFF);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** Liest Stilfarben {@code &HAABBGGRR} bzw. dezimales BGR; ASS-Alpha {@code 0} ist deckend. */
    static int parseColor(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        String v = value.strip();
        try {
            long raw;
            if (v.regionMatches(true, 0, "&H", 0, 2)) {
                raw = Long.parseLong(v.substring(2).replace("&", ""), 16);
            } else if (v.regionMatches(true, 0, "0x", 0, 2)) {
                raw = Long.parseLong(v.substring(2), 16);
            } else {
                raw = Long.parseLong(v) & 0xFFFFFFFFL;
            }
            int alpha = 255 - (int) ((raw >> 24) & 0xFF);
            int b = (int) ((raw >> 16) & 0xFF);
            int g = (int) ((raw >> 8) & 0xFF);
            int r = (int) (raw & 0xFF);
            return (alpha << 24) | (r << 16) | (g << 8) | b;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    /** Liest {@code H:MM:SS.cc} in Millisekunden. */
    static Long parseTime(String value) {
        if (value == null) {
            return null;
        }
        String[] parts = value.strip().split(":");
        if (parts.length != 3) {
            return null;
        }
        try {
            long hours = Long.parseLong(parts[0].strip());
            long minutes = Long.parseLong(parts[1].strip());
            double seconds = Double.parseDouble(parts[2].strip());
            return hours * 3_600_000L + minutes * 60_000L + Math.round(seconds * 1000.0);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static double number(String value, double fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value.strip());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
