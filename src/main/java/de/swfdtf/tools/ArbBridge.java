package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wandelt eine {@code translate <sprache> strings:}-Datei in Flutter-{@code .arb} und zurück ({@code #2737}).
 * Die Kommentarzeilen über {@code old} werden zur {@code description}. Der ARB-Schlüssel ist der Quelltext.
 */
public final class ArbBridge {

    private static final Pattern LINE = Pattern.compile(
            "\\s*(?:#\\s?(.*)|(old|new)\\s+\"((?:[^\"\\\\]|\\\\.)*)\")\\s*");

    private ArbBridge() {
    }

    /**
     * Erzeugt ARB aus einer Übersetzungsdatei.
     *
     * @param vjava  Übersetzungsdatei
     * @param locale Sprachkürzel für {@code @@locale}
     * @return ARB-Text
     */
    public static String toArb(String vjava, String locale) {
        JsonObject arb = new JsonObject();
        arb.addProperty("@@locale", locale);
        StringBuilder description = new StringBuilder();
        String source = null;
        for (String line : vjava.split("\n")) {
            Matcher m = LINE.matcher(line);
            if (!m.matches()) {
                continue;
            }
            if (m.group(1) != null) {
                description.append(description.isEmpty() ? "" : "\n").append(m.group(1));
            } else if (m.group(2).equals("old")) {
                source = unescape(m.group(3));
            } else if (source != null) {
                arb.addProperty(source, unescape(m.group(3)));
                if (!description.isEmpty()) {
                    JsonObject meta = new JsonObject();
                    meta.addProperty("description", description.toString());
                    arb.add("@" + source, meta);
                    description.setLength(0);
                }
                source = null;
            }
        }
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(arb);
    }

    /**
     * Erzeugt eine Übersetzungsdatei aus ARB.
     *
     * @param arb      ARB-Text
     * @param language Name des {@code translate}-Blocks
     * @return Übersetzungsdatei
     */
    public static String toVJava(String arb, String language) {
        JsonObject root = JsonParser.parseString(arb).getAsJsonObject();
        Map<String, String> pairs = new LinkedHashMap<>();
        root.entrySet().stream().filter(e -> !e.getKey().startsWith("@"))
                .forEach(e -> pairs.put(e.getKey(), e.getValue().getAsString()));
        StringBuilder out = new StringBuilder("translate ").append(language).append(" strings:\n");
        pairs.forEach((source, target) -> {
            JsonElement meta = root.get("@" + source);
            if (meta != null && meta.getAsJsonObject().has("description")) {
                meta.getAsJsonObject().get("description").getAsString().lines()
                        .forEach(line -> out.append("    # ").append(line).append('\n'));
            }
            out.append("    old \"").append(PoPotBridge.escape(source))
                    .append("\"\n    new \"").append(PoPotBridge.escape(target)).append("\"\n");
        });
        return out.toString();
    }

    private static String unescape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                char next = text.charAt(++i);
                out.append(next == 'n' ? '\n' : next == 't' ? '\t' : next);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
