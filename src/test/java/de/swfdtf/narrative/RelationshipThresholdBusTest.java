package de.swfdtf.narrative;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Akzeptanztest für {@code #4241}: Schwellenwert-Trigger mit Hysterese. */
class RelationshipThresholdBusTest {

    private static final CharacterId A = CharacterId.of("ada");
    private static final CharacterId B = CharacterId.of("ben");

    private final RelationshipGraph graph = new RelationshipGraph();
    private final RelationshipThresholdBus bus = new RelationshipThresholdBus(graph);
    private final List<RelationshipThresholdBus.Crossing> fired = new ArrayList<>();
    private long tick;

    private void set(double points) {
        long target = Math.round(points * RelationshipGraph.UNITS_PER_POINT);
        graph.apply(++tick, List.of(new RelationDelta(A, B, RelationAxis.TRUST,
                target - graph.value(A, B, RelationAxis.TRUST))));
    }

    @Test
    void crossingTrust50FiresExactlyOnceUntilBelow45() {
        bus.onThresholdCrossed(A, B, RelationAxis.TRUST, RelationshipThresholdBus.Op.GREATER_OR_EQUAL, 50, 5,
                fired::add);
        set(40);
        assertEquals(0, fired.size());
        set(50);
        assertEquals(1, fired.size());
        for (double v : new double[] {49, 51, 46, 50, 45, 50, 80}) {
            set(v);
        }
        assertEquals(1, fired.size(), "Oszillation im Hystereseband darf nicht erneut feuern");
        set(44.999999);
        assertEquals(1, fired.size());
        set(50);
        assertEquals(2, fired.size());
        assertEquals(50.0, fired.get(1).now());
    }

    @Test
    void otherPairOrAxisDoesNotTriggerAndAlreadyMetConditionIsNoCrossing() {
        set(70);
        bus.onThresholdCrossed(A, B, RelationAxis.TRUST, RelationshipThresholdBus.Op.GREATER_OR_EQUAL, 50, 5,
                fired::add);
        bus.onThresholdCrossed(A, B, RelationAxis.FEAR, RelationshipThresholdBus.Op.GREATER, 10, 0, fired::add);
        set(75);
        graph.apply(++tick, List.of(RelationDelta.ofPoints(B, A, RelationAxis.FEAR, 30)));
        assertEquals(0, fired.size());
    }

    @Test
    void downwardOperatorUsesMirroredHysteresis() {
        bus.onThresholdCrossed(A, B, RelationAxis.TRUST, RelationshipThresholdBus.Op.LESS_OR_EQUAL, -20, 5,
                fired::add);
        set(-20);
        set(-16);
        set(-25);
        assertEquals(1, fired.size());
        set(-14);
        set(-20);
        assertEquals(2, fired.size());
    }

    @Test
    void rollbackRestoresArmedStateWithoutFiring() {
        bus.onThresholdCrossed(A, B, RelationAxis.TRUST, RelationshipThresholdBus.Op.GREATER_OR_EQUAL, 50, 5,
                fired::add);
        set(47);
        set(60);
        graph.rollbackTo(1);
        assertEquals(1, fired.size());
        set(55);
        assertEquals(2, fired.size(), "nach Rollback vor das Ereignis ist der Trigger wieder scharf");
    }
}
