package de.swfdtf.tools;

import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.ui.TtmlSubtitleParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DoS-Schutz der Parser für Projekt-Manifeste, Lokalisierung und UI-Themes (#3237).
 *
 * <p>Billion-Laughs-Expansion (DTD-Entities) und tief verschachtelte Objekte müssen innerhalb von 50 ms
 * abbrechen, mit begrenzter Allokation. Die harte Zeitgrenze gilt nur bei mindestens 8 Kernen und einer
 * Last unter 0,5× der Kerne; sonst werden die gemessenen Werte nur ausgegeben.</p>
 */
class ParserDosGuardTest {

    private static final long TIME_LIMIT_NANOS = 50_000_000L;
    private static final long ALLOCATION_LIMIT_BYTES = 64L << 20;
    private static final int REPEATS = 5;
    private static final int DEPTH = 100_000;
    private static final Pattern FORBIDDEN_DESERIALIZATION = Pattern.compile(
            "import java\\.io\\.ObjectInputStream;|new ObjectInputStream\\(|new java\\.beans\\.XMLDecoder\\(|"
                    + "import java\\.beans\\.XMLDecoder;|new XMLDecoder\\(");
    /**
     * Ausnahme: {@code RevertableMap} serialisiert nur seine eigenen In-Memory-Werte für eine tiefe Kopie.
     * Es werden keine Bytes aus Dateien, Mods oder dem Netz deserialisiert.
     */
    private static final String IN_MEMORY_COPY_ALLOWLIST = "RevertableMap.java";

    @Test
    void billionLaughsAndDeepNestingAbortWithinLimits(@TempDir Path tmp) throws Exception {
        String billion = billionLaughs("tt");
        Path tmxFile = tmp.resolve("bomb.tmx");
        Files.writeString(tmxFile, billionLaughs("tmx"), StandardCharsets.UTF_8);

        List<Case> cases = List.of(
                new Case("Billion Laughs -> TTML", () -> TtmlSubtitleParser.parse(billion)),
                new Case("Billion Laughs -> TBX-Glossar", () -> TbxGlossary.parse(
                        new ByteArrayInputStream(billion.getBytes(StandardCharsets.UTF_8)))),
                new Case("Billion Laughs -> TMX-Speicher", () -> TmxMemoryStore.load(tmxFile)),
                new Case("tief verschachtelt JSON -> Projektmanifest",
                        () -> ProjectDescriptor.parseJson("[".repeat(DEPTH) + "]".repeat(DEPTH))),
                new Case("tief verschachtelt JSON-Objekte -> Projektmanifest",
                        () -> ProjectDescriptor.parseJson("{\"a\":".repeat(DEPTH) + "1" + "}".repeat(DEPTH))),
                new Case("tief verschachtelt XML -> TTML",
                        () -> TtmlSubtitleParser.parse("<tt>" + "<a>".repeat(DEPTH) + "</a>".repeat(DEPTH) + "</tt>")));

        boolean hardGate = hardTimingGate();
        for (Case c : cases) {
            Measurement m = measure(c);
            System.out.printf("[ParserDosGuard] %-45s best=%.2f ms alloc=%d KiB (Gate=%s)%n",
                    c.name(), m.bestNanos() / 1e6, m.allocBytes() / 1024, hardGate);
            assertTrue(m.allocBytes() < ALLOCATION_LIMIT_BYTES,
                    c.name() + " allokiert zu viel: " + m.allocBytes() + " Bytes");
            if (hardGate) {
                assertTrue(m.bestNanos() < TIME_LIMIT_NANOS,
                        c.name() + " braucht " + m.bestNanos() / 1e6 + " ms (Grenze 50 ms)");
            }
        }
    }

    @Test
    void noJavaSerializationInProductionCode() throws IOException {
        Path src = Path.of(System.getProperty("user.dir"), "src/main/java/de/swfdtf");
        try (Stream<Path> files = Files.walk(src)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !p.getFileName().toString().equals(IN_MEMORY_COPY_ALLOWLIST))
                    .toList()) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                assertTrue(!FORBIDDEN_DESERIALIZATION.matcher(text).find(),
                        "Java-Serialisierung/XMLDecoder verboten: " + file);
            }
        }
    }

    private static Measurement measure(Case c) throws Exception {
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long threadId = Thread.currentThread().threadId();
        long bestNanos = Long.MAX_VALUE;
        long bestAlloc = Long.MAX_VALUE;
        for (int i = 0; i < REPEATS; i++) {
            long allocBefore = threads.getThreadAllocatedBytes(threadId);
            long start = System.nanoTime();
            try {
                c.body().call();
            } catch (IOException | RuntimeException expected) {
                // Ablehnung ist das erwartete Verhalten; ein StackOverflowError würde hier nicht gefangen.
            }
            long elapsed = System.nanoTime() - start;
            long alloc = threads.getThreadAllocatedBytes(threadId) - allocBefore;
            bestNanos = Math.min(bestNanos, elapsed);
            bestAlloc = Math.min(bestAlloc, alloc);
        }
        return new Measurement(bestNanos, bestAlloc);
    }

    private static boolean hardTimingGate() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < 0.5 * cores;
    }

    private static String billionLaughs(String root) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\"?>\n<!DOCTYPE ").append(root).append(" [\n");
        sb.append("  <!ENTITY lol0 \"lol\">\n");
        for (int i = 1; i <= 9; i++) {
            sb.append("  <!ENTITY lol").append(i).append(" \"");
            for (int j = 0; j < 10; j++) {
                sb.append("&lol").append(i - 1).append(';');
            }
            sb.append("\">\n");
        }
        sb.append("]>\n<").append(root).append(">&lol9;</").append(root).append(">\n");
        return sb.toString();
    }

    private record Case(String name, Callable<?> body) {
    }

    private record Measurement(long bestNanos, long allocBytes) {
    }
}
