package de.swfdtf.core;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Objects;
import java.util.function.Consumer;

/** Leading-Padding (128 Byte) vor den unveränderlichen Feldern des {@link MpscRingBuffer}. */
abstract class MpscPad0 {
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

/** Unveränderliche Strukturfelder des {@link MpscRingBuffer}. */
abstract class MpscColdFields<E> extends MpscPad0 {
    final Object[] buffer;
    final int mask;
    final int capacity;

    MpscColdFields(int requestedCapacity) {
        int cap = SpscRingBuffer.roundUpPowerOfTwo(requestedCapacity);
        this.capacity = cap;
        this.mask = cap - 1;
        this.buffer = new Object[cap];
    }
}

/** 128-Byte-Cache-Line-Isolierung vor dem Producer-Index. */
abstract class MpscPad1<E> extends MpscColdFields<E> {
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

    MpscPad1(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/** Atomarer Producer-Index für mehrere Producer. */
abstract class MpscProducerFields<E> extends MpscPad1<E> {
    volatile long producerIndex;

    MpscProducerFields(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/** 128-Byte-Cache-Line-Isolierung zwischen {@code producerIndex} und {@code producerLimit}. */
abstract class MpscPad2<E> extends MpscProducerFields<E> {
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

    MpscPad2(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/** Gecachtes Producer-Limit zur Reduzierung von Lesezugriffen auf {@code consumerIndex}. */
abstract class MpscProducerLimitField<E> extends MpscPad2<E> {
    volatile long producerLimit;

    MpscProducerLimitField(int requestedCapacity) {
        super(requestedCapacity);
        this.producerLimit = this.capacity;
    }
}

/** 128-Byte-Cache-Line-Isolierung zwischen Producer- und Consumer-Zustand. */
abstract class MpscPad3<E> extends MpscProducerLimitField<E> {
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

    MpscPad3(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/** Exklusiver Consumer-Cache-Line-Bereich. */
abstract class MpscConsumerFields<E> extends MpscPad3<E> {
    volatile long consumerIndex;

    MpscConsumerFields(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/** Trailing-Padding (128 Byte) hinter dem Consumer-Zustand. */
abstract class MpscPad4<E> extends MpscConsumerFields<E> {
    long p40;
    long p41;
    long p42;
    long p43;
    long p44;
    long p45;
    long p46;
    long p47;
    long p48;
    long p49;
    long p4a;
    long p4b;
    long p4c;
    long p4d;
    long p4e;
    long p4f;

    MpscPad4(int requestedCapacity) {
        super(requestedCapacity);
    }
}

/**
 * Lock-freier Multi-Producer / Single-Consumer-Ringpuffer mit 128-Byte-Cache-Line-Padding ({@code #3433}).
 *
 * <p>Beliebig viele Producer-Threads dürfen gleichzeitig {@link #offer(Object)} aufrufen; genau ein
 * Consumer-Thread darf {@link #poll()}, {@link #relaxedPoll()}, {@link #peek()} oder
 * {@link #drain(Consumer, int)} aufrufen. Verwendet ausschließlich atomare {@link VarHandle}-CAS- und
 * Acquire/Release-Operationen ohne jegliche {@code synchronized}-Blöcke.</p>
 *
 * @param <E> Elementtyp (nicht {@code null})
 */
public final class MpscRingBuffer<E> extends MpscPad4<E> implements LockFreeRingBuffer<E> {

    private static final VarHandle PRODUCER_INDEX;
    private static final VarHandle PRODUCER_LIMIT;
    private static final VarHandle CONSUMER_INDEX;
    private static final VarHandle ARRAY_ELEMENT = MethodHandles.arrayElementVarHandle(Object[].class);

    static {
        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            PRODUCER_INDEX = lookup.findVarHandle(MpscProducerFields.class, "producerIndex", long.class);
            PRODUCER_LIMIT = lookup.findVarHandle(MpscProducerLimitField.class, "producerLimit", long.class);
            CONSUMER_INDEX = lookup.findVarHandle(MpscConsumerFields.class, "consumerIndex", long.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Erzeugt einen MPSC-Ringpuffer mit mindestens der gewünschten Kapazität (aufgerundet auf die nächste
     * Zweierpotenz, mindestens 2).
     *
     * @param requestedCapacity Mindestkapazität (&gt;= 1)
     * @throws IllegalArgumentException wenn {@code requestedCapacity < 1} oder
     *                                  {@code > SpscRingBuffer.MAX_CAPACITY}
     */
    public MpscRingBuffer(int requestedCapacity) {
        super(requestedCapacity);
    }

    /** {@inheritDoc} */
    @Override
    public boolean offer(E element) {
        if (element == null) {
            throw new NullPointerException("element must not be null");
        }
        final int m = this.mask;
        final long cap = m + 1L;
        long pLimit = (long) PRODUCER_LIMIT.getAcquire(this);
        long pIndex;
        while (true) {
            pIndex = (long) PRODUCER_INDEX.getAcquire(this);
            if (pIndex >= pLimit) {
                final long cIndex = (long) CONSUMER_INDEX.getAcquire(this);
                pLimit = cIndex + cap;
                if (pIndex >= pLimit) {
                    return false;
                }
                PRODUCER_LIMIT.setRelease(this, pLimit);
            }
            if (PRODUCER_INDEX.compareAndSet(this, pIndex, pIndex + 1L)) {
                break;
            }
            Thread.onSpinWait();
        }
        final int offset = (int) (pIndex & m);
        ARRAY_ELEMENT.setRelease(this.buffer, offset, element);
        return true;
    }

    /** {@inheritDoc} */
    @Override
    @SuppressWarnings("unchecked")
    public E poll() {
        final Object[] buf = this.buffer;
        final long cIndex = (long) CONSUMER_INDEX.get(this);
        final int offset = (int) (cIndex & this.mask);
        E element = (E) ARRAY_ELEMENT.getAcquire(buf, offset);
        if (element == null) {
            if (cIndex != (long) PRODUCER_INDEX.getAcquire(this)) {
                do {
                    Thread.onSpinWait();
                    element = (E) ARRAY_ELEMENT.getAcquire(buf, offset);
                } while (element == null);
            } else {
                return null;
            }
        }
        ARRAY_ELEMENT.setRelease(buf, offset, null);
        CONSUMER_INDEX.setRelease(this, cIndex + 1L);
        return element;
    }

    /**
     * Nicht-spinnende Variante von {@link #poll()}: liefert sofort {@code null}, falls der Puffer leer ist
     * oder ein Producer seinen bereits reservierten Slot noch nicht sichtbar geschrieben hat.
     *
     * @return ältestes Element oder {@code null}
     */
    @SuppressWarnings("unchecked")
    public E relaxedPoll() {
        final Object[] buf = this.buffer;
        final long cIndex = (long) CONSUMER_INDEX.get(this);
        final int offset = (int) (cIndex & this.mask);
        final E element = (E) ARRAY_ELEMENT.getAcquire(buf, offset);
        if (element == null) {
            return null;
        }
        ARRAY_ELEMENT.setRelease(buf, offset, null);
        CONSUMER_INDEX.setRelease(this, cIndex + 1L);
        return element;
    }

    /** {@inheritDoc} */
    @Override
    @SuppressWarnings("unchecked")
    public E peek() {
        final Object[] buf = this.buffer;
        final long cIndex = (long) CONSUMER_INDEX.get(this);
        final int offset = (int) (cIndex & this.mask);
        E element = (E) ARRAY_ELEMENT.getAcquire(buf, offset);
        if (element == null && cIndex != (long) PRODUCER_INDEX.getAcquire(this)) {
            do {
                Thread.onSpinWait();
                element = (E) ARRAY_ELEMENT.getAcquire(buf, offset);
            } while (element == null);
        }
        return element;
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
            CONSUMER_INDEX.setRelease(this, cIndex);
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
