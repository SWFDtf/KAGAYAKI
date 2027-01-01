package de.swfdtf.tools;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/**
 * Prüft Übersetzungsdateien aller Sprachen parallel auf virtuellen Threads ({@code #2739}): leere Übersetzungen
 * und verlorene Tags oder Platzhalter. Unveränderte Dateien (gleicher Hash) werden nicht erneut geprüft.
 */
public final class ParallelLocAudit {

    /**
     * Ein Befund.
     *
     * @param file Datei
     * @param line Zeile ab 1
     * @param message Beschreibung
     */
    public record Finding(Path file, int line, String message) {
    }

    private record Cached(String hash, List<Finding> findings) {
    }

    private final Map<Path, Cached> cache = new ConcurrentHashMap<>();
    private final AtomicInteger checked = new AtomicInteger();

    /** Neue Prüfung mit leerem Cache. */
    public ParallelLocAudit() {
    }

    /**
     * Prüft alle {@code .vjava}-Dateien eines Ordners, typisch {@code tl/}.
     *
     * @param root Ordner
     * @return Befunde in Dateireihenfolge
     * @throws IOException bei Lesefehlern
     */
    public List<Finding> audit(Path root) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(p -> p.toString().endsWith(".vjava")).sorted().toList();
        }
        checked.set(0);
        List<Finding> findings = new ArrayList<>();
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<List<Finding>>> results = files.stream().map(f -> pool.submit(() -> check(f))).toList();
            for (Future<List<Finding>> result : results) {
                findings.addAll(result.get());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException(ex);
        } catch (ExecutionException ex) {
            throw new IOException(ex.getCause());
        }
        return findings;
    }

    /**
     * Beim letzten Lauf wirklich geprüfte Dateien.
     *
     * @return Anzahl
     */
    public int checkedFiles() {
        return checked.get();
    }

    private List<Finding> check(Path file) {
        try {
            byte[] bytes = Files.readAllBytes(file);
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            Cached before = cache.get(file);
            if (before != null && before.hash().equals(hash)) {
                return before.findings();
            }
            checked.incrementAndGet();
            List<Finding> findings = new ArrayList<>();
            String old = null;
            int number = 0;
            for (String raw : (Iterable<String>) new String(bytes, StandardCharsets.UTF_8).lines()::iterator) {
                number++;
                String line = raw.strip();
                if (line.startsWith("old \"")) {
                    old = quoted(line);
                } else if (old != null && line.startsWith("new \"")) {
                    String text = quoted(line);
                    if (text.isEmpty()) {
                        findings.add(new Finding(file, number, "Übersetzung ist leer"));
                    } else if (!codes(old).equals(codes(text))) {
                        findings.add(new Finding(file, number,
                                "Tags oder Platzhalter weichen ab: " + codes(old) + " / " + codes(text)));
                    }
                    old = null;
                }
            }
            cache.put(file, new Cached(hash, List.copyOf(findings)));
            return findings;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String quoted(String line) {
        int from = line.indexOf('"') + 1;
        int to = line.lastIndexOf('"');
        return to >= from ? line.substring(from, to) : "";
    }

    private static List<String> codes(String text) {
        if (text.indexOf('{') < 0 && text.indexOf('[') < 0) {
            return List.of();
        }
        return Xliff21Bridge.extractTags(text).stream().sorted().toList();
    }
}
