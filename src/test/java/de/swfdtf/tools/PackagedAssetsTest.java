package de.swfdtf.tools;

import de.swfdtf.audio.AudioEngine;
import de.swfdtf.core.EngineLogger;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.state.LocalizationManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Schriften, Bilder und Ton werden aus dem Paket gefunden, auch wenn keine losen Dateien da sind. */
class PackagedAssetsTest {

    @TempDir
    Path dir;

    private static List<String> audioProblems(EngineLogger logger) {
        return logger.getRecentEntries(20).stream().map(EngineLogger.LogEntry::message)
                .filter(m -> m.startsWith("Missing audio") || m.startsWith("Failed to decode")).toList();
    }

    @Test
    void uebersetzterTonUndOggKommenAusDemPaket() throws IOException {
        Path project = dir.resolve("projekt");
        Files.createDirectories(project.resolve("assets/audio/music"));
        Files.copy(Path.of("src/e2eTest/resources/e2e/f04/shared_ogg/theme_440hz.ogg"),
                project.resolve("assets/audio/music/lied.ogg"));
        try (VpakResourceProvider provider = pack("tl/en/audio/gruss.wav")) {
            EngineLogger logger = new EngineLogger();
            try (AudioEngine audio = new AudioEngine(dir.resolve("export"), null,
                    new LocalizationManager("en"), logger, true)) {
                audio.setResourceProvider(provider);
                audio.play(AudioEngine.CHANNEL_MUSIC, "lied", false, 0.0, 1.0);
                audio.play(AudioEngine.CHANNEL_SOUND, "assets/audio/gruss.wav", false, 0.0, 1.0);
            }
            assertEquals(List.of(), audioProblems(logger));
        }
    }

    private VpakResourceProvider pack(String... files) throws IOException {
        Path project = dir.resolve("projekt");
        for (String file : files) {
            Files.createDirectories(project.resolve(file).getParent());
            Files.write(project.resolve(file), wav());
        }
        Path archive = dir.resolve("game.vpak");
        VpakArchiver.pack(project, archive, null);
        return VpakResourceProvider.open(archive, null);
    }

    /** Kürzestes gültiges WAV (ein Sample, 8 kHz mono). */
    private static byte[] wav() {
        ByteBuffer wav = ByteBuffer.allocate(46).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(38)
                .put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1)
                .putShort((short) 1).putInt(8000).putInt(16000).putShort((short) 2).putShort((short) 16)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(2);
        return wav.array();
    }

    @Test
    void bilderInUnterordnernWerdenImPaketGefunden() throws IOException {
        Path out = dir.resolve("export");
        try (VpakResourceProvider provider = pack("assets/images/bg/hof.png", "assets/images/char/eva.png",
                "assets/images/sprites/ball.png")) {
            TextureManager textures = new TextureManager(new EngineLogger(), out);
            textures.setResourceProvider(provider);
            SceneController scene = new SceneController(new SceneGraph(), textures, new EngineLogger(), out, false);
            assertEquals("assets/images/bg/hof.png", scene.imagePath("hof"));
            assertEquals("assets/images/char/eva.png", scene.imagePath("eva"));
            assertEquals("assets/images/sprites/ball.png", scene.imagePath("ball"));
        }
    }

    @Test
    void schriftKommtAusDemPaket() throws IOException {
        Path font = FontManager.discoverSystemFontPath(false).orElse(null);
        assumeTrue(font != null, "keine Systemschrift");
        Path project = dir.resolve("projekt/assets/fonts");
        Files.createDirectories(project);
        Files.copy(font, project.resolve("Titel.ttf"));
        Path out = dir.resolve("export");
        try (VpakResourceProvider provider = pack("assets/leer.txt");
             FontManager fonts = new FontManager(out.resolve("assets/fonts"), false).setResourceProvider(provider)) {
            // Ohne Systemschrift-Ersatz bliebe nur die eingebaute Schrift.
            assertEquals(false, fonts.getAtlas("Titel.ttf", 24, false).isBuiltinFallback());
        }
    }

    @Test
    void tonWirdWieImProjektordnerGefunden() throws IOException {
        try (VpakResourceProvider provider = pack("assets/audio/music/thema.wav", "assets/audio/sfx/klick.wav")) {
            EngineLogger logger = new EngineLogger();
            try (AudioEngine audio = new AudioEngine(dir.resolve("export"), null, null, logger, true)) {
                audio.setResourceProvider(provider);
                for (String name : List.of("thema", "klick", "audio/music/thema.wav",
                        "assets/audio/sfx/klick.wav")) {
                    audio.play(AudioEngine.CHANNEL_SOUND, name, false, 0.0, 1.0);
                }
            }
            assertEquals(List.of(), audioProblems(logger));
        }
    }
}
