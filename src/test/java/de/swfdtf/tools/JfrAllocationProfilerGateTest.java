package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3252}: {@link JfrAllocationProfilerGate} zeichnet Allokationen per Java Flight Recorder auf
 * und beweist, dass 1.000 Standardframes im Durchschnitt unter 1 KB Heap pro Frame allozieren.
 */
class JfrAllocationProfilerGateTest {

    @Test
    void thousandStandardFramesAllocateLessThanOneKilobytePerFrame() throws IOException {
        JfrAllocationProfilerGate.Report report = JfrAllocationProfilerGate.profileStandardRenderLoop(
                JfrAllocationProfilerGate.DEFAULT_FRAMES,
                JfrAllocationProfilerGate.DEFAULT_WARMUP,
                JfrAllocationProfilerGate.DEFAULT_MAX_BYTES_PER_FRAME
        );
        assertEquals(1_000, report.frames());
        assertTrue(report.effectiveBytesPerFrame() < 1_024.0,
                "Allokationsbudget verletzt: " + report.formatSummary());
        assertTrue(report.passed(), report.formatSummary());
    }

    @Test
    void deliberatelyAllocatingLoopFailsGate() throws IOException {
        List<byte[]> sink = new ArrayList<>();
        JfrAllocationProfilerGate.Report report = JfrAllocationProfilerGate.profile(
                JfrAllocationProfilerGate.DEFAULT_FRAMES,
                10,
                JfrAllocationProfilerGate.DEFAULT_MAX_BYTES_PER_FRAME,
                frame -> {
                    byte[] garbage = new byte[4_096];
                    garbage[0] = (byte) frame;
                    if (sink.size() > 8) {
                        sink.clear();
                    }
                    sink.add(garbage);
                }
        );
        assertFalse(report.passed(), "Allozierende Schleife muss scheitern: " + report.formatSummary());
        assertTrue(report.effectiveBytesPerFrame() >= 1_024.0, report.formatSummary());
    }

    @Test
    void cliReturnsZeroOnPassAndTwoOnInvalidArgs() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int ok = JfrAllocationProfilerGate.runCli(
                new String[]{"--frames", "1000", "--warmup", "100"},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(0, ok, out.toString(StandardCharsets.UTF_8) + err.toString(StandardCharsets.UTF_8));

        int bad = JfrAllocationProfilerGate.runCli(
                new String[]{"--unknown"},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(2, bad);
    }
}
