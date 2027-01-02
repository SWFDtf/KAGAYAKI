package de.swfdtf.state;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Append-only booking log for several currencies with exact amounts ({@code #2382}). */
public final class MultiCurrencyPrecisionLedger {

    /**
     * One booking.
     *
     * @param currency currency or resource
     * @param amount   signed change
     * @param reason   reason id
     */
    public record Entry(String currency, BigDecimal amount, String reason) {

        /** Validates the parts. */
        public Entry {
            Objects.requireNonNull(currency, "currency");
            Objects.requireNonNull(amount, "amount");
            Objects.requireNonNull(reason, "reason");
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private final Map<String, BigDecimal> balances = new HashMap<>();

    /** Creates an empty ledger. */
    public MultiCurrencyPrecisionLedger() {
    }

    /**
     * Appends a booking.
     *
     * @param currency currency
     * @param amount   signed change
     * @param reason   reason id
     */
    public synchronized void book(String currency, BigDecimal amount, String reason) {
        entries.add(new Entry(currency, amount, reason));
        balances.merge(currency, amount, BigDecimal::add);
    }

    /**
     * Running balance.
     *
     * @param currency currency
     * @return balance
     */
    public synchronized BigDecimal balance(String currency) {
        return balances.getOrDefault(currency, BigDecimal.ZERO);
    }

    /**
     * Balance recomputed from the log.
     *
     * @param currency currency
     * @return sum of all bookings
     */
    public synchronized BigDecimal recompute(String currency) {
        return entries.stream().filter(entry -> entry.currency().equals(currency))
                .map(Entry::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * The log.
     *
     * @return unmodifiable copy
     */
    public synchronized List<Entry> entries() {
        return List.copyOf(entries);
    }
}
