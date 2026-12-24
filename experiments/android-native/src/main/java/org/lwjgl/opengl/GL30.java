package org.lwjgl.opengl;

import android.opengl.GLES30;

/** Android-Ersatz fuer die gleichnamige LWJGL-Klasse; nur was die Engine aufruft. */
public final class GL30 {

    /** Siehe LWJGL. */
    public static void glBindFramebuffer(int target, int fbo) {
        GLES30.glBindFramebuffer(target, fbo);
    }

    /** Siehe LWJGL. */
    public static void glBindVertexArray(int vao) {
        GLES30.glBindVertexArray(vao);
    }

    /** Siehe LWJGL. */
    public static void glBlitFramebuffer(int a, int b, int c, int d, int e, int f, int g, int h, int mask, int filter) {
        GLES30.glBlitFramebuffer(a, b, c, d, e, f, g, h, mask, filter);
    }

    /** Siehe LWJGL. */
    public static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) {
        GLES30.glFramebufferTexture2D(target, attachment, textarget, texture, level);
    }

    /** Siehe LWJGL. */
    public static void glGenerateMipmap(int target) {
        GLES30.glGenerateMipmap(target);
    }

    /** Siehe LWJGL. */
    public static int glGenFramebuffers() {
        int[] id = new int[1];
        GLES30.glGenFramebuffers(1, id, 0);
        return id[0];
    }

    /** Siehe LWJGL. */
    public static void glDeleteFramebuffers(int name) {
        GLES30.glDeleteFramebuffers(1, new int[] {name}, 0);
    }

    /** Siehe LWJGL. */
    public static int glGenVertexArrays() {
        int[] id = new int[1];
        GLES30.glGenVertexArrays(1, id, 0);
        return id[0];
    }

    /** Siehe LWJGL. */
    public static void glDeleteVertexArrays(int name) {
        GLES30.glDeleteVertexArrays(1, new int[] {name}, 0);
    }

    /** Siehe LWJGL. */
    public static int glCheckFramebufferStatus(int target) {
        return GLES30.glCheckFramebufferStatus(target);
    }
}
