package de.swfdtf.graphics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Importer für Spine-Atlas-Dateien und Skeleton-JSON (#1563).
 *
 * <p>Liest die Regionen eines {@code .atlas}-Textes (Seiten und {@code bounds}) sowie die Knochenhierarchie einer
 * Skeleton-JSON. Die Welttransformation jedes Knochens wird aus Eltern- und Lokalwerten zusammengesetzt und als
 * starre {@link SkinnedMesh2D.Rigid2D} ausgegeben. Gewichtete Mesh-Attachments und die Übernahme in
 * {@link SkinnedMesh2D} sind noch nicht umgesetzt.</p>
 */
public final class SpineJsonImporter {

    /**
     * Eine Atlas-Region mit Position und Größe in der Seitentextur.
     *
     * @param name   Regionsname
     * @param page   Name der Seite, zu der die Region gehört
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite
     * @param height Höhe
     */
    public record Region(String name, String page, int x, int y, int width, int height) {
    }

    /**
     * Ergebnis der Atlas-Auswertung.
     *
     * @param regions Regionen in Dateireihenfolge
     */
    public record Atlas(List<Region> regions) {
    }

    /**
     * Welttransformation eines Knochens.
     *
     * @param name  Knochenname
     * @param world starre Welttransformation (Drehung um den Ursprung, dann Verschiebung)
     */
    public record Bone(String name, SkinnedMesh2D.Rigid2D world) {
    }

    /**
     * Ergebnis der Skeleton-Auswertung.
     *
     * @param bones Knochen in Dateireihenfolge mit Welttransformation
     */
    public record Skeleton(List<Bone> bones) {

        /**
         * Liefert die Bind-Pose als Feld, in Knochenreihenfolge.
         *
         * @return starre Transformationen aller Knochen
         */
        public SkinnedMesh2D.Rigid2D[] bindPose() {
            SkinnedMesh2D.Rigid2D[] pose = new SkinnedMesh2D.Rigid2D[bones.size()];
            for (int i = 0; i < pose.length; i++) {
                pose[i] = bones.get(i).world();
            }
            return pose;
        }
    }

    private SpineJsonImporter() {
    }

    /**
     * Wertet den Text einer {@code .atlas}-Datei aus.
     *
     * <p>Eine Zeile ohne Doppelpunkt ist ein Seitenname, wenn die nächste nichtleere Zeile mit {@code size:}
     * beginnt, sonst ein Regionsname. Eine Region liefert {@code xy: x, y} und {@code size: w, h} oder alternativ
     * {@code bounds: x,y,w,h}. Alle anderen {@code key: value}-Zeilen werden übergangen.</p>
     *
     * @param text Dateiinhalt
     * @return ausgewertete Regionen
     * @throws IllegalArgumentException bei Region ohne Position, Größe oder mit ungültigen Zahlen
     */
    public static Atlas parseAtlas(String text) {
        List<String> lines = new ArrayList<>();
        for (String raw : text.split("\\R")) {
            if (!raw.isBlank()) {
                lines.add(raw.strip());
            }
        }
        List<Region> regions = new ArrayList<>();
        String page = "";
        String regionName = null;
        int[] xy = null;
        int[] size = null;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int colon = line.indexOf(':');
            if (colon < 0) {
                boolean pageFollows = i + 1 < lines.size() && lines.get(i + 1).startsWith("size:");
                if (pageFollows) {
                    page = line;
                } else {
                    regionName = line;
                    xy = null;
                    size = null;
                }
                continue;
            }
            String key = line.substring(0, colon).strip();
            String value = line.substring(colon + 1).strip();
            if (regionName == null) {
                continue;
            }
            if ("bounds".equals(key)) {
                int[] b = parseInts(value, 4, "bounds");
                regions.add(new Region(regionName, page, b[0], b[1], b[2], b[3]));
                regionName = null;
            } else if ("xy".equals(key)) {
                xy = parseInts(value, 2, "xy");
            } else if ("size".equals(key)) {
                size = parseInts(value, 2, "size");
                if (xy != null) {
                    regions.add(new Region(regionName, page, xy[0], xy[1], size[0], size[1]));
                    regionName = null;
                }
            }
        }
        return new Atlas(List.copyOf(regions));
    }

    /**
     * Wertet eine Skeleton-JSON aus und berechnet die Welttransformation jedes Knochens.
     *
     * <p>Jeder Knochen hat {@code name}, optional {@code parent}, {@code x}, {@code y} und {@code rotation} in Grad.
     * Ein Kind liegt damit bei Welt-Position {@code parent.world + R(parent.angle) * (x, y)}; Drehungen addieren
     * sich. Eltern müssen vor ihren Kindern stehen.</p>
     *
     * @param json Skeleton-JSON als Text
     * @return berechnete Knochen
     * @throws IllegalArgumentException bei fehlenden Pflichtfeldern oder unbekannten Eltern
     */
    public static Skeleton parseSkeleton(String json) {
        JsonElement root = JsonParser.parseString(json);
        if (!root.isJsonObject() || !root.getAsJsonObject().has("bones")) {
            throw new IllegalArgumentException("Skeleton-JSON ohne 'bones'");
        }
        JsonArray bonesJson = root.getAsJsonObject().getAsJsonArray("bones");
        Map<String, SkinnedMesh2D.Rigid2D> worldByName = new HashMap<>();
        Map<String, SkinnedMesh2D.Rigid2D> ordered = new LinkedHashMap<>();
        for (JsonElement element : bonesJson) {
            JsonObject bone = element.getAsJsonObject();
            String name = requireString(bone, "name");
            double x = optionalDouble(bone, "x");
            double y = optionalDouble(bone, "y");
            double angle = Math.toRadians(optionalDouble(bone, "rotation"));
            SkinnedMesh2D.Rigid2D world;
            if (bone.has("parent")) {
                String parentName = requireString(bone, "parent");
                SkinnedMesh2D.Rigid2D parent = worldByName.get(parentName);
                if (parent == null) {
                    throw new IllegalArgumentException(
                            "Unbekannter oder später stehender Elternknochen: " + parentName);
                }
                double cos = Math.cos(parent.angle());
                double sin = Math.sin(parent.angle());
                world = new SkinnedMesh2D.Rigid2D(
                        parent.angle() + angle,
                        parent.tx() + cos * x - sin * y,
                        parent.ty() + sin * x + cos * y);
            } else {
                world = new SkinnedMesh2D.Rigid2D(angle, x, y);
            }
            worldByName.put(name, world);
            ordered.put(name, world);
        }
        List<Bone> out = new ArrayList<>(ordered.size());
        for (Map.Entry<String, SkinnedMesh2D.Rigid2D> e : ordered.entrySet()) {
            out.add(new Bone(e.getKey(), e.getValue()));
        }
        return new Skeleton(List.copyOf(out));
    }

    private static int[] parseInts(String value, int count, String key) {
        String[] parts = value.split(",");
        if (parts.length != count) {
            throw new IllegalArgumentException(key + " erwartet " + count + " Werte: " + value);
        }
        int[] out = new int[count];
        for (int i = 0; i < count; i++) {
            try {
                out[i] = Integer.parseInt(parts[i].strip());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(key + " enthält keine Ganzzahl: " + value, e);
            }
        }
        return out;
    }

    private static String requireString(JsonObject object, String key) {
        if (!object.has(key)) {
            throw new IllegalArgumentException("Knochen ohne '" + key + "'");
        }
        return object.get(key).getAsString();
    }

    private static double optionalDouble(JsonObject object, String key) {
        return object.has(key) ? object.get(key).getAsDouble() : 0.0;
    }
}
