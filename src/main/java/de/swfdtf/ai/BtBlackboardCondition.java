package de.swfdtf.ai;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Bedingung eines {@code BlackboardCondition}-Dekorators ({@code #4430}): Schlüssel plus Prädikat auf dessen Wert.
 *
 * @param key       beobachteter Schlüssel
 * @param predicate Prädikat (erhält den Wert bzw. den Vorgabewert, ggf. {@code null}; soll nicht allokieren)
 * @param <T>       Werttyp
 */
public record BtBlackboardCondition<T>(BlackboardKey<T> key, Predicate<? super T> predicate) {

    /**
     * Prüft die Argumente.
     *
     * @param key       Schlüssel
     * @param predicate Prädikat
     */
    public BtBlackboardCondition {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(predicate, "predicate");
    }

    /**
     * Bedingung "Wert gleich Sollwert".
     *
     * @param key      Schlüssel
     * @param expected Sollwert
     * @param <T>      Werttyp
     * @return Bedingung
     */
    public static <T> BtBlackboardCondition<T> equalTo(BlackboardKey<T> key, T expected) {
        return new BtBlackboardCondition<>(key, v -> Objects.equals(v, expected));
    }

    boolean test(Blackboard board) {
        return predicate.test(board.get(key));
    }
}
