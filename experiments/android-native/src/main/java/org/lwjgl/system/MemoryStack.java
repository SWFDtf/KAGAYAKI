package org.lwjgl.system;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/** Android-Ersatz: die Puffer gehoeren dem Java-Heap-Verwalter, nicht einem Stapel. */
public final class MemoryStack implements AutoCloseable {

    /** Siehe LWJGL. */
    public static MemoryStack stackPush() {
        return new MemoryStack();
    }

    /** Siehe LWJGL. */
    public IntBuffer mallocInt(int count) {
        return ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
    }

    /** Siehe LWJGL. */
    public FloatBuffer mallocFloat(int count) {
        return ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    }

    /** Siehe LWJGL. */
    public DoubleBuffer mallocDouble(int count) {
        return ByteBuffer.allocateDirect(count * 8).order(ByteOrder.nativeOrder()).asDoubleBuffer();
    }

    @Override
    public void close() {
    }
}
