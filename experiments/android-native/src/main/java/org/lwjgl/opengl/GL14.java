package org.lwjgl.opengl;

import android.opengl.GLES30;

/** Android-Ersatz fuer die gleichnamige LWJGL-Klasse; nur was die Engine aufruft. */
public final class GL14 {

    /** Siehe LWJGL. */
    public static void glBlendFuncSeparate(int sourceRgb, int targetRgb, int sourceAlpha, int targetAlpha) {
        GLES30.glBlendFuncSeparate(sourceRgb, targetRgb, sourceAlpha, targetAlpha);
    }
}
