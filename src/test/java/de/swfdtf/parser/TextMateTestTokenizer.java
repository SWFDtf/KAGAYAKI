package de.swfdtf.parser;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Minimale TextMate-Engine für Tests ({@code #5298}): zeilenweise Tokenisierung mit {@code match}, {@code begin}/
 * {@code end}, {@code captures}, {@code name}, {@code contentName} und {@code include} (Repository-Regeln;
 * externe Grammatiken wie {@code source.java} bleiben leer). Regeln werden mit {@code java.util.regex}
 * ausgewertet. Die Engine ersetzt keine Prüfung in VS Code, belegt aber, dass die erzeugte Grammatik die
 * erwarteten Szenen vergibt.
 */
final class TextMateTestTokenizer {

    /**
     * Token einer Zeile.
     *
     * @param line   Zeilennummer (1-basiert)
     * @param start  Beginn in der Zeile
     * @param end    Ende in der Zeile
     * @param text   Text
     * @param scopes Szenen von außen nach innen (ohne Wurzelszene)
     */
    record Token(int line, int start, int end, String text, List<String> scopes) {
    }

    private record Frame(JsonObject rule, String contentName, Pattern end) {
    }

    private final JsonObject repository;
    private final JsonArray rootPatterns;
    private final String rootScope;
    private final Map<String, Pattern> cache = new HashMap<>();

    TextMateTestTokenizer(String grammarJson) {
        JsonObject root = JsonParser.parseString(grammarJson).getAsJsonObject();
        this.repository = root.getAsJsonObject("repository");
        this.rootPatterns = root.getAsJsonArray("patterns");
        this.rootScope = root.get("scopeName").getAsString();
    }

    private Pattern pattern(String regex) {
        return cache.computeIfAbsent(regex, Pattern::compile);
    }

    /** Alle Regeln, die an dieser Stelle eine Alternative sind (Includes aufgelöst). */
    private void flatten(JsonArray patterns, List<JsonObject> out) {
        for (JsonElement e : patterns) {
            JsonObject p = e.getAsJsonObject();
            if (p.has("include")) {
                String target = p.get("include").getAsString();
                if (target.startsWith("#")) {
                    JsonObject rule = repository.getAsJsonObject(target.substring(1));
                    if (rule == null) {
                        throw new IllegalStateException("Unbekannte Regel " + target);
                    }
                    if (rule.has("match") || rule.has("begin")) {
                        out.add(rule);
                    } else if (rule.has("patterns")) {
                        flatten(rule.getAsJsonArray("patterns"), out);
                    }
                }
                // Externe Grammatik (source.java, source.glsl): bleibt unaufgelöst.
            } else {
                out.add(p);
            }
        }
    }

    List<Token> tokenize(String text) {
        List<Token> tokens = new ArrayList<>();
        List<Frame> stack = new ArrayList<>();
        String[] lines = text.split("\r?\n", -1);
        for (int ln = 0; ln < lines.length; ln++) {
            tokenizeLine(lines[ln], ln + 1, stack, tokens);
            // Zeilenbegrenzte Regeln enden durch "|$" selbst; andere (Java-Blöcke, Textblöcke) laufen weiter.
        }
        return tokens;
    }

    private List<String> scopes(List<Frame> stack, boolean content) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < stack.size(); i++) {
            Frame f = stack.get(i);
            if (f.rule.has("name")) {
                out.add(f.rule.get("name").getAsString());
            }
            if (f.contentName != null && (content || i < stack.size() - 1)) {
                out.add(f.contentName);
            }
        }
        return out;
    }

    private void tokenizeLine(String line, int ln, List<Frame> stack, List<Token> out) {
        int pos = 0;
        int guard = 0;
        while (true) {
            if (++guard > 10_000) {
                throw new IllegalStateException("Endlosschleife in Zeile " + ln + ": " + line);
            }
            JsonArray patterns = stack.isEmpty() ? rootPatterns : stack.get(stack.size() - 1).rule.has("patterns")
                    ? stack.get(stack.size() - 1).rule.getAsJsonArray("patterns") : new JsonArray();
            List<JsonObject> rules = new ArrayList<>();
            flatten(patterns, rules);

            Matcher best = null;
            JsonObject bestRule = null;
            boolean bestIsEnd = false;
            if (!stack.isEmpty()) {
                Matcher m = stack.get(stack.size() - 1).end.matcher(line);
                if (m.find(pos)) {
                    best = m;
                    bestIsEnd = true;
                }
            }
            for (JsonObject rule : rules) {
                String regex = rule.has("match") ? rule.get("match").getAsString() : rule.get("begin").getAsString();
                Matcher m = pattern(regex).matcher(line);
                if (m.find(pos) && (best == null || m.start() < best.start())) {
                    best = m;
                    bestRule = rule;
                    bestIsEnd = false;
                }
            }
            if (best == null) {
                emit(out, ln, line, pos, line.length(), scopes(stack, true));
                return;
            }
            emit(out, ln, line, pos, best.start(), scopes(stack, true));
            int end = best.end();
            if (bestIsEnd) {
                Frame frame = stack.get(stack.size() - 1);
                emitCaptures(out, ln, line, best, frame.rule.has("endCaptures")
                        ? frame.rule.getAsJsonObject("endCaptures") : null, scopes(stack, false), true);
                stack.remove(stack.size() - 1);
            } else if (bestRule.has("match")) {
                List<String> base = scopes(stack, true);
                List<String> ruleScopes = new ArrayList<>(base);
                if (bestRule.has("name")) {
                    ruleScopes.add(bestRule.get("name").getAsString());
                }
                JsonObject caps = bestRule.has("captures") ? bestRule.getAsJsonObject("captures") : null;
                emitCaptures(out, ln, line, best, caps, ruleScopes, false);
            } else {
                JsonObject caps = bestRule.has("beginCaptures") ? bestRule.getAsJsonObject("beginCaptures")
                        : bestRule.has("captures") ? bestRule.getAsJsonObject("captures") : null;
                List<String> ruleScopes = new ArrayList<>(scopes(stack, true));
                if (bestRule.has("name")) {
                    ruleScopes.add(bestRule.get("name").getAsString());
                }
                emitCaptures(out, ln, line, best, caps, ruleScopes, false);
                String endRegex = bestRule.get("end").getAsString();
                stack.add(new Frame(bestRule, bestRule.has("contentName")
                        ? bestRule.get("contentName").getAsString() : null, pattern(endRegex)));
            }
            if (end == best.start() && !bestIsEnd && bestRule.has("match")) {
                end = pos + 1; // leere Übereinstimmung: Fortschritt erzwingen
            }
            pos = Math.max(end, pos);
            if (pos > line.length()) {
                return;
            }
        }
    }

    private void emit(List<Token> out, int ln, String line, int from, int to, List<String> scopes) {
        if (to > from) {
            out.add(new Token(ln, from, to, line.substring(from, to), scopes));
        }
    }

    private void emitCaptures(List<Token> out, int ln, String line, Matcher m, JsonObject captures,
                              List<String> scopes, boolean isEnd) {
        int start = m.start();
        int end = m.end();
        List<String> whole = new ArrayList<>(scopes);
        if (isEnd && captures != null && captures.has("0")) {
            whole.add(captures.getAsJsonObject("0").get("name").getAsString());
        } else if (!isEnd && captures != null && captures.has("0")) {
            whole.add(captures.getAsJsonObject("0").get("name").getAsString());
        }
        if (captures == null || captures.keySet().stream().allMatch("0"::equals)) {
            emit(out, ln, line, start, end, whole);
            return;
        }
        int pos = start;
        for (int g = 1; g <= m.groupCount(); g++) {
            if (m.start(g) < 0 || !captures.has(Integer.toString(g))) {
                continue;
            }
            emit(out, ln, line, pos, m.start(g), scopes);
            List<String> s = new ArrayList<>(scopes);
            s.add(captures.getAsJsonObject(Integer.toString(g)).get("name").getAsString());
            emit(out, ln, line, m.start(g), m.end(g), s);
            pos = m.end(g);
        }
        emit(out, ln, line, pos, end, scopes);
    }

    String rootScope() {
        return rootScope;
    }

    /** Textuelle Darstellung für Snapshots: ein Token je Zeile, Leerraum-Tokens ohne Szene entfallen. */
    static String render(List<Token> tokens) {
        StringBuilder sb = new StringBuilder();
        for (Token t : merge(tokens)) {
            if (t.text().isBlank() && t.scopes().isEmpty()) {
                continue;
            }
            sb.append(t.line()).append(':').append(t.start()).append('-').append(t.end()).append(' ')
                    .append(t.text().replace("\\", "\\\\").replace("\n", "\\n")).append(" | ")
                    .append(String.join(" ", t.scopes())).append('\n');
        }
        return sb.toString();
    }

    private static List<Token> merge(List<Token> tokens) {
        List<Token> out = new ArrayList<>();
        for (Token t : tokens) {
            Token last = out.isEmpty() ? null : out.get(out.size() - 1);
            if (last != null && last.line() == t.line() && last.end() == t.start()
                    && last.scopes().equals(t.scopes())) {
                out.set(out.size() - 1, new Token(t.line(), last.start(), t.end(), last.text() + t.text(),
                        t.scopes()));
            } else {
                out.add(t);
            }
        }
        return out;
    }
}
