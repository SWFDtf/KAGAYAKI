package de.swfdtf.net;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.PortUnreachableException;
import java.net.StandardProtocolFamily;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;

/**
 * {@link DatagramLink} über einen nicht blockierenden, verbundenen {@link DatagramChannel} ({@code #5022}).
 * {@link #loopbackPair(int)} bindet zwei Kanäle an ephemere Ports von {@code 127.0.0.1} und verbindet sie
 * miteinander; es werden nie feste Ports oder externe Hosts verwendet.
 */
public final class UdpDatagramLink implements DatagramLink {

    private final DatagramChannel channel;
    private final ByteBuffer sendBuffer;
    private final ByteBuffer receiveBuffer;

    private UdpDatagramLink(DatagramChannel channel, int maxPacketSize) {
        this.channel = channel;
        this.sendBuffer = ByteBuffer.allocateDirect(maxPacketSize);
        this.receiveBuffer = ByteBuffer.allocateDirect(maxPacketSize);
    }

    /**
     * Öffnet einen an einen ephemeren Loopback-Port gebundenen, noch nicht verbundenen Kanal.
     *
     * @param maxPacketSize maximale Datagrammgröße
     * @return Link
     * @throws UncheckedIOException bei E/A-Fehlern
     */
    public static UdpDatagramLink bindLoopback(int maxPacketSize) {
        try {
            DatagramChannel ch = DatagramChannel.open(StandardProtocolFamily.INET);
            ch.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0));
            ch.configureBlocking(false);
            return new UdpDatagramLink(ch, maxPacketSize);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Erzeugt zwei über Loopback miteinander verbundene Links mit ephemeren Ports.
     *
     * @param maxPacketSize maximale Datagrammgröße
     * @return Array der Länge 2
     * @throws UncheckedIOException bei E/A-Fehlern
     */
    public static UdpDatagramLink[] loopbackPair(int maxPacketSize) {
        UdpDatagramLink a = bindLoopback(maxPacketSize);
        UdpDatagramLink b = bindLoopback(maxPacketSize);
        a.connect(b.localAddress());
        b.connect(a.localAddress());
        return new UdpDatagramLink[] {a, b};
    }

    /**
     * Verbindet den Kanal mit einer Gegenstelle.
     *
     * @param remote Adresse der Gegenstelle
     * @throws UncheckedIOException bei E/A-Fehlern
     */
    public void connect(InetSocketAddress remote) {
        try {
            channel.connect(remote);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Lokale Adresse (inklusive vom Betriebssystem vergebenem Port).
     *
     * @return Adresse
     * @throws UncheckedIOException bei E/A-Fehlern
     */
    public InetSocketAddress localAddress() {
        try {
            return (InetSocketAddress) channel.getLocalAddress();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void send(byte[] data, int length, long nowMillis) {
        if (!channel.isOpen()) {
            return;
        }
        sendBuffer.clear();
        sendBuffer.put(data, 0, length).flip();
        try {
            channel.write(sendBuffer);
        } catch (PortUnreachableException e) {
            // Gegenstelle (noch) nicht erreichbar: UDP-Semantik, Paket gilt als verloren.
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public int receive(byte[] dst, long nowMillis) {
        if (!channel.isOpen()) {
            return -1;
        }
        receiveBuffer.clear();
        try {
            int read = channel.read(receiveBuffer);
            if (read <= 0) {
                return -1;
            }
            receiveBuffer.flip();
            int length = Math.min(read, dst.length);
            receiveBuffer.get(dst, 0, length);
            return length;
        } catch (PortUnreachableException e) {
            return -1;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void close() {
        try {
            channel.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
