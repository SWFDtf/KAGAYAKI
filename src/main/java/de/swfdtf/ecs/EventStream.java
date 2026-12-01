package de.swfdtf.ecs;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Typisierter Frame-Event-Strom mit Auto-Clear-Phase ({@code #3447}), z. B. für {@code CollisionEvent} oder
 * {@code DialogTrigger}.
 *
 * <p>Events liegen in Ring-Chunks fester Größe; jeder Chunk enthält nur Events eines Ticks. Ein im Tick {@code t}
 * gesendetes Event ist in den Ticks {@code t} und {@code t + 1} lesbar und wird beim Übergang nach {@code t + 2}
 * ({@link #update()}, Auto-Clear) garantiert verworfen: die Slots werden genullt und der Chunk wiederverwendet.
 * Jeder {@link Reader} besitzt einen eigenen Sequenz-Cursor und liest jedes Event höchstens einmal. Liest ein
 * System in jedem Tick, sieht es jedes Event genau einmal — unabhängig davon, ob es vor oder nach dem Sender läuft.
 * Verworfene, ungelesene Events zählt {@link Reader#missed()}.</p>
 *
 * <p>Nebenläufigkeit: ein Schreiber, beliebig viele parallele Leser — aber nicht gleichzeitig mit
 * {@link #send(Object)} oder {@link #update()}. Im Scheduler deklarieren Sender und Auto-Clear den Schlüssel
 * {@link #accessKey(Class)} als Write, Leser als Read; der Scheduler serialisiert dann die Konflikte.</p>
 *
 * @param <E> Event-Typ
 */
public final class EventStream<E> {

    /** Anzahl Ticks, die ein Event lesbar bleibt. */
    public static final int LIFETIME_TICKS = 2;

    /** Standard-Kapazität eines Ring-Chunks. */
    public static final int DEFAULT_CHUNK_EVENTS = 64;

    private final Class<E> type;
    private final int chunkEvents;
    private Chunk[] ring = new Chunk[8];
    private int head;
    private int count;
    private Chunk[] free = new Chunk[8];
    private int freeCount;
    private long nextSequence;
    private long tick;
    private long expired;

    /**
     * Erzeugt einen Strom mit {@link #DEFAULT_CHUNK_EVENTS} Events je Chunk.
     *
     * @param type Event-Typ
     */
    public EventStream(Class<E> type) {
        this(type, DEFAULT_CHUNK_EVENTS);
    }

    /**
     * Erzeugt einen Strom.
     *
     * @param type        Event-Typ
     * @param chunkEvents Events je Ring-Chunk ({@code >= 1})
     * @throws IllegalArgumentException wenn {@code chunkEvents < 1}
     */
    public EventStream(Class<E> type, int chunkEvents) {
        this.type = Objects.requireNonNull(type, "type");
        if (chunkEvents < 1) {
            throw new IllegalArgumentException("chunkEvents must be >= 1");
        }
        this.chunkEvents = chunkEvents;
    }

    /**
     * Liefert den Scheduler-Schlüssel eines Event-Typs ({@code event:<Klassenname>}).
     *
     * @param type Event-Typ
     * @return Schlüssel für {@link SystemScheduler}/{@link PhasePipeline}-Reads/Writes
     */
    public static String accessKey(Class<?> type) {
        return "event:" + type.getName();
    }

    /**
     * Liefert den Event-Typ.
     *
     * @return Typ
     */
    public Class<E> type() {
        return type;
    }

    /**
     * Liefert den aktuellen Tick des Stroms.
     *
     * @return Tick (startet bei 0, +1 je {@link #update()})
     */
    public long tick() {
        return tick;
    }

    /**
     * Sendet ein Event im aktuellen Tick.
     *
     * @param event Event
     * @return Sequenznummer des Events
     */
    public long send(E event) {
        Objects.requireNonNull(event, "event");
        Chunk tail = count == 0 ? null : ring[(head + count - 1) % ring.length];
        if (tail == null || tail.tick != tick || tail.size == chunkEvents) {
            tail = acquire();
            tail.tick = tick;
            tail.firstSequence = nextSequence;
            pushTail(tail);
        }
        tail.events[tail.size++] = event;
        return nextSequence++;
    }

    /**
     * Auto-Clear-Phase: schaltet den Tick weiter und verwirft alle Events, die vor {@link #LIFETIME_TICKS} Ticks
     * gesendet wurden (Slots genullt, Chunk zurück in den Pool).
     *
     * @return Anzahl verworfener Events
     */
    public int update() {
        tick++;
        int dropped = 0;
        while (count > 0) {
            Chunk oldest = ring[head];
            if (oldest.tick > tick - LIFETIME_TICKS) {
                break;
            }
            dropped += oldest.size;
            Arrays.fill(oldest.events, 0, oldest.size, null);
            oldest.size = 0;
            ring[head] = null;
            head = (head + 1) % ring.length;
            count--;
            release(oldest);
        }
        expired += dropped;
        return dropped;
    }

    /**
     * Liefert die Anzahl aktuell lesbarer Events.
     *
     * @return Anzahl
     */
    public int liveCount() {
        int live = 0;
        for (int i = 0; i < count; i++) {
            live += ring[(head + i) % ring.length].size;
        }
        return live;
    }

    /**
     * Zählt alle noch belegten Event-Slots aller Chunks (Ring und Pool); nach dem Verfall {@code == liveCount()}.
     *
     * @return belegte Slots
     */
    public int retainedSlots() {
        int retained = 0;
        for (Chunk[] chunks : new Chunk[][] {ring, free}) {
            for (Chunk chunk : chunks) {
                if (chunk != null) {
                    for (Object event : chunk.events) {
                        if (event != null) {
                            retained++;
                        }
                    }
                }
            }
        }
        return retained;
    }

    /**
     * Liefert die Anzahl bisher verworfener Events.
     *
     * @return Anzahl
     */
    public long expiredCount() {
        return expired;
    }

    /**
     * Liefert die Sequenznummer des nächsten Events.
     *
     * @return Sequenznummer
     */
    public long nextSequence() {
        return nextSequence;
    }

    /**
     * Erzeugt einen Leser, der ab dem ältesten noch lesbaren Event liest.
     *
     * @return Leser mit eigenem Cursor
     */
    public Reader<E> reader() {
        return new Reader<>(this, oldestSequence());
    }

    /**
     * Erzeugt das Auto-Clear-System dieses Stroms (für {@link SystemPhase#CLEANUP}).
     *
     * @return System, das {@link #update()} aufruft
     */
    public EcsSystem autoClearSystem() {
        String systemName = "events.autoClear:" + type.getSimpleName();
        return new EcsSystem() {
            @Override
            public void update(EcsWorld world, double deltaSeconds) {
                EventStream.this.update();
            }

            @Override
            public String name() {
                return systemName;
            }
        };
    }

    private long oldestSequence() {
        return count == 0 ? nextSequence : ring[head].firstSequence;
    }

    private Chunk acquire() {
        if (freeCount > 0) {
            Chunk chunk = free[--freeCount];
            free[freeCount] = null;
            return chunk;
        }
        return new Chunk(chunkEvents);
    }

    private void release(Chunk chunk) {
        if (freeCount == free.length) {
            free = Arrays.copyOf(free, freeCount * 2);
        }
        free[freeCount++] = chunk;
    }

    private void pushTail(Chunk chunk) {
        if (count == ring.length) {
            Chunk[] grown = new Chunk[ring.length * 2];
            for (int i = 0; i < count; i++) {
                grown[i] = ring[(head + i) % ring.length];
            }
            ring = grown;
            head = 0;
        }
        ring[(head + count) % ring.length] = chunk;
        count++;
    }

    /** Ring-Chunk: Events genau eines Ticks. */
    private static final class Chunk {
        private final Object[] events;
        private long tick;
        private long firstSequence;
        private int size;

        Chunk(int capacity) {
            this.events = new Object[capacity];
        }
    }

    /**
     * Leser mit eigenem Sequenz-Cursor; liest jedes Event höchstens einmal.
     *
     * @param <E> Event-Typ
     */
    public static final class Reader<E> {
        private final EventStream<E> stream;
        private long cursor;
        private long missed;

        private Reader(EventStream<E> stream, long cursor) {
            this.stream = stream;
            this.cursor = cursor;
        }

        /**
         * Liefert alle seit dem letzten Aufruf gesendeten, noch lesbaren Events in Sendereihenfolge.
         * Allokationsfrei.
         *
         * @param action Event-Verarbeitung
         * @return Anzahl gelesener Events
         */
        @SuppressWarnings("unchecked")
        public int read(Consumer<? super E> action) {
            EventStream<E> s = stream;
            long oldest = s.oldestSequence();
            if (cursor < oldest) {
                missed += oldest - cursor;
                cursor = oldest;
            }
            int read = 0;
            for (int i = 0; i < s.count; i++) {
                Chunk chunk = s.ring[(s.head + i) % s.ring.length];
                long end = chunk.firstSequence + chunk.size;
                if (end <= cursor) {
                    continue;
                }
                for (int e = (int) (cursor - chunk.firstSequence); e < chunk.size; e++) {
                    action.accept((E) chunk.events[e]);
                    read++;
                }
                cursor = end;
            }
            return read;
        }

        /**
         * Liefert die Anzahl ungelesen verworfener Events.
         *
         * @return Anzahl
         */
        public long missed() {
            return missed;
        }

        /**
         * Liefert den Cursor (Sequenznummer des nächsten ungelesenen Events).
         *
         * @return Cursor
         */
        public long cursor() {
            return cursor;
        }
    }
}
