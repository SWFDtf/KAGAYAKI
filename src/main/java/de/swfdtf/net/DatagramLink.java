package de.swfdtf.net;

/**
 * Paket-Transport-SPI unter {@link KagTransport} ({@code #5022}): verbindungsorientierter, unzuverlässiger
 * Datagramm-Kanal zu genau einer Gegenstelle. Implementierungen: {@link UdpDatagramLink} (echter
 * {@link java.nio.channels.DatagramChannel}), {@link LoopbackDatagramLink} (In-Memory) und
 * {@link SimulatedNetworkLink} (Paketverlust/Latenz/Jitter als Dekorator).
 */
public interface DatagramLink extends AutoCloseable {

    /**
     * Sendet ein Datagramm (darf verloren gehen, dupliziert oder umgeordnet werden).
     *
     * @param data      Puffer
     * @param length    Länge ab Index 0
     * @param nowMillis aktuelle (ggf. virtuelle) Zeit in Millisekunden
     */
    void send(byte[] data, int length, long nowMillis);

    /**
     * Empfängt höchstens ein Datagramm, ohne zu blockieren.
     *
     * @param dst       Zielpuffer (ab Index 0)
     * @param nowMillis aktuelle (ggf. virtuelle) Zeit in Millisekunden
     * @return Länge des Datagramms oder {@code -1}, wenn keines anliegt
     */
    int receive(byte[] dst, long nowMillis);

    /**
     * Schließt den Link; weitere Aufrufe sind wirkungslos.
     */
    @Override
    void close();
}
