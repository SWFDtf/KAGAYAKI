package de.swfdtf.state;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;
import java.util.function.BiConsumer;

/**
 * Debug check that runs every tick a second time on an isolated clone and compares both states right away
 * ({@code #2323}). Values have to be the immutable types of {@link KStateV2Codec}.
 *
 * @param <I> input of a tick
 */
public final class ShadowSimulationDesyncDetector<I> {

    private final Map<String, Object> state;
    private final Map<String, Object> shadow;
    private final BiConsumer<Map<String, Object>, I> step;
    private final KStateV2Codec codec = new KStateV2Codec();
    private long tick;

    /**
     * Starts both copies from the same state.
     *
     * @param initial start state
     * @param step    simulation of one tick
     */
    public ShadowSimulationDesyncDetector(Map<String, ?> initial, BiConsumer<Map<String, Object>, I> step) {
        this.state = new LinkedHashMap<>(initial);
        this.shadow = new LinkedHashMap<>(initial);
        this.step = step;
    }

    /**
     * Advances one tick.
     *
     * @param input input of the tick
     * @return number of this tick if the copies now differ, otherwise empty
     */
    public OptionalLong tick(I input) {
        tick++;
        step.accept(state, input);
        step.accept(shadow, input);
        return ContentHash.of(codec.encode(state)).equals(ContentHash.of(codec.encode(shadow)))
                ? OptionalLong.empty() : OptionalLong.of(tick);
    }

    /**
     * State of the main copy.
     *
     * @return copy
     */
    public Map<String, Object> state() {
        return new LinkedHashMap<>(state);
    }
}
