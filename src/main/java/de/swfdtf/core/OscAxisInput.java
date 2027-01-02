package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Virtuelle Achsen aus OSC-Paketen mit einem Float ({@code #2523}). Das Empfangen übernimmt der Aufrufer.
 */
public final class OscAxisInput {

    private final Map<String, String> axesByAddress = new HashMap<>();
    private final Map<String, Float> values = new HashMap<>();

    /** Erzeugt die Eingabe ohne Achsen. */
    public OscAxisInput() {
    }

    /**
     * Legt eine Achse an.
     *
     * @param address OSC-Adresse, etwa {@code /spotlight}
     * @param axis    Achsenname
     */
    public void bind(String address, String axis) {
        axesByAddress.put(Objects.requireNonNull(address, "address"), Objects.requireNonNull(axis, "axis"));
    }

    /**
     * Wertet ein Paket aus; ungültige oder unbekannte Pakete werden verworfen.
     *
     * @param packet Datagramm
     * @return ob eine Achse gesetzt wurde
     */
    public boolean accept(byte[] packet) {
        int addressEnd = end(packet, 0);
        if (addressEnd < 0) {
            return false;
        }
        int tagStart = padded(addressEnd);
        int tagEnd = end(packet, tagStart);
        if (tagEnd < 0 || !",f".equals(text(packet, tagStart, tagEnd)) || padded(tagEnd) + 4 > packet.length) {
            return false;
        }
        String axis = axesByAddress.get(text(packet, 0, addressEnd));
        float value = ByteBuffer.wrap(packet, padded(tagEnd), 4).getFloat();
        if (axis == null || !Float.isFinite(value)) {
            return false;
        }
        values.put(axis, value);
        return true;
    }

    /**
     * Liefert den letzten Wert.
     *
     * @param axis Achsenname
     * @return Wert oder {@code 0}
     */
    public float value(String axis) {
        return values.getOrDefault(axis, 0.0f);
    }

    private static int end(byte[] data, int from) {
        for (int i = from; i < data.length; i++) {
            if (data[i] == 0) {
                return i;
            }
        }
        return -1;
    }

    private static int padded(int end) {
        return (end / 4 + 1) * 4;
    }

    private static String text(byte[] data, int from, int to) {
        return new String(data, from, to - from, StandardCharsets.US_ASCII);
    }
}
