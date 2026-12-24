package org.lwjgl.opengl;

import android.opengl.GLES30;

import java.nio.FloatBuffer;

/** Android-Ersatz fuer die gleichnamige LWJGL-Klasse; nur was die Engine aufruft. */
public final class GL15 {

    /** Siehe LWJGL. */
    public static void glBindBuffer(int target, int buffer) {
        GLES30.glBindBuffer(target, buffer);
    }

    /** Siehe LWJGL. */
    public static int glGenBuffers() {
        int[] id = new int[1];
        GLES30.glGenBuffers(1, id, 0);
        return id[0];
    }

    /** Siehe LWJGL. */
    public static void glDeleteBuffers(int name) {
        GLES30.glDeleteBuffers(1, new int[] {name}, 0);
    }

    /** Siehe LWJGL. */
    public static void glBufferData(int target, FloatBuffer data, int usage) {
        GLES30.glBufferData(target, data.remaining() * 4, data, usage);
    }

    /** Siehe LWJGL. */
    public static void glBufferData(int target, float[] data, int usage) {
        java.nio.FloatBuffer buffer = java.nio.ByteBuffer.allocateDirect(data.length * 4)
                .order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer().put(data);
        buffer.flip();
        GLES30.glBufferData(target, data.length * 4, buffer, usage);
    }

    /** Siehe LWJGL. */
    public static void glBufferData(int target, int[] data, int usage) {
        java.nio.IntBuffer buffer = java.nio.ByteBuffer.allocateDirect(data.length * 4)
                .order(java.nio.ByteOrder.nativeOrder()).asIntBuffer().put(data);
        buffer.flip();
        GLES30.glBufferData(target, data.length * 4, buffer, usage);
    }
}
