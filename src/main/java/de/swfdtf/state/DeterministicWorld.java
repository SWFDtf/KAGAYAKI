package de.swfdtf.state;

import de.swfdtf.math.SplitMix64;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Deterministische Simulations-Schicht ({@code #5023}): Spiellogik läuft in einem festen Tick über registrierte
 * {@link TickSystem}e in Registrierungsreihenfolge, Entitäten werden stets in aufsteigender Slot-Reihenfolge
 * besucht, alle Komponenten sind Q16.16-Festkommawerte ({@link de.swfdtf.math.FixedPoint}) und der Zufall stammt aus
 * einem geseedeten SplitMix64-Strom. Damit ergeben identische Eingaben auf jeder JVM identische Zustände.
 *
 * <p>Jede Entität besitzt die Komponenten Position ({@code x}, {@code y}), Geschwindigkeit ({@code vx}, {@code vy})
 * und ein freies Datenfeld ({@code data}). Neue Entitäten belegen immer den kleinsten freien Slot. Der Zustand lässt
 * sich in ein festes Binär-Layout schreiben ({@link #writeTo(ByteBuffer)}) – jede Entität hat einen festen Offset,
 * sodass unveränderte Entitäten in Rollback-Snapshots ({@link RollbackStateRing}) byte-identisch bleiben.</p>
 */
public final class DeterministicWorld {

    /** Magic des Binär-Layouts ({@code "KDW1"}). */
    public static final int MAGIC = 0x4B445731;

    /** Größe des Kopfes im Binär-Layout in Bytes. */
    public static final int HEADER_BYTES = 24;

    /** Bytes je Entitäts-Slot im Binär-Layout. */
    public static final int SLOT_BYTES = 24;

    /**
     * Ein System der Spiellogik; wird einmal pro Tick in Registrierungsreihenfolge aufgerufen.
     */
    @FunctionalInterface
    public interface TickSystem {

        /**
         * Führt das System für einen Tick aus.
         *
         * @param world Welt
         * @param tick  aktueller Tick (vor dem Hochzählen)
         * @param input Eingabewort dieses Ticks
         */
        void tick(DeterministicWorld world, long tick, long input);
    }

    private final int capacity;
    private final boolean[] alive;
    private final int[] posX;
    private final int[] posY;
    private final int[] velX;
    private final int[] velY;
    private final int[] data;
    private final List<TickSystem> systems = new ArrayList<>();
    private int entityCount;
    private long tick;
    private long rngState;

    /**
     * Erzeugt eine leere Welt.
     *
     * @param seed     Startwert des Zufallsstroms
     * @param capacity maximale Anzahl Entitäten
     * @throws IllegalArgumentException bei nicht positiver Kapazität
     */
    public DeterministicWorld(long seed, int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity muss positiv sein");
        }
        this.capacity = capacity;
        this.alive = new boolean[capacity];
        this.posX = new int[capacity];
        this.posY = new int[capacity];
        this.velX = new int[capacity];
        this.velY = new int[capacity];
        this.data = new int[capacity];
        this.rngState = seed;
    }

    /**
     * Registriert ein System; die Ausführungsreihenfolge entspricht der Registrierungsreihenfolge.
     *
     * @param system System
     * @return diese Welt
     */
    public DeterministicWorld addSystem(TickSystem system) {
        systems.add(Objects.requireNonNull(system, "system"));
        return this;
    }

    /**
     * Erzeugt eine Entität im kleinsten freien Slot.
     *
     * @param x     Position x (Q16.16)
     * @param y     Position y (Q16.16)
     * @param vx    Geschwindigkeit x (Q16.16 je Tick)
     * @param vy    Geschwindigkeit y (Q16.16 je Tick)
     * @param value freies Datenfeld
     * @return Entitäts-ID (= Slot) oder {@code -1}, wenn die Welt voll ist
     */
    public int spawn(int x, int y, int vx, int vy, int value) {
        if (entityCount == capacity) {
            return -1;
        }
        for (int id = 0; id < capacity; id++) {
            if (!alive[id]) {
                alive[id] = true;
                posX[id] = x;
                posY[id] = y;
                velX[id] = vx;
                velY[id] = vy;
                data[id] = value;
                entityCount++;
                return id;
            }
        }
        return -1;
    }

    /**
     * Entfernt eine Entität.
     *
     * @param id Entitäts-ID
     * @return {@code true}, wenn sie lebte
     */
    public boolean despawn(int id) {
        if (!isAlive(id)) {
            return false;
        }
        alive[id] = false;
        posX[id] = 0;
        posY[id] = 0;
        velX[id] = 0;
        velY[id] = 0;
        data[id] = 0;
        entityCount--;
        return true;
    }

    /**
     * Führt einen Tick aus: alle Systeme in Registrierungsreihenfolge, danach wird der Tick hochgezählt.
     *
     * @param input Eingabewort dieses Ticks (vom Input-Tape)
     */
    public void step(long input) {
        for (int i = 0; i < systems.size(); i++) {
            systems.get(i).tick(this, tick, input);
        }
        tick++;
    }

    /**
     * Spielt ein komplettes Input-Tape ab.
     *
     * @param tape Eingabewort je Tick
     */
    public void run(long[] tape) {
        for (long input : tape) {
            step(input);
        }
    }

    /**
     * Liefert die nächste lebende Entität ab einer ID (stabile Iteration in aufsteigender Reihenfolge).
     *
     * @param fromId erste zu prüfende ID
     * @return ID oder {@code -1}
     */
    public int nextAlive(int fromId) {
        for (int id = Math.max(0, fromId); id < capacity; id++) {
            if (alive[id]) {
                return id;
            }
        }
        return -1;
    }

    /**
     * Prüft, ob eine Entität lebt.
     *
     * @param id Entitäts-ID
     * @return {@code true}, wenn lebendig
     */
    public boolean isAlive(int id) {
        return id >= 0 && id < capacity && alive[id];
    }

    /**
     * Nächster 64-Bit-Zufallswert (SplitMix64).
     *
     * @return Zufallswert
     */
    public long nextRandom() {
        rngState += SplitMix64.GOLDEN_GAMMA;
        return SplitMix64.mix64(rngState);
    }

    /**
     * Gleichverteilte Ganzzahl in {@code [0, bound)} (Multiplikationsverfahren, plattformunabhängig).
     *
     * @param bound obere Grenze (exklusiv, positiv)
     * @return Zufallszahl
     * @throws IllegalArgumentException bei nicht positiver Grenze
     */
    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound muss positiv sein");
        }
        return (int) (((nextRandom() >>> 32) * bound) >>> 32);
    }

    /**
     * Position x.
     *
     * @param id Entitäts-ID
     * @return Q16.16-Wert
     */
    public int x(int id) {
        return posX[id];
    }

    /**
     * Position y.
     *
     * @param id Entitäts-ID
     * @return Q16.16-Wert
     */
    public int y(int id) {
        return posY[id];
    }

    /**
     * Geschwindigkeit x.
     *
     * @param id Entitäts-ID
     * @return Q16.16-Wert je Tick
     */
    public int vx(int id) {
        return velX[id];
    }

    /**
     * Geschwindigkeit y.
     *
     * @param id Entitäts-ID
     * @return Q16.16-Wert je Tick
     */
    public int vy(int id) {
        return velY[id];
    }

    /**
     * Freies Datenfeld.
     *
     * @param id Entitäts-ID
     * @return Wert
     */
    public int data(int id) {
        return data[id];
    }

    /**
     * Setzt die Position.
     *
     * @param id Entitäts-ID
     * @param x  Q16.16
     * @param y  Q16.16
     */
    public void setPosition(int id, int x, int y) {
        posX[id] = x;
        posY[id] = y;
    }

    /**
     * Setzt die Geschwindigkeit.
     *
     * @param id Entitäts-ID
     * @param vx Q16.16 je Tick
     * @param vy Q16.16 je Tick
     */
    public void setVelocity(int id, int vx, int vy) {
        velX[id] = vx;
        velY[id] = vy;
    }

    /**
     * Setzt das freie Datenfeld.
     *
     * @param id    Entitäts-ID
     * @param value Wert
     */
    public void setData(int id, int value) {
        data[id] = value;
    }

    /**
     * Aktueller Tick (Anzahl ausgeführter Ticks).
     *
     * @return Tick
     */
    public long tick() {
        return tick;
    }

    /**
     * Anzahl lebender Entitäten.
     *
     * @return Anzahl
     */
    public int entityCount() {
        return entityCount;
    }

    /**
     * Maximale Anzahl Entitäten.
     *
     * @return Kapazität
     */
    public int capacity() {
        return capacity;
    }

    /**
     * Deterministischer 64-Bit-Zustands-Hash über Tick, Zufallszustand und alle lebenden Entitäten in Slot-Reihenfolge.
     *
     * @return Hash
     */
    public long stateHash() {
        long h = mixIn(0x4B445731L, tick);
        h = mixIn(h, rngState);
        h = mixIn(h, entityCount);
        for (int id = 0; id < capacity; id++) {
            if (alive[id]) {
                h = mixIn(h, id);
                h = mixIn(h, ((long) posX[id] << 32) | (posY[id] & 0xFFFFFFFFL));
                h = mixIn(h, ((long) velX[id] << 32) | (velY[id] & 0xFFFFFFFFL));
                h = mixIn(h, data[id]);
            }
        }
        return h;
    }

    /**
     * Größe des Binär-Layouts in Bytes.
     *
     * @return {@code HEADER_BYTES + capacity * SLOT_BYTES}
     */
    public int serializedSize() {
        return HEADER_BYTES + capacity * SLOT_BYTES;
    }

    /**
     * Schreibt den Zustand ab der aktuellen Position (festes Layout, Big-Endian); Systeme werden nicht serialisiert.
     *
     * @param out Zielpuffer mit mindestens {@link #serializedSize()} freien Bytes
     */
    public void writeTo(ByteBuffer out) {
        out.putInt(MAGIC);
        out.putInt(capacity);
        out.putLong(tick);
        out.putLong(rngState);
        for (int id = 0; id < capacity; id++) {
            out.putInt(alive[id] ? 1 : 0);
            out.putInt(posX[id]);
            out.putInt(posY[id]);
            out.putInt(velX[id]);
            out.putInt(velY[id]);
            out.putInt(data[id]);
        }
    }

    /**
     * Liest einen mit {@link #writeTo(ByteBuffer)} geschriebenen Zustand ab der aktuellen Position.
     *
     * @param in Quellpuffer
     * @throws IllegalArgumentException bei falscher Magic oder abweichender Kapazität
     */
    public void readFrom(ByteBuffer in) {
        if (in.getInt() != MAGIC) {
            throw new IllegalArgumentException("Kein DeterministicWorld-Zustand");
        }
        if (in.getInt() != capacity) {
            throw new IllegalArgumentException("Kapazität weicht ab");
        }
        tick = in.getLong();
        rngState = in.getLong();
        int count = 0;
        for (int id = 0; id < capacity; id++) {
            alive[id] = in.getInt() != 0;
            posX[id] = in.getInt();
            posY[id] = in.getInt();
            velX[id] = in.getInt();
            velY[id] = in.getInt();
            data[id] = in.getInt();
            if (alive[id]) {
                count++;
            }
        }
        entityCount = count;
    }

    private static long mixIn(long hash, long value) {
        return SplitMix64.mix64(hash ^ (value + SplitMix64.GOLDEN_GAMMA + (hash << 6) + (hash >>> 2)));
    }
}
