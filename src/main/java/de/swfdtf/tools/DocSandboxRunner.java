package de.swfdtf.tools;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;

/**
 * Doku-Sandbox-Runner für eingebettete vJava-Beispiele ({@code #3239}).
 *
 * <p>Jeder {@code vjava}-Block aus den Markdown-Dateien unter {@code docs} wird mit {@link VJavaParser} übersetzt.
 * Fragmente (mit {@code <!-- verify: skip -->} markiert) werden wie im Referenzgenerator in ein
 * {@code label}-Gerüst gelegt, falls der Block ohne Gerüst nicht übersetzbar ist. Die Ausgabe ist der SHA-256 der
 * kanonischen Darstellung von {@link de.swfdtf.parser.VJavaAst.ScriptFileAst}; sie ist deterministisch, weil der
 * Parser keine Zufallswerte und keine Zeitstempel verwendet.</p>
 *
 * <p>Der lokale Worker {@link #startWorker()} hört nur auf die Loopback-Adresse und nimmt Snippets als
 * {@code POST /run} entgegen. Er ist keine Netzwerkdienst-Schnittstelle: Eingaben sind nicht vertrauenswürdig, es gibt
 * ein Größenlimit von {@value #MAX_BODY_BYTES} Byte, und Antworten enthalten nur Digest oder Fehlermeldung.</p>
 */
public final class DocSandboxRunner {

    /** Größenlimit für einen eingehenden Snippet-Body in Byte. */
    public static final int MAX_BODY_BYTES = 1 << 20;

    private static final String HARNESS_LABEL = "label ref_check:\n";

    private DocSandboxRunner() {
    }

    /**
     * Ein vJava-Block aus der Dokumentation.
     *
     * @param location Herkunft, z. B. {@code sprachreferenz.md:42}
     * @param source   Quelltext ohne Zaun-Einrückung
     */
    public record Block(String location, String source) {
    }

    /**
     * Ergebnis eines Snippet-Laufs.
     *
     * @param location Herkunft, z. B. {@code sprachreferenz.md:42}
     * @param digest   SHA-256 der kanonischen Ausgabe, {@code null} bei Fehler
     * @param error    Fehlermeldung, {@code null} bei Erfolg
     */
    public record Outcome(String location, String digest, String error) {
    }

    /**
     * Führt alle {@code vjava}-Blöcke der Markdown-Dateien in {@code docsDir} und ihren Unterordnern aus.
     *
     * @param docsDir Dokumentationsordner
     * @return Ergebnisse in Dateireihenfolge und Blockreihenfolge
     * @throws IOException bei Lesefehlern
     */
    public static List<Outcome> runAll(Path docsDir) throws IOException {
        List<Outcome> outcomes = new ArrayList<>();
        for (Block block : vjavaBlocks(docsDir)) {
            outcomes.add(run(block.location(), block.source()));
        }
        return outcomes;
    }

    /**
     * Sammelt alle {@code vjava}-Blöcke der Markdown-Dateien in {@code docsDir} mit Unterordnern. Die Einrückung des
     * Zauns wird je Zeile abgezogen, wie es CommonMark vorsieht; so stehen Blöcke in Listen korrekt am Zeilenanfang.
     *
     * @param docsDir Dokumentationsordner
     * @return Blöcke in Dateireihenfolge und Blockreihenfolge
     * @throws IOException bei Lesefehlern
     */
    public static List<Block> vjavaBlocks(Path docsDir) throws IOException {
        List<Block> blocks = new ArrayList<>();
        List<Path> markdownFiles;
        try (Stream<Path> files = Files.walk(docsDir)) {
            markdownFiles = files.filter(p -> p.toString().endsWith(".md")).sorted().toList();
        }
        for (Path markdown : markdownFiles) {
            List<String> lines = Files.readAllLines(markdown, StandardCharsets.UTF_8);
            for (DocSnippetVerifier.Snippet snippet : DocSnippetVerifier.extract(markdown)) {
                if ("vjava".equals(snippet.lang())) {
                    String fence = lines.get(snippet.line() - 1);
                    int indent = fence.length() - fence.stripLeading().length();
                    blocks.add(new Block(snippet.file().getFileName() + ":" + snippet.line(),
                            dedent(snippet.code(), indent)));
                }
            }
        }
        return blocks;
    }

    /**
     * Übersetzt ein einzelnes Snippet und liefert den Digest oder die Fehlermeldung.
     *
     * @param location Herkunft für die Ausgabe
     * @param source   vJava-Quelltext
     * @return Ergebnis, nie {@code null}
     */
    public static Outcome run(String location, String source) {
        try {
            return new Outcome(location, digest(parse(source)), null);
        } catch (VJavaParseException direct) {
            try {
                return new Outcome(location, digest(parse(harness(source))), null);
            } catch (VJavaParseException wrapped) {
                return new Outcome(location, null, "vJava-Parse-Fehler: " + direct.getMessage());
            }
        }
    }

    private static String dedent(String code, int indent) {
        StringBuilder out = new StringBuilder();
        for (String line : code.split("\\R", -1)) {
            int strip = 0;
            while (strip < indent && strip < line.length() && line.charAt(strip) == ' ') {
                strip++;
            }
            out.append(line, strip, line.length()).append('\n');
        }
        return out.toString();
    }

    /**
     * Startet den lokalen Worker auf {@code 127.0.0.1} mit zufälligem freien Port.
     *
     * @return laufender Server; Aufrufer ruft {@link HttpServer#stop(int)}
     * @throws IOException wenn der Port nicht gebunden werden kann
     */
    public static HttpServer startWorker() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/run", exchange -> {
            try {
                byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
                if (body.length > MAX_BODY_BYTES) {
                    send(exchange, 413, "ERROR Body zu groß");
                    return;
                }
                Outcome outcome = run("worker", new String(body, StandardCharsets.UTF_8));
                if (outcome.error() == null) {
                    send(exchange, 200, "OK " + outcome.digest());
                } else {
                    send(exchange, 422, "ERROR " + outcome.error());
                }
            } finally {
                exchange.close();
            }
        });
        server.start();
        return server;
    }

    private static void send(HttpExchange exchange, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static VJavaAst.ScriptFileAst parse(String source) {
        return VJavaParser.parse(Path.of("doc_snippet.vjava"), source);
    }

    private static String harness(String source) {
        StringBuilder out = new StringBuilder(HARNESS_LABEL);
        for (String line : source.split("\\R", -1)) {
            out.append(line.isEmpty() ? "" : "    " + line).append('\n');
        }
        return out.toString();
    }

    private static String digest(VJavaAst.ScriptFileAst ast) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(ast.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", e);
        }
    }
}
