package de.swfdtf.core;

import de.swfdtf.core.MultiTriggerInputNode.Binding;
import de.swfdtf.core.MultiTriggerInputNode.State;
import de.swfdtf.core.MultiTriggerInputNode.TriggerEvent;
import de.swfdtf.core.MultiTriggerInputNode.TriggerKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Zustandsautomat-Akzeptanztests für {@link MultiTriggerInputNode} ({@code #2443}).
 */
class MultiTriggerInputNodeTest {

    private static final long MS = 1_000_000L;

    @Test
    void stateMachineFiresShortTapHoldAndDoubleTapDeterministically() {
        MultiTriggerInputNode node = new MultiTriggerInputNode(
                Binding.of("LIGHT_ATTACK", "CHARGED_STRIKE", "DASH_STRIKE"));

        // 1. ShortTap: Druck + schnelles Loslassen, kein zweiter Druck innerhalb 260 ms -> SHORT_TAP bei 260 ms
        assertTrue(node.press(0L).isEmpty());
        assertEquals(State.PRESSED_FIRST, node.state());
        assertTrue(node.release(60 * MS).isEmpty());
        assertEquals(State.AWAITING_SECOND_TAP, node.state());
        assertTrue(node.poll(259 * MS).isEmpty());

        List<TriggerEvent> shortEvents = node.poll(260 * MS);
        assertEquals(1, shortEvents.size());
        assertEquals(TriggerKind.SHORT_TAP, shortEvents.get(0).kind());
        assertEquals("LIGHT_ATTACK", shortEvents.get(0).action());
        assertEquals(State.IDLE, node.state());

        // 2. Hold (> 220 ms): exakt bei 220 ms noch kein Hold; bei 221 ms -> HOLD; Loslassen danach ohne ShortTap
        long t0 = 500 * MS;
        assertTrue(node.press(t0).isEmpty());
        assertTrue(node.poll(t0 + 220 * MS).isEmpty());
        assertEquals(State.PRESSED_FIRST, node.state());

        List<TriggerEvent> holdEvents = node.poll(t0 + 221 * MS);
        assertEquals(1, holdEvents.size());
        assertEquals(TriggerKind.HOLD, holdEvents.get(0).kind());
        assertEquals("CHARGED_STRIKE", holdEvents.get(0).action());
        assertTrue(node.isHolding());
        assertEquals(State.HOLDING, node.state());

        assertTrue(node.release(t0 + 350 * MS).isEmpty());
        assertFalse(node.isHolding());
        assertEquals(State.IDLE, node.state());

        // 3. DoubleTap (< 260 ms): zweiter Druck bei +180 ms -> sofort DOUBLE_TAP ohne ShortTap oder Hold
        long d0 = 1000 * MS;
        assertTrue(node.press(d0).isEmpty());
        assertTrue(node.release(d0 + 50 * MS).isEmpty());
        assertEquals(State.AWAITING_SECOND_TAP, node.state());

        List<TriggerEvent> doubleEvents = node.press(d0 + 180 * MS);
        assertEquals(1, doubleEvents.size());
        assertEquals(TriggerKind.DOUBLE_TAP, doubleEvents.get(0).kind());
        assertEquals("DASH_STRIKE", doubleEvents.get(0).action());
        assertEquals(State.PRESSED_SECOND, node.state());

        assertTrue(node.release(d0 + 240 * MS).isEmpty());
        assertEquals(State.IDLE, node.state());
        assertTrue(node.poll(d0 + 600 * MS).isEmpty());
    }

    @Test
    void releaseBeforeHoldThresholdCancelsHoldCleanlyAndSupportsContexts() {
        // Reines Hold-Binding: Loslassen vor 220 ms bricht Hold komplett ab (keinerlei Event)
        MultiTriggerInputNode holdOnly = new MultiTriggerInputNode(Binding.of(null, "HEAVY_HOLD", null));
        holdOnly.press(0L);
        holdOnly.poll(150 * MS);
        assertTrue(holdOnly.release(200 * MS).isEmpty());
        assertEquals(State.IDLE, holdOnly.state());
        assertTrue(holdOnly.poll(400 * MS).isEmpty());

        // Kontextwechsel zwischen "Gameplay" und "UI" auf derselben Taste
        MultiTriggerInputNode ctxNode = new MultiTriggerInputNode()
                .bind("Gameplay", "A", Binding.of("INTERACT", "HOLD_USE", null))
                .bind("UI", "A", Binding.of("CONFIRM", "CONTEXT_MENU", "INSPECT"));

        ctxNode.setActiveContext("Gameplay");
        ctxNode.press("A", 500 * MS);
        // Ohne DoubleTap-Belegung feuert ShortTap sofort beim Loslassen vor der Hold-Schwelle
        List<TriggerEvent> gpEvents = ctxNode.release("A", 580 * MS);
        assertEquals(1, gpEvents.size());
        assertEquals("Gameplay", gpEvents.get(0).context());
        assertEquals("INTERACT", gpEvents.get(0).action());

        ctxNode.setActiveContext("UI");
        ctxNode.press("A", 700 * MS);
        ctxNode.release("A", 740 * MS);
        List<TriggerEvent> uiDouble = ctxNode.press("A", 860 * MS);
        assertEquals(1, uiDouble.size());
        assertEquals("UI", uiDouble.get(0).context());
        assertEquals("INSPECT", uiDouble.get(0).action());
        ctxNode.release("A", 900 * MS);

        // Kontextwechsel während laufendem Druck setzt Zustand auf IDLE zurück
        ctxNode.press("A", 1000 * MS);
        assertEquals(State.PRESSED_FIRST, ctxNode.state("A"));
        ctxNode.setActiveContext("Gameplay");
        assertEquals(State.IDLE, ctxNode.state("A"));
    }
}
