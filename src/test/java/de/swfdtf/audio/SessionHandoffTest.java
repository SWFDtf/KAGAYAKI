package de.swfdtf.audio;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.SessionHandoff;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.ScriptSessionHandoff;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Übergabe einer laufenden Szene samt Audio-Position zwischen zwei Sitzungen über TCP auf Loopback
 * ({@code #5603}). Ersetzt kein Tablet.
 */
class SessionHandoffTest {

    private static final byte[] KEY = "kopplung-0123456789".getBytes(StandardCharsets.UTF_8);
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @Test
    void runningSceneMovesWithDialogueAndAudioPosition(@TempDir Path dir) throws Exception {
        Path desktopDir = project(dir.resolve("desktop"));
        Path tabletDir = project(dir.resolve("tablet"));
        ScriptSession desktop = session(desktopDir);
        AudioEngine desktopAudio = audio(desktopDir);
        desktop.start();
        desktop.advance();
        desktopAudio.play(AudioEngine.CHANNEL_MUSIC, "theme.wav", true, 0.0, 0.8);
        desktopAudio.update(2.5);
        ScriptSession tablet = session(tabletDir);
        AudioEngine tabletAudio = audio(tabletDir);

        try (SessionHandoff.Receiver receiver = new SessionHandoff.Receiver(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), KEY)) {
            CompletableFuture<Void> accepted = CompletableFuture.runAsync(() -> {
                try {
                    receiver.accept(TIMEOUT, sections -> {
                        ScriptSessionHandoff.apply(tablet, sections.get("script"));
                        AudioHandoff.apply(tabletAudio, sections.get("audio"));
                    });
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });
            long start = System.nanoTime();
            Duration sent = SessionHandoff.send(
                    new InetSocketAddress(InetAddress.getLoopbackAddress(), receiver.port()), KEY,
                    Map.of("script", ScriptSessionHandoff.capture(desktop),
                            "audio", AudioHandoff.capture(desktopAudio)), TIMEOUT);
            Duration total = Duration.ofNanos(System.nanoTime() - start);
            accepted.join();
            System.out.println("Übergabe (Loopback): " + sent.toMillis() + " ms, mit Erfassung "
                    + total.toMillis() + " ms");
            assertTrue(total.compareTo(Duration.ofSeconds(3)) < 0, total.toString());
        }

        assertEquals("Zweite Zeile.", desktop.getRuntime().getActiveDialogue().interpolatedText());
        assertEquals("Zweite Zeile.", tablet.getRuntime().getActiveDialogue().interpolatedText());
        AudioChannel.ChannelSnapshot music = tabletAudio.snapshotAllChannels().get(AudioEngine.CHANNEL_MUSIC);
        assertEquals("theme.wav", music.assetPath());
        assertTrue(music.playing());
        assertEquals(desktopAudio.snapshotAllChannels().get(AudioEngine.CHANNEL_MUSIC).playbackSeconds(),
                music.playbackSeconds(), 1e-9);
        assertEquals(2.5, music.playbackSeconds(), 0.05);
        tablet.advance();
        assertEquals("Dritte Zeile.", tablet.getRuntime().getActiveDialogue().interpolatedText());
    }

    @Test
    void wrongPairingKeyIsRejectedBeforeApplying() throws Exception {
        try (SessionHandoff.Receiver receiver = new SessionHandoff.Receiver(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), KEY)) {
            CompletableFuture<Void> accepted = CompletableFuture.runAsync(() -> assertThrows(SecurityException.class,
                    () -> receiver.accept(TIMEOUT, sections -> {
                        throw new AssertionError("darf nicht angewendet werden");
                    })));
            assertThrows(IOException.class, () -> SessionHandoff.send(
                    new InetSocketAddress(InetAddress.getLoopbackAddress(), receiver.port()),
                    "falscher-schluessel".getBytes(StandardCharsets.UTF_8), Map.of(), TIMEOUT));
            accepted.join();
        }
    }

    private static Path project(Path root) throws IOException {
        Files.createDirectories(root);
        Files.writeString(root.resolve("main.vjava"), """
                define e = Character("Eva")
                label start:
                    e "Erste Zeile."
                    e "Zweite Zeile."
                    e "Dritte Zeile."
                    return
                """);
        int rate = 8000;
        int bytes = rate * 10 * 2;
        ByteBuffer wav = ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + bytes)
                .put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1)
                .putShort((short) 1).putInt(rate).putInt(rate * 2).putShort((short) 2).putShort((short) 16)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(bytes);
        Files.write(root.resolve("theme.wav"), wav.array());
        return root;
    }

    private static ScriptSession session(Path root) throws IOException {
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build());
        return new ScriptSession(ProjectScanner.scan(root), api);
    }

    private static AudioEngine audio(Path root) {
        AudioEngine audio = new AudioEngine(root, true);
        audio.init();
        return audio;
    }
}
