package de.swfdtf.core;

import org.openjdk.jcstress.annotations.Actor;
import org.openjdk.jcstress.annotations.Expect;
import org.openjdk.jcstress.annotations.JCStressTest;
import org.openjdk.jcstress.annotations.Outcome;
import org.openjdk.jcstress.annotations.State;
import org.openjdk.jcstress.infra.results.II_Result;

/**
 * JCStress-Test für Payload-Sichtbarkeit beim nicht-spinnenden {@link MpscRingBuffer#relaxedPoll()} ({@code #3245}).
 *
 * <p>Audio- und Asset-Streaming-Thread schreiben nicht-volatile Felder und veröffentlichen sie gleichzeitig.
 * Der Render-Thread ruft zweimal {@code relaxedPoll()} auf und darf niemals {@code 0} oder Duplikate lesen.</p>
 */
@JCStressTest
@Outcome(id = "-1, -1", expect = Expect.ACCEPTABLE, desc = "Consumer polled before either publish became visible")
@Outcome(id = "11, -1", expect = Expect.ACCEPTABLE, desc = "Only audio event observed on first poll")
@Outcome(id = "22, -1", expect = Expect.ACCEPTABLE, desc = "Only asset event observed on first poll")
@Outcome(id = "-1, 11", expect = Expect.ACCEPTABLE, desc = "Audio event became visible before second poll")
@Outcome(id = "-1, 22", expect = Expect.ACCEPTABLE, desc = "Asset event became visible before second poll")
@Outcome(id = "11, 22", expect = Expect.ACCEPTABLE, desc = "Both events observed: audio then asset")
@Outcome(id = "22, 11", expect = Expect.ACCEPTABLE, desc = "Both events observed: asset then audio")
@Outcome(expect = Expect.FORBIDDEN, desc = "Stale payload field (0), duplicate delivery, or torn publication")
@State
public class MpscRingBufferPublishVisibilityTest {

    /** Ereignis mit absichtlich nicht-volatilem Feld zur Prüfung der Release/Acquire-Sichtbarkeit. */
    static final class Event {
        int code;
    }

    private final MpscRingBuffer<Event> ring = new MpscRingBuffer<>(2);
    private final Event audio = new Event();
    private final Event asset = new Event();

    /** Audio-Thread veröffentlicht Code {@code 11}. */
    @Actor
    public void audioProducer() {
        audio.code = 11;
        ring.offer(audio);
    }

    /** Asset-Streaming-Thread veröffentlicht Code {@code 22}. */
    @Actor
    public void assetProducer() {
        asset.code = 22;
        ring.offer(asset);
    }

    /**
     * Render-Thread liest zweimal nicht-blockierend per {@code relaxedPoll()}.
     *
     * @param r die beiden beobachteten Codes ({@code -1} bei leerem oder noch unveröffentlichtem Slot)
     */
    @Actor
    public void renderConsumer(II_Result r) {
        Event first = ring.relaxedPoll();
        Event second = ring.relaxedPoll();
        r.r1 = first == null ? -1 : first.code;
        r.r2 = second == null ? -1 : second.code;
    }
}
