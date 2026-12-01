package de.swfdtf.core;

/**
 * WebAssembly-Einstiegspunkt für {@code #5448}: wird von TeaVM ({@code WEBASSEMBLY_GC}) zusammen mit
 * {@link PortableBinaryWriter}, {@link PortableBinaryReader} und {@link PortableSaveSample} nach WASM übersetzt
 * und unter Node.js ausgeführt.
 *
 * <p>{@code args[0]} ist das Hex-Abbild eines auf x86_64 geschriebenen Referenz-Spielstands. Der Probe-Lauf lädt ihn
 * im WASM-Build mit dem Reader (alle Felder typisiert), schreibt jedes Feld mit dem Writer erneut und gibt aus:</p>
 * <pre>
 *   ROUNDTRIP=&lt;hex&gt;   neu serialisierter, geladener Spielstand
 *   SAMPLE=&lt;hex&gt;      im WASM-Build frisch geschriebener Referenz-Spielstand
 *   FIELDS=&lt;text&gt;     ausgewählte geladene Feldwerte zur Gegenprobe
 * </pre>
 * <p>Bewusst ohne {@code HexFormat}/{@code ByteBuffer}, damit nur Java-8-Klassenbibliothek benötigt wird.</p>
 */
public final class PortableWasmProbe {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private PortableWasmProbe() {
    }

    /**
     * Lädt den übergebenen Spielstand und gibt Rundreise- und Neuschreib-Abbild aus.
     *
     * @param args {@code args[0]} = Hex-Abbild des x86_64-Spielstands
     */
    public static void main(String[] args) {
        byte[] input = fromHex(args[0]);
        PortableBinaryReader r = new PortableBinaryReader(input);
        PortableBinaryWriter w = new PortableBinaryWriter(r.schemaTag(), r.schemaVersion());
        long timestamp = r.readI64();
        String chapter = r.readString();
        int signed = r.readI32();
        w.writeI64(timestamp);
        w.writeString(chapter);
        w.writeI32(signed);
        w.writeU16(r.readU16());
        w.writeI16(r.readI16());
        w.writeU32(r.readU32());
        float tenth = r.readF32();
        w.writeF32(tenth);
        double pi = r.readF64();
        w.writeF64(pi);
        w.writeF32(r.readF32());
        w.writeF64(r.readF64());
        w.writeBool(r.readBool());
        w.writeU8(r.readU8());
        w.writeI8(r.readI8());
        w.writeBytes(r.readBytes());
        w.writeI64(r.readI64());
        if (r.remaining() != 0) {
            throw new IllegalStateException("Restbytes: " + r.remaining());
        }
        System.out.println("ROUNDTRIP=" + toHex(w.toByteArray()));
        System.out.println("SAMPLE=" + toHex(PortableSaveSample.write()));
        System.out.println("FIELDS=" + r.schemaTag() + "|" + timestamp + "|" + chapter + "|" + signed + "|"
                + Float.floatToIntBits(tenth) + "|" + Double.doubleToLongBits(pi));
    }

    private static byte[] fromHex(String hex) {
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int high = Character.digit(hex.charAt(2 * i), 16);
            out[i] = (byte) ((high << 4) | Character.digit(hex.charAt(2 * i + 1), 16));
        }
        return out;
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(HEX[(b >>> 4) & 0xF]).append(HEX[b & 0xF]);
        }
        return sb.toString();
    }
}
