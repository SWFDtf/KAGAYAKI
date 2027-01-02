package de.swfdtf.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Objects;

/**
 * Speichert auf Knopfdruck ein Bildschirmfoto zusammen mit den letzten 300 Eingabe-Frames ({@code #2576}).
 */
public final class ClipRecorder {

    /** Zahl der behaltenen Frames. */
    public static final int FRAMES = 300;

    private final Deque<InputFrameSnapshot> frames = new ArrayDeque<>();

    /** Erzeugt den leeren Rekorder. */
    public ClipRecorder() {
    }

    /**
     * Merkt einen Frame.
     *
     * @param frame Eingabe-Frame
     */
    public void record(InputFrameSnapshot frame) {
        frames.addLast(Objects.requireNonNull(frame, "frame"));
        if (frames.size() > FRAMES) {
            frames.removeFirst();
        }
    }

    /**
     * Schreibt beide Dateien nach {@code clips/}; entsteht nur eine, wird keine behalten.
     *
     * @param projectDir Projektordner
     * @param name       Dateiname ohne Endung und ohne Pfadanteile
     * @param png        Bildschirmfoto
     * @return Pfad des Bildes; die Eingaben liegen daneben mit Endung {@code .vinput}
     * @throws IOException wenn nicht geschrieben werden kann
     */
    public Path save(Path projectDir, String name, byte[] png) throws IOException {
        if (!name.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Ungültiger Clip-Name: " + name);
        }
        Path clips = Files.createDirectories(projectDir.resolve("clips"));
        Path image = clips.resolve(name + ".png");
        Path input = clips.resolve(name + ".vinput");
        Path temporary = Files.createTempFile(clips, name, ".tmp");
        try {
            Files.write(temporary, InputStreamCompressor.compress(new ArrayList<>(frames)));
            Files.write(image, png);
            Files.move(temporary, input, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Files.deleteIfExists(image);
            throw e;
        } finally {
            Files.deleteIfExists(temporary);
        }
        return image;
    }
}
