package de.swfdtf.vjava.plugin.assets;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import de.swfdtf.vjava.plugin.run.KagayakiRunConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Plays an audio asset ({@code #5354}). WAV is played directly; Ogg Vorbis is first decoded by the engine
 * ({@code de.swfdtf.tools.AudioPreviewCli}), so that the IDE needs no decoder of its own.
 */
public final class AudioPreviewPlayer {

    private static final Logger LOG = Logger.getInstance(AudioPreviewPlayer.class);
    private static Clip current;

    private AudioPreviewPlayer() {
    }

    /**
     * Starts playback on a pooled thread; a running preview is stopped.
     *
     * @return the started clip, or the reason why it could not be played
     */
    public static @NotNull CompletableFuture<Clip> play(@NotNull Project project, @NotNull VirtualFile file) {
        CompletableFuture<Clip> started = new CompletableFuture<>();
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                byte[] bytes = file.contentsToByteArray();
                if ("ogg".equalsIgnoreCase(file.getExtension())) {
                    bytes = decode(project, bytes);
                }
                started.complete(start(bytes));
            } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                    | IllegalArgumentException e) {
                LOG.warn("Cannot play " + file.getPath(), e);
                started.completeExceptionally(e);
            }
        });
        return started;
    }

    /** @return the clip of the latest preview or {@code null} */
    public static synchronized @Nullable Clip current() {
        return current;
    }

    /** Stops the running preview. */
    public static synchronized void stop() {
        if (current != null) {
            current.close();
            current = null;
        }
    }

    private static synchronized Clip start(byte[] wav)
            throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        stop();
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav))) {
            Clip clip = AudioSystem.getClip();
            clip.open(in);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            current = clip;
            clip.start();
            return clip;
        }
    }

    private static byte[] decode(Project project, byte[] ogg) throws IOException {
        List<String> classpath = KagayakiRunConfiguration.engineClasspath(project,
                System.getProperty("vjava.engine.dir", project.getBasePath()));
        if (classpath.isEmpty()) {
            throw new IOException("Ogg preview needs an engine build: run 'gradlew installDist' in the engine");
        }
        Path in = Files.createTempFile("vjava-preview", ".ogg");
        Path out = Files.createTempFile("vjava-preview", ".wav");
        try {
            Files.write(in, ogg);
            Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                    "-cp", String.join(File.pathSeparator, classpath), "de.swfdtf.tools.AudioPreviewCli",
                    in.toString(), out.toString()).inheritIO().start();
            if (!process.waitFor(60, TimeUnit.SECONDS) || process.exitValue() != 0) {
                process.destroyForcibly();
                throw new IOException("Ogg decoding failed");
            }
            return Files.readAllBytes(out);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Ogg decoding interrupted", e);
        } finally {
            Files.deleteIfExists(in);
            Files.deleteIfExists(out);
        }
    }
}
