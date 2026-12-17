package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Ressourcen-Pools ({@code #4034}) für Lebenspunkte, Mana, Ausdauer und temporäre Schilde.
 *
 * <p>Eingehender Schaden durchläuft die konfigurierte Absorptionsreihenfolge (Standard: {@link #SHIELD} vor
 * {@link #HP}); nicht absorbierter Rest geht an den letzten Pool. Überlauf bei {@link #restore(String, long)} wird an
 * einen konfigurierbaren Ziel-Pool umgeleitet. Regeln für die bedingte Regeneration werden je Tick ausgewertet, und
 * eine Regeneration ist nur aktiv, solange die Regel-Bedingung erfüllt ist. Nicht thread-sicher.</p>
 */
public final class ResourcePools {

    /** Lebenspunkte. */
    public static final String HP = "hp";
    /** Mana. */
    public static final String MP = "mp";
    /** Ausdauer. */
    public static final String STAMINA = "stamina";
    /** Temporäre Schild- bzw. Barrier-Punkte. */
    public static final String SHIELD = "shield";

    /**
     * Regel für die Regeneration eines Pools.
     *
     * @param pool        Ziel-Pool
     * @param perTick     Menge je Tick ({@code >= 0})
     * @param condition   Bedingung, unter der die Regeneration greift
     */
    public record RegenRule(String pool, long perTick, Predicate<ResourcePools> condition) {

        /**
         * Validiert die Regel.
         *
         * @throws NullPointerException     bei fehlenden Feldern
         * @throws IllegalArgumentException bei negativer Menge
         */
        public RegenRule {
            Objects.requireNonNull(pool, "pool");
            Objects.requireNonNull(condition, "condition");
            if (perTick < 0) {
                throw new IllegalArgumentException("perTick darf nicht negativ sein");
            }
        }
    }

    private static final class Pool {
        private final long max;
        private long current;

        private Pool(long max, long current) {
            this.max = max;
            this.current = current;
        }
    }

    private final Map<String, Pool> pools = new LinkedHashMap<>();
    private final Map<String, String> overflowTargets = new HashMap<>();
    private final List<String> absorptionOrder;
    private final List<RegenRule> regenRules = new ArrayList<>();
    private boolean damagedSinceLastTick;

    /**
     * Erzeugt Pools mit Standard-Absorptionsreihenfolge {@link #SHIELD}, {@link #HP}.
     */
    public ResourcePools() {
        this(List.of(SHIELD, HP));
    }

    /**
     * Erzeugt Pools mit einer eigenen Absorptionsreihenfolge; der letzte Eintrag nimmt Rest-Schaden auf.
     *
     * @param absorptionOrder Pool-Namen in Absorptionsreihenfolge
     */
    public ResourcePools(List<String> absorptionOrder) {
        this.absorptionOrder = List.copyOf(absorptionOrder);
    }

    /**
     * Definiert einen Pool; sein Startwert wird auf {@code 0..max} begrenzt.
     *
     * @param name    Pool-Name
     * @param max     Maximum ({@code >= 0})
     * @param initial Startwert
     */
    public void define(String name, long max, long initial) {
        if (max < 0) {
            throw new IllegalArgumentException("max darf nicht negativ sein");
        }
        pools.put(name, new Pool(max, Math.max(0, Math.min(max, initial))));
    }

    /**
     * Liefert den aktuellen Wert eines Pools.
     *
     * @param name Pool-Name
     * @return aktueller Wert
     */
    public long current(String name) {
        return require(name).current;
    }

    /**
     * Liefert das Maximum eines Pools.
     *
     * @param name Pool-Name
     * @return Maximum
     */
    public long max(String name) {
        return require(name).max;
    }

    /**
     * Leitet Überlauf eines Pools an einen anderen Pool weiter.
     *
     * @param from Quell-Pool
     * @param to   Ziel-Pool
     */
    public void setOverflowTarget(String from, String to) {
        require(from);
        require(to);
        overflowTargets.put(from, to);
    }

    /**
     * Wendet Schaden auf die Absorptionsreihenfolge an: jeder definierte Pool wird bis zu seinem aktuellen Wert
     * abgezogen, der Rest wandert zum nächsten Pool. Nicht definierte Pools (z. B. ein fehlender Schild) werden
     * übersprungen.
     *
     * @param amount Schaden ({@code >= 0})
     * @return nach allen Pools verbleibender, nicht absorbierter Schaden
     */
    public long damage(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount darf nicht negativ sein");
        }
        if (amount > 0) {
            damagedSinceLastTick = true;
        }
        long remaining = amount;
        for (String name : absorptionOrder) {
            Pool pool = pools.get(name);
            if (pool == null) {
                continue;
            }
            long absorbed = Math.min(pool.current, remaining);
            pool.current -= absorbed;
            remaining -= absorbed;
        }
        return remaining;
    }

    /**
     * Stellt einen Pool wieder her; Überlauf geht an den konfigurierten Ziel-Pool (ohne Kette).
     *
     * @param name   Pool-Name
     * @param amount Menge ({@code >= 0})
     * @return nicht untergebrachte Menge
     */
    public long restore(String name, long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount darf nicht negativ sein");
        }
        Pool pool = require(name);
        long room = pool.max - pool.current;
        long placed = Math.min(room, amount);
        pool.current += placed;
        long overflow = amount - placed;
        String target = overflowTargets.get(name);
        if (overflow > 0 && target != null) {
            Pool next = require(target);
            long nextRoom = next.max - next.current;
            long nextPlaced = Math.min(nextRoom, overflow);
            next.current += nextPlaced;
            overflow -= nextPlaced;
        }
        return overflow;
    }

    /**
     * Registriert eine bedingte Regeneration.
     *
     * @param rule Regel
     */
    public void addRegenRule(RegenRule rule) {
        require(rule.pool());
        regenRules.add(Objects.requireNonNull(rule, "rule"));
    }

    /**
     * Wertet alle Regeln aus: greift eine Regel, wird ihr Pool um {@code perTick} bis zum Maximum erhöht. Danach wird
     * das Schadensflag für den nächsten Tick zurückgesetzt.
     */
    public void tick() {
        for (RegenRule rule : regenRules) {
            if (rule.condition().test(this)) {
                restore(rule.pool(), rule.perTick());
            }
        }
        damagedSinceLastTick = false;
    }

    /**
     * Liefert, ob seit dem letzten {@link #tick()} Schaden angekommen ist.
     *
     * @return {@code true}, wenn Schaden registriert wurde
     */
    public boolean damagedSinceLastTick() {
        return damagedSinceLastTick;
    }

    private Pool require(String name) {
        Pool pool = pools.get(name);
        if (pool == null) {
            throw new IllegalArgumentException("Unbekannter Pool: " + name);
        }
        return pool;
    }
}
