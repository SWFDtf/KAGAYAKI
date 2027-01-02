package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Zwei-Zeilen-Grenze und Lesetempo von Untertiteln ({@code #2690}). */
public final class SubtitleReadabilityCheck {

    /** Höchstzahl der Zeilen je Untertitel. */
    public static final int MAX_LINES = 2;
    /** Höchstzahl der Zeichen je Zeile. */
    public static final int MAX_CHARS_PER_LINE = 42;
    /** Höchstes Lesetempo in Zeichen je Sekunde. */
    public static final double MAX_CPS = 20.0;

    private SubtitleReadabilityCheck() {
    }

    /**
     * Prüft die Lesbarkeit der Untertitel.
     *
     * @param cues Untertitel
     * @return {@code SUBTITLE_LINE_LIMIT} und {@code SUBTITLE_CPS} mit Timecode und Überschuss
     */
    public static List<QaFinding> check(List<VoiceSubtitleSyncService.SubtitleCue> cues) {
        List<QaFinding> out = new ArrayList<>();
        for (VoiceSubtitleSyncService.SubtitleCue cue : cues) {
            String at = SubtitleExporter.timecode(cue.startMs(), '.');
            List<String> lines = wrap(cue.text());
            if (lines.size() > MAX_LINES) {
                int excess = lines.stream().skip(MAX_LINES).mapToInt(String::length).sum();
                out.add(new QaFinding("SUBTITLE_LINE_LIMIT", VJavaLinter.Severity.WARNING,
                        at + ": " + lines.size() + " Zeilen, " + excess + " Zeichen zu viel"));
            }
            int chars = cue.text().replace("\n", "").length();
            double seconds = Math.max(0.001, (cue.endMs() - cue.startMs()) / 1000.0);
            if (chars / seconds > MAX_CPS) {
                out.add(new QaFinding("SUBTITLE_CPS", VJavaLinter.Severity.WARNING,
                        String.format(Locale.ROOT, "%s: %.1f Zeichen/s, %d Zeichen zu viel", at, chars / seconds,
                                chars - (int) (MAX_CPS * seconds))));
            }
        }
        return out;
    }

    private static List<String> wrap(String text) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n")) {
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                if (line.length() > 0 && line.length() + 1 + word.length() > MAX_CHARS_PER_LINE) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                line.append(line.length() > 0 ? " " : "").append(word);
            }
            lines.add(line.toString());
        }
        return lines;
    }
}
