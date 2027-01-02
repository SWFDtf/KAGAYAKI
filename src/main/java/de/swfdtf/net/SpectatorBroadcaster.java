package de.swfdtf.net;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Verzögerter Spectator-Broadcaster ({@code #5063}): puffert bestätigte Eingaben eines Matches über ein
 * konfigurierbares Verzögerungsfenster, serialisiert jeden auszuliefernden Tick genau einmal in einen
 * wiederverwendbaren Puffer und verteilt ihn mit minimalem CPU-Overhead an alle angeschlossenen Zuschauer.
 *
 * <p>Auf Zuschauerseite rekonstruiert {@link SpectatorReceiver} die bestätigten Eingaben strikt sequenziell zur
 * deterministischen lokalen Simulation ohne Rollbacks. Nicht thread-sicher.</p>
 */
public final class SpectatorBroadcaster {

    /** Paket-Magie eines Spectator-Tick-Pakets ({@code "KSPT"}). */
    public static final int PACKET_MAGIC = 0x4B535054;

    /**
     * Bestätigter Eingabesatz eines einzelnen Ticks.
     *
     * @param tick   Simulations-Tick
     * @param inputs bestätigte Eingaben aller Spieler
     */
    public record TickFrame(long tick, int[] inputs) {

        /**
         * Erstellt eine defensive Kopie der Eingaben.
         */
        public TickFrame {
            Objects.requireNonNull(inputs, "inputs");
            inputs = inputs.clone();
        }
    }

    /**
     * Ausgabesenke für vorserialisierte Spectator-Pakete.
     */
    @FunctionalInterface
    public interface PacketSink {

        /**
         * Nimmt ein fertiges Paket entgegen. Der übergebene Puffer darf nur während des Aufrufs gelesen werden.
         *
         * @param data   Paketdaten
         * @param length gültige Nutzlänge in Bytes
         */
        void send(byte[] data, int length);
    }

    /**
     * Zuschauerseitiger Empfänger: dekodiert eintreffende Pakete, ordnet sie nach Tick-Nummer und liefert bestätigte
     * Eingaben ohne Rollback streng in aufsteigender Reihenfolge aus.
     */
    public static final class SpectatorReceiver {

        private final int expectedPlayers;
        private final Map<Long, int[]> pending = new HashMap<>();
        private long nextExpectedTick;
        private long packetsReceived;
        private long duplicatesIgnored;
        private long ticksDelivered;

        /**
         * Erzeugt einen Empfänger für eine feste Spielerzahl.
         *
         * @param expectedPlayers Anzahl Spieler im Match ({@code >= 1})
         */
        public SpectatorReceiver(int expectedPlayers) {
            if (expectedPlayers < 1) {
                throw new IllegalArgumentException("expectedPlayers muss >= 1 sein");
            }
            this.expectedPlayers = expectedPlayers;
        }

        /**
         * Verarbeitet ein vom {@link SpectatorBroadcaster} gesendetes Binärpaket.
         *
         * @param data   Paketdaten
         * @param length gültige Länge in Bytes
         * @throws IllegalArgumentException bei ungültiger Magie, Länge oder Spielerzahl
         */
        public void receivePacket(byte[] data, int length) {
            Objects.requireNonNull(data, "data");
            int expectedBytes = packetBytes(expectedPlayers);
            if (length < expectedBytes || data.length < length) {
                throw new IllegalArgumentException("Spectator-Paket zu kurz: " + length);
            }
            ByteBuffer in = ByteBuffer.wrap(data, 0, length).order(ByteOrder.BIG_ENDIAN);
            int magic = in.getInt();
            if (magic != PACKET_MAGIC) {
                throw new IllegalArgumentException("Ungültige Spectator-Paket-Magie: " + magic);
            }
            long tick = in.getLong();
            int players = in.getShort() & 0xFFFF;
            if (players != expectedPlayers) {
                throw new IllegalArgumentException("Spielerzahl passt nicht: " + players + " != " + expectedPlayers);
            }
            packetsReceived++;
            if (tick < nextExpectedTick || pending.containsKey(tick)) {
                duplicatesIgnored++;
                return;
            }
            int[] inputs = new int[players];
            for (int i = 0; i < players; i++) {
                inputs[i] = in.getInt();
            }
            pending.put(tick, inputs);
        }

        /**
         * Liefert den nächsten lückenlosen bestätigten Tick oder {@code null}, falls noch nicht eingetroffen.
         *
         * @return nächster {@link TickFrame} oder {@code null}
         */
        public TickFrame pollNextTick() {
            int[] inputs = pending.remove(nextExpectedTick);
            if (inputs == null) {
                return null;
            }
            TickFrame frame = new TickFrame(nextExpectedTick, inputs);
            nextExpectedTick++;
            ticksDelivered++;
            return frame;
        }

        /**
         * Nächster erwarteter Simulations-Tick.
         *
         * @return Tick
         */
        public long nextExpectedTick() {
            return nextExpectedTick;
        }

        /**
         * Anzahl bisher empfangener Pakete.
         *
         * @return Paketzähler
         */
        public long packetsReceived() {
            return packetsReceived;
        }

        /**
         * Anzahl ignorierter Duplikate oder veralteter Pakete.
         *
         * @return Duplikatzähler
         */
        public long duplicatesIgnored() {
            return duplicatesIgnored;
        }

        /**
         * Anzahl ausgelieferter bestätigter Ticks.
         *
         * @return Tickzähler
         */
        public long ticksDelivered() {
            return ticksDelivered;
        }

        /**
         * Anzahl aufgetretener Rollbacks (stets 0, da Zuschauer ausschließlich bestätigte Eingaben abspielen).
         *
         * @return stets {@code 0}
         */
        public long rollbackCount() {
            return 0L;
        }
    }

    private final int playerCount;
    private final int delayTicks;
    private final int ringCapacity;
    private final long[] ringTicks;
    private final int[][] ringInputs;
    private final boolean[] ringValid;
    private final byte[] encodeBuffer;
    private final ByteBuffer encoderView;
    private final Map<Integer, PacketSink> spectators = new LinkedHashMap<>();
    private PacketSink[] sinkCache = new PacketSink[0];
    private boolean sinkCacheDirty;
    private long nextPublishTick;
    private long packetsSent;
    private long bytesSent;

    /**
     * Erzeugt einen Spectator-Broadcaster.
     *
     * @param playerCount Anzahl Spieler im Match ({@code >= 1})
     * @param delayTicks  Verzögerung der Auslieferung in Ticks ({@code >= 0})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public SpectatorBroadcaster(int playerCount, int delayTicks) {
        if (playerCount < 1 || playerCount > 1024) {
            throw new IllegalArgumentException("playerCount muss in [1, 1024] liegen");
        }
        if (delayTicks < 0) {
            throw new IllegalArgumentException("delayTicks muss >= 0 sein");
        }
        this.playerCount = playerCount;
        this.delayTicks = delayTicks;
        this.ringCapacity = delayTicks + 1;
        this.ringTicks = new long[ringCapacity];
        this.ringInputs = new int[ringCapacity][playerCount];
        this.ringValid = new boolean[ringCapacity];
        this.encodeBuffer = new byte[packetBytes(playerCount)];
        this.encoderView = ByteBuffer.wrap(encodeBuffer).order(ByteOrder.BIG_ENDIAN);
    }

    /**
     * Registriert einen Zuschauer.
     *
     * @param spectatorId eindeutige Zuschauer-ID
     * @param sink        Ausgabesenke
     */
    public void addSpectator(int spectatorId, PacketSink sink) {
        Objects.requireNonNull(sink, "sink");
        spectators.put(spectatorId, sink);
        sinkCacheDirty = true;
    }

    /**
     * Entfernt einen Zuschauer.
     *
     * @param spectatorId Zuschauer-ID
     * @return {@code true}, wenn ein Zuschauer entfernt wurde
     */
    public boolean removeSpectator(int spectatorId) {
        boolean removed = spectators.remove(spectatorId) != null;
        if (removed) {
            sinkCacheDirty = true;
        }
        return removed;
    }

    /**
     * Nimmt bestätigte Eingaben eines Ticks entgegen und sendet den um {@code delayTicks} verzögerten Tick an alle
     * Zuschauer (einmalige Serialisierung für alle Empfänger).
     *
     * @param tick   fortlaufender Simulations-Tick
     * @param inputs bestätigte Eingaben der Länge {@code playerCount}
     * @return {@code true}, wenn ein verzögerter Tick ausgestrahlt wurde
     */
    public boolean publishConfirmedTick(long tick, int[] inputs) {
        Objects.requireNonNull(inputs, "inputs");
        if (inputs.length != playerCount) {
            throw new IllegalArgumentException("Erwartet " + playerCount + " Eingaben, erhalten: " + inputs.length);
        }
        if (tick != nextPublishTick) {
            throw new IllegalArgumentException("Tick muss sequenziell sein: erwartet " + nextPublishTick
                    + ", erhalten " + tick);
        }
        int slot = (int) (tick % ringCapacity);
        ringTicks[slot] = tick;
        System.arraycopy(inputs, 0, ringInputs[slot], 0, playerCount);
        ringValid[slot] = true;
        nextPublishTick++;

        long releaseTick = tick - delayTicks;
        if (releaseTick < 0L) {
            return false;
        }
        int releaseSlot = (int) (releaseTick % ringCapacity);
        if (!ringValid[releaseSlot] || ringTicks[releaseSlot] != releaseTick) {
            return false;
        }
        broadcastSlot(releaseSlot);
        ringValid[releaseSlot] = false;
        return true;
    }

    /**
     * Liefert am Spielende alle noch im Verzögerungspuffer wartenden Ticks in Reihenfolge aus.
     *
     * @return Anzahl nachträglich ausgelieferter Ticks
     */
    public int flushRemaining() {
        long startTick = Math.max(0L, nextPublishTick - delayTicks);
        int flushed = 0;
        for (long t = startTick; t < nextPublishTick; t++) {
            int slot = (int) (t % ringCapacity);
            if (ringValid[slot] && ringTicks[slot] == t) {
                broadcastSlot(slot);
                ringValid[slot] = false;
                flushed++;
            }
        }
        return flushed;
    }

    /**
     * Aktuelle Anzahl registrierter Zuschauer.
     *
     * @return Zuschauerzahl
     */
    public int spectatorCount() {
        return spectators.size();
    }

    /**
     * Konfigurierte Verzögerung in Ticks.
     *
     * @return Verzögerung
     */
    public int delayTicks() {
        return delayTicks;
    }

    /**
     * Gesamtzahl an Zuschauer versendeter Pakete.
     *
     * @return Paketzähler
     */
    public long packetsSent() {
        return packetsSent;
    }

    /**
     * Gesamtzahl an Zuschauer versendeter Bytes.
     *
     * @return Bytezähler
     */
    public long bytesSent() {
        return bytesSent;
    }

    /**
     * Größe eines serialisierten Spectator-Pakets für {@code playerCount} Spieler.
     *
     * @param playerCount Spieleranzahl
     * @return Größe in Bytes
     */
    public static int packetBytes(int playerCount) {
        return 4 + 8 + 2 + playerCount * 4;
    }

    private void broadcastSlot(int slot) {
        if (sinkCacheDirty) {
            sinkCache = spectators.values().toArray(new PacketSink[0]);
            sinkCacheDirty = false;
        }
        if (sinkCache.length == 0) {
            return;
        }
        encoderView.clear();
        encoderView.putInt(PACKET_MAGIC);
        encoderView.putLong(ringTicks[slot]);
        encoderView.putShort((short) playerCount);
        int[] inputs = ringInputs[slot];
        for (int i = 0; i < playerCount; i++) {
            encoderView.putInt(inputs[i]);
        }
        int len = encodeBuffer.length;
        for (PacketSink sink : sinkCache) {
            sink.send(encodeBuffer, len);
        }
        packetsSent += sinkCache.length;
        bytesSent += (long) sinkCache.length * len;
    }
}
