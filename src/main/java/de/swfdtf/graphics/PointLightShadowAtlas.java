package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Omnidirektionale Point-Light-Shadow-Cubemap-Atlas-Verwaltung ({@code #1645}).
 *
 * <p>Jedes schattenwerfende Punktlicht belegt 6 quadratische Kacheln (die Würfelflächen {@code +X, −X, +Y, −Y,
 * +Z, −Z}) in einem festen {@value #ATLAS_SIZE}×{@value #ATLAS_SIZE}-Atlas. Die Kachelgröße hängt von der
 * Entfernung zur Kamera ab: {@code 512} px nah, {@code 256} px mittel, {@code 128} px fern
 * ({@link Settings}). Passt die Wunschbelegung nicht in den Atlas, werden zuerst die am weitesten entfernten Lichter
 * eine Stufe herabgestuft (512 → 256 → 128); erst wenn selbst alle Lichter mit 128 px nicht passen, verlieren die
 * entferntesten Lichter ihren Schatten ({@link Result#unshadowed()}).</p>
 *
 * <p>Die Platzierung arbeitet auf einem Raster aus 128-px-Zellen ({@value #GRID}×{@value #GRID}). Alle Kantenlängen
 * sind Zweierpotenzen; werden die Kacheln absteigend nach Größe an ausgerichteten Positionen abgelegt, gelingt die
 * Packung immer, sobald die Gesamtfläche in den Atlas passt – es gibt keinen Überlauf und keine Fragmentierung.
 * Mit {@code 16} Lichtern sind selbst im ungünstigsten Fall (alle nah) nach Herabstufung höchstens
 * {@code 16·6·128² = 1,5 Mpx} von {@code 16,8 Mpx} belegt.</p>
 */
public final class PointLightShadowAtlas {

    /** Kantenlänge des Atlas in Pixeln. */
    public static final int ATLAS_SIZE = 4096;

    /** Kleinste Kachelkante in Pixeln (Rasterzelle). */
    public static final int MIN_TILE = 128;

    /** Zellen je Atlaskante. */
    public static final int GRID = ATLAS_SIZE / MIN_TILE;

    /** Würfelflächen je Licht. */
    public static final int FACES = 6;

    /**
     * Schattenwerfendes Punktlicht.
     *
     * @param id       eindeutige Kennung
     * @param position Weltposition
     */
    public record Light(int id, Vec3 position) {
    }

    /**
     * Entfernungsstufen.
     *
     * @param nearDistance Entfernung bis zu der 512 px gelten
     * @param midDistance  Entfernung bis zu der 256 px gelten (darüber 128 px)
     */
    public record Settings(double nearDistance, double midDistance) {

        /**
         * Prüft die Parameter.
         *
         * @throws IllegalArgumentException bei {@code nearDistance < 0} oder {@code midDistance < nearDistance}
         */
        public Settings {
            if (nearDistance < 0.0 || midDistance < nearDistance) {
                throw new IllegalArgumentException("Ungültige Entfernungsstufen");
            }
        }
    }

    /**
     * Kachel im Atlas.
     *
     * @param x    linke Kante in Pixeln
     * @param y    obere Kante in Pixeln
     * @param size Kantenlänge in Pixeln
     */
    public record Tile(int x, int y, int size) {

        /**
         * Liefert die normierten Atlas-Koordinaten der Kachel.
         *
         * @return {@code {u0, v0, u1, v1}}
         */
        public double[] uvRect() {
            double u0 = x / (double) ATLAS_SIZE;
            double v0 = y / (double) ATLAS_SIZE;
            return new double[]{u0, v0, (x + size) / (double) ATLAS_SIZE, (y + size) / (double) ATLAS_SIZE};
        }
    }

    /**
     * Belegung eines Lichts.
     *
     * @param lightId  Kennung des Lichts
     * @param tileSize Kachelkante der sechs Flächen
     * @param faces    sechs Kacheln in der Reihenfolge {@code +X, −X, +Y, −Y, +Z, −Z}
     */
    public record Entry(int lightId, int tileSize, List<Tile> faces) {

        /**
         * Kopiert die Kachelliste unveränderlich.
         */
        public Entry {
            faces = List.copyOf(faces);
        }
    }

    /**
     * Ergebnis einer Belegung.
     *
     * @param entries    Belegungen der schattenwerfenden Lichter
     * @param unshadowed Kennungen der Lichter ohne Schatten (nur bei mehr als rund 170 Lichtern)
     * @param usedPixels belegte Pixel im Atlas
     */
    public record Result(List<Entry> entries, List<Integer> unshadowed, long usedPixels) {

        /**
         * Kopiert die Listen unveränderlich.
         */
        public Result {
            entries = List.copyOf(entries);
            unshadowed = List.copyOf(unshadowed);
        }
    }

    private PointLightShadowAtlas() {
    }

    /**
     * Teilt den Atlas den Lichtern zu.
     *
     * @param lights   Lichter
     * @param camera   Kameraposition
     * @param settings Entfernungsstufen
     * @return Belegung ohne Überlauf
     */
    public static Result allocate(List<Light> lights, Vec3 camera, Settings settings) {
        Objects.requireNonNull(camera, "camera");
        Objects.requireNonNull(settings, "settings");
        List<Light> byDistance = new ArrayList<>(lights);
        byDistance.sort(Comparator.comparingDouble((Light l) -> l.position().sub(camera).length())
                .thenComparingInt(Light::id));
        int count = byDistance.size();
        int[] size = new int[count];
        for (int i = 0; i < count; i++) {
            double d = byDistance.get(i).position().sub(camera).length();
            size[i] = d < settings.nearDistance() ? 512 : d < settings.midDistance() ? 256 : MIN_TILE;
        }
        long capacity = (long) ATLAS_SIZE * ATLAS_SIZE;
        int kept = count;
        while (true) {
            long area = 0;
            for (int i = 0; i < kept; i++) {
                area += (long) FACES * size[i] * size[i];
            }
            if (area <= capacity) {
                break;
            }
            int victim = -1;
            for (int i = kept - 1; i >= 0; i--) {
                if (size[i] > MIN_TILE) {
                    victim = i;
                    break;
                }
            }
            if (victim >= 0) {
                size[victim] /= 2;
            } else {
                kept--;
            }
        }
        List<Integer> unshadowed = new ArrayList<>();
        for (int i = kept; i < count; i++) {
            unshadowed.add(byDistance.get(i).id());
        }
        Integer[] order = new Integer[kept];
        for (int i = 0; i < kept; i++) {
            order[i] = i;
        }
        Arrays.sort(order, Comparator.comparingInt((Integer i) -> -size[i]).thenComparingInt(i -> i));
        boolean[] occupied = new boolean[GRID * GRID];
        Tile[][] placed = new Tile[kept][];
        long used = 0;
        for (int idx : order) {
            Tile[] faces = new Tile[FACES];
            for (int f = 0; f < FACES; f++) {
                faces[f] = place(occupied, size[idx]);
                used += (long) size[idx] * size[idx];
            }
            placed[idx] = faces;
        }
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < kept; i++) {
            entries.add(new Entry(byDistance.get(i).id(), size[i], List.of(placed[i])));
        }
        return new Result(entries, unshadowed, used);
    }

    private static Tile place(boolean[] occupied, int size) {
        int n = size / MIN_TILE;
        for (int cy = 0; cy + n <= GRID; cy += n) {
            for (int cx = 0; cx + n <= GRID; cx += n) {
                if (free(occupied, cx, cy, n)) {
                    for (int y = cy; y < cy + n; y++) {
                        for (int x = cx; x < cx + n; x++) {
                            occupied[y * GRID + x] = true;
                        }
                    }
                    return new Tile(cx * MIN_TILE, cy * MIN_TILE, size);
                }
            }
        }
        throw new IllegalStateException("Atlas-Packung unmöglich (Invariante verletzt)");
    }

    private static boolean free(boolean[] occupied, int cx, int cy, int n) {
        for (int y = cy; y < cy + n; y++) {
            for (int x = cx; x < cx + n; x++) {
                if (occupied[y * GRID + x]) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Bildet eine Richtung vom Licht auf Atlas-Texelkoordinaten ab (Fläche per größter Achse, Texelmitten-Klemmung,
     * damit der Zugriff die Kachel nie verlässt).
     *
     * @param entry Belegung des Lichts
     * @param dx    Richtung X (Weltraum, relativ zum Licht)
     * @param dy    Richtung Y
     * @param dz    Richtung Z
     * @return {@code {x, y}} in Atlas-Pixeln, innerhalb der Kachel der getroffenen Fläche
     */
    public static double[] atlasTexel(Entry entry, double dx, double dy, double dz) {
        double ax = Math.abs(dx);
        double ay = Math.abs(dy);
        double az = Math.abs(dz);
        int face;
        double sc;
        double tc;
        double ma;
        if (ax >= ay && ax >= az) {
            face = dx > 0 ? 0 : 1;
            sc = dx > 0 ? -dz : dz;
            tc = -dy;
            ma = ax;
        } else if (ay >= az) {
            face = dy > 0 ? 2 : 3;
            sc = dx;
            tc = dy > 0 ? dz : -dz;
            ma = ay;
        } else {
            face = dz > 0 ? 4 : 5;
            sc = dz > 0 ? dx : -dx;
            tc = -dy;
            ma = az;
        }
        Tile tile = entry.faces().get(face);
        double u = Math.clamp((sc / ma * 0.5 + 0.5) * tile.size(), 0.5, tile.size() - 0.5);
        double v = Math.clamp((tc / ma * 0.5 + 0.5) * tile.size(), 0.5, tile.size() - 0.5);
        return new double[]{tile.x() + u, tile.y() + v};
    }
}
