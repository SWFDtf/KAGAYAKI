package org.lwjgl.opengl;

import android.opengl.GLES30;

/** Android-Ersatz fuer die gleichnamige LWJGL-Klasse; nur was die Engine aufruft. */
public final class GL13 {

    /** Siehe LWJGL. */
    public static void glActiveTexture(int unit) {
        GLES30.glActiveTexture(unit);
    }
}
