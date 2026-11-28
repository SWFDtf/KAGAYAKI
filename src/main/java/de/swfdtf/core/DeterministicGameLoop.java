package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Headless deterministischer Game-Loop aus {@link FrameClock} und {@link InputReplayStream} ({@code #2227}).
 *
 * <p>Render-Frames liefern nur Echtzeit; die Logik läuft ausschließlich in festen Ticks. Im Aufnahmemodus
 * werden Live-Inputs, Choices und alle PRNG-Abrufe tick-genau aufgezeichnet; im Wiedergabemodus stammen sie aus
 * dem Stream, PRNG-Werte werden gegen die Aufzeichnung geprüft (Desync → {@link IllegalStateException}). Nach
 * jedem Tick wird der Zustand per {@link Xxh3} gehasht, sodass Läufe unter beliebiger Framerate bitgenau
 * verglichen werden können.</p>
 */
public final class DeterministicGameLoop {

    /** Deterministische Spiellogik. */
    public interface Simulation {
        /**
         * Führt einen festen Logik-Tick aus.
         *
         * @param context Tick-Kontext mit Inputs, Choice und PRNG
         */
        void step(TickContext context);

        /**
         * Liefert eine kanonische Byte-Darstellung des Zustands für das Hashing.
         *
         * @return Zustands-Bytes
         */
        byte[] snapshot();
    }

    /** Quelle für Live-Inputs im Aufnahmemodus. */
    @FunctionalInterface
    public interface LiveInput {
        /**
         * Fragt die Inputs eines Ticks ab und zeichnet sie über {@code stream.recordInput/recordChoice} auf.
         *
         * @param tick   aktueller Tick
         * @param stream Aufzeichnungs-Stream
         */
        void sample(long tick, InputReplayStream stream);
    }

    private final Simulation simulation;
    private final FrameClock clock;
    private final InputReplayStream stream;
    private final LiveInput liveInput;
    private final long tickLimit;
    private final TickContext context = new TickContext();
    private long tick;
    private int cursor;
    private long rngState;
    private long[] hashes = new long[1024];

    private DeterministicGameLoop(Simulation simulation, FrameClock clock, InputReplayStream stream,
                                  LiveInput liveInput, long tickLimit) {
        this.simulation = simulation;
        this.clock = clock;
        this.stream = stream;
        this.liveInput = liveInput;
        this.tickLimit = tickLimit;
        this.rngState = stream.seed();
    }

    /**
     * Erzeugt einen aufzeichnenden Loop.
     *
     * @param simulation Spiellogik
     * @param clock      Logik-Uhr
     * @param seed       PRNG-Seed
     * @param liveInput  Live-Input-Quelle
     * @param tickLimit  maximale Anzahl Ticks
     * @return Loop im Aufnahmemodus
     */
    public static DeterministicGameLoop recording(Simulation simulation, FrameClock clock, long seed,
                                                  LiveInput liveInput, long tickLimit) {
        return new DeterministicGameLoop(simulation, clock, new InputReplayStream(seed), liveInput, tickLimit);
    }

    /**
     * Erzeugt einen wiedergebenden Loop.
     *
     * @param simulation Spiellogik (frischer Ausgangszustand)
     * @param clock      Logik-Uhr
     * @param stream     Aufzeichnung
     * @return Loop im Wiedergabemodus
     */
    public static DeterministicGameLoop replaying(Simulation simulation, FrameClock clock, InputReplayStream stream) {
        return new DeterministicGameLoop(simulation, clock, stream, null, stream.tickCount());
    }

    /**
     * Verarbeitet einen Render-Frame: führt alle fälligen Logik-Ticks aus.
     *
     * @param frameNanos Frame-Dauer in Nanosekunden
     * @return Anzahl ausgeführter Ticks
     */
    public int runFrame(long frameNanos) {
        int due = clock.advance(frameNanos);
        int executed = 0;
        while (executed < due && tick < tickLimit) {
            runTick();
            executed++;
        }
        return executed;
    }

    /**
     * Prüft, ob das Tick-Limit (bzw. Stream-Ende) erreicht ist.
     *
     * @return {@code true}, wenn alle Ticks ausgeführt sind
     */
    public boolean finished() {
        return tick >= tickLimit;
    }

    /**
     * Anzahl ausgeführter Ticks.
     *
     * @return Tick-Zähler
     */
    public long tick() {
        return tick;
    }

    /**
     * XXH3-64-Zustandshashes nach jedem ausgeführten Tick.
     *
     * @return Kopie der Hash-Folge
     */
    public long[] stateHashes() {
        return Arrays.copyOf(hashes, (int) tick);
    }

    /**
     * Aufgezeichneter bzw. abgespielter Stream.
     *
     * @return Stream
     */
    public InputReplayStream stream() {
        return stream;
    }

    /**
     * Feste Logik-Uhr dieses Loops.
     *
     * @return Uhr
     */
    public FrameClock clock() {
        return clock;
    }

    private void runTick() {
        context.begin();
        if (liveInput != null) {
            int before = stream.events().size();
            liveInput.sample(tick, stream);
            List<InputReplayStream.Event> all = stream.events();
            for (int i = before; i < all.size(); i++) {
                context.accept(all.get(i));
            }
            cursor = all.size();
        } else {
            List<InputReplayStream.Event> all = stream.events();
            while (cursor < all.size() && all.get(cursor).tick() == tick
                    && all.get(cursor).kind() != InputReplayStream.Kind.RANDOM) {
                context.accept(all.get(cursor++));
            }
        }
        simulation.step(context);
        if (liveInput != null) {
            stream.completeTick(tick);
        } else if (cursor < stream.events().size() && stream.events().get(cursor).tick() == tick) {
            throw new IllegalStateException("Replay-Desync: unverbrauchte Events in Tick " + tick);
        }
        if (tick == hashes.length) {
            hashes = Arrays.copyOf(hashes, hashes.length * 2);
        }
        hashes[(int) tick] = Xxh3.hash64(simulation.snapshot());
        tick++;
    }

    private long nextRandom() {
        rngState += 0x9E3779B97F4A7C15L;
        long z = rngState;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        long value = z ^ (z >>> 31);
        if (liveInput != null) {
            stream.recordRandom(tick, value);
            cursor = stream.events().size();
        } else {
            List<InputReplayStream.Event> all = stream.events();
            if (cursor >= all.size()) {
                throw new IllegalStateException("Replay-Desync: PRNG-Abruf ohne Aufzeichnung in Tick " + tick);
            }
            InputReplayStream.Event recorded = all.get(cursor++);
            if (recorded.tick() != tick || recorded.kind() != InputReplayStream.Kind.RANDOM
                    || recorded.value() != value) {
                throw new IllegalStateException("Replay-Desync: PRNG-Abruf weicht ab in Tick " + tick);
            }
        }
        return value;
    }

    /** Kontext eines einzelnen Logik-Ticks (nur innerhalb von {@link Simulation#step} gültig). */
    public final class TickContext {

        private final List<InputReplayStream.Event> inputs = new ArrayList<>();
        private int choice;

        private TickContext() {
        }

        private void begin() {
            inputs.clear();
            choice = -1;
        }

        private void accept(InputReplayStream.Event event) {
            if (event.kind() == InputReplayStream.Kind.INPUT) {
                inputs.add(event);
            } else if (event.kind() == InputReplayStream.Kind.CHOICE) {
                choice = (int) event.value();
            }
        }

        /**
         * Aktueller Tick.
         *
         * @return Tick-Index
         */
        public long tick() {
            return tick;
        }

        /**
         * Feste Schrittweite in Sekunden.
         *
         * @return Tick-Dauer
         */
        public double tickSeconds() {
            return clock.tickSeconds();
        }

        /**
         * Inputs dieses Ticks in Aufzeichnungsreihenfolge.
         *
         * @return unveränderliche Input-Liste
         */
        public List<InputReplayStream.Event> inputs() {
            return List.copyOf(inputs);
        }

        /**
         * In diesem Tick gewählter Choice-Index.
         *
         * @return Index oder {@code -1}
         */
        public int choice() {
            return choice;
        }

        /**
         * Aufgezeichneter/geprüfter 64-Bit-PRNG-Wert (SplitMix64).
         *
         * @return Zufallswert
         */
        public long nextLong() {
            return nextRandom();
        }

        /**
         * Aufgezeichnete/geprüfte Zufallszahl in {@code [0, bound)}.
         *
         * @param bound obere Schranke (exklusiv, > 0)
         * @return Zufallszahl
         */
        public int nextInt(int bound) {
            if (bound <= 0) {
                throw new IllegalArgumentException("bound muss > 0 sein");
            }
            return (int) Long.remainderUnsigned(nextRandom(), bound);
        }
    }
}
