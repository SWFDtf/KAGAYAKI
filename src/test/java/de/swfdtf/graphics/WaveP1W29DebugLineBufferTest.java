package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Welle P1-29, Ziel {@code #3650} (CPU-Seite): Geometrie, Farbcodierung und Kapazitätsverhalten des
 * {@link DebugLineBuffer}. Die GPU-Zeit (&lt; 0,8 ms für 5.000 Collider samt Manifolds) belegt
 * {@code PhysicsDebugRendererGpuTest}.
 */
class WaveP1W29DebugLineBufferTest {

    private static float[] line(DebugLineBuffer buffer, int index) {
        ByteBuffer data = buffer.data().order(ByteOrder.nativeOrder());
        int o = index * DebugLineBuffer.LINE_BYTES;
        return new float[] {data.getFloat(o), data.getFloat(o + 4), data.getFloat(o + 12), data.getFloat(o + 16)};
    }

    private static int color(DebugLineBuffer buffer, int index) {
        return buffer.data().order(ByteOrder.nativeOrder()).getInt(index * DebugLineBuffer.LINE_BYTES + 8);
    }

    @Test
    void circleIsClosedPolygonAroundTheCenterWithRotationSpoke() {
        try (DebugLineBuffer buffer = new DebugLineBuffer(64)) {
            int red = DebugLineBuffer.rgba(255, 0, 0, 255);
            buffer.circle(10f, 20f, 5f, (float) (Math.PI / 2), red, 16);
            assertEquals(17, buffer.lineCount());
            for (int i = 0; i < 16; i++) {
                float[] l = line(buffer, i);
                assertEquals(5.0, Math.hypot(l[0] - 10f, l[1] - 20f), 1e-4);
                assertEquals(5.0, Math.hypot(l[2] - 10f, l[3] - 20f), 1e-4);
            }
            float[] spoke = line(buffer, 16);
            assertEquals(10f, spoke[2], 1e-4f);
            assertEquals(25f, spoke[3], 1e-4f);
            assertEquals(red, color(buffer, 3));
        }
    }

    @Test
    void rotatedBoxHasTheRotatedCorners() {
        try (DebugLineBuffer buffer = new DebugLineBuffer(16)) {
            buffer.box(0f, 0f, 2f, 1f, (float) (Math.PI / 2), 0xFFFFFFFF);
            assertEquals(4, buffer.lineCount());
            for (int i = 0; i < 4; i++) {
                float[] l = line(buffer, i);
                assertEquals(1.0, Math.abs(l[0]), 1e-4);
                assertEquals(2.0, Math.abs(l[1]), 1e-4);
            }
        }
    }

    @Test
    void aabbPolygonAndContactProduceTheExpectedLines() {
        try (DebugLineBuffer buffer = new DebugLineBuffer(32)) {
            buffer.aabb(0, 0, 4, 2, 1);
            assertEquals(4, buffer.lineCount());
            buffer.polygon(new float[] {0, 0, 1, 0, 0, 1}, 3, 2);
            assertEquals(7, buffer.lineCount());
            buffer.contact(3f, 4f, 0f, 1f, 2f, 3, 4);
            assertEquals(10, buffer.lineCount());
            float[] normal = line(buffer, 9);
            assertEquals(3f, normal[0], 1e-5f);
            assertEquals(6f, normal[3], 1e-5f);
            assertEquals(4, color(buffer, 9));
        }
    }

    @Test
    void overflowIsDroppedAndCountedWithoutGrowingTheBuffer() {
        try (DebugLineBuffer buffer = new DebugLineBuffer(10)) {
            for (int frame = 0; frame < 3; frame++) {
                buffer.clear();
                for (int i = 0; i < 25; i++) {
                    buffer.line(i, 0, i, 1, 1);
                }
                assertEquals(10, buffer.lineCount());
                assertEquals(15, buffer.droppedLines());
                assertEquals(10 * DebugLineBuffer.LINE_BYTES, buffer.data().remaining());
                assertEquals(10, buffer.capacity());
            }
            buffer.clear();
            assertEquals(0, buffer.lineCount());
            assertEquals(0, buffer.droppedLines());
            assertEquals(0, buffer.data().remaining());
        }
    }

    @Test
    void sleepStatesAndTreeDepthsHaveDistinctColors() {
        int active = DebugLineBuffer.stateColor(DebugLineBuffer.BodyState.ACTIVE);
        int sleepy = DebugLineBuffer.stateColor(DebugLineBuffer.BodyState.SLEEPY);
        int asleep = DebugLineBuffer.stateColor(DebugLineBuffer.BodyState.ASLEEP);
        int fixed = DebugLineBuffer.stateColor(DebugLineBuffer.BodyState.STATIC);
        assertEquals(4, java.util.Set.of(active, sleepy, asleep, fixed).size());
        assertEquals(255, active >>> 24);
        assertNotEquals(DebugLineBuffer.depthColor(0), DebugLineBuffer.depthColor(1));
        assertTrue(DebugLineBuffer.depthColor(3) >>> 24 < 255, "Baumknoten sind halbtransparent");
        assertEquals(0xFF0000FF, DebugLineBuffer.rgba(255, 0, 0, 255));
    }
}
