package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Chord-Disambiguierung für gleichzeitige Tastenkombinationen ({@code #2432}).
 *
 * <p>Eine Chord-Regel (z. B. {@code L1+R1}) feuert, sobald alle ihre Tasten gehalten werden und zwischen erstem
 * und letztem Druck höchstens das Slop-Fenster liegt (Standard 32 ms, inklusive). Einzelaktionen von Tasten, die
 * in einer Regel vorkommen, behandelt die Regel-{@link Policy}:</p>
 * <ul>
 *   <li>{@link Policy#HOLD}: Die Einzelaktion wird zurückgehalten und erst nach Ablauf des Fensters (bzw. beim
 *       Loslassen) gefeuert; kommt der Chord zustande, entfällt sie vollständig.</li>
 *   <li>{@link Policy#SPECULATIVE}: Die Einzelaktion feuert sofort; kommt der Chord zustande, wird sie per
 *       {@link Kind#CANCEL} zurückgenommen.</li>
 * </ul>
 * <p>Tasten ohne Regel feuern sofort. Zeitstempel sind Nanosekunden einer monotonen Uhr; der Aufrufer ruft
 * {@link #poll(long)} einmal pro Frame/Tick auf.</p>
 */
@Deterministic
public final class ChordResolver {

    /** Standard-Slop-Fenster: 32 ms. */
    public static final long DEFAULT_SLOP_NANOS = 32_000_000L;

    /** Umgang mit Einzelaktionen einer Chord-Taste. */
    public enum Policy {
        /** Einzelaktion bis zum Ablauf des Fensters unterdrücken. */
        HOLD,
        /** Einzelaktion sofort feuern und beim Chord zurücknehmen. */
        SPECULATIVE
    }

    /** Ereignisart. */
    public enum Kind {
        /** Aktion auslösen. */
        FIRE,
        /** Spekulativ ausgelöste Aktion zurücknehmen. */
        CANCEL
    }

    /**
     * Aufgelöstes Ereignis.
     *
     * @param kind       Art
     * @param action     Aktionsname (Taste oder Chord-Name)
     * @param timeNanos  Zeitpunkt der Auflösung
     */
    public record Event(Kind kind, String action, long timeNanos) {
    }

    private record Rule(String name, List<String> buttons, Policy policy) {
    }

    private static final class Press {
        private final long timeNanos;
        private boolean pending;
        private boolean speculative;
        private boolean consumed;

        private Press(long timeNanos) {
            this.timeNanos = timeNanos;
        }
    }

    private final long slopNanos;
    private final List<Rule> rules = new ArrayList<>();
    private final Map<String, Press> held = new LinkedHashMap<>();

    /**
     * Resolver mit 32-ms-Fenster.
     */
    public ChordResolver() {
        this(DEFAULT_SLOP_NANOS);
    }

    /**
     * Resolver mit eigenem Fenster.
     *
     * @param slopNanos Slop-Fenster in ns ({@code >= 0})
     */
    public ChordResolver(long slopNanos) {
        if (slopNanos < 0) {
            throw new IllegalArgumentException("slopNanos < 0");
        }
        this.slopNanos = slopNanos;
    }

    /**
     * Registriert eine Chord-Regel. Größere Chords haben bei gleichzeitiger Erfüllung Vorrang.
     *
     * @param name    Aktionsname des Chords (z. B. {@code "A+B"})
     * @param buttons mindestens zwei verschiedene Tasten
     * @param policy  Umgang mit den Einzelaktionen
     * @return dieser Resolver
     */
    public ChordResolver addChord(String name, Collection<String> buttons, Policy policy) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(policy, "policy");
        List<String> distinct = buttons.stream().distinct().sorted().toList();
        if (distinct.size() < 2) {
            throw new IllegalArgumentException("Ein Chord braucht mindestens zwei verschiedene Tasten");
        }
        rules.add(new Rule(name, distinct, policy));
        rules.sort(Comparator.comparingInt((Rule r) -> r.buttons().size()).reversed());
        return this;
    }

    /**
     * Verarbeitet einen Tastendruck.
     *
     * @param button    Taste
     * @param timeNanos Zeitpunkt
     * @return ausgelöste Ereignisse in Reihenfolge
     */
    public List<Event> press(String button, long timeNanos) {
        Objects.requireNonNull(button, "button");
        List<Event> events = new ArrayList<>(poll(timeNanos));
        if (held.containsKey(button)) {
            return events;
        }
        Press press = new Press(timeNanos);
        held.put(button, press);
        Policy policy = policyFor(button);
        if (policy == null) {
            events.add(new Event(Kind.FIRE, button, timeNanos));
            return events;
        }
        // Zuerst prüfen, ob dieser Druck einen Chord vervollständigt — dann feuert die Einzelaktion gar nicht.
        press.pending = true;
        resolveChords(button, timeNanos, events);
        if (policy == Policy.SPECULATIVE && !press.consumed) {
            press.pending = false;
            press.speculative = true;
            events.add(new Event(Kind.FIRE, button, timeNanos));
        }
        return events;
    }

    /**
     * Verarbeitet ein Loslassen; eine noch zurückgehaltene Einzelaktion (kurzer Tipp) feuert jetzt.
     *
     * @param button    Taste
     * @param timeNanos Zeitpunkt
     * @return ausgelöste Ereignisse
     */
    public List<Event> release(String button, long timeNanos) {
        List<Event> events = new ArrayList<>(poll(timeNanos));
        Press press = held.remove(button);
        if (press != null && press.pending) {
            events.add(new Event(Kind.FIRE, button, timeNanos));
        }
        return events;
    }

    /**
     * Feuert zurückgehaltene Einzelaktionen, deren Fenster abgelaufen ist ({@code now - press > slop}).
     *
     * @param timeNanos aktuelle Zeit
     * @return ausgelöste Ereignisse in Druckreihenfolge
     */
    public List<Event> poll(long timeNanos) {
        List<Event> events = new ArrayList<>();
        for (Map.Entry<String, Press> entry : held.entrySet()) {
            Press press = entry.getValue();
            if (press.pending && timeNanos - press.timeNanos > slopNanos) {
                press.pending = false;
                events.add(new Event(Kind.FIRE, entry.getKey(), timeNanos));
            }
        }
        return events;
    }

    private Policy policyFor(String button) {
        Policy result = null;
        for (Rule rule : rules) {
            if (rule.buttons().contains(button)) {
                if (rule.policy() == Policy.HOLD) {
                    return Policy.HOLD;
                }
                result = Policy.SPECULATIVE;
            }
        }
        return result;
    }

    private void resolveChords(String button, long timeNanos, List<Event> events) {
        for (Rule rule : rules) {
            if (!rule.buttons().contains(button) || !complete(rule)) {
                continue;
            }
            for (String member : rule.buttons()) {
                Press press = held.get(member);
                if (press.speculative) {
                    events.add(new Event(Kind.CANCEL, member, timeNanos));
                }
                press.pending = false;
                press.speculative = false;
                press.consumed = true;
            }
            events.add(new Event(Kind.FIRE, rule.name(), timeNanos));
            return;
        }
    }

    private boolean complete(Rule rule) {
        long first = Long.MAX_VALUE;
        long last = Long.MIN_VALUE;
        for (String member : rule.buttons()) {
            Press press = held.get(member);
            if (press == null || press.consumed || (!press.pending && !press.speculative)) {
                return false;
            }
            first = Math.min(first, press.timeNanos);
            last = Math.max(last, press.timeNanos);
        }
        return last - first <= slopNanos;
    }
}
