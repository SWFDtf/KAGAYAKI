package de.swfdtf.tools;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lokale Webseite zum Ausprobieren der Formatter-Optionen mit Live-Ergebnis und Export als
 * {@value FormatterConfig#FILE_NAME} ({@code #5389}); unter {@code /tour} läuft die Sprach-Tour
 * {@link VJavaTour} ({@code #5393}).
 *
 * <p>Die Seite formatiert nicht selbst, sondern ruft den Server, der denselben {@link VJavaFormatter} wie
 * {@link FormatterCli} nutzt. Der Server lauscht nur auf {@code 127.0.0.1} und lehnt fremde {@code Host}-Kopfzeilen
 * ab; er schreibt keine Dateien.</p>
 */
public final class FormatterPlayground implements AutoCloseable {

    private static final int MAX_BODY = 256 * 1024;
    private static final String HTML = "text/html; charset=utf-8";
    private static final String TEXT = "text/plain; charset=utf-8";
    private static final String JSON = "application/json; charset=utf-8";

    private static final String STYLE = """
            <meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <style>
            :root{color-scheme:light dark}
            body{font:15px/1.5 -apple-system,system-ui,sans-serif;margin:24px auto;max-width:1100px;padding:0 16px}
            h1{font-size:28px;letter-spacing:-.02em;line-height:1.15}
            textarea,pre{font:13px/1.45 ui-monospace,Menlo,monospace;width:100%;min-height:340px;box-sizing:border-box;
            border:1px solid #8884;border-radius:10px;padding:12px;margin:0;overflow:auto;white-space:pre}
            .two{display:grid;grid-template-columns:1fr 1fr;gap:16px}
            label{margin-right:16px}input,select,button{font:inherit;border-radius:8px}
            button{padding:6px 16px}button:active{transform:scale(.97)}
            @media (max-width:700px){.two{grid-template-columns:1fr}}
            </style>
            """;

    private static final String PLAYGROUND_PAGE = """
            <!doctype html><html lang="de"><head><title>vJava Formatter-Playground</title>%s</head><body>
            <h1>Formatter-Playground</h1><p><a href="/tour">Zur Sprach-Tour</a></p>
            <form id="f" method="post" action="/export">
            <p><label>Breite <input type="number" name="width" value="100" min="40" max="240"></label>
            <label>Einrückung <input type="number" name="indent" value="4" min="1" max="8"></label>
            <label>Klammerstil <select name="brace_style"><option>same_line</option>
            <option>next_line</option></select></label>
            <label><input type="checkbox" name="dialogue_wrap" value="true"> Dialog umbrechen</label>
            <label>Leerzeilen <input type="number" name="max_blank_lines" value="2" min="0" max="5"></label>
            <button type="submit">Konfiguration exportieren</button></p></form>
            <div class="two"><textarea id="src" spellcheck="false">label start:
            \t"Hallo."
                return
            </textarea><pre id="out"></pre></div>
            <script>
            const f=document.getElementById('f'),src=document.getElementById('src'),out=document.getElementById('out');
            let seq=0;
            async function run(){const n=++seq;const p=new URLSearchParams(new FormData(f));p.set('source',src.value);
            const r=await fetch('/format',{method:'POST',body:p});const t=await r.text();
            if(n===seq)out.textContent=t;}
            f.addEventListener('input',run);src.addEventListener('input',run);run();
            </script></body></html>
            """.formatted(STYLE);

    private static final String TOUR_PAGE = """
            <!doctype html><html lang="de"><head><title>vJava-Tour</title>%s</head><body>
            <h1 id="title">vJava-Tour</h1><p><a href="/">Zum Formatter</a> · <select id="pick"></select></p>
            <p id="explanation"></p><div class="two"><pre id="example"></pre>
            <textarea id="src" spellcheck="false"></textarea></div>
            <p><b id="task"></b></p><p><button id="check">Prüfen</button> <button id="next">Weiter</button></p>
            <p id="result" role="status"></p>
            <script>
            const $=id=>document.getElementById(id);let lessons=[],i=0;
            function show(n){i=n;const l=lessons[i];$('title').textContent=l.id+'. '+l.title;$('pick').value=i;
            for(const k of ['explanation','example','task'])$(k).textContent=l[k];
            $('src').value=l.starter;$('result').textContent='';}
            fetch('/tour/lessons').then(r=>r.json()).then(all=>{lessons=all;
            all.forEach((l,n)=>$('pick').add(new Option(l.id+'. '+l.title,n)));show(0);});
            $('pick').onchange=e=>show(+e.target.value);
            $('next').onclick=()=>show(Math.min(i+1,lessons.length-1));
            $('check').onclick=async()=>{const p=new URLSearchParams({id:lessons[i].id,source:$('src').value});
            const r=await(await fetch('/tour/check',{method:'POST',body:p})).json();
            $('result').textContent=r.solved?'Geschafft!':(r.messages.join(' '));};
            </script></body></html>
            """.formatted(STYLE);

    private final HttpServer server;

    private FormatterPlayground(HttpServer server) {
        this.server = server;
    }

    /**
     * Startet den Server auf {@code 127.0.0.1}.
     *
     * @param port Port; {@code 0} wählt einen freien
     * @return laufender Playground
     * @throws IOException wenn der Port nicht geöffnet werden kann
     */
    public static FormatterPlayground start(int port) throws IOException {
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        FormatterPlayground playground = new FormatterPlayground(server);
        server.createContext("/", playground::handle);
        server.start();
        return playground;
    }

    /**
     * Liefert den Port.
     *
     * @return gebundener Port
     */
    public int port() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
    }

    /**
     * Schreibt die Optionen als Inhalt einer {@value FormatterConfig#FILE_NAME}; alle Schlüssel sind gesetzt, damit
     * übergeordnete Dateien nichts überschreiben.
     *
     * @param config Optionen
     * @return Dateiinhalt
     */
    public static String exportToml(FormatterConfig config) {
        return "width = " + config.width() + "\n"
                + "indent = " + config.indent() + "\n"
                + "brace_style = \"" + config.braceStyle() + "\"\n"
                + "dialogue_wrap = " + config.dialogueWrap() + "\n"
                + "max_blank_lines = " + config.maxBlankLines() + "\n";
    }

    private static FormatterConfig config(Map<String, String> form) {
        FormatterConfig d = FormatterConfig.DEFAULTS;
        return new FormatterConfig(number(form, "width", d.width()), number(form, "indent", d.indent()),
                form.getOrDefault("brace_style", d.braceStyle()),
                Boolean.parseBoolean(form.getOrDefault("dialogue_wrap", "false")),
                number(form, "max_blank_lines", d.maxBlankLines()));
    }

    private static int number(Map<String, String> form, String key, int fallback) {
        String value = form.get(key);
        return value == null || value.isEmpty() ? fallback : Integer.parseInt(value);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String host = exchange.getRequestHeaders().getFirst("Host");
            if (!("127.0.0.1:" + port()).equals(host) && !("localhost:" + port()).equals(host)) {
                send(exchange, 403, TEXT, "Fremder Host");
                return;
            }
            String path = exchange.getRequestURI().getPath();
            if ("GET".equals(exchange.getRequestMethod())) {
                switch (path) {
                    case "/" -> send(exchange, 200, HTML, PLAYGROUND_PAGE);
                    case "/tour" -> send(exchange, 200, HTML, TOUR_PAGE);
                    case "/tour/lessons" -> send(exchange, 200, JSON, lessonsJson());
                    default -> send(exchange, 404, TEXT, "Nicht gefunden");
                }
                return;
            }
            try (InputStream in = exchange.getRequestBody()) {
                byte[] body = in.readNBytes(MAX_BODY + 1);
                if (body.length > MAX_BODY) {
                    send(exchange, 413, TEXT, "Eingabe zu groß");
                    return;
                }
                post(exchange, path, parseForm(new String(body, StandardCharsets.UTF_8)));
            } catch (IllegalArgumentException | FormatterConfig.FormatterConfigException e) {
                send(exchange, 400, TEXT, String.valueOf(e.getMessage()));
            }
        }
    }

    private static void post(HttpExchange exchange, String path, Map<String, String> form) throws IOException {
        switch (path) {
            case "/format" -> send(exchange, 200, TEXT,
                    VJavaFormatter.format(form.getOrDefault("source", ""), config(form)));
            case "/export" -> {
                exchange.getResponseHeaders().set("Content-Disposition",
                        "attachment; filename=\"" + FormatterConfig.FILE_NAME + "\"");
                send(exchange, 200, "application/toml; charset=utf-8", exportToml(config(form)));
            }
            case "/tour/check" -> {
                TutorialExerciseChecker.Report report = VJavaTour.check(number(form, "id", 0),
                        form.getOrDefault("source", ""));
                List<String> messages = report.parsed()
                        ? report.results().stream().filter(r -> !r.passed()).map(r -> r.hint()).toList()
                        : List.of("Das versteht der Parser noch nicht: " + report.parseError());
                send(exchange, 200, JSON, new Gson().toJson(Map.of("solved", report.solved(), "messages", messages)));
            }
            default -> send(exchange, 404, TEXT, "Nicht gefunden");
        }
    }

    private static String lessonsJson() {
        return new Gson().toJson(VJavaTour.lessons().stream().map(l -> Map.of("id", l.id(), "title", l.title(),
                "explanation", l.explanation(), "example", l.example(), "task", l.task(), "starter", l.starter()))
                .toList());
    }

    private static Map<String, String> parseForm(String body) {
        Map<String, String> form = new HashMap<>();
        for (String pair : body.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                form.put(URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8),
                        URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
            }
        }
        return form;
    }

    private static void send(HttpExchange exchange, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    /**
     * Startet den Playground und läuft bis zum Abbruch.
     *
     * @param args optional der Port (Standard 8765)
     * @throws IOException wenn der Port nicht geöffnet werden kann
     */
    public static void main(String[] args) throws IOException {
        FormatterPlayground playground = start(args.length > 0 ? Integer.parseInt(args[0]) : 8765);
        System.out.println("Playground: http://127.0.0.1:" + playground.port() + "/  (Abbruch mit Strg+C)");
    }
}
