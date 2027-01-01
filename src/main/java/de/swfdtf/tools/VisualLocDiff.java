package de.swfdtf.tools;

import de.swfdtf.graphics.TextureManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Vergleicht zwei Screenshots gleicher Größe und markiert abweichende Bereiche rot ({@code #2697}). */
public final class VisualLocDiff {

    private static final int CELL = 8;
    private static final int THRESHOLD = 24;

    /**
     * Abweichender Bereich in Pixeln.
     *
     * @param x linke Kante
     * @param y obere Kante
     * @param width Breite
     * @param height Höhe
     */
    public record Region(int x, int y, int width, int height) {
    }

    private VisualLocDiff() {
    }

    /**
     * Markiert Unterschiede zweier Screenshots.
     *
     * @param source Screenshot der Quellsprache
     * @param target Screenshot der Zielsprache
     * @param marked Ziel für das markierte PNG, nur bei Abweichungen geschrieben
     * @return abweichende Bereiche
     * @throws IOException bei Lese- oder Schreibfehlern
     * @throws IllegalArgumentException wenn die Größen abweichen
     */
    public static List<Region> diff(Path source, Path target, Path marked) throws IOException {
        int[] a = new int[2];
        int[] b = new int[2];
        byte[] left = TextureManager.decodeImageBytesRgba(Files.readAllBytes(source), a, source.toString());
        byte[] right = TextureManager.decodeImageBytesRgba(Files.readAllBytes(target), b, target.toString());
        if (a[0] != b[0] || a[1] != b[1]) {
            throw new IllegalArgumentException("Größen weichen ab: " + a[0] + "x" + a[1] + " und " + b[0] + "x" + b[1]);
        }
        int width = a[0];
        int height = a[1];
        int columns = (width + CELL - 1) / CELL;
        int rows = (height + CELL - 1) / CELL;
        boolean[] dirty = new boolean[columns * rows];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = (y * width + x) * 4;
                for (int c = 0; c < 4; c++) {
                    if (Math.abs((left[i + c] & 0xFF) - (right[i + c] & 0xFF)) > THRESHOLD) {
                        dirty[y / CELL * columns + x / CELL] = true;
                    }
                }
            }
        }
        List<Region> regions = new ArrayList<>();
        int[] stack = new int[dirty.length];
        for (int start = 0; start < dirty.length; start++) {
            if (!dirty[start]) {
                continue;
            }
            int minX = columns;
            int minY = rows;
            int maxX = 0;
            int maxY = 0;
            int size = 0;
            stack[size++] = start;
            dirty[start] = false;
            while (size > 0) {
                int cell = stack[--size];
                int cx = cell % columns;
                int cy = cell / columns;
                minX = Math.min(minX, cx);
                minY = Math.min(minY, cy);
                maxX = Math.max(maxX, cx);
                maxY = Math.max(maxY, cy);
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = cx + dx;
                        int ny = cy + dy;
                        if (nx >= 0 && ny >= 0 && nx < columns && ny < rows && dirty[ny * columns + nx]) {
                            dirty[ny * columns + nx] = false;
                            stack[size++] = ny * columns + nx;
                        }
                    }
                }
            }
            regions.add(new Region(minX * CELL, minY * CELL, Math.min(width, (maxX + 1) * CELL) - minX * CELL,
                    Math.min(height, (maxY + 1) * CELL) - minY * CELL));
        }
        if (!regions.isEmpty()) {
            byte[] image = right.clone();
            for (Region r : regions) {
                for (int x = r.x(); x < r.x() + r.width(); x++) {
                    red(image, width, x, r.y());
                    red(image, width, x, r.y() + r.height() - 1);
                }
                for (int y = r.y(); y < r.y() + r.height(); y++) {
                    red(image, width, r.x(), y);
                    red(image, width, r.x() + r.width() - 1, y);
                }
            }
            TextureManager.writePng(marked, width, height, image);
        }
        return regions;
    }

    private static void red(byte[] image, int width, int x, int y) {
        int i = (y * width + x) * 4;
        image[i] = (byte) 255;
        image[i + 1] = 0;
        image[i + 2] = 0;
        image[i + 3] = (byte) 255;
    }
}
