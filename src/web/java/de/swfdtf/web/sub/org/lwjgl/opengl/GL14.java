package de.swfdtf.web.sub.org.lwjgl.opengl;

import de.swfdtf.web.desk.WebGlBridge;

/** Ersatz auf WebGL 2. */
public final class GL14 {

    private GL14() {
    }

    /** Siehe LWJGL. */
    public static void glBlendFuncSeparate(int sourceRgb, int targetRgb, int sourceAlpha, int targetAlpha) {
        WebGlBridge.call("blendFuncSeparate", new int[] {sourceRgb, targetRgb, sourceAlpha, targetAlpha});
    }
}
