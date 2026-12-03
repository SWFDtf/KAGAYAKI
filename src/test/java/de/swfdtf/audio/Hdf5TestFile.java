package de.swfdtf.audio;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Schreibt eine {@code SimpleFreeFieldHRIR}-SOFA-Datei als echten HDF5-Container (Superblock v2, Objekt-Header v2
 * mit Jenkins-lookup3-Prüfsummen, Link-Nachrichten, kontiguierliche Little-Endian-{@code double}-Datensätze,
 * String-Attribute) für Tests. Die Datei ist ein gültiges HDF5-File im NetCDF-4-Stil (Variablen im Wurzelverzeichnis,
 * globale Attribute an der Wurzelgruppe) und wird von jHDF samt Prüfsummenkontrolle gelesen.
 */
final class Hdf5TestFile {

    private static final long UNDEFINED = -1L;
    private static final int MSG_DATASPACE = 0x01;
    private static final int MSG_DATATYPE = 0x03;
    private static final int MSG_LAYOUT = 0x08;
    private static final int MSG_LINK = 0x06;
    private static final int MSG_LINK_INFO = 0x02;
    private static final int MSG_ATTRIBUTE = 0x0C;

    private Hdf5TestFile() {
    }

    /** Datensatz mit Name, Form, Werten und optionalem Text-Attribut. */
    private record Dataset(String name, int[] shape, double[] data, String attrName, String attrValue) { }

    /** Baut die Datei auf dem Modellraster von {@link SofaTestFile}. */
    static byte[] modelFile(double azStep, double elMin, double elMax, double elStep, boolean cartesian,
                            double delay) {
        List<double[]> pts = new ArrayList<>();
        for (double el = elMin; el <= elMax + 1e-9; el += elStep) {
            for (double az = 0; az < 360.0 - 1e-9; az += azStep) {
                pts.add(new double[] {az, el});
            }
        }
        int m = pts.size();
        double[] pos = new double[m * 3];
        double[] ir = new double[m * 2 * SofaTestFile.N];
        for (int i = 0; i < m; i++) {
            double az = pts.get(i)[0];
            double el = pts.get(i)[1];
            if (cartesian) {
                pos[3 * i] = Math.cos(Math.toRadians(el)) * Math.cos(Math.toRadians(az));
                pos[3 * i + 1] = Math.cos(Math.toRadians(el)) * Math.sin(Math.toRadians(az));
                pos[3 * i + 2] = Math.sin(Math.toRadians(el));
            } else {
                pos[3 * i] = az;
                pos[3 * i + 1] = el;
                pos[3 * i + 2] = 1.0;
            }
            for (int ear = 0; ear < 2; ear++) {
                System.arraycopy(SofaTestFile.modelHrir(az, el, ear), 0, ir, (i * 2 + ear) * SofaTestFile.N,
                        SofaTestFile.N);
            }
        }
        return write(m, pos, ir, delay, cartesian ? "cartesian" : "spherical", "SimpleFreeFieldHRIR");
    }

    /** Schreibt die SOFA-Variablen als HDF5-Datei. */
    static byte[] write(int m, double[] pos, double[] ir, double delay, String type, String conv) {
        List<Dataset> sets = List.of(
                new Dataset("ListenerPosition", new int[] {1, 3}, new double[] {0, 0, 0}, null, null),
                new Dataset("SourcePosition", new int[] {m, 3}, pos, "Type", type),
                new Dataset("Data.SamplingRate", new int[] {1}, new double[] {SofaTestFile.FS}, null, null),
                new Dataset("Data.Delay", new int[] {1, 2}, new double[] {delay, delay}, null, null),
                new Dataset("Data.IR", new int[] {m, 2, SofaTestFile.N}, ir, null, null));
        int n = sets.size();
        long[] headerAddr = new long[n];
        long[] dataAddr = new long[n];
        // Die Header-Größen hängen nicht von den Adressen ab: erst Größen, dann endgültige Adressen.
        byte[] root = rootHeader(sets, headerAddr, conv);
        long cursor = 48 + root.length;
        for (int i = 0; i < n; i++) {
            headerAddr[i] = cursor;
            cursor += datasetHeader(sets.get(i), 0).length;
        }
        for (int i = 0; i < n; i++) {
            dataAddr[i] = cursor;
            cursor += 8L * sets.get(i).data().length;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(superblock(cursor, 48));
        out.writeBytes(rootHeader(sets, headerAddr, conv));
        for (int i = 0; i < n; i++) {
            out.writeBytes(datasetHeader(sets.get(i), dataAddr[i]));
        }
        for (Dataset d : sets) {
            ByteBuffer b = ByteBuffer.allocate(8 * d.data().length).order(ByteOrder.LITTLE_ENDIAN);
            for (double v : d.data()) {
                b.putDouble(v);
            }
            out.writeBytes(b.array());
        }
        return out.toByteArray();
    }

    private static byte[] superblock(long eof, long rootAddress) {
        ByteBuffer b = ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[] {(byte) 0x89, 'H', 'D', 'F', 0x0D, 0x0A, 0x1A, 0x0A});
        b.put((byte) 2);
        b.put((byte) 8);
        b.put((byte) 8);
        b.put((byte) 0);
        b.putLong(0L);
        b.putLong(UNDEFINED);
        b.putLong(eof);
        b.putLong(rootAddress);
        b.putInt(checksum(b.array(), 44));
        return b.array();
    }

    private static byte[] rootHeader(List<Dataset> sets, long[] headerAddr, String conv) {
        ByteArrayOutputStream msgs = new ByteArrayOutputStream();
        ByteBuffer info = ByteBuffer.allocate(18).order(ByteOrder.LITTLE_ENDIAN);
        info.put((byte) 0).put((byte) 0).putLong(UNDEFINED).putLong(UNDEFINED);
        message(msgs, MSG_LINK_INFO, info.array());
        for (int i = 0; i < sets.size(); i++) {
            byte[] name = sets.get(i).name().getBytes(StandardCharsets.US_ASCII);
            ByteBuffer link = ByteBuffer.allocate(3 + name.length + 8).order(ByteOrder.LITTLE_ENDIAN);
            link.put((byte) 1).put((byte) 0).put((byte) name.length).put(name).putLong(headerAddr[i]);
            message(msgs, MSG_LINK, link.array());
        }
        message(msgs, MSG_ATTRIBUTE, attribute("Conventions", "SOFA"));
        message(msgs, MSG_ATTRIBUTE, attribute("SOFAConventions", conv));
        return objectHeader(msgs.toByteArray());
    }

    private static byte[] datasetHeader(Dataset d, long dataAddress) {
        ByteArrayOutputStream msgs = new ByteArrayOutputStream();
        ByteBuffer space = ByteBuffer.allocate(4 + 8 * d.shape().length).order(ByteOrder.LITTLE_ENDIAN);
        space.put((byte) 2).put((byte) d.shape().length).put((byte) 0).put((byte) 1);
        for (int s : d.shape()) {
            space.putLong(s);
        }
        message(msgs, MSG_DATASPACE, space.array());
        message(msgs, MSG_DATATYPE, doubleType());
        ByteBuffer layout = ByteBuffer.allocate(18).order(ByteOrder.LITTLE_ENDIAN);
        layout.put((byte) 3).put((byte) 1).putLong(dataAddress).putLong(8L * d.data().length);
        message(msgs, MSG_LAYOUT, layout.array());
        if (d.attrName() != null) {
            message(msgs, MSG_ATTRIBUTE, attribute(d.attrName(), d.attrValue()));
        }
        return objectHeader(msgs.toByteArray());
    }

    private static byte[] doubleType() {
        ByteBuffer b = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN);
        b.put((byte) 0x11).put((byte) 0x20).put((byte) 0x3F).put((byte) 0x00).putInt(8);
        b.putShort((short) 0).putShort((short) 64).put((byte) 52).put((byte) 11).put((byte) 0).put((byte) 52);
        b.putInt(1023);
        return b.array();
    }

    private static byte[] attribute(String name, String value) {
        byte[] n = name.getBytes(StandardCharsets.US_ASCII);
        byte[] v = value.getBytes(StandardCharsets.US_ASCII);
        ByteBuffer type = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        type.put((byte) 0x13).put((byte) 0).put((byte) 0).put((byte) 0).putInt(v.length);
        byte[] space = {2, 0, 0, 0};
        ByteBuffer b = ByteBuffer.allocate(9 + n.length + 1 + 8 + 4 + v.length).order(ByteOrder.LITTLE_ENDIAN);
        b.put((byte) 3).put((byte) 0).putShort((short) (n.length + 1)).putShort((short) 8).putShort((short) 4)
                .put((byte) 0);
        b.put(n).put((byte) 0).put(type.array()).put(space).put(v);
        return b.array();
    }

    private static void message(ByteArrayOutputStream out, int type, byte[] data) {
        ByteBuffer h = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN);
        h.put((byte) type).putShort((short) data.length).put((byte) 0);
        out.writeBytes(h.array());
        out.writeBytes(data);
    }

    private static byte[] objectHeader(byte[] messages) {
        ByteBuffer b = ByteBuffer.allocate(4 + 1 + 1 + 4 + messages.length + 4).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[] {'O', 'H', 'D', 'R'}).put((byte) 2).put((byte) 0x02).putInt(messages.length).put(messages);
        b.putInt(checksum(b.array(), b.position()));
        return b.array();
    }

    /** Jenkins lookup3 ({@code hashlittle}, Startwert 0) wie in {@code H5_checksum_lookup3}. */
    static int checksum(byte[] k, int length) {
        int[] s = new int[3];
        s[0] = 0xDEADBEEF + length;
        s[1] = s[0];
        s[2] = s[0];
        int off = 0;
        int len = length;
        while (len > 12) {
            s[0] += word(k, off, 4);
            s[1] += word(k, off + 4, 4);
            s[2] += word(k, off + 8, 4);
            mix(s);
            len -= 12;
            off += 12;
        }
        if (len == 0) {
            return s[2];
        }
        s[0] += word(k, off, Math.min(len, 4));
        if (len > 4) {
            s[1] += word(k, off + 4, Math.min(len - 4, 4));
        }
        if (len > 8) {
            s[2] += word(k, off + 8, len - 8);
        }
        finish(s);
        return s[2];
    }

    private static void mix(int[] s) {
        int a = s[0];
        int b = s[1];
        int c = s[2];
        a -= c;
        a ^= Integer.rotateLeft(c, 4);
        c += b;
        b -= a;
        b ^= Integer.rotateLeft(a, 6);
        a += c;
        c -= b;
        c ^= Integer.rotateLeft(b, 8);
        b += a;
        a -= c;
        a ^= Integer.rotateLeft(c, 16);
        c += b;
        b -= a;
        b ^= Integer.rotateLeft(a, 19);
        a += c;
        c -= b;
        c ^= Integer.rotateLeft(b, 4);
        b += a;
        s[0] = a;
        s[1] = b;
        s[2] = c;
    }

    private static void finish(int[] s) {
        int a = s[0];
        int b = s[1];
        int c = s[2];
        c ^= b;
        c -= Integer.rotateLeft(b, 14);
        a ^= c;
        a -= Integer.rotateLeft(c, 11);
        b ^= a;
        b -= Integer.rotateLeft(a, 25);
        c ^= b;
        c -= Integer.rotateLeft(b, 16);
        a ^= c;
        a -= Integer.rotateLeft(c, 4);
        b ^= a;
        b -= Integer.rotateLeft(a, 14);
        c ^= b;
        c -= Integer.rotateLeft(b, 24);
        s[0] = a;
        s[1] = b;
        s[2] = c;
    }

    private static int word(byte[] k, int off, int count) {
        int w = 0;
        for (int i = 0; i < count; i++) {
            w |= (k[off + i] & 0xFF) << (8 * i);
        }
        return w;
    }
}
