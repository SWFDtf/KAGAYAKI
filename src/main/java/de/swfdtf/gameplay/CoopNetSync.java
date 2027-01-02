package de.swfdtf.gameplay;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Client-Side-Prediction und State-Snapshot-Interpolation für Online-Co-op ({@code #3066},
 * {@code COOP_LOCAL_ONLINE}): Clients senden Spieler-Eingaben mit fortlaufenden Sequenznummern an den
 * autoritativen Host, prädizieren die eigene Bewegung lokal und gleichen eintreffende Host-Snapshots über
 * Eingabe-Replay sowie gleitende Fehler-Interpolation aus. Fremde Mitspieler werden zeitverzögert zwischen
 * empfangenen Snapshots interpoliert, sodass auch bei simuliertem Paketverzug (z. B. 80 ms) und Paketverlust
 * (z. B. 2 %) keine unauflösbaren Positionssprünge entstehen.
 */
public final class CoopNetSync {

    /**
     * Sequenzierter Eingabebefehl eines Clients an den Host.
     *
     * @param sequence eindeutige monoton steigende Sequenznummer ({@code >= 1})
     * @param playerId Spieler-ID
     * @param moveX    Bewegung X ({@code -1..1})
     * @param moveY    Bewegung Y ({@code -1..1})
     * @param dt       Simulationsschritt in Sekunden ({@code > 0})
     */
    public record InputCommand(int sequence, int playerId, double moveX, double moveY, double dt) {
        /** Prüft die Eingabewerte. */
        public InputCommand {
            if (sequence < 1 || !(dt > 0.0)) {
                throw new IllegalArgumentException("Ungültiges InputCommand: seq=" + sequence + ", dt=" + dt);
            }
        }
    }

    /**
     * Autoritativer Zustand eines einzelnen Spielers in einem Snapshot.
     *
     * @param playerId         Spieler-ID
     * @param x                autoritative Welt-X-Koordinate
     * @param y                autoritative Welt-Y-Koordinate
     * @param lastProcessedSeq letzte vom Host verarbeitete Eingabesequenz dieses Spielers
     */
    public record PlayerState(int playerId, double x, double y, int lastProcessedSeq) {
    }

    /**
     * Autoritativer Welt-Snapshot des Hosts.
     *
     * @param serverTick    fortlaufender Server-Tick
     * @param serverTimeSec Server-Simulationszeit in Sekunden
     * @param players       Zustände aller Spieler
     */
    public record WorldSnapshot(int serverTick, double serverTimeSec, Map<Integer, PlayerState> players) {
        /** Kopiert die Spieler-Map unveränderlich. */
        public WorldSnapshot {
            players = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(players, "players")));
        }
    }

    /**
     * Netzwerk-Simulationsprofil für Latenz, Jitter und Paketverlust.
     *
     * @param oneWayLatencyMs Einweg-Paketverzug in Millisekunden ({@code >= 0})
     * @param jitterMs        maximale symmetrische Jitter-Streuung in Millisekunden ({@code >= 0})
     * @param packetLossRate  Paketverlust-Wahrscheinlichkeit in {@code [0.0, 1.0)}
     * @param seed            deterministischer PRNG-Seed
     */
    public record NetworkProfile(double oneWayLatencyMs, double jitterMs, double packetLossRate, long seed) {
        /** Prüft das Profil. */
        public NetworkProfile {
            if (!Double.isFinite(oneWayLatencyMs) || oneWayLatencyMs < 0.0
                    || !Double.isFinite(jitterMs) || jitterMs < 0.0
                    || !Double.isFinite(packetLossRate) || packetLossRate < 0.0 || packetLossRate >= 1.0) {
                throw new IllegalArgumentException("Ungültiges NetworkProfile");
            }
        }
    }

    /**
     * 2D-Position eines Spielers.
     *
     * @param x Welt-X
     * @param y Welt-Y
     */
    public record Position(double x, double y) {
    }

    /**
     * Deterministisch simulierter Netzwerkkanal mit Verzögerung, Jitter und Paketverlust.
     *
     * @param <T> Pakettyp
     */
    public static final class SimulatedNetworkLink<T> {

        private record Envelope<T>(double deliverAtSec, long order, T payload) {
        }

        private final NetworkProfile profile;
        private final SeededRandom random;
        private final List<Envelope<T>> inFlight = new ArrayList<>();
        private long sendSeq;
        private int sentCount;
        private int droppedCount;

        /**
         * Erzeugt einen Kanal mit dem angegebenen Netzwerkprofil.
         *
         * @param profile Netzwerkprofil
         */
        public SimulatedNetworkLink(NetworkProfile profile) {
            this.profile = Objects.requireNonNull(profile, "profile");
            this.random = SeededRandom.derive(profile.seed(), "coop-net-link");
        }

        /**
         * Sendet ein Paket zum aktuellen Zeitpunkt {@code nowSec}.
         *
         * @param payload Paketnutzlast
         * @param nowSec  aktuelle Simulationszeit in Sekunden
         */
        public void send(T payload, double nowSec) {
            sentCount++;
            double roll = (random.nextInt(1_000_000)) / 1_000_000.0;
            if (roll < profile.packetLossRate()) {
                droppedCount++;
                return;
            }
            double jitterFactor = ((random.nextInt(2001)) - 1000) / 1000.0;
            double delayMs = Math.max(0.0, profile.oneWayLatencyMs() + jitterFactor * profile.jitterMs());
            inFlight.add(new Envelope<>(nowSec + delayMs / 1000.0, sendSeq++, payload));
        }

        /**
         * Liefert alle bis {@code nowSec} eingetroffenen Pakete in Ankunftsreihenfolge.
         *
         * @param nowSec aktuelle Simulationszeit in Sekunden
         * @return zugestellte Pakete
         */
        public List<T> poll(double nowSec) {
            List<Envelope<T>> ready = new ArrayList<>();
            Iterator<Envelope<T>> it = inFlight.iterator();
            while (it.hasNext()) {
                Envelope<T> env = it.next();
                if (env.deliverAtSec() <= nowSec + 1e-9) {
                    ready.add(env);
                    it.remove();
                }
            }
            ready.sort((a, b) -> {
                int cmp = Double.compare(a.deliverAtSec(), b.deliverAtSec());
                return cmp != 0 ? cmp : Long.compare(a.order(), b.order());
            });
            List<T> out = new ArrayList<>(ready.size());
            for (Envelope<T> env : ready) {
                out.add(env.payload());
            }
            return out;
        }

        /**
         * Anzahl gesendeter Pakete.
         *
         * @return gesendete Pakete
         */
        public int sentCount() {
            return sentCount;
        }

        /**
         * Anzahl verworfener Pakete (Packet-Loss).
         *
         * @return verworfene Pakete
         */
        public int droppedCount() {
            return droppedCount;
        }
    }

    /**
     * Autoritativer Host, der sequenzierte Eingaben verarbeitet und Snapshots ausgibt.
     */
    public static final class AuthoritativeHost {

        private static final class MutablePlayer {
            private double x;
            private double y;
            private int lastSeq;
        }

        private final double speed;
        private final double minX;
        private final double maxX;
        private final double minY;
        private final double maxY;
        private final Map<Integer, MutablePlayer> players = new LinkedHashMap<>();
        private int serverTick;

        /**
         * Erzeugt den Host mit Bewegungsgeschwindigkeit und Arena-Grenzen.
         *
         * @param speed Geschwindigkeit in Pixel/Sekunde ({@code > 0})
         * @param minX  linke Grenze
         * @param maxX  rechte Grenze
         * @param minY  obere Grenze
         * @param maxY  untere Grenze
         */
        public AuthoritativeHost(double speed, double minX, double maxX, double minY, double maxY) {
            if (!(speed > 0.0) || maxX < minX || maxY < minY) {
                throw new IllegalArgumentException("Ungültige Host-Parameter");
            }
            this.speed = speed;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
        }

        /**
         * Registriert einen Spieler an seiner Startposition.
         *
         * @param playerId Spieler-ID
         * @param startX   Start-X
         * @param startY   Start-Y
         */
        public void registerPlayer(int playerId, double startX, double startY) {
            MutablePlayer state = new MutablePlayer();
            state.x = Math.clamp(startX, minX, maxX);
            state.y = Math.clamp(startY, minY, maxY);
            players.put(playerId, state);
        }

        /**
         * Wendet einen sequenzierten Eingabebefehl an (veraltete oder doppelte Sequenzen werden verworfen).
         *
         * @param command Eingabebefehl
         * @return {@code true}, wenn die Eingabe angewendet wurde
         */
        public boolean receiveInput(InputCommand command) {
            Objects.requireNonNull(command, "command");
            MutablePlayer state = players.get(command.playerId());
            if (state == null || command.sequence() <= state.lastSeq) {
                return false;
            }
            state.x = Math.clamp(state.x + command.moveX() * speed * command.dt(), minX, maxX);
            state.y = Math.clamp(state.y + command.moveY() * speed * command.dt(), minY, maxY);
            state.lastSeq = command.sequence();
            return true;
        }

        /**
         * Erzeugt einen neuen autoritativen {@link WorldSnapshot}.
         *
         * @param serverTimeSec aktuelle Serverzeit in Sekunden
         * @return Welt-Snapshot
         */
        public WorldSnapshot createSnapshot(double serverTimeSec) {
            serverTick++;
            Map<Integer, PlayerState> map = new LinkedHashMap<>();
            for (Map.Entry<Integer, MutablePlayer> entry : players.entrySet()) {
                MutablePlayer p = entry.getValue();
                map.put(entry.getKey(), new PlayerState(entry.getKey(), p.x, p.y, p.lastSeq));
            }
            return new WorldSnapshot(serverTick, serverTimeSec, map);
        }

        /**
         * Liefert die autoritative Position eines Spielers.
         *
         * @param playerId Spieler-ID
         * @return Position
         */
        public Position position(int playerId) {
            MutablePlayer p = players.get(playerId);
            if (p == null) {
                throw new IllegalArgumentException("Unbekannter Spieler: " + playerId);
            }
            return new Position(p.x, p.y);
        }
    }

    /**
     * Prädiktiver Client mit Eingabe-Puffer, Server-Reconciliation, gleitender Fehlerkorrektur und
     * Snapshot-Interpolation für Mitspieler.
     */
    public static final class PredictedClient {

        private final int localPlayerId;
        private final double speed;
        private final double minX;
        private final double maxX;
        private final double minY;
        private final double maxY;
        private final double smoothingRate;
        private final double remoteInterpolationDelaySec;
        private final Deque<InputCommand> pendingInputs = new ArrayDeque<>();
        private final Deque<WorldSnapshot> snapshotBuffer = new ArrayDeque<>();

        private int nextSequence = 1;
        private int lastSnapshotTick;
        private int snapshotsApplied;
        private double predictedX;
        private double predictedY;
        private double correctionOffsetX;
        private double correctionOffsetY;
        private double renderedX;
        private double renderedY;
        private double maxFrameDelta;

        /**
         * Erzeugt einen prädiktiven Client.
         *
         * @param localPlayerId               lokale Spieler-ID
         * @param startX                      Start-X
         * @param startY                      Start-Y
         * @param speed                       Geschwindigkeit in Pixel/Sekunde
         * @param minX                        linke Grenze
         * @param maxX                        rechte Grenze
         * @param minY                        obere Grenze
         * @param maxY                        untere Grenze
         * @param smoothingRate               Korrektur-Abklingrate in {@code 1/s} (z. B. {@code 10.0})
         * @param remoteInterpolationDelaySec Interpolationsverzögerung für Mitspieler in Sekunden
         */
        public PredictedClient(
                int localPlayerId,
                double startX,
                double startY,
                double speed,
                double minX,
                double maxX,
                double minY,
                double maxY,
                double smoothingRate,
                double remoteInterpolationDelaySec
        ) {
            this.localPlayerId = localPlayerId;
            this.speed = speed;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.smoothingRate = Math.max(0.5, smoothingRate);
            this.remoteInterpolationDelaySec = Math.max(0.0, remoteInterpolationDelaySec);
            this.predictedX = Math.clamp(startX, minX, maxX);
            this.predictedY = Math.clamp(startY, minY, maxY);
            this.renderedX = this.predictedX;
            this.renderedY = this.predictedY;
        }

        /**
         * Erzeugt ein sequenziertes Eingabepaket, prädiziert den lokalen Schritt und glättet verbliebene
         * Korrektur-Offsets ohne abrupte Sprünge.
         *
         * @param moveX Bewegung X
         * @param moveY Bewegung Y
         * @param dt    Zeitschritt in Sekunden
         * @return zu sendendes {@link InputCommand}
         */
        public InputCommand sampleAndPredict(double moveX, double moveY, double dt) {
            double prevRenderedX = renderedX;
            double prevRenderedY = renderedY;

            InputCommand cmd = new InputCommand(nextSequence++, localPlayerId, moveX, moveY, dt);
            pendingInputs.addLast(cmd);
            while (pendingInputs.size() > 256) {
                pendingInputs.removeFirst();
            }

            predictedX = Math.clamp(predictedX + moveX * speed * dt, minX, maxX);
            predictedY = Math.clamp(predictedY + moveY * speed * dt, minY, maxY);

            double decay = Math.exp(-smoothingRate * dt);
            correctionOffsetX *= decay;
            correctionOffsetY *= decay;
            if (Math.hypot(correctionOffsetX, correctionOffsetY) < 1e-4) {
                correctionOffsetX = 0.0;
                correctionOffsetY = 0.0;
            }

            renderedX = Math.clamp(predictedX + correctionOffsetX, minX, maxX);
            renderedY = Math.clamp(predictedY + correctionOffsetY, minY, maxY);

            double frameDelta = Math.hypot(renderedX - prevRenderedX, renderedY - prevRenderedY);
            if (frameDelta > maxFrameDelta) {
                maxFrameDelta = frameDelta;
            }
            return cmd;
        }

        /**
         * Wendet einen empfangenen Host-Snapshot an: führt Reconciliation über nicht bestätigte Eingaben aus und
         * überführt Abweichungen stetig in den Korrektur-Offset (kein abruptes Springen der Darstellung).
         *
         * @param snapshot empfangener Snapshot
         */
        public void onSnapshot(WorldSnapshot snapshot) {
            Objects.requireNonNull(snapshot, "snapshot");
            if (snapshot.serverTick() <= lastSnapshotTick) {
                return;
            }
            lastSnapshotTick = snapshot.serverTick();
            snapshotsApplied++;
            snapshotBuffer.addLast(snapshot);
            while (snapshotBuffer.size() > 32) {
                snapshotBuffer.removeFirst();
            }

            PlayerState auth = snapshot.players().get(localPlayerId);
            if (auth == null) {
                return;
            }

            while (!pendingInputs.isEmpty() && pendingInputs.peekFirst().sequence() <= auth.lastProcessedSeq()) {
                pendingInputs.removeFirst();
            }

            double reconciledX = auth.x();
            double reconciledY = auth.y();
            for (InputCommand unacked : pendingInputs) {
                reconciledX = Math.clamp(reconciledX + unacked.moveX() * speed * unacked.dt(), minX, maxX);
                reconciledY = Math.clamp(reconciledY + unacked.moveY() * speed * unacked.dt(), minY, maxY);
            }

            double prevRenderedX = renderedX;
            double prevRenderedY = renderedY;
            predictedX = reconciledX;
            predictedY = reconciledY;
            // Stetige Übernahme: Darstellungsposition bleibt im Ankunftsmoment exakt erhalten und gleitet danach aus.
            correctionOffsetX = prevRenderedX - predictedX;
            correctionOffsetY = prevRenderedY - predictedY;
        }

        /**
         * Interpoliert die geglättete Position eines entfernten Mitspielers aus dem Snapshot-Puffer.
         *
         * @param otherPlayerId Spieler-ID des Mitspielers
         * @param renderTimeSec aktuelle lokale Renderzeit in Sekunden
         * @return interpolierte Position
         */
        public Position interpolateRemotePlayer(int otherPlayerId, double renderTimeSec) {
            if (snapshotBuffer.isEmpty()) {
                return new Position(0.0, 0.0);
            }
            double targetTime = renderTimeSec - remoteInterpolationDelaySec;
            WorldSnapshot before = null;
            WorldSnapshot after = null;
            for (WorldSnapshot snap : snapshotBuffer) {
                if (!snap.players().containsKey(otherPlayerId)) {
                    continue;
                }
                if (snap.serverTimeSec() <= targetTime) {
                    before = snap;
                } else {
                    after = snap;
                    break;
                }
            }
            if (before != null && after != null) {
                PlayerState a = before.players().get(otherPlayerId);
                PlayerState b = after.players().get(otherPlayerId);
                double span = after.serverTimeSec() - before.serverTimeSec();
                double alpha = span > 1e-9 ? Math.clamp((targetTime - before.serverTimeSec()) / span, 0.0, 1.0) : 1.0;
                return new Position(a.x() + (b.x() - a.x()) * alpha, a.y() + (b.y() - a.y()) * alpha);
            }
            WorldSnapshot fallback = before != null ? before : after != null ? after : snapshotBuffer.peekLast();
            PlayerState state = fallback.players().get(otherPlayerId);
            return state == null ? new Position(0.0, 0.0) : new Position(state.x(), state.y());
        }

        /**
         * Liefert die aktuell gerenderte (geglättete) Position des lokalen Spielers.
         *
         * @return gerenderte Position
         */
        public Position renderedPosition() {
            return new Position(renderedX, renderedY);
        }

        /**
         * Liefert die prädizierte (reconciled) Zielposition des lokalen Spielers.
         *
         * @return prädizierte Position
         */
        public Position predictedPosition() {
            return new Position(predictedX, predictedY);
        }

        /**
         * Liefert den bisher größten Darstellungs-Positionsversatz zwischen zwei aufeinanderfolgenden Ticks.
         *
         * @return maximaler Frame-Schritt in Pixeln
         */
        public double maxFrameDelta() {
            return maxFrameDelta;
        }

        /**
         * Liefert die Anzahl noch nicht vom Host bestätigter Eingaben.
         *
         * @return offene Eingaben
         */
        public int pendingInputCount() {
            return pendingInputs.size();
        }

        /**
         * Liefert die Anzahl angewendeter Snapshots.
         *
         * @return Snapshot-Zähler
         */
        public int snapshotsApplied() {
            return snapshotsApplied;
        }
    }

    private final AuthoritativeHost host;
    private final Map<Integer, PredictedClient> clients = new LinkedHashMap<>();
    private final Map<Integer, SimulatedNetworkLink<InputCommand>> uplinks = new LinkedHashMap<>();
    private final Map<Integer, SimulatedNetworkLink<WorldSnapshot>> downlinks = new LinkedHashMap<>();
    private final double speed;
    private final double minX;
    private final double maxX;
    private final double minY;
    private final double maxY;
    private final NetworkProfile profile;
    private double simulationTimeSec;

    /**
     * Erzeugt eine vollständige Online-Co-op-Synchronisationsinstanz mit autoritativem Host und simulierten
     * Netzwerkkanälen.
     *
     * @param speed   Bewegungsgeschwindigkeit in Pixel/Sekunde
     * @param minX    linke Arena-Grenze
     * @param maxX    rechte Arena-Grenze
     * @param minY    obere Arena-Grenze
     * @param maxY    untere Arena-Grenze
     * @param profile Netzwerkprofil (Latenz, Jitter, Packet-Loss)
     */
    public CoopNetSync(double speed, double minX, double maxX, double minY, double maxY, NetworkProfile profile) {
        this.speed = speed;
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
        this.profile = Objects.requireNonNull(profile, "profile");
        this.host = new AuthoritativeHost(speed, minX, maxX, minY, maxY);
    }

    /**
     * Registriert einen Online-Client bei Host und Netzwerk-Simulation.
     *
     * @param playerId Spieler-ID
     * @param startX   Start-X
     * @param startY   Start-Y
     * @return angelegter Client
     */
    public PredictedClient addClient(int playerId, double startX, double startY) {
        host.registerPlayer(playerId, startX, startY);
        double interpDelay = Math.max(0.08, (profile.oneWayLatencyMs() + profile.jitterMs()) / 1000.0 + 0.05);
        PredictedClient client = new PredictedClient(
                playerId, startX, startY, speed, minX, maxX, minY, maxY, 10.0, interpDelay);
        clients.put(playerId, client);
        uplinks.put(playerId, new SimulatedNetworkLink<>(
                new NetworkProfile(profile.oneWayLatencyMs(), profile.jitterMs(), profile.packetLossRate(),
                        SeededRandom.mix64(profile.seed() + playerId * 31L + 1L))));
        downlinks.put(playerId, new SimulatedNetworkLink<>(
                new NetworkProfile(profile.oneWayLatencyMs(), profile.jitterMs(), profile.packetLossRate(),
                        SeededRandom.mix64(profile.seed() + playerId * 31L + 2L))));
        return client;
    }

    /**
     * Führt einen 60-Hz- bzw. {@code dt}-Simulationsschritt für alle Clients, Netzwerkkanäle und den Host aus.
     *
     * @param inputsByPlayer Eingabevektoren {@code {moveX, moveY}} je Spieler-ID
     * @param dt             Zeitschritt in Sekunden ({@code > 0})
     */
    public void step(Map<Integer, double[]> inputsByPlayer, double dt) {
        Objects.requireNonNull(inputsByPlayer, "inputsByPlayer");
        simulationTimeSec += dt;

        // 1. Clients senden sequenzierte Inputs und prädizieren lokal
        for (Map.Entry<Integer, PredictedClient> entry : clients.entrySet()) {
            int playerId = entry.getKey();
            double[] vec = inputsByPlayer.getOrDefault(playerId, new double[] {0.0, 0.0});
            InputCommand cmd = entry.getValue().sampleAndPredict(vec[0], vec[1], dt);
            uplinks.get(playerId).send(cmd, simulationTimeSec);
        }

        // 2. Host empfängt fällige Inputs und verteilt einen autoritativen Snapshot
        for (SimulatedNetworkLink<InputCommand> uplink : uplinks.values()) {
            for (InputCommand cmd : uplink.poll(simulationTimeSec)) {
                host.receiveInput(cmd);
            }
        }
        WorldSnapshot snapshot = host.createSnapshot(simulationTimeSec);
        for (SimulatedNetworkLink<WorldSnapshot> downlink : downlinks.values()) {
            downlink.send(snapshot, simulationTimeSec);
        }

        // 3. Clients empfangen fällige Snapshots und führen gleitende Reconciliation aus
        for (Map.Entry<Integer, PredictedClient> entry : clients.entrySet()) {
            for (WorldSnapshot arrived : downlinks.get(entry.getKey()).poll(simulationTimeSec)) {
                entry.getValue().onSnapshot(arrived);
            }
        }
    }

    /**
     * Liefert den autoritativen Host.
     *
     * @return Host
     */
    public AuthoritativeHost host() {
        return host;
    }

    /**
     * Liefert den prädiktiven Client eines Spielers.
     *
     * @param playerId Spieler-ID
     * @return Client
     */
    public PredictedClient client(int playerId) {
        PredictedClient client = clients.get(playerId);
        if (client == null) {
            throw new IllegalArgumentException("Unbekannter Client: " + playerId);
        }
        return client;
    }

    /**
     * Liefert die aktuelle Simulationszeit in Sekunden.
     *
     * @return Zeit in Sekunden
     */
    public double simulationTimeSec() {
        return simulationTimeSec;
    }

    /**
     * Liefert die gesamte Anzahl verworfener Pakete über alle Kanäle.
     *
     * @return Paketverlust-Summe
     */
    public int totalPacketsDropped() {
        int total = 0;
        for (SimulatedNetworkLink<InputCommand> link : uplinks.values()) {
            total += link.droppedCount();
        }
        for (SimulatedNetworkLink<WorldSnapshot> link : downlinks.values()) {
            total += link.droppedCount();
        }
        return total;
    }

    /**
     * Liefert die gesamte Anzahl gesendeter Pakete über alle Kanäle.
     *
     * @return gesendete Pakete
     */
    public int totalPacketsSent() {
        int total = 0;
        for (SimulatedNetworkLink<InputCommand> link : uplinks.values()) {
            total += link.sentCount();
        }
        for (SimulatedNetworkLink<WorldSnapshot> link : downlinks.values()) {
            total += link.sentCount();
        }
        return total;
    }
}
