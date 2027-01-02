package de.swfdtf.core;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Rekonstruiert die an einem Tick gehaltenen Aktionen und Stick-Werte einer Aufzeichnung ({@code #2543}).
 */
public final class ReplayScrubber {

    private final InputReplayStream stream;

    /**
     * Erzeugt die Instanz.
     *
     * @param stream Aufzeichnung
     */
    public ReplayScrubber(InputReplayStream stream) {
        this.stream = Objects.requireNonNull(stream, "stream");
    }

    /**
     * Liefert den Zustand nach allen Eingaben bis einschließlich {@code tick}.
     *
     * @param tick Ziel, vorwärts oder rückwärts
     * @return Aktionen mit Wert ungleich {@code 0}
     */
    public Map<Integer, Integer> stateAt(long tick) {
        Map<Integer, Integer> state = new TreeMap<>();
        for (InputReplayStream.Event event : stream.events()) {
            if (event.tick() > tick) {
                break;
            }
            if (event.kind() != InputReplayStream.Kind.INPUT) {
                continue;
            }
            if (event.inputValue() == 0) {
                state.remove(event.action());
            } else {
                state.put(event.action(), event.inputValue());
            }
        }
        return Collections.unmodifiableMap(state);
    }
}
