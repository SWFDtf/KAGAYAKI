package de.swfdtf.tools;

import com.sun.net.httpserver.HttpServer;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2731}, {@code #2744}, {@code #2768}, {@code #2793}. */
class Chapter9HandoffTest {

    @TempDir
    Path dir;

    private static String script(int changed) {
        StringBuilder out = new StringBuilder("define e = Character(\"Eva\")\n\nlabel start:\n"
                + "    show e happy\n    voice \"vo/first.ogg\"\n");
        for (int i = 0; i < 100; i++) {
            out.append("    e \"").append(i < changed ? "Ein ganz neuer Satz mit Nummer " : "Der alte Satz ")
                    .append(i).append(" bleibt hier stehen.\"\n");
        }
        return out.toString();
    }

    private static void run(Path directory, String... command) throws IOException, InterruptedException {
        assertEquals(0, new ProcessBuilder(command).directory(directory.toFile()).inheritIO().start().waitFor());
    }

    private VJavaAst.ProjectAst project(String name, String source) throws IOException {
        Path root = Files.createDirectories(dir.resolve(name));
        Files.writeString(root.resolve("script.vjava"), source);
        return ProjectScanner.scan(root);
    }

    @Test
    void deltaPackageHoldsExactlyTheChangedLinesAndIsMuchSmaller() throws Exception {
        Path repo = Files.createDirectories(dir.resolve("repo"));
        Files.writeString(repo.resolve("script.vjava"), script(0));
        run(repo, "git", "init", "-q");
        run(repo, "git", "add", "script.vjava");
        run(repo, "git", "-c", "user.name=t", "-c", "user.email=t@t", "-c", "commit.gpgsign=false", "commit", "-qm",
                "a");
        run(repo, "git", "tag", "v1.0");
        Files.writeString(repo.resolve("script.vjava"), script(5));
        VJavaAst.ProjectAst before = LocDeltaPackager.scanRevision(repo, "v1.0", dir.resolve("old"));
        VJavaAst.ProjectAst after = ProjectScanner.scan(repo);

        List<LocDeltaPackager.Entry> delta = LocDeltaPackager.delta(before, after, "english");

        List<String> old = VoiceScriptExporter.collect(before).stream().map(VoiceScriptExporter.VoiceLine::id)
                .toList();
        assertEquals(VoiceScriptExporter.collect(after).stream().map(VoiceScriptExporter.VoiceLine::id)
                .filter(id -> !old.contains(id)).toList(), delta.stream().map(LocDeltaPackager.Entry::id).toList());
        assertEquals(5, delta.size());
        assertEquals(List.of("vo/first.ogg"), delta.get(0).audio());
        int full = LocDeltaPackager.toJson(LocDeltaPackager.delta(project("empty", "label x:\n    return\n"), after,
                "english")).length();
        assertTrue(LocDeltaPackager.toJson(delta).length() < full * 0.15);
        assertThrows(IOException.class, () -> LocDeltaPackager.scanRevision(repo, "--help", dir.resolve("x")));
    }

    @Test
    void recordingScriptIsGroupedByCharacterAndSession() throws IOException {
        String html = VoiceScriptExporter.toRecordingHtml(project("p", script(0)), 40);

        assertTrue(html.contains("Eva · Sitzung 1") && html.contains("Eva · Sitzung 3"));
        assertTrue(html.contains("vo/first.ogg") && html.contains("happy"));
        assertTrue(html.contains(" s · ") && html.contains("break-before:page"));
    }

    @Test
    void webhookReceivesTheExactNewWordCountPerLanguage() throws IOException {
        String base = "define e = Character(\"Eva\")\n\nlabel start:\n    e \"Hallo Welt.\"\n";
        String next = base + "    e \"Drei neue Wörter.\"\n\ntranslate english strings:\n"
                + "    old \"Hallo Welt.\"\n    new \"Hello world.\"\n";
        List<LocCiNotifier.Delta> deltas = LocCiNotifier.deltas(project("a", base), project("b", next),
                List.of("english", "french"));
        assertEquals(List.of(3, 3), deltas.stream().map(LocCiNotifier.Delta::newWords).toList());

        List<String> received = new ArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/hook", exchange -> {
            received.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        try {
            URI hook = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/hook");
            assertTrue(LocCiNotifier.send(hook, deltas));
        } finally {
            server.stop(0);
        }
        assertTrue(received.get(0).startsWith("{\"embeds\": [{"));
        assertTrue(received.get(0).contains("{\"name\": \"english\", \"value\": \"+3 Wörter, Abdeckung 40.0 %\""));
    }

    @Test
    void renamingAKeyLeavesNoReferenceBehind() throws IOException {
        Path root = Files.createDirectories(dir.resolve("r/tl"));
        Files.writeString(root.resolve("en.vjava"), "old \"menu.start_game\"\nnew \"menu.start_game_hint\"\n");
        Files.writeString(root.getParent().resolve("Test.java"), "assertKey(\"menu.start_game\");");

        Map<String, Integer> changed = RenameLocKey.rename(root.getParent(), "menu.start_game", "menu.new_journey");

        assertEquals(Map.of("Test.java", 1, "tl/en.vjava", 1), changed);
        assertEquals("old \"menu.new_journey\"\nnew \"menu.start_game_hint\"\n",
                Files.readString(root.resolve("en.vjava")));
        assertThrows(IllegalArgumentException.class,
                () -> RenameLocKey.rename(root.getParent(), "menu.start_game_hint", "menu.new_journey"));
    }
}
