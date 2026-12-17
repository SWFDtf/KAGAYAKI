package de.swfdtf.tools;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Minimaler DER-Schreiber und -Leser für Authenticode und RFC 3161 ({@code #2832}). */
final class Asn1Der {

    static final int INTEGER = 0x02;
    static final int BIT_STRING = 0x03;
    static final int OCTET_STRING = 0x04;
    static final int NULL = 0x05;
    static final int OID = 0x06;
    static final int BOOLEAN = 0x01;
    static final int GENERALIZED_TIME = 0x18;
    static final int SEQUENCE = 0x30;
    static final int SET = 0x31;

    private Asn1Der() {
    }

    /** Ein gelesenes Element; {@code encoded} enthält Kopf und Inhalt. */
    record Node(int tag, byte[] encoded, int headerLength) {

        byte[] content() {
            return Arrays.copyOfRange(encoded, headerLength, encoded.length);
        }

        List<Node> children() throws IOException {
            List<Node> children = new ArrayList<>();
            int pos = headerLength;
            while (pos < encoded.length) {
                Node child = read(encoded, pos);
                children.add(child);
                pos += child.encoded.length;
            }
            return children;
        }

        Node child(int index) throws IOException {
            List<Node> children = children();
            if (index >= children.size()) {
                throw new IOException("ASN.1-Element fehlt");
            }
            return children.get(index);
        }
    }

    static Node parse(byte[] data) throws IOException {
        return read(data, 0);
    }

    private static Node read(byte[] data, int offset) throws IOException {
        if (offset + 2 > data.length) {
            throw new IOException("ASN.1 abgeschnitten");
        }
        int tag = data[offset] & 0xFF;
        int length = data[offset + 1] & 0xFF;
        int header = 2;
        if (length >= 0x80) {
            int count = length & 0x7F;
            if (count == 0 || count > 3 || offset + 2 + count > data.length) {
                throw new IOException("ASN.1-Länge ungültig");
            }
            length = 0;
            for (int i = 0; i < count; i++) {
                length = length << 8 | data[offset + 2 + i] & 0xFF;
            }
            header += count;
        }
        if (length > data.length - offset - header) {
            throw new IOException("ASN.1-Länge außerhalb der Daten");
        }
        return new Node(tag, Arrays.copyOfRange(data, offset, offset + header + length), header);
    }

    static byte[] of(int tag, byte[]... parts) {
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        for (byte[] part : parts) {
            content.writeBytes(part);
        }
        int length = content.size();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(tag);
        if (length < 0x80) {
            out.write(length);
        } else {
            int count = (39 - Integer.numberOfLeadingZeros(length)) / 8;
            out.write(0x80 | count);
            for (int i = count - 1; i >= 0; i--) {
                out.write(length >>> (8 * i));
            }
        }
        out.writeBytes(content.toByteArray());
        return out.toByteArray();
    }

    static byte[] sequence(byte[]... parts) {
        return of(SEQUENCE, parts);
    }

    /** DER-SET OF: Elemente nach Kodierung sortiert. */
    static byte[] set(byte[]... parts) {
        byte[][] sorted = parts.clone();
        Arrays.sort(sorted, Arrays::compareUnsigned);
        return of(SET, sorted);
    }

    static byte[] oid(String dotted) {
        String[] arcs = dotted.split("\\.");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(Integer.parseInt(arcs[0]) * 40 + Integer.parseInt(arcs[1]));
        for (int i = 2; i < arcs.length; i++) {
            long value = Long.parseLong(arcs[i]);
            int groups = Math.max(1, (70 - Long.numberOfLeadingZeros(value)) / 7);
            for (int g = groups - 1; g >= 0; g--) {
                out.write((int) (value >>> (7 * g)) & 0x7F | (g > 0 ? 0x80 : 0));
            }
        }
        return of(OID, out.toByteArray());
    }
}
