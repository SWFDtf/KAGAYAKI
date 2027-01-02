package de.swfdtf.tools;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Untertitel als SRT, WebVTT und ASS ({@code #2688}); {@code {color=#rrggbb}} bleibt als Farbe erhalten. */
public final class SubtitleExporter {

    private static final Pattern COLOR = Pattern.compile("\\{color=#([0-9a-fA-F]{6})}");
    private static final Pattern OTHER_TAG = Pattern.compile("\\{(?!/?color)[^{}]*}");

    private SubtitleExporter() {
    }

    /**
     * Schreibt SubRip.
     *
     * @param cues Untertitel
     * @return SubRip-Text
     */
    public static String srt(List<VoiceSubtitleSyncService.SubtitleCue> cues) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < cues.size(); i++) {
            VoiceSubtitleSyncService.SubtitleCue cue = cues.get(i);
            out.append(i + 1).append('\n').append(timecode(cue.startMs(), ',')).append(" --> ")
                    .append(timecode(cue.endMs(), ',')).append('\n').append(html(cue.text())).append("\n\n");
        }
        return out.toString();
    }

    /**
     * Schreibt WebVTT.
     *
     * @param cues Untertitel
     * @return WebVTT-Text
     */
    public static String vtt(List<VoiceSubtitleSyncService.SubtitleCue> cues) {
        StringBuilder out = new StringBuilder("WEBVTT\n\n");
        for (VoiceSubtitleSyncService.SubtitleCue cue : cues) {
            // WebVTT kennt keine freien Farben im Text, deshalb entfallen die Farb-Tags.
            out.append(timecode(cue.startMs(), '.')).append(" --> ").append(timecode(cue.endMs(), '.')).append('\n')
                    .append(plain(cue.text()).replace("&", "&amp;").replace("<", "&lt;")).append("\n\n");
        }
        return out.toString();
    }

    /**
     * Schreibt ASS.
     *
     * @param cues Untertitel
     * @return Advanced-SubStation-Alpha-Text
     */
    public static String ass(List<VoiceSubtitleSyncService.SubtitleCue> cues) {
        StringBuilder out = new StringBuilder("""
                [Script Info]
                ScriptType: v4.00+
                PlayResX: 1920
                PlayResY: 1080

                [V4+ Styles]
                Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, \
                Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, \
                Alignment, MarginL, MarginR, MarginV, Encoding
                Style: Default,Arial,48,&H00FFFFFF,&H000000FF,&H00000000,&H00000000,0,0,0,0,100,100,0,0,1,2,0,2,\
                40,40,40,1

                [Events]
                Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
                """);
        for (VoiceSubtitleSyncService.SubtitleCue cue : cues) {
            Matcher m = COLOR.matcher(OTHER_TAG.matcher(cue.text()).replaceAll(""));
            String text = m.replaceAll(r -> {
                String rgb = r.group(1);
                // ASS schreibt Farben in der Reihenfolge Blau, Grün, Rot.
                return Matcher.quoteReplacement("{\\c&H" + rgb.substring(4) + rgb.substring(2, 4)
                        + rgb.substring(0, 2) + "&}");
            }).replace("{/color}", "{\\r}").replace("\n", "\\N");
            out.append("Dialogue: 0,").append(assTime(cue.startMs())).append(',').append(assTime(cue.endMs()))
                    .append(",Default,,0,0,0,,").append(text).append('\n');
        }
        return out.toString();
    }

    private static String plain(String text) {
        return text.replaceAll("\\{/?[^{}]*}", "");
    }

    private static String html(String text) {
        return COLOR.matcher(OTHER_TAG.matcher(text).replaceAll("")).replaceAll("<font color=\"#$1\">")
                .replace("{/color}", "</font>");
    }

    static String timecode(long ms, char fraction) {
        return String.format(Locale.ROOT, "%02d:%02d:%02d%c%03d", ms / 3_600_000, ms / 60_000 % 60,
                ms / 1000 % 60, fraction, ms % 1000);
    }

    private static String assTime(long ms) {
        return String.format(Locale.ROOT, "%d:%02d:%02d.%02d", ms / 3_600_000, ms / 60_000 % 60, ms / 1000 % 60,
                ms % 1000 / 10);
    }
}
