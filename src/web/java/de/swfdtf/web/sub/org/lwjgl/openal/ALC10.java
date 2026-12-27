package de.swfdtf.web.sub.org.lwjgl.openal;

import de.swfdtf.web.desk.WebAl;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/** Gerät und Kontext: ein {@code AudioContext} der Seite. */
public final class ALC10 {

    private ALC10() {
    }

    /** Siehe LWJGL. */
    public static long alcOpenDevice(ByteBuffer name) {
        return WebAl.open() ? 1 : 0;
    }

    /** Siehe LWJGL. */
    public static boolean alcCloseDevice(long device) {
        return true;
    }

    /** Siehe LWJGL. */
    public static long alcCreateContext(long device, IntBuffer attributes) {
        return 1;
    }

    /** Siehe LWJGL. */
    public static boolean alcMakeContextCurrent(long context) {
        return true;
    }

    /** Siehe LWJGL. */
    public static void alcDestroyContext(long context) {
    }
}
