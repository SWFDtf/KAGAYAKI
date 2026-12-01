package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1845}: Unbestätigte Auflösungs- oder Vollbildänderung stellt exakt nach {@code 15.0 s} den
 * Vorzustand wieder her.
 */
class UiBindingTransactionTest {

    private static final long SECOND = 1_000_000_000L;
    private static final long T0 = 123_456_789_000L;

    private final Map<String, Object> display = new LinkedHashMap<>();
    private final List<UiBindingTransaction.DiffPatch> applied = new ArrayList<>();

    private UiBindingTransaction newTransaction() {
        display.put("display.resolution", "1920x1080");
        display.put("display.fullscreen", Boolean.FALSE);
        display.put("audio.master", 0.8f);
        return new UiBindingTransaction(display, Set.of("display.resolution", "display.fullscreen"), patch -> {
            applied.add(patch);
            display.putAll(patch.after());
        });
    }

    @Test
    void unconfirmedResolutionChangeRevertsExactlyAfterFifteenSeconds() {
        UiBindingTransaction tx = newTransaction();
        Map<String, Object> before = new LinkedHashMap<>(display);
        tx.set("display.resolution", "2560x1440");
        assertEquals("1920x1080", display.get("display.resolution"), "Formularänderung wird nicht sofort angewendet");
        tx.apply(T0);
        assertEquals("2560x1440", display.get("display.resolution"));
        assertEquals(UiBindingTransaction.Phase.AWAITING_CONFIRMATION, tx.phase());
        assertFalse(tx.update(T0 + 15 * SECOND - 1), "14,999999999 s: noch kein Rollback");
        assertEquals("2560x1440", display.get("display.resolution"));
        assertEquals(1, tx.remainingNanos(T0 + 15 * SECOND - 1));
        assertTrue(tx.update(T0 + 15 * SECOND), "exakt 15,0 s: Rollback");
        assertEquals(before, display, "Vorzustand vollständig wiederhergestellt");
        assertEquals(before, tx.committedValues());
        assertEquals(UiBindingTransaction.Phase.CLEAN, tx.phase());
        assertFalse(tx.update(T0 + 16 * SECOND), "Rollback genau einmal");
        assertEquals(2, applied.size());
    }

    @Test
    void unconfirmedFullscreenChangeRevertsAtFifteenSecondsButKeepsNonDisplaySettings() {
        UiBindingTransaction tx = newTransaction();
        tx.set("display.fullscreen", Boolean.TRUE);
        tx.set("audio.master", 0.5f);
        UiBindingTransaction.DiffPatch patch = tx.apply(T0);
        assertEquals(Map.of("display.fullscreen", true, "audio.master", 0.5f), patch.after());
        assertEquals(Map.of("display.fullscreen", false, "audio.master", 0.8f), patch.before());
        for (long t = T0; t < T0 + 15 * SECOND; t += 16_666_667L) {
            assertFalse(tx.update(t));
        }
        assertTrue(tx.update(T0 + 15 * SECOND));
        assertEquals(Boolean.FALSE, display.get("display.fullscreen"));
        assertEquals(0.5f, display.get("audio.master"));
    }

    @Test
    void confirmedChangeStaysAndDiscardDropsPendingEdits() {
        UiBindingTransaction tx = newTransaction();
        tx.set("display.resolution", "1280x720");
        tx.apply(T0);
        assertTrue(tx.confirm());
        assertFalse(tx.update(T0 + 20 * SECOND));
        assertEquals("1280x720", display.get("display.resolution"));
        tx.set("display.fullscreen", Boolean.TRUE);
        assertEquals(UiBindingTransaction.Phase.EDITING, tx.phase());
        assertEquals(Boolean.TRUE, tx.get("display.fullscreen"));
        tx.discard();
        assertEquals(UiBindingTransaction.Phase.CLEAN, tx.phase());
        assertTrue(tx.apply(T0).isEmpty());
        assertEquals(Boolean.FALSE, display.get("display.fullscreen"));
        tx.set("audio.master", 0.3f);
        tx.apply(T0);
        assertEquals(UiBindingTransaction.Phase.CLEAN, tx.phase(), "Audio-Änderung braucht keine Bestätigung");
    }
}
