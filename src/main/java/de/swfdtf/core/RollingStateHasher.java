package de.swfdtf.core;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Inkrementelle 64-Bit-Prüfsumme des Simulationszustands pro Logik-Tick auf {@link Xxh3}-Basis ({@code #2245}).
 *
 * <p>Der Variablenbestand (z. B. {@code StateStore.snapshotMap()} aus {@code de.swfdtf.state}) wird nicht pro Tick
 * neu gehasht: Jede Variable trägt einen gemischten Einzelhash bei, deren Summe (mod 2<sup>64</sup>) als
 * reihenfolgeunabhängiger Digest bei {@link #putVariable}/{@link #removeVariable} in O(1) nachgeführt wird.
 * {@link #tick} kombiniert diesen Digest mit Tick-Nummer, Script-PC, RNG-State und den Minigame-Entity-Daten in
 * einem wiederverwendeten Puffer und hasht ihn mit dem vorherigen Tick-Hash als Seed — dadurch ist der Hash
 * rollierend (jede frühere Abweichung bleibt in allen Folgehashes sichtbar) und der Tick-Pfad allokationsfrei.</p>
 *
 * <p>Werte werden über Typname und {@link String#valueOf(Object)} kanonisiert; verschachtelte Collections müssen
 * daher eine deterministische {@code toString}-Reihenfolge besitzen (siehe {@link DeterministicCollections}).</p>
 */
@Deterministic
public final class RollingStateHasher {

    private static final VarHandle LONG_LE =
            MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);
    private static final int HEADER_LONGS = 4;
    private static final long MIX_PRIME = 0x9E3779B97F4A7C15L;

    private final Map<String, Long> contributions = new HashMap<>();
    private long variableDigest;
    private long rollingHash;
    private byte[] buffer = new byte[HEADER_LONGS * Long.BYTES + 64 * Long.BYTES];

    /**
     * Erzeugt einen Hasher mit Start-Seed {@code 0}.
     */
    public RollingStateHasher() {
    }

    /**
     * Setzt oder ändert eine Variable (O(1) bezogen auf die Variablenzahl).
     *
     * @param key   Variablenname
     * @param value Wert; {@code null} entfernt die Variable
     */
    public void putVariable(String key, Object value) {
        Objects.requireNonNull(key, "key");
        if (value == null) {
            removeVariable(key);
            return;
        }
        long contribution = contribution(key, value);
        Long previous = contributions.put(key, contribution);
        if (previous != null) {
            variableDigest -= previous;
        }
        variableDigest += contribution;
    }

    /**
     * Entfernt eine Variable.
     *
     * @param key Variablenname
     */
    public void removeVariable(String key) {
        Long previous = contributions.remove(Objects.requireNonNull(key, "key"));
        if (previous != null) {
            variableDigest -= previous;
        }
    }

    /**
     * Ersetzt den gesamten Variablenbestand (z. B. nach Laden eines Spielstands).
     *
     * @param snapshot alle Variablen; die Iterationsreihenfolge ist für das Ergebnis unerheblich
     */
    public void syncVariables(Map<String, ?> snapshot) {
        contributions.clear();
        variableDigest = 0L;
        for (Map.Entry<String, ?> entry : snapshot.entrySet()) {
            putVariable(entry.getKey(), entry.getValue());
        }
    }

    /**
     * Berechnet den rollierenden Hash eines Logik-Ticks.
     *
     * @param tick        Tick-Nummer
     * @param scriptPc    aktiver Script-Programmzähler (z. B. Label-Hash und Statement-Index kombiniert)
     * @param rngState    interner Zustand des deterministischen PRNG
     * @param entities    Entity-Zustand der Minigame-Simulation (z. B. Fixed-Point-Positionen)
     * @param entityLongs Anzahl gültiger Einträge in {@code entities}
     * @return neuer rollierender 64-Bit-Hash
     */
    public long tick(long tick, long scriptPc, long rngState, long[] entities, int entityLongs) {
        Objects.checkFromIndexSize(0, entityLongs, entities.length);
        int length = (HEADER_LONGS + entityLongs) * Long.BYTES;
        if (buffer.length < length) {
            buffer = new byte[length];
        }
        byte[] out = buffer;
        LONG_LE.set(out, 0, tick);
        LONG_LE.set(out, 8, variableDigest);
        LONG_LE.set(out, 16, scriptPc);
        LONG_LE.set(out, 24, rngState);
        int offset = HEADER_LONGS * Long.BYTES;
        for (int i = 0; i < entityLongs; i++, offset += Long.BYTES) {
            LONG_LE.set(out, offset, entities[i]);
        }
        rollingHash = Xxh3.hash64(out, 0, length, rollingHash);
        return rollingHash;
    }

    /**
     * Reihenfolgeunabhängiger Digest aller Variablen.
     *
     * @return Summe der Variablenbeiträge (mod 2<sup>64</sup>)
     */
    public long variableDigest() {
        return variableDigest;
    }

    /**
     * Zuletzt berechneter rollierender Hash.
     *
     * @return Hash oder {@code 0} vor dem ersten Tick
     */
    public long current() {
        return rollingHash;
    }

    /**
     * Anzahl gehashter Variablen.
     *
     * @return Variablenzahl
     */
    public int variableCount() {
        return contributions.size();
    }

    /**
     * Setzt den rollierenden Hash zurück (Variablen bleiben erhalten), z. B. bei Replay-Start.
     *
     * @param seed neuer Start-Seed
     */
    public void reset(long seed) {
        rollingHash = seed;
    }

    private static long contribution(String key, Object value) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        long keyHash = Xxh3.hash64(keyBytes, 0, keyBytes.length, 0L);
        byte[] valueBytes = (value.getClass().getName() + ':' + value).getBytes(StandardCharsets.UTF_8);
        long valueHash = Xxh3.hash64(valueBytes, 0, valueBytes.length, keyHash);
        // Mischen, damit sich gleiche Beiträge verschiedener Schlüssel nicht trivial aufheben.
        long mixed = (valueHash ^ (valueHash >>> 31)) * MIX_PRIME;
        return mixed ^ (mixed >>> 29) ^ keyHash;
    }
}
