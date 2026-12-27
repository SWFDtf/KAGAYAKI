package de.swfdtf.web.sub.org.lwjgl.opengl;

import de.swfdtf.web.desk.WebGlBridge;

/** Ersatz auf WebGL 2. */
public final class GL31 {

    private GL31() {
    }

    /** Siehe LWJGL. */
    public static void glDrawArraysInstanced(int mode, int first, int count, int instances) {
        WebGlBridge.call("drawArraysInstanced", new int[] {mode, first, count, instances});
    }
}
