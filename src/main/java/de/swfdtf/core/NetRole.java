package de.swfdtf.core;

import java.util.Objects;

/**
 * Netzwerk-Rollenmodell ({@code #5027}): einheitliche Abstraktion für Autorität, Besitz und Ausführungskontext eines
 * Prozesses/Peers, sodass Gameplay-Code ausschließlich über {@link #isServer()}, {@link #hasAuthority(int)},
 * {@link #isLocallyOwned(int)} und {@link #shouldRun(Execution, int)} entscheidet – unabhängig davon, ob die Sitzung
 * als Dedicated-Server, Listen-Server, Peer-to-Peer oder offline läuft.
 *
 * <p><b>Regeln:</b></p>
 * <ul>
 *   <li>{@link Topology#DEDICATED_SERVER} / {@link Topology#LISTEN_SERVER}: Peer {@link #SERVER_PEER} (0) ist der
 *   Server und besitzt die Autorität über <em>alle</em> Objekte; Clients (Peer ≥ 1) haben keine Autorität, steuern
 *   aber ihre eigenen Objekte ({@link #isLocallyOwned(int)}). Ein Dedicated-Server hat keinen lokalen Spieler und keine
 *   Präsentation, ein Listen-Server beides.</li>
 *   <li>{@link Topology#PEER_TO_PEER}: Jeder Peer hat die Autorität über seine eigenen Objekte; über unbesessene
 *   Objekte ({@link #UNOWNED}) und Welt-Logik entscheidet der Sitzungs-Autoritäts-Peer (deterministisch der kleinste
 *   Peer-Index). {@link #isServer()} ist nur auf diesem Peer {@code true}, damit „einmal pro Sitzung“-Logik genau
 *   einmal läuft.</li>
 *   <li>{@link Topology#STANDALONE}: ein einziger Prozess, der alles darf.</li>
 * </ul>
 *
 * @param topology            Topologie der Sitzung
 * @param localPeerId         Index dieses Peers ({@code 0} = Server bzw. Sitzungs-Autorität)
 * @param authorityPeerId     Peer mit Server-/Sitzungsautorität
 * @param hasLocalPlayer      ob auf diesem Peer ein Spieler sitzt (Input, Präsentation)
 */
public record NetRole(Topology topology, int localPeerId, int authorityPeerId, boolean hasLocalPlayer) {

    /** Peer-Index des Servers bzw. der Sitzungs-Autorität. */
    public static final int SERVER_PEER = 0;

    /** Besitzer-Kennung für Objekte ohne Besitzer (Welt-Objekte). */
    public static final int UNOWNED = -1;

    /** Topologie einer Netzwerksitzung. */
    public enum Topology {
        /** Offline, ein Prozess. */
        STANDALONE,
        /** Server ohne lokalen Spieler, Clients verbinden sich. */
        DEDICATED_SERVER,
        /** Server mit lokalem Spieler (Host), weitere Clients verbinden sich. */
        LISTEN_SERVER,
        /** Gleichberechtigte Peers, Autorität je Besitz. */
        PEER_TO_PEER
    }

    /** Ausführungskontext eines Codeblocks. */
    public enum Execution {
        /** Läuft überall. */
        EVERYWHERE,
        /** Nur auf dem Server bzw. der Sitzungs-Autorität (genau einmal pro Sitzung). */
        SERVER_ONLY,
        /** Nur dort, wo die Autorität über das Objekt liegt. */
        AUTHORITY,
        /** Nur beim Besitzer des Objekts (lokale Steuerung, Input). */
        OWNER,
        /** Nur auf Peers mit Präsentation (Grafik, Audio, UI); nie auf einem Dedicated-Server. */
        PRESENTATION
    }

    /**
     * Validiert die Rolle.
     *
     * @throws IllegalArgumentException bei inkonsistenten Werten
     */
    public NetRole {
        Objects.requireNonNull(topology, "topology");
        if (localPeerId < 0 || authorityPeerId < 0) {
            throw new IllegalArgumentException("Peer-Indizes müssen ≥ 0 sein");
        }
        if (topology == Topology.DEDICATED_SERVER && localPeerId == authorityPeerId && hasLocalPlayer) {
            throw new IllegalArgumentException("Ein Dedicated-Server hat keinen lokalen Spieler");
        }
    }

    /**
     * Offline-Rolle.
     *
     * @return Rolle
     */
    public static NetRole standalone() {
        return new NetRole(Topology.STANDALONE, SERVER_PEER, SERVER_PEER, true);
    }

    /**
     * Rolle eines Dedicated-Servers.
     *
     * @return Rolle
     */
    public static NetRole dedicatedServer() {
        return new NetRole(Topology.DEDICATED_SERVER, SERVER_PEER, SERVER_PEER, false);
    }

    /**
     * Rolle eines Clients an einem Dedicated-Server.
     *
     * @param peerId Client-Index (≥ 1)
     * @return Rolle
     */
    public static NetRole dedicatedClient(int peerId) {
        requireClient(peerId);
        return new NetRole(Topology.DEDICATED_SERVER, peerId, SERVER_PEER, true);
    }

    /**
     * Rolle des Hosts eines Listen-Servers.
     *
     * @return Rolle
     */
    public static NetRole listenServerHost() {
        return new NetRole(Topology.LISTEN_SERVER, SERVER_PEER, SERVER_PEER, true);
    }

    /**
     * Rolle eines Clients an einem Listen-Server.
     *
     * @param peerId Client-Index (≥ 1)
     * @return Rolle
     */
    public static NetRole listenServerClient(int peerId) {
        requireClient(peerId);
        return new NetRole(Topology.LISTEN_SERVER, peerId, SERVER_PEER, true);
    }

    /**
     * Rolle eines Peers in einer Peer-to-Peer-Sitzung; Sitzungs-Autorität ist Peer 0.
     *
     * @param peerId Peer-Index (≥ 0)
     * @return Rolle
     */
    public static NetRole peer(int peerId) {
        return new NetRole(Topology.PEER_TO_PEER, peerId, SERVER_PEER, true);
    }

    /**
     * Ob dieser Peer Server bzw. Sitzungs-Autorität ist (Welt-Logik läuft genau hier).
     *
     * @return {@code true} auf Server, Listen-Host, P2P-Autoritäts-Peer und offline
     */
    public boolean isServer() {
        return localPeerId == authorityPeerId;
    }

    /**
     * Ob dieser Peer ein reiner Client ist.
     *
     * @return {@code true}, wenn nicht {@link #isServer()}
     */
    public boolean isClient() {
        return !isServer();
    }

    /**
     * Ob dieser Peer Grafik/Audio/UI darstellt.
     *
     * @return {@code true} außer auf einem Dedicated-Server
     */
    public boolean hasPresentation() {
        return hasLocalPlayer;
    }

    /**
     * Ob die Topologie autoritativ über einen Server läuft.
     *
     * @return {@code true} bei Dedicated- und Listen-Server
     */
    public boolean isServerAuthoritative() {
        return topology == Topology.DEDICATED_SERVER || topology == Topology.LISTEN_SERVER;
    }

    /**
     * Ob dieser Peer die Autorität über ein Objekt mit dem gegebenen Besitzer hat.
     *
     * @param ownerPeerId Besitzer-Peer oder {@link #UNOWNED}
     * @return {@code true}, wenn Zustandsänderungen an dem Objekt hier verbindlich sind
     */
    public boolean hasAuthority(int ownerPeerId) {
        return switch (topology) {
            case STANDALONE -> true;
            case DEDICATED_SERVER, LISTEN_SERVER -> isServer();
            case PEER_TO_PEER -> ownerPeerId == UNOWNED ? isServer() : ownerPeerId == localPeerId;
        };
    }

    /**
     * Peer, der die Autorität über ein Objekt mit dem gegebenen Besitzer hält (Adressat von Eingabe-Absichten).
     *
     * @param ownerPeerId Besitzer-Peer oder {@link #UNOWNED}
     * @return Peer-Index der Autorität
     */
    public int authorityFor(int ownerPeerId) {
        return switch (topology) {
            case STANDALONE -> localPeerId;
            case DEDICATED_SERVER, LISTEN_SERVER -> authorityPeerId;
            case PEER_TO_PEER -> ownerPeerId == UNOWNED ? authorityPeerId : ownerPeerId;
        };
    }

    /**
     * Ob ein Objekt diesem Peer gehört (lokale Steuerung, Input-Erzeugung).
     *
     * @param ownerPeerId Besitzer-Peer oder {@link #UNOWNED}
     * @return {@code true}, wenn der Besitzer dieser Peer ist
     */
    public boolean isLocallyOwned(int ownerPeerId) {
        return ownerPeerId == localPeerId && ownerPeerId != UNOWNED;
    }

    /**
     * Entscheidet, ob ein Codeblock mit dem gegebenen Ausführungskontext für ein Objekt hier laufen soll.
     *
     * @param execution   Ausführungskontext
     * @param ownerPeerId Besitzer des betroffenen Objekts oder {@link #UNOWNED}
     * @return {@code true}, wenn der Block auf diesem Peer ausgeführt wird
     */
    public boolean shouldRun(Execution execution, int ownerPeerId) {
        return switch (execution) {
            case EVERYWHERE -> true;
            case SERVER_ONLY -> isServer();
            case AUTHORITY -> hasAuthority(ownerPeerId);
            case OWNER -> isLocallyOwned(ownerPeerId) || topology == Topology.STANDALONE;
            case PRESENTATION -> hasPresentation();
        };
    }

    private static void requireClient(int peerId) {
        if (peerId < 1) {
            throw new IllegalArgumentException("Client-Index muss ≥ 1 sein");
        }
    }
}
