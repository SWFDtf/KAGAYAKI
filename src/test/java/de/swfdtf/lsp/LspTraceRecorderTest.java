package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5328}: Der Trace lässt sich im Chrome-Trace-Format exportieren und zeigt
 * Query-Hierarchien als verschachtelte Spans. Das Öffnen in {@code chrome://tracing} selbst wird hier nicht
 * ausgeführt; geprüft wird das Format, auf das {@code chrome://tracing} zugreift.
 */
@Timeout(30)
class LspTraceRecorderTest {

    @Test
    void disabledRecorderRecordsNothing() {
        LspTraceRecorder rec = new LspTraceRecorder();
        try (LspTraceRecorder.Span s = rec.begin("textDocument/completion")) {
            assertEquals(false, rec.enabled());
        }
        assertTrue(rec.events().isEmpty());
    }

    @Test
    void nestedQueriesFormHierarchyInTrace() {
        LspTraceRecorder rec = new LspTraceRecorder(true);
        try (LspTraceRecorder.Span outer = rec.begin("textDocument/completion")) {
            spin(2_000_000);
            try (LspTraceRecorder.Span inner = rec.begin("query:symbols")) {
                spin(2_000_000);
            }
            try (LspTraceRecorder.Span inner = rec.begin("query:types")) {
                spin(2_000_000);
            }
        }
        List<LspTraceRecorder.Event> events = rec.events();
        assertEquals(3, events.size());
        LspTraceRecorder.Event outer = events.get(2);
        assertEquals("textDocument/completion", outer.name());
        assertEquals(0, outer.depth());
        for (LspTraceRecorder.Event inner : events.subList(0, 2)) {
            assertEquals(1, inner.depth());
            assertTrue(inner.startMicros() >= outer.startMicros());
            assertTrue(inner.startMicros() + inner.durationMicros() <= outer.startMicros() + outer.durationMicros() + 1,
                    "inneres Span muss im äußeren liegen");
        }
    }

    @Test
    void chromeTraceJsonHasRequiredTraceEventFields() {
        LspTraceRecorder rec = new LspTraceRecorder(true);
        try (LspTraceRecorder.Span s = rec.begin("initialize")) {
            spin(100_000);
        }
        JsonObject root = JsonParser.parseString(rec.toChromeTraceJson()).getAsJsonObject();
        assertEquals("ms", root.get("displayTimeUnit").getAsString());
        JsonArray events = root.getAsJsonArray("traceEvents");
        assertEquals(1, events.size());
        JsonObject ev = events.get(0).getAsJsonObject();
        assertEquals("X", ev.get("ph").getAsString());
        assertEquals("initialize", ev.get("name").getAsString());
        for (String key : new String[] {"ts", "dur", "pid", "tid"}) {
            assertTrue(ev.has(key), "Pflichtfeld fehlt: " + key);
        }
        assertTrue(ev.get("dur").getAsLong() >= 0);
    }

    @Test
    void serverRecordsRequestLatencyWhenEnabled() throws IOException {
        VJavaLanguageServer server = new VJavaLanguageServer();
        server.trace().setEnabled(true);
        ByteArrayOutputStream in = new ByteArrayOutputStream();
        frame(in, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{}}");
        frame(in, "{\"jsonrpc\":\"2.0\",\"method\":\"initialized\",\"params\":{}}");
        frame(in, "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"shutdown\"}");
        frame(in, "{\"jsonrpc\":\"2.0\",\"method\":\"exit\"}");
        server.run(LspTransport.of(new ByteArrayInputStream(in.toByteArray()), OutputStream.nullOutputStream()));
        List<LspTraceRecorder.Event> events = server.trace().events();
        assertTrue(events.stream().anyMatch(e -> e.name().equals("initialize")));
        assertTrue(events.stream().anyMatch(e -> e.name().equals("shutdown")));
    }

    private static void frame(ByteArrayOutputStream out, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        out.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(body);
    }

    private static long spin(int iterations) {
        long acc = 1;
        for (int i = 0; i < iterations; i++) {
            acc = acc * 6364136223846793005L + 1442695040888963407L;
        }
        return acc;
    }
}
