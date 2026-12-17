package de.swfdtf.liveops;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Sammelt lokal Frame-Zeit-Histogramme je Szene und liefert nur deren Aggregat-Pakete ({@code #5839}).
 */
public final class SceneFrameTimes {

    private final Map<Integer, FrameHistogram> scenes = new TreeMap<>();

    /** Erstellt einen leeren Sammler. */
    public SceneFrameTimes() {
        // leer
    }

    /**
     * Zählt eine Frame-Zeit für eine Szene.
     *
     * @param scene Szenen-Index
     * @param frameMicros Frame-Zeit in Mikrosekunden
     */
    public synchronized void record(int scene, long frameMicros) {
        scenes.computeIfAbsent(scene, k -> new FrameHistogram()).record(frameMicros);
    }

    /**
     * Entnimmt das Aggregat-Paket einer Szene und setzt deren Histogramm zurück.
     *
     * @param scene Szenen-Index
     * @return Paket oder leer, wenn für die Szene keine Messung vorliegt
     */
    public synchronized Optional<byte[]> drainPacket(int scene) {
        FrameHistogram histogram = scenes.remove(scene);
        return histogram == null ? Optional.empty() : Optional.of(histogram.toPacket(scene));
    }
}
