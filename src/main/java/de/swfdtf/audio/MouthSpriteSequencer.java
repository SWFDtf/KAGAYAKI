package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Ordnet Viseme nummerierten Mund-Sprites zu und hält jedes Bild eine Mindestzeit, damit schnelles
 * Sprechen nicht flimmert ({@code #2078}).
 */
public final class MouthSpriteSequencer {

    private final Map<Viseme, Integer> sprites = new EnumMap<>(Viseme.class);
    private final double minHoldMs;
    private int current;
    private double heldMs;

    /**
     * Erzeugt den Sequencer. Ohne eigene Zuordnung ist die Bildnummer die Stelle des Visems.
     *
     * @param minHoldMs Mindest-Haltedauer in ms
     */
    public MouthSpriteSequencer(double minHoldMs) {
        this.minHoldMs = minHoldMs;
        for (Viseme v : Viseme.values()) {
            sprites.put(v, v.ordinal());
        }
        current = sprites.get(Viseme.REST);
        heldMs = minHoldMs;
    }

    /**
     * Ändert die Zuordnung.
     *
     * @param viseme Visem
     * @param sprite Bildnummer
     */
    public void map(Viseme viseme, int sprite) {
        sprites.put(viseme, sprite);
    }

    /**
     * Schreitet in der Zeit fort.
     *
     * @param viseme aktuell gehörtes Visem
     * @param dtMs   vergangene Zeit in ms
     * @return anzuzeigende Bildnummer
     */
    public int update(Viseme viseme, double dtMs) {
        heldMs += dtMs;
        int wanted = sprites.get(viseme);
        if (wanted != current && heldMs >= minHoldMs) {
            current = wanted;
            heldMs = 0;
        }
        return current;
    }

    /**
     * Erzeugt die Bildfolge einer vorab analysierten Zeile.
     *
     * @param visemes Visem je Analyseschritt
     * @param stepMs  Länge eines Schritts in ms
     * @return Bildnummer je Schritt
     */
    public List<Integer> sequence(List<Viseme> visemes, double stepMs) {
        List<Integer> result = new ArrayList<>(visemes.size());
        for (Viseme v : visemes) {
            result.add(update(v, stepMs));
        }
        return result;
    }
}
