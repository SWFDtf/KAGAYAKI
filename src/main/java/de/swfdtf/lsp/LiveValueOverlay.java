package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Live-Werte aus dem laufenden Spiel ({@code #5418}): merkt sich je Skriptzeile die bei jedem Durchlauf sichtbaren
 * Variablenwerte als Zeitachse und liefert sie als LSP-Inlay-Hints. Anschluss über {@link #attach(ScriptRuntime)}
 * und {@link VJavaLanguageServer#liveValues(LiveValueOverlay)} im selben Prozess.
 */
public final class LiveValueOverlay {

    private static final int HISTORY = 100;
    private static final Pattern IDENTIFIER = Pattern.compile("(?<![\\p{L}\\p{N}_.])[\\p{L}_][\\p{L}\\p{N}_]*");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\[([\\p{L}_][\\p{L}\\p{N}_]*)]");

    /**
     * Ein Durchlauf einer Zeile.
     *
     * @param sequence laufende Nummer über alle Zeilen (Zeitachse)
     * @param values   Variablenname zu Wert nach Ausführung der Zeile
     */
    public record Sample(long sequence, Map<String, String> values) {
    }

    private record Line(Path file, int line) {
    }

    private final Map<Line, Deque<Sample>> timeline = new HashMap<>();
    private final Map<Line, Long> passes = new HashMap<>();
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private long sequence;

    /** Erzeugt ein leeres Overlay. */
    public LiveValueOverlay() {
    }

    /**
     * Beobachtet die Ausführung einer Laufzeit.
     *
     * @param runtime Laufzeit des Spiels
     */
    public void attach(ScriptRuntime runtime) {
        Objects.requireNonNull(runtime, "runtime");
        Path root = runtime.getProjectAst().projectRoot();
        Function<String, String> lookup = name -> runtime.getStateStore().has(name)
                ? String.valueOf(runtime.getStateStore().get(name)) : null;
        runtime.setExecutionObserver(statement -> observe(statement, root, lookup));
    }

    /**
     * Registriert einen Rückruf nach jedem aufgezeichneten Durchlauf.
     *
     * @param listener Rückruf
     */
    public void onUpdate(Runnable listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Liefert die Zeitachse einer Zeile.
     *
     * @param file Skriptdatei
     * @param line Zeile (1-basiert)
     * @return Durchläufe, älteste zuerst
     */
    public synchronized List<Sample> timeline(Path file, int line) {
        return List.copyOf(timeline.getOrDefault(new Line(normalize(file), line), new ArrayDeque<>()));
    }

    private void observe(VJavaAst.Statement statement, Path root, Function<String, String> state) {
        Map<String, String> values = new LinkedHashMap<>();
        String file;
        int line;
        switch (statement) {
            case VJavaAst.SetVarStatement set -> {
                read(set.varName(), state, values);
                identifiers(set.expression(), state, values);
                file = set.sourceFile();
                line = set.lineNumber();
            }
            case VJavaAst.IfStatement branch -> {
                branch.branches().forEach(b -> identifiers(b.conditionExpr(), state, values));
                file = branch.sourceFile();
                line = branch.lineNumber();
            }
            case VJavaAst.SayStatement say -> {
                Matcher m = PLACEHOLDER.matcher(say.text() == null ? "" : say.text());
                while (m.find()) {
                    read(m.group(1), state, values);
                }
                file = say.sourceFile();
                line = say.lineNumber();
            }
            default -> {
                return;
            }
        }
        if (file == null) {
            return;
        }
        synchronized (this) {
            Line key = new Line(normalize(root.resolve(file)), line);
            Deque<Sample> history = timeline.computeIfAbsent(key, k -> new ArrayDeque<>());
            history.add(new Sample(++sequence, values));
            passes.merge(key, 1L, Long::sum);
            if (history.size() > HISTORY) {
                history.removeFirst();
            }
        }
        listeners.forEach(Runnable::run);
    }

    private static void identifiers(String expression, Function<String, String> state, Map<String, String> out) {
        if (expression == null) {
            return;
        }
        Matcher m = IDENTIFIER.matcher(expression.replaceAll("\"[^\"]*\"|'[^']*'", ""));
        while (m.find()) {
            read(m.group(), state, out);
        }
    }

    private static void read(String name, Function<String, String> state, Map<String, String> out) {
        String value = state.apply(name);
        if (value != null) {
            out.put(name, value);
        }
    }

    private static Path normalize(Path path) {
        return path.toAbsolutePath().normalize();
    }

    /** Inlay-Hints eines Dokuments: Beschriftung mit den letzten Werten, Tooltip mit der Zeitachse. */
    synchronized JsonArray hints(String uri, String text, JsonObject range) {
        JsonArray out = new JsonArray();
        if (text == null || !uri.startsWith("file:")) {
            return out;
        }
        Path file = normalize(Path.of(URI.create(uri)));
        String[] lines = text.split("\n", -1);
        int from = range.getAsJsonObject("start").get("line").getAsInt();
        int to = Math.min(range.getAsJsonObject("end").get("line").getAsInt(), lines.length - 1);
        for (int i = Math.max(0, from); i <= to; i++) {
            Line key = new Line(file, i + 1);
            Deque<Sample> history = timeline.get(key);
            if (history == null || history.getLast().values().isEmpty()) {
                continue;
            }
            List<String> parts = new ArrayList<>();
            history.getLast().values().forEach((k, v) -> parts.add(k + " = " + v));
            StringBuilder tooltip = new StringBuilder();
            history.forEach(s -> tooltip.append('#').append(s.sequence()).append(' ').append(s.values()).append('\n'));
            JsonObject position = new JsonObject();
            position.addProperty("line", i);
            position.addProperty("character", lines[i].replace("\r", "").length());
            JsonObject hint = new JsonObject();
            hint.add("position", position);
            hint.addProperty("label", String.join(", ", parts) + " (" + passes.get(key) + "×)");
            hint.addProperty("paddingLeft", true);
            hint.addProperty("tooltip", tooltip.toString());
            out.add(hint);
        }
        return out;
    }
}
