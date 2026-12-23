package de.swfdtf.tools;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Raster- und JSON-Atlanten zerlegen, Frames animieren und als {@code .vjava} exportieren ({@code #1280}). */
public final class AtlasSlicer {

    /**
     * Ausschnitt in Pixeln.
     *
     * @param x      links
     * @param y      oben
     * @param width  Breite
     * @param height Höhe
     */
    public record Frame(int x, int y, int width, int height) {
    }

    private AtlasSlicer() {
    }

    /**
     * Erkennt ein Raster an vollständig transparenten Trennspalten und -zeilen.
     *
     * @param image Atlas
     * @return Zellen mit Inhalt, zeilenweise
     */
    public static List<Frame> detectGrid(PngImageCodec.Image image) {
        List<int[]> columns = runs(image, true);
        List<int[]> rows = runs(image, false);
        List<Frame> frames = new ArrayList<>();
        for (int[] r : rows) {
            for (int[] c : columns) {
                frames.add(new Frame(c[0], r[0], c[1] - c[0], r[1] - r[0]));
            }
        }
        return frames;
    }

    private static List<int[]> runs(PngImageCodec.Image image, boolean vertical) {
        int length = vertical ? image.width() : image.height();
        int cross = vertical ? image.height() : image.width();
        List<int[]> runs = new ArrayList<>();
        byte[] rgba = image.rgba();
        int start = -1;
        for (int i = 0; i <= length; i++) {
            boolean filled = false;
            for (int j = 0; i < length && j < cross && !filled; j++) {
                int x = vertical ? i : j;
                int y = vertical ? j : i;
                filled = rgba[(y * image.width() + x) * 4 + 3] != 0;
            }
            if (filled && start < 0) {
                start = i;
            } else if (!filled && start >= 0) {
                runs.add(new int[] {start, i});
                start = -1;
            }
        }
        return runs;
    }

    /**
     * Liest einen JSON-Atlas ({@code frames} als Objekt oder Liste mit {@code frame: {x,y,w,h}}).
     *
     * @param json Atlasbeschreibung
     * @return Frames in Dateireihenfolge
     */
    public static List<Frame> parseJson(String json) {
        JsonElement frames = JsonParser.parseString(json).getAsJsonObject().get("frames");
        Iterable<JsonElement> entries = frames.isJsonArray() ? frames.getAsJsonArray()
                : frames.getAsJsonObject().entrySet().stream().map(Map.Entry::getValue).toList();
        List<Frame> out = new ArrayList<>();
        for (JsonElement entry : entries) {
            JsonObject r = entry.getAsJsonObject().getAsJsonObject("frame");
            out.add(new Frame(r.get("x").getAsInt(), r.get("y").getAsInt(), r.get("w").getAsInt(),
                    r.get("h").getAsInt()));
        }
        return out;
    }

    /**
     * Frame der laufenden Vorschau.
     *
     * @param frames  ausgewählter Bereich
     * @param fps     Bildrate
     * @param seconds Laufzeit
     * @return aktueller Frame
     */
    public static Frame frameAt(List<Frame> frames, double fps, double seconds) {
        return frames.get((int) Math.floorMod((long) Math.floor(seconds * fps), (long) frames.size()));
    }

    /**
     * Exportiert die Auswahl als {@code transform}: ein Frame ergibt eine {@code crop}-Definition, mehrere eine
     * Endlosanimation.
     *
     * @param name   Transform-Name
     * @param frames Auswahl (nicht leer)
     * @param fps    Bildrate
     * @param pivotX Pivot in Pixeln relativ zum Frame
     * @param pivotY Pivot in Pixeln relativ zum Frame
     * @return {@code .vjava}-Quelltext
     */
    public static String exportVjava(String name, List<Frame> frames, double fps, int pivotX, int pivotY) {
        if (frames.isEmpty() || !(fps > 0)) {
            throw new IllegalArgumentException("Frames und fps > 0 erforderlich");
        }
        Frame first = frames.get(0);
        StringBuilder out = new StringBuilder("transform ").append(name).append(":\n");
        out.append(String.format(Locale.ROOT, "    anchor (%.4f, %.4f)%n",
                pivotX / (double) first.width(), pivotY / (double) first.height()));
        for (Frame f : frames) {
            out.append("    crop (").append(f.x()).append(", ").append(f.y()).append(", ").append(f.width())
                    .append(", ").append(f.height()).append(")\n");
            if (frames.size() > 1) {
                out.append(String.format(Locale.ROOT, "    pause %.4f%n", 1.0 / fps));
            }
        }
        if (frames.size() > 1) {
            out.append("    repeat\n");
        }
        return out.toString().replace(System.lineSeparator(), "\n");
    }
}
