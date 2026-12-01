package de.swfdtf.core;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Objects;
import java.util.function.Consumer;

/** Leading-Padding (128 Byte) vor den unveränderlichen Feldern des {@link SpscRingBuffer}. */
abstract class SpscPad0 {
    long p00;
    long p01;
    long p02;
    long p03;
    long p04;
    long p05;
    long p06;
    long p07;
    long p08;
    long p09;
    long p10;
    long p11;
    long p12;
    long p13;
    long p14;
    long p15;
}

/** Unveränderliche Strukturfelder des {@link SpscRingBuffer}. */
abstract class SpscColdFields<E> extends SpscPad0 {
    final Object[] buffer;
    final int mask;
    final int capacity;
    final int lookAheadStep;

    SpscColdFields(int requestedCapacity) {
        int cap = SpscRingBuffer.roundUpPowerOfTwo(requestedCapacity);
        this.capacity = cap;
        this.mask = cap - 1;
        this.buffer = new Object[cap];
        this.lookAheadStep = Math.max(1, Math.min(cap >>> 2, 4096));
    }
}

/** 128-Byte-Cache-Line-Isolierung zwischen kalten Feldern und Producer-Zustand. */
abstract class SpscPad1<E> extends SpscColdFields<E> {
    long p10;
    long p11;
    long p12;
    long p13;
    long p14;
    long p15;
    long p16;
    long p17;
    long p18;
    long p19;
    long p1a;
    long p1b;
    long p1c;
    long p1d;
    long p1e;
    long p1f;

    SpscPad1(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/** Exklusiver Producer-Cache-Line-Bereich (Index + Lookahead-Grenze). */
abstract class SpscProducerFields<E> extends SpscPad1<E> {
    volatile long producerIndex;
    long producerLookAhead;

    SpscProducerFields(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/** 128-Byte-Cache-Line-Isolierung zwischen Producer- und Consumer-Zustand. */
abstract class SpscPad2<E> extends SpscProducerFields<E> {
    long p20;
    long p21;
    long p22;
    long p23;
    long p24;
    long p25;
    long p26;
    long p27;
    long p28;
    long p29;
    long p2a;
    long p2b;
    long p2c;
    long p2d;
    long p2e;
    long p2f;

    SpscPad2(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/** Exklusiver Consumer-Cache-Line-Bereich. */
abstract class SpscConsumerFields<E> extends SpscPad2<E> {
    volatile long consumerIndex;

    SpscConsumerFields(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/** Trailing-Padding (128 Byte) hinter dem Consumer-Zustand. */
abstract class SpscPad3<E> extends SpscConsumerFields<E> {
    long p30;
    long p31;
    long p32;
    long p33;
    long p34;
    long p35;
    long p36;
    long p37;
    long p38;
    long p39;
    long p3a;
    long p3b;
    long p3c;
    long p3d;
    long p3e;
    long p3f;

    SpscPad3(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/**
 * Wait-free Single-Producer / Single-Consumer-Ringpuffer mit 128-Byte-Cache-Line-Padding ({@code #3433}).
 *
 * <p>Genau ein Producer-Thread darf {@link #offer(Object)} aufrufen und genau ein Consumer-Thread darf
 * {@link #poll()}, {@link #peek()} oder {@link #drain(Consumer, int)} aufrufen. Die Synchronisation
 * erfolgt ausschließlich über {@link VarHandle} Acquire/Release-Operationen (0 {@code synchronized}-Blöcke)
 * und ein Lookahead-Verfahren zur Vermeidung unnötiger Cache-Line-Misses.</p>
 *
 * @param <E> Elementtyp (nicht {@code null})
 */
public final class SpscRingBuffer<E> extends SpscPad3<E> implements LockFreeRingBuffer<E> {

    /** Maximal unterstützte Kapazität (größte positive Zweierpotenz in 32-Bit-Arrays). */
    public static final int MAX_CAPACITY = 1 << 30;

    private static final VarHandle PRODUCER_INDEX;
    private static final VarHandle CONSUMER_INDEX;
    private static final VarHandle ARRAY_ELEMENT = MethodHandles.arrayElementVarHandle(Object[].class);

    static {
        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            PRODUCER_INDEX = lookup.findVarHandle(SpscProducerFields.class, "producerIndex", long.class);
            CONSUMER_INDEX = lookup.findVarHandle(SpscConsumerFields.class, "consumerIndex", long.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Erzeugt einen SPSC-Ringpuffer mit mindestens der gewünschten Kapazität (aufgerundet auf die nächste
     * Zweierpotenz, mindestens 2).
     *
     * @param requestedCapacity Mindestkapazität (&gt;= 1)
     * @throws IllegalArgumentException wenn {@code requestedCapacity < 1} oder {@code > MAX_CAPACITY}
     */
    public SpscRingBuffer(int requestedCapacity) {
        super(requestedCapacity);
    }

    static int roundUpPowerOfTwo(int requestedCapacity) {
        if (requestedCapacity < 1 || requestedCapacity > MAX_CAPACITY) {
            throw new IllegalArgumentException(
                    "requestedCapacity must be in [1, " + MAX_CAPACITY + "], got " + requestedCapacity);
        }
        int normalized = Math.max(2, requestedCapacity);
        int highest = Integer.highestOneBit(normalized);
        return normalized == highest ? normalized : highest << 1;
    }

    /** {@inheritDoc} */
    @Override
    public boolean offer(E element) {
        if (element == null) {
            throw new NullPointerException("element must not be null");
        }
        final Object[] buf = this.buffer;
        final int m = this.mask;
        final long pIndex = (long) PRODUCER_INDEX.get(this);
        final int offset = (int) (pIndex & m);
        if (pIndex >= this.producerLookAhead) {
            final int step = this.lookAheadStep;
            if (ARRAY_ELEMENT.getAcquire(buf, (int) ((pIndex + step) & m)) == null) {
                this.producerLookAhead = pIndex + step;
            } else if (ARRAY_ELEMENT.getAcquire(buf, offset) != null) {
                return false;
            }
        }
        ARRAY_ELEMENT.setRelease(buf, offset, element);
        PRODUCER_INDEX.setOpaque(this, pIndex + 1L);
        return true;
    }

    /** {@inheritDoc} */
    @Override
    @SuppressWarnings("unchecked")
    public E poll() {
        final Object[] buf = this.buffer;
        final long cIndex = (long) CONSUMER_INDEX.get(this);
        final int offset = (int) (cIndex & this.mask);
        final E element = (E) ARRAY_ELEMENT.getAcquire(buf, offset);
        if (element == null) {
            return null;
        }
        ARRAY_ELEMENT.setRelease(buf, offset, null);
        CONSUMER_INDEX.setOpaque(this, cIndex + 1L);
        return element;
    }

    /** {@inheritDoc} */
    @Override
    @SuppressWarnings("unchecked")
    public E peek() {
        final long cIndex = (long) CONSUMER_INDEX.get(this);
        return (E) ARRAY_ELEMENT.getAcquire(this.buffer, (int) (cIndex & this.mask));
    }

    /** {@inheritDoc} */
    @Override
    @SuppressWarnings("unchecked")
    public int drain(Consumer<? super E> consumer, int limit) {
        Objects.requireNonNull(consumer, "consumer must not be null");
        if (limit < 0) {
            throw new IllegalArgumentException("limit must be >= 0");
        }
        if (limit == 0) {
            return 0;
        }
        final Object[] buf = this.buffer;
        final int m = this.mask;
        long cIndex = (long) CONSUMER_INDEX.get(this);
        int drained = 0;
        while (drained < limit) {
            final int offset = (int) (cIndex & m);
            final E element = (E) ARRAY_ELEMENT.getAcquire(buf, offset);
            if (element == null) {
                break;
            }
            ARRAY_ELEMENT.setRelease(buf, offset, null);
            cIndex++;
            drained++;
            consumer.accept(element);
        }
        if (drained > 0) {
            CONSUMER_INDEX.setOpaque(this, cIndex);
        }
        return drained;
    }

    /** {@inheritDoc} */
    @Override
    public int capacity() {
        return capacity;
    }

    /** {@inheritDoc} */
    @Override
    public int size() {
        long after = (long) CONSUMER_INDEX.getAcquire(this);
        while (true) {
            long before = after;
            long pIndex = (long) PRODUCER_INDEX.getAcquire(this);
            after = (long) CONSUMER_INDEX.getAcquire(this);
            if (before == after) {
                long diff = pIndex - after;
                if (diff <= 0L) {
                    return 0;
                }
                return diff >= capacity ? capacity : (int) diff;
            }
        }
    }

    /** {@inheritDoc} */
    @Override
    public boolean isEmpty() {
        return (long) CONSUMER_INDEX.getAcquire(this) == (long) PRODUCER_INDEX.getAcquire(this);
    }
}
