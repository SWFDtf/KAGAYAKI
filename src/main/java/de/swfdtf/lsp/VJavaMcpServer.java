package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.StoryFlowchartExtractor;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.narrative.StoryNode;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Model-Context-Protocol-Server für ein vJava-Projekt ({@code #5404}), Transport stdio (eine JSON-RPC-2.0-Nachricht
 * je Zeile). Werkzeuge: {@code project_overview}, {@code search_symbols}, {@code story_graph},
 * {@code story_paths}, {@code label_source}. Jeder Aufruf liest das Projekt neu; es wird nur gelesen.
 *
 * <p>Start: {@code java -cp … de.swfdtf.lsp.VJavaMcpServer <projektordner>}.</p>
 */
public final class VJavaMcpServer {

    private static final String PROTOCOL = "2025-06-18";
    private static final int MAX_PATHS = 50;
    private final Path root;

    /**
     * Erzeugt den Server.
     *
     * @param root Projektwurzel
     */
    public VJavaMcpServer(Path root) {
        this.root = Objects.requireNonNull(root, "root").toAbsolutePath().normalize();
    }

    /**
     * Startet den Server über stdin/stdout.
     *
     * @param args Projektordner
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public static void main(String[] args) throws IOException {
        new VJavaMcpServer(Path.of(args.length > 0 ? args[0] : ".")).serve(System.in, System.out);
    }

    /**
     * Bedient einen Client bis zum Stromende.
     *
     * @param in  Anfragen
     * @param out Antworten
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public void serve(InputStream in, OutputStream out) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        for (String line = reader.readLine(); line != null; line = reader.readLine()) {
            if (line.isBlank()) {
                continue;
            }
            JsonObject response;
            try {
                response = handle(JsonParser.parseString(line).getAsJsonObject());
            } catch (JsonParseException | IllegalStateException e) {
                response = error(null, JsonRpcConnection.PARSE_ERROR, "Parse error");
            }
            if (response != null) {
                out.write((response + "\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
            }
        }
    }

    private JsonObject handle(JsonObject msg) {
        JsonElement id = msg.get("id");
        if (id == null || !msg.has("method")) {
            return null;
        }
        String method = msg.get("method").getAsString();
        JsonObject params = msg.has("params") ? msg.getAsJsonObject("params") : new JsonObject();
        JsonObject result = new JsonObject();
        switch (method) {
            case "initialize" -> {
                result.addProperty("protocolVersion", params.has("protocolVersion")
                        ? params.get("protocolVersion").getAsString() : PROTOCOL);
                JsonObject capabilities = new JsonObject();
                capabilities.add("tools", new JsonObject());
                result.add("capabilities", capabilities);
                JsonObject info = new JsonObject();
                info.addProperty("name", "kagayaki-vjava");
                info.addProperty("version", "1.0.0");
                result.add("serverInfo", info);
            }
            case "ping" -> {
                // Leeres Ergebnis.
            }
            case "tools/list" -> result.add("tools", tools());
            case "tools/call" -> {
                JsonObject args = params.has("arguments") ? params.getAsJsonObject("arguments") : new JsonObject();
                String name = params.has("name") ? params.get("name").getAsString() : "";
                String text;
                boolean failed = false;
                try {
                    text = call(name, args);
                } catch (IllegalArgumentException | UncheckedIOException e) {
                    text = String.valueOf(e.getMessage());
                    failed = true;
                }
                JsonObject content = new JsonObject();
                content.addProperty("type", "text");
                content.addProperty("text", text);
                JsonArray list = new JsonArray();
                list.add(content);
                result.add("content", list);
                result.addProperty("isError", failed);
            }
            default -> {
                return error(id, JsonRpcConnection.METHOD_NOT_FOUND, "Unbekannte Methode: " + method);
            }
        }
        JsonObject response = new JsonObject();
        response.addProperty("jsonrpc", "2.0");
        response.add("id", id);
        response.add("result", result);
        return response;
    }

    private static JsonObject error(JsonElement id, int code, String message) {
        JsonObject error = new JsonObject();
        error.addProperty("code", code);
        error.addProperty("message", message);
        JsonObject response = new JsonObject();
        response.addProperty("jsonrpc", "2.0");
        response.add("id", id);
        response.add("error", error);
        return response;
    }

    private static JsonArray tools() {
        JsonArray tools = new JsonArray();
        tools.add(tool("project_overview", "Figuren und Labels des Projekts."));
        tools.add(tool("search_symbols", "Sucht Figuren, Labels und Variablen nach Teilnamen.", "query"));
        tools.add(tool("story_graph", "Story-Graph (Knoten, Übergänge mit Auswahltext und Bedingung)."));
        tools.add(tool("story_paths", "Alle Wege ab Label 'from'; mit 'to' nur Wege zu diesem Label.", "from",
                "to?"));
        tools.add(tool("label_source", "Quelltext eines Labels (Dialoge und Befehle).", "label"));
        return tools;
    }

    private static JsonObject tool(String name, String description, String... args) {
        JsonObject properties = new JsonObject();
        JsonArray required = new JsonArray();
        for (String arg : args) {
            String key = arg.replace("?", "");
            JsonObject type = new JsonObject();
            type.addProperty("type", "string");
            properties.add(key, type);
            if (!arg.endsWith("?")) {
                required.add(key);
            }
        }
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");
        schema.add("properties", properties);
        schema.add("required", required);
        JsonObject tool = new JsonObject();
        tool.addProperty("name", name);
        tool.addProperty("description", description);
        tool.add("inputSchema", schema);
        return tool;
    }

    private String call(String name, JsonObject args) {
        return switch (name) {
            case "project_overview" -> overview();
            case "search_symbols" -> search(required(args, "query"));
            case "story_graph" -> graphJson();
            case "story_paths" -> paths(required(args, "from"),
                    args.has("to") ? args.get("to").getAsString() : null);
            case "label_source" -> source(required(args, "label"));
            default -> throw new IllegalArgumentException("Unbekanntes Werkzeug: " + name);
        };
    }

    /** Graph ohne Durchfall-Kanten: die Laufzeit beendet die Story am Label-Ende. */
    private String graphJson() {
        JsonObject json = StoryGraphExport.toJson(StoryFlowchartExtractor.fromDirectory(root));
        JsonArray edges = new JsonArray();
        json.getAsJsonArray("edges").forEach(e -> {
            if (!ChoiceEdge.Kind.FALLTHROUGH.name()
                    .equalsIgnoreCase(e.getAsJsonObject().get("kind").getAsString())) {
                edges.add(e);
            }
        });
        json.add("edges", edges);
        return json.toString();
    }

    private static String required(JsonObject args, String key) {
        if (!args.has(key)) {
            throw new IllegalArgumentException("Argument fehlt: " + key);
        }
        return args.get(key).getAsString();
    }

    private String overview() {
        VJavaAst.ProjectAst project = ProjectScanner.scan(root);
        StringBuilder out = new StringBuilder("Figuren:\n");
        project.characters().values().stream().map(c -> "- " + c.id() + " = " + c.displayName()).sorted()
                .forEach(l -> out.append(l).append('\n'));
        out.append("Labels:\n");
        project.labels().keySet().stream().sorted().forEach(l -> out.append("- ").append(l).append('\n'));
        return out.toString();
    }

    private String search(String query) {
        VJavaAst.ProjectAst project = ProjectScanner.scan(root);
        String needle = query.toLowerCase(Locale.ROOT);
        List<String> hits = new ArrayList<>();
        project.characters().values().forEach(c -> {
            if ((c.id() + " " + c.displayName()).toLowerCase(Locale.ROOT).contains(needle)) {
                hits.add("character " + c.id() + " (" + c.displayName() + ") " + at(c.sourceFile(), c.lineNumber()));
            }
        });
        project.labels().values().forEach(l -> {
            if (l.name().toLowerCase(Locale.ROOT).contains(needle)) {
                hits.add("label " + l.name() + " " + at(l.sourceFile(), l.lineNumber()));
            }
        });
        project.defaultVariables().forEach(v -> {
            if (v.varName().toLowerCase(Locale.ROOT).contains(needle)) {
                hits.add("variable " + v.varName() + " " + at(v.sourceFile(), v.lineNumber()));
            }
        });
        return hits.isEmpty() ? "Keine Treffer." : String.join("\n", hits.stream().sorted().toList());
    }

    private String at(String file, int line) {
        Path path = root.resolve(file).normalize();
        return (path.startsWith(root) ? root.relativize(path) : path.getFileName()).toString().replace('\\', '/')
                + ":" + line;
    }

    private String paths(String from, String to) {
        StoryGraph graph = StoryFlowchartExtractor.fromDirectory(root);
        StoryNode start = graph.nodeByKey(StoryFlowchartExtractor.labelKey(from))
                .orElseThrow(() -> new IllegalArgumentException("Unbekanntes Label: " + from));
        if (to != null && graph.nodeByKey(StoryFlowchartExtractor.labelKey(to)).isEmpty()) {
            throw new IllegalArgumentException("Unbekanntes Label: " + to);
        }
        List<String> found = new ArrayList<>();
        walk(graph, start.id(), to == null ? null : StoryFlowchartExtractor.labelKey(to), from, new LinkedHashSet<>(),
                found);
        if (found.isEmpty()) {
            return "Kein Weg von " + from + " nach " + to + ".";
        }
        return String.join("\n", found) + (found.size() >= MAX_PATHS ? "\n(gekürzt)" : "");
    }

    private static void walk(StoryGraph graph, int node, String target, String path, Set<Integer> seen,
                             List<String> found) {
        if (found.size() >= MAX_PATHS) {
            return;
        }
        if (target != null && graph.node(node).key().equals(target)) {
            found.add(path);
            return;
        }
        seen.add(node);
        boolean extended = false;
        for (ChoiceEdge edge : graph.outgoing(node)) {
            if (seen.contains(edge.to()) || edge.kind() == ChoiceEdge.Kind.FALLTHROUGH) {
                continue;
            }
            extended = true;
            String key = graph.node(edge.to()).key();
            String step = " -> [" + edge.kind().name().toLowerCase(Locale.ROOT)
                    + (edge.text() == null ? "" : " \"" + edge.text() + "\"")
                    + (edge.guard() == null ? "" : " wenn " + edge.guard().source()) + "] "
                    + (key.startsWith("label:") ? key.substring("label:".length()) : "(Zusammenführung)");
            walk(graph, edge.to(), target, path + step, seen, found);
        }
        seen.remove(node);
        if (!extended && target == null) {
            found.add(path + " (Ende)");
        }
    }

    private String source(String label) {
        VJavaAst.LabelNode node = ProjectScanner.scan(root).labels().get(label);
        if (node == null) {
            throw new IllegalArgumentException("Unbekanntes Label: " + label);
        }
        try {
            List<String> lines = Files.readAllLines(root.resolve(node.sourceFile()), StandardCharsets.UTF_8);
            int from = node.lineNumber() - 1;
            int indent = indent(lines.get(from));
            StringBuilder out = new StringBuilder(lines.get(from)).append('\n');
            for (int i = from + 1; i < lines.size(); i++) {
                if (!lines.get(i).isBlank() && indent(lines.get(i)) <= indent) {
                    break;
                }
                out.append(lines.get(i)).append('\n');
            }
            return out.toString().stripTrailing();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static int indent(String line) {
        return line.length() - line.stripLeading().length();
    }
}
