package de.swfdtf.core;

import org.openjdk.jcstress.annotations.Actor;
import org.openjdk.jcstress.annotations.Expect;
import org.openjdk.jcstress.annotations.JCStressTest;
import org.openjdk.jcstress.annotations.Outcome;
import org.openjdk.jcstress.annotations.State;
import org.openjdk.jcstress.infra.results.I_Result;

/**
 * JCStress-Test für die Release/Acquire-Sichtbarkeit von Payloads im {@link SpscRingBuffer} ({@code #3245}).
 *
 * <p>Simuliert die Übergabe eines Ereignisses vom Audio-Callback-Thread an den Render-Thread über ein
 * nicht-volatiles Payload-Feld. Das Beobachten von {@code 0} beweist einen fehlenden Happens-Before-Rand.</p>
 */
@JCStressTest
@Outcome(id = "-1", expect = Expect.ACCEPTABLE, desc = "Consumer polled before producer published")
@Outcome(id = "42", expect = Expect.ACCEPTABLE, desc = "Consumer observed fully initialized payload")
@Outcome(id = "0", expect = Expect.FORBIDDEN, desc = "Stale non-volatile payload field observed")
@Outcome(expect = Expect.FORBIDDEN, desc = "Unexpected outcome")
@State
public class SpscRingBufferPublishVisibilityTest {

    /** Payload mit absichtlich nicht-volatilem Feld zur Prüfung der Speicherordnung. */
    static final class Payload {
        int value;
    }

    private final SpscRingBuffer<Payload> ring = new SpscRingBuffer<>(2);
    private final Payload payload = new Payload();

    /** Audio-Callback-Producer: schreibt Payload und veröffentlicht per {@code offer}. */
    @Actor
    public void producer() {
        payload.value = 42;
        ring.offer(payload);
    }

    /**
     * Render-Consumer: liest per {@code poll} und überprüft das Payload-Feld.
     *
     * @param r beobachteter Wert ({@code -1} bei leerem Puffer, sonst {@code payload.value})
     */
    @Actor
    public void consumer(I_Result r) {
        Payload observed = ring.poll();
        r.r1 = observed == null ? -1 : observed.value;
    }
}
