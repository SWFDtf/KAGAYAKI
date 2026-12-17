package de.swfdtf.liveops;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Zeitgesteuerter Ereigniskalender ({@code #5841}). Ein Ereignis ist im halboffenen Intervall
 * {@code [Start, Ende)} aktiv; maßgeblich ist allein die {@link VerifiedClock}. Ohne verifizierte Zeit ist nichts
 * freigeschaltet.
 */
public final class LiveEventSchedule {

    private final VerifiedClock clock;
    private final List<Event> events;

    /**
     * Erzeugt den Kalender.
     *
     * @param clock verifizierte Uhr
     * @param events geplante Ereignisse
     * @throws IllegalArgumentException bei doppelter ID
     */
    public LiveEventSchedule(VerifiedClock clock, List<Event> events) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.events = List.copyOf(events);
        if (this.events.stream().map(Event::id).distinct().count() != this.events.size()) {
            throw new IllegalArgumentException("Ereignis-IDs müssen eindeutig sein");
        }
    }

    /**
     * Zeitlich begrenzter Inhalt.
     *
     * @param id Ereignis-ID
     * @param start Ortszeit des Beginns (einschließlich)
     * @param end Ortszeit des Endes (ausschließlich)
     * @param zone Zeitzone von Beginn und Ende
     */
    public record Event(String id, LocalDateTime start, LocalDateTime end, ZoneId zone) {

        /**
         * Prüft die Angaben.
         *
         * @throws IllegalArgumentException wenn das Ende nicht nach dem Beginn liegt
         */
        public Event {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(zone, "zone");
            if (!end.atZone(zone).toInstant().isAfter(start.atZone(zone).toInstant())) {
                throw new IllegalArgumentException("Ende liegt nicht nach dem Beginn: " + id);
            }
        }

        /**
         * Prüft, ob das Ereignis zu einem Zeitpunkt läuft.
         *
         * @param now Zeitpunkt
         * @return {@code true} in {@code [Start, Ende)}
         */
        public boolean isActiveAt(Instant now) {
            return !now.isBefore(start.atZone(zone).toInstant()) && now.isBefore(end.atZone(zone).toInstant());
        }
    }

    /**
     * Aktive Ereignisse.
     *
     * @return Ereignisse in Planungsreihenfolge; leer ohne verifizierte Zeit
     */
    public List<Event> activeEvents() {
        Optional<Instant> now = clock.now();
        return now.isEmpty() ? List.of() : events.stream().filter(e -> e.isActiveAt(now.get())).toList();
    }

    /**
     * Prüft, ob ein Ereignis aktiv ist.
     *
     * @param id Ereignis-ID
     * @return {@code true}, wenn aktiv
     */
    public boolean isActive(String id) {
        return activeEvents().stream().anyMatch(e -> e.id().equals(id));
    }
}
