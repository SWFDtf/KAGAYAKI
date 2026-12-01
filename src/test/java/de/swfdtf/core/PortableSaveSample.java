package de.swfdtf.core;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Referenz-Spielstand für {@code #5448}.
 *
 * <p>Bewusst in Java-8-Syntax gehalten und nur von {@link PortableBinaryWriter} abhängig: der Test übersetzt diese
 * Datei mit {@code --release 8} und führt sie auf einer fremden Architektur (x86_64-JVM unter Rosetta) aus.</p>
 */
public final class PortableSaveSample {

    private PortableSaveSample() {
    }

    /**
     * Schreibt den Referenz-Spielstand.
     *
     * @return vollständiges Byteabbild
     */
    public static byte[] write() {
        PortableBinaryWriter w = new PortableBinaryWriter("kagayaki.save", 3);
        w.writeI64(1_764_547_200_123L);
        w.writeString("Kapitel 3 – Der Spiegel ✨ 白雪姫");
        w.writeI32(-42);
        w.writeU16(65_000);
        w.writeI16((short) -12_345);
        w.writeU32(0xFFFFFFFFL);
        w.writeF32(0.1f);
        w.writeF64(Math.PI);
        w.writeF32(Float.NaN);
        w.writeF64(-0.0);
        w.writeBool(true);
        w.writeU8(255);
        w.writeI8((byte) -128);
        w.writeBytes(new byte[] {1, 2, 3, (byte) 0xFE});
        w.writeI64(Long.MIN_VALUE);
        return w.toByteArray();
    }

    /**
     * Schreibt den Referenz-Spielstand in eine Datei und meldet die Architektur der JVM.
     *
     * @param args {@code args[0]} = Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        OutputStream out = new FileOutputStream(args[0]);
        try {
            out.write(write());
        } finally {
            out.close();
        }
        System.out.println("os.arch=" + System.getProperty("os.arch"));
    }
}
