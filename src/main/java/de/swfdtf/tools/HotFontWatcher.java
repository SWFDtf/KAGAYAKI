package de.swfdtf.tools;

import de.swfdtf.graphics.FontManager;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Lädt im laufenden Studio geänderte Projektschriften neu ({@code #2795}). Geprüft werden die Änderungszeiten unter
 * {@code fonts/} und {@code assets/fonts/}; ein {@code WatchService} meldet unter macOS erst nach Sekunden.
 * {@link #run()} gehört auf den Render-Thread, weil das Neuladen Texturen freigibt.
 */
public final class HotFontWatcher implements Runnable {

    private static final long INTERVAL_NANOS = 100_000_000L;

    private final Path projectRoot;
    private final FontManager fonts;
    private final Map<Path, Stamp> seen = new HashMap<>();
    private long lastScan;

    private record Stamp(FileTime time, long size) {
    }

    /**
     * Merkt sich den jetzigen Stand; nur spätere Änderungen werden geladen.
     *
     * @param projectRoot Projektwurzel
     * @param fonts       Schriftverwaltung der Engine
     */
    public HotFontWatcher(Path projectRoot, FontManager fonts) {
        this.projectRoot = Objects.requireNonNull(projectRoot, "projectRoot");
        this.fonts = Objects.requireNonNull(fonts, "fonts");
        scan(false);
    }

    @Override
    public void run() {
        long now = System.nanoTime();
        if (now - lastScan >= INTERVAL_NANOS) {
            lastScan = now;
            scan(true);
        }
    }

    private void scan(boolean reload) {
        for (String folder : List.of("fonts", "assets/fonts")) {
            Path directory = projectRoot.resolve(folder);
            if (!Files.isDirectory(directory)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(directory)) {
                files.filter(HotFontWatcher::isFont).forEach(file -> check(file, reload));
            } catch (IOException ex) {
                // Ordner ändert sich gerade: beim nächsten Durchlauf erneut.
            }
        }
    }

    private void check(Path file, boolean reload) {
        try {
            Stamp stamp = new Stamp(Files.getLastModifiedTime(file), Files.size(file));
            if (stamp.equals(seen.get(file))) {
                return;
            }
            if (reload) {
                byte[] bytes = Files.readAllBytes(file);
                if (!complete(bytes)) {
                    return;
                }
                String key = projectRoot.relativize(file).toString().replace('\\', '/');
                fonts.registerFont(key, bytes);
                if (key.startsWith("assets/")) {
                    fonts.registerFont(key.substring("assets/".length()), bytes);
                }
            }
            seen.put(file, stamp);
        } catch (IOException ex) {
            // Der Schrift-Editor schreibt noch.
        }
    }

    // Halb geschriebene Dateien erkennt man daran, dass eine Tabelle über das Dateiende hinausreicht.
    private static boolean complete(byte[] bytes) {
        if (bytes.length < 12) {
            return false;
        }
        ByteBuffer data = ByteBuffer.wrap(bytes);
        int tables = data.getShort(4) & 0xFFFF;
        if (tables == 0 || 12 + 16L * tables > bytes.length) {
            return false;
        }
        for (int i = 0; i < tables; i++) {
            int record = 12 + 16 * i;
            long end = (data.getInt(record + 8) & 0xFFFFFFFFL) + (data.getInt(record + 12) & 0xFFFFFFFFL);
            if (end > bytes.length) {
                return false;
            }
        }
        return true;
    }

    private static boolean isFont(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return (name.endsWith(".ttf") || name.endsWith(".otf")) && Files.isRegularFile(file);
    }
}
