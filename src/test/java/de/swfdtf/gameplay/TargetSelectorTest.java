package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Prüft Zielauswahl, AoE-Geometrie und Freund-Feind-Filter ({@code #4040}). */
class TargetSelectorTest {

    private static final TargetSelector.Unit CASTER = new TargetSelector.Unit("P", 0, 0.0, 0.0);

    private static List<String> ids(List<TargetSelector.Unit> units) {
        return units.stream().map(TargetSelector.Unit::id).toList();
    }

    private static TargetSelector.Query query(TargetSelector.Shape shape, double radius, double angle,
                                              TargetSelector.Relation relation) {
        return new TargetSelector.Query(shape, null, radius, angle, 0.0, relation);
    }

    @Test
    void ninetyDegreeConeSelectsExactlyUnitsInsideRadiusAndAngle() {
        List<TargetSelector.Unit> units = List.of(
                CASTER,
                new TargetSelector.Unit("A", 1, 3.0, 0.0),
                new TargetSelector.Unit("B", 1, 3.0, 2.0),
                new TargetSelector.Unit("C", 1, 0.0, 4.0),
                new TargetSelector.Unit("D", 1, 4.0, 4.0),
                new TargetSelector.Unit("E", 1, 2.0, -1.5),
                new TargetSelector.Unit("F", 1, -3.0, 0.0));

        List<TargetSelector.Unit> hits = TargetSelector.select(
                query(TargetSelector.Shape.CONE, 5.0, 90.0, TargetSelector.Relation.ANY), CASTER, 1.0, 0.0, units);

        assertEquals(List.of("A", "B", "E"), ids(hits));
    }

    @Test
    void coneRespectsFriendFoeFilter() {
        List<TargetSelector.Unit> units = List.of(
                CASTER,
                new TargetSelector.Unit("A", 1, 3.0, 0.0),
                new TargetSelector.Unit("B", 0, 3.0, 2.0),
                new TargetSelector.Unit("E", 1, 2.0, -1.5));

        assertEquals(List.of("A", "E"), ids(TargetSelector.select(
                query(TargetSelector.Shape.CONE, 5.0, 90.0, TargetSelector.Relation.ENEMIES), CASTER, 1.0, 0.0,
                units)));
        assertEquals(List.of("B"), ids(TargetSelector.select(
                query(TargetSelector.Shape.CONE, 5.0, 90.0, TargetSelector.Relation.ALLIES), CASTER, 1.0, 0.0,
                units)));
    }

    @Test
    void rowAndColumnMatchExactCoordinate() {
        List<TargetSelector.Unit> units = List.of(
                CASTER,
                new TargetSelector.Unit("R1", 1, 2.0, 0.0),
                new TargetSelector.Unit("R2", 1, -4.0, 0.0),
                new TargetSelector.Unit("C1", 1, 0.0, 3.0));

        assertEquals(List.of("R1", "R2"), ids(TargetSelector.select(
                query(TargetSelector.Shape.ROW, 0.0, 0.0, TargetSelector.Relation.ANY), CASTER, 1.0, 0.0, units)));
        assertEquals(List.of("C1"), ids(TargetSelector.select(
                query(TargetSelector.Shape.COLUMN, 0.0, 0.0, TargetSelector.Relation.ANY), CASTER, 1.0, 0.0,
                units)));
    }

    @Test
    void circleSelectsWithinRadiusAndSingleTargetByIdOnly() {
        List<TargetSelector.Unit> units = List.of(
                new TargetSelector.Unit("near", 1, 1.0, 1.0),
                new TargetSelector.Unit("far", 1, 5.0, 5.0),
                new TargetSelector.Unit("boss", 1, 9.0, 0.0));

        assertEquals(List.of("near"), ids(TargetSelector.select(
                query(TargetSelector.Shape.CIRCLE, 2.0, 0.0, TargetSelector.Relation.ANY), CASTER, 1.0, 0.0, units)));
        assertEquals(List.of("boss"), ids(TargetSelector.select(
                new TargetSelector.Query(TargetSelector.Shape.SINGLE_TARGET, "boss", 0.0, 0.0, 0.0,
                        TargetSelector.Relation.ANY), CASTER, 1.0, 0.0, units)));
    }

    @Test
    void linePierceSelectsAlongLengthAndWithinWidth() {
        List<TargetSelector.Unit> units = List.of(
                new TargetSelector.Unit("in1", 1, 2.0, 0.4),
                new TargetSelector.Unit("in2", 1, 6.0, -0.2),
                new TargetSelector.Unit("wide", 1, 2.0, 2.0),
                new TargetSelector.Unit("beyond", 1, 12.0, 0.0),
                new TargetSelector.Unit("behind", 1, -2.0, 0.0));
        TargetSelector.Query line = new TargetSelector.Query(TargetSelector.Shape.LINE_PIERCE, null, 10.0, 0.0,
                1.0, TargetSelector.Relation.ANY);

        assertEquals(List.of("in1", "in2"), ids(TargetSelector.select(line, CASTER, 1.0, 0.0, units)));
    }

    @Test
    void directionalShapesRejectZeroDirection() {
        assertThrows(IllegalArgumentException.class, () -> TargetSelector.select(
                query(TargetSelector.Shape.CONE, 5.0, 90.0, TargetSelector.Relation.ANY), CASTER, 0.0, 0.0,
                List.of(CASTER)));
    }
}
