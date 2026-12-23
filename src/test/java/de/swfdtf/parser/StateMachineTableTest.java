package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1176}: Sprungtabelle mit Hooks, und der Strict-Linter meldet einen unerlaubten
 * Übergang statisch.
 */
class StateMachineTableTest {

    private static final String NPC = """
            # NPC-Steuerung
            idle -> notice -> alert
            alert -> attack -> combat
            combat -> flee -> idle
            alert -> calm -> idle
            """;

    @Test
    void strictLinterReportsUndeclaredTransitionBeforeRuntime() {
        StateMachineTable table = StateMachineTable.parse(NPC);
        assertTrue(table.lint("idle", List.of("notice", "attack"), true).isEmpty(), "deklarierter Ablauf");

        List<StateMachineTable.Diagnostic> direct = table.lint("idle", List.of("attack"), true);
        assertEquals(1, direct.size(), direct.toString());
        assertEquals("FSM_UNDECLARED_TRANSITION", direct.get(0).code());
        assertTrue(direct.get(0).message().contains("idle -> attack"), direct.get(0).message());
        assertTrue(table.lint("idle", List.of("attack"), false).isEmpty(), "permissiv: kein statischer Befund");

        List<StateMachineTable.Diagnostic> late = table.lint("idle", List.of("notice", "flee"), true);
        assertEquals(1, late.size(), late.toString());
        assertTrue(late.get(0).message().contains("alert -> flee"), late.get(0).message());
    }

    @Test
    void jumpTableIsTheDeclaredTransitionFunction() {
        StateMachineTable table = StateMachineTable.parse(NPC);
        assertEquals("alert", table.next("idle", "notice"));
        assertEquals("combat", table.next("alert", "attack"));
        assertNull(table.next("idle", "attack"));
        int[][] jump = table.jumpTable();
        List<String> states = table.states();
        assertEquals(states.indexOf("alert"), jump[states.indexOf("idle")][0]);
        assertEquals(StateMachineTable.NO_TRANSITION, jump[states.indexOf("idle")][jump[0].length - 1]);
    }

    @Test
    void hooksRunOnExitThenOnEnterOnDeclaredEvents() {
        StateMachineTable table = StateMachineTable.parse(NPC);
        List<String> log = new ArrayList<>();
        StateMachineTable.Runner runner = new StateMachineTable.Runner(table, "idle", true,
                s -> log.add("enter " + s), s -> log.add("exit " + s));
        runner.fire("notice");
        runner.fire("calm");
        assertEquals("idle", runner.state());
        assertEquals(List.of("exit idle", "enter alert", "exit alert", "enter idle"), log);
        assertThrows(IllegalStateException.class, () -> runner.fire("attack"));
        assertEquals("idle", runner.state(), "unerlaubter Übergang ändert den Zustand nicht");
    }

    @Test
    void rejectsMalformedAndContradictoryTransitions() {
        assertThrows(IllegalArgumentException.class, () -> StateMachineTable.parse("idle -> notice"));
        assertThrows(IllegalArgumentException.class,
                () -> StateMachineTable.parse("idle -> notice -> alert\nidle -> notice -> combat"));
    }
}
