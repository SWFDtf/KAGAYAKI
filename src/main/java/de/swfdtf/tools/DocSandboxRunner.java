package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
 * <p>Der lokale Worker {@link #startWorker()} hört nur auf die Loopback-Adresse und bietet eine interaktive
 * HTML-Oberfläche ({@code GET /}), die eingebetteten Snippets als JSON ({@code GET /snippets}), den
 * Text-Digest ({@code POST /run}) sowie eine deterministische PNG-Szenenvorschau ({@code POST /preview}) über
 * {@link PngImageCodec}. Er ist keine Netzwerkdienst-Schnittstelle: Eingaben sind nicht vertrauenswürdig, es gibt
 * ein Größenlimit von {@value #MAX_BODY_BYTES} Byte, und Antworten enthalten nur Digest, Vorschau-PNG oder
 * Fehlermeldung.</p>
 */
public final class DocSandboxRunner {

    /** Größenlimit für einen eingehenden Snippet-Body in Byte. */
    public static final int MAX_BODY_BYTES = 1 << 20;

    /** Breite der deterministischen Szenenvorschau in Pixeln. */
    public static final int PREVIEW_WIDTH = 240;

    /** Höhe der deterministischen Szenenvorschau in Pixeln. */
    public static final int PREVIEW_HEIGHT = 135;

    private static final String HARNESS_LABEL = "label ref_check:\n";
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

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
        if (docsDir == null || !Files.isDirectory(docsDir)) {
            return List.of();
        }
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
            return new Outcome(location, digest(parseWithFallback(source)), null);
        } catch (VJavaParseException ex) {
            return new Outcome(location, null, "vJava-Parse-Fehler: " + ex.getMessage());
        }
    }

    /**
     * Rendert für ein gültiges vJava-Snippet eine deterministische {@value #PREVIEW_WIDTH}×{@value #PREVIEW_HEIGHT}
     * PNG-Szenenvorschau ohne OpenGL oder {@code java.awt}.
     *
     * @param source vJava-Quelltext
     * @return deterministische PNG-Bytes
     * @throws IllegalArgumentException wenn das Snippet nicht übersetzt werden kann
     */
    public static byte[] previewPng(String source) {
        VJavaAst.ScriptFileAst ast;
        try {
            ast = parseWithFallback(source == null ? "" : source);
        } catch (VJavaParseException ex) {
            throw new IllegalArgumentException("vJava-Parse-Fehler: " + ex.getMessage(), ex);
        }
        return renderAstPreview(ast);
    }

    /**
     * Startet den lokalen Worker auf {@code 127.0.0.1} mit zufälligem freien Port und Dokumentationsordner
     * {@code docs}.
     *
     * @return laufender Server; Aufrufer ruft {@link HttpServer#stop(int)}
     * @throws IOException wenn der Port nicht gebunden werden kann
     */
    public static HttpServer startWorker() throws IOException {
        return startWorker(Path.of("docs"), 0);
    }

    /**
     * Startet den lokalen Worker auf {@code 127.0.0.1} mit konfigurierbarem Dokumentationsordner und Port.
     *
     * @param docsDir Dokumentationsordner für {@code GET /} und {@code GET /snippets}
     * @param port    Port ({@code 0} für zufälligen freien Port)
     * @return laufender Server; Aufrufer ruft {@link HttpServer#stop(int)}
     * @throws IOException wenn der Port nicht gebunden werden kann
     */
    public static HttpServer startWorker(Path docsDir, int port) throws IOException {
        Path resolvedDocs = docsDir != null ? docsDir.toAbsolutePath().normalize() : Path.of("docs");
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server.createContext("/", exchange -> handleRoot(exchange, resolvedDocs));
        server.createContext("/snippets", exchange -> handleSnippets(exchange, resolvedDocs));
        server.createContext("/run", DocSandboxRunner::handleRun);
        server.createContext("/preview", DocSandboxRunner::handlePreview);
        server.start();
        return server;
    }

    /**
     * Kommandozeileneinstieg zum Start des lokalen Sandbox-Workers.
     *
     * @param args optional {@code [--docs <Ordner>] [--port <Port>]}
     * @throws IOException bei Start- oder Lesefehlern
     */
    public static void main(String[] args) throws IOException {
        Path docsDir = Path.of("docs");
        int port = 8766;
        for (int i = 0; args != null && i < args.length; i++) {
            if ("--docs".equals(args[i]) && i + 1 < args.length) {
                docsDir = Path.of(args[++i]);
            } else if ("--port".equals(args[i]) && i + 1 < args.length) {
                port = Integer.parseInt(args[++i]);
            } else {
                System.err.println("Aufruf: DocSandboxRunner [--docs <Ordner>] [--port <Port>]");
                System.exit(2);
                return;
            }
        }
        HttpServer server = startWorker(docsDir, port);
        System.out.println("vJava Doc-Sandbox läuft unter http://127.0.0.1:" + server.getAddress().getPort() + "/");
    }

    private static void handleRoot(HttpExchange exchange, Path docsDir) throws IOException {
        try {
            if (!"/".equals(exchange.getRequestURI().getPath())) {
                send(exchange, 404, "text/plain; charset=utf-8", "Nicht gefunden");
                return;
            }
            List<Block> blocks = vjavaBlocks(docsDir);
            send(exchange, 200, "text/html; charset=utf-8", buildHtmlPage(blocks));
        } finally {
            exchange.close();
        }
    }

    private static void handleSnippets(HttpExchange exchange, Path docsDir) throws IOException {
        try {
            List<Block> blocks = vjavaBlocks(docsDir);
            send(exchange, 200, "application/json; charset=utf-8", GSON.toJson(blocks));
        } finally {
            exchange.close();
        }
    }

    private static void handleRun(HttpExchange exchange) throws IOException {
        try {
            byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
            if (body.length > MAX_BODY_BYTES) {
                send(exchange, 413, "text/plain; charset=utf-8", "ERROR Body zu groß");
                return;
            }
            Outcome outcome = run("worker", new String(body, StandardCharsets.UTF_8));
            if (outcome.error() == null) {
                send(exchange, 200, "text/plain; charset=utf-8", "OK " + outcome.digest());
            } else {
                send(exchange, 422, "text/plain; charset=utf-8", "ERROR " + outcome.error());
            }
        } finally {
            exchange.close();
        }
    }

    private static void handlePreview(HttpExchange exchange) throws IOException {
        try {
            byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
            if (body.length > MAX_BODY_BYTES) {
                send(exchange, 413, "text/plain; charset=utf-8", "ERROR Body zu groß");
                return;
            }
            try {
                byte[] png = previewPng(new String(body, StandardCharsets.UTF_8));
                exchange.getResponseHeaders().set("Content-Type", "image/png");
                exchange.getResponseHeaders().set("Cache-Control", "no-store");
                exchange.sendResponseHeaders(200, png.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(png);
                }
            } catch (IllegalArgumentException ex) {
                send(exchange, 422, "text/plain; charset=utf-8", "ERROR " + ex.getMessage());
            }
        } finally {
            exchange.close();
        }
    }

    private static String buildHtmlPage(List<Block> blocks) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!doctype html><html lang=\"de\"><head><meta charset=\"utf-8\">");
        sb.append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">");
        sb.append("<title>vJava Live-Sandbox-Handbuch</title>");
        sb.append("<style>");
        sb.append("body{font:14px/1.5 system-ui,sans-serif;margin:24px auto;max-width:980px;padding:0 16px;");
        sb.append("background:#0f131d;color:#e6edf3}");
        sb.append("h1{margin:0 0 8px}pre,textarea{font:13px/1.4 ui-monospace,monospace;background:#181e2c;");
        sb.append("color:#e6edf3;border:1px solid #30363d;border-radius:8px;padding:10px;");
        sb.append("width:100%;box-sizing:border-box}");
        sb.append("button{background:#2f81f7;color:#fff;border:0;border-radius:6px;padding:6px 14px;cursor:pointer}");
        sb.append(".card{border:1px solid #30363d;border-radius:10px;padding:12px;margin:12px 0;background:#141925}");
        sb.append(".out{display:flex;gap:12px;align-items:center;margin-top:8px;flex-wrap:wrap}");
        sb.append("img.prev{border:1px solid #30363d;border-radius:6px;background:#090d16}");
        sb.append("</style></head><body>");
        sb.append("<h1>vJava Live-Sandbox-Handbuch</h1>");
        sb.append("<p>Gefundene vJava-Snippets: <strong id=\"count\">").append(blocks.size()).append("</strong></p>");
        sb.append("<div class=\"card\"><label for=\"editor\">Freier Editor</label>");
        sb.append("<textarea id=\"editor\" rows=\"6\">label start:\n    \"Hallo KAGAYAKI!\"\n    return\n</textarea>");
        sb.append("<div class=\"out\"><button id=\"runBtn\">Ausführen &amp; Vorschau</button>");
        sb.append("<code id=\"digest\"></code><img id=\"preview\" class=\"prev\" width=\"240\" ");
        sb.append("height=\"135\" alt=\"Szenenvorschau\"></div></div>");
        for (int i = 0; i < blocks.size(); i++) {
            Block b = blocks.get(i);
            sb.append("<section class=\"card\" data-snippet=\"").append(i).append("\">");
            sb.append("<div><strong>").append(escapeHtml(b.location())).append("</strong> ");
            sb.append("<button class=\"snippetRun\" data-idx=\"").append(i).append("\">Ausführen</button></div>");
            sb.append("<pre>").append(escapeHtml(b.source())).append("</pre>");
            sb.append("<div class=\"out\"><code class=\"res\" id=\"res-").append(i).append("\"></code></div>");
            sb.append("</section>");
        }
        sb.append("<script>");
        sb.append("const ed=document.getElementById('editor'),dg=document.getElementById('digest'),");
        sb.append("pv=document.getElementById('preview');");
        sb.append("async function runSrc(src,target){");
        sb.append("const r=await fetch('/run',{method:'POST',body:src});");
        sb.append("const t=await r.text();if(target)target.textContent=t;");
        sb.append("const p=await fetch('/preview',{method:'POST',body:src});");
        sb.append("if(p.ok){const u=URL.createObjectURL(await p.blob());");
        sb.append("if(pv.dataset.u)URL.revokeObjectURL(pv.dataset.u);");
        sb.append("pv.dataset.u=u;pv.src=u;}}");
        sb.append("document.getElementById('runBtn').onclick=()=>runSrc(ed.value,dg);");
        sb.append("document.querySelectorAll('.snippetRun').forEach(btn=>btn.onclick=()=>{");
        sb.append("const i=btn.dataset.idx;const src=btn.closest('.card').querySelector('pre').textContent;");
        sb.append("ed.value=src;runSrc(src,document.getElementById('res-'+i));});");
        sb.append("</script></body></html>");
        return sb.toString();
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private static byte[] renderAstPreview(VJavaAst.ScriptFileAst ast) {
        byte[] rgba = new byte[PREVIEW_WIDTH * PREVIEW_HEIGHT * 4];
        String sceneTag = "default";
        List<String> shownTags = new ArrayList<>();
        String firstDialogue = "";
        Map<String, String> charColors = new LinkedHashMap<>();
        for (VJavaAst.CharacterDef def : ast.characters()) {
            if (def.colorHex() != null && !def.colorHex().isBlank()) {
                charColors.put(def.id(), def.colorHex());
            }
        }
        for (VJavaAst.LabelNode label : ast.labels()) {
            for (VJavaAst.Statement stmt : label.statements()) {
                if (stmt instanceof VJavaAst.SceneStatement scene && scene.bgTag() != null) {
                    sceneTag = scene.bgTag();
                } else if (stmt instanceof VJavaAst.ShowStatement show && shownTags.size() < 4) {
                    shownTags.add(show.tag());
                } else if (stmt instanceof VJavaAst.SayStatement say && firstDialogue.isEmpty()
                        && say.text() != null) {
                    firstDialogue = say.text();
                }
            }
        }

        int bgHash = stableHash(sceneTag + ":" + ast.labels().size());
        int bgR = 18 + (bgHash & 0x1F);
        int bgG = 24 + ((bgHash >>> 5) & 0x1F);
        int bgB = 42 + ((bgHash >>> 10) & 0x2F);
        for (int y = 0; y < PREVIEW_HEIGHT; y++) {
            int grad = (y * 24) / PREVIEW_HEIGHT;
            for (int x = 0; x < PREVIEW_WIDTH; x++) {
                putPixel(rgba, x, y, bgR + grad / 2, bgG + grad / 2, bgB + grad, 255);
            }
        }

        int spriteCount = shownTags.size();
        for (int i = 0; i < spriteCount; i++) {
            String tag = shownTags.get(i);
            int[] rgb = parseHexOrHashColor(charColors.get(tag), tag);
            int cx = ((i + 1) * PREVIEW_WIDTH) / (spriteCount + 1);
            fillRect(rgba, cx - 14, 34, cx + 14, 92, rgb[0], rgb[1], rgb[2], 235);
            fillRect(rgba, cx - 9, 20, cx + 9, 36, Math.min(255, rgb[0] + 30),
                    Math.min(255, rgb[1] + 30), Math.min(255, rgb[2] + 30), 255);
        }

        // Dialogbox-Bereich
        fillRect(rgba, 12, PREVIEW_HEIGHT - 38, PREVIEW_WIDTH - 12, PREVIEW_HEIGHT - 8, 12, 16, 26, 235);
        strokeRect(rgba, 12, PREVIEW_HEIGHT - 38, PREVIEW_WIDTH - 12, PREVIEW_HEIGHT - 8, 88, 166, 255, 255);

        // Deterministischer Pseudo-Textbalken für Labels und erste Dialogzeile
        int barChars = Math.min(PREVIEW_WIDTH - 40, Math.max(12, firstDialogue.length() * 3));
        fillRect(rgba, 22, PREVIEW_HEIGHT - 26, 22 + barChars, PREVIEW_HEIGHT - 22, 220, 230, 245, 255);
        int labelBars = Math.min(6, ast.labels().size());
        for (int i = 0; i < labelBars; i++) {
            fillRect(rgba, 12 + i * 16, 10, 24 + i * 16, 16, 88, 166, 255, 220);
        }

        return PngImageCodec.encode(new PngImageCodec.Image(PREVIEW_WIDTH, PREVIEW_HEIGHT, rgba));
    }

    private static int[] parseHexOrHashColor(String hex, String fallbackTag) {
        if (hex != null) {
            String cleaned = hex.trim();
            if (cleaned.startsWith("#") && cleaned.length() == 7) {
                try {
                    return new int[] {
                        Integer.parseInt(cleaned.substring(1, 3), 16),
                        Integer.parseInt(cleaned.substring(3, 5), 16),
                        Integer.parseInt(cleaned.substring(5, 7), 16)
                    };
                } catch (NumberFormatException ignored) {
                    // Fallback auf Hash-Farbe.
                }
            }
        }
        int h = stableHash(fallbackTag);
        return new int[] {
            80 + (h & 0x7F),
            80 + ((h >>> 7) & 0x7F),
            100 + ((h >>> 14) & 0x7F)
        };
    }

    private static int stableHash(String text) {
        int h = 0x811C9DC5;
        for (int i = 0; i < text.length(); i++) {
            h ^= text.charAt(i);
            h *= 0x01000193;
        }
        return h & 0x7FFFFFFF;
    }

    private static void fillRect(byte[] rgba, int x0, int y0, int x1, int y1, int r, int g, int b, int a) {
        int minX = Math.max(0, x0);
        int maxX = Math.min(PREVIEW_WIDTH - 1, x1);
        int minY = Math.max(0, y0);
        int maxY = Math.min(PREVIEW_HEIGHT - 1, y1);
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                putPixel(rgba, x, y, r, g, b, a);
            }
        }
    }

    private static void strokeRect(byte[] rgba, int x0, int y0, int x1, int y1, int r, int g, int b, int a) {
        for (int x = x0; x <= x1; x++) {
            putPixel(rgba, x, y0, r, g, b, a);
            putPixel(rgba, x, y1, r, g, b, a);
        }
        for (int y = y0; y <= y1; y++) {
            putPixel(rgba, x0, y, r, g, b, a);
            putPixel(rgba, x1, y, r, g, b, a);
        }
    }

    private static void putPixel(byte[] rgba, int x, int y, int r, int g, int b, int a) {
        if (x < 0 || x >= PREVIEW_WIDTH || y < 0 || y >= PREVIEW_HEIGHT) {
            return;
        }
        int idx = (y * PREVIEW_WIDTH + x) * 4;
        rgba[idx] = (byte) Math.clamp(r, 0, 255);
        rgba[idx + 1] = (byte) Math.clamp(g, 0, 255);
        rgba[idx + 2] = (byte) Math.clamp(b, 0, 255);
        rgba[idx + 3] = (byte) Math.clamp(a, 0, 255);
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

    private static void send(HttpExchange exchange, int status, String contentType, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static VJavaAst.ScriptFileAst parseWithFallback(String source) {
        try {
            return parse(source);
        } catch (VJavaParseException direct) {
            try {
                return parse(harness(source));
            } catch (VJavaParseException wrapped) {
                throw direct;
            }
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
