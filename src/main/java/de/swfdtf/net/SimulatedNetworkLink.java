package de.swfdtf.net;

import de.swfdtf.math.SplitMix64;

import java.util.Arrays;
import java.util.PriorityQueue;

/**
 * Dekorator für {@link DatagramLink} ({@code #5022}): simuliert auf der Sendeseite deterministisch geseedeten
 * Paketverlust, feste Latenz und gleichverteilten Jitter (dadurch auch Umordnung). Zurückgehaltene Pakete werden bei
 * jedem {@link #send}/{@link #receive}-Aufruf (oder {@link #pump(long)}) an den inneren Link weitergegeben, sobald
 * ihre Zustellzeit erreicht ist. Zeit ist die vom Aufrufer übergebene (virtuelle) Millisekundenzeit.
 */
public final class SimulatedNetworkLink implements DatagramLink {

    private record Pending(long deliverAt, long order, byte[] data) {
    }

    private final DatagramLink inner;
    private final double lossRate;
    private final long latencyMillis;
    private final long jitterMillis;
    private final PriorityQueue<Pending> queue = new PriorityQueue<>((a, b) -> a.deliverAt != b.deliverAt
            ? Long.compare(a.deliverAt, b.deliverAt) : Long.compare(a.order, b.order));
    private long rngState;
    private long order;
    private long sent;
    private long dropped;

    /**
     * Erzeugt den Simulator.
     *
     * @param inner         innerer Link
     * @param seed          Seed des Verlust-/Jitter-Zufalls
     * @param lossRate      Verlustwahrscheinlichkeit {@code [0, 1)}
     * @param latencyMillis feste Einweg-Latenz
     * @param jitterMillis  zusätzliche gleichverteilte Verzögerung {@code [0, jitter]}
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public SimulatedNetworkLink(DatagramLink inner, long seed, double lossRate, long latencyMillis,
                                long jitterMillis) {
        if (lossRate < 0 || lossRate >= 1 || latencyMillis < 0 || jitterMillis < 0) {
            throw new IllegalArgumentException("Ungültige Simulationsparameter");
        }
        this.inner = inner;
        this.rngState = seed;
        this.lossRate = lossRate;
        this.latencyMillis = latencyMillis;
        this.jitterMillis = jitterMillis;
    }

    @Override
    public void send(byte[] data, int length, long nowMillis) {
        pump(nowMillis);
        sent++;
        if (nextDouble() < lossRate) {
            dropped++;
            return;
        }
        long jitter = jitterMillis == 0 ? 0 : (long) (nextDouble() * (jitterMillis + 1));
        queue.add(new Pending(nowMillis + latencyMillis + jitter, order++, Arrays.copyOf(data, length)));
        pump(nowMillis);
    }

    @Override
    public int receive(byte[] dst, long nowMillis) {
        pump(nowMillis);
        return inner.receive(dst, nowMillis);
    }

    /**
     * Gibt alle fälligen Pakete an den inneren Link weiter.
     *
     * @param nowMillis aktuelle Zeit
     */
    public void pump(long nowMillis) {
        while (!queue.isEmpty() && queue.peek().deliverAt <= nowMillis) {
            byte[] data = queue.poll().data;
            inner.send(data, data.length, nowMillis);
        }
    }

    /**
     * Anzahl der zum Senden übergebenen Pakete.
     *
     * @return Anzahl
     */
    public long sentPackets() {
        return sent;
    }

    /**
     * Anzahl verworfener Pakete.
     *
     * @return Anzahl
     */
    public long droppedPackets() {
        return dropped;
    }

    /**
     * Anzahl noch zurückgehaltener Pakete.
     *
     * @return Anzahl
     */
    public int inFlight() {
        return queue.size();
    }

    @Override
    public void close() {
        queue.clear();
        inner.close();
    }

    private double nextDouble() {
        rngState += SplitMix64.GOLDEN_GAMMA;
        return (SplitMix64.mix64(rngState) >>> 11) * 0x1.0p-53;
    }
}
