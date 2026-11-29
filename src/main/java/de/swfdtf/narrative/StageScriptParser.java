package de.swfdtf.narrative;

import de.swfdtf.math.Easing;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Parser und Compiler deklarativer {@code @stage}-Regieblöcke für Cutscenes ({@code #4225}).
 *
 * <pre>{@code
 * @stage intro {
 *     cam pos 0 1.6 8 target 0 1 0 fov 50
 *     pose snow pos -1 0 0 rot 0 0 0 scale 1
 *     light key color 1 0.9 0.8 intensity 1.2
 *     wait 0.5
 *     cam pos 2 1.6 6 fov 40 over 2.0 ease ease_in_out
 *     pose snow rot 0 45 0 over 1.5 ease ease_out
 *     wait 2.0
 * }
 * }</pre>
 *
 * <p>Befehle werden durch Zeilenumbruch oder {@code ;} getrennt, {@code #}/{@code //} leiten Kommentare ein.
 * Befehle ohne {@code wait} dazwischen starten im selben Frame (parallel); {@code wait <s>} rückt den Zeitcursor
 * vor. {@code over <s>} legt die Tween-Dauer fest (Standard 0 = Sprung), {@code ease <name>} die Kurve
 * ({@code linear}, {@code ease}, {@code ease_in}, {@code ease_out}, {@code ease_in_out}, {@code smoothstep}).
 * Sekunden werden einmalig per {@link Math#round(double)} auf ganze Frames der festen Bildrate abgebildet; nicht
 * angegebene Kanäle behalten ihren Wert. Ein neuer Befehl auf einer laufenden Spur startet vom aktuell
 * interpolierten Wert.</p>
 */
public final class StageScriptParser {

    private StageScriptParser() {
    }

    /**
     * Parst und kompiliert einen {@code @stage}-Block.
     *
     * @param source Quelltext ab {@code @stage}
     * @param fps    feste Bildrate ({@code > 0})
     * @return kompilierte Timeline
     * @throws IllegalArgumentException bei Syntaxfehlern (mit 1-basierter Befehlszeile)
     */
    public static StageTimeline parse(String source, int fps) {
        Objects.requireNonNull(source, "source");
        if (fps <= 0) {
            throw new IllegalArgumentException("fps muss > 0 sein");
        }
        String text = source.strip();
        if (!text.startsWith("@stage")) {
            throw new IllegalArgumentException("Regieblock muss mit '@stage' beginnen");
        }
        int open = text.indexOf('{');
        int close = text.lastIndexOf('}');
        if (open < 0 || close < open || !text.substring(close + 1).isBlank()) {
            throw new IllegalArgumentException("Regieblock benötigt '{ ... }'");
        }
        String name = text.substring("@stage".length(), open).strip();
        if (name.isEmpty()) {
            name = "stage";
        }
        String body = text.substring(open + 1, close);

        Map<String, List<StageTimeline.Segment>> tracks = new LinkedHashMap<>();
        int cursor = 0;
        int total = 0;
        String[] lines = body.split("\n", -1);
        int firstLine = 1 + (int) text.substring(0, open + 1).chars().filter(c -> c == '\n').count();
        for (int ln = 0; ln < lines.length; ln++) {
            String line = stripComment(lines[ln]);
            for (String command : line.split(";")) {
                String[] w = command.strip().split("\\s+");
                if (w.length == 0 || w[0].isEmpty()) {
                    continue;
                }
                int lineNo = firstLine + ln;
                try {
                    switch (w[0]) {
                        case "wait" -> {
                            if (w.length != 2) {
                                throw new IllegalArgumentException("'wait <sekunden>' erwartet");
                            }
                            cursor += frames(w[1], fps);
                            total = Math.max(total, cursor);
                        }
                        case "cam" -> total = Math.max(total, keyframe(tracks, StageTimeline.CAMERA, w, 1,
                                cursor, fps));
                        case "pose" -> total = Math.max(total, keyframe(tracks,
                                StageTimeline.POSE_PREFIX + word(w, 1), w, 2, cursor, fps));
                        case "light" -> total = Math.max(total, keyframe(tracks,
                                StageTimeline.LIGHT_PREFIX + word(w, 1), w, 2, cursor, fps));
                        default -> throw new IllegalArgumentException("unbekannter Regiebefehl '" + w[0] + "'");
                    }
                } catch (IllegalArgumentException ex) {
                    throw new IllegalArgumentException("@stage " + name + " Zeile " + lineNo + ": "
                            + ex.getMessage(), ex);
                }
            }
        }
        return new StageTimeline(name, fps, total, tracks);
    }

    private static int keyframe(Map<String, List<StageTimeline.Segment>> tracks, String track, String[] w,
                                int start, int cursor, int fps) {
        List<StageTimeline.Segment> segments = tracks.computeIfAbsent(track, t -> new ArrayList<>());
        int channels = StageTimeline.channels(track);
        float[] from = new float[channels];
        new StageTimeline(track, fps, 0, Map.of(track, segments)).sample(track, cursor, from);
        float[] to = from.clone();
        int duration = 0;
        Easing.EaseType ease = Easing.EaseType.LINEAR;
        int i = start;
        boolean any = false;
        while (i < w.length) {
            String key = w[i++];
            switch (key) {
                case "over" -> duration = frames(word(w, i++), fps);
                case "ease" -> ease = easeOf(word(w, i++));
                default -> {
                    int[] slot = slot(track, key);
                    int count = slot[1];
                    if ("scale".equals(key) && (i + 1 >= w.length || !isNumber(w[i + 1]))) {
                        float uniform = number(word(w, i++));
                        to[slot[0]] = uniform;
                        to[slot[0] + 1] = uniform;
                        to[slot[0] + 2] = uniform;
                    } else {
                        for (int c = 0; c < count; c++) {
                            to[slot[0] + c] = number(word(w, i++));
                        }
                    }
                    any = true;
                }
            }
        }
        if (!any) {
            throw new IllegalArgumentException("Regiebefehl ohne Eigenschaft");
        }
        segments.add(new StageTimeline.Segment(cursor, cursor + duration, from, to, ease));
        return cursor + duration;
    }

    private static int[] slot(String track, String key) {
        if (StageTimeline.CAMERA.equals(track)) {
            return switch (key) {
                case "pos" -> new int[] {0, 3};
                case "target" -> new int[] {3, 3};
                case "fov" -> new int[] {6, 1};
                default -> throw new IllegalArgumentException("unbekannte Kamera-Eigenschaft '" + key + "'");
            };
        }
        if (track.startsWith(StageTimeline.POSE_PREFIX)) {
            return switch (key) {
                case "pos" -> new int[] {0, 3};
                case "rot" -> new int[] {3, 3};
                case "scale" -> new int[] {6, 3};
                default -> throw new IllegalArgumentException("unbekannte Posen-Eigenschaft '" + key + "'");
            };
        }
        return switch (key) {
            case "color" -> new int[] {0, 3};
            case "intensity" -> new int[] {3, 1};
            default -> throw new IllegalArgumentException("unbekannte Licht-Eigenschaft '" + key + "'");
        };
    }

    private static Easing.EaseType easeOf(String name) {
        try {
            return Easing.EaseType.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("unbekannte Easing-Kurve '" + name + "'", ex);
        }
    }

    private static int frames(String seconds, int fps) {
        double s = number(seconds);
        if (s < 0) {
            throw new IllegalArgumentException("negative Dauer " + seconds);
        }
        return Math.toIntExact(Math.round(s * fps));
    }

    private static String word(String[] w, int i) {
        if (i >= w.length) {
            throw new IllegalArgumentException("unerwartetes Befehlsende");
        }
        return w[i];
    }

    private static boolean isNumber(String s) {
        try {
            Float.parseFloat(s);
            return true;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private static float number(String s) {
        try {
            float v = Float.parseFloat(s);
            if (!Float.isFinite(v)) {
                throw new IllegalArgumentException("Zahl erwartet: " + s);
            }
            return v;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Zahl erwartet: " + s, ex);
        }
    }

    private static String stripComment(String line) {
        int hash = line.indexOf('#');
        int slashes = line.indexOf("//");
        int cut = line.length();
        if (hash >= 0) {
            cut = Math.min(cut, hash);
        }
        if (slashes >= 0) {
            cut = Math.min(cut, slashes);
        }
        return line.substring(0, cut);
    }
}
