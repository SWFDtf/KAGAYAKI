package org.lwjgl.stb;

import android.graphics.Paint;

/** Android-Ersatz: eine Schrift als {@link Paint}. */
public final class STBTTFontinfo {

    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);

    private STBTTFontinfo() {
    }

    /** Siehe LWJGL. */
    public static STBTTFontinfo calloc() {
        return new STBTTFontinfo();
    }

    /** Siehe LWJGL. */
    public void free() {
    }
}
