package de.swfdtf.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.util.List;
import java.util.Objects;

/**
 * Haptik-Sequenz aus einer {@code .vhap}-Datei im JSON-Format ({@code #2473}): Stützpunkte für beide Motoren, zwischen
 * denen linear interpoliert wird.
 */
public final class HapticClip {

    /**
     * Stützpunkt.
     *
     * @param ms   Zeit seit Beginn
     * @param low  großer Motor in {@code [0, 1]}
     * @param high kleiner Motor in {@code [0, 1]}
     */
    public record Key(int ms, float low, float high) {
    }

    private record Document(List<Key> keys) {
    }

    private final List<Key> keys;

    private HapticClip(List<Key> keys) {
        this.keys = keys;
    }

    /**
     * Liest eine Sequenz.
     *
     * @param json Inhalt der Datei, etwa {@code {"keys":[{"ms":0,"low":1,"high":0}]}}
     * @return Sequenz
     * @throws IllegalArgumentException bei leeren, ungeordneten oder ungültigen Stützpunkten
     */
    public static HapticClip parse(String json) {
        Document document;
        try {
            document = new Gson().fromJson(Objects.requireNonNull(json, "json"), Document.class);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("Keine gültige .vhap-Datei", e);
        }
        if (document == null || document.keys() == null || document.keys().isEmpty()) {
            throw new IllegalArgumentException("Keine Stützpunkte");
        }
        int previous = -1;
        for (Key key : document.keys()) {
            if (key == null || key.ms() <= previous || !(key.low() >= 0 && key.low() <= 1)
                    || !(key.high() >= 0 && key.high() <= 1)) {
                throw new IllegalArgumentException("Ungültiger Stützpunkt: " + key);
            }
            previous = key.ms();
        }
        return new HapticClip(List.copyOf(document.keys()));
    }

    /**
     * Liefert die Dauer.
     *
     * @return Zeit des letzten Stützpunkts in Millisekunden
     */
    public int durationMillis() {
        return keys.get(keys.size() - 1).ms();
    }

    /**
     * Liefert die Motorstärken zu einem Zeitpunkt.
     *
     * @param ms Zeit seit Beginn
     * @return {@code [low, high]}, nach dem Ende und davor {@code 0}
     */
    public float[] sample(double ms) {
        if (!(ms >= keys.get(0).ms() && ms <= durationMillis())) {
            return new float[2];
        }
        int i = 0;
        while (i + 1 < keys.size() && keys.get(i + 1).ms() <= ms) {
            i++;
        }
        Key a = keys.get(i);
        if (i + 1 == keys.size()) {
            return new float[] {a.low(), a.high()};
        }
        Key b = keys.get(i + 1);
        float t = (float) ((ms - a.ms()) / (b.ms() - a.ms()));
        return new float[] {a.low() + (b.low() - a.low()) * t, a.high() + (b.high() - a.high()) * t};
    }
}
