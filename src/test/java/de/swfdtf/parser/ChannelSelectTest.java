package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1032}: Ein Producer-Consumer-Test über 10.000 Nachrichten verliert bei Kapazität 0 und 16 keine
 * Elemente und blockiert deterministisch; {@code select} wartet auf den ersten bereiten Zweig.
 */
class ChannelSelectTest {

    private static final int MESSAGES = 10_000;

    private static final String SOURCE = """
            module chan
            var lastChecksum = 0

            def makeChannel(cap: Int) -> Channel[Int] = channel(cap)

            async def producer(ch: Channel[Int], n: Int) -> Unit:
                var i = 0
                while i < n:
                    await send(ch, i)
                    trace(i)
                    i = i + 1
                close(ch)

            async def consumer(ch: Channel[Int]) -> Int:
                var checksum = 0
                var count = 0
                var running = true
                while running:
                    let v = await recv(ch)
                    if v == null:
                        running = false
                    else:
                        checksum = checksum * 31 + (v ?: 0)
                        count = count + 1
                lastChecksum = checksum
                return count

            async def mux(a: Channel[Int], b: Channel[Int], rounds: Int) -> Int:
                var total = 0
                var n = 0
                while n < rounds:
                    select:
                        recv(a) as x:
                            total = total * 10 + 1
                        recv(b) as y:
                            total = total * 10 + 2
                    n = n + 1
                return total

            async def muxValues(a: Channel[Int], b: Channel[Int]) -> Int:
                var seen = 0
                select:
                    recv(a) as x:
                        seen = (x ?: -1) * 10
                    recv(b) as y:
                        seen = (y ?: -1) * 100
                return seen

            async def poll(a: Channel[Int]) -> Int:
                select:
                    recv(a) as x:
                        return x ?: -1
                    else:
                        return -7
                return 0

            async def sender(out: Channel[Int], alt: Channel[Int]) -> Int:
                select:
                    send(out, 5):
                        return 1
                    send(alt, 6):
                        return 2
                return 0

            async def sendOne(ch: Channel[Int], v: Int) -> Unit:
                await send(ch, v)

            async def recvOne(ch: Channel[Int]) -> Int:
                let v = await recv(ch)
                return v ?: -1

            async def closedRecv(ch: Channel[Int]) -> Int:
                close(ch)
                let v = await recv(ch)
                if v == null:
                    return 1
                return 0
            """;

    private final VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("chan.vjava", SOURCE);
    private final CoroutineScheduler scheduler = new CoroutineScheduler();

    private Object channel(long capacity) {
        return in.call("chan", "makeChannel", capacity);
    }

    private CoroutineScheduler.Coroutine start(String function, Object... args) {
        return scheduler.spawn(in, "chan", function, args);
    }

    private int runUntil(BooleanSupplier done, int maxTicks) {
        int ticks = 0;
        while (!done.getAsBoolean() && ticks < maxTicks) {
            scheduler.update(1.0 / 60.0);
            ticks++;
        }
        return ticks;
    }

    private static long expectedChecksum(int n) {
        long checksum = 0;
        for (int i = 0; i < n; i++) {
            checksum = checksum * 31 + i;
        }
        return checksum;
    }

    private void transfer(long capacity) {
        Object ch = channel(capacity);
        CoroutineScheduler.Coroutine prod = start("producer", ch, (long) MESSAGES);
        CoroutineScheduler.Coroutine cons = start("consumer", ch);
        int ticks = runUntil(cons::isDone, 200_000);
        assertTrue(cons.isDone(), "Consumer muss alle Nachrichten empfangen (Ticks: " + ticks + ")");
        assertTrue(prod.isDone());
        assertEquals((long) MESSAGES, cons.result(), "kein Element verloren oder doppelt (Kapazität " + capacity + ")");
        // die Prüfsumme ist reihenfolgeempfindlich: FIFO ohne Verlust und Duplikate
        assertEquals(expectedChecksum(MESSAGES), in.global("chan", "lastChecksum"));
        assertEquals(MESSAGES, in.traceSnapshot().length, "jede gesendete Nachricht wurde bestätigt");
    }

    @Test
    void unbufferedChannelDeliversTenThousandMessagesWithoutLoss() {
        transfer(0);
    }

    @Test
    void bufferedChannelDeliversTenThousandMessagesWithoutLoss() {
        transfer(16);
    }

    @Test
    void unbufferedSendBlocksUntilAReceiverArrives() {
        Object ch = channel(0);
        CoroutineScheduler.Coroutine prod = start("producer", ch, 3L);
        for (int i = 0; i < 20; i++) {
            scheduler.update(0.016);
        }
        assertEquals(0, in.traceSnapshot().length, "send ohne Empfänger darf nicht abschließen");
        assertFalse(prod.isTerminated());
        CoroutineScheduler.Coroutine cons = start("consumer", ch);
        runUntil(cons::isDone, 100);
        assertTrue(cons.isDone());
        assertArrayEquals(new long[]{0, 1, 2}, in.traceSnapshot());
    }

    @Test
    void bufferedSendBlocksExactlyWhenTheBufferIsFull() {
        Object ch = channel(16);
        CoroutineScheduler.Coroutine prod = start("producer", ch, 100L);
        for (int i = 0; i < 20; i++) {
            scheduler.update(0.016);
        }
        assertEquals(16, in.traceSnapshot().length, "genau die Kapazität passt in den Puffer");
        assertFalse(prod.isTerminated());
        assertEquals(16, ((VJavaConcurrency.Channel) ch).buffered());
    }

    @Test
    void blockingBehaviourIsIdenticalOnEveryRun() {
        long[][] logs = new long[3][];
        int[] ticks = new int[3];
        for (int run = 0; run < 3; run++) {
            VJavaCoreInterpreter interp = VJavaCoreInterpreter.fromSource("chan.vjava", SOURCE);
            CoroutineScheduler s = new CoroutineScheduler();
            Object ch = interp.call("chan", "makeChannel", 4L);
            s.spawn(interp, "chan", "producer", ch, 200L);
            CoroutineScheduler.Coroutine c = s.spawn(interp, "chan", "consumer", ch);
            int t = 0;
            while (!c.isDone() && t < 10_000) {
                s.update(0.016);
                t++;
            }
            logs[run] = interp.traceSnapshot();
            ticks[run] = t;
        }
        assertEquals(200, logs[0].length);
        assertArrayEquals(logs[0], logs[1]);
        assertArrayEquals(logs[0], logs[2]);
        assertEquals(ticks[0], ticks[1]);
        assertEquals(ticks[0], ticks[2]);
    }

    @Test
    void receiveOnClosedChannelYieldsNull() {
        CoroutineScheduler.Coroutine c = start("closedRecv", channel(2));
        runUntil(c::isDone, 10);
        assertEquals(1L, c.result());
    }

    @Test
    void parkedReceiverIsWokenByLaterSend() {
        Object ch = channel(0);
        CoroutineScheduler.Coroutine r = start("recvOne", ch);
        scheduler.update(0.016);
        assertFalse(r.isDone());
        start("sendOne", ch, 42L);
        runUntil(r::isDone, 10);
        assertEquals(42L, r.result());
    }

    @Test
    void selectTakesTheFirstReadyBranchInDeclarationOrder() {
        Object a = channel(1);
        Object b = channel(1);
        start("sendOne", b, 9L);
        start("sendOne", a, 4L);
        scheduler.update(0.016);
        // beide Kanäle sind bereit → der zuerst deklarierte Zweig (a) gewinnt
        CoroutineScheduler.Coroutine m = start("muxValues", a, b);
        runUntil(m::isDone, 10);
        assertEquals(40L, m.result());
    }

    @Test
    void selectBlocksUntilABranchBecomesReadyAndPicksThatBranch() {
        Object a = channel(0);
        Object b = channel(0);
        CoroutineScheduler.Coroutine m = start("muxValues", a, b);
        for (int i = 0; i < 5; i++) {
            scheduler.update(0.016);
        }
        assertFalse(m.isDone(), "select ohne bereiten Zweig wartet");
        start("sendOne", b, 3L);
        runUntil(m::isDone, 10);
        assertEquals(300L, m.result());
    }

    @Test
    void selectOverSeveralRoundsServesBothChannels() {
        Object a = channel(0);
        Object b = channel(0);
        CoroutineScheduler.Coroutine m = start("mux", a, b, 4L);
        start("sendOne", a, 1L);
        start("sendOne", b, 1L);
        start("sendOne", a, 1L);
        start("sendOne", b, 1L);
        runUntil(m::isDone, 50);
        assertTrue(m.isDone());
        String digits = Long.toString((Long) m.result());
        assertEquals(4, digits.length());
        assertEquals(2, digits.chars().filter(ch -> ch == '1').count(), "zweimal a: " + digits);
        assertEquals(2, digits.chars().filter(ch -> ch == '2').count(), "zweimal b: " + digits);
    }

    @Test
    void selectWithElseNeverBlocks() {
        Object a = channel(1);
        CoroutineScheduler.Coroutine empty = start("poll", a);
        scheduler.update(0.016);
        assertTrue(empty.isDone());
        assertEquals(-7L, empty.result());
        start("sendOne", a, 11L);
        scheduler.update(0.016);
        CoroutineScheduler.Coroutine ready = start("poll", a);
        scheduler.update(0.016);
        assertEquals(11L, ready.result());
    }

    @Test
    void selectSendArmCompletesWhenAReceiverIsWaiting() {
        Object out = channel(0);
        Object alt = channel(0);
        CoroutineScheduler.Coroutine r = start("recvOne", out);
        scheduler.update(0.016);
        CoroutineScheduler.Coroutine s = start("sender", out, alt);
        runUntil(() -> r.isDone() && s.isDone(), 10);
        assertEquals(5L, r.result());
        assertEquals(1L, s.result());
    }

    @Test
    void channelsAreTypedAtCompileTime() {
        VJavaTypeChecker.Result bad = VJavaTypeChecker.checkSource("t.vjava", """
                async def f(ch: Channel[Int]) -> Unit:
                    await send(ch, true)
                """);
        assertTrue(bad.has(VJavaDiagnostic.Code.TYPE_MISMATCH), bad.diagnostics().toString());
        VJavaTypeChecker.Result outside = VJavaTypeChecker.checkSource("t.vjava", """
                def f(ch: Channel[Int]) -> Unit:
                    select:
                        recv(ch) as x:
                            trace(1)
                """);
        assertTrue(outside.has(VJavaDiagnostic.Code.AWAIT_OUTSIDE_ASYNC), outside.diagnostics().toString());
        VJavaTypeChecker.Result angle = VJavaTypeChecker.checkSource("t.vjava", """
                def make() -> Channel<Int> = channel(3)
                """);
        assertFalse(angle.hasErrors(), angle.diagnostics().toString());
        assertEquals("() -> Channel[Int]", angle.typeOf("t", "make"));
    }
}
