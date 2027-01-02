package de.swfdtf.core;

import org.openjdk.jcstress.annotations.Actor;
import org.openjdk.jcstress.annotations.Arbiter;
import org.openjdk.jcstress.annotations.Expect;
import org.openjdk.jcstress.annotations.JCStressTest;
import org.openjdk.jcstress.annotations.Outcome;
import org.openjdk.jcstress.annotations.State;
import org.openjdk.jcstress.infra.results.III_Result;

/**
 * JCStress-Test für Kapazitätsgrenzen bei konkurrierenden {@code offer()}-Aufrufen im {@link MpscRingBuffer}
 * ({@code #3245}).
 *
 * <p>Ein Puffer der Kapazität 2 enthält bereits {@code 9}, sodass exakt ein Slot frei ist. Genau einer der beiden
 * Producer darf {@code true} liefern und exakt dessen Wert muss als zweites Element im Puffer liegen.</p>
 */
@JCStressTest
@Outcome(id = "10, 9, 1", expect = Expect.ACCEPTABLE, desc = "Only producer A claimed the last slot")
@Outcome(id = "1, 9, 2", expect = Expect.ACCEPTABLE, desc = "Only producer B claimed the last slot")
@Outcome(expect = Expect.FORBIDDEN, desc = "Capacity overflow, lost slot, or winner/content mismatch")
@State
public class MpscRingBufferBoundedOverflowTest {

    private final MpscRingBuffer<Integer> ring = new MpscRingBuffer<>(2);
    private int wonA;
    private int wonB;

    /** Vorbefüllung mit {@code 9}, sodass nur noch ein freier Slot verbleibt. */
    public MpscRingBufferBoundedOverflowTest() {
        ring.offer(9);
    }

    /** Producer A versucht, {@code 1} in den letzten freien Slot einzufügen. */
    @Actor
    public void producerA() {
        wonA = ring.offer(1) ? 1 : 0;
    }

    /** Producer B versucht, {@code 2} in den letzten freien Slot einzufügen. */
    @Actor
    public void producerB() {
        wonB = ring.offer(2) ? 1 : 0;
    }

    /**
     * Arbiter prüft Gewinnerkodierung ({@code wonA * 10 + wonB}) sowie beide gepufferten Elemente.
     *
     * @param r {@code (wonCode, first, second)}
     */
    @Arbiter
    public void consumer(III_Result r) {
        Integer first = ring.poll();
        Integer second = ring.poll();
        r.r1 = wonA * 10 + wonB;
        r.r2 = first == null ? 0 : first;
        r.r3 = second == null ? 0 : second;
    }
}
