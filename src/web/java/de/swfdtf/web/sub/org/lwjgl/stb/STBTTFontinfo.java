package de.swfdtf.web.sub.org.lwjgl.stb;

/** Ersatz: merkt sich nur die angemeldete Schriftfamilie. */
public final class STBTTFontinfo {

    String family = "sans-serif";

    private STBTTFontinfo() {
    }

    /** Siehe LWJGL. */
    public static STBTTFontinfo calloc() {
        return new STBTTFontinfo();
    }

    /** Ohne Wirkung. */
    public void free() {
    }
}
