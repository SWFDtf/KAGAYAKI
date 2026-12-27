package de.swfdtf.web.sub.org.lwjgl.openal;

import de.swfdtf.web.desk.WebAl;
import org.teavm.jso.typedarrays.Int16Array;

/** Quellen und Puffer über Web Audio. Der Hörer bleibt im Ursprung. */
public final class AL10 {

    private AL10() {
    }

    /** Siehe LWJGL. */
    public static int alGetError() {
        return 0;
    }

    /** Siehe LWJGL. */
    public static int alGenBuffers() {
        return WebAl.genBuffer();
    }

    /** Siehe LWJGL. */
    public static int alGenSources() {
        return WebAl.genSource();
    }

    /** Siehe LWJGL. */
    public static void alDeleteBuffers(int buffer) {
        WebAl.deleteBuffer(buffer);
    }

    /** Siehe LWJGL. */
    public static void alDeleteSources(int source) {
        WebAl.deleteSource(source);
    }

    /** Siehe LWJGL. */
    public static void alBufferData(int buffer, int format, short[] data, int rate) {
        WebAl.bufferData(buffer, format == 0x1103 ? 2 : 1, Int16Array.copyFromJavaArray(data), rate);
    }

    /** Siehe LWJGL. */
    public static void alSourcei(int source, int parameter, int value) {
        WebAl.set(source, parameter, value);
    }

    /** Siehe LWJGL. */
    public static void alSourcef(int source, int parameter, float value) {
        WebAl.set(source, parameter, value);
    }

    /** Siehe LWJGL. */
    public static void alSource3f(int source, int parameter, float x, float y, float z) {
        if (parameter == 0x1004) {
            WebAl.set(source, parameter, x);
        }
    }

    /** Siehe LWJGL. */
    public static void alSourcePlay(int source) {
        WebAl.play(source);
    }

    /** Siehe LWJGL. */
    public static void alSourceStop(int source) {
        WebAl.stop(source);
    }

    /** Siehe LWJGL. */
    public static void alListenerf(int parameter, float value) {
        if (parameter == 0x100A) {
            WebAl.masterGain(value);
        }
    }

    /** Siehe LWJGL. */
    public static void alListener3f(int parameter, float x, float y, float z) {
    }

    /** Siehe LWJGL. */
    public static void alListenerfv(int parameter, float[] values) {
    }
}
