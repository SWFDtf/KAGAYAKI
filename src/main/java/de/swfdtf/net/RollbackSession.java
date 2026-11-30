package de.swfdtf.net;

import de.swfdtf.core.Xxh3;
import de.swfdtf.state.RollbackStateRing;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Objects;

/**
 * GGPO-artige Rollback-Netcode-Session für zwei Peers ({@code #5025}). Jeder Peer simuliert sofort mit seinem
 * lokalen Input (verzögert um {@link Config#inputDelay()} Ticks) und einer Vorhersage des Remote-Inputs
 * (letzter bestätigter Wert). Treffen Remote-Inputs ein, die von der Vorhersage abweichen, lädt die Session den
 * Zustand des ersten falschen Ticks aus dem {@link RollbackStateRing} und resimuliert bis zum aktuellen Tick.
 * Die Zahl vorhergesagter Ticks ist auf {@link Config#maxPredictionTicks()} begrenzt; ist das Fenster erschöpft,
 * pausiert der Peer ({@link #advanceFrame(int, long)} liefert {@code false}). Dadurch wird pro Frame nie mehr als
 * {@code maxPredictionTicks} resimuliert.
 *
 * <p>Inputs laufen redundant über {@link KagTransport.Channel#UNRELIABLE} (alle noch nicht bestätigten lokalen
 * Inputs in jeder Nachricht, plus Bestätigung der empfangenen Remote-Inputs). Für jeden endgültigen Zustand (alle
 * Inputs davor bestätigt) wird ein XXH3-64-Hash des serialisierten Zustands gebildet und mit dem Hash der Gegenstelle
 * verglichen ({@link #desyncDetected()}).</p>
 *
 * <p>Einschränkungen: genau zwei Spieler, keine Zeitsynchronisation über Frame-Vorsprung (beide Peers müssen mit
 * gleicher Tickrate laufen), Inputs sind 32-Bit-Wörter.</p>
 */
public final class RollbackSession {

    /** Größe der Input-/Hash-Ringe in Ticks. */
    public static final int INPUT_WINDOW = 256;

    private static final int MAX_INPUTS_PER_MESSAGE = 64;
    private static final byte MSG_INPUT = 1;

    /**
     * Vom Spiel bereitgestellte, deterministische Simulation.
     */
    public interface Game {

        /**
         * Simuliert einen Tick.
         *
         * @param tick   Tick
         * @param inputs Input je Spieler (Index 0 und 1; nur während des Aufrufs gültig)
         */
        void advance(long tick, int[] inputs);

        /**
         * Serialisiert den Zustand ab der aktuellen Position (deterministisch, byte-identisch auf allen Peers).
         *
         * @param out Zielpuffer
         */
        void saveState(ByteBuffer out);

        /**
         * Stellt einen mit {@link #saveState(ByteBuffer)} geschriebenen Zustand wieder her.
         *
         * @param in Quellpuffer
         */
        void loadState(ByteBuffer in);
    }

    /** Empfänger endgültiger Zustands-Hashes. */
    @FunctionalInterface
    public interface ChecksumListener {

        /**
         * Wird für jeden endgültigen Zustand genau einmal in aufsteigender Tick-Reihenfolge aufgerufen.
         *
         * @param tick Tick des Zustands (Zustand vor der Simulation dieses Ticks)
         * @param hash XXH3-64 des serialisierten Zustands
         */
        void onConfirmed(long tick, long hash);
    }

    /**
     * Session-Konfiguration.
     *
     * @param inputDelay         Input-Verzögerung in Ticks {@code [0, 32]}
     * @param maxPredictionTicks maximale Anzahl vorhergesagter Ticks {@code [1, 32]}
     * @param maxStateBytes      maximale Zustandsgröße in Bytes
     */
    public record Config(int inputDelay, int maxPredictionTicks, int maxStateBytes) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Config {
            if (inputDelay < 0 || inputDelay > 32 || maxPredictionTicks < 1 || maxPredictionTicks > 32
                    || maxStateBytes < 1) {
                throw new IllegalArgumentException("Ungültige Rollback-Konfiguration");
            }
        }

        /**
         * Standard: 2 Ticks Input-Delay, 8 Ticks Vorhersage, 64 KiB Zustand.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(2, 8, 64 * 1024);
        }
    }

    private final Game game;
    private final KagTransport transport;
    private final int localPlayer;
    private final Config config;
    private final RollbackStateRing ring;
    private final ByteBuffer stateBuffer;
    private final byte[] stateArray;
    private final int[] frameInputs = new int[2];
    private final int[] localInputs = new int[INPUT_WINDOW];
    private final int[] remoteInputs = new int[INPUT_WINDOW];
    private final long[] remoteInputTick = new long[INPUT_WINDOW];
    private final int[] usedRemote = new int[INPUT_WINDOW];
    private final long[] localHash = new long[INPUT_WINDOW];
    private final long[] localHashTick = new long[INPUT_WINDOW];
    private final long[] remoteHash = new long[INPUT_WINDOW];
    private final long[] remoteHashTick = new long[INPUT_WINDOW];
    private final KagTransport.MessageHandler handler = this::onMessage;
    private ChecksumListener checksumListener;
    private long currentTick;
    private long localKnown;
    private long remoteKnown;
    private long remoteAckedLocal;
    private long nextFinalTick;
    private long lastFinalHash;
    private long firstMismatch = Long.MAX_VALUE;
    private int lastFrameResimulated;
    private int maxResimulated;
    private long totalRollbacks;
    private long totalResimulatedTicks;
    private long stalledFrames;
    private long checksumsCompared;
    private boolean desync;
    private long desyncTick = -1;

    /**
     * Erzeugt eine Session.
     *
     * @param game        deterministische Simulation
     * @param transport   Transport zur Gegenstelle
     * @param localPlayer lokaler Spielerindex (0 oder 1)
     * @param config      Konfiguration
     * @throws IllegalArgumentException bei ungültigem Spielerindex
     */
    public RollbackSession(Game game, KagTransport transport, int localPlayer, Config config) {
        if (localPlayer != 0 && localPlayer != 1) {
            throw new IllegalArgumentException("localPlayer muss 0 oder 1 sein");
        }
        this.game = Objects.requireNonNull(game, "game");
        this.transport = Objects.requireNonNull(transport, "transport");
        this.localPlayer = localPlayer;
        this.config = Objects.requireNonNull(config, "config");
        this.ring = new RollbackStateRing(config.maxPredictionTicks() + 4, config.maxStateBytes());
        this.stateArray = new byte[config.maxStateBytes()];
        this.stateBuffer = ByteBuffer.wrap(stateArray);
        Arrays.fill(remoteInputTick, -1);
        Arrays.fill(localHashTick, -1);
        Arrays.fill(remoteHashTick, -1);
        for (int t = 0; t < config.inputDelay(); t++) {
            remoteInputTick[t] = t;
        }
        this.localKnown = config.inputDelay();
        this.remoteKnown = config.inputDelay();
        this.remoteAckedLocal = config.inputDelay();
    }

    /**
     * Setzt den Empfänger endgültiger Zustands-Hashes.
     *
     * @param listener Empfänger oder {@code null}
     */
    public void setChecksumListener(ChecksumListener listener) {
        this.checksumListener = listener;
    }

    /**
     * Führt einen Frame aus: Netzwerk empfangen, ggf. Rollback + Resimulation, einen Tick mit dem lokalen Input
     * simulieren (falls das Vorhersagefenster es erlaubt), Inputs senden.
     *
     * @param localInput lokaler Input dieses Frames (wirkt in Tick {@code currentTick + inputDelay})
     * @param nowMillis  aktuelle Zeit in Millisekunden
     * @return {@code true}, wenn ein neuer Tick simuliert wurde; {@code false}, wenn der Peer warten musste
     */
    public boolean advanceFrame(int localInput, long nowMillis) {
        transport.poll(nowMillis, handler);
        lastFrameResimulated = 0;
        if (firstMismatch < currentTick) {
            rollback(firstMismatch);
        }
        firstMismatch = Long.MAX_VALUE;
        confirmFinalStates();
        boolean advanced = currentTick - remoteKnown < config.maxPredictionTicks();
        if (advanced) {
            localInputs[(int) (localKnown % INPUT_WINDOW)] = localInput;
            localKnown++;
            simulate(currentTick);
            currentTick++;
            confirmFinalStates();
        } else {
            stalledFrames++;
        }
        sendInputs();
        transport.flush(nowMillis);
        return advanced;
    }

    private void rollback(long fromTick) {
        stateBuffer.clear();
        if (ring.load(fromTick, stateBuffer) < 0) {
            throw new IllegalStateException("Zustand für Tick " + fromTick + " nicht mehr im Ring");
        }
        stateBuffer.flip();
        game.loadState(stateBuffer);
        int count = (int) (currentTick - fromTick);
        for (long t = fromTick; t < currentTick; t++) {
            simulate(t);
        }
        lastFrameResimulated = count;
        maxResimulated = Math.max(maxResimulated, count);
        totalRollbacks++;
        totalResimulatedTicks += count;
    }

    private void simulate(long tick) {
        stateBuffer.clear();
        game.saveState(stateBuffer);
        stateBuffer.flip();
        ring.save(tick, stateBuffer);
        int idx = (int) (tick % INPUT_WINDOW);
        int remote;
        if (tick < remoteKnown) {
            remote = remoteInputs[idx];
        } else {
            remote = remoteKnown > 0 ? remoteInputs[(int) ((remoteKnown - 1) % INPUT_WINDOW)] : 0;
        }
        usedRemote[idx] = remote;
        frameInputs[localPlayer] = tick < config.inputDelay() ? 0 : localInputs[idx];
        frameInputs[1 - localPlayer] = remote;
        game.advance(tick, frameInputs);
    }

    private void confirmFinalStates() {
        long limit = Math.min(currentTick - 1, remoteKnown);
        while (nextFinalTick <= limit) {
            long tick = nextFinalTick;
            stateBuffer.clear();
            int length = ring.load(tick, stateBuffer);
            if (length < 0) {
                throw new IllegalStateException("Endgültiger Zustand " + tick + " nicht mehr im Ring");
            }
            long hash = Xxh3.hash64(stateArray, 0, length, 0);
            int idx = (int) (tick % INPUT_WINDOW);
            localHash[idx] = hash;
            localHashTick[idx] = tick;
            if (remoteHashTick[idx] == tick) {
                compare(tick, hash, remoteHash[idx]);
            }
            lastFinalHash = hash;
            nextFinalTick++;
            if (checksumListener != null) {
                checksumListener.onConfirmed(tick, hash);
            }
        }
    }

    private void compare(long tick, long local, long remote) {
        checksumsCompared++;
        if (local != remote && !desync) {
            desync = true;
            desyncTick = tick;
        }
    }

    private void sendInputs() {
        long start = Math.max(remoteAckedLocal, localKnown - MAX_INPUTS_PER_MESSAGE);
        int count = (int) (localKnown - start);
        ByteBuffer msg = ByteBuffer.allocate(1 + 8 + 8 + 1 + 4 * count + 8 + 8);
        msg.put(MSG_INPUT);
        msg.putLong(remoteKnown);
        msg.putLong(start);
        msg.put((byte) count);
        for (long t = start; t < localKnown; t++) {
            msg.putInt(localInputs[(int) (t % INPUT_WINDOW)]);
        }
        msg.putLong(nextFinalTick - 1);
        msg.putLong(lastFinalHash);
        transport.send(KagTransport.Channel.UNRELIABLE, msg.array());
    }

    private void onMessage(KagTransport.Channel channel, byte[] payload) {
        ByteBuffer in = ByteBuffer.wrap(payload);
        if (payload.length < 34 || in.get() != MSG_INPUT) {
            return;
        }
        long ack = in.getLong();
        remoteAckedLocal = Math.max(remoteAckedLocal, Math.min(ack, localKnown));
        long start = in.getLong();
        int count = in.get() & 0xFF;
        for (int i = 0; i < count; i++) {
            long tick = start + i;
            int value = in.getInt();
            if (tick >= remoteKnown && tick < remoteKnown + INPUT_WINDOW - 1) {
                int idx = (int) (tick % INPUT_WINDOW);
                remoteInputs[idx] = value;
                remoteInputTick[idx] = tick;
            }
        }
        while (remoteInputTick[(int) (remoteKnown % INPUT_WINDOW)] == remoteKnown) {
            int idx = (int) (remoteKnown % INPUT_WINDOW);
            if (remoteKnown < currentTick && usedRemote[idx] != remoteInputs[idx]) {
                firstMismatch = Math.min(firstMismatch, remoteKnown);
            }
            remoteKnown++;
        }
        long hashTick = in.getLong();
        long hash = in.getLong();
        if (hashTick >= 0) {
            int idx = (int) (hashTick % INPUT_WINDOW);
            remoteHash[idx] = hash;
            remoteHashTick[idx] = hashTick;
            if (localHashTick[idx] == hashTick) {
                compare(hashTick, localHash[idx], hash);
            }
        }
    }

    /**
     * Nächster zu simulierender Tick (= Anzahl simulierter Ticks).
     *
     * @return Tick
     */
    public long currentTick() {
        return currentTick;
    }

    /**
     * Anzahl lückenlos bekannter Remote-Inputs (Ticks {@code < remoteConfirmedTicks()} sind bestätigt).
     *
     * @return Anzahl
     */
    public long remoteConfirmedTicks() {
        return remoteKnown;
    }

    /**
     * Erster noch nicht endgültige Zustand.
     *
     * @return Tick
     */
    public long nextUnconfirmedState() {
        return nextFinalTick;
    }

    /**
     * Im letzten Frame resimulierte Ticks.
     *
     * @return Anzahl
     */
    public int lastFrameResimulatedTicks() {
        return lastFrameResimulated;
    }

    /**
     * Maximum der in einem Frame resimulierten Ticks.
     *
     * @return Anzahl
     */
    public int maxResimulatedTicks() {
        return maxResimulated;
    }

    /**
     * Anzahl der Rollbacks.
     *
     * @return Anzahl
     */
    public long totalRollbacks() {
        return totalRollbacks;
    }

    /**
     * Summe aller resimulierten Ticks.
     *
     * @return Anzahl
     */
    public long totalResimulatedTicks() {
        return totalResimulatedTicks;
    }

    /**
     * Frames, in denen wegen erschöpften Vorhersagefensters nicht simuliert wurde.
     *
     * @return Anzahl
     */
    public long stalledFrames() {
        return stalledFrames;
    }

    /**
     * Anzahl verglichener Zustands-Hashes mit der Gegenstelle.
     *
     * @return Anzahl
     */
    public long checksumsCompared() {
        return checksumsCompared;
    }

    /**
     * Ob ein abweichender Zustands-Hash erkannt wurde.
     *
     * @return {@code true} bei Desync
     */
    public boolean desyncDetected() {
        return desync;
    }

    /**
     * Erster Tick mit abweichendem Hash.
     *
     * @return Tick oder {@code -1}
     */
    public long desyncTick() {
        return desyncTick;
    }

    /**
     * Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }
}
