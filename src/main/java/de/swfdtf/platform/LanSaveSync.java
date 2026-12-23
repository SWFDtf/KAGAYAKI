package de.swfdtf.platform;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Objects;

/**
 * Spielstand-Abgleich zwischen Geräten im lokalen Netz ({@code #5619}). Ein Gerät kündigt sich per
 * {@link LanDiscoveryPacket} an; der Peer lädt daraufhin über TCP den Spielstand, sofern er neuer ist.
 * Die Prüfsumme (SHA-256) wird vor der Übernahme verifiziert. Die Ankündigung wird per UDP an einen gegebenen
 * Port gesendet, nicht per Multicast; ein Abgleich zwischen zwei physischen Geräten ist damit nicht belegt.
 */
public final class LanSaveSync implements AutoCloseable {

    private static final int MAX_SAVE_BYTES = 64 * 1024 * 1024;
    private static final int TIMEOUT_MS = 3000;
    private static final int DIGEST_BYTES = 32;

    private final String deviceId;
    private final DatagramSocket discovery;
    private final ServerSocket server;
    private long version;
    private byte[] save;

    /**
     * Startet Ankündigungs-Socket und Sync-Server auf dem Loopback-Interface.
     *
     * @param deviceId Geräte-ID nach den Regeln von {@link LanDiscoveryPacket}
     * @param version  Versionsnummer des lokalen Spielstands
     * @param save     Spielstand-Bytes
     * @throws IOException wenn die Sockets nicht geöffnet werden können
     */
    public LanSaveSync(String deviceId, long version, byte[] save) throws IOException {
        new LanDiscoveryPacket(deviceId, 1);
        this.deviceId = deviceId;
        this.version = version;
        this.save = Objects.requireNonNull(save, "save").clone();
        InetAddress loopback = InetAddress.getLoopbackAddress();
        this.discovery = new DatagramSocket(new InetSocketAddress(loopback, 0));
        this.server = new ServerSocket();
        this.server.bind(new InetSocketAddress(loopback, 0));
        Thread.ofPlatform().daemon(true).name("lan-save-sync-" + deviceId).start(this::serveLoop);
    }

    /**
     * Liefert den UDP-Port für Ankündigungen.
     *
     * @return Port
     */
    public int discoveryPort() {
        return discovery.getLocalPort();
    }

    /**
     * Liefert den TCP-Port des Sync-Servers.
     *
     * @return Port
     */
    public int syncPort() {
        return server.getLocalPort();
    }

    /**
     * Liefert die Versionsnummer des lokalen Spielstands.
     *
     * @return Version
     */
    public synchronized long version() {
        return version;
    }

    /**
     * Liefert eine Kopie des lokalen Spielstands.
     *
     * @return Spielstand-Bytes
     */
    public synchronized byte[] save() {
        return save.clone();
    }

    /**
     * Kündigt dieses Gerät per UDP-Paket an einen Ankündigungs-Port an.
     *
     * @param peerDiscoveryPort Ankündigungs-Port des Peers
     * @throws IOException bei Sendefehlern
     */
    public void announceTo(int peerDiscoveryPort) throws IOException {
        byte[] packet = new LanDiscoveryPacket(deviceId, syncPort()).encode();
        discovery.send(new DatagramPacket(packet, packet.length, InetAddress.getLoopbackAddress(),
                peerDiscoveryPort));
    }

    /**
     * Wartet auf eine Ankündigung eines Peers.
     *
     * @return dekodierte Ankündigung
     * @throws IOException bei Zeitüberschreitung oder Socket-Fehler
     */
    public LanDiscoveryPacket awaitAnnouncement() throws IOException {
        discovery.setSoTimeout(TIMEOUT_MS);
        byte[] buffer = new byte[512];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
        discovery.receive(packet);
        return LanDiscoveryPacket.decode(Arrays.copyOf(packet.getData(), packet.getLength()));
    }

    /**
     * Lädt den Spielstand eines Peers, wenn dessen Version neuer ist.
     *
     * @param peer Ankündigung des Peers
     * @return {@code true}, wenn der Spielstand übernommen wurde
     * @throws IOException bei Verbindungs- oder Prüfsummenfehlern
     */
    public boolean pullFrom(LanDiscoveryPacket peer) throws IOException {
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), peer.port())) {
            socket.setSoTimeout(TIMEOUT_MS);
            DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            long remoteVersion = in.readLong();
            int length = in.readInt();
            if (length < 0 || length > MAX_SAVE_BYTES) {
                throw new IOException("ungültige Spielstandgröße " + length);
            }
            byte[] data = new byte[length];
            in.readFully(data);
            byte[] digest = new byte[DIGEST_BYTES];
            in.readFully(digest);
            if (!Arrays.equals(digest, sha256(data))) {
                throw new IOException("Prüfsumme des Spielstands stimmt nicht");
            }
            synchronized (this) {
                if (remoteVersion <= version) {
                    return false;
                }
                version = remoteVersion;
                save = data;
                return true;
            }
        }
    }

    @Override
    public void close() throws IOException {
        discovery.close();
        server.close();
    }

    private void serveLoop() {
        while (!server.isClosed()) {
            try {
                Socket client = server.accept();
                try (client) {
                    DataOutputStream out = new DataOutputStream(new BufferedOutputStream(client.getOutputStream()));
                    long currentVersion;
                    byte[] data;
                    synchronized (this) {
                        currentVersion = version;
                        data = save;
                    }
                    out.writeLong(currentVersion);
                    out.writeInt(data.length);
                    out.write(data);
                    out.write(sha256(data));
                    out.flush();
                }
            } catch (IOException e) {
                // Verbindung abgebrochen oder Server geschlossen; die Schleife prüft den Zustand erneut.
            }
        }
    }

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", e);
        }
    }
}
