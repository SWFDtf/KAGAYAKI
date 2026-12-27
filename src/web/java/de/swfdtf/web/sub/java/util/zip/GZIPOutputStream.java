package de.swfdtf.web.sub.java.util.zip;

import de.swfdtf.web.desk.Compat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.zip.CRC32;

/**
 * Packt erst beim Schließen und in einem Zug: TeaVMs {@code DeflaterOutputStream} bricht beim schrittweisen
 * Schreiben mit „Error: -5“ ab.
 */
public final class GZIPOutputStream extends OutputStream {

    private final ByteArrayOutputStream data = new ByteArrayOutputStream();
    private final OutputStream target;
    private boolean closed;

    /** Siehe JDK. */
    public GZIPOutputStream(OutputStream target) {
        this.target = target;
    }

    @Override
    public void write(int value) {
        data.write(value);
    }

    @Override
    public void write(byte[] bytes, int offset, int length) {
        data.write(bytes, offset, length);
    }

    @Override
    public void close() throws IOException {
        if (closed) {
            return;
        }
        closed = true;
        byte[] plain = data.toByteArray();
        CRC32 crc = new CRC32();
        crc.update(plain);
        try (OutputStream out = target) {
            out.write(new byte[] {0x1f, (byte) 0x8b, 8, 0, 0, 0, 0, 0, 0, 0});
            out.write(Compat.deflate(plain, true));
            out.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt((int) crc.getValue())
                    .putInt(plain.length).array());
        }
    }
}
