package de.swfdtf.tools;

import de.swfdtf.graphics.TextureManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stapelverarbeitung von Bildern (Alpha-Trim, Verkleinern, Wandlung nach PNG) mit Sicherung in {@code .trash/}
 * ({@code #1282}).
 */
public final class AssetBatchProcessor {

    /** Operation. */
    public enum Operation {
        /** Transparente Ränder abschneiden. */
        ALPHA_TRIM,
        /** Auf halbe Kantenlänge verkleinern. */
        HALVE,
        /** Nur als PNG neu schreiben. */
        TO_PNG
    }

    /**
     * Ergebnis je Datei.
     *
     * @param path        Zielpfad relativ zum Projekt
     * @param bytesBefore Größe vorher
     * @param bytesAfter  Größe nachher
     * @param offsetX     abgeschnittener linker Rand
     * @param offsetY     abgeschnittener oberer Rand
     */
    public record Change(String path, long bytesBefore, long bytesAfter, int offsetX, int offsetY) {
    }

    private final Path root;
    private final Path trash;
    private final Map<Path, Path> backups = new LinkedHashMap<>();
    private final List<Path> created = new ArrayList<>();

    /**
     * Erzeugt einen Lauf.
     *
     * @param projectRoot Projektverzeichnis
     * @throws IOException wenn {@code .trash/} nicht anlegbar ist
     */
    public AssetBatchProcessor(Path projectRoot) throws IOException {
        root = projectRoot;
        trash = Files.createTempDirectory(Files.createDirectories(projectRoot.resolve(".trash")), "batch-");
    }

    /**
     * Verarbeitet die Auswahl.
     *
     * @param paths     Pfade relativ zum Projekt
     * @param operation Operation
     * @param offsets   Positions-Offsets je Pfad, die um den Trim-Rand nachgeführt werden, oder {@code null}
     * @return Änderungen mit Vorher/Nachher-Größen
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public List<Change> apply(List<String> paths, Operation operation, Map<String, int[]> offsets)
            throws IOException {
        List<Change> changes = new ArrayList<>();
        for (String path : paths) {
            Path source = root.resolve(path);
            int[] size = new int[2];
            byte[] rgba = TextureManager.decodeImageBytesRgba(Files.readAllBytes(source), size, path);
            PngImageCodec.Image image = new PngImageCodec.Image(size[0], size[1], rgba);
            int[] origin = {0, 0};
            if (operation == Operation.ALPHA_TRIM) {
                image = trim(image, origin);
            } else if (operation == Operation.HALVE) {
                image = halve(image);
            }
            long before = Files.size(source);
            int dot = path.lastIndexOf('.');
            String targetName = (dot > path.lastIndexOf('/') ? path.substring(0, dot) : path) + ".png";
            Path target = root.resolve(targetName);
            Path backup = trash.resolve(path);
            Files.createDirectories(backup.getParent());
            Files.copy(source, backup);
            backups.put(source, backup);
            Files.write(target, PngImageCodec.encode(image));
            if (!target.equals(source)) {
                Files.delete(source);
                created.add(target);
            }
            if (offsets != null && operation == Operation.ALPHA_TRIM) {
                int[] old = offsets.getOrDefault(path, new int[2]);
                offsets.put(path, new int[] {old[0] + origin[0], old[1] + origin[1]});
            }
            changes.add(new Change(targetName, before, Files.size(target), origin[0], origin[1]));
        }
        return changes;
    }

    /**
     * Stellt alle Originale aus {@code .trash/} wieder her.
     *
     * @throws IOException bei Schreibfehlern
     */
    public void undo() throws IOException {
        for (Path target : created) {
            Files.deleteIfExists(target);
        }
        for (Map.Entry<Path, Path> entry : backups.entrySet()) {
            Files.copy(entry.getValue(), entry.getKey(), StandardCopyOption.REPLACE_EXISTING);
        }
        created.clear();
        backups.clear();
    }

    private static PngImageCodec.Image trim(PngImageCodec.Image image, int[] origin) {
        byte[] source = image.rgba();
        int left = image.width();
        int top = image.height();
        int right = -1;
        int bottom = -1;
        for (int y = 0; y < image.height(); y++) {
            for (int x = 0; x < image.width(); x++) {
                if (source[(y * image.width() + x) * 4 + 3] != 0) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < 0) {
            return image;
        }
        origin[0] = left;
        origin[1] = top;
        int width = right - left + 1;
        byte[] out = new byte[width * (bottom - top + 1) * 4];
        for (int y = top; y <= bottom; y++) {
            System.arraycopy(source, (y * image.width() + left) * 4, out, (y - top) * width * 4, width * 4);
        }
        return new PngImageCodec.Image(width, bottom - top + 1, out);
    }

    private static PngImageCodec.Image halve(PngImageCodec.Image image) {
        int w = Math.max(1, image.width() / 2);
        int h = Math.max(1, image.height() / 2);
        byte[] source = image.rgba();
        byte[] out = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int[] color = new int[3];
                int alpha = 0;
                for (int k = 0; k < 4; k++) {
                    int sx = Math.min(image.width() - 1, x * 2 + k % 2);
                    int sy = Math.min(image.height() - 1, y * 2 + k / 2);
                    int at = (sy * image.width() + sx) * 4;
                    int a = source[at + 3] & 0xFF;
                    alpha += a;
                    for (int c = 0; c < 3; c++) {
                        color[c] += (source[at + c] & 0xFF) * a;
                    }
                }
                for (int c = 0; c < 3; c++) {
                    out[(y * w + x) * 4 + c] = (byte) (alpha == 0 ? 0 : color[c] / alpha);
                }
                out[(y * w + x) * 4 + 3] = (byte) (alpha / 4);
            }
        }
        return new PngImageCodec.Image(w, h, out);
    }
}
