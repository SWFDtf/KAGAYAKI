package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Wissen eines Trupps ohne Allwissenheit ({@code #4474}): Meldungen erreichen nur, wer in Rufweite steht oder Funk
 * hat, und erst nach einer Verzögerung.
 */
public final class SquadKnowledge {

    /**
     * Was ein Mitglied weiß.
     *
     * @param x      Ort
     * @param z      Ort
     * @param seenAt Zeitpunkt der Beobachtung
     */
    public record Sighting(double x, double z, double seenAt) {
    }

    private static final class Member {
        double x;
        double z;
        boolean radio;
        Sighting known;
    }

    private record Message(int to, Sighting sighting, double arrival) {
    }

    private final double shoutRange;
    private final double shoutDelay;
    private final double radioDelay;
    private final Map<Integer, Member> members = new HashMap<>();
    private final List<Message> inFlight = new ArrayList<>();

    /**
     * Regeln der Weitergabe.
     *
     * @param shoutRange Rufweite in Metern
     * @param shoutDelay Verzögerung eines Rufs in Sekunden
     * @param radioDelay Verzögerung eines Funkspruchs in Sekunden
     */
    public SquadKnowledge(double shoutRange, double shoutDelay, double radioDelay) {
        this.shoutRange = shoutRange;
        this.shoutDelay = shoutDelay;
        this.radioDelay = radioDelay;
    }

    /**
     * Fügt ein Mitglied hinzu oder versetzt es.
     *
     * @param id    Kennung
     * @param x     Ort
     * @param z     Ort
     * @param radio hat Funk
     */
    public void place(int id, double x, double z, boolean radio) {
        Member m = members.computeIfAbsent(id, k -> new Member());
        m.x = x;
        m.z = z;
        m.radio = radio;
    }

    /**
     * Entfernt ein ausgeschaltetes Mitglied; es meldet nichts mehr.
     *
     * @param id Kennung
     */
    public void remove(int id) {
        members.remove(id);
    }

    /**
     * Ein Mitglied beobachtet ein Ziel (oder findet eine Leiche) und meldet es.
     *
     * @param observer Beobachter
     * @param x        Ort
     * @param z        Ort
     * @param now      Zeit in Sekunden
     */
    public void report(int observer, double x, double z, double now) {
        Member from = members.get(observer);
        if (from == null) {
            return;
        }
        Sighting sighting = new Sighting(x, z, now);
        from.known = sighting;
        for (Map.Entry<Integer, Member> e : members.entrySet()) {
            Member to = e.getValue();
            if (to == from) {
                continue;
            }
            if (Math.hypot(to.x - from.x, to.z - from.z) <= shoutRange) {
                inFlight.add(new Message(e.getKey(), sighting, now + shoutDelay));
            } else if (from.radio && to.radio) {
                inFlight.add(new Message(e.getKey(), sighting, now + radioDelay));
            }
        }
    }

    /**
     * Stellt fällige Meldungen zu.
     *
     * @param now Zeit in Sekunden
     */
    public void update(double now) {
        inFlight.removeIf(message -> {
            if (message.arrival() > now) {
                return false;
            }
            Member to = members.get(message.to());
            if (to != null && (to.known == null || to.known.seenAt() < message.sighting().seenAt())) {
                to.known = message.sighting();
            }
            return true;
        });
    }

    /**
     * Neuestes Wissen eines Mitglieds.
     *
     * @param id Kennung
     * @return Sichtung
     */
    public Optional<Sighting> knowledge(int id) {
        Member m = members.get(id);
        return m == null ? Optional.empty() : Optional.ofNullable(m.known);
    }
}
