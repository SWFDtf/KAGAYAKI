package de.swfdtf.ai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Live-Debugger-Protokoll ({@code #4431}) über echte Loopback-Sockets.
 */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class BtDebuggerTest {

    /** Sequenz(0) mit Aktionen an Knoten 1 und 2. */
    private static final BehaviorTreeProgram PROGRAM =
            BehaviorTreeProgram.builder().sequence().action(0).action(1).end().build();

    @Test
    void deltasArriveUnderTwoMilliseconds() throws IOException, InterruptedException {
        AtomicInteger calls = new AtomicInteger();
        BehaviorTreeRuntime runtime = new BehaviorTreeRuntime(PROGRAM, 1,
                (agent, id, action) -> id == 1 && calls.incrementAndGet() % 2 == 1
                        ? BtStatus.RUNNING : BtStatus.SUCCESS);
        try (BtDebugServer server = new BtDebugServer(PROGRAM.nodeCount(), 0);
                BtDebugClient client = new BtDebugClient(server.port())) {
            assertTrue(server.awaitClient(5_000));
            runtime.setTracer(server);
            assertEquals(BtStatus.RUNNING, runtime.tick(0));
            BtDebugClient.Delta first = assertInstanceOf(BtDebugClient.Delta.class, client.poll(5_000));
            assertEquals(List.of(new BtDebugClient.Change(1, BtStatus.SUCCESS),
                    new BtDebugClient.Change(2, BtStatus.RUNNING),
                    new BtDebugClient.Change(0, BtStatus.RUNNING)), first.changes());
            assertTrue(first.tickNanos() > 0, "Tick-Dauer wird übertragen");
            runtime.tick(0);
            BtDebugClient.Delta second = assertInstanceOf(BtDebugClient.Delta.class, client.poll(5_000));
            assertEquals(List.of(new BtDebugClient.Change(2, BtStatus.SUCCESS),
                    new BtDebugClient.Change(0, BtStatus.SUCCESS)), second.changes(), "nur Änderungen");

            long[] latency = new long[1_000];
            for (int i = -500; i < latency.length; i++) {
                runtime.tick(0);
                BtDebugClient.Delta delta = assertInstanceOf(BtDebugClient.Delta.class, client.poll(5_000));
                if (i >= 0) {
                    latency[i] = delta.receivedNanos() - delta.sentNanos();
                }
            }
            Arrays.sort(latency);
            int cores = Runtime.getRuntime().availableProcessors();
            double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            System.out.println("BT-Debugger Latenz: median " + latency[500] / 1000.0 + " us, p99 "
                    + latency[990] / 1000.0 + " us, max " + latency[999] / 1000.0 + " us, load " + load);
            if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
                assertTrue(latency[999] < 2_000_000, "max " + latency[999] + " ns >= 2 ms");
            }
        }
    }

    @Test
    void pausesExactlyBeforeTheBreakpointNodeAndResumes() throws IOException, InterruptedException {
        AtomicInteger first = new AtomicInteger();
        AtomicInteger second = new AtomicInteger();
        BehaviorTreeRuntime runtime = new BehaviorTreeRuntime(PROGRAM, 1, (agent, id, action) -> {
            (id == 0 ? first : second).incrementAndGet();
            return BtStatus.SUCCESS;
        });
        try (BtDebugServer server = new BtDebugServer(PROGRAM.nodeCount(), 0);
                BtDebugClient client = new BtDebugClient(server.port())) {
            assertTrue(server.awaitClient(5_000));
            runtime.setTracer(server);
            client.setBreakpoint(2);
            AtomicReference<BtStatus> result = new AtomicReference<>();
            CountDownLatch done = tickAsync(runtime, result);
            BtDebugClient.Delta before = assertInstanceOf(BtDebugClient.Delta.class, client.poll(5_000));
            assertEquals(List.of(new BtDebugClient.Change(1, BtStatus.SUCCESS)), before.changes());
            BtDebugClient.Paused paused = assertInstanceOf(BtDebugClient.Paused.class, client.poll(5_000));
            assertEquals(2, paused.node());
            assertFalse(done.await(100, TimeUnit.MILLISECONDS), "Tick steht");
            assertEquals(1, first.get());
            assertEquals(0, second.get(), "Knoten mit Breakpoint noch nicht ausgeführt");
            client.resume();
            assertTrue(done.await(5, TimeUnit.SECONDS));
            assertEquals(1, second.get());
            assertEquals(BtStatus.SUCCESS, result.get());

            client.poll(5_000);
            client.clearBreakpoint(2);
            runtime.tick(0);
            assertInstanceOf(BtDebugClient.Delta.class, client.poll(5_000));
            assertNull(client.poll(50));
        }
    }

    @Test
    void disconnectReleasesAPausedTick() throws IOException, InterruptedException {
        BehaviorTreeRuntime runtime = new BehaviorTreeRuntime(PROGRAM, 1, (a, id, action) -> BtStatus.SUCCESS);
        try (BtDebugServer server = new BtDebugServer(PROGRAM.nodeCount(), 0)) {
            BtDebugClient client = new BtDebugClient(server.port());
            assertTrue(server.awaitClient(5_000));
            runtime.setTracer(server);
            client.setBreakpoint(0);
            CountDownLatch done = tickAsync(runtime, new AtomicReference<>());
            while (!(client.poll(5_000) instanceof BtDebugClient.Paused)) {
                assertFalse(done.await(1, TimeUnit.MILLISECONDS));
            }
            client.close();
            assertTrue(done.await(5, TimeUnit.SECONDS));
        }
    }

    private static CountDownLatch tickAsync(BehaviorTreeRuntime runtime, AtomicReference<BtStatus> result) {
        CountDownLatch done = new CountDownLatch(1);
        Thread thread = new Thread(() -> {
            result.set(runtime.tick(0));
            done.countDown();
        });
        thread.setDaemon(true);
        thread.start();
        return done;
    }
}
