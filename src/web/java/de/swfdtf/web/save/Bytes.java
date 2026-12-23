package de.swfdtf.web.save;

import org.teavm.jso.typedarrays.Uint8Array;

/** Kopien zwischen {@code byte[]} und {@code Uint8Array}. */
final class Bytes {

    private Bytes() {
    }

    static Uint8Array toJs(byte[] data) {
        Uint8Array array = new Uint8Array(data.length);
        for (int i = 0; i < data.length; i++) {
            array.set(i, (short) (data[i] & 0xFF));
        }
        return array;
    }

    static byte[] toJava(Uint8Array array) {
        byte[] out = new byte[array.getLength()];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) array.get(i);
        }
        return out;
    }
}
