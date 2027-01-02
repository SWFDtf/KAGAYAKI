package de.swfdtf.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Vergleicht die Eingabespuren zweier Koop-Clients ({@code #2557}) und meldet den ersten abweichenden Tick mit den
 * betroffenen Aktionen.
 */
public final class LockstepValidator {

    /**
     * Erste Abweichung.
     *
     * @param tick   betroffener Tick
     * @param onlyA  Ereignisse, die nur Client A in diesem Tick hat
     * @param onlyB  Ereignisse, die nur Client B in diesem Tick hat
     */
    public record Mismatch(long tick, List<InputReplayStream.Event> onlyA, List<InputReplayStream.Event> onlyB) {

        /**
         * Liefert: lesbare Meldung mit Aktion und Wert je Seite.
         *
         * @return lesbare Meldung mit Aktion und Wert je Seite
         */
        public String describe() {
            return "Tick " + tick + ": A=" + format(onlyA) + " B=" + format(onlyB);
        }

        private static String format(List<InputReplayStream.Event> events) {
            List<String> parts = new ArrayList<>();
            for (InputReplayStream.Event e : events) {
                parts.add(e.kind() == InputReplayStream.Kind.INPUT
                        ? "Aktion " + e.action() + "=" + e.inputValue()
                        : e.kind() + " " + e.value());
            }
            return parts.toString();
        }
    }

    private LockstepValidator() {
    }

    /**
     * Liefert: leer, wenn beide Spuren übereinstimmen.
     *
     * @param a Spur von Client A
     * @param b Spur von Client B
     * @return leer, wenn beide Spuren übereinstimmen
     */
    public static Optional<Mismatch> compare(InputReplayStream a, InputReplayStream b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        List<InputReplayStream.Event> left = a.events();
        List<InputReplayStream.Event> right = b.events();
        int i = 0;
        while (i < left.size() && i < right.size() && left.get(i).equals(right.get(i))) {
            i++;
        }
        if (i == left.size() && i == right.size()) {
            return Optional.empty();
        }
        long tick = Math.min(
                i < left.size() ? left.get(i).tick() : Long.MAX_VALUE,
                i < right.size() ? right.get(i).tick() : Long.MAX_VALUE);
        List<InputReplayStream.Event> onlyA = atTick(left, tick);
        List<InputReplayStream.Event> onlyB = atTick(right, tick);
        for (InputReplayStream.Event e : new ArrayList<>(onlyA)) {
            if (onlyB.remove(e)) {
                onlyA.remove(e);
            }
        }
        return Optional.of(new Mismatch(tick, List.copyOf(onlyA), List.copyOf(onlyB)));
    }

    private static List<InputReplayStream.Event> atTick(List<InputReplayStream.Event> events, long tick) {
        List<InputReplayStream.Event> result = new ArrayList<>();
        for (InputReplayStream.Event e : events) {
            if (e.tick() == tick) {
                result.add(e);
            }
        }
        return result;
    }
}
