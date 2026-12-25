package de.swfdtf.parser;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Kleine Helfer, die der aus {@code .vjava} erzeugte Java-Code aufruft ({@code tools.VJavaToJava}). */
public final class AotSupport {

    private AotSupport() {
    }

    /**
     * Baut eine Liste.
     *
     * @param items Elemente
     * @return veränderbare Liste der Elemente
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static List list(Object... items) {
        return new ArrayList<>(Arrays.asList(items));
    }

    /**
     * Fügt Teillisten zusammen.
     *
     * @param parts Teillisten (große Listen werden auf mehrere Methoden verteilt)
     * @return die Teile hintereinander
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static List concat(List<?>... parts) {
        List<Object> all = new ArrayList<>();
        for (List<?> part : parts) {
            all.addAll(part);
        }
        return all;
    }

    /**
     * Baut eine Map.
     *
     * @param keysAndValues abwechselnd Schlüssel und Wert
     * @return Map in Einfügereihenfolge
     */
    @SuppressWarnings("rawtypes")
    public static Map map(List<?> keysAndValues) {
        Map<Object, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.size(); i += 2) {
            map.put(keysAndValues.get(i), keysAndValues.get(i + 1));
        }
        return map;
    }

    /**
     * Fügt Textteile zusammen.
     *
     * @param parts Teile eines Textes, der nicht in eine Klassendatei-Konstante passt
     * @return zusammengesetzter Text
     */
    public static String join(String... parts) {
        return String.join("", parts);
    }

    /**
     * Entschlüsselt einen Text.
     *
     * @param encrypted Base64 aus {@link #encrypt(String, long)}
     * @param seed      Schlüssel
     * @return Klartext
     */
    public static String text(String encrypted, long seed) {
        return new String(xor(Base64.getDecoder().decode(encrypted), seed), StandardCharsets.UTF_8);
    }

    /**
     * Verschleierung, keine Sicherheit: der Schlüssel steht im Spiel.
     *
     * @param plain Klartext ohne einzelne Surrogate
     * @param seed  Schlüssel
     * @return Base64
     */
    public static String encrypt(String plain, long seed) {
        return Base64.getEncoder().encodeToString(xor(plain.getBytes(StandardCharsets.UTF_8), seed));
    }

    /**
     * Verknüpft Daten mit dem Schlüsselstrom.
     *
     * @param data Daten
     * @param seed Schlüssel
     * @return mit einem xorshift-Strom verknüpfte Kopie (zweimal angewandt ergibt sich das Original)
     */
    public static byte[] xor(byte[] data, long seed) {
        byte[] out = new byte[data.length];
        long state = seed * 0x9E3779B97F4A7C15L | 1L;
        for (int i = 0; i < data.length; i++) {
            state ^= state << 13;
            state ^= state >>> 7;
            state ^= state << 17;
            out[i] = (byte) (data[i] ^ (state >>> 24));
        }
        return out;
    }
}
