package de.swfdtf.net;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Skill-basiertes Matchmaking auf Grundlage von {@link Glicko2Rating} ({@code #5065}): trennt Warteschlangen nach
 * Region, erzwingt eine maximale Ping-Grenze, erweitert die zulässige Rating-Differenz linear mit der Wartezeit und
 * hält eingereihte Gruppen ({@link Ticket#playerIds()}) atomar im selben Team zusammen.
 *
 * <p>Durch Sortierung nach Rating je Region arbeitet {@link #matchmake(long)} in {@code O(N log N)} und skaliert
 * mühelos auf 10 000 und mehr Spieler. Nicht thread-sicher.</p>
 */
public final class MatchmakingQueue {

    /**
     * Konfiguration einer Matchmaking-Warteschlange.
     *
     * @param teamSize                    Spieleranzahl je Team ({@code >= 1})
     * @param teamCount                   Anzahl Teams pro Match ({@code >= 2})
     * @param initialRatingTolerance      anfängliche maximale Rating-Spanne bei Wartezeit 0 ({@code >= 0})
     * @param toleranceExpansionPerSecond Zuwachs der erlaubten Rating-Spanne pro Sekunde Wartezeit ({@code >= 0})
     * @param maxRatingTolerance          Obergrenze der erlaubten Rating-Spanne ({@code >= initialRatingTolerance})
     * @param maxPingMillis               maximal zulässiger Ping eines Tickets in ms ({@code >= 1})
     */
    public record Config(
            int teamSize,
            int teamCount,
            double initialRatingTolerance,
            double toleranceExpansionPerSecond,
            double maxRatingTolerance,
            int maxPingMillis) {

        /**
         * Validiert alle Konfigurationsparameter.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Config {
            if (teamSize < 1 || teamCount < 2) {
                throw new IllegalArgumentException("teamSize >= 1 und teamCount >= 2 erforderlich");
            }
            if (!Double.isFinite(initialRatingTolerance) || initialRatingTolerance < 0.0) {
                throw new IllegalArgumentException("initialRatingTolerance muss >= 0 sein");
            }
            if (!Double.isFinite(toleranceExpansionPerSecond) || toleranceExpansionPerSecond < 0.0) {
                throw new IllegalArgumentException("toleranceExpansionPerSecond muss >= 0 sein");
            }
            if (!Double.isFinite(maxRatingTolerance) || maxRatingTolerance < initialRatingTolerance) {
                throw new IllegalArgumentException("maxRatingTolerance muss >= initialRatingTolerance sein");
            }
            if (maxPingMillis < 1) {
                throw new IllegalArgumentException("maxPingMillis muss >= 1 sein");
            }
        }

        /**
         * Standardkonfiguration für 1v1: Starttoleranz 50, +15/s bis max. 400, max. Ping 120 ms.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(1, 2, 50.0, 15.0, 400.0, 120);
        }

        /**
         * Konfiguration für Teammatchmaking mit vorgegebener Teamgröße und Teamanzahl.
         *
         * @param teamSize  Spieler je Team
         * @param teamCount Anzahl Teams
         * @return Konfiguration
         */
        public static Config forTeams(int teamSize, int teamCount) {
            return new Config(teamSize, teamCount, 50.0, 15.0, 400.0, 120);
        }
    }

    /**
     * Warteschlangen-Eintrag für einen einzelnen Spieler oder eine geschlossene Party.
     *
     * @param ticketId         eindeutige Ticket-ID
     * @param playerIds        Spieler-IDs dieses Tickets (unveränderlich, {@code 1 .. teamSize})
     * @param rating           Glicko-2-Bewertung des Spielers bzw. Gruppenmittelwert
     * @param region           Regionskennung (z. B. {@code "eu"}, {@code "na"})
     * @param pingMillis       gemessener Ping zur Region in ms ({@code >= 0})
     * @param enqueuedAtMillis Eintrittszeitpunkt in ms
     */
    public record Ticket(
            String ticketId,
            List<Integer> playerIds,
            Glicko2Rating rating,
            String region,
            int pingMillis,
            long enqueuedAtMillis) {

        /**
         * Validiert alle Ticket-Felder und erstellt eine unveränderliche Kopie der Spielerliste.
         *
         * @throws IllegalArgumentException bei ungültigen Angaben
         */
        public Ticket {
            Objects.requireNonNull(ticketId, "ticketId");
            Objects.requireNonNull(playerIds, "playerIds");
            Objects.requireNonNull(rating, "rating");
            Objects.requireNonNull(region, "region");
            if (ticketId.isBlank() || region.isBlank()) {
                throw new IllegalArgumentException("ticketId und region dürfen nicht leer sein");
            }
            if (playerIds.isEmpty()) {
                throw new IllegalArgumentException("playerIds darf nicht leer sein");
            }
            if (pingMillis < 0) {
                throw new IllegalArgumentException("pingMillis muss >= 0 sein");
            }
            playerIds = List.copyOf(playerIds);
        }

        /**
         * Hilfsfabrik für einen Einzelspieler.
         *
         * @param playerId         Spieler-ID
         * @param rating           Bewertung
         * @param region           Region
         * @param pingMillis       Ping in ms
         * @param enqueuedAtMillis Eintrittszeitpunkt in ms
         * @return Solo-Ticket
         */
        public static Ticket solo(int playerId, Glicko2Rating rating, String region,
                int pingMillis, long enqueuedAtMillis) {
            return new Ticket("solo-" + playerId, List.of(playerId), rating, region, pingMillis, enqueuedAtMillis);
        }
    }

    /**
     * Gebildetes Match mit zugewiesenen Teams.
     *
     * @param matchId         fortlaufende Match-ID
     * @param region          Region des Matches
     * @param teams           Liste der Teams (je Team Liste von Spieler-IDs)
     * @param ratingSpread    Rating-Differenz zwischen höchstem und niedrigstem Ticket im Match
     * @param createdAtMillis Erstellungszeitpunkt in ms
     */
    public record Match(
            long matchId,
            String region,
            List<List<Integer>> teams,
            double ratingSpread,
            long createdAtMillis) {
    }

    private final Config config;
    private final Map<String, Ticket> ticketsById = new LinkedHashMap<>();
    private final Set<Integer> queuedPlayers = new HashSet<>();
    private long nextMatchId = 1L;

    /**
     * Erzeugt eine Warteschlange mit Standardkonfiguration.
     */
    public MatchmakingQueue() {
        this(Config.defaults());
    }

    /**
     * Erzeugt eine Warteschlange mit eigener Konfiguration.
     *
     * @param config Konfiguration
     */
    public MatchmakingQueue(Config config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Reiht ein Ticket in die Warteschlange ein.
     *
     * @param ticket einzureihendes Ticket
     * @return {@code true}, wenn akzeptiert; {@code false}, wenn Ping zu hoch, Gruppe zu groß, Ticket-ID doppelt oder
     *         ein Spieler bereits in der Warteschlange steht
     */
    public boolean enqueue(Ticket ticket) {
        Objects.requireNonNull(ticket, "ticket");
        if (ticket.pingMillis() > config.maxPingMillis()) {
            return false;
        }
        if (ticket.playerIds().size() > config.teamSize()) {
            return false;
        }
        if (ticketsById.containsKey(ticket.ticketId())) {
            return false;
        }
        for (int playerId : ticket.playerIds()) {
            if (queuedPlayers.contains(playerId)) {
                return false;
            }
        }
        ticketsById.put(ticket.ticketId(), ticket);
        queuedPlayers.addAll(ticket.playerIds());
        return true;
    }

    /**
     * Entfernt ein Ticket aus der Warteschlange.
     *
     * @param ticketId Ticket-ID
     * @return {@code true}, wenn das Ticket gefunden und entfernt wurde
     */
    public boolean cancel(String ticketId) {
        Ticket removed = ticketsById.remove(ticketId);
        if (removed == null) {
            return false;
        }
        queuedPlayers.removeAll(removed.playerIds());
        return true;
    }

    /**
     * Berechnet die aktuell erlaubte Rating-Spanne eines Tickets auf Basis seiner Wartezeit.
     *
     * @param ticket    Ticket
     * @param nowMillis aktueller Zeitstempel in ms
     * @return zulässige Rating-Differenz
     */
    public double allowedRatingSpread(Ticket ticket, long nowMillis) {
        double waitSeconds = Math.max(0.0, (nowMillis - ticket.enqueuedAtMillis()) * 0.001);
        double expanded = config.initialRatingTolerance() + waitSeconds * config.toleranceExpansionPerSecond();
        return Math.min(config.maxRatingTolerance(), expanded);
    }

    /**
     * Führt einen Matchmaking-Durchlauf zum Zeitpunkt {@code nowMillis} aus und gibt alle gebildeten Matches zurück.
     *
     * @param nowMillis aktueller Zeitstempel in ms
     * @return Liste neu gebildeter Matches
     */
    public List<Match> matchmake(long nowMillis) {
        if (ticketsById.isEmpty()) {
            return List.of();
        }
        Map<String, List<Ticket>> byRegion = new LinkedHashMap<>();
        for (Ticket t : ticketsById.values()) {
            byRegion.computeIfAbsent(t.region(), ignored -> new ArrayList<>()).add(t);
        }

        List<Match> formed = new ArrayList<>();
        Comparator<Ticket> byRating = Comparator
                .comparingDouble((Ticket t) -> t.rating().rating())
                .thenComparingLong(Ticket::enqueuedAtMillis)
                .thenComparing(Ticket::ticketId);

        for (Map.Entry<String, List<Ticket>> entry : byRegion.entrySet()) {
            String region = entry.getKey();
            List<Ticket> pool = entry.getValue();
            pool.sort(byRating);
            matchRegionPool(region, pool, nowMillis, formed);
        }
        return formed;
    }

    /**
     * Anzahl aktuell wartender Tickets.
     *
     * @return Ticketanzahl
     */
    public int ticketCount() {
        return ticketsById.size();
    }

    /**
     * Anzahl aktuell wartender Spieler über alle Tickets.
     *
     * @return Spieleranzahl
     */
    public int queuedPlayerCount() {
        return queuedPlayers.size();
    }

    /**
     * Aktive Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    private void matchRegionPool(String region, List<Ticket> pool, long nowMillis, List<Match> out) {
        int n = pool.size();
        boolean[] used = new boolean[n];
        int teamSize = config.teamSize();
        int teamCount = config.teamCount();
        int totalNeeded = teamSize * teamCount;

        for (int i = 0; i < n; i++) {
            if (used[i]) {
                continue;
            }
            Ticket anchor = pool.get(i);
            double minRating = anchor.rating().rating();
            double maxRating = minRating;
            double allowedSpread = allowedRatingSpread(anchor, nowMillis);

            List<List<Integer>> teams = new ArrayList<>(teamCount);
            int[] teamSlots = new int[teamCount];
            for (int t = 0; t < teamCount; t++) {
                teams.add(new ArrayList<>(teamSize));
                teamSlots[t] = teamSize;
            }
            List<Integer> chosenIndices = new ArrayList<>();
            int packedPlayers = 0;

            if (!placeIntoTeam(anchor, teams, teamSlots)) {
                continue;
            }
            chosenIndices.add(i);
            packedPlayers += anchor.playerIds().size();

            for (int j = i + 1; j < n && packedPlayers < totalNeeded; j++) {
                if (used[j]) {
                    continue;
                }
                Ticket candidate = pool.get(j);
                double candRating = candidate.rating().rating();
                double candidateAllowed = Math.min(allowedSpread, allowedRatingSpread(candidate, nowMillis));
                double nextSpread = Math.max(maxRating, candRating) - Math.min(minRating, candRating);
                if (nextSpread > candidateAllowed) {
                    // Da pool nach Rating aufsteigend sortiert ist, überschreiten spätere Tickets erst recht.
                    if (candRating - minRating > allowedSpread) {
                        break;
                    }
                    continue;
                }
                if (placeIntoTeam(candidate, teams, teamSlots)) {
                    chosenIndices.add(j);
                    packedPlayers += candidate.playerIds().size();
                    maxRating = Math.max(maxRating, candRating);
                    allowedSpread = candidateAllowed;
                }
            }

            if (packedPlayers == totalNeeded) {
                for (int idx : chosenIndices) {
                    used[idx] = true;
                    Ticket t = pool.get(idx);
                    ticketsById.remove(t.ticketId());
                    queuedPlayers.removeAll(t.playerIds());
                }
                List<List<Integer>> immutableTeams = new ArrayList<>(teamCount);
                for (List<Integer> team : teams) {
                    immutableTeams.add(List.copyOf(team));
                }
                out.add(new Match(nextMatchId++, region, List.copyOf(immutableTeams),
                        maxRating - minRating, nowMillis));
            }
        }
    }

    private static boolean placeIntoTeam(Ticket ticket, List<List<Integer>> teams, int[] teamSlots) {
        int size = ticket.playerIds().size();
        // Best-Fit: bevorzugt das Team mit der kleinsten ausreichenden Restkapazität, um Gruppen nicht zu blockieren.
        int bestTeam = -1;
        int bestRemaining = Integer.MAX_VALUE;
        for (int t = 0; t < teamSlots.length; t++) {
            if (teamSlots[t] >= size && teamSlots[t] < bestRemaining) {
                bestRemaining = teamSlots[t];
                bestTeam = t;
            }
        }
        if (bestTeam < 0) {
            return false;
        }
        teams.get(bestTeam).addAll(ticket.playerIds());
        teamSlots[bestTeam] -= size;
        return true;
    }
}
