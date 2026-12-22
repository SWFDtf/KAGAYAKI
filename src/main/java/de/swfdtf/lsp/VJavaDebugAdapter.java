package de.swfdtf.lsp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.swfdtf.parser.ScriptDebugger;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.WatchExpressionEvaluator;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Debug-Adapter für vJava nach dem Debug Adapter Protocol ({@code #5279}), nutzbar von VSCode und IntelliJ
 * (LSP4IJ/DAP-Clients). Das Protokoll läuft über dieselbe {@code Content-Length}-Rahmung wie LSP, aber mit
 * eigenem Nachrichtenformat ({@code seq}, {@code type}, {@code command}); es ist in reinem Java mit Gson umgesetzt.
 *
 * <p>Der Adapter verbindet Breakpoints, Schritte, Variablen und Watch-Ausdrücke mit dem
 * {@link ScriptDebugger} einer laufenden {@link ScriptRuntime}. Quellzeilen werden auf die Anweisungen eines Labels
 * abgebildet; eine Zeile ohne Anweisung rückt auf die nächste Zeile mit Anweisung vor (wie bei anderen Debuggern).
 * Breakpoints gelten für Anweisungen auf oberster Ebene eines Labels; Anweisungen in verschachtelten Blöcken
 * ({@code if}, {@code menu}) rücken auf die nächste Anweisung der obersten Ebene vor.</p>
 *
 * <p>Start: {@code java -cp … de.swfdtf.lsp.VJavaDebugAdapter [--stdio | --socket <port>]}. Mit {@code launch}
 * (Argument {@code program} = Projektordner oder {@code .vjava}-Datei) startet der Adapter eine eigene
 * Laufzeit; mit {@code attach} nutzt er das vom Host übergebene {@link DebugTarget} der laufenden Engine.</p>
 */
public final class VJavaDebugAdapter {

    private static final Gson GSON = new GsonBuilder().serializeNulls().disableHtmlEscaping().create();
    private static final int THREAD_ID = 1;
    private static final int GLOBALS_REFERENCE = 1;
    private static final int MAX_AUTO_STEPS = 200_000;

    /** Erzeugt das Ziel eines {@code launch}-Befehls aus dem Projektordner. */
    @FunctionalInterface
    public interface TargetFactory {

        /**
         * Legt das Ziel an.
         *
         * @param projectRoot Projektverzeichnis
         * @return Ziel mit eigener Laufzeit
         */
        DebugTarget launch(Path projectRoot);
    }

    private final TargetFactory factory;
    private final DebugTarget attachTarget;
    private DebugTarget target;
    private Path projectRoot;
    private String entryLabel;
    private OutputStream out;
    private int seq;
    private boolean started;
    private final AtomicBoolean stopReported = new AtomicBoolean();
    private final AtomicBoolean terminated = new AtomicBoolean();
    private final Map<String, Set<ScriptDebugger.Breakpoint>> breakpointsBySource = new HashMap<>();
    private final Map<Integer, Object> variableScopes = new LinkedHashMap<>();
    private int nextReference = GLOBALS_REFERENCE;
    private volatile boolean disconnected;

    /**
     * Erzeugt einen Adapter, der bei {@code launch} ein {@link HeadlessDebugTarget} anlegt.
     */
    public VJavaDebugAdapter() {
        this(HeadlessDebugTarget::new, null);
    }

    /**
     * Erzeugt einen Adapter mit eigener Zielfabrik und optionalem Ziel der laufenden Engine.
     *
     * @param factory      Fabrik für {@code launch}
     * @param attachTarget Ziel für {@code attach} (z. B. die laufende Engine) oder {@code null}
     */
    public VJavaDebugAdapter(TargetFactory factory, DebugTarget attachTarget) {
        this.factory = Objects.requireNonNull(factory, "factory");
        this.attachTarget = attachTarget;
    }

    /**
     * Bedient eine Verbindung bis zum {@code disconnect} oder Stromende.
     *
     * @param in  Eingabestrom des Clients
     * @param output Ausgabestrom zum Client
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public void run(InputStream in, OutputStream output) throws IOException {
        this.out = output;
        while (!disconnected) {
            JsonObject request = readMessage(in);
            if (request == null) {
                break;
            }
            if (!"request".equals(string(request, "type"))) {
                continue;
            }
            handle(request);
        }
        closeTarget();
    }

    private void closeTarget() {
        if (target != null) {
            target.close();
        }
    }

    // ---- Protokoll-Rahmung ----

    private static JsonObject readMessage(InputStream in) throws IOException {
        int length = -1;
        while (true) {
            String line = readLine(in);
            if (line == null) {
                return null;
            }
            if (line.isEmpty()) {
                if (length >= 0) {
                    break;
                }
                continue;
            }
            int colon = line.indexOf(':');
            if (colon > 0 && line.substring(0, colon).trim().toLowerCase(Locale.ROOT).equals("content-length")) {
                length = Integer.parseInt(line.substring(colon + 1).trim());
            }
        }
        byte[] body = in.readNBytes(length);
        if (body.length < length) {
            return null;
        }
        try {
            JsonElement e = JsonParser.parseString(new String(body, StandardCharsets.UTF_8));
            return e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
        } catch (JsonParseException e) {
            return new JsonObject();
        }
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        while (true) {
            int b = in.read();
            if (b < 0) {
                return buf.size() == 0 ? null : buf.toString(StandardCharsets.US_ASCII);
            }
            if (b == '\n') {
                String s = buf.toString(StandardCharsets.US_ASCII);
                return s.endsWith("\r") ? s.substring(0, s.length() - 1) : s;
            }
            buf.write(b);
        }
    }

    private synchronized void send(JsonObject message) {
        message.addProperty("seq", ++seq);
        byte[] body = GSON.toJson(message).getBytes(StandardCharsets.UTF_8);
        try {
            out.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            out.write(body);
            out.flush();
        } catch (IOException e) {
            disconnected = true;
        }
    }

    private void respond(JsonObject request, JsonObject body) {
        JsonObject r = new JsonObject();
        r.addProperty("type", "response");
        r.addProperty("request_seq", request.get("seq").getAsInt());
        r.addProperty("success", true);
        r.addProperty("command", string(request, "command"));
        if (body != null) {
            r.add("body", body);
        }
        send(r);
    }

    private void fail(JsonObject request, String message) {
        JsonObject r = new JsonObject();
        r.addProperty("type", "response");
        r.addProperty("request_seq", request.get("seq").getAsInt());
        r.addProperty("success", false);
        r.addProperty("command", string(request, "command"));
        r.addProperty("message", message);
        send(r);
    }

    private void event(String name, JsonObject body) {
        JsonObject e = new JsonObject();
        e.addProperty("type", "event");
        e.addProperty("event", name);
        if (body != null) {
            e.add("body", body);
        }
        send(e);
    }

    private static String string(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }

    // ---- Befehle ----

    private void handle(JsonObject request) {
        String command = string(request, "command");
        JsonObject args = request.has("arguments") && request.get("arguments").isJsonObject()
                ? request.getAsJsonObject("arguments") : new JsonObject();
        try {
            switch (command == null ? "" : command) {
                case "initialize" -> initialize(request);
                case "launch" -> launch(request, args);
                case "attach" -> attach(request);
                case "setBreakpoints" -> setBreakpoints(request, args);
                case "setExceptionBreakpoints" -> respond(request, new JsonObject());
                case "configurationDone" -> configurationDone(request);
                case "threads" -> threads(request);
                case "stackTrace" -> stackTrace(request);
                case "scopes" -> scopes(request);
                case "variables" -> variables(request, args);
                case "evaluate" -> evaluate(request, args);
                case "continue" -> resume(request, Step.CONTINUE, true);
                case "next" -> resume(request, Step.OVER, false);
                case "stepIn" -> resume(request, Step.INTO, false);
                case "stepOut" -> resume(request, Step.OUT, false);
                case "stepBack", "reverseContinue" -> stepBack(request, "reverseContinue".equals(command));
                case "disconnect", "terminate" -> disconnect(request);
                default -> fail(request, "Unbekannter Befehl: " + command);
            }
        } catch (RuntimeException e) {
            fail(request, String.valueOf(e.getMessage()));
        }
    }

    private void initialize(JsonObject request) {
        JsonObject caps = new JsonObject();
        caps.addProperty("supportsConfigurationDoneRequest", true);
        caps.addProperty("supportsConditionalBreakpoints", true);
        caps.addProperty("supportsHitConditionalBreakpoints", true);
        caps.addProperty("supportsEvaluateForHovers", true);
        caps.addProperty("supportsStepBack", true);
        caps.addProperty("supportsTerminateRequest", true);
        respond(request, caps);
        event("initialized", null);
    }

    private void launch(JsonObject request, JsonObject args) {
        String program = string(args, "program");
        if (program == null || program.isBlank()) {
            fail(request, "launch erwartet das Argument 'program' (Projektordner oder .vjava-Datei)");
            return;
        }
        Path p = Path.of(program).toAbsolutePath().normalize();
        projectRoot = Files.isDirectory(p) ? p : projectRootOf(p);
        entryLabel = string(args, "entryLabel");
        target = factory.launch(projectRoot);
        bind();
        respond(request, null);
    }

    private void attach(JsonObject request) {
        if (attachTarget == null) {
            fail(request, "Keine laufende Engine verbunden");
            return;
        }
        target = attachTarget;
        started = true;
        Path root = target.runtime().getProjectAst().projectRoot();
        projectRoot = root != null ? root.toAbsolutePath().normalize() : Path.of(".").toAbsolutePath().normalize();
        bind();
        respond(request, null);
    }

    private void bind() {
        target.debugger().addStopListener(this::reportStop);
    }

    private static Path projectRootOf(Path file) {
        Path dir = file.getParent();
        for (Path d = dir; d != null; d = d.getParent()) {
            if (Files.isRegularFile(d.resolve("project.vjava.json"))) {
                return d;
            }
        }
        return dir;
    }

    private void setBreakpoints(JsonObject request, JsonObject args) {
        requireTarget();
        JsonObject source = args.getAsJsonObject("source");
        String sourcePath = source == null ? null : string(source, "path");
        if (sourcePath == null) {
            fail(request, "setBreakpoints erwartet source.path");
            return;
        }
        Path file = Path.of(sourcePath).toAbsolutePath().normalize();
        ScriptDebugger debugger = target.debugger();
        Set<ScriptDebugger.Breakpoint> previous = breakpointsBySource.remove(file.toString());
        if (previous != null) {
            previous.forEach(bp -> debugger.removeBreakpoint(bp.label(), bp.statementIndex()));
        }
        Set<ScriptDebugger.Breakpoint> added = new LinkedHashSet<>();
        JsonArray result = new JsonArray();
        JsonArray wanted = args.has("breakpoints") ? args.getAsJsonArray("breakpoints") : new JsonArray();
        for (JsonElement el : wanted) {
            JsonObject want = el.getAsJsonObject();
            result.add(placeBreakpoint(debugger, file, want, added));
        }
        breakpointsBySource.put(file.toString(), added);
        JsonObject body = new JsonObject();
        body.add("breakpoints", result);
        respond(request, body);
    }

    private JsonObject placeBreakpoint(ScriptDebugger debugger, Path file, JsonObject want,
                                       Set<ScriptDebugger.Breakpoint> added) {
        int line = want.get("line").getAsInt();
        JsonObject out = new JsonObject();
        Location loc = locate(file, line);
        if (loc == null) {
            out.addProperty("verified", false);
            out.addProperty("line", line);
            out.addProperty("message", "Keine Anweisung ab dieser Zeile");
            return out;
        }
        String condition = string(want, "condition");
        String hit = string(want, "hitCondition");
        try {
            ScriptDebugger.HitCondition hitCondition = hit == null || hit.isBlank()
                    ? null : ScriptDebugger.HitCondition.parse(hit);
            String predicate = condition == null || condition.isBlank() ? null : condition;
            ScriptDebugger.Breakpoint bp = predicate == null && hitCondition == null
                    ? debugger.addBreakpoint(loc.label(), loc.index())
                    : debugger.addBreakpoint(loc.label(), loc.index(), predicate, hitCondition);
            added.add(bp);
            out.addProperty("verified", true);
            out.addProperty("line", loc.line());
        } catch (IllegalArgumentException e) {
            out.addProperty("verified", false);
            out.addProperty("line", line);
            out.addProperty("message", e.getMessage());
        }
        return out;
    }

    private record Location(String label, int index, int line) {
    }

    /** Bildet eine Quellzeile auf die erste Anweisung ab Zeile {@code line} ab. */
    private Location locate(Path file, int line) {
        Location best = null;
        for (VJavaAst.LabelNode label : target.runtime().getProjectAst().labels().values()) {
            List<VJavaAst.Statement> statements = label.statements();
            for (int i = 0; i < statements.size(); i++) {
                VJavaAst.Statement st = statements.get(i);
                if (!sameFile(st.sourceFile(), file) || st.lineNumber() < line) {
                    continue;
                }
                if (best == null || st.lineNumber() < best.line()) {
                    best = new Location(label.name(), i, st.lineNumber());
                }
            }
        }
        return best;
    }

    private boolean sameFile(String sourceFile, Path file) {
        if (sourceFile == null) {
            return false;
        }
        Path p = Path.of(sourceFile);
        if (!p.isAbsolute() && projectRoot != null) {
            p = projectRoot.resolve(p);
        }
        return p.toAbsolutePath().normalize().equals(file);
    }

    private void configurationDone(JsonObject request) {
        requireTarget();
        respond(request, null);
        if (!started) {
            started = true;
            stopReported.set(false);
            target.startScript(entryLabel);
            afterResume();
        }
    }

    private void threads(JsonObject request) {
        JsonObject t = new JsonObject();
        t.addProperty("id", THREAD_ID);
        t.addProperty("name", "vJava-Skript");
        JsonArray arr = new JsonArray();
        arr.add(t);
        JsonObject body = new JsonObject();
        body.add("threads", arr);
        respond(request, body);
    }

    private void stackTrace(JsonObject request) {
        requireTarget();
        ScriptRuntime rt = target.runtime();
        JsonArray frames = new JsonArray();
        int id = 0;
        Optional<VJavaAst.Statement> at = target.debugger().getPausedStatement();
        String current = rt.getCurrentLabel();
        if (at.isPresent()) {
            frames.add(frame(id++, current == null ? "<start>" : current, at.get().sourceFile(),
                    at.get().lineNumber()));
        } else if (current != null) {
            VJavaAst.LabelNode label = rt.getProjectAst().labels().get(current);
            frames.add(frame(id++, current, label == null ? null : label.sourceFile(),
                    label == null ? 1 : label.lineNumber()));
        }
        List<String> callers = rt.getCallStackLabels();
        for (int i = callers.size() - 1; i >= 0; i--) {
            VJavaAst.LabelNode label = rt.getProjectAst().labels().get(callers.get(i));
            frames.add(frame(id++, callers.get(i), label == null ? null : label.sourceFile(),
                    label == null ? 1 : label.lineNumber()));
        }
        JsonObject body = new JsonObject();
        body.add("stackFrames", frames);
        body.addProperty("totalFrames", frames.size());
        respond(request, body);
    }

    private JsonObject frame(int id, String name, String sourceFile, int line) {
        JsonObject f = new JsonObject();
        f.addProperty("id", id);
        f.addProperty("name", name);
        f.addProperty("line", Math.max(1, line));
        f.addProperty("column", 1);
        if (sourceFile != null) {
            Path p = Path.of(sourceFile);
            if (!p.isAbsolute() && projectRoot != null) {
                p = projectRoot.resolve(p);
            }
            JsonObject src = new JsonObject();
            src.addProperty("name", p.getFileName().toString());
            src.addProperty("path", p.toAbsolutePath().normalize().toString());
            f.add("source", src);
        }
        return f;
    }

    private void scopes(JsonObject request) {
        variableScopes.clear();
        nextReference = GLOBALS_REFERENCE;
        JsonObject scope = new JsonObject();
        scope.addProperty("name", "Variablen");
        scope.addProperty("variablesReference", GLOBALS_REFERENCE);
        scope.addProperty("expensive", false);
        variableScopes.put(GLOBALS_REFERENCE, "globals");
        JsonArray arr = new JsonArray();
        arr.add(scope);
        JsonObject body = new JsonObject();
        body.add("scopes", arr);
        respond(request, body);
    }

    private void variables(JsonObject request, JsonObject args) {
        requireTarget();
        int ref = args.get("variablesReference").getAsInt();
        Object node = variableScopes.get(ref);
        Map<String, Object> entries = new LinkedHashMap<>();
        if ("globals".equals(node)) {
            new TreeMap<>(target.runtime().getStateStore().snapshotMap()).forEach(entries::put);
        } else if (node instanceof Map<?, ?> map) {
            map.forEach((k, v) -> entries.put(String.valueOf(k), v));
        } else if (node instanceof List<?> list) {
            for (int i = 0; i < list.size(); i++) {
                entries.put("[" + i + "]", list.get(i));
            }
        }
        JsonArray arr = new JsonArray();
        entries.forEach((name, value) -> arr.add(variable(name, value)));
        JsonObject body = new JsonObject();
        body.add("variables", arr);
        respond(request, body);
    }

    private JsonObject variable(String name, Object value) {
        JsonObject v = new JsonObject();
        v.addProperty("name", name);
        v.addProperty("value", display(value));
        v.addProperty("type", value == null ? "null" : value.getClass().getSimpleName());
        int ref = 0;
        if (value instanceof Map<?, ?> || value instanceof List<?>) {
            ref = ++nextReference;
            variableScopes.put(ref, value);
        }
        v.addProperty("variablesReference", ref);
        return v;
    }

    private static String display(Object value) {
        if (value instanceof String s) {
            return "\"" + s + "\"";
        }
        if (value instanceof Map<?, ?> m) {
            return "{" + m.size() + " Einträge}";
        }
        if (value instanceof List<?> l) {
            return "[" + l.size() + " Elemente]";
        }
        return String.valueOf(value);
    }

    private void evaluate(JsonObject request, JsonObject args) {
        requireTarget();
        String expression = string(args, "expression");
        if (expression == null || expression.isBlank()) {
            fail(request, "Leerer Ausdruck");
            return;
        }
        ScriptRuntime rt = target.runtime();
        WatchExpressionEvaluator evaluator = new WatchExpressionEvaluator();
        evaluator.add(expression.trim());
        var results = evaluator.evaluate(rt.getStateStore(), rt.getPersistentAccess());
        var result = results.get(0);
        if (result.diagnostic() != null) {
            fail(request, result.diagnostic());
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("result", display(result.value()));
        int ref = 0;
        if (result.value() instanceof Map<?, ?> || result.value() instanceof List<?>) {
            ref = ++nextReference;
            variableScopes.put(ref, result.value());
        }
        body.addProperty("variablesReference", ref);
        respond(request, body);
    }

    // ---- Fortsetzen und Schritte ----

    private enum Step { CONTINUE, OVER, INTO, OUT }

    private void resume(JsonObject request, Step step, boolean reportAllThreads) {
        requireTarget();
        JsonObject body = new JsonObject();
        if (reportAllThreads) {
            body.addProperty("allThreadsContinued", true);
        }
        respond(request, body);
        stopReported.set(false);
        ScriptRuntime rt = target.runtime();
        ScriptDebugger dbg = target.debugger();
        target.execute(() -> {
            switch (step) {
                case CONTINUE -> dbg.continueExecution(rt);
                case OVER -> dbg.stepOver(rt);
                case INTO -> dbg.stepInto(rt);
                case OUT -> stepOut(rt, dbg);
            }
        });
        afterResume();
    }

    private void stepOut(ScriptRuntime rt, ScriptDebugger dbg) {
        int depth = rt.getCallStackDepth();
        if (depth == 0) {
            dbg.continueExecution(rt);
            return;
        }
        int guard = 0;
        while (rt.getCallStackDepth() >= depth && rt.getStatus() != ScriptRuntime.Status.ENDED
                && guard++ < MAX_AUTO_STEPS) {
            dbg.stepOver(rt);
            if (rt.getStatus() == ScriptRuntime.Status.WAITING_MENU
                    || rt.getStatus() == ScriptRuntime.Status.WAITING_INPUT) {
                break;
            }
        }
    }

    private void stepBack(JsonObject request, boolean toBreakpoint) {
        requireTarget();
        respond(request, null);
        stopReported.set(false);
        ScriptDebugger dbg = target.debugger();
        boolean[] ok = new boolean[1];
        target.execute(() -> ok[0] = toBreakpoint ? dbg.reverseContinue() : dbg.stepBack());
        if (ok[0]) {
            reportStop("step");
        } else {
            respondOutput("Keine Historie zum Zurückgehen");
            reportStop("step");
        }
    }

    /** Treibt eine nicht von der Engine bewegte Laufzeit durch Dialoge, bis sie anhält oder endet. */
    private void afterResume() {
        ScriptRuntime rt = target.runtime();
        ScriptDebugger dbg = target.debugger();
        if (target.autoAdvance()) {
            target.execute(() -> drive(rt, dbg));
        }
        if (rt.getStatus() == ScriptRuntime.Status.ENDED && !dbg.isPaused()) {
            finish();
        } else if (dbg.isPaused()) {
            reportStop();
        }
    }

    private static void drive(ScriptRuntime rt, ScriptDebugger dbg) {
        int guard = 0;
        while (!dbg.isPaused() && rt.getStatus() != ScriptRuntime.Status.ENDED && guard++ < MAX_AUTO_STEPS) {
            switch (rt.getStatus()) {
                case WAITING_MENU -> chooseFirst(rt);
                case WAITING_INPUT -> rt.submitInput("Player");
                case PAUSING -> rt.advance();
                default -> dbg.continueExecution(rt);
            }
        }
    }

    private static void chooseFirst(ScriptRuntime rt) {
        ScriptRuntime.MenuPrompt menu = rt.getActiveMenu();
        if (menu != null) {
            for (ScriptRuntime.ChoiceOption o : menu.options()) {
                if (o.visible() && o.enabled()) {
                    rt.choose(o.index());
                    return;
                }
            }
        }
        throw new IllegalStateException("Menü ohne wählbare Option");
    }

    private void reportStop() {
        reportStop(target.debugger().getLastHitBreakpoint().isPresent() ? "breakpoint" : "step");
    }

    private void reportStop(String reason) {
        if (!stopReported.compareAndSet(false, true)) {
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("reason", reason);
        body.addProperty("threadId", THREAD_ID);
        body.addProperty("allThreadsStopped", true);
        event("stopped", body);
    }

    private void respondOutput(String text) {
        JsonObject body = new JsonObject();
        body.addProperty("category", "console");
        body.addProperty("output", text + "\n");
        event("output", body);
    }

    private void finish() {
        if (terminated.compareAndSet(false, true)) {
            JsonObject exited = new JsonObject();
            exited.addProperty("exitCode", 0);
            event("exited", exited);
            event("terminated", null);
        }
    }

    private void disconnect(JsonObject request) {
        respond(request, null);
        disconnected = true;
        if (terminated.compareAndSet(false, true)) {
            event("terminated", null);
        }
    }

    private void requireTarget() {
        if (target == null) {
            throw new IllegalStateException("Keine Sitzung: zuerst launch oder attach senden");
        }
    }

    /**
     * Startet den Adapter über Standard-Ein-/Ausgabe oder einen lokalen Socket.
     *
     * @param args {@code --stdio} (Standard) oder {@code --socket <port>}
     * @throws IOException bei Verbindungsfehlern
     */
    public static void main(String[] args) throws IOException {
        if (args.length >= 2 && args[0].equals("--socket")) {
            try (ServerSocket server = new ServerSocket(Integer.parseInt(args[1]), 1,
                    InetAddress.getLoopbackAddress());
                 Socket client = server.accept()) {
                new VJavaDebugAdapter().run(client.getInputStream(), client.getOutputStream());
            }
        } else {
            new VJavaDebugAdapter().run(System.in, System.out);
        }
    }
}
