package de.swfdtf.tools;

import com.sun.net.httpserver.HttpServer;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.MainMenuScreen;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt das On-Demand-Asset-Streaming ({@code #2851}) über einen Loopback-CDN. */
@Timeout(120)
class VpakStreamingTest {

    private static final int CHAPTERS = 8;
    private static final int ASSET_BYTES = 200_000;

    /** Projekt mit acht Kapiteln; je Kapitel ein Hintergrund und eine Musik. */
    private static Path project(Path dir) throws IOException {
        Files.createDirectories(dir.resolve("chapters"));
        ProjectDescriptor descriptor = ProjectDescriptor.createDefault("Streaming");
        descriptor.setIconPath("assets/icon.png");
        ProjectDescriptor.save(dir, descriptor);
        asset(dir, "assets/icon.png", 512);
        asset(dir, "assets/ui/menu.png", 20_000);
        Files.writeString(dir.resolve("main.vjava"), """
                define n = Character("N")
                image menu_bg = "assets/ui/menu.png"

                label start:
                    scene menu_bg
                    jump chapter_1
                """, StandardCharsets.UTF_8);
        for (int i = 1; i <= CHAPTERS; i++) {
            asset(dir, "assets/bg/bg_" + i + ".png", ASSET_BYTES);
            asset(dir, "assets/audio/music_" + i + ".wav", ASSET_BYTES);
            Files.writeString(dir.resolve("chapters/chapter_" + i + ".vjava"), """
                    image bg_%1$d = "assets/bg/bg_%1$d.png"

                    label chapter_%1$d:
                        scene bg_%1$d
                        play music "assets/audio/music_%1$d.wav"
                        n "Kapitel %1$d"
                        jump chapter_%2$d
                    """.formatted(i, i == CHAPTERS ? i : i + 1), StandardCharsets.UTF_8);
        }
        return dir;
    }

    private static void asset(Path dir, String name, int size) throws IOException {
        byte[] data = new byte[size];
        new Random(name.hashCode()).nextBytes(data);
        Files.createDirectories(dir.resolve(name).getParent());
        Files.write(dir.resolve(name), data);
    }

    private static List<List<String>> episodes() {
        List<List<String>> out = new ArrayList<>();
        for (int i = 2; i <= CHAPTERS; i++) {
            out.add(List.of("chapters/chapter_" + i + ".vjava"));
        }
        return out;
    }

    private static HttpServer cdn(Path root, List<String> requests) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String name = exchange.getRequestURI().getPath().substring(1);
            requests.add(name);
            byte[] body = Files.readAllBytes(root.resolve(name));
            exchange.sendResponseHeaders(200, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        return server;
    }

    @Test
    void gameStartsIntoMainMenuAndChapterOneWithAtMostFifteenPercentOfAssets(@TempDir Path dir) throws Exception {
        Path source = project(dir.resolve("source"));
        Path cdnRoot = dir.resolve("cdn");
        Path install = dir.resolve("install");
        List<String> requests = new ArrayList<>();
        HttpServer server = cdn(cdnRoot, requests);
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
            VpakStreamPackager.build(source, cdnRoot, base, episodes());
            VpakStreamManifest manifest = VpakStreamInstaller.readManifest(
                    cdnRoot.resolve("game.vpak.stream.json"));
            assertEquals(CHAPTERS, manifest.groups().size());
            assertEquals("bootstrap", manifest.groups().get(0).id());
            assertEquals("episodic_1", manifest.groups().get(1).id());
            assertEquals(base + "episodic_1.vpak", manifest.groups().get(1).url());

            try (VpakStreamInstaller installer = new VpakStreamInstaller(manifest, install)) {
                installer.installBootstrap();
                assertEquals(List.of("bootstrap.vpak"), requests);
                long total = assetBytes(source);
                long downloaded = assetBytes(install);
                System.out.println("#2851 Bootstrap-Assets " + downloaded + " / " + total + " = "
                        + (100.0 * downloaded / total) + " %");
                assertTrue(downloaded <= 0.15 * total, downloaded + " von " + total);
                assertEquals((double) downloaded / total, manifest.bootstrapAssetShare(), 1e-9);
                assertFalse(Files.exists(install.resolve("assets/bg/bg_2.png")));

                playIntoChapterOne(install);

                assertTrue(installer.ensureLabel("chapter_2"));
                assertTrue(Files.exists(install.resolve("assets/bg/bg_2.png")));
                assertTrue(Files.exists(install.resolve("assets/audio/music_2.wav")));
                assertFalse(Files.exists(install.resolve("assets/bg/bg_3.png")));
                assertFalse(installer.ensureLabel("chapter_2"));
            }
        } finally {
            server.stop(0);
        }
    }

    private static void playIntoChapterOne(Path install) throws Exception {
        EngineConfig cfg = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(install)
                .headless(true).build();
        try (EngineApplication app = new EngineApplication(cfg, null, new GameRuntimeCoordinator(true))) {
            app.initialize();
            GameRuntimeCoordinator game = (GameRuntimeCoordinator) app.getGameHost();
            assertTrue(game.getScreenManager().getScreen(MainMenuScreen.SCREEN_NAME).isVisible());

            game.dispatchScreenAction("Start()");
            ScriptRuntime runtime = game.getSession().getRuntime();
            for (int i = 0; i < 20 && runtime.getStatus() != ScriptRuntime.Status.WAITING_DIALOGUE; i++) {
                game.update(1.0, null);
            }
            assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
            assertEquals("chapter_1", runtime.getCurrentLabel());
            // Alles, was bis hier referenziert wird, liegt lokal.
            assertTrue(Files.exists(install.resolve("assets/ui/menu.png")));
            assertTrue(Files.exists(install.resolve("assets/bg/bg_1.png")));
            assertTrue(Files.exists(install.resolve("assets/audio/music_1.wav")));
            // Unabhängiges Orakel: der Linter vermisst nur Assets späterer Kapitel.
            VJavaLinter.lint(install).issues().stream().filter(i -> "MISSING_ASSET".equals(i.code()))
                    .forEach(i -> assertTrue(i.sourceFile().matches(".*chapter_[2-8]\\.vjava"), i.toString()));
        }
    }

    private static long assetBytes(Path project) throws IOException {
        try (var walk = Files.walk(project.resolve("assets"))) {
            return walk.filter(Files::isRegularFile).mapToLong(p -> p.toFile().length()).sum();
        }
    }

    @Test
    void rejectsTamperedChunkForeignHostAndBrokenManifest(@TempDir Path dir) throws Exception {
        Path source = project(dir.resolve("source"));
        Path cdnRoot = dir.resolve("cdn");
        HttpServer server = cdn(cdnRoot, new ArrayList<>());
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
            VpakStreamManifest manifest = VpakStreamPackager.build(source, cdnRoot, base, episodes());
            byte[] chunk = Files.readAllBytes(cdnRoot.resolve("bootstrap.vpak"));
            chunk[chunk.length / 2] ^= 1;
            Files.write(cdnRoot.resolve("bootstrap.vpak"), chunk);
            try (VpakStreamInstaller installer = new VpakStreamInstaller(manifest, dir.resolve("bad"))) {
                assertThrows(IOException.class, installer::installBootstrap);
                assertFalse(Files.exists(dir.resolve("bad/main.vjava")));
            }
            VpakStreamManifest foreign = VpakStreamPackager.build(source, dir.resolve("other"),
                    "http://cdn.example.invalid/", episodes());
            try (VpakStreamInstaller installer = new VpakStreamInstaller(foreign, dir.resolve("x"))) {
                assertThrows(IOException.class, installer::installBootstrap);
            }
            assertThrows(IllegalArgumentException.class, () -> VpakStreamManifest.parse("{\"schema\":1}"));
            assertThrows(IllegalArgumentException.class,
                    () -> VpakStreamManifest.parse(manifest.toJson().replace("\"bootstrap\"", "\"../x\"")));
        } finally {
            server.stop(0);
        }
    }
}
