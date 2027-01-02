package de.swfdtf.net;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Host-Migration ohne Spielabbruch ({@code #5071}): erkennt den Ausfall des aktuellen Hosts per Heartbeat-Timeout,
 * wählt per vollständig deterministischer Regel (dienstältester verbundener Peer, Tie-Break niedrigste RTT, dann
 * niedrigste Peer-ID) ohne zentrale Koordination denselben neuen Host und überträgt den letzten bestätigten
 * Spielzustand an alle verbleibenden Spieler.
 *
 * <p>Nicht thread-sicher; arbeitet mit expliziter virtueller Zeit {@code nowMillis}.</p>
 */
public final class HostMigrator {

    /**
     * Lebenszyklus-Phase einer Host-Migration.
     */
    public enum Phase {
        /** Aktiver Host liefert regelmäßig Heartbeats. */
        ACTIVE,
        /** Ausfall erkannt, deterministische Wahl des neuen Hosts. */
        ELECTING,
        /** Übertragung des letzten bestätigten Zustands an alle verbleibenden Peers. */
        TRANSFERRING,
        /** Neuer Host hat übernommen und die Session läuft weiter. */
        MIGRATED,
        /** Migration gescheitert (kein Kandidat oder Übertragung fehlgeschlagen). */
        FAILED
    }

    /**
     * Zeitkonfiguration für Ausfallerkennung und Zustandsübertragung.
     *
     * @param hostTimeoutMillis     Ausbleibezeit eines Host-Heartbeats bis zur Migration in ms ({@code >= 1})
     * @param transferTimeoutMillis maximale Dauer der Zustandsübertragung in ms ({@code >= 1})
     */
    public record Config(long hostTimeoutMillis, long transferTimeoutMillis) {

        /**
         * Validiert die Zeitgrenzen.
         *
         * @throws IllegalArgumentException bei nicht positiven Werten
         */
        public Config {
            if (hostTimeoutMillis < 1L || transferTimeoutMillis < 1L) {
                throw new IllegalArgumentException("Timeout-Werte müssen positiv sein");
            }
        }

        /**
         * Standardkonfiguration: 1500 ms Host-Timeout, 1000 ms Übertragungslimit (zusammen unter 3 s).
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(1_500L, 1_000L);
        }
    }

    /**
     * Metadaten eines Teilnehmers für die deterministische Host-Wahl.
     *
     * @param peerId         eindeutige Peer-ID
     * @param joinedAtMillis Beitrittszeitpunkt in ms (niedriger = dienstälter)
     * @param rttMillis      geschätzte Latenz in ms
     * @param connected      aktueller Verbindungsstatus
     */
    public record PeerCandidate(int peerId, long joinedAtMillis, int rttMillis, boolean connected) {
    }

    /**
     * Letzter bestätigter Spielzustand, den der neue Host an alle Peers verteilt.
     *
     * @param tick          bestätigter Simulations-Tick
     * @param snapshotBytes serialisierte Zustandsdaten
     * @param stateHash     64-Bit-Prüfsumme des Zustands
     */
    public record ConfirmedState(long tick, byte[] snapshotBytes, long stateHash) {

        /**
         * Erstellt eine defensive Kopie der Snapshot-Bytes.
         */
        public ConfirmedState {
            Objects.requireNonNull(snapshotBytes, "snapshotBytes");
            snapshotBytes = snapshotBytes.clone();
        }
    }

    /**
     * Ergebnis eines Migrationsversuchs.
     *
     * @param succeeded      {@code true}, wenn die Session unter dem neuen Host fortgesetzt wird
     * @param oldHostId      ausgefallener Host
     * @param newHostId      gewählter neuer Host ({@code -1} bei Fehlschlag)
     * @param resumedTick    Tick des übertragenen bestätigten Zustands ({@code -1} ohne Zustand)
     * @param durationMillis Gesamtdauer vom letzten Host-Heartbeat bis zur Wiederaufnahme in ms
     * @param activePeers    Menge aller fortsetzenden Peers inklusive neuem Host
     */
    public record MigrationResult(
            boolean succeeded,
            int oldHostId,
            int newHostId,
            long resumedTick,
            long durationMillis,
            Set<Integer> activePeers) {
    }

    /**
     * Übertragungskanal für den bestätigten Zustand während einer Migration.
     */
    @FunctionalInterface
    public interface StateTransferChannel {

        /**
         * Überträgt {@code state} vom neuen Host an {@code targetPeerId} und liefert die Übertragungsdauer in ms
         * oder einen negativen Wert bei Fehler.
         *
         * @param newHostId    gewählter neuer Host
         * @param targetPeerId Ziel-Peer
         * @param state        zu übertragender bestätigter Zustand
         * @return Übertragungsdauer in ms ({@code >= 0}) oder {@code < 0} bei Fehlschlag
         */
        long transferTo(int newHostId, int targetPeerId, ConfirmedState state);
    }

    private static final Comparator<PeerCandidate> ELECTION_ORDER = Comparator
            .comparingLong(PeerCandidate::joinedAtMillis)
            .thenComparingInt(PeerCandidate::rttMillis)
            .thenComparingInt(PeerCandidate::peerId);

    private final Config config;
    private final Map<Integer, PeerCandidate> peers = new LinkedHashMap<>();
    private int currentHostId;
    private long lastHostHeartbeatMillis;
    private ConfirmedState lastConfirmedState;
    private Phase phase = Phase.ACTIVE;
    private long migrationsCompleted;

    /**
     * Erzeugt einen Host-Migrator mit Standardkonfiguration.
     *
     * @param initialHostId     anfänglicher Host
     * @param initialTimeMillis Startzeitpunkt in ms
     */
    public HostMigrator(int initialHostId, long initialTimeMillis) {
        this(initialHostId, initialTimeMillis, Config.defaults());
    }

    /**
     * Erzeugt einen Host-Migrator mit eigener Konfiguration.
     *
     * @param initialHostId     anfänglicher Host
     * @param initialTimeMillis Startzeitpunkt in ms
     * @param config            Konfiguration
     */
    public HostMigrator(int initialHostId, long initialTimeMillis, Config config) {
        this.config = Objects.requireNonNull(config, "config");
        this.currentHostId = initialHostId;
        this.lastHostHeartbeatMillis = initialTimeMillis;
    }

    /**
     * Deterministische Host-Wahl über eine beliebige Kandidatenmenge: wählt unabhängig von der Reihenfolge stets
     * den dienstältesten verbundenen Peer (Tie-Break: niedrigste RTT, dann niedrigste Peer-ID).
     *
     * @param candidates   verfügbare Peers
     * @param failedHostId auszuschließender ausgefallener Host
     * @return gewählte Peer-ID oder {@code -1}, falls kein verbundener Kandidat existiert
     */
    public static int electHost(Collection<PeerCandidate> candidates, int failedHostId) {
        Objects.requireNonNull(candidates, "candidates");
        PeerCandidate best = null;
        for (PeerCandidate candidate : candidates) {
            if (candidate == null || !candidate.connected() || candidate.peerId() == failedHostId) {
                continue;
            }
            if (best == null || ELECTION_ORDER.compare(candidate, best) < 0) {
                best = candidate;
            }
        }
        return best != null ? best.peerId() : -1;
    }

    /**
     * Registriert oder aktualisiert einen Teilnehmer.
     *
     * @param candidate Teilnehmerdaten
     */
    public void registerPeer(PeerCandidate candidate) {
        Objects.requireNonNull(candidate, "candidate");
        peers.put(candidate.peerId(), candidate);
    }

    /**
     * Entfernt einen Teilnehmer.
     *
     * @param peerId Peer-ID
     */
    public void removePeer(int peerId) {
        peers.remove(peerId);
    }

    /**
     * Verbucht ein Lebenszeichen des aktuellen Hosts.
     *
     * @param nowMillis aktueller Zeitpunkt in ms
     */
    public void onHostHeartbeat(long nowMillis) {
        if (nowMillis > lastHostHeartbeatMillis) {
            lastHostHeartbeatMillis = nowMillis;
        }
        phase = Phase.ACTIVE;
    }

    /**
     * Speichert den zuletzt bestätigten Spielzustand für eine eventuelle Host-Migration.
     *
     * @param tick          Simulations-Tick
     * @param snapshotBytes Zustands-Bytes
     * @param stateHash     64-Bit-Zustands-Hash
     */
    public void recordConfirmedState(long tick, byte[] snapshotBytes, long stateHash) {
        this.lastConfirmedState = new ConfirmedState(tick, snapshotBytes, stateHash);
    }

    /**
     * Prüft, ob der aktuelle Host zum Zeitpunkt {@code nowMillis} das Heartbeat-Timeout überschritten hat.
     *
     * @param nowMillis aktueller Zeitpunkt in ms
     * @return {@code true}, wenn ein Host-Ausfall vorliegt
     */
    public boolean isHostTimedOut(long nowMillis) {
        return nowMillis - lastHostHeartbeatMillis >= config.hostTimeoutMillis();
    }

    /**
     * Prüft auf Host-Ausfall und führt bei Timeout die deterministische Neuwahl samt Zustandsübertragung an alle
     * verbleibenden verbundenen Spieler durch.
     *
     * @param nowMillis aktueller Zeitpunkt in ms
     * @param transfer  Übertragungskanal für den bestätigten Zustand
     * @return Migrationsergebnis ({@code succeeded == false}, wenn kein Timeout vorlag oder Migration scheiterte)
     */
    public MigrationResult checkAndMigrate(long nowMillis, StateTransferChannel transfer) {
        Objects.requireNonNull(transfer, "transfer");
        if (!isHostTimedOut(nowMillis)) {
            return new MigrationResult(false, currentHostId, currentHostId,
                    lastConfirmedState != null ? lastConfirmedState.tick() : -1L, 0L, connectedPeerIds());
        }

        int oldHost = currentHostId;
        long detectionMillis = nowMillis - lastHostHeartbeatMillis;
        phase = Phase.ELECTING;
        int newHost = electHost(peers.values(), oldHost);
        if (newHost < 0 || lastConfirmedState == null) {
            phase = Phase.FAILED;
            return new MigrationResult(false, oldHost, -1, -1L, detectionMillis, Set.of());
        }

        peers.remove(oldHost);
        phase = Phase.TRANSFERRING;
        Set<Integer> survivors = new LinkedHashSet<>();
        survivors.add(newHost);

        long maxTransferMillis = 0L;
        for (PeerCandidate candidate : peers.values()) {
            if (!candidate.connected()) {
                continue;
            }
            int targetId = candidate.peerId();
            if (targetId == newHost) {
                continue;
            }
            long took = transfer.transferTo(newHost, targetId, lastConfirmedState);
            if (took < 0L || took > config.transferTimeoutMillis()) {
                phase = Phase.FAILED;
                return new MigrationResult(false, oldHost, newHost, lastConfirmedState.tick(),
                        detectionMillis + Math.max(0L, took), Set.copyOf(survivors));
            }
            maxTransferMillis = Math.max(maxTransferMillis, took);
            survivors.add(targetId);
        }

        currentHostId = newHost;
        long resumedAt = nowMillis + maxTransferMillis;
        lastHostHeartbeatMillis = resumedAt;
        phase = Phase.MIGRATED;
        migrationsCompleted++;
        return new MigrationResult(true, oldHost, newHost, lastConfirmedState.tick(),
                detectionMillis + maxTransferMillis, Set.copyOf(survivors));
    }

    /**
     * Aktuelle Host-Peer-ID.
     *
     * @return Host-ID
     */
    public int currentHostId() {
        return currentHostId;
    }

    /**
     * Aktuelle Migrationsphase.
     *
     * @return Phase
     */
    public Phase phase() {
        return phase;
    }

    /**
     * Anzahl erfolgreich abgeschlossener Host-Migrationen.
     *
     * @return Zähler
     */
    public long migrationsCompleted() {
        return migrationsCompleted;
    }

    /**
     * Zuletzt bestätigter Spielzustand oder {@code null}.
     *
     * @return bestätigter Zustand
     */
    public ConfirmedState lastConfirmedState() {
        return lastConfirmedState;
    }

    /**
     * Aktive Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    private Set<Integer> connectedPeerIds() {
        Set<Integer> out = new LinkedHashSet<>();
        for (PeerCandidate p : peers.values()) {
            if (p.connected()) {
                out.add(p.peerId());
            }
        }
        return Set.copyOf(out);
    }
}
