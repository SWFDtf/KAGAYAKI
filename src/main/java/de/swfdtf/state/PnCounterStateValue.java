package de.swfdtf.state;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

/**
 * Counter for statistics across devices ({@code #2274}): each device only grows its own increase and decrease totals,
 * and a merge keeps the larger ones. Not thread-safe.
 */
public final class PnCounterStateValue {

    private final Map<String, Long> increases = new HashMap<>();
    private final Map<String, Long> decreases = new HashMap<>();

    /** Creates a counter at zero. */
    public PnCounterStateValue() {
    }

    /**
     * Changes the counter on one device.
     *
     * @param device device id
     * @param delta  positive or negative change
     */
    public void add(String device, long delta) {
        if (delta >= 0) {
            increases.merge(device, delta, Math::addExact);
        } else {
            decreases.merge(device, Math.negateExact(delta), Math::addExact);
        }
    }

    /**
     * Takes over the state of another replica.
     *
     * @param other replica
     */
    public void merge(PnCounterStateValue other) {
        other.increases.forEach((device, total) -> increases.merge(device, total, Math::max));
        other.decreases.forEach((device, total) -> decreases.merge(device, total, Math::max));
    }

    /**
     * Current value.
     *
     * @return sum of increases minus sum of decreases
     */
    public long value() {
        BigInteger sum = BigInteger.ZERO;
        for (long total : increases.values()) {
            sum = sum.add(BigInteger.valueOf(total));
        }
        for (long total : decreases.values()) {
            sum = sum.subtract(BigInteger.valueOf(total));
        }
        return sum.longValueExact();
    }
}
