package de.swfdtf.web.sub.org.lwjgl.system;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Ersatz: Puffer verwaltet der Garbage Collector. */
public final class MemoryUtil {

    private MemoryUtil() {
    }

    /** Siehe LWJGL. */
    public static ByteBuffer memAlloc(int size) {
        return ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder());
    }

    /** Ohne Wirkung. */
    public static void memFree(ByteBuffer buffer) {
    }

    /** Siehe LWJGL. */
    public static FloatBuffer memAllocFloat(int size) {
        return FloatBuffer.allocate(size);
    }

    /** Ohne Wirkung. */
    public static void memFree(FloatBuffer buffer) {
    }

    /** Siehe LWJGL. */
    public static long memAddress0(ByteBuffer buffer) {
        return 0;
    }

    /** Siehe LWJGL. */
    public static long memAddress0(java.nio.ShortBuffer buffer) {
        return 0;
    }

    /** Siehe LWJGL. */
    public static void nmemFree(long address) {
    }
}
