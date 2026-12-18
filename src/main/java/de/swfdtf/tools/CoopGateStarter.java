package de.swfdtf.tools;

import de.swfdtf.gameplay.CoopLobbySubsystem;

import java.util.List;

/**
 * Spielkern des Starter-Templates {@code COOP_LOCAL_ONLINE} ({@code #3036}): ein Zwei-Spieler-Koop-Level mit einem
 * Schalter-Rätsel. Die Lobby läuft über {@link CoopLobbySubsystem}. Danach stehen zwei Spieler auf je einer
 * Druckplatte, und das Tor öffnet sich, sobald beide gleichzeitig darauf stehen.
 *
 * <p>Die Sitzung läuft als Loopback-Simulation im selben Prozess: ein autoritativer {@link Server} erhält die
 * Eingaben der beiden {@link Client}s und sendet jeden Tick einen {@link Snapshot} an beide zurück. Clients sehen
 * den Zustand nur über diese Snapshots.</p>
 */
public final class CoopGateStarter {

    /** Breite der Arena in Pixeln. */
    public static final int ARENA_WIDTH = 1000;
    /** Druckplatte des ersten Spielers. */
    public static final int PLATE_LEFT = 200;
    /** Druckplatte des zweiten Spielers. */
    public static final int PLATE_RIGHT = 800;
    /** Schritt je Tick in Pixeln. */
    public static final int STEP = 4;
    /** Obergrenze für Lobby und Rätsel zusammen. */
    public static final int MAX_TICKS = 600;

    /**
     * Zustand, den der Server je Tick an alle Clients sendet.
     *
     * @param tick     Tick des Snapshots
     * @param leftX    Position des ersten Spielers
     * @param rightX   Position des zweiten Spielers
     * @param gateOpen {@code true}, sobald das Tor offen ist
     */
    public record Snapshot(int tick, int leftX, int rightX, boolean gateOpen) {
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param gateOpenTick   Tick, an dem das Tor öffnet ({@code -1}, falls nie)
     * @param lobbyState     Zustand der Lobby am Ende des Laufs
     * @param clientsAgree   {@code true}, wenn beide Clients und der Server denselben letzten Snapshot haben
     */
    public record Result(int gateOpenTick, String lobbyState, boolean clientsAgree) {
    }

    /** Erzeugt den Spielkern. */
    public CoopGateStarter() {
    }

    /**
     * Startet eine Lobby mit zwei Spielern, wartet auf den Spielbeginn und löst das Rätsel.
     *
     * @return Ergebnis des Laufs
     */
    public Result run() {
        CoopLobbySubsystem lobby = new CoopLobbySubsystem();
        lobby.initialize(36L);
        lobby.execute("join", List.of("player1"));
        lobby.execute("join", List.of("player2"));
        lobby.execute("ready", List.of("player1", "true"));
        lobby.execute("ready", List.of("player2", "true"));
        int tick = 0;
        while (lobby.state() != CoopLobbySubsystem.State.IN_GAME && tick < MAX_TICKS) {
            lobby.tick();
            tick++;
        }
        if (lobby.state() != CoopLobbySubsystem.State.IN_GAME) {
            return new Result(-1, lobby.state().name(), false);
        }

        Server server = new Server();
        Client first = new Client(true, PLATE_LEFT);
        Client second = new Client(false, PLATE_RIGHT);
        int gateOpenTick = -1;
        Snapshot last = server.snapshot(tick);
        while (tick < MAX_TICKS && gateOpenTick < 0) {
            tick++;
            first.sendIntent(server);
            second.sendIntent(server);
            last = server.step(tick);
            first.receive(last);
            second.receive(last);
            if (last.gateOpen()) {
                gateOpenTick = tick;
            }
        }
        boolean agree = last.equals(first.view()) && last.equals(second.view());
        return new Result(gateOpenTick, lobby.state().name(), agree);
    }

    /** Autoritativer Server der Loopback-Sitzung; besitzt die Positionen und den Torzustand. */
    static final class Server {
        private int leftX;
        private int rightX;
        private boolean gateOpen;

        /** Erzeugt den Server mit beiden Spielern am Startpunkt (linker Rand bzw. rechter Rand). */
        Server() {
            this.leftX = 0;
            this.rightX = ARENA_WIDTH;
        }

        /**
         * Schaltet das Tor, sobald beide Spieler auf ihrer Druckplatte stehen, und liefert den Snapshot.
         *
         * @param tick aktueller Tick
         * @return Snapshot für alle Clients
         */
        Snapshot step(int tick) {
            if (!gateOpen && leftX == PLATE_LEFT && rightX == PLATE_RIGHT) {
                gateOpen = true;
            }
            return snapshot(tick);
        }

        /**
         * Liefert den aktuellen Zustand.
         *
         * @param tick Tick
         * @return Snapshot
         */
        Snapshot snapshot(int tick) {
            return new Snapshot(tick, leftX, rightX, gateOpen);
        }

        /**
         * Bewegt einen Spieler in Richtung seiner Platte, ohne sie zu überschreiten.
         *
         * @param left  {@code true} für den linken Spieler
         * @param delta Schritt in Pixeln
         */
        void move(boolean left, int delta) {
            if (left) {
                leftX = Math.min(PLATE_LEFT, leftX + delta);
            } else {
                rightX = Math.max(PLATE_RIGHT, rightX - delta);
            }
        }

        int leftX() {
            return leftX;
        }

        int rightX() {
            return rightX;
        }
    }

    /** Virtueller Client, der seinen Spieler zur eigenen Druckplatte führt und nur Server-Snapshots sieht. */
    static final class Client {
        private final boolean left;
        private final int target;
        private Snapshot view;

        /**
         * Erzeugt einen Client für einen Spieler.
         *
         * @param left   {@code true} für den linken Spieler
         * @param target Zielposition (eigene Druckplatte)
         */
        Client(boolean left, int target) {
            this.left = left;
            this.target = target;
        }

        /**
         * Sendet die nächste Schrittintention an den Server.
         *
         * @param server autoritativer Server
         */
        void sendIntent(Server server) {
            int current = left ? server.leftX() : server.rightX();
            int distance = Math.abs(target - current);
            if (distance > 0) {
                server.move(left, Math.min(STEP, distance));
            }
        }

        void receive(Snapshot snapshot) {
            this.view = snapshot;
        }

        Snapshot view() {
            return view;
        }
    }
}
