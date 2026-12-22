package de.swfdtf.lsp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptDebugger;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft den {@link VJavaDebugAdapter} ({@code #5279}) mit einem DAP-Client über Streams: Ein Breakpoint auf einer
 * Quellzeile hält das laufende Skript an genau dieser Zeile an. Ein echter VSCode-Client ist nicht beteiligt.
 */
@Timeout(60)
class VJavaDebugAdapterTest {

    private static final String SCRIPT = """
            label start:
                $score = 1
                "Erste Zeile"
                $score = 2
                "Zweite Zeile"
                $score = 3
                "Ende"
            """;

    private static final String LOOP = """
            label start:
                $i = 0
                jump loop

            label loop:
                $i += 1
                $mark = $i
                if $i < 6:
                    jump loop
                "Ende"
            """;

    /** DAP-Client mit Hintergrundleser. */
    private static final class Client implements AutoCloseable {
        private static final Gson GSON = new Gson();
        final PipedOutputStream toAdapter = new PipedOutputStream();
        final PipedInputStream fromAdapter = new PipedInputStream(1 << 20);
        final BlockingQueue<JsonObject> responses = new LinkedBlockingQueue<>();
        final BlockingQueue<JsonObject> events = new LinkedBlockingQueue<>();
        final Thread adapterThread;
        final Thread readerThread;
        int seq;

        Client(VJavaDebugAdapter adapter) throws IOException {
            PipedInputStream adapterIn = new PipedInputStream(toAdapter, 1 << 20);
            PipedOutputStream adapterOut = new PipedOutputStream(fromAdapter);
            adapterThread = new Thread(() -> {
                try {
                    adapter.run(adapterIn, adapterOut);
                    adapterOut.close();
                } catch (IOException e) {
                    // Test beendet
                }
            }, "dap-adapter");
            adapterThread.setDaemon(true);
            adapterThread.start();
            readerThread = new Thread(this::readLoop, "dap-client-reader");
            readerThread.setDaemon(true);
            readerThread.start();
        }

        private void readLoop() {
            try {
                while (true) {
                    JsonObject m = read(fromAdapter);
                    if (m == null) {
                        return;
                    }
                    ("event".equals(m.get("type").getAsString()) ? events : responses).add(m);
                }
            } catch (IOException e) {
                // Verbindung geschlossen
            }
        }

        private static JsonObject read(InputStream in) throws IOException {
            int length = -1;
            while (true) {
                ByteArrayOutputStream line = new ByteArrayOutputStream();
                int b;
                while ((b = in.read()) >= 0 && b != '\n') {
                    line.write(b);
                }
                if (b < 0) {
                    return null;
                }
                String s = line.toString(StandardCharsets.US_ASCII).strip();
                if (s.isEmpty()) {
                    break;
                }
                if (s.toLowerCase().startsWith("content-length:")) {
                    length = Integer.parseInt(s.substring(15).trim());
                }
            }
            return JsonParser.parseString(new String(in.readNBytes(length), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }

        JsonObject request(String command, JsonObject args) throws Exception {
            JsonObject r = new JsonObject();
            int id = ++seq;
            r.addProperty("seq", id);
            r.addProperty("type", "request");
            r.addProperty("command", command);
            r.add("arguments", args == null ? new JsonObject() : args);
            byte[] body = GSON.toJson(r).getBytes(StandardCharsets.UTF_8);
            toAdapter.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            toAdapter.write(body);
            toAdapter.flush();
            JsonObject resp = responses.poll(20, TimeUnit.SECONDS);
            assertNotNull(resp, "Antwort auf " + command);
            assertEquals(id, resp.get("request_seq").getAsInt());
            return resp;
        }

        JsonObject event(String name) throws Exception {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (System.nanoTime() < deadline) {
                JsonObject e = events.poll(100, TimeUnit.MILLISECONDS);
                if (e != null && name.equals(e.get("event").getAsString())) {
                    return e;
                }
            }
            throw new AssertionError("Ereignis " + name + " blieb aus");
        }

        @Override
        public void close() throws IOException {
            toAdapter.close();
        }
    }

    private Path project;
    private Client client;

    @BeforeEach
    void setUp(@TempDir Path dir) throws IOException {
        project = dir;
    }

    @AfterEach
    void tearDown() throws IOException {
        if (client != null) {
            client.close();
        }
    }

    private Path script(String text) throws IOException {
        Path file = project.resolve("main.vjava");
        Files.writeString(file, text, StandardCharsets.UTF_8);
        return file;
    }

    private static JsonObject obj(Object... kv) {
        JsonObject o = new JsonObject();
        for (int i = 0; i < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v instanceof JsonElement e) {
                o.add((String) kv[i], e);
            } else if (v instanceof Number n) {
                o.addProperty((String) kv[i], n);
            } else if (v instanceof Boolean b) {
                o.addProperty((String) kv[i], b);
            } else {
                o.addProperty((String) kv[i], String.valueOf(v));
            }
        }
        return o;
    }

    private static JsonArray arr(JsonElement... items) {
        JsonArray a = new JsonArray();
        for (JsonElement e : items) {
            a.add(e);
        }
        return a;
    }

    private JsonObject setBreakpoints(Path file, JsonObject... bps) throws Exception {
        return client.request("setBreakpoints", obj("source", obj("path", file.toString()),
                "breakpoints", arr(bps)));
    }

    private int topFrameLine() throws Exception {
        JsonObject st = client.request("stackTrace", obj("threadId", 1));
        return st.getAsJsonObject("body").getAsJsonArray("stackFrames").get(0).getAsJsonObject()
                .get("line").getAsInt();
    }

    private JsonObject variables() throws Exception {
        JsonObject scopes = client.request("scopes", obj("frameId", 0));
        int ref = scopes.getAsJsonObject("body").getAsJsonArray("scopes").get(0).getAsJsonObject()
                .get("variablesReference").getAsInt();
        JsonObject vars = client.request("variables", obj("variablesReference", ref));
        JsonObject byName = new JsonObject();
        for (JsonElement e : vars.getAsJsonObject("body").getAsJsonArray("variables")) {
            byName.addProperty(e.getAsJsonObject().get("name").getAsString(),
                    e.getAsJsonObject().get("value").getAsString());
        }
        return byName;
    }

    @Test
    void breakpointOnSourceLineHaltsTheRunningScriptAtThatLine() throws Exception {
        Path file = script(SCRIPT);
        client = new Client(new VJavaDebugAdapter());
        JsonObject init = client.request("initialize", obj("adapterID", "vjava"));
        assertTrue(init.get("success").getAsBoolean());
        assertTrue(init.getAsJsonObject("body").get("supportsConfigurationDoneRequest").getAsBoolean());
        client.event("initialized");
        assertTrue(client.request("launch", obj("program", file.toString())).get("success").getAsBoolean());

        JsonObject bp = setBreakpoints(file, obj("line", 4));
        JsonObject first = bp.getAsJsonObject("body").getAsJsonArray("breakpoints").get(0).getAsJsonObject();
        assertTrue(first.get("verified").getAsBoolean());
        assertEquals(4, first.get("line").getAsInt());

        client.request("configurationDone", null);
        JsonObject stopped = client.event("stopped");
        assertEquals("breakpoint", stopped.getAsJsonObject("body").get("reason").getAsString());

        assertEquals(4, topFrameLine(), "angehalten an der Breakpoint-Zeile");
        JsonObject st = client.request("stackTrace", obj("threadId", 1));
        JsonObject source = st.getAsJsonObject("body").getAsJsonArray("stackFrames").get(0).getAsJsonObject()
                .getAsJsonObject("source");
        assertEquals(file.toRealPath().toString(), Path.of(source.get("path").getAsString()).toRealPath().toString());
        JsonObject vars = variables();
        assertEquals("1", vars.get("score").getAsString(), "Zeile 4 ist noch nicht ausgeführt");

        // Watch-Ausdruck
        JsonObject eval = client.request("evaluate", obj("expression", "$score + 10", "context", "watch"));
        assertTrue(eval.get("success").getAsBoolean(), eval.toString());
        assertTrue(eval.getAsJsonObject("body").get("result").getAsString().startsWith("11"));

        // Step: nächste Anweisung ist die Dialogzeile 5
        client.request("next", obj("threadId", 1));
        assertEquals("step", client.event("stopped").getAsJsonObject("body").get("reason").getAsString());
        assertEquals(5, topFrameLine());
        assertEquals("2", variables().get("score").getAsString());

        client.request("continue", obj("threadId", 1));
        client.event("terminated");
    }

    @Test
    void lineWithoutStatementMovesToNextStatementLine() throws Exception {
        Path file = script("label start:\n    $a = 1\n\n    # Kommentar\n    $b = 2\n    \"Ende\"\n");
        client = new Client(new VJavaDebugAdapter());
        client.request("initialize", obj());
        client.request("launch", obj("program", file.toString()));
        JsonObject bp = setBreakpoints(file, obj("line", 3), obj("line", 99));
        JsonArray list = bp.getAsJsonObject("body").getAsJsonArray("breakpoints");
        assertTrue(list.get(0).getAsJsonObject().get("verified").getAsBoolean());
        assertEquals(5, list.get(0).getAsJsonObject().get("line").getAsInt());
        assertFalse(list.get(1).getAsJsonObject().get("verified").getAsBoolean());
    }

    @Test
    void conditionalAndHitCountBreakpointsStopAtTheRightIteration() throws Exception {
        Path file = script(LOOP);
        client = new Client(new VJavaDebugAdapter());
        client.request("initialize", obj());
        client.request("launch", obj("program", file.toString()));
        setBreakpoints(file, obj("line", 7, "condition", "$i > 2", "hitCondition", "== 2"));
        client.request("configurationDone", null);
        client.event("stopped");
        // Zutreffend ab i = 3; der zweite zutreffende Durchlauf ist i = 4.
        assertEquals("4", variables().get("i").getAsString());
        client.request("continue", obj("threadId", 1));
        client.event("terminated");
    }

    @Test
    void resettingBreakpointsRemovesTheOldOnes() throws Exception {
        Path file = script(SCRIPT);
        client = new Client(new VJavaDebugAdapter());
        client.request("initialize", obj());
        client.request("launch", obj("program", file.toString()));
        setBreakpoints(file, obj("line", 4));
        setBreakpoints(file);
        client.request("configurationDone", null);
        client.event("terminated");
    }

    @Test
    void unknownCommandAndMissingSessionFail() throws Exception {
        client = new Client(new VJavaDebugAdapter());
        client.request("initialize", obj());
        assertFalse(client.request("bogus", null).get("success").getAsBoolean());
        assertFalse(client.request("stackTrace", obj("threadId", 1)).get("success").getAsBoolean());
        assertFalse(client.request("launch", obj()).get("success").getAsBoolean());
    }

    /** Engine-Thread-Simulation: eine Schleife treibt die Laufzeit und führt Aufgaben des Adapters selbst aus. */
    private static final class LiveEngineTarget implements DebugTarget {
        final ScriptRuntime runtime;
        final ScriptDebugger debugger = new ScriptDebugger();
        final ConcurrentLinkedQueue<FutureTask<Void>> tasks = new ConcurrentLinkedQueue<>();
        final AtomicBoolean running = new AtomicBoolean(true);
        final CountDownLatch go = new CountDownLatch(1);
        final Thread engine;

        LiveEngineTarget(Path root) {
            runtime = new ScriptRuntime(ProjectScanner.scan(root));
            debugger.attach(runtime);
            engine = new Thread(this::loop, "fake-engine-thread");
            engine.setDaemon(true);
            engine.start();
        }

        private void loop() {
            try {
                go.await();
            } catch (InterruptedException e) {
                return;
            }
            runtime.start();
            while (running.get()) {
                FutureTask<Void> t = tasks.poll();
                if (t != null) {
                    t.run();
                    continue;
                }
                if (!debugger.isPaused() && runtime.getStatus() != ScriptRuntime.Status.ENDED) {
                    debugger.continueExecution(runtime);
                }
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }

        @Override
        public ScriptRuntime runtime() {
            return runtime;
        }

        @Override
        public ScriptDebugger debugger() {
            return debugger;
        }

        @Override
        public void execute(Runnable task) {
            FutureTask<Void> f = new FutureTask<>((Callable<Void>) () -> {
                task.run();
                return null;
            });
            tasks.add(f);
            try {
                f.get(20, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public boolean autoAdvance() {
            return false;
        }

        @Override
        public void close() {
            running.set(false);
        }
    }

    @Test
    void attachedAdapterHaltsAnEngineThatDrivesItselfAndResumesIt() throws Exception {
        Path file = script("label start:\n    $a = 1\n    $b = 2\n    $c = 3\n");
        LiveEngineTarget engine = new LiveEngineTarget(project);
        client = new Client(new VJavaDebugAdapter(root -> engine, engine));
        client.request("initialize", obj());
        assertTrue(client.request("attach", obj()).get("success").getAsBoolean());
        JsonObject bp = setBreakpoints(file, obj("line", 3));
        assertTrue(bp.getAsJsonObject("body").getAsJsonArray("breakpoints").get(0).getAsJsonObject()
                .get("verified").getAsBoolean());
        client.request("configurationDone", null);

        engine.go.countDown();
        JsonObject stopped = client.event("stopped");
        assertEquals("breakpoint", stopped.getAsJsonObject("body").get("reason").getAsString());
        assertEquals(3, topFrameLine());
        assertEquals("1", variables().get("a").getAsString());
        assertFalse(variables().has("b"), "Zeile 3 ist noch nicht ausgeführt");

        client.request("continue", obj("threadId", 1));
        client.event("terminated");
        assertEquals(ScriptRuntime.Status.ENDED, engine.runtime.getStatus());
    }
}
