package de.swfdtf.lsp;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5324}: Variablen aus Zelle 1 sind in Zelle 2 vervollständigbar. Der Test spricht den
 * Server mit echten {@code notebookDocument/*}-Nachrichten an und prüft die Completion in der zweiten Zelle.
 */
@Timeout(30)
class NotebookDocumentSyncTest {

    private static final String NOTEBOOK = "file:///proj/nb.vjnb";
    private static final String CELL_1 = "file:///proj/nb.vjnb#cell1";
    private static final String CELL_2 = "file:///proj/nb.vjnb#cell2";

    private static String openParams(String cell1Text, String cell2Text) {
        return "{\"notebookDocument\":{\"uri\":\"" + NOTEBOOK + "\",\"notebookType\":\"vjava-notebook\","
                + "\"version\":1,\"cells\":[{\"kind\":2,\"document\":\"" + CELL_1 + "\"},"
                + "{\"kind\":2,\"document\":\"" + CELL_2 + "\"}]},"
                + "\"cellTextDocuments\":["
                + "{\"uri\":\"" + CELL_1 + "\",\"languageId\":\"vjava\",\"version\":1,\"text\":"
                + json(cell1Text) + "},"
                + "{\"uri\":\"" + CELL_2 + "\",\"languageId\":\"vjava\",\"version\":1,\"text\":"
                + json(cell2Text) + "}]}";
    }

    private static String json(String s) {
        return new Gson().toJson(s);
    }

    @Test
    void virtualDocumentOfSecondCellContainsFirstCellAndLineOffset() {
        NotebookDocumentSync sync = new NotebookDocumentSync();
        sync.open(JsonParser.parseString(openParams("var zaehler = 3\nvar name = \"x\"", "say zae")).getAsJsonObject());
        NotebookDocumentSync.VirtualDocument doc = sync.virtualDocument(CELL_2).orElseThrow();
        assertTrue(doc.text().startsWith("var zaehler = 3\nvar name = \"x\"\n"));
        assertTrue(doc.text().endsWith("say zae"));
        assertEquals(2, doc.lineOffset());
        assertTrue(sync.virtualDocument(CELL_1).orElseThrow().text().endsWith("var zaehler = 3\nvar name = \"x\""));
    }

    @Test
    void structureAndTextChangesUpdateCells() {
        NotebookDocumentSync sync = new NotebookDocumentSync();
        sync.open(JsonParser.parseString(openParams("var a = 1", "say a")).getAsJsonObject());
        String change = "{\"notebookDocument\":{\"uri\":\"" + NOTEBOOK + "\",\"version\":2},\"change\":{\"cells\":{"
                + "\"textContent\":[{\"document\":{\"uri\":\"" + CELL_1 + "\",\"version\":2},\"changes\":["
                + "{\"range\":{\"start\":{\"line\":0,\"character\":4},\"end\":{\"line\":0,\"character\":5}},"
                + "\"text\":\"zaehler\"}]}]}}}";
        assertTrue(sync.change(JsonParser.parseString(change).getAsJsonObject()));
        assertEquals("var zaehler = 1", sync.cellText(CELL_1).orElseThrow());

        String insert = "{\"notebookDocument\":{\"uri\":\"" + NOTEBOOK + "\",\"version\":3},\"change\":{\"cells\":{"
                + "\"structure\":{\"array\":{\"start\":1,\"deleteCount\":0,\"cells\":[{\"kind\":2,"
                + "\"document\":\"file:///proj/nb.vjnb#cell3\"}]},"
                + "\"didOpen\":[{\"uri\":\"file:///proj/nb.vjnb#cell3\",\"languageId\":\"vjava\",\"version\":1,"
                + "\"text\":\"say zaehler\"}]}}}}";
        sync.change(JsonParser.parseString(insert).getAsJsonObject());
        assertEquals(List.of(CELL_1, "file:///proj/nb.vjnb#cell3", CELL_2), sync.cellUris(NOTEBOOK));
        assertEquals("var zaehler = 1\nsay zaehler\nsay a", sync.virtualDocument(CELL_2).orElseThrow().text());
    }

    @Test
    void closeForgetsNotebookAndItsCells() {
        NotebookDocumentSync sync = new NotebookDocumentSync();
        sync.open(JsonParser.parseString(openParams("var a = 1", "")).getAsJsonObject());
        assertTrue(sync.isNotebookCell(CELL_1));
        sync.close(JsonParser.parseString("{\"notebookDocument\":{\"uri\":\"" + NOTEBOOK + "\"}}").getAsJsonObject());
        assertFalse(sync.isNotebookCell(CELL_1));
        assertTrue(sync.virtualDocument(CELL_1).isEmpty());
    }

    @Test
    void completionInSecondCellSeesVariablesOfFirstCell() throws IOException {
        String cell1 = "var zaehler = 3";
        String cell2 = "label zweite:\n    let x = zae";
        JsonObject completion = completionFor(cell1, cell2, 1, "    let x = zae".length());
        String labels = completion.getAsJsonArray("result").toString();
        assertTrue(labels.contains("\"zaehler\""),
                "Variable aus Zelle 1 muss in Zelle 2 vorgeschlagen werden: " + labels);
    }

    /** Führt eine komplette Sitzung gegen den Server aus und liefert die Completion-Antwort (id 3). */
    private static JsonObject completionFor(String cell1, String cell2, int line, int character) throws IOException {
        ByteArrayOutputStream in = new ByteArrayOutputStream();
        frame(in, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{}}");
        frame(in, "{\"jsonrpc\":\"2.0\",\"method\":\"initialized\",\"params\":{}}");
        frame(in, "{\"jsonrpc\":\"2.0\",\"method\":\"notebookDocument/didOpen\",\"params\":"
                + openParams(cell1, cell2) + "}");
        frame(in, "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"textDocument/completion\",\"params\":{"
                + "\"textDocument\":{\"uri\":\"" + CELL_2 + "\"},\"position\":{\"line\":" + line
                + ",\"character\":" + character + "}}}");
        frame(in, "{\"jsonrpc\":\"2.0\",\"id\":4,\"method\":\"shutdown\"}");
        frame(in, "{\"jsonrpc\":\"2.0\",\"method\":\"exit\"}");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new VJavaLanguageServer().run(LspTransport.of(new ByteArrayInputStream(in.toByteArray()), out));
        for (JsonObject m : messages(out.toString(StandardCharsets.UTF_8))) {
            if (m.has("id") && !m.get("id").isJsonNull() && m.get("id").getAsInt() == 3) {
                return m;
            }
        }
        throw new AssertionError("keine Completion-Antwort");
    }

    private static List<JsonObject> messages(String text) {
        List<JsonObject> out = new ArrayList<>();
        int pos = 0;
        while (pos < text.length()) {
            int headerEnd = text.indexOf("\r\n\r\n", pos);
            if (headerEnd < 0) {
                break;
            }
            int len = Integer.parseInt(text.substring(pos + "Content-Length: ".length(), text.indexOf("\r\n", pos)));
            out.add(JsonParser.parseString(text.substring(headerEnd + 4, headerEnd + 4 + len)).getAsJsonObject());
            pos = headerEnd + 4 + len;
        }
        return out;
    }

    private static void frame(ByteArrayOutputStream out, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        out.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(body);
    }
}
