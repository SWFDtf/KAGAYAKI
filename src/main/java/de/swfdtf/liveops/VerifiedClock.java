package de.swfdtf.liveops;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.function.LongSupplier;

/**
 * Verifizierte Zeit ({@code #5841}): ein vertrauenswürdiger Zeitstempel (z. B. aus einer signierten Serverantwort)
 * plus die seither monoton vergangene Zeit. Die verstellbare Systemuhr wird nie gelesen; ohne Zeitstempel gibt es
 * keine Zeit.
 */
public final class VerifiedClock {

    private final LongSupplier nanoTime;
    private Instant anchor;
    private long anchorNanos;

    /** Uhr auf Basis von {@link System#nanoTime()}. */
    public VerifiedClock() {
        this(System::nanoTime);
    }

    /**
     * Uhr mit eigener monotoner Quelle.
     *
     * @param nanoTime monotone Nanosekunden
     */
    public VerifiedClock(LongSupplier nanoTime) {
        this.nanoTime = Objects.requireNonNull(nanoTime, "nanoTime");
    }

    /**
     * Setzt den verifizierten Zeitpunkt „jetzt“.
     *
     * @param trustedNow vertrauenswürdiger Zeitstempel
     */
    public synchronized void anchor(Instant trustedNow) {
        anchor = Objects.requireNonNull(trustedNow, "trustedNow");
        anchorNanos = nanoTime.getAsLong();
    }

    /**
     * Aktuelle verifizierte Zeit.
     *
     * @return Zeit oder leer, solange nichts verifiziert wurde
     */
    public synchronized Optional<Instant> now() {
        return anchor == null ? Optional.empty()
                : Optional.of(anchor.plusNanos(nanoTime.getAsLong() - anchorNanos));
    }
}
