package de.swfdtf.web.sub.org.lwjgl.opengl;

import de.swfdtf.web.desk.WebGlBridge;

/** Ersatz auf WebGL 2. */
public final class GL30 {

    private GL30() {
    }

    /** Siehe LWJGL. */
    public static void glBindFramebuffer(int target, int fbo) {
        WebGlBridge.bind("bindFramebuffer", target, fbo);
    }

    /** Siehe LWJGL. */
    public static void glBindVertexArray(int vao) {
        WebGlBridge.object("bindVertexArray", vao);
    }

    /** Siehe LWJGL. */
    public static void glBlitFramebuffer(int a, int b, int c, int d, int e, int f, int g, int h, int mask, int filter) {
        WebGlBridge.call("blitFramebuffer", new int[] {a, b, c, d, e, f, g, h, mask, filter});
    }

    /** Siehe LWJGL. */
    public static void glGenerateMipmap(int target) {
        WebGlBridge.call("generateMipmap", new int[] {target});
    }

    /** Siehe LWJGL. */
    public static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) {
        WebGlBridge.framebufferTexture(target, attachment, textarget, texture, level);
    }

    /** Siehe LWJGL. */
    public static int glGenFramebuffers() {
        return WebGlBridge.createFramebuffer();
    }

    /** Siehe LWJGL. */
    public static void glDeleteFramebuffers(int name) {
        WebGlBridge.delete("Framebuffer", name);
    }

    /** Siehe LWJGL. */
    public static int glGenVertexArrays() {
        return WebGlBridge.createVertexArray();
    }

    /** Siehe LWJGL. */
    public static void glDeleteVertexArrays(int name) {
        WebGlBridge.delete("VertexArray", name);
    }

    /** Siehe LWJGL. */
    public static int glCheckFramebufferStatus(int target) {
        return WebGlBridge.framebufferStatus(target);
    }
}
