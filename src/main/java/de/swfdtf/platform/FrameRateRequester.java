package de.swfdtf.platform;

import java.util.Objects;

/**
 * Gibt eine Bildratenvorgabe nur dann an das Plattform-Backend weiter, wenn sie sich gegenüber der letzten
 * gesendeten Vorgabe ändert ({@code #5474}, {@code #5477}). Jeder Aufruf an {@code setFrameRate} oder
 * {@code preferredFrameRateRange} kostet im Betriebssystem Zeit, deshalb wird nicht bei jedem Frame gesendet.
 *
 * @param <T> Vorgabetyp, z. B. {@code Float} für Hz oder {@link SceneFrameRatePolicy.FrameRateRange}
 */
public final class FrameRateRequester<T> {

    /**
     * Plattform-Backend, das die Vorgabe übernimmt.
     *
     * @param <T> Vorgabetyp
     */
    @FunctionalInterface
    public interface Sink<T> {

        /**
         * Übergibt die neue Vorgabe an das Betriebssystem.
         *
         * @param value neue Vorgabe
         */
        void apply(T value);
    }

    private final Sink<T> sink;
    private T last;

    /**
     * Erzeugt den Sender.
     *
     * @param sink Backend, das die Vorgabe übernimmt
     */
    public FrameRateRequester(Sink<T> sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    /**
     * Sendet die Vorgabe, wenn sie sich von der letzten gesendeten unterscheidet.
     *
     * @param value gewünschte Vorgabe
     * @return {@code true}, wenn das Backend aufgerufen wurde
     */
    public boolean request(T value) {
        Objects.requireNonNull(value, "value");
        if (value.equals(last)) {
            return false;
        }
        sink.apply(value);
        last = value;
        return true;
    }

    /**
     * Letzte tatsächlich gesendete Vorgabe.
     *
     * @return letzte Vorgabe oder {@code null}, wenn noch nichts gesendet wurde
     */
    public T last() {
        return last;
    }
}
