package de.swfdtf.state;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Bindungs-Operatoren {@code debounce} und {@code throttle} ({@code #1859}). Die Zeit kommt ausschließlich über
 * {@link #update(double)}.
 *
 * @param <T> Wert
 */
public final class BindingRateLimiter<T> {

    private final long interval;
    private final boolean debounce;
    private final Consumer<? super T> sink;
    private long remaining;
    private boolean pending;
    private T latest;

    private BindingRateLimiter(long millis, boolean debounce, Consumer<? super T> sink) {
        if (millis <= 0) {
            throw new IllegalArgumentException("Intervall muss positiv sein: " + millis);
        }
        this.interval = millis * 1_000_000L;
        this.debounce = debounce;
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    /**
     * Liefert den letzten Wert erst nach {@code millis} Ruhe.
     *
     * @param millis Ruhezeit
     * @param sink   Empfänger
     * @param <T>    Wert
     * @return Operator
     */
    public static <T> BindingRateLimiter<T> debounce(long millis, Consumer<? super T> sink) {
        return new BindingRateLimiter<>(millis, true, sink);
    }

    /**
     * Liefert höchstens einen Wert je {@code millis}: den ersten sofort, den letzten am Ende des Fensters.
     *
     * @param millis Fenster
     * @param sink   Empfänger
     * @param <T>    Wert
     * @return Operator
     */
    public static <T> BindingRateLimiter<T> throttle(long millis, Consumer<? super T> sink) {
        return new BindingRateLimiter<>(millis, false, sink);
    }

    /**
     * Nimmt eine Änderung an.
     *
     * @param value neuer Wert
     */
    public void push(T value) {
        if (!debounce && remaining <= 0) {
            remaining = interval;
            sink.accept(value);
            return;
        }
        latest = value;
        pending = true;
        if (debounce) {
            remaining = interval;
        }
    }

    /**
     * Schreibt die Zeit fort.
     *
     * @param dt vergangene Sekunden
     */
    public void update(double dt) {
        if (remaining <= 0) {
            return;
        }
        remaining -= Math.round(dt * 1.0e9);
        if (remaining <= 0 && pending) {
            if (!debounce) {
                remaining = interval;
            }
            flush();
        }
    }

    /** Liefert einen ausstehenden Wert sofort. */
    public void flush() {
        if (pending) {
            pending = false;
            T value = latest;
            latest = null;
            sink.accept(value);
        }
    }
}
