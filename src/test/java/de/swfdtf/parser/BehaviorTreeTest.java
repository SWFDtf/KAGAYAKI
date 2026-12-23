package de.swfdtf.parser;

import de.swfdtf.parser.BehaviorTree.Leaf;
import de.swfdtf.parser.BehaviorTree.Node;
import de.swfdtf.parser.BehaviorTree.Parallel;
import de.swfdtf.parser.BehaviorTree.Selector;
import de.swfdtf.parser.BehaviorTree.Sequence;
import de.swfdtf.parser.BehaviorTree.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #1177}: ein höher priorisierter Selector-Zweig bricht die aktive Leaf-Coroutine im selben
 * Tick ab.
 */
class BehaviorTreeTest {

    @Test
    void higherPrioritySuccessAbortsRunningLeafImmediately() {
        AtomicInteger alarm = new AtomicInteger();
        AtomicInteger aborts = new AtomicInteger();
        AtomicInteger patrolSteps = new AtomicInteger();
        Node guard = new Leaf(() -> alarm.get() == 1 ? Status.SUCCESS : Status.FAILURE, () -> { });
        Node patrol = new Leaf(() -> {
            patrolSteps.incrementAndGet();
            return Status.RUNNING;
        }, aborts::incrementAndGet);
        Node root = new Selector(List.of(guard, patrol));

        assertEquals(Status.RUNNING, root.tick());
        assertEquals(1, patrolSteps.get());
        assertEquals(0, aborts.get());

        alarm.set(1);
        assertEquals(Status.SUCCESS, root.tick());
        assertEquals(1, aborts.get(), "Abbruch im selben Tick, in dem der Vorrang-Zweig erfolgreich ist");
        assertEquals(1, patrolSteps.get(), "der abgebrochene Zweig läuft nicht weiter");
    }

    @Test
    void higherPriorityRunningChildPreemptsLowerRunningLeaf() {
        AtomicInteger mode = new AtomicInteger();
        AtomicInteger aborts = new AtomicInteger();
        Node guard = new Leaf(() -> mode.get() == 1 ? Status.RUNNING : Status.FAILURE, () -> { });
        Node patrol = new Leaf(() -> Status.RUNNING, aborts::incrementAndGet);
        Node root = new Selector(List.of(guard, patrol));

        assertEquals(Status.RUNNING, root.tick());
        mode.set(1);
        assertEquals(Status.RUNNING, root.tick());
        assertEquals(1, aborts.get());
    }

    @Test
    void sequenceResumesRunningChildInsteadOfRestartingIt() {
        AtomicInteger first = new AtomicInteger();
        AtomicInteger second = new AtomicInteger();
        Node a = new Leaf(() -> first.incrementAndGet() < 3 ? Status.RUNNING : Status.SUCCESS, () -> { });
        Node b = new Leaf(() -> {
            second.incrementAndGet();
            return Status.SUCCESS;
        }, () -> { });
        Node root = new Sequence(List.of(a, b));

        assertEquals(Status.RUNNING, root.tick());
        assertEquals(Status.RUNNING, root.tick());
        assertEquals(Status.SUCCESS, root.tick());
        assertEquals(3, first.get(), "Kind a wird fortgesetzt, nicht neu gestartet");
        assertEquals(1, second.get());
    }

    @Test
    void parallelSucceedsAtThresholdAndDoesNotAbortFinishedChildren() {
        AtomicInteger ySteps = new AtomicInteger();
        AtomicInteger yAborts = new AtomicInteger();
        Node x = new Leaf(() -> Status.SUCCESS, () -> { });
        Node y = new Leaf(() -> ySteps.incrementAndGet() < 3 ? Status.RUNNING : Status.SUCCESS,
                yAborts::incrementAndGet);
        Node z = new Leaf(() -> Status.FAILURE, () -> { });
        Node root = new Parallel(List.of(x, y, z), 2);

        assertEquals(Status.RUNNING, root.tick());
        assertEquals(Status.RUNNING, root.tick());
        assertEquals(Status.SUCCESS, root.tick());
        assertEquals(0, yAborts.get());
        assertThrows(IllegalArgumentException.class, () -> new Parallel(List.of(x, y), 3));
    }
}
