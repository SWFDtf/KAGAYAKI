package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.tools.ProfilerTraceExporter.Category;
import de.swfdtf.tools.ProfilerTraceExporter.Recorder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ProfilerTraceExporter} ({@code #1398}). */
class ProfilerTraceExporterTest {

    @Test
    void exportContainsAllCategoriesAsCompleteEventsWithValidTimestamps() {
        Recorder recorder = new Recorder();
        recorder.begin("frame", Category.CPU, 1_000_000L);
        recorder.begin("vjava-step", Category.SCRIPT, 1_200_000L);
        recorder.end(1_500_000L);
        recorder.begin("draw", Category.GPU, 1_600_000L);
        recorder.end(2_400_000L);
        recorder.begin("mix", Category.AUDIO, 2_000_000L);
        recorder.end(2_100_000L);
        recorder.end(3_000_000L);

        JsonArray events = JsonParser.parseString(recorder.toJson()).getAsJsonObject().getAsJsonArray("traceEvents");

        assertEquals(4, events.size());
        for (var element : events) {
            JsonObject event = element.getAsJsonObject();
            assertEquals("X", event.get("ph").getAsString());
            assertTrue(event.get("ts").getAsLong() >= 0L, "ts muss >= 0 sein");
            assertTrue(event.get("dur").getAsLong() >= 0L, "dur muss >= 0 sein");
        }
        JsonObject frame = events.get(3).getAsJsonObject();
        assertEquals("frame", frame.get("name").getAsString());
        assertEquals("cpu", frame.get("cat").getAsString());
        assertEquals(1_000L, frame.get("ts").getAsLong());
        assertEquals(2_000L, frame.get("dur").getAsLong());
    }

    @Test
    void nestedSpanLiesInsideItsParent() {
        Recorder recorder = new Recorder();
        recorder.begin("outer", Category.CPU, 10_000L);
        recorder.begin("inner", Category.SCRIPT, 20_000L);
        recorder.end(30_000L);
        recorder.end(40_000L);

        JsonArray events = JsonParser.parseString(recorder.toJson()).getAsJsonObject().getAsJsonArray("traceEvents");
        JsonObject inner = events.get(0).getAsJsonObject();
        JsonObject outer = events.get(1).getAsJsonObject();

        long innerStart = inner.get("ts").getAsLong();
        long innerEnd = innerStart + inner.get("dur").getAsLong();
        long outerStart = outer.get("ts").getAsLong();
        long outerEnd = outerStart + outer.get("dur").getAsLong();
        assertTrue(outerStart <= innerStart && innerEnd <= outerEnd, "innere Span muss in der äußeren liegen");
    }

    @Test
    void unclosedSpanIsRejected() {
        Recorder recorder = new Recorder();
        recorder.begin("offen", Category.GPU, 5L);
        assertThrows(IllegalStateException.class, recorder::toJson);
    }

    @Test
    void endWithoutBeginIsRejected() {
        Recorder recorder = new Recorder();
        assertThrows(IllegalStateException.class, () -> recorder.end(10L));
    }

    @Test
    void endBeforeStartIsRejectedAndKeepsSpanOpen() {
        Recorder recorder = new Recorder();
        recorder.begin("rückwärts", Category.AUDIO, 100L);
        assertThrows(IllegalArgumentException.class, () -> recorder.end(50L));
        recorder.end(150L);
        assertEquals(50L, recorder.spans().get(0).durationNanos());
    }

    @Test
    void negativeTimestampsAndBlankNamesAreRejected() {
        Recorder recorder = new Recorder();
        assertThrows(IllegalArgumentException.class, () -> recorder.begin("neg", Category.CPU, -1L));
        assertThrows(IllegalArgumentException.class, () -> recorder.begin(" ", Category.CPU, 0L));
        assertThrows(IllegalArgumentException.class, () -> recorder.begin("ohne Kategorie", null, 0L));
    }
}
