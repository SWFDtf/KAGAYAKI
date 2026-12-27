package de.swfdtf.web.sub.org.lwjgl.opengl;

import de.swfdtf.web.desk.WebGlBridge;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Int32Array;

import java.nio.FloatBuffer;

/** Ersatz auf WebGL 2. */
public final class GL15 {

    private GL15() {
    }

    /** Siehe LWJGL. */
    public static void glBindBuffer(int target, int buffer) {
        WebGlBridge.bind("bindBuffer", target, buffer);
    }

    /** Siehe LWJGL. */
    public static int glGenBuffers() {
        return WebGlBridge.createBuffer();
    }

    /** Siehe LWJGL. */
    public static void glDeleteBuffers(int name) {
        WebGlBridge.delete("Buffer", name);
    }

    /** Siehe LWJGL. */
    public static void glBufferData(int target, FloatBuffer data, int usage) {
        float[] copy = new float[data.remaining()];
        data.duplicate().get(copy);
        glBufferData(target, copy, usage);
    }

    /** Siehe LWJGL. */
    public static void glBufferData(int target, float[] data, int usage) {
        WebGlBridge.bufferData(target, Float32Array.copyFromJavaArray(data), usage);
    }

    /** Siehe LWJGL. */
    public static void glBufferData(int target, int[] data, int usage) {
        WebGlBridge.bufferData(target, Int32Array.copyFromJavaArray(data), usage);
    }
}
