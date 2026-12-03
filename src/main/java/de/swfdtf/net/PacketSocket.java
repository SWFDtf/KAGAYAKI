package de.swfdtf.net;

import java.net.InetSocketAddress;

/**
 * Adressierter Datagramm-Socket (SPI für {@link NatPuncher} und {@link RelayTransport}): anders als der
 * verbindungsorientierte {@link DatagramLink} kann ein {@code PacketSocket} an beliebige Adressen senden und liefert
 * die Absenderadresse eingehender Pakete. Das ist für STUN, Hole-Punching und Relay nötig. Implementierung für Tests
 * und Studio: {@link NatTestbed} (virtuelles Netz mit NAT-Typen).
 */
public interface PacketSocket extends AutoCloseable {

    /**
     * Eingegangenes Datagramm.
     *
     * @param source Absenderadresse, wie sie der Empfänger sieht (nach NAT-Übersetzung)
     * @param data   Nutzdaten
     */
    record Datagram(InetSocketAddress source, byte[] data) {
    }

    /**
     * Sendet ein Datagramm (darf verloren gehen).
     *
     * @param destination Zieladresse
     * @param data        Puffer
     * @param length      Länge ab Index 0
     */
    void sendTo(InetSocketAddress destination, byte[] data, int length);

    /**
     * Empfängt höchstens ein Datagramm, ohne zu blockieren.
     *
     * @return Datagramm oder {@code null}, wenn keines anliegt
     */
    Datagram receive();

    /**
     * Lokale Adresse des Sockets (bei Hosts hinter NAT die private Adresse).
     *
     * @return Adresse
     */
    InetSocketAddress localAddress();

    /**
     * Schließt den Socket; weitere Aufrufe sind wirkungslos.
     */
    @Override
    void close();
}
