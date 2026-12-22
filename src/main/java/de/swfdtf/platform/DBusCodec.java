package de.swfdtf.platform;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * D-Bus-Wire-Format in reinem Java ({@code #5453}): Nachrichten mit den Typen {@code y b u s o g v a ( ) {}}
 * kodieren und dekodieren. Es genügt für den Aufruf des XDG-Desktop-Portals; Dateideskriptoren und exotische Typen
 * ({@code x}, {@code t}, {@code d}, {@code h}) gehören nicht dazu.
 *
 * <p>Zuordnung: {@code y} = {@link Number}, {@code b} = {@link Boolean}, {@code u} = {@link Number},
 * {@code s/o/g} = {@link String}, {@code v} = {@link Variant}, {@code ay} = {@code byte[]}, {@code a{..}} =
 * {@link Map}, sonstige Arrays und Strukturen = {@link List}.</p>
 */
final class DBusCodec {

    /** Nachrichtentyp Methodenaufruf. */
    static final int METHOD_CALL = 1;
    /** Nachrichtentyp Methodenantwort. */
    static final int METHOD_RETURN = 2;
    /** Nachrichtentyp Fehler. */
    static final int ERROR = 3;
    /** Nachrichtentyp Signal. */
    static final int SIGNAL = 4;

    /** Kopffeld Objektpfad. */
    static final int FIELD_PATH = 1;
    /** Kopffeld Schnittstelle. */
    static final int FIELD_INTERFACE = 2;
    /** Kopffeld Member. */
    static final int FIELD_MEMBER = 3;
    /** Kopffeld Fehlername. */
    static final int FIELD_ERROR_NAME = 4;
    /** Kopffeld Antwort-Seriennummer. */
    static final int FIELD_REPLY_SERIAL = 5;
    /** Kopffeld Ziel. */
    static final int FIELD_DESTINATION = 6;
    /** Kopffeld Absender. */
    static final int FIELD_SENDER = 7;
    /** Kopffeld Signatur. */
    static final int FIELD_SIGNATURE = 8;

    private static final int MAX_MESSAGE = 128 * 1024 * 1024;

    private DBusCodec() {
    }

    /**
     * Wert mit Typsignatur ({@code v}).
     *
     * @param signature Signatur genau eines vollständigen Typs
     * @param value     Wert
     */
    record Variant(String signature, Object value) {
    }

    /**
     * Eine D-Bus-Nachricht.
     *
     * @param type      Nachrichtentyp
     * @param serial    Seriennummer
     * @param fields    Kopffelder (Schlüssel {@code FIELD_*}; Werte {@link String} bzw. {@link Integer})
     * @param signature Signatur des Rumpfs
     * @param body      Rumpfwerte
     */
    record Message(int type, int serial, Map<Integer, Object> fields, String signature, List<Object> body) {

        /**
         * Liefert ein Kopffeld als Text.
         *
         * @param field Feldnummer
         * @return Text oder {@code null}
         */
        String text(int field) {
            Object v = fields.get(field);
            return v instanceof String s ? s : null;
        }
    }

    /**
     * Kodiert eine Nachricht.
     *
     * @param m Nachricht
     * @return Bytes in Little-Endian
     */
    static byte[] encode(Message m) {
        Writer body = new Writer();
        List<String> types = splitSignature(m.signature());
        for (int i = 0; i < types.size(); i++) {
            body.value(types.get(i), m.body().get(i));
        }
        Writer fields = new Writer();
        for (Map.Entry<Integer, Object> f : m.fields().entrySet()) {
            fields.align(8);
            fields.u8(f.getKey());
            Object v = f.getValue();
            String sig = switch (f.getKey()) {
                case FIELD_PATH -> "o";
                case FIELD_REPLY_SERIAL -> "u";
                case FIELD_SIGNATURE -> "g";
                default -> "s";
            };
            fields.signature(sig);
            fields.value(sig, v);
        }
        Writer out = new Writer();
        out.u8('l');
        out.u8(m.type());
        out.u8(0);
        out.u8(1);
        out.u32(body.size());
        out.u32(m.serial());
        out.u32(fields.size());
        out.bytes(fields.toByteArray());
        out.align(8);
        out.bytes(body.toByteArray());
        return out.toByteArray();
    }

    /**
     * Liest die nächste Nachricht.
     *
     * @param in Eingabestrom
     * @return Nachricht
     * @throws IOException bei Lesefehlern oder ungültigem Format
     */
    static Message decode(InputStream in) throws IOException {
        byte[] head = in.readNBytes(16);
        if (head.length < 16) {
            throw new EOFException("D-Bus-Verbindung beendet");
        }
        ByteOrder order = head[0] == 'l' ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN;
        if (head[0] != 'l' && head[0] != 'B') {
            throw new IOException("Ungültiges Endian-Byte " + head[0]);
        }
        ByteBuffer hb = ByteBuffer.wrap(head).order(order);
        int type = head[1] & 0xFF;
        int bodyLen = hb.getInt(4);
        int serial = hb.getInt(8);
        int fieldsLen = hb.getInt(12);
        if (bodyLen < 0 || fieldsLen < 0 || (long) bodyLen + fieldsLen > MAX_MESSAGE) {
            throw new IOException("D-Bus-Nachricht zu groß");
        }
        int headerEnd = (16 + fieldsLen + 7) & ~7;
        byte[] rest = in.readNBytes(headerEnd - 16 + bodyLen);
        if (rest.length < headerEnd - 16 + bodyLen) {
            throw new EOFException("D-Bus-Nachricht abgeschnitten");
        }
        byte[] all = new byte[16 + rest.length];
        System.arraycopy(head, 0, all, 0, 16);
        System.arraycopy(rest, 0, all, 16, rest.length);
        Reader r = new Reader(all, order);
        r.pos = 16;
        Map<Integer, Object> fields = new LinkedHashMap<>();
        int fieldsEnd = 16 + fieldsLen;
        while (r.pos < fieldsEnd) {
            r.align(8);
            int code = r.u8();
            String sig = r.signature();
            fields.put(code, r.value(sig));
        }
        r.pos = headerEnd;
        String signature = fields.get(FIELD_SIGNATURE) instanceof String s ? s : "";
        List<Object> body = new ArrayList<>();
        for (String t : splitSignature(signature)) {
            body.add(r.value(t));
        }
        return new Message(type, serial, fields, signature, body);
    }

    /**
     * Zerlegt eine Signatur in vollständige Typen.
     *
     * @param signature Signatur
     * @return Liste der Einzeltypen
     */
    static List<String> splitSignature(String signature) {
        List<String> out = new ArrayList<>();
        int i = 0;
        while (i < signature.length()) {
            int end = typeEnd(signature, i);
            out.add(signature.substring(i, end));
            i = end;
        }
        return out;
    }

    private static int typeEnd(String sig, int start) {
        char c = sig.charAt(start);
        if (c == 'a') {
            return typeEnd(sig, start + 1);
        }
        if (c == '(' || c == '{') {
            char close = c == '(' ? ')' : '}';
            int i = start + 1;
            while (sig.charAt(i) != close) {
                i = typeEnd(sig, i);
            }
            return i + 1;
        }
        return start + 1;
    }

    private static int alignment(char c) {
        return switch (c) {
            case 'y', 'g', 'v' -> 1;
            case 'b', 'u', 'i', 's', 'o', 'a' -> 4;
            case '(', '{', 'x', 't', 'd' -> 8;
            default -> throw new IllegalArgumentException("Nicht unterstützter D-Bus-Typ: " + c);
        };
    }

    /** Schreiber mit Ausrichtung. */
    private static final class Writer {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();

        int size() {
            return out.size();
        }

        byte[] toByteArray() {
            return out.toByteArray();
        }

        void bytes(byte[] b) {
            out.write(b, 0, b.length);
        }

        void align(int n) {
            while (out.size() % n != 0) {
                out.write(0);
            }
        }

        void u8(int v) {
            out.write(v);
        }

        void u32(int v) {
            align(4);
            out.write(v);
            out.write(v >>> 8);
            out.write(v >>> 16);
            out.write(v >>> 24);
        }

        void signature(String s) {
            byte[] b = s.getBytes(StandardCharsets.US_ASCII);
            out.write(b.length);
            bytes(b);
            out.write(0);
        }

        void string(String s) {
            byte[] b = s.getBytes(StandardCharsets.UTF_8);
            u32(b.length);
            bytes(b);
            out.write(0);
        }

        @SuppressWarnings("unchecked")
        void value(String type, Object v) {
            char c = type.charAt(0);
            switch (c) {
                case 'y' -> u8(((Number) v).intValue());
                case 'b' -> u32(Boolean.TRUE.equals(v) ? 1 : 0);
                case 'u' -> u32(((Number) v).intValue());
                case 's', 'o' -> string((String) v);
                case 'g' -> signature((String) v);
                case 'v' -> {
                    Variant var = (Variant) v;
                    signature(var.signature());
                    value(var.signature(), var.value());
                }
                case '(' -> {
                    align(8);
                    List<Object> items = (List<Object>) v;
                    List<String> inner = splitSignature(type.substring(1, type.length() - 1));
                    for (int i = 0; i < inner.size(); i++) {
                        value(inner.get(i), items.get(i));
                    }
                }
                case 'a' -> array(type.substring(1), v);
                default -> throw new IllegalArgumentException("Nicht unterstützter D-Bus-Typ: " + c);
            }
        }

        @SuppressWarnings("unchecked")
        private void array(String element, Object v) {
            u32(0);
            int lengthPos = out.size();
            align(alignment(element.charAt(0)));
            int start = out.size();
            if (v instanceof byte[] raw) {
                bytes(raw);
            } else if (element.charAt(0) == '{') {
                List<String> kv = splitSignature(element.substring(1, element.length() - 1));
                for (Map.Entry<Object, Object> e : ((Map<Object, Object>) v).entrySet()) {
                    align(8);
                    value(kv.get(0), e.getKey());
                    value(kv.get(1), e.getValue());
                }
            } else {
                for (Object item : (List<Object>) v) {
                    value(element, item);
                }
            }
            patchLength(lengthPos - 4, out.size() - start);
        }

        private void patchLength(int pos, int length) {
            byte[] all = out.toByteArray();
            all[pos] = (byte) length;
            all[pos + 1] = (byte) (length >>> 8);
            all[pos + 2] = (byte) (length >>> 16);
            all[pos + 3] = (byte) (length >>> 24);
            out.reset();
            out.write(all, 0, all.length);
        }
    }

    /** Leser mit Ausrichtung. */
    private static final class Reader {
        private final ByteBuffer buf;
        int pos;

        Reader(byte[] data, ByteOrder order) {
            this.buf = ByteBuffer.wrap(data).order(order);
        }

        void align(int n) {
            pos = (pos + n - 1) & ~(n - 1);
        }

        int u8() {
            return buf.get(pos++) & 0xFF;
        }

        int u32() {
            align(4);
            int v = buf.getInt(pos);
            pos += 4;
            return v;
        }

        String signature() {
            int len = u8();
            String s = new String(buf.array(), pos, len, StandardCharsets.US_ASCII);
            pos += len + 1;
            return s;
        }

        String string() {
            int len = u32();
            if (len < 0 || pos + len + 1 > buf.limit()) {
                throw new IllegalArgumentException("Ungültige Zeichenkettenlänge");
            }
            String s = new String(buf.array(), pos, len, StandardCharsets.UTF_8);
            pos += len + 1;
            return s;
        }

        Object value(String type) {
            char c = type.charAt(0);
            switch (c) {
                case 'y':
                    return u8();
                case 'b':
                    return u32() != 0;
                case 'u':
                    return u32();
                case 's':
                case 'o':
                    return string();
                case 'g':
                    return signature();
                case 'v': {
                    String sig = signature();
                    return new Variant(sig, value(sig));
                }
                case '(': {
                    align(8);
                    List<Object> items = new ArrayList<>();
                    for (String t : splitSignature(type.substring(1, type.length() - 1))) {
                        items.add(value(t));
                    }
                    return items;
                }
                case 'a':
                    return array(type.substring(1));
                default:
                    throw new IllegalArgumentException("Nicht unterstützter D-Bus-Typ: " + c);
            }
        }

        private Object array(String element) {
            int length = u32();
            align(alignment(element.charAt(0)));
            int end = pos + length;
            if (length < 0 || end > buf.limit()) {
                throw new IllegalArgumentException("Ungültige Array-Länge");
            }
            if ("y".equals(element)) {
                byte[] raw = new byte[length];
                System.arraycopy(buf.array(), pos, raw, 0, length);
                pos = end;
                return raw;
            }
            if (element.charAt(0) == '{') {
                List<String> kv = splitSignature(element.substring(1, element.length() - 1));
                Map<Object, Object> map = new LinkedHashMap<>();
                while (pos < end) {
                    align(8);
                    Object key = value(kv.get(0));
                    map.put(key, value(kv.get(1)));
                }
                return map;
            }
            List<Object> items = new ArrayList<>();
            while (pos < end) {
                items.add(value(element));
            }
            return items;
        }
    }
}
