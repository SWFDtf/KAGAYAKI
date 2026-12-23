package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für {@code #1127} und {@code #1128}. */
class LspCoreTypeHoverAndRecordRenameTest {

    private static final String URI = "file:///p/hover.vjava";

    @Test
    void hoverReturnsInferredFunctionType() throws IOException {
        JsonObject document = new JsonObject();
        document.addProperty("uri", URI);
        document.addProperty("languageId", "vjava");
        document.addProperty("version", 1);
        document.addProperty("text", "def twice(x) = x * 2\n");
        String init = message("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\","
                + "\"params\":{\"capabilities\":{}}}");
        String open = message("{\"jsonrpc\":\"2.0\",\"method\":\"textDocument/didOpen\","
                + "\"params\":{\"textDocument\":" + document + "}}");
        String hover = message("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"textDocument/hover\",\"params\":"
                + "{\"textDocument\":{\"uri\":\"" + URI + "\"},\"position\":{\"line\":0,\"character\":5}}}");
        String response = "";
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 20; i++) {
            long start = System.nanoTime();
            response = run(init, open, hover);
            best = Math.min(best, System.nanoTime() - start);
        }
        assertTrue(response.contains("twice : (Int) -> Int"), response);
        var os = ManagementFactory.getOperatingSystemMXBean();
        int cores = os.getAvailableProcessors();
        if (cores >= 8 && os.getSystemLoadAverage() < cores * 0.75) {
            assertTrue(best < 15_000_000, "Sitzung inkl. Hover dauerte " + best / 1_000_000 + " ms");
        }
    }

    @Test
    void renamingAnExportedRecordUpdatesImportsAndPatternsInFiveFiles() {
        AnalysisDatabase db = new AnalysisDatabase();
        Map<String, String> sources = Map.of(
                "/p/shapes.vjava", "// Form\npub record Point(x: Int, y: Int)\n",
                "/p/a.vjava", "from shapes import Point\ndef a() -> Point = Point(1, 2)\n",
                "/p/b.vjava", "from shapes import Point\ndef b(p: Point) -> Int:\n    return match p:\n"
                        + "        Point(x, _) => x   // Muster\n",
                "/p/c.vjava", "from shapes import Point\ndef c(ps: List[Point]) -> List[Point] = ps\n",
                "/p/d.vjava", "from shapes import Point\nrecord Line(from_: Point, to: Point)\n");
        sources.forEach(db::setFileText);
        RenameProvider provider = new RenameProvider(db);
        LspWorkspaceEdit edit = provider.rename("/p/shapes.vjava",
                sources.get("/p/shapes.vjava").indexOf("Point"), "Vertex");
        List<String> wrong = new ArrayList<>();
        sources.forEach((file, text) -> {
            String result = LspWorkspaceEdit.apply(text, edit.changes().getOrDefault(file, List.of()));
            if (!result.equals(text.replace("Point", "Vertex"))) {
                wrong.add(file + ": " + result);
            }
        });
        assertEquals(List.of(), wrong);
    }

    private static String message(String json) {
        return "Content-Length: " + json.getBytes(StandardCharsets.UTF_8).length + "\r\n\r\n" + json;
    }

    private static String run(String... messages) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new VJavaLanguageServer().run(LspTransport.of(new ByteArrayInputStream(
                String.join("", messages).getBytes(StandardCharsets.UTF_8)), out));
        for (String part : out.toString(StandardCharsets.UTF_8).split("Content-Length: \\d+")) {
            if (!part.isBlank()) {
                JsonObject o = JsonParser.parseString(part.strip()).getAsJsonObject();
                if (o.has("id") && o.get("id").getAsInt() == 2) {
                    return o.toString();
                }
            }
        }
        return "";
    }
}
