package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #1174}: strukturierte Ausgabe mit Median, p99 und Allokationsrate je Invocation.
 */
class VJavaBenchmarkTest {

    /** Statischer Sink, damit die JIT die Allokation nicht eliminiert. */
    private static volatile byte[] sink;

    private static final Pattern LINE = Pattern.compile(
            "^alloc-probe;median_ns=\\d+;p99_ns=\\d+;alloc_bytes_per_op=\\d+\\.\\d$");

    @Test
    void reportsMedianP99AndAllocationPerInvocation() {
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        assumeTrue(threads.isThreadAllocatedMemorySupported(), "JVM zählt keine Thread-Allokation");

        VJavaBenchmark.Result result = VJavaBenchmark.run("alloc-probe", () -> sink = new byte[1024], 50, 400);

        assertEquals(400, result.invocations());
        assertTrue(result.medianNanos() > 0, result.toLine());
        assertTrue(result.p99Nanos() >= result.medianNanos(), result.toLine());
        assertTrue(result.allocatedBytesPerInvocation() >= 1024.0, result.toLine());
        assertTrue(result.allocatedBytesPerInvocation() < 4096.0, result.toLine());
        String line = result.toLine();
        assertTrue(LINE.matcher(line).matches(), line);
    }

    @Test
    void rejectsEmptyMeasurement() {
        assertThrows(IllegalArgumentException.class, () -> VJavaBenchmark.run("none", () -> { }, 0, 0));
    }
}
