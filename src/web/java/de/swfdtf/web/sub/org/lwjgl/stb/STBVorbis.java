package de.swfdtf.web.sub.org.lwjgl.stb;

import de.swfdtf.web.desk.WebAl;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int8Array;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;

/** Ogg Vorbis über den Tondekoder des Browsers. */
public final class STBVorbis {

    private STBVorbis() {
    }

    /** Siehe LWJGL. */
    public static ShortBuffer stb_vorbis_decode_memory(ByteBuffer data, IntBuffer channels, IntBuffer rate) {
        byte[] encoded = new byte[data.remaining()];
        data.duplicate().get(encoded);
        JSObject audio = WebAl.decode(Int8Array.copyFromJavaArray(encoded));
        if (audio == null) {
            return null;
        }
        channels.put(channels.position(), WebAl.channels(audio));
        rate.put(rate.position(), WebAl.rate(audio));
        return ShortBuffer.wrap(WebAl.samples(audio).copyToJavaArray());
    }

    /** Siehe LWJGL; nur für Fehlermeldungen und die Länge gebraucht. */
    public static long stb_vorbis_open_memory(ByteBuffer data, IntBuffer error, STBVorbisAlloc allocator) {
        return 0;
    }

    /** Siehe LWJGL. */
    public static float stb_vorbis_stream_length_in_seconds(long handle) {
        return 0;
    }

    /** Siehe LWJGL. */
    public static void stb_vorbis_close(long handle) {
    }
}
