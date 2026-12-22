package de.swfdtf.parser;

import de.swfdtf.tools.VJavaScriptFormatter;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5303}: 1 Mio. aus der Grammatik erzeugte Programme (gültig und beschädigt) verursachen
 * weder einen Absturz noch eine Endlosschleife in Parser und Formatter. Fehlerfälle nennen den Seed, mit dem sie
 * reproduzierbar sind. Die Anzahl ist per Systemeigenschaft {@code kagayaki.grammarFuzzCount} änderbar.
 */
class GrammarFuzzerTest {

    private static final Path EBNF = Path.of("docs", "VJAVA_EBNF.md");
    private static final Pattern EBNF_BLOCK = Pattern.compile("(?s)```ebnf\\n(.*?)```");
    private static final int BATCH = 1000;
    private static final long BATCH_TIMEOUT_SECONDS = 120;
    private static final int MAX_REPORTED = 10;

    @Test
    void millionGrammarProgramsDoNotCrashOrHang() throws Exception {
        long count = Long.getLong("kagayaki.grammarFuzzCount", 1_000_000L);
        GrammarFuzzer fuzzer = GrammarFuzzer.fromEbnf(readEbnf());
        int threads = Math.max(1, Math.min(8, Runtime.getRuntime().availableProcessors()));
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        AtomicInteger valid = new AtomicInteger();
        List<String> failures = new ArrayList<>();
        try {
            List<Future<?>> batches = new ArrayList<>();
            for (long from = 0; from < count; from += BATCH) {
                long start = from;
                long end = Math.min(count, from + BATCH);
                batches.add(pool.submit(() -> {
                    for (long seed = start; seed < end; seed++) {
                        check(fuzzer, seed, valid, failures);
                    }
                    return null;
                }));
            }
            for (int b = 0; b < batches.size(); b++) {
                try {
                    batches.get(b).get(BATCH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (TimeoutException e) {
                    failures.add("Endlosschleife vermutet: Batch ab Seed " + (long) b * BATCH);
                    break;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        System.out.println("GrammarFuzzerTest: Programme = " + count + ", gültig = " + valid.get()
                + ", Fehler = " + failures.size());
        assertTrue(failures.isEmpty(), "Fehlgeschlagene Seeds (reproduzierbar mit GrammarFuzzer.program(seed)): "
                + failures.subList(0, Math.min(MAX_REPORTED, failures.size())));
    }

    private static void check(GrammarFuzzer fuzzer, long seed, AtomicInteger valid, List<String> failures) {
        String src = fuzzer.program(seed);
        try {
            VJavaSyntaxTree tree = VJavaCstParser.parse(src);
            if (tree.errors().isEmpty()) {
                valid.incrementAndGet();
            }
            try {
                VJavaParser.parse(Path.of("fuzz.vjava"), src);
            } catch (VJavaParseException expected) {
                // erwartete Diagnose eines beschädigten Programms
            }
            new VJavaScriptFormatter().format(src);
        } catch (Throwable t) {
            synchronized (failures) {
                if (failures.size() < MAX_REPORTED) {
                    failures.add("Seed " + seed + ": " + t.getClass().getSimpleName() + " " + t.getMessage());
                }
            }
        }
    }

    /** Liest alle {@code ```ebnf}-Blöcke der EBNF-Referenz (Prosa und Markdown werden übersprungen). */
    private static String readEbnf() throws IOException {
        String md = Files.readString(Path.of("").toAbsolutePath().normalize().resolve(EBNF), StandardCharsets.UTF_8);
        Matcher m = EBNF_BLOCK.matcher(md);
        StringBuilder grammar = new StringBuilder();
        while (m.find()) {
            grammar.append(m.group(1)).append('\n');
        }
        return grammar.toString();
    }
}
