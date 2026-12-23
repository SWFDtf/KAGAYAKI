package de.swfdtf.web.online;

import org.teavm.jso.typedarrays.Uint8Array;

/** Kopiert Datagramme zwischen Java und JavaScript. */
final class Bytes {

    private Bytes() {
    }

    static Uint8Array toJs(byte[] data, int length) {
        Uint8Array out = new Uint8Array(length);
        for (int i = 0; i < length; i++) {
            out.set(i, data[i]);
        }
        return out;
    }

    /** Länge oder {@code -1}, wenn nichts vorliegt oder das Datagramm nicht passt. */
    static int copy(Uint8Array source, byte[] dst) {
        if (source == null || source.getLength() > dst.length) {
            return -1;
        }
        for (int i = 0; i < source.getLength(); i++) {
            dst[i] = (byte) source.get(i);
        }
        return source.getLength();
    }
}
