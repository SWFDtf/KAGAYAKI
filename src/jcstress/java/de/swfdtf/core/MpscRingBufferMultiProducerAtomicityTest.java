package de.swfdtf.core;

import org.openjdk.jcstress.annotations.Actor;
import org.openjdk.jcstress.annotations.Arbiter;
import org.openjdk.jcstress.annotations.Expect;
import org.openjdk.jcstress.annotations.JCStressTest;
import org.openjdk.jcstress.annotations.Outcome;
import org.openjdk.jcstress.annotations.State;
import org.openjdk.jcstress.infra.results.III_Result;

/**
 * JCStress-Test für atomare Multi-Producer-Slot-Vergabe im {@link MpscRingBuffer} ({@code #3245}).
 *
 * <p>Audio- und Asset-Streaming-Thread schreiben gleichzeitig in einen Ringpuffer mit freier Kapazität.
 * Der Render-Consumer muss im Arbiter exakt beide Elemente ohne Verlust oder Duplikat vorfinden.</p>
 */
@JCStressTest
@Outcome(id = "1, 2, 0", expect = Expect.ACCEPTABLE, desc = "Audio producer won first slot, asset second")
@Outcome(id = "2, 1, 0", expect = Expect.ACCEPTABLE, desc = "Asset producer won first slot, audio second")
@Outcome(expect = Expect.FORBIDDEN, desc = "Lost update, duplicate entry, or corrupted tail slot")
@State
public class MpscRingBufferMultiProducerAtomicityTest {

    private final MpscRingBuffer<Integer> ring = new MpscRingBuffer<>(4);

    /** Audio-Thread fügt Kennung {@code 1} ein. */
    @Actor
    public void audioProducer() {
        ring.offer(1);
    }

    /** Asset-Streaming-Thread fügt Kennung {@code 2} ein. */
    @Actor
    public void assetProducer() {
        ring.offer(2);
    }

    /**
     * Render-Consumer liest nach beiden Producern alle Elemente aus.
     *
     * @param r die ersten drei {@code poll()}-Ergebnisse ({@code 0} = leer)
     */
    @Arbiter
    public void renderConsumer(III_Result r) {
        Integer first = ring.poll();
        Integer second = ring.poll();
        Integer third = ring.poll();
        r.r1 = first == null ? 0 : first;
        r.r2 = second == null ? 0 : second;
        r.r3 = third == null ? 0 : third;
    }
}
