package de.swfdtf.web.sub.org.lwjgl.opengl;

import de.swfdtf.web.desk.WebGlBridge;

/** Ersatz auf WebGL 2. */
public final class GL33 {

    private GL33() {
    }

    /** Siehe LWJGL. */
    public static void glVertexAttribDivisor(int index, int divisor) {
        WebGlBridge.call("vertexAttribDivisor", new int[] {index, divisor});
    }
}
