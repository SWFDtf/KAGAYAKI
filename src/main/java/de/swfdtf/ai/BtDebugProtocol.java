package de.swfdtf.ai;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Rahmenformat des Debugger-Protokolls ({@code #4431}): {@code int Länge, byte Typ, Nutzdaten}, alles Big-Endian.
 */
final class BtDebugProtocol {

    static final int DELTA = 1;
    static final int PAUSED = 2;
    static final int ACK = 3;
    static final int SET_BREAKPOINT = 16;
    static final int CLEAR_BREAKPOINT = 17;
    static final int RESUME = 18;
    static final int ABORTED = 3;
    private static final int MAX_FRAME = 1 << 20;

    private BtDebugProtocol() {
    }

    static void write(DataOutputStream out, int type, byte[] payload) throws IOException {
        synchronized (out) {
            out.writeInt(payload.length + 1);
            out.writeByte(type);
            out.write(payload);
            out.flush();
        }
    }

    /** Liest einen Rahmen; Index 0 ist der Typ, danach folgen die Nutzdaten. */
    static byte[] read(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 1 || length > MAX_FRAME) {
            throw new IOException("invalid frame length " + length);
        }
        byte[] frame = new byte[length];
        in.readFully(frame);
        return frame;
    }
}
