package de.swfdtf.web.sub.org.lwjgl.stb;

import java.nio.ByteBuffer;

/** Ersatz: im Browser entstehen keine PNG-Dateien (Vorschaubilder der Spielstände). */
public final class STBImageWrite {

    private STBImageWrite() {
    }

    /** Siehe LWJGL. */
    public static boolean stbi_write_png(CharSequence path, int width, int height, int comp, ByteBuffer data,
                                         int stride) {
        return false;
    }
}
