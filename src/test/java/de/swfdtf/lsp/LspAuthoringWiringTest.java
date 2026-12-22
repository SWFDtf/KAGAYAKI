package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanzkriterien {@code #5318}–{@code #5323} über das Protokoll gegen den echten Server.
 */
@Timeout(60)
class LspAuthoringWiringTest {

    private static final String MACRO_TEXT = """
            macro inner(wort):
                "Ich sage wort."

            macro outer(wort):
                inner(wort)
                jump ende

            label start:
                outer(Moin)

            label ende:
                return
            """;

    @TempDir
    Path dir;

    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final List<JsonObject> published = new ArrayList<>();
    private final List<JsonObject> serverRequests = new ArrayList<>();
    private JsonRpcConnection client;
    private int nextId;

    @AfterEach
    void shutdown() {
        exec.shutdownNow();
    }

    @Test
    void spellCheckerReportsDialogueWordsButNotVariableNames() throws Exception {
        write("dictionaries/de.dic", "6\nHallo\nHaus/N\nist\ndein\ngroß\nNummer\n");
        write("dictionaries/de.aff", "SET UTF-8\nSFX N Y 1\nSFX N 0 es .\n");
        write("dictionaries/project.txt", "Kagayaki\n");
        start(dir);
        String uri = open("game/script.vjava", """
                default goldbetrag = 0
                define sofie = Character("Sofie")
                label start:
                    $ spielername = "Kai"
                    sofie "Hallo [spielername], dein Hauus ist {b}groß{/b}"
                    "goldbetrag spielername Kagayaki Hauses Nummer $goldbetrag"
                    play music "audio/xyzzy.ogg"
                """);
        List<String> spelling = messages(uri, DialogueSpellChecker.CODE);
        assertEquals(List.of("Unbekanntes Wort (de): Hauus"), spelling);
    }

    @Test
    void tripleRepetitionInAParagraphIsAHint() throws Exception {
        start(dir);
        String uri = open("a.vjava", """
                label start:
                    "Der Garten ist still."
                    "Im Garten blüht es."
                    "Ich liebe den Garten."
                """);
        JsonObject hint = only(uri, ProseStyleAnalyzer.REPETITION);
        assertEquals(4, hint.get("severity").getAsInt());
        assertEquals(3, hint.getAsJsonObject("range").getAsJsonObject("start").get("line").getAsInt());
        String split = open("b.vjava", """
                label other:
                    "Der Garten ist still."
                    "Im Garten blüht es."

                    "Ich liebe den Garten."
                """);
        assertTrue(messages(split, ProseStyleAnalyzer.REPETITION).isEmpty(), "Leerzeile trennt Absätze");
    }

    @Test
    void characterWithFormalAddressRuleGetsAHintForDu() throws Exception {
        start(dir);
        open("chars.vjava", """
                # @voice siezt immer
                define butler = Character("Butler")
                define kind = Character("Kind")
                """);
        String uri = open("scene.vjava", """
                label start:
                    butler "Hast du gut geschlafen?"
                    butler "Haben Sie gut geschlafen?"
                    kind "Und du?"
                """);
        JsonObject hint = only(uri, VoiceConsistencyHints.ADDRESS);
        assertEquals(1, hint.getAsJsonObject("range").getAsJsonObject("start").get("line").getAsInt());
        assertTrue(hint.get("message").getAsString().contains("du"));
    }

    @Test
    void librarySymbolIsNavigableAndForeignProjectsAreInvisible() throws Exception {
        write("lib/kagayaki.project", "{\"name\": \"lib\"}");
        Path lib = write("lib/common.vjava", "label gruss:\n    return\n");
        write("other/kagayaki.project", "{\"name\": \"other\"}");
        write("other/other.vjava", "label gruss:\n    return\nlabel fremd:\n    return\n");
        write("game/kagayaki.project", "{\"name\": \"game\", \"dependencies\": [\"../lib\"]}");
        start(dir.resolve("game"), dir.resolve("other"));
        String uri = open("game/main.vjava", "label start:\n    call gruss\n    jump fremd\n");
        JsonArray target = request("textDocument/definition", pos(uri, 1, 10)).getAsJsonArray();
        assertEquals(1, target.size(), target.toString());
        assertEquals(lib.toUri().toString(), target.get(0).getAsJsonObject().get("uri").getAsString());
        assertEquals(0, request("textDocument/definition", pos(uri, 2, 10)).getAsJsonArray().size());
    }

    @Test
    void expandMacroOpensANavigableVirtualDocument() throws Exception {
        start(dir);
        String uri = open("macro.vjava", MACRO_TEXT);
        JsonArray actions = request("textDocument/codeAction", "{\"textDocument\": {\"uri\": " + q(uri)
                + "}, \"range\": {\"start\": {\"line\": 8, \"character\": 4}, \"end\": {\"line\": 8, "
                + "\"character\": 4}}, \"context\": {\"diagnostics\": []}}").getAsJsonArray();
        JsonObject command = null;
        for (JsonElement a : actions) {
            if (a.getAsJsonObject().get("title").getAsString().equals("Makro expandieren")) {
                command = a.getAsJsonObject().getAsJsonObject("command");
            }
        }
        JsonObject doc = request("workspace/executeCommand", command.toString()).getAsJsonObject();
        String virtual = doc.get("uri").getAsString();
        assertTrue(virtual.startsWith("vjava-gen://"), virtual);
        assertTrue(doc.get("readOnly").getAsBoolean());
        String text = doc.get("text").getAsString();
        assertTrue(text.contains("\"Ich sage Moin.\"\njump ende"), text);
        assertEquals(doc, request("vjava/virtualDocument", "{\"uri\": " + q(virtual) + "}"));
        assertEquals("window/showDocument", serverRequests.get(0).get("method").getAsString());
        assertEquals(virtual, serverRequests.get(0).getAsJsonObject("params").get("uri").getAsString());
        notify("textDocument/didOpen", openParams(virtual, text));
        JsonArray target = request("textDocument/definition", pos(virtual, 2, 6)).getAsJsonArray();
        assertEquals(uri, target.get(0).getAsJsonObject().get("uri").getAsString());
        assertEquals(10, target.get(0).getAsJsonObject().getAsJsonObject("range").getAsJsonObject("start")
                .get("line").getAsInt());
    }

    @Test
    void hoverShowsAllStagesOfNestedMacrosAsTheEngineExpandsThem() throws Exception {
        start(dir);
        String uri = open("macro.vjava", MACRO_TEXT);
        String md = request("textDocument/hover", pos(uri, 8, 5)).getAsJsonObject().getAsJsonObject("contents")
                .get("value").getAsString();
        assertTrue(md.contains("Aufruf:\n```vjava\nouter(Moin)\n```"), md);
        assertTrue(md.contains("Stufe 1:\n```vjava\ninner(Moin)\njump ende\n```"), md);
        assertTrue(md.contains("Stufe 2:\n```vjava\n\"Ich sage Moin.\"\njump ende\n```"), md);
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(dir.resolve("macro.vjava"), MACRO_TEXT);
        assertEquals(2, ast.labels().get(0).statements().size(), "Engine-Parser expandiert verschachtelt");
        String cycle = "macro a(x):\n    a(x)\n\nlabel start:\n    a(1)\n";
        assertThrows(VJavaParseException.class, () -> VJavaParser.parse(dir.resolve("c.vjava"), cycle));
        assertFalse(md.contains("nicht expandierbar"));
    }

    private Path write(String name, String text) throws IOException {
        Path file = dir.resolve(name);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, text, StandardCharsets.UTF_8);
    }

    private void start(Path... folders) throws IOException {
        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
        client = new JsonRpcConnection(clientIn, toServer);
        JsonArray list = new JsonArray();
        for (Path folder : folders) {
            JsonObject f = new JsonObject();
            f.addProperty("uri", folder.toUri().toString());
            f.addProperty("name", folder.getFileName().toString());
            list.add(f);
        }
        request("initialize", "{\"capabilities\": {\"window\": {\"showDocument\": {\"support\": true}}}, "
                + "\"workspaceFolders\": " + list + "}");
        notify("initialized", "{}");
    }

    private String open(String name, String text) throws IOException {
        String uri = write(name, text).toUri().toString();
        notify("textDocument/didOpen", openParams(uri, text));
        return uri;
    }

    private static String openParams(String uri, String text) {
        JsonObject doc = new JsonObject();
        doc.addProperty("uri", uri);
        doc.addProperty("languageId", "vjava");
        doc.addProperty("version", 1);
        doc.addProperty("text", text);
        JsonObject params = new JsonObject();
        params.add("textDocument", doc);
        return params.toString();
    }

    private void notify(String method, String params) throws IOException {
        client.notify(method, JsonParser.parseString(params));
    }

    private JsonElement request(String method, String params) throws IOException {
        int id = ++nextId;
        client.request(id, method, JsonParser.parseString(params));
        while (true) {
            JsonObject m = client.read().json();
            if (!m.has("method") && m.has("id") && m.get("id").getAsInt() == id) {
                assertFalse(m.has("error"), m.toString());
                return m.get("result");
            }
            collect(m);
        }
    }

    private void collect(JsonObject m) {
        if (m.has("method") && m.has("id")) {
            serverRequests.add(m);
        } else if (m.has("method")) {
            published.add(m.getAsJsonObject("params"));
        }
    }

    /** Letzte veröffentlichte Diagnosen eines Dokuments mit diesem Code. */
    private List<JsonObject> diagnostics(String uri, String code) throws IOException {
        request("textDocument/documentSymbol", "{\"textDocument\": {\"uri\": " + q(uri) + "}}");
        JsonArray last = new JsonArray();
        for (JsonObject p : published) {
            if (p.has("uri") && p.get("uri").getAsString().equals(uri)) {
                last = p.getAsJsonArray("diagnostics");
            }
        }
        List<JsonObject> out = new ArrayList<>();
        for (JsonElement d : last) {
            if (d.getAsJsonObject().get("code").getAsString().equals(code)) {
                out.add(d.getAsJsonObject());
            }
        }
        return out;
    }

    private List<String> messages(String uri, String code) throws IOException {
        return diagnostics(uri, code).stream().map(d -> d.get("message").getAsString()).toList();
    }

    private JsonObject only(String uri, String code) throws IOException {
        List<JsonObject> found = diagnostics(uri, code);
        assertEquals(1, found.size(), found.toString());
        return found.get(0);
    }

    private static String pos(String uri, int line, int character) {
        return "{\"textDocument\": {\"uri\": " + q(uri) + "}, \"position\": {\"line\": " + line
                + ", \"character\": " + character + "}}";
    }

    private static String q(String value) {
        return "\"" + value + "\"";
    }
}
