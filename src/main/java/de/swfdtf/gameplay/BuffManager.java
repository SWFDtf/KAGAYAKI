package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Buff- und Debuff-Manager ({@code #4033}) über einem {@link StatContainer}.
 *
 * <p>Jede aktive Instanz legt genau einen {@link StatModifier} unter einer eigenen Quellenkennung im Container ab.
 * Ablauf oder {@link #dispel(DispelCategory)} entfernen diesen Modifier über {@link StatContainer#removeModifiersFrom}
 * und hinterlassen keine Spuren. Nicht thread-sicher.</p>
 */
public final class BuffManager {

    private static final class Active {
        private final StatusModifier definition;
        private final String source;
        private int stacks = 1;
        private double remaining;

        private Active(StatusModifier definition, String source) {
            this.definition = definition;
            this.source = source;
            this.remaining = definition.duration();
        }
    }

    private final StatContainer stats;
    private final Map<String, Active> active = new LinkedHashMap<>();
    private long instances;

    /**
     * Erzeugt einen Manager für den angegebenen Stat-Container.
     *
     * @param stats Stat-Container der betroffenen Entität
     */
    public BuffManager(StatContainer stats) {
        this.stats = Objects.requireNonNull(stats, "stats");
    }

    /**
     * Wendet einen temporären Modifier an und beachtet dabei die {@link StackPolicy} gegenüber gleichen Kennungen.
     *
     * @param modifier Modifier
     * @return Quellenkennung der betroffenen Instanz
     */
    public String apply(StatusModifier modifier) {
        Objects.requireNonNull(modifier, "modifier");
        Active existing = null;
        if (modifier.policy() != StackPolicy.INDEPENDENT) {
            for (Active candidate : active.values()) {
                if (candidate.definition.id().equals(modifier.id())) {
                    existing = candidate;
                    break;
                }
            }
        }
        if (existing == null) {
            String source = modifier.id() + "#" + (++instances);
            Active created = new Active(modifier, source);
            active.put(source, created);
            stats.addModifier(modifier.stat(), new StatModifier(source, modifier.layer(), modifier.value()));
            return source;
        }
        existing.remaining = modifier.duration();
        if (modifier.policy() == StackPolicy.STACK_INTENSITY) {
            existing.stacks++;
            stats.removeModifiersFrom(existing.source);
            stats.addModifier(existing.definition.stat(), new StatModifier(existing.source,
                    existing.definition.layer(), existing.definition.value() * existing.stacks));
        }
        return existing.source;
    }

    /**
     * Reduziert die Laufzeit aller Sekunden-Effekte und entfernt abgelaufene Instanzen.
     *
     * @param seconds vergangene Zeit ({@code >= 0})
     */
    public void tick(double seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds darf nicht negativ sein");
        }
        reduce(DurationUnit.SECONDS, seconds);
    }

    /** Beendet eine Runde: reduziert die Laufzeit aller Runden-Effekte um eins und entfernt abgelaufene Instanzen. */
    public void endRound() {
        reduce(DurationUnit.ROUNDS, 1);
    }

    /**
     * Entfernt alle aktiven Instanzen, deren Tags die Kategorie enthalten, rückstandslos.
     *
     * @param category Dispel-Kategorie
     * @return Anzahl entfernter Instanzen
     */
    public int dispel(DispelCategory category) {
        Objects.requireNonNull(category, "category");
        List<String> doomed = new ArrayList<>();
        for (Active instance : active.values()) {
            if (instance.definition.tags().contains(category)) {
                doomed.add(instance.source);
            }
        }
        doomed.forEach(this::remove);
        return doomed.size();
    }

    /**
     * Liefert die Anzahl aktiver Instanzen einer Buff-Kennung.
     *
     * @param id Buff-Kennung
     * @return Anzahl
     */
    public int count(String id) {
        int n = 0;
        for (Active instance : active.values()) {
            if (instance.definition.id().equals(id)) {
                n++;
            }
        }
        return n;
    }

    /**
     * Liefert die Gesamtzahl aktiver Instanzen.
     *
     * @return Anzahl
     */
    public int activeCount() {
        return active.size();
    }

    private void reduce(DurationUnit unit, double amount) {
        List<String> expired = new ArrayList<>();
        for (Active instance : active.values()) {
            if (instance.definition.unit() == unit) {
                instance.remaining -= amount;
                if (instance.remaining <= 0) {
                    expired.add(instance.source);
                }
            }
        }
        expired.forEach(this::remove);
    }

    private void remove(String source) {
        active.remove(source);
        stats.removeModifiersFrom(source);
    }
}
