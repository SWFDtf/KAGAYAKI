package de.swfdtf.web.sub.org.lwjgl.opengl;

import de.swfdtf.web.desk.WebGlBridge;

/** Ersatz auf WebGL 2. */
public final class GL13 {

    private GL13() {
    }

    /** Siehe LWJGL. */
    public static void glActiveTexture(int unit) {
        WebGlBridge.call("activeTexture", new int[] {unit});
    }
}
