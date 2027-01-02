package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5060}: Treffer-Sound wird bei 5 Rollbacks in Folge genau einmal abgespielt; nach Rollback
 * entfallene Vorhersage-Ereignisse werden storniert.
 */
class RollbackEventFilterTest {

    private static final class RecordingListener implements RollbackEventFilter.Listener {
        final List<RollbackEventFilter.EventKey> triggered = new ArrayList<>();
        final List<RollbackEventFilter.EventKey> cancelled = new ArrayList<>();
        final List<Long> cancelledHandles = new ArrayList<>();
        long nextHandle = 100L;

        @Override
        public long onTrigger(RollbackEventFilter.EventKey key) {
            triggered.add(key);
            return nextHandle++;
        }

        @Override
        public void onCancel(RollbackEventFilter.EventKey key, long handle) {
            cancelled.add(key);
            cancelledHandles.add(handle);
        }
    }

    @Test
    void hitSoundPlaysExactlyOnceAcrossFiveConsecutiveRollbacks() {
        RecordingListener listener = new RecordingListener();
        RollbackEventFilter filter = new RollbackEventFilter(listener);

        // Ursprüngliche Simulation: Tick 10 löst Treffer-Sound und Hit-Spark aus
        assertTrue(filter.emit(10L, RollbackEventFilter.Kind.AUDIO, "hit_sound", 1));
        assertTrue(filter.emit(10L, RollbackEventFilter.Kind.VFX, "hit_spark", 1));
        assertEquals(2L, filter.triggeredCount());

        // 5 Rollbacks in Folge zurück auf Tick 8 mit Resimulation bis Tick 15
        for (int rb = 0; rb < 5; rb++) {
            filter.beginRollback(8L);
            assertTrue(filter.isResimulating());
            assertFalse(filter.emit(10L, RollbackEventFilter.Kind.AUDIO, "hit_sound", 1));
            assertFalse(filter.emit(10L, RollbackEventFilter.Kind.VFX, "hit_spark", 1));
            assertEquals(0, filter.endRollback(15L));
            assertFalse(filter.isResimulating());
        }

        long hitSoundPlays = listener.triggered.stream()
                .filter(k -> k.eventId().equals("hit_sound"))
                .count();
        long hitSparkSpawns = listener.triggered.stream()
                .filter(k -> k.eventId().equals("hit_spark"))
                .count();

        assertEquals(1L, hitSoundPlays, "Treffer-Sound muss genau einmal abgespielt werden");
        assertEquals(1L, hitSparkSpawns, "Hit-Spark muss genau einmal erzeugt werden");
        assertEquals(10L, filter.suppressedDuplicates());
        assertEquals(0L, filter.cancelledCount());
    }

    @Test
    void cancelsMispredictedEventsAndTriggersNewlyEmergentEventsOnResimulation() {
        RecordingListener listener = new RecordingListener();
        RollbackEventFilter filter = new RollbackEventFilter(listener);

        // Tick 9 (vor Rollback-Ziel) und Tick 12 (fehlvorhergesagter Treffer)
        filter.emit(9L, RollbackEventFilter.Kind.AUDIO, "step_sound", 1);
        filter.emit(12L, RollbackEventFilter.Kind.AUDIO, "predicted_hit", 2);
        assertEquals(2, filter.activeCount());

        // Rollback ab Tick 10: predicted_hit entfällt, stattdessen tritt dodge_whoosh bei Tick 11 auf
        filter.beginRollback(10L);
        assertTrue(filter.emit(11L, RollbackEventFilter.Kind.VFX, "dodge_whoosh", 2));
        int cancelled = filter.endRollback(14L);

        assertEquals(1, cancelled);
        assertEquals(1L, filter.cancelledCount());
        assertEquals("predicted_hit", listener.cancelled.get(0).eventId());
        assertEquals(101L, listener.cancelledHandles.get(0));
        assertTrue(filter.isActive(new RollbackEventFilter.EventKey(9L, RollbackEventFilter.Kind.AUDIO,
                "step_sound", 1)));
        assertFalse(filter.isActive(new RollbackEventFilter.EventKey(12L, RollbackEventFilter.Kind.AUDIO,
                "predicted_hit", 2)));

        // Bestätigte Ticks werden bereinigt
        assertEquals(2, filter.confirmThrough(14L));
        assertEquals(0, filter.activeCount());
    }

    @Test
    void enforcesRollbackLifecycleState() {
        RollbackEventFilter filter = new RollbackEventFilter(new RecordingListener());
        assertThrows(IllegalStateException.class, () -> filter.endRollback(5L));
        filter.beginRollback(3L);
        assertThrows(IllegalStateException.class, () -> filter.beginRollback(2L));
    }
}
