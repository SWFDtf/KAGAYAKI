package de.swfdtf.core;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Monotone Uhr mit Sprungschutz ({@code #5500}): Ein Rückwärtssprung der Quelluhr (z. B. Systemzeit-Korrektur)
 * wird absorbiert. Die Uhr liefert nie einen kleineren Wert als zuvor, daher bleiben Animationen und Timer frei von
 * negativen Deltas.
 *
 * <p>Die Quelle ist eine {@link LongSupplier} in Nanosekunden, typischerweise {@code System::nanoTime}.</p>
 */
public final class JumpSafeClock {

    private final LongSupplier source;
    private long last = Long.MIN_VALUE;

    /**
     * Erzeugt eine Uhr über einer Nanosekunden-Quelle.
     *
     * @param source monotone oder monoton-annähernde Nanosekunden-Quelle
     */
    public JumpSafeClock(LongSupplier source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /**
     * Liefert den aktuellen Zeitpunkt; nie kleiner als der vorherige Rückgabewert.
     *
     * @return Nanosekunden, nicht fallend
     */
    public synchronized long nanoTime() {
        long raw = source.getAsLong();
        if (raw > last) {
            last = raw;
        }
        return last;
    }
}
