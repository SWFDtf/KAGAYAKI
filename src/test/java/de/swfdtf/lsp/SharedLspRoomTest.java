package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link SharedLspRoom} und {@link SharedEditingSession} ({@code #5327}): zwei über LSP
 * verbundene Editoren bearbeiten dieselbe Datei gleichzeitig per CRDT ohne Konflikte und synchronisieren ihre
 * Cursorpositionen.
 */
@Timeout(30)
class SharedLspRoomTest {

    private static final String DOC_URI = "file:///collab/story.vjava";

    @Test
    void twoLspEditorsConcurrentlyEditSameFileWithoutConflictsAndSyncCursors() throws Exception {
        SharedLspRoom room = new SharedLspRoom();
        VJavaLanguageServer serverA = new VJavaLanguageServer().attachSharedRoom(room);
        VJavaLanguageServer serverB = new VJavaLanguageServer().attachSharedRoom(room);

        PipedOutputStream toA = new PipedOutputStream();
        PipedInputStream aIn = new PipedInputStream(toA, 1 << 20);
        PipedOutputStream fromA = new PipedOutputStream();
        PipedInputStream clientAIn = new PipedInputStream(fromA, 1 << 20);

        PipedOutputStream toB = new PipedOutputStream();
        PipedInputStream bIn = new PipedInputStream(toB, 1 << 20);
        PipedOutputStream fromB = new PipedOutputStream();
        PipedInputStream clientBIn = new PipedInputStream(fromB, 1 << 20);

        ExecutorService exec = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> exitA = exec.submit(() -> serverA.run(LspTransport.of(aIn, fromA)));
            Future<Integer> exitB = exec.submit(() -> serverB.run(LspTransport.of(bIn, fromB)));
            JsonRpcConnection connA = new JsonRpcConnection(clientAIn, toA);
            JsonRpcConnection connB = new JsonRpcConnection(clientBIn, toB);

            request(connA, 1, "initialize", "{\"processId\": null, \"capabilities\": {}}");
            request(connB, 1, "initialize", "{\"processId\": null, \"capabilities\": {}}");
            connA.notify("initialized", new JsonObject());
            connB.notify("initialized", new JsonObject());

            String initial = "label start:\n    \"Hallo\"\n";
            JsonObject joinA = request(connA, 2, SharedLspRoom.METHOD_JOIN,
                    "{\"uri\": \"" + DOC_URI + "\", \"site\": \"editor-a\", \"text\": " + quote(initial) + "}");
            JsonObject joinB = request(connB, 2, SharedLspRoom.METHOD_JOIN,
                    "{\"uri\": \"" + DOC_URI + "\", \"site\": \"editor-b\"}");
            assertEquals(initial, joinA.getAsJsonObject("result").get("text").getAsString());
            assertEquals(initial, joinB.getAsJsonObject("result").get("text").getAsString());

            // Beide Editoren bearbeiten gleichzeitig dieselbe Datei (deferSync: true) und setzen Cursor.
            request(connA, 3, SharedLspRoom.METHOD_CURSOR,
                    "{\"uri\": \"" + DOC_URI + "\", \"site\": \"editor-a\", \"index\": 18, \"deferSync\": true}");
            request(connA, 4, SharedLspRoom.METHOD_EDIT,
                    "{\"uri\": \"" + DOC_URI + "\", \"site\": \"editor-a\", \"kind\": \"insert\", "
                            + "\"index\": 18, \"text\": \" Welt\", \"deferSync\": true}");
            request(connB, 3, SharedLspRoom.METHOD_EDIT,
                    "{\"uri\": \"" + DOC_URI + "\", \"site\": \"editor-b\", \"kind\": \"insert\", "
                            + "\"index\": 18, \"text\": \"!\", \"deferSync\": true}");
            request(connB, 4, SharedLspRoom.METHOD_CURSOR,
                    "{\"uri\": \"" + DOC_URI + "\", \"site\": \"editor-b\", \"index\": 19, \"deferSync\": true}");

            // CRDT-Synchronisation führt beide gleichzeitigen Edits konfliktfrei zusammen.
            JsonObject synced = request(connA, 5, SharedLspRoom.METHOD_SYNC, "{\"uri\": \"" + DOC_URI + "\"}");
            assertFalse(synced.has("error"), synced.toString());

            JsonObject stateA = request(connA, 6, SharedLspRoom.METHOD_STATE,
                    "{\"uri\": \"" + DOC_URI + "\", \"site\": \"editor-a\"}").getAsJsonObject("result");
            JsonObject stateB = request(connB, 6, SharedLspRoom.METHOD_STATE,
                    "{\"uri\": \"" + DOC_URI + "\", \"site\": \"editor-b\"}").getAsJsonObject("result");

            String textA = stateA.get("text").getAsString();
            String textB = stateB.get("text").getAsString();
            assertEquals(textA, textB, "Beide Editoren müssen auf identischen Text konvergieren");
            assertTrue(textA.contains(" Welt") && textA.contains("!"), textA);
            assertEquals(textA, serverA.database().fileText(DOC_URI));
            assertEquals(textB, serverB.database().fileText(DOC_URI));
            assertTrue(stateB.getAsJsonObject("cursors").has("editor-a"), stateB.toString());
            assertTrue(stateA.getAsJsonObject("cursors").has("editor-b"), stateA.toString());

            // Sofort-Synchronisation: ein neues Label aus Editor A erscheint direkt in den Symbolen von Editor B.
            String appended = "label kapitel_2:\n    return\n";
            request(connA, 7, SharedLspRoom.METHOD_EDIT,
                    "{\"uri\": \"" + DOC_URI + "\", \"site\": \"editor-a\", \"kind\": \"insert\", "
                            + "\"index\": " + textA.length() + ", \"text\": " + quote(appended) + "}");
            JsonArray symbolsB = request(connB, 7, "textDocument/documentSymbol",
                    "{\"textDocument\": {\"uri\": \"" + DOC_URI + "\"}}").getAsJsonArray("result");
            boolean foundKapitel2 = false;
            for (int i = 0; i < symbolsB.size(); i++) {
                if ("kapitel_2".equals(symbolsB.get(i).getAsJsonObject().get("name").getAsString())) {
                    foundKapitel2 = true;
                }
            }
            assertTrue(foundKapitel2, "Editor B muss das neue Label von Editor A sehen: " + symbolsB);

            request(connA, 8, "shutdown", null);
            connA.notify("exit", null);
            request(connB, 8, "shutdown", null);
            connB.notify("exit", null);
            assertEquals(0, exitA.get(10, TimeUnit.SECONDS));
            assertEquals(0, exitB.get(10, TimeUnit.SECONDS));
        } finally {
            exec.shutdownNow();
        }
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }

    private static JsonObject request(JsonRpcConnection conn, int id, String method, String params)
            throws IOException {
        conn.request(id, method, params == null ? null : JsonParser.parseString(params));
        while (true) {
            JsonRpcConnection.Message msg = conn.read();
            if (msg == null) {
                throw new IOException("Server beendet");
            }
            JsonObject obj = msg.json();
            if (obj != null && obj.has("id") && !obj.has("method") && !obj.get("id").isJsonNull()
                    && obj.get("id").getAsInt() == id) {
                return obj;
            }
        }
    }
}
