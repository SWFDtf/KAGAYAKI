package de.swfdtf.core;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tick-genaue Aufzeichnung aller Spieler-Inputs, Choice-Indizes und PRNG-Abrufe eines
 * {@link DeterministicGameLoop} ({@code #2227}).
 *
 * <p>Events sind nach Tick sortiert und tragen einen 64-Bit-Wert. Das Binärformat {@code KIR1} ist kompakt
 * (Tick-Deltas und ZigZag-Werte als LEB128-Varints) und plattformunabhängig.</p>
 */
public final class InputReplayStream {

    private static final byte[] MAGIC = {'K', 'I', 'R', '1'};

    /** Art eines aufgezeichneten Ereignisses. */
    public enum Kind {
        /** Spieler-Input; Wert = {@code (action << 32) | (value & 0xFFFFFFFF)}. */
        INPUT,
        /** Gewählter Choice-Index. */
        CHOICE,
        /** Vom deterministischen PRNG gelieferter 64-Bit-Wert. */
        RANDOM,
        /** Fingerabdruck des Turnier-Regelsatzes ({@code #2510}). */
        RULESET
    }

    /**
     * Ein aufgezeichnetes Ereignis.
     *
     * @param tick  Logik-Tick
     * @param kind  Ereignisart
     * @param value Ereigniswert
     */
    public record Event(long tick, Kind kind, long value) {

        /**
         * Aktions-Code eines {@link Kind#INPUT}-Events.
         *
         * @return Aktions-Code
         */
        public int action() {
            return (int) (value >>> 32);
        }

        /**
         * Aktions-Wert eines {@link Kind#INPUT}-Events.
         *
         * @return Wert (z. B. 1 = gedrückt, 0 = losgelassen, Achsenwert)
         */
        public int inputValue() {
            return (int) value;
        }
    }

    private final long seed;
    private final List<Event> events = new ArrayList<>();
    private long tickCount;

    /**
     * Erzeugt einen leeren Stream.
     *
     * @param seed PRNG-Seed der Aufzeichnung
     */
    public InputReplayStream(long seed) {
        this.seed = seed;
    }

    /**
     * Zeichnet einen Spieler-Input auf.
     *
     * @param tick   aktueller Tick
     * @param action Aktions-Code
     * @param value  Aktions-Wert
     */
    public void recordInput(long tick, int action, int value) {
        append(new Event(tick, Kind.INPUT, ((long) action << 32) | (value & 0xFFFFFFFFL)));
    }

    /**
     * Zeichnet einen Choice-Index auf.
     *
     * @param tick  aktueller Tick
     * @param index gewählter Index
     */
    public void recordChoice(long tick, int index) {
        append(new Event(tick, Kind.CHOICE, index));
    }

    /**
     * Zeichnet einen PRNG-Abruf auf.
     *
     * @param tick  aktueller Tick
     * @param value gelieferter Wert
     */
    public void recordRandom(long tick, long value) {
        append(new Event(tick, Kind.RANDOM, value));
    }

    /**
     * Markiert einen Tick als vollständig aufgezeichnet.
     *
     * @param tick abgeschlossener Tick
     */
    public void completeTick(long tick) {
        tickCount = Math.max(tickCount, tick + 1);
    }

    /**
     * Fügt ein Ereignis an (Ticks müssen monoton steigen).
     *
     * @param event Ereignis
     */
    public void append(Event event) {
        if (event.tick() < tickCount || (!events.isEmpty() && event.tick() < events.get(events.size() - 1).tick())) {
            throw new IllegalArgumentException("Events müssen tick-monoton sein: " + event);
        }
        events.add(event);
    }

    /**
     * Seed der Aufzeichnung.
     *
     * @return PRNG-Seed
     */
    public long seed() {
        return seed;
    }

    /**
     * Anzahl vollständig aufgezeichneter Ticks.
     *
     * @return Tick-Anzahl
     */
    public long tickCount() {
        return tickCount;
    }

    /**
     * Unveränderliche Sicht auf alle Ereignisse.
     *
     * @return Ereignisse in Tick-Reihenfolge
     */
    public List<Event> events() {
        return Collections.unmodifiableList(events);
    }

    /**
     * Serialisiert den Stream ({@code KIR1}).
     *
     * @return Binärdarstellung
     */
    public byte[] toBytes() {
        ByteArrayOutputStream out = new ByteArrayOutputStream(16 + events.size() * 4);
        out.writeBytes(MAGIC);
        writeVarint(out, seed);
        writeVarint(out, tickCount);
        writeVarint(out, events.size());
        long lastTick = 0;
        for (Event e : events) {
            writeVarint(out, e.tick() - lastTick);
            lastTick = e.tick();
            out.write(e.kind().ordinal());
            writeVarint(out, (e.value() << 1) ^ (e.value() >> 63));
        }
        return out.toByteArray();
    }

    /**
     * Liest einen serialisierten Stream.
     *
     * @param data Binärdarstellung
     * @return Stream
     */
    public static InputReplayStream fromBytes(byte[] data) {
        for (int i = 0; i < MAGIC.length; i++) {
            if (data.length <= i || data[i] != MAGIC[i]) {
                throw new IllegalArgumentException("Kein KIR1-Stream");
            }
        }
        int[] cursor = {MAGIC.length};
        InputReplayStream stream = new InputReplayStream(readVarint(data, cursor));
        long ticks = readVarint(data, cursor);
        long count = readVarint(data, cursor);
        Kind[] kinds = Kind.values();
        long tick = 0;
        for (long i = 0; i < count; i++) {
            tick += readVarint(data, cursor);
            Kind kind = kinds[data[cursor[0]++]];
            long zz = readVarint(data, cursor);
            stream.append(new Event(tick, kind, (zz >>> 1) ^ -(zz & 1)));
        }
        stream.tickCount = ticks;
        return stream;
    }

    private static void writeVarint(ByteArrayOutputStream out, long value) {
        long v = value;
        while ((v & ~0x7FL) != 0L) {
            out.write((int) ((v & 0x7F) | 0x80));
            v >>>= 7;
        }
        out.write((int) v);
    }

    private static long readVarint(byte[] data, int[] cursor) {
        long result = 0;
        for (int shift = 0; shift < 70; shift += 7) {
            byte b = data[cursor[0]++];
            result |= (long) (b & 0x7F) << shift;
            if (b >= 0) {
                return result;
            }
        }
        throw new IllegalArgumentException("Varint zu lang");
    }
}
