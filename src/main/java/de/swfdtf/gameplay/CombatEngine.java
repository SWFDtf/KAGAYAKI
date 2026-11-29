package de.swfdtf.gameplay;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Entkoppelte Kampf-State-Machine ({@code #4025}) mit den Phasen {@link CombatPhase#SETUP},
 * {@link CombatPhase#TURN_OR_TICK}, {@link CombatPhase#ACTION_RESOLVE}, {@link CombatPhase#CHECK_VICTORY} und
 * {@link CombatPhase#CLEANUP}. Nur die Akteursauswahl in {@code TURN_OR_TICK} hängt vom {@link CombatMode} ab:
 * rundenbasiert über eine Initiative-Queue, im ATB-Modus über feste Ticks, die je Teilnehmer eine Leiste um seine
 * Geschwindigkeit füllen. Die Auflösung läuft in beiden Modi über denselben {@link ActionDispatcher} und denselben
 * {@link CombatContext}.
 *
 * <p>Determinismus: Gleichstände werden über die Teilnehmer-ID aufgelöst; der Zufall einer Aktion stammt aus
 * {@link SeededRandom#derive(long, String)} über Seed, Akteur und Aktionsindex. Der ATB-Tick ist eine reine
 * Ganzzahl-Zählung und kann von jedem Fixed-Step-Loop (z. B. {@code core.DeterministicGameLoop}) getrieben werden.</p>
 */
public final class CombatEngine {

    /** Leistenstand, ab dem ein Teilnehmer im ATB-Modus handeln darf. */
    public static final long ATB_THRESHOLD = 1000;

    /**
     * Wahl einer Aktion.
     *
     * @param skillId  Skill
     * @param targetId Ziel
     */
    public record Intent(String skillId, String targetId) {
    }

    /** Entscheidet, was ein handlungsbereiter Teilnehmer tut (KI oder Spielereingabe). */
    @FunctionalInterface
    public interface ActionSelector {
        /**
         * Wählt eine Aktion.
         *
         * @param context Kontext
         * @param actor   handelnder Teilnehmer
         * @return Absicht
         */
        Intent choose(CombatContext context, Combatant actor);
    }

    /**
     * Ergebnis eines Kampfes.
     *
     * @param winningTeam siegreiches Team oder {@code -1} (Unentschieden/Abbruch)
     * @param events      Ereignisprotokoll
     * @param finalHp     Lebenspunkte je Teilnehmer (nach ID sortiert)
     * @param statuses    Statuseffekte je Teilnehmer (nach ID sortiert)
     * @param actions     Anzahl aufgelöster Aktionen
     */
    public record CombatResult(int winningTeam, List<CombatEvent> events, Map<String, Long> finalHp,
                               Map<String, SortedSet<String>> statuses, int actions) {
    }

    private final CombatMode mode;
    private final long seed;
    private final ActionDispatcher dispatcher;
    private final ActionSelector selector;
    private final Map<String, Combatant> combatants = new TreeMap<>();
    private final Map<String, Long> gauges = new LinkedHashMap<>();
    private final Deque<Combatant> ready = new ArrayDeque<>();
    private final List<CombatEvent> events = new ArrayList<>();
    private final Context context = new Context();
    private CombatPhase phase = CombatPhase.SETUP;
    private Combatant current;
    private long time;
    private int actions;
    private int winningTeam = -1;

    /**
     * Erzeugt eine Engine.
     *
     * @param mode         Modus
     * @param seed         Kampf-Seed
     * @param dispatcher   Action-Dispatcher
     * @param selector     Aktionswahl
     * @param participants Teilnehmer (eindeutige IDs)
     */
    public CombatEngine(CombatMode mode, long seed, ActionDispatcher dispatcher, ActionSelector selector,
                        List<Combatant> participants) {
        this.mode = Objects.requireNonNull(mode, "mode");
        this.seed = seed;
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
        this.selector = Objects.requireNonNull(selector, "selector");
        for (Combatant c : participants) {
            if (combatants.put(c.id(), c) != null) {
                throw new IllegalArgumentException("Doppelte Teilnehmer-ID: " + c.id());
            }
        }
    }

    /**
     * Liefert die aktuelle Phase.
     *
     * @return Phase
     */
    public CombatPhase phase() {
        return phase;
    }

    /**
     * Liefert den Modus.
     *
     * @return Modus
     */
    public CombatMode mode() {
        return mode;
    }

    /**
     * Liefert den Kontext (z. B. für Tests oder UI).
     *
     * @return Kontext
     */
    public CombatContext context() {
        return context;
    }

    /**
     * Liefert die aktuelle Zeit (Runde bzw. ATB-Tick).
     *
     * @return Zeit
     */
    public long time() {
        return time;
    }

    /**
     * Führt genau einen Phasenübergang aus.
     *
     * @return neue Phase
     */
    public CombatPhase step() {
        switch (phase) {
            case SETUP -> {
                for (Combatant c : combatants.values()) {
                    gauges.put(c.id(), 0L);
                }
                phase = CombatPhase.CHECK_VICTORY;
            }
            case TURN_OR_TICK -> {
                current = mode == CombatMode.TURN_BASED ? nextByInitiative() : nextByAtb();
                phase = CombatPhase.ACTION_RESOLVE;
            }
            case ACTION_RESOLVE -> {
                Intent intent = selector.choose(context, current);
                CombatAction action = new CombatAction(current.id(), intent.skillId(), intent.targetId(),
                        current.actionCount());
                current.incrementActionCount();
                dispatcher.dispatch(context, action);
                actions++;
                if (mode == CombatMode.ATB) {
                    gauges.merge(current.id(), -ATB_THRESHOLD, Long::sum);
                }
                current = null;
                phase = CombatPhase.CHECK_VICTORY;
            }
            case CHECK_VICTORY -> {
                SortedSet<Integer> teams = new TreeSet<>();
                for (Combatant c : combatants.values()) {
                    if (c.alive()) {
                        teams.add(c.team());
                    }
                }
                if (teams.size() <= 1) {
                    winningTeam = teams.isEmpty() ? -1 : teams.first();
                    phase = CombatPhase.CLEANUP;
                } else {
                    phase = CombatPhase.TURN_OR_TICK;
                }
            }
            case CLEANUP -> {
                ready.clear();
                phase = CombatPhase.FINISHED;
            }
            case FINISHED -> {
            }
            default -> throw new IllegalStateException("Unbekannte Phase " + phase);
        }
        return phase;
    }

    /**
     * Läuft bis {@link CombatPhase#FINISHED} oder bis zur Aktionsgrenze.
     *
     * @param maxActions maximale Anzahl Aktionen
     * @return Ergebnis
     */
    public CombatResult run(int maxActions) {
        while (phase != CombatPhase.FINISHED && actions < maxActions) {
            step();
        }
        Map<String, Long> hp = new TreeMap<>();
        Map<String, SortedSet<String>> st = new TreeMap<>();
        for (Combatant c : combatants.values()) {
            hp.put(c.id(), c.hp());
            st.put(c.id(), Collections.unmodifiableSortedSet(new TreeSet<>(c.statuses())));
        }
        return new CombatResult(phase == CombatPhase.FINISHED ? winningTeam : -1, List.copyOf(events),
                Collections.unmodifiableMap(hp), Collections.unmodifiableMap(st), actions);
    }

    private Combatant nextByInitiative() {
        while (true) {
            if (ready.isEmpty()) {
                time++;
                List<Combatant> order = new ArrayList<>();
                for (Combatant c : combatants.values()) {
                    if (c.alive()) {
                        order.add(c);
                    }
                }
                order.sort(Comparator.comparingLong((Combatant c) -> -c.stat(Combatant.SPEED))
                        .thenComparing(Combatant::id));
                ready.addAll(order);
            }
            Combatant next = ready.poll();
            if (next.alive()) {
                return next;
            }
        }
    }

    private Combatant nextByAtb() {
        while (true) {
            while (ready.isEmpty()) {
                time++;
                List<Combatant> full = new ArrayList<>();
                for (Combatant c : combatants.values()) {
                    if (!c.alive()) {
                        continue;
                    }
                    long g = gauges.merge(c.id(), c.stat(Combatant.SPEED), Long::sum);
                    if (g >= ATB_THRESHOLD) {
                        full.add(c);
                    }
                }
                full.sort(Comparator.comparingLong((Combatant c) -> -gauges.get(c.id()))
                        .thenComparing(Combatant::id));
                ready.addAll(full);
            }
            Combatant next = ready.poll();
            if (next.alive()) {
                return next;
            }
        }
    }

    private final class Context implements CombatContext {
        @Override
        public Combatant combatant(String id) {
            Combatant c = combatants.get(id);
            if (c == null) {
                throw new IllegalArgumentException("Unbekannter Teilnehmer: " + id);
            }
            return c;
        }

        @Override
        public List<Combatant> combatants() {
            return List.copyOf(combatants.values());
        }

        @Override
        public SeededRandom random(CombatAction action) {
            return SeededRandom.derive(seed, action.actorId() + "#" + action.actorActionIndex());
        }

        @Override
        public void dealDamage(CombatAction action, Combatant target, long amount, boolean critical) {
            if (amount < 0) {
                throw new IllegalArgumentException("Schaden < 0");
            }
            target.setHp(target.hp() - amount);
            events.add(new CombatEvent(time, action.actorId(), action.skillId(), target.id(), amount, critical,
                    target.hp(), null));
        }

        @Override
        public void applyStatus(CombatAction action, Combatant target, String status) {
            target.addStatus(status);
            events.add(new CombatEvent(time, action.actorId(), action.skillId(), target.id(), 0, false,
                    target.hp(), status));
        }
    }
}
