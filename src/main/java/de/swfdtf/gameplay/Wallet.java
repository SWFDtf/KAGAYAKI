package de.swfdtf.gameplay;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/** Geldbörse mit ganzzahligen Beträgen je Währung ({@code #4027}); Beträge können nie negativ werden. */
public final class Wallet {

    private final SortedMap<String, Long> balances = new TreeMap<>();

    /** Erzeugt eine leere Geldbörse. */
    public Wallet() {
    }

    /**
     * Liefert den Kontostand.
     *
     * @param currency Währung
     * @return Betrag ({@code 0}, wenn unbekannt)
     */
    public long balance(String currency) {
        return balances.getOrDefault(currency, 0L);
    }

    /**
     * Schreibt einen Betrag gut.
     *
     * @param currency Währung
     * @param amount   Betrag ({@code >= 0})
     */
    public void credit(String currency, long amount) {
        Objects.requireNonNull(currency, "currency");
        if (amount < 0) {
            throw new IllegalArgumentException("amount < 0");
        }
        balances.put(currency, Math.addExact(balance(currency), amount));
    }

    /**
     * Bucht einen Betrag ab.
     *
     * @param currency Währung
     * @param amount   Betrag ({@code >= 0})
     * @return {@code true}, wenn gedeckt (sonst unverändert)
     */
    public boolean debit(String currency, long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount < 0");
        }
        long current = balance(currency);
        if (current < amount) {
            return false;
        }
        balances.put(currency, current - amount);
        return true;
    }

    /**
     * Liefert alle Kontostände sortiert nach Währung.
     *
     * @return unveränderliche Kopie
     */
    public Map<String, Long> balances() {
        return Collections.unmodifiableSortedMap(new TreeMap<>(balances));
    }
}
