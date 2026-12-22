package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Prüft die {@code $/progress}-Meldungen des {@link ProgressReporter} ({@code #5262}). */
class ProgressReporterTest {

    @Test
    void indexingReportsBeginMonotonicPercentagesAndEnd() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        JsonRpcConnection conn = new JsonRpcConnection(InputStream.nullInputStream(), out);
        ProgressReporter progress = new ProgressReporter(conn, "index-1", "Indexierung");

        progress.begin(4);
        for (int done = 1; done <= 4; done++) {
            progress.advance(done);
        }
        progress.advance(2);
        progress.end();

        List<JsonObject> messages = readAll(out.toByteArray());
        List<String> kinds = new ArrayList<>();
        List<Integer> percentages = new ArrayList<>();
        for (JsonObject message : messages) {
            assertEquals(ProgressReporter.METHOD, message.get("method").getAsString());
            JsonObject value = message.getAsJsonObject("params").getAsJsonObject("value");
            assertEquals("index-1", message.getAsJsonObject("params").get("token").getAsString());
            kinds.add(value.get("kind").getAsString());
            if (value.has("percentage")) {
                percentages.add(value.get("percentage").getAsInt());
            }
        }
        assertEquals(List.of("begin", "report", "report", "report", "report", "end"), kinds);
        assertEquals(List.of(0, 25, 50, 75, 100), percentages);
    }

    @Test
    void percentageIsClampedAndEmptyJobIsComplete() {
        assertEquals(0, ProgressReporter.percentOf(0, 10));
        assertEquals(33, ProgressReporter.percentOf(1, 3));
        assertEquals(100, ProgressReporter.percentOf(15, 10));
        assertEquals(100, ProgressReporter.percentOf(0, 0));
    }

    private static List<JsonObject> readAll(byte[] bytes) throws IOException {
        JsonRpcConnection reader = new JsonRpcConnection(new ByteArrayInputStream(bytes),
                OutputStream.nullOutputStream());
        List<JsonObject> out = new ArrayList<>();
        JsonRpcConnection.Message m;
        while ((m = reader.read()) != null) {
            out.add(m.json());
        }
        return out;
    }
}
