package de.swfdtf.core;

import org.openjdk.jcstress.annotations.Actor;
import org.openjdk.jcstress.annotations.Expect;
import org.openjdk.jcstress.annotations.JCStressTest;
import org.openjdk.jcstress.annotations.Outcome;
import org.openjdk.jcstress.annotations.State;
import org.openjdk.jcstress.infra.results.II_Result;

/**
 * JCStress-Test für FIFO-Reihenfolge und Wrap-Around mit Lookahead im {@link SpscRingBuffer} ({@code #3245}).
 *
 * <p>Der Puffer mit Kapazität 2 wird mit {@code 1} vorbefüllt. Der Producer fügt {@code 2} und danach {@code 3}
 * ein; der Consumer darf niemals {@code 3} vor {@code 2} oder doppelte/fehlende Werte beobachten.</p>
 */
@JCStressTest
@Outcome(id = "1, 0", expect = Expect.ACCEPTABLE, desc = "Consumer drained prefilled item before offer(2)")
@Outcome(id = "1, 2", expect = Expect.ACCEPTABLE, desc = "Consumer observed strict FIFO order")
@Outcome(expect = Expect.FORBIDDEN, desc = "FIFO violation, lost prefilled item, or wrap-around corruption")
@State
public class SpscRingBufferWrapAroundFifoTest {

    private final SpscRingBuffer<Integer> ring = new SpscRingBuffer<>(2);

    /** Initialisiert den Ringpuffer mit einem vorab eingereihten Element. */
    public SpscRingBufferWrapAroundFifoTest() {
        ring.offer(1);
    }

    /** Producer: füllt den zweiten Slot und versucht anschließend den Wrap-Around auf Slot 0. */
    @Actor
    public void producer() {
        ring.offer(2);
        ring.offer(3);
    }

    /**
     * Consumer: liest bis zu zwei Elemente in Folge.
     *
     * @param r {@code (first, second)}, wobei {@code 0} einen leeren Puffer kennzeichnet
     */
    @Actor
    public void consumer(II_Result r) {
        Integer first = ring.poll();
        Integer second = ring.poll();
        r.r1 = first == null ? 0 : first;
        r.r2 = second == null ? 0 : second;
    }
}
