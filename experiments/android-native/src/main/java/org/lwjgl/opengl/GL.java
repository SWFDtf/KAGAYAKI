package org.lwjgl.opengl;

/** Android-Ersatz fuer die gleichnamige LWJGL-Klasse; nur was die Engine aufruft. */
public final class GL {

    private static final GLCapabilities CAPABILITIES = new GLCapabilities();

    /** Siehe LWJGL. */
    public static GLCapabilities getCapabilities() {
        return CAPABILITIES;
    }
}
