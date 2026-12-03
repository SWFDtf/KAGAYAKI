package de.swfdtf.net;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Virtuelles Netz mit NAT-Geräten als Testumgebung für {@link NatPuncher} und {@link RelayTransport}
 * ({@code #5041}, {@code #5042}): öffentliche Hosts (STUN-, Lobby-, Relay-Server) und private Hosts hinter einem
 * NAT, jeweils als {@link PacketSocket}. Zustellung ist synchron und verlustfrei (kein Zeitmodell); die NAT-Typen
 * nach RFC 4787/3489:
 * <ul>
 *   <li>{@link NatType#FULL_CONE}: eine Abbildung je privatem Endpunkt, eingehend von jeder Quelle erlaubt;</li>
 *   <li>{@link NatType#RESTRICTED_CONE}: wie Full Cone, eingehend nur von Adressen, an die gesendet wurde;</li>
 *   <li>{@link NatType#PORT_RESTRICTED}: wie Restricted, aber nur von genau den Adressen:Ports;</li>
 *   <li>{@link NatType#SYMMETRIC}: eine neue Abbildung (externer Port) je Ziel, eingehend nur von diesem Ziel.</li>
 * </ul>
 * Mit {@link Nat#dropMappings()} lässt sich ein Rebinding (Ablauf aller Abbildungen) auslösen. Nicht thread-sicher.
 */
public final class NatTestbed {

    private static final int FIRST_EXTERNAL_PORT = 40_000;

    /** Verhalten eines NAT-Geräts. */
    public enum NatType {
        /** Full Cone. */
        FULL_CONE,
        /** Address-Restricted Cone. */
        RESTRICTED_CONE,
        /** Port-Restricted Cone. */
        PORT_RESTRICTED,
        /** Symmetrisch (Abbildung je Ziel). */
        SYMMETRIC
    }

    /** Socket mit Eingangswarteschlange. */
    private final class Endpoint implements PacketSocket {
        private final InetSocketAddress address;
        private final Nat nat;
        private final ArrayDeque<Datagram> inbox = new ArrayDeque<>();
        private boolean closed;

        Endpoint(InetSocketAddress address, Nat nat) {
            this.address = address;
            this.nat = nat;
        }

        @Override
        public void sendTo(InetSocketAddress destination, byte[] data, int length) {
            if (closed) {
                return;
            }
            byte[] copy = Arrays.copyOf(data, length);
            if (nat == null) {
                route(address, destination, copy);
            } else {
                nat.outbound(this, destination, copy);
            }
        }

        @Override
        public Datagram receive() {
            return inbox.poll();
        }

        @Override
        public InetSocketAddress localAddress() {
            return address;
        }

        @Override
        public void close() {
            closed = true;
            inbox.clear();
        }
    }

    /** Eine NAT-Abbildung. */
    private static final class Mapping {
        final Endpoint internal;
        final InetSocketAddress destination;
        final Set<InetAddress> allowedAddresses = new HashSet<>();
        final Set<InetSocketAddress> allowedEndpoints = new HashSet<>();

        Mapping(Endpoint internal, InetSocketAddress destination) {
            this.internal = internal;
            this.destination = destination;
        }
    }

    /** Ein NAT-Gerät mit öffentlicher IP. */
    public final class Nat {
        private final InetAddress publicIp;
        private final NatType type;
        private final Map<Integer, Mapping> byExternalPort = new HashMap<>();
        private final Map<String, Integer> byKey = new HashMap<>();
        private int nextPort = FIRST_EXTERNAL_PORT;
        private long droppedInbound;

        Nat(InetAddress publicIp, NatType type) {
            this.publicIp = publicIp;
            this.type = type;
        }

        /**
         * Erzeugt einen privaten Host hinter diesem NAT.
         *
         * @param privateIp   private IP (z. B. {@code "192.168.1.10"})
         * @param privatePort privater Port
         * @return Socket
         */
        public PacketSocket socket(String privateIp, int privatePort) {
            return new Endpoint(address(privateIp, privatePort), this);
        }

        /**
         * Verwirft alle Abbildungen (Rebinding): bestehende externe Endpunkte werden ungültig.
         */
        public void dropMappings() {
            byExternalPort.clear();
            byKey.clear();
        }

        /**
         * Typ des Geräts.
         *
         * @return Typ
         */
        public NatType type() {
            return type;
        }

        /**
         * Öffentliche IP-Adresse des Geräts.
         *
         * @return Adresse
         */
        public InetAddress publicAddress() {
            return publicIp;
        }

        /**
         * Zahl der von der Filterung verworfenen eingehenden Pakete.
         *
         * @return Anzahl
         */
        public long droppedInbound() {
            return droppedInbound;
        }

        void outbound(Endpoint from, InetSocketAddress destination, byte[] data) {
            boolean perDestination = type == NatType.SYMMETRIC;
            String key = from.address + (perDestination ? ">" + destination : "");
            Integer port = byKey.get(key);
            Mapping m;
            if (port == null) {
                port = nextPort++;
                m = new Mapping(from, perDestination ? destination : null);
                byKey.put(key, port);
                byExternalPort.put(port, m);
            } else {
                m = byExternalPort.get(port);
            }
            m.allowedAddresses.add(destination.getAddress());
            m.allowedEndpoints.add(destination);
            route(new InetSocketAddress(publicIp, port), destination, data);
        }

        void inbound(InetSocketAddress source, int externalPort, byte[] data) {
            Mapping m = byExternalPort.get(externalPort);
            boolean ok = m != null && switch (type) {
                case FULL_CONE -> true;
                case RESTRICTED_CONE -> m.allowedAddresses.contains(source.getAddress());
                case PORT_RESTRICTED -> m.allowedEndpoints.contains(source);
                case SYMMETRIC -> m.destination.equals(source);
            };
            if (!ok) {
                droppedInbound++;
                dropped++;
                return;
            }
            if (!m.internal.closed) {
                m.internal.inbox.add(new PacketSocket.Datagram(source, data));
                delivered++;
            }
        }
    }

    private final Map<InetSocketAddress, Endpoint> publicHosts = new HashMap<>();
    private final Map<InetAddress, Nat> nats = new HashMap<>();
    private long delivered;
    private long dropped;

    /**
     * Erzeugt ein leeres virtuelles Netz.
     */
    public NatTestbed() {
    }

    /**
     * Baut eine IPv4-Adresse ohne Namensauflösung.
     *
     * @param ip   Adresse in Punktschreibweise
     * @param port Port
     * @return Socket-Adresse
     * @throws IllegalArgumentException bei ungültiger Adresse
     */
    public static InetSocketAddress address(String ip, int port) {
        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            throw new IllegalArgumentException("Keine IPv4-Adresse: " + ip);
        }
        byte[] raw = new byte[4];
        for (int i = 0; i < 4; i++) {
            raw[i] = (byte) Integer.parseInt(parts[i]);
        }
        try {
            return new InetSocketAddress(InetAddress.getByAddress(raw), port);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException(ip, e);
        }
    }

    /**
     * Erzeugt einen öffentlichen Host (ohne NAT), z. B. für STUN-, Lobby- oder Relay-Server.
     *
     * @param ip   öffentliche IP
     * @param port Port
     * @return Socket
     */
    public PacketSocket publicSocket(String ip, int port) {
        InetSocketAddress a = address(ip, port);
        Endpoint e = new Endpoint(a, null);
        publicHosts.put(a, e);
        return e;
    }

    /**
     * Fügt ein NAT-Gerät mit öffentlicher IP hinzu.
     *
     * @param publicIp öffentliche IP des Geräts
     * @param type     NAT-Typ
     * @return Gerät
     */
    public Nat addNat(String publicIp, NatType type) {
        Nat nat = new Nat(address(publicIp, 0).getAddress(), Objects.requireNonNull(type, "type"));
        nats.put(nat.publicIp, nat);
        return nat;
    }

    private void route(InetSocketAddress source, InetSocketAddress destination, byte[] data) {
        Nat nat = nats.get(destination.getAddress());
        if (nat != null) {
            nat.inbound(source, destination.getPort(), data);
            return;
        }
        Endpoint host = publicHosts.get(destination);
        if (host == null || host.closed) {
            dropped++;
            return;
        }
        host.inbox.add(new PacketSocket.Datagram(source, data));
        delivered++;
    }

    /**
     * Zahl zugestellter Pakete.
     *
     * @return Anzahl
     */
    public long delivered() {
        return delivered;
    }

    /**
     * Zahl verworfener Pakete (kein Ziel oder NAT-Filter).
     *
     * @return Anzahl
     */
    public long dropped() {
        return dropped;
    }
}
