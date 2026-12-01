package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der Event-Stream-Komponenten mit Auto-Clear-Phase ({@code #3447}).
 */
class EventStreamTest {

    private static final int TICKS = 300;

    /** Kollisions-Event. */
    record CollisionEvent(int id, long tick, long a, long b) {
    }

    /** Dialog-Trigger-Event. */
    record DialogTrigger(int id, long tick, String key) {
    }

    /** Protokoll eines lesenden Systems: Event-ID → Lese-Ticks. */
    private static final class ReadLog {
        final Map<Integer, List<Long>> collisions = new HashMap<>();
        final Map<Integer, List<Long>> dialogs = new HashMap<>();
    }

    /**
     * Akzeptanz {@code #3447}: Jedes Event wird von allen Systemen (vor und nach dem Sender, sequentiell und parallel
     * geplant) genau einmal im gültigen Zeitfenster gelesen und danach automatisch verworfen.
     */
    @Test
    void everyEventIsReadExactlyOnceByEverySystemWithinItsWindowAndDiscardedAfterwards() throws Exception {
        runScenario(null);
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            runScenario(executor);
        } finally {
            executor.shutdownNow();
        }
    }

    private void runScenario(ExecutorService executor) {
        try (EcsWorld world = new EcsWorld(1024)) {
            EventStream<CollisionEvent> collisions = new EventStream<>(CollisionEvent.class, 4);
            EventStream<DialogTrigger> dialogs = new EventStream<>(DialogTrigger.class, 4);
            String collisionKey = EventStream.accessKey(CollisionEvent.class);
            String dialogKey = EventStream.accessKey(DialogTrigger.class);
            Map<Integer, Long> collisionSent = new HashMap<>();
            Map<Integer, Long> dialogSent = new HashMap<>();
            PhasePipeline pipeline = new PhasePipeline();

            String[] readerNames = {"inputReader", "postLogicReader", "renderReaderA", "renderReaderB"};
            SystemPhase[] readerPhases = {SystemPhase.INPUT, SystemPhase.POST_LOGIC, SystemPhase.RENDER_EXTRACT,
                SystemPhase.RENDER_EXTRACT};
            List<ReadLog> logs = new ArrayList<>();
            for (int r = 0; r < readerNames.length; r++) {
                ReadLog log = new ReadLog();
                logs.add(log);
                EventStream.Reader<CollisionEvent> cr = collisions.reader();
                EventStream.Reader<DialogTrigger> dr = dialogs.reader();
                Consumer<CollisionEvent> onCollision = e -> log.collisions
                        .computeIfAbsent(e.id(), k -> new ArrayList<>()).add(collisions.tick());
                Consumer<DialogTrigger> onDialog = e -> log.dialogs
                        .computeIfAbsent(e.id(), k -> new ArrayList<>()).add(dialogs.tick());
                pipeline.add(readerPhases[r], system(readerNames[r], () -> {
                    cr.read(onCollision);
                    dr.read(onDialog);
                }), Set.of(collisionKey, dialogKey), Set.of());
            }
            int[] ids = new int[2];
            pipeline.add(SystemPhase.LOGIC, system("collisionWriter", () -> {
                long t = collisions.tick();
                // 0..10 Events (auch über mehrere Ring-Chunks); im letzten Tick keine, damit Leser vor dem Sender
                // die Events des vorletzten Ticks noch abholen.
                int n = t < TICKS - 1 ? (int) (t % 11) : 0;
                for (int i = 0; i < n; i++) {
                    int id = ids[0]++;
                    collisionSent.put(id, t);
                    collisions.send(new CollisionEvent(id, t, i, i + 1));
                }
            }), Set.of(), Set.of(collisionKey));
            pipeline.add(SystemPhase.LOGIC, system("dialogWriter", () -> {
                long t = dialogs.tick();
                if (t % 3 == 0 && t < TICKS - 1) {
                    int id = ids[1]++;
                    dialogSent.put(id, t);
                    dialogs.send(new DialogTrigger(id, t, "line" + id));
                }
            }), Set.of(), Set.of(dialogKey));
            pipeline.add(SystemPhase.CLEANUP, collisions.autoClearSystem(), Set.of(), Set.of(collisionKey));
            pipeline.add(SystemPhase.CLEANUP, dialogs.autoClearSystem(), Set.of(), Set.of(dialogKey));

            for (int t = 0; t < TICKS; t++) {
                pipeline.run(world, 1.0 / 60.0, executor);
                // Nach der Auto-Clear-Phase: nur Events der letzten beiden Ticks sind noch vorhanden.
                long lastTick = collisions.tick() - 1;
                long expectedLive = collisionSent.values().stream().filter(s -> s >= lastTick).count();
                assertEquals(expectedLive, collisions.liveCount(), "live collisions after tick " + t);
                assertEquals(collisions.liveCount(), collisions.retainedSlots(), "no stale slots after tick " + t);
            }
            // Zwei Leerlauf-Ticks ohne Sender: alles verfällt automatisch.
            collisions.update();
            dialogs.update();
            collisions.update();
            dialogs.update();
            assertEquals(0, collisions.liveCount());
            assertEquals(0, collisions.retainedSlots());
            assertEquals(0, dialogs.retainedSlots());
            assertEquals(collisionSent.size(), collisions.expiredCount());
            assertEquals(dialogSent.size(), dialogs.expiredCount());

            assertTrue(collisionSent.size() > 1000);
            for (int r = 0; r < logs.size(); r++) {
                ReadLog log = logs.get(r);
                assertWindow(readerNames[r], collisionSent, log.collisions);
                assertWindow(readerNames[r], dialogSent, log.dialogs);
            }
        }
    }

    private static void assertWindow(String reader, Map<Integer, Long> sent, Map<Integer, List<Long>> read) {
        assertEquals(sent.keySet(), read.keySet(), reader + " saw every event");
        for (Map.Entry<Integer, Long> e : sent.entrySet()) {
            List<Long> ticks = read.get(e.getKey());
            assertEquals(1, ticks.size(), reader + " read event " + e.getKey() + " exactly once");
            long age = ticks.get(0) - e.getValue();
            assertTrue(age >= 0 && age < EventStream.LIFETIME_TICKS,
                    reader + " read event " + e.getKey() + " outside its window (age " + age + ")");
        }
    }

    @Test
    void readerThatSkipsTheWindowMissesExpiredEventsAndNeverSeesThemAgain() {
        EventStream<DialogTrigger> stream = new EventStream<>(DialogTrigger.class, 2);
        EventStream.Reader<DialogTrigger> lagging = stream.reader();
        EventStream.Reader<DialogTrigger> punctual = stream.reader();
        List<Integer> seen = new ArrayList<>();
        stream.send(new DialogTrigger(0, 0, "a"));
        stream.send(new DialogTrigger(1, 0, "b"));
        stream.send(new DialogTrigger(2, 0, "c"));
        stream.update();
        stream.send(new DialogTrigger(3, 1, "d"));
        assertEquals(4, punctual.read(e -> seen.add(e.id())));
        assertEquals(List.of(0, 1, 2, 3), seen);
        assertEquals(0, punctual.read(e -> seen.add(e.id())), "kein zweites Lesen");
        stream.update(); // Tick 2: Events aus Tick 0 verfallen
        assertEquals(3, stream.expiredCount());
        List<Integer> late = new ArrayList<>();
        assertEquals(1, lagging.read(e -> late.add(e.id())));
        assertEquals(List.of(3), late);
        assertEquals(3, lagging.missed());
        stream.update();
        assertEquals(0, stream.liveCount());
        assertEquals(0, stream.retainedSlots());
    }

    private static EcsSystem system(String name, Runnable body) {
        return new EcsSystem() {
            @Override
            public void update(EcsWorld world, double deltaSeconds) {
                body.run();
            }

            @Override
            public String name() {
                return name;
            }
        };
    }
}
