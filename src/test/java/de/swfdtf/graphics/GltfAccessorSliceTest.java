package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Der portable Ersatz fuer {@code ByteBuffer#slice(int, int)}. */
class GltfAccessorSliceTest {

    @Test
    void behavesLikeByteBufferSlice() {
        ByteBuffer source = ByteBuffer.allocateDirect(16).order(ByteOrder.LITTLE_ENDIAN);
        source.putInt(8, 0x01020304).position(3).limit(12);

        ByteBuffer slice = GltfAccessor.slice(source, 8, 4);

        assertEquals(source.slice(8, 4).order(ByteOrder.LITTLE_ENDIAN), slice);
        assertEquals(0x01020304, slice.getInt(0));
        assertEquals(3, source.position());
        assertThrows(IndexOutOfBoundsException.class, () -> GltfAccessor.slice(source, 10, 4));
    }
}
