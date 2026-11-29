package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Timeline-Semaphore mit monoton steigendem 64-Bit-Zähler ({@code VK_SEMAPHORE_TYPE_TIMELINE}, {@code #4624}).
 *
 * <p>Headless Referenz für die Semantik von {@code vkSignalSemaphore}/{@code vkWaitSemaphores}: ein Signal muss den
 * Wert echt erhöhen, Warten blockiert, bis der Zähler mindestens den Zielwert erreicht.</p>
 */
public final class TimelineSemaphore {

    private final String name;
    private long value;

    /**
     * Erzeugt eine Semaphore.
     *
     * @param name         Name (Diagnose)
     * @param initialValue Startwert
     */
    public TimelineSemaphore(String name, long initialValue) {
        this.name = Objects.requireNonNull(name, "name");
        this.value = initialValue;
    }

    /**
     * Name der Semaphore.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Aktueller Zählerstand ({@code vkGetSemaphoreCounterValue}).
     *
     * @return Wert
     */
    public synchronized long value() {
        return value;
    }

    /**
     * Setzt den Zähler ({@code vkSignalSemaphore} bzw. Signal-Operation einer Queue).
     *
     * @param newValue neuer Wert (muss größer als der aktuelle sein)
     * @throws IllegalStateException wenn der Wert nicht steigt ({@code VUID-VkSemaphoreSignalInfo-value-03258})
     */
    public synchronized void signal(long newValue) {
        if (newValue <= value) {
            throw new IllegalStateException("VUID-VkSemaphoreSignalInfo-value-03258: " + name + " " + newValue
                    + " <= " + value);
        }
        value = newValue;
        notifyAll();
    }

    /**
     * Wartet, bis der Zähler mindestens {@code target} erreicht ({@code vkWaitSemaphores} ohne Timeout).
     *
     * @param target Zielwert
     * @return {@code true}, wenn tatsächlich gewartet werden musste
     */
    public synchronized boolean await(long target) {
        if (value >= target) {
            return false;
        }
        boolean interrupted = false;
        while (value < target) {
            try {
                wait();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
        return true;
    }

    @Override
    public String toString() {
        return "TimelineSemaphore[" + name + "=" + value() + "]";
    }
}
