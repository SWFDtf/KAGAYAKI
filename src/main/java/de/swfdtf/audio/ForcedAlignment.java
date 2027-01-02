package de.swfdtf.audio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code #2689}: Wort-Zeitstempel aus Montreal Forced Aligner ({@code TextGrid} oder JSON) und WhisperX (JSON),
 * damit der Typewriter der Sprachausgabe folgt. Die Datei liegt neben der Aufnahme als {@code name.TextGrid}
 * oder {@code name.words.json}.
 */
public final class ForcedAlignment {

    /**
     * Ein gesprochenes Wort.
     *
     * @param text  Wort
     * @param start Beginn in Sekunden
     */
    public record Word(String text, double start) {
    }

    private static final Pattern INTERVAL = Pattern.compile(
            "xmin\\s*=\\s*([\\d.]+)\\s*xmax\\s*=\\s*[\\d.]+\\s*text\\s*=\\s*\"((?:[^\"]|\"\")*)\"");

    private ForcedAlignment() {
    }

    /**
     * Liest die Wortspur eines {@code TextGrid} im langen Format.
     *
     * @param content Dateiinhalt
     * @return Wörter ohne Pausen
     */
    public static List<Word> parseTextGrid(String content) {
        int tier = content.indexOf("name = \"words\"");
        String words = tier < 0 ? content : content.substring(tier);
        int next = words.indexOf("item [", 1);
        Matcher m = INTERVAL.matcher(next < 0 ? words : words.substring(0, next));
        List<Word> result = new ArrayList<>();
        while (m.find()) {
            String text = m.group(2).replace("\"\"", "\"").trim();
            if (!text.isEmpty()) {
                result.add(new Word(text, Double.parseDouble(m.group(1))));
            }
        }
        return result;
    }

    /**
     * Liest WhisperX ({@code word_segments} oder {@code segments[].words}) und MFA ({@code tiers.words.entries}).
     *
     * @param json Dateiinhalt
     * @return Wörter mit Zeitstempel
     * @throws RuntimeException bei ungültigem JSON
     */
    public static List<Word> parseJson(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        List<Word> result = new ArrayList<>();
        if (root.has("tiers")) {
            for (JsonElement e : root.getAsJsonObject("tiers").getAsJsonObject("words").getAsJsonArray("entries")) {
                JsonArray entry = e.getAsJsonArray();
                add(result, entry.get(2).getAsString(), entry.get(0).getAsDouble());
            }
        } else if (root.has("word_segments")) {
            addWords(result, root.getAsJsonArray("word_segments"));
        } else if (root.has("segments")) {
            for (JsonElement segment : root.getAsJsonArray("segments")) {
                addWords(result, segment.getAsJsonObject().getAsJsonArray("words"));
            }
        }
        return result;
    }

    private static void addWords(List<Word> result, JsonArray words) {
        for (JsonElement e : words) {
            JsonObject word = e.getAsJsonObject();
            // WhisperX lässt bei Zahlen und Sonderzeichen den Zeitstempel weg.
            if (word.has("start") && !word.get("start").isJsonNull()) {
                add(result, word.get("word").getAsString(), word.get("start").getAsDouble());
            }
        }
    }

    private static void add(List<Word> result, String text, double start) {
        if (!text.isBlank() && !text.startsWith("<")) {
            result.add(new Word(text.trim(), start));
        }
    }

    /**
     * Lädt die Zeitstempel neben einer Aufnahme.
     *
     * @param voice Pfad der Audiodatei
     * @return Wörter, leer ohne lesbare Datei
     */
    public static List<Word> forVoice(Path voice) {
        String name = voice.getFileName().toString();
        String stem = name.substring(0, name.lastIndexOf('.') < 0 ? name.length() : name.lastIndexOf('.'));
        try {
            Path grid = voice.resolveSibling(stem + ".TextGrid");
            if (Files.isRegularFile(grid)) {
                return parseTextGrid(Files.readString(grid, StandardCharsets.UTF_8));
            }
            Path json = voice.resolveSibling(stem + ".words.json");
            return Files.isRegularFile(json) ? parseJson(Files.readString(json, StandardCharsets.UTF_8)) : List.of();
        } catch (IOException | RuntimeException ex) {
            return List.of();
        }
    }

    // Zeichenweise, damit die Länge gleich bleibt ("İ" würde sonst zu zwei Zeichen).
    private static String lower(String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            chars[i] = Character.toLowerCase(chars[i]);
        }
        return new String(chars);
    }

    /**
     * Verteilt die Wortzeiten auf die Zeichen des angezeigten Textes. Ein Wort erscheint bei seinem Beginn
     * Zeichen für Zeichen bis zum nächsten Wort, höchstens 30 ms je Zeichen.
     *
     * @param plain Text ohne Auszeichnungen
     * @param words Zeitstempel in Sprechreihenfolge
     * @return Zeit je Zeichen in Sekunden, {@code null}, wenn die Wörter nicht zum Text passen
     */
    public static double[] charTimes(String plain, List<Word> words) {
        if (words.isEmpty()) {
            return null;
        }
        String lower = lower(plain);
        int[] from = new int[words.size() + 1];
        int cursor = 0;
        for (int i = 0; i < words.size(); i++) {
            String word = lower(words.get(i).text()).replaceAll("^\\p{P}+|\\p{P}+$", "");
            int at = lower.indexOf(word, cursor);
            if (word.isEmpty() || at < 0) {
                return null;
            }
            from[i] = at;
            cursor = at + word.length();
        }
        from[0] = 0;
        from[words.size()] = plain.length();
        double[] times = new double[plain.length()];
        for (int i = 0; i < words.size(); i++) {
            double start = words.get(i).start();
            double until = i + 1 < words.size() ? words.get(i + 1).start() : Double.MAX_VALUE;
            int length = from[i + 1] - from[i];
            double step = Math.min(0.03, (until - start) / Math.max(1, length));
            for (int c = 0; c < length; c++) {
                times[from[i] + c] = start + c * step;
            }
        }
        return times;
    }
}
