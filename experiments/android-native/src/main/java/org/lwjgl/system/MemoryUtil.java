package org.lwjgl.system;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Android-Ersatz fuer die gleichnamige LWJGL-Klasse; nur was die Engine aufruft. */
public final class MemoryUtil {

    /** Siehe LWJGL. */
    public static ByteBuffer memAlloc(int size) {
        return ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder());
    }

    /** Raeumt der Garbage Collector. */
    public static void memFree(ByteBuffer buffer) {
    }
}
