package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ToroidalTrailBufferTest {

    @Test
    void stampedTrailsAreReadBackInsideTheWindowOnly() {
        ToroidalTrailBuffer buffer = new ToroidalTrailBuffer(32);
        buffer.stamp(10, 10, 0.5f);
        assertEquals(0.5f, buffer.read(10, 10), 0.0f);
        buffer.stamp(100, 100, 0.9f);
        assertEquals(0.0f, buffer.read(100, 100), 0.0f, "außerhalb des Fensters ohne Wirkung");
        assertFalse(buffer.contains(-1, 0));
    }

    @Test
    void movingTheWindowKeepsTrailsInTheOverlap() {
        ToroidalTrailBuffer buffer = new ToroidalTrailBuffer(32);
        buffer.stamp(10, 10, 0.5f);
        buffer.stamp(20, 5, 0.8f);
        buffer.moveTo(4, 3);
        assertEquals(0.5f, buffer.read(10, 10), 0.0f);
        assertEquals(0.8f, buffer.read(20, 5), 0.0f);
        buffer.moveTo(6, 1);
        assertEquals(0.5f, buffer.read(10, 10), 0.0f, "auch nach weiterer Verschiebung erhalten");
    }

    @Test
    void cellsEnteringTheWindowAreEmptyEvenWhenTheirSlotWasUsed() {
        ToroidalTrailBuffer buffer = new ToroidalTrailBuffer(32);
        buffer.stamp(2, 10, 0.9f);
        buffer.moveTo(4, 0);
        assertEquals(0.0f, buffer.read(34, 10), 0.0f, "neu eintretende Zelle teilt Slot mit (2,10), ist aber leer");
        assertEquals(0.0f, buffer.read(2, 10), 0.0f);
    }

    @Test
    void staleTrailsDoNotReturnAfterAFullWrap() {
        ToroidalTrailBuffer buffer = new ToroidalTrailBuffer(32);
        buffer.stamp(5, 5, 0.7f);
        buffer.moveTo(32, 0);
        assertFalse(buffer.contains(5, 5));
        buffer.moveTo(0, 0);
        assertEquals(0.0f, buffer.read(5, 5), 0.0f, "verlassene Spuren kehren nicht zurück");
    }

    @Test
    void deeperImprintWinsAndValuesAreClamped() {
        ToroidalTrailBuffer buffer = new ToroidalTrailBuffer(8);
        buffer.stamp(1, 1, 0.6f);
        buffer.stamp(1, 1, 0.3f);
        assertEquals(0.6f, buffer.read(1, 1), 0.0f);
        buffer.stamp(2, 2, 7.0f);
        assertEquals(1.0f, buffer.read(2, 2), 0.0f);
    }

    @Test
    void nonPositiveSizeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ToroidalTrailBuffer(0));
        assertEquals(1, new ToroidalTrailBuffer(1).size());
    }
}
