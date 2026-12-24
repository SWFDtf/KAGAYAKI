package org.lwjgl.opengl;

import android.opengl.GLES30;

import java.nio.ByteBuffer;

/** Android-Ersatz fuer die gleichnamige LWJGL-Klasse; nur was die Engine aufruft. */
public final class GL11 {

    /** Siehe LWJGL. */
    public static void glBindTexture(int target, int texture) {
        GLES30.glBindTexture(target, texture);
    }

    /** Siehe LWJGL. */
    public static void glBlendFunc(int s, int d) {
        GLES30.glBlendFunc(s, d);
    }

    /** Siehe LWJGL. */
    public static void glClear(int mask) {
        GLES30.glClear(mask);
    }

    /** Siehe LWJGL. */
    public static void glClearColor(float r, float g, float b, float a) {
        GLES30.glClearColor(r, g, b, a);
    }

    /** Siehe LWJGL. */
    public static void glDisable(int cap) {
        GLES30.glDisable(cap);
    }

    /** Siehe LWJGL. */
    public static void glEnable(int cap) {
        GLES30.glEnable(cap);
    }

    /** Siehe LWJGL. */
    public static void glDrawArrays(int mode, int first, int count) {
        GLES30.glDrawArrays(mode, first, count);
    }

    /** Siehe LWJGL. */
    public static void glPixelStorei(int name, int value) {
        GLES30.glPixelStorei(name, value);
    }

    /** Siehe LWJGL. */
    public static void glScissor(int x, int y, int w, int h) {
        GLES30.glScissor(x, y, w, h);
    }

    /** Siehe LWJGL. */
    public static void glViewport(int x, int y, int w, int h) {
        GLES30.glViewport(x, y, w, h);
    }

    /** Siehe LWJGL. */
    public static void glTexParameteri(int target, int name, int value) {
        GLES30.glTexParameteri(target, name, value);
    }

    /** Siehe LWJGL. */
    public static int glGenTextures() {
        int[] id = new int[1];
        GLES30.glGenTextures(1, id, 0);
        return id[0];
    }

    /** Siehe LWJGL. */
    public static void glDeleteTextures(int name) {
        GLES30.glDeleteTextures(1, new int[] {name}, 0);
    }

    /** Siehe LWJGL. */
    public static int glGetInteger(int name) {
        int[] value = new int[4];
        GLES30.glGetIntegerv(name, value, 0);
        return value[0];
    }

    /** Siehe LWJGL. */
    public static void glTexImage2D(int target, int level, int internal, int w, int h, int border, int format, int type, ByteBuffer pixels) {
        GLES30.glTexImage2D(target, level, internal, w, h, border, format, type, pixels);
    }

    /** Siehe LWJGL. */
    public static void glTexSubImage2D(int target, int level, int x, int y, int w, int h, int format, int type, ByteBuffer pixels) {
        GLES30.glTexSubImage2D(target, level, x, y, w, h, format, type, pixels);
    }

    /** Siehe LWJGL. */
    public static void glReadPixels(int x, int y, int w, int h, int format, int type, ByteBuffer pixels) {
        GLES30.glReadPixels(x, y, w, h, format, type, pixels);
    }

    /** Siehe LWJGL. */
    public static void glDrawElements(int mode, int count, int type, long offset) {
        GLES30.glDrawElements(mode, count, type, (int) offset);
    }

    /** Siehe LWJGL. */
    public static void glGetIntegerv(int name, int[] values) {
        GLES30.glGetIntegerv(name, values, 0);
    }

    /** Siehe LWJGL. */
    public static void glGetFloatv(int name, float[] values) {
        GLES30.glGetFloatv(name, values, 0);
    }

    /** Siehe LWJGL. */
    public static boolean glIsEnabled(int cap) {
        return GLES30.glIsEnabled(cap);
    }

    /** Siehe LWJGL. */
    public static void glDepthMask(boolean write) {
        GLES30.glDepthMask(write);
    }

    /** Siehe LWJGL. */
    public static void glReadBuffer(int mode) {
        GLES30.glReadBuffer(mode);
    }
}
