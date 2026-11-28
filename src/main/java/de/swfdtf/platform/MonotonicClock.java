package de.swfdtf.platform;

/**
 * Monotone Plattformuhr ({@code #5422}): {@code System.nanoTime} (Desktop/Android), {@code performance.now}
 * (Web), {@code mach_absolute_time} (iOS).
 */
@FunctionalInterface
public interface MonotonicClock {

    /**
     * Aktueller monotoner Zeitpunkt.
     *
     * @return Nanosekunden seit einem beliebigen, festen Ursprung; nie fallend
     */
    long nanoTime();

    /**
     * Uhr auf {@link System#nanoTime()}.
     *
     * @return Systemuhr
     */
    static MonotonicClock system() {
        return System::nanoTime;
    }
}
