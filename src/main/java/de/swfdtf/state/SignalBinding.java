package de.swfdtf.state;

import java.util.Objects;

/**
 * Bindung eines {@link SignalNode} an eine Senke, typischerweise eine {@code UiNode}-Eigenschaft
 * ({@code #1824}). Zählt ihre Aufrufe, damit gezielte Aktualisierung prüfbar ist.
 */
public final class SignalBinding {

    /** Empfänger von Wertänderungen. */
    @FunctionalInterface
    public interface Sink {
        /**
         * Wird mit dem geänderten Knoten aufgerufen.
         *
         * @param node Knoten (Wert über {@link SignalNode#getDouble()}/{@link SignalNode#getValue()})
         */
        void onSignal(SignalNode node);
    }

    private final SignalNode source;
    private final Sink sink;
    private long invocations;
    private boolean disposed;

    SignalBinding(SignalNode source, Sink sink) {
        this.source = source;
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    /**
     * Liefert den gebundenen Knoten.
     *
     * @return Quelle
     */
    public SignalNode source() {
        return source;
    }

    /**
     * Liefert die Anzahl der Aufrufe (inkl. des initialen Abgleichs).
     *
     * @return Aufrufe
     */
    public long invocations() {
        return invocations;
    }

    /**
     * Liefert, ob die Bindung gelöst wurde.
     *
     * @return {@code true} nach {@link #dispose()}
     */
    public boolean isDisposed() {
        return disposed;
    }

    /** Löst die Bindung. */
    public void dispose() {
        if (!disposed) {
            disposed = true;
            source.removeBinding(this);
        }
    }

    void fire() {
        invocations++;
        sink.onSignal(source);
    }
}
