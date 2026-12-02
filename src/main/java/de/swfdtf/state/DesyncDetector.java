package de.swfdtf.state;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.TreeMap;

/**
 * Desync-Erkennung per Zustands-Prüfsummen ({@code #5043}): Jeder Peer protokolliert pro Tick einen Hash seines
 * deterministischen Zustands, tauscht aber nur alle {@code interval} Ticks eine {@link Checksum} mit den anderen
 * Peers aus. Weicht eine empfangene Prüfsumme von der lokalen ab, wird ein {@link Desync} gemeldet; mit den
 * Tick-Hashes des Fensters zwischen letztem übereinstimmendem und abweichendem Prüfpunkt
 * ({@link #resolve(String, long, long[])}) ergibt sich der exakte erste abweichende Tick.
 *
 * <p>Hashes werden über rohe Bitmuster gebildet ({@link #hashFloats(float[])}), es gibt keine Toleranz: schon ein
 * einziges ULP Unterschied ist ein Desync.</p>
 */
public final class DesyncDetector {

    /**
     * Periodisch ausgetauschte Prüfsumme.
     *
     * @param tick Tick, auf den sich der Hash bezieht
     * @param hash Zustands-Hash nach diesem Tick
     */
    public record Checksum(long tick, long hash) {
    }

    /**
     * Erkannte Abweichung gegenüber einem Peer.
     *
     * @param peer           Peer, dessen Prüfsumme abwich
     * @param checkpointTick Prüfpunkt, an dem die Abweichung bemerkt wurde
     * @param lastAgreedTick letzter übereinstimmender Prüfpunkt ({@code -1}, falls keiner existiert)
     */
    public record Desync(String peer, long checkpointTick, long lastAgreedTick) {
    }

    private final int interval;
    private final int historyTicks;
    private final long[] ringTicks;
    private final long[] ringHashes;
    private final Map<String, TreeMap<Long, Long>> pending = new HashMap<>();
    private final Map<String, Long> lastAgreed = new HashMap<>();
    private final Map<String, Desync> desyncs = new HashMap<>();
    private final List<Desync> detected = new ArrayList<>();
    private long firstDivergent = -1;

    /**
     * Erzeugt einen Detektor.
     *
     * @param interval     Abstand der Prüfpunkte in Ticks
     * @param historyTicks Länge der lokalen Tick-Hash-Historie (muss Intervall plus Netzwerklatenz abdecken)
     * @throws IllegalArgumentException bei nicht positiven Parametern
     */
    public DesyncDetector(int interval, int historyTicks) {
        if (interval <= 0 || historyTicks <= 0) {
            throw new IllegalArgumentException("interval und historyTicks müssen positiv sein");
        }
        this.interval = interval;
        this.historyTicks = historyTicks;
        this.ringTicks = new long[historyTicks];
        this.ringHashes = new long[historyTicks];
        Arrays.fill(ringTicks, -1L);
    }

    /**
     * Hash über die rohen Bitmuster von Gleitkommawerten (keine Toleranz, {@code -0.0} und {@code NaN}-Varianten
     * werden unterschieden).
     *
     * @param values Zustandswerte
     * @return 64-Bit-Hash
     */
    public static long hashFloats(float[] values) {
        long h = 0xCBF29CE484222325L;
        for (float v : values) {
            h ^= Float.floatToRawIntBits(v) & 0xFFFFFFFFL;
            h *= 0x100000001B3L;
            h ^= h >>> 29;
        }
        return h;
    }

    /**
     * Protokolliert den lokalen Hash eines Ticks.
     *
     * @param tick Tick (aufsteigend, lückenlos)
     * @param hash Zustands-Hash nach diesem Tick
     * @return Prüfsumme zum Versenden, wenn der Tick ein Prüfpunkt ist, sonst leer
     */
    public Optional<Checksum> recordLocal(long tick, long hash) {
        int slot = (int) Math.floorMod(tick, (long) historyTicks);
        ringTicks[slot] = tick;
        ringHashes[slot] = hash;
        if (tick % interval != 0) {
            return Optional.empty();
        }
        for (Map.Entry<String, TreeMap<Long, Long>> e : pending.entrySet()) {
            Long remote = e.getValue().remove(tick);
            if (remote != null) {
                compare(e.getKey(), tick, remote, hash);
            }
        }
        return Optional.of(new Checksum(tick, hash));
    }

    /**
     * Verarbeitet eine von einem Peer empfangene Prüfsumme; liegt der Tick lokal noch nicht vor, wird sie
     * vorgemerkt und beim Erreichen des Ticks verglichen.
     *
     * @param peer     absendender Peer
     * @param checksum empfangene Prüfsumme
     */
    public void receive(String peer, Checksum checksum) {
        OptionalLong local = localHash(checksum.tick());
        if (local.isPresent()) {
            compare(peer, checksum.tick(), checksum.hash(), local.getAsLong());
        } else {
            pending.computeIfAbsent(peer, p -> new TreeMap<>()).put(checksum.tick(), checksum.hash());
        }
    }

    private void compare(String peer, long tick, long remote, long local) {
        if (desyncs.containsKey(peer)) {
            return;
        }
        if (remote == local) {
            lastAgreed.merge(peer, tick, Math::max);
            return;
        }
        Desync d = new Desync(peer, tick, lastAgreed.getOrDefault(peer, -1L));
        desyncs.put(peer, d);
        detected.add(d);
    }

    private OptionalLong localHash(long tick) {
        int slot = (int) Math.floorMod(tick, (long) historyTicks);
        return ringTicks[slot] == tick ? OptionalLong.of(ringHashes[slot]) : OptionalLong.empty();
    }

    /**
     * Lokale Tick-Hashes eines Fensters (Antwort auf die Anfrage eines Peers nach einer Abweichung).
     *
     * @param fromTick erster Tick (einschließlich)
     * @param toTick   letzter Tick (einschließlich)
     * @return Hashes in Tick-Reihenfolge
     * @throws IllegalArgumentException wenn ein Tick des Fensters nicht mehr in der Historie liegt
     */
    public long[] localHistory(long fromTick, long toTick) {
        long[] out = new long[(int) (toTick - fromTick + 1)];
        for (long t = fromTick; t <= toTick; t++) {
            OptionalLong h = localHash(t);
            if (h.isEmpty()) {
                throw new IllegalArgumentException("Tick " + t + " nicht mehr in der Historie");
            }
            out[(int) (t - fromTick)] = h.getAsLong();
        }
        return out;
    }

    /**
     * Bestimmt aus den Tick-Hashes eines Peers den ersten abweichenden Tick.
     *
     * @param peer       Peer mit gemeldetem {@link Desync}
     * @param fromTick   erster Tick von {@code peerHashes}
     * @param peerHashes Tick-Hashes des Peers ab {@code fromTick}
     * @return erster Tick mit abweichendem Hash, leer wenn das Fenster keine Abweichung zeigt
     */
    public OptionalLong resolve(String peer, long fromTick, long[] peerHashes) {
        for (int i = 0; i < peerHashes.length; i++) {
            OptionalLong local = localHash(fromTick + i);
            if (local.isPresent() && local.getAsLong() != peerHashes[i]) {
                long tick = fromTick + i;
                if (firstDivergent < 0 || tick < firstDivergent) {
                    firstDivergent = tick;
                }
                return OptionalLong.of(tick);
            }
        }
        return OptionalLong.empty();
    }

    /**
     * Alle bisher gemeldeten Abweichungen (je Peer höchstens eine, in Erkennungsreihenfolge).
     *
     * @return unveränderliche Liste
     */
    public List<Desync> desyncs() {
        return Collections.unmodifiableList(detected);
    }

    /**
     * Erster per {@link #resolve(String, long, long[])} bestätigter abweichender Tick.
     *
     * @return Tick oder leer
     */
    public OptionalLong firstDivergentTick() {
        return firstDivergent < 0 ? OptionalLong.empty() : OptionalLong.of(firstDivergent);
    }

    /**
     * Prüfpunkt-Abstand.
     *
     * @return Ticks zwischen zwei Prüfsummen
     */
    public int interval() {
        return interval;
    }
}
