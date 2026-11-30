package de.swfdtf.core;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Run-Length-kodierter Replay-Rekorder für {@link InputFramePacket}s ({@code #2244}).
 *
 * <p>Jeder Logik-Frame liefert ein Paket mit Tastatur-, Maus-, Gamepad- und Choice-Zustand. Der Rekorder schreibt
 * nur Frame-Deltas in einen wachsenden Byte-Ringpuffer (FIFO, per {@link #drainTo(OutputStream)} leerbar):</p>
 * <ul>
 *   <li>unveränderte Frames werden zu einem Leerlauf-Lauf zusammengefasst ({@code tag 0} + Varint-Länge),</li>
 *   <li>geänderte Frames tragen ein Feld-Bitmaske-Tag und nur die geänderten Felder (XOR- bzw.
 *       ZigZag-Varint-Deltas).</li>
 * </ul>
 * <p>Dateiformat {@code .vreplay} (unverschlüsselt): Magic {@code VRPL}, Version, Tickrate (Varint),
 * Frame-Anzahl (Varint), Delta-Strom, End-Tag {@code 0xFF}.</p>
 */
public final class ReplayRecorder {

    /** Datei-Magic {@code VRPL}. */
    public static final byte[] MAGIC = "VRPL".getBytes(StandardCharsets.US_ASCII);
    /** Formatversion. */
    public static final int VERSION = 1;
    /** Anzahl der aufgezeichneten Gamepad-Achsen. */
    public static final int AXES = 6;

    private static final int F_KEYS = 1;
    private static final int F_MOUSE_POS = 1 << 1;
    private static final int F_MOUSE_BUTTONS = 1 << 2;
    private static final int F_PAD_BUTTONS = 1 << 3;
    private static final int F_AXES = 1 << 4;
    private static final int F_CHOICE = 1 << 5;
    private static final int TAG_IDLE = 0;
    private static final int TAG_END = 0xFF;

    /**
     * Eingabezustand eines Logik-Frames.
     *
     * @param keys         Bitmaske der gehaltenen logischen Tasten (bis 64)
     * @param mouseX       logische Maus-X-Koordinate
     * @param mouseY       logische Maus-Y-Koordinate
     * @param mouseButtons Bitmaske der Maustasten
     * @param padButtons   Bitmaske der Gamepad-Tasten
     * @param axes         {@value #AXES} quantisierte Gamepad-Achsen
     * @param choice       in diesem Frame gewählte Choice ({@code -1} = keine)
     */
    public record InputFramePacket(long keys, int mouseX, int mouseY, int mouseButtons, int padButtons,
                                   short[] axes, int choice) {

        /** Leerer Ruhezustand. */
        public static final InputFramePacket IDLE = new InputFramePacket(0L, 0, 0, 0, 0, new short[AXES], -1);

        /** Prüft und kopiert die Achsen. */
        public InputFramePacket {
            Objects.requireNonNull(axes, "axes");
            if (axes.length != AXES) {
                throw new IllegalArgumentException("axes muss " + AXES + " Einträge haben");
            }
            if (choice < -1) {
                throw new IllegalArgumentException("choice < -1");
            }
            axes = axes.clone();
        }

        /**
         * Liefert eine Kopie der Achsen.
         *
         * @return Achsenwerte
         */
        @Override
        public short[] axes() {
            return axes.clone();
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof InputFramePacket p && keys == p.keys && mouseX == p.mouseX && mouseY == p.mouseY
                    && mouseButtons == p.mouseButtons && padButtons == p.padButtons
                    && Arrays.equals(axes, p.axes) && choice == p.choice;
        }

        @Override
        public int hashCode() {
            return Objects.hash(keys, mouseX, mouseY, mouseButtons, padButtons, Arrays.hashCode(axes), choice);
        }

        @Override
        public String toString() {
            return "InputFramePacket[keys=" + keys + ", mouse=" + mouseX + "," + mouseY + ", mb=" + mouseButtons
                    + ", pad=" + padButtons + ", axes=" + Arrays.toString(axes) + ", choice=" + choice + "]";
        }

        private boolean sameExceptChoice(InputFramePacket p) {
            return keys == p.keys && mouseX == p.mouseX && mouseY == p.mouseY && mouseButtons == p.mouseButtons
                    && padButtons == p.padButtons && Arrays.equals(axes, p.axes);
        }
    }

    private final int tickRate;
    private byte[] ring;
    private int head;
    private int size;
    private long drainedBytes;
    private InputFramePacket previous = InputFramePacket.IDLE;
    private long idleRun;
    private long frameCount;

    /**
     * Erzeugt einen Rekorder.
     *
     * @param tickRate        Logik-Tickrate (z. B. 60)
     * @param initialCapacity Startkapazität des Ringpuffers in Bytes
     */
    public ReplayRecorder(int tickRate, int initialCapacity) {
        if (tickRate <= 0 || initialCapacity < 16) {
            throw new IllegalArgumentException("tickRate > 0 und initialCapacity >= 16 erforderlich");
        }
        this.tickRate = tickRate;
        this.ring = new byte[initialCapacity];
    }

    /**
     * Zeichnet den Eingabezustand des nächsten Frames auf.
     *
     * @param packet Frame-Zustand
     */
    public void record(InputFramePacket packet) {
        Objects.requireNonNull(packet, "packet");
        frameCount++;
        if (packet.choice() == -1 && packet.sameExceptChoice(previous)) {
            idleRun++;
            return;
        }
        flushIdleRun();
        int tag = 0;
        if (packet.keys() != previous.keys()) {
            tag |= F_KEYS;
        }
        if (packet.mouseX() != previous.mouseX() || packet.mouseY() != previous.mouseY()) {
            tag |= F_MOUSE_POS;
        }
        if (packet.mouseButtons() != previous.mouseButtons()) {
            tag |= F_MOUSE_BUTTONS;
        }
        if (packet.padButtons() != previous.padButtons()) {
            tag |= F_PAD_BUTTONS;
        }
        if (!Arrays.equals(packet.axes, previous.axes)) {
            tag |= F_AXES;
        }
        if (packet.choice() != -1) {
            tag |= F_CHOICE;
        }
        put(tag);
        if ((tag & F_KEYS) != 0) {
            putVarLong(packet.keys() ^ previous.keys());
        }
        if ((tag & F_MOUSE_POS) != 0) {
            putVarLong(zigZag(packet.mouseX() - previous.mouseX()));
            putVarLong(zigZag(packet.mouseY() - previous.mouseY()));
        }
        if ((tag & F_MOUSE_BUTTONS) != 0) {
            putVarLong(packet.mouseButtons() ^ previous.mouseButtons());
        }
        if ((tag & F_PAD_BUTTONS) != 0) {
            putVarLong((packet.padButtons() ^ previous.padButtons()) & 0xFFFF_FFFFL);
        }
        if ((tag & F_AXES) != 0) {
            int mask = 0;
            for (int i = 0; i < AXES; i++) {
                if (packet.axes[i] != previous.axes[i]) {
                    mask |= 1 << i;
                }
            }
            put(mask);
            for (int i = 0; i < AXES; i++) {
                if ((mask & (1 << i)) != 0) {
                    putVarLong(zigZag(packet.axes[i] - previous.axes[i]));
                }
            }
        }
        if ((tag & F_CHOICE) != 0) {
            putVarLong(packet.choice());
        }
        previous = packet;
    }

    /**
     * Liefert die Anzahl aufgezeichneter Frames.
     *
     * @return Frame-Anzahl
     */
    public long frameCount() {
        return frameCount;
    }

    /**
     * Liefert die aktuell im Ringpuffer liegenden Bytes (ohne offenen Leerlauf-Lauf).
     *
     * @return gepufferte Bytes
     */
    public int bufferedBytes() {
        return size;
    }

    /**
     * Schließt einen offenen Leerlauf-Lauf ab und verschiebt alle gepufferten Delta-Bytes in {@code out}.
     *
     * @param out Ziel (z. B. Hintergrund-Writer)
     * @return Anzahl geschriebener Bytes
     * @throws IOException bei Schreibfehlern
     */
    public int drainTo(OutputStream out) throws IOException {
        flushIdleRun();
        int n = size;
        int first = Math.min(n, ring.length - head);
        out.write(ring, head, first);
        out.write(ring, 0, n - first);
        head = (head + n) % ring.length;
        size = 0;
        drainedBytes += n;
        return n;
    }

    /**
     * Schreibt die komplette Aufnahme als {@code .vreplay}. Setzt voraus, dass noch nichts per
     * {@link #drainTo(OutputStream)} entnommen wurde.
     *
     * @param out Ziel-Stream
     * @throws IOException bei Schreibfehlern
     */
    public void writeVreplay(OutputStream out) throws IOException {
        if (drainedBytes != 0) {
            throw new IllegalStateException("Aufnahme wurde bereits teilweise entnommen");
        }
        ByteArrayOutputStream header = new ByteArrayOutputStream();
        header.write(MAGIC);
        header.write(VERSION);
        writeVarLong(header, tickRate);
        writeVarLong(header, frameCount);
        out.write(header.toByteArray());
        drainTo(out);
        out.write(TAG_END);
        drainedBytes = 0;
    }

    /**
     * Liest eine {@code .vreplay}-Datei und rekonstruiert alle Frames.
     *
     * @param in Quell-Stream
     * @return Frame-Pakete in Aufnahmereihenfolge
     * @throws IOException bei ungültigem Format
     */
    public static List<InputFramePacket> readVreplay(InputStream in) throws IOException {
        DataInputStream data = new DataInputStream(in);
        byte[] magic = new byte[MAGIC.length];
        data.readFully(magic);
        if (!Arrays.equals(magic, MAGIC) || data.readUnsignedByte() != VERSION) {
            throw new IOException("Keine .vreplay-Datei (Version " + VERSION + ")");
        }
        readVarLong(data);
        long frames = readVarLong(data);
        List<InputFramePacket> out = new ArrayList<>((int) Math.min(frames, 1 << 22));
        InputFramePacket prev = InputFramePacket.IDLE;
        while (true) {
            int tag = data.readUnsignedByte();
            if (tag == TAG_END) {
                break;
            }
            if (tag == TAG_IDLE) {
                long run = readVarLong(data);
                InputFramePacket idle = new InputFramePacket(prev.keys(), prev.mouseX(), prev.mouseY(),
                        prev.mouseButtons(), prev.padButtons(), prev.axes, -1);
                for (long i = 0; i < run; i++) {
                    out.add(idle);
                }
                continue;
            }
            long keys = prev.keys();
            int mx = prev.mouseX();
            int my = prev.mouseY();
            int mb = prev.mouseButtons();
            int pb = prev.padButtons();
            short[] axes = prev.axes.clone();
            int choice = -1;
            if ((tag & F_KEYS) != 0) {
                keys ^= readVarLong(data);
            }
            if ((tag & F_MOUSE_POS) != 0) {
                mx += (int) unZigZag(readVarLong(data));
                my += (int) unZigZag(readVarLong(data));
            }
            if ((tag & F_MOUSE_BUTTONS) != 0) {
                mb ^= (int) readVarLong(data);
            }
            if ((tag & F_PAD_BUTTONS) != 0) {
                pb ^= (int) readVarLong(data);
            }
            if ((tag & F_AXES) != 0) {
                int mask = data.readUnsignedByte();
                for (int i = 0; i < AXES; i++) {
                    if ((mask & (1 << i)) != 0) {
                        axes[i] = (short) (axes[i] + unZigZag(readVarLong(data)));
                    }
                }
            }
            if ((tag & F_CHOICE) != 0) {
                choice = (int) readVarLong(data);
            }
            prev = new InputFramePacket(keys, mx, my, mb, pb, axes, choice);
            out.add(prev);
        }
        if (out.size() != frames) {
            throw new IOException("Frame-Anzahl " + out.size() + " != Header " + frames);
        }
        return out;
    }

    private void flushIdleRun() {
        if (idleRun > 0) {
            put(TAG_IDLE);
            putVarLong(idleRun);
            idleRun = 0;
        }
    }

    private void put(int b) {
        if (size == ring.length) {
            byte[] grown = new byte[ring.length * 2];
            int first = ring.length - head;
            System.arraycopy(ring, head, grown, 0, first);
            System.arraycopy(ring, 0, grown, first, head);
            ring = grown;
            head = 0;
        }
        ring[(head + size) % ring.length] = (byte) b;
        size++;
    }

    private void putVarLong(long v) {
        long value = v;
        while ((value & ~0x7FL) != 0) {
            put((int) ((value & 0x7F) | 0x80));
            value >>>= 7;
        }
        put((int) value);
    }

    private static void writeVarLong(OutputStream out, long v) throws IOException {
        long value = v;
        while ((value & ~0x7FL) != 0) {
            out.write((int) ((value & 0x7F) | 0x80));
            value >>>= 7;
        }
        out.write((int) value);
    }

    private static long readVarLong(DataInputStream in) throws IOException {
        long result = 0;
        for (int shift = 0; shift < 64; shift += 7) {
            int b = in.read();
            if (b < 0) {
                throw new EOFException("Varint abgeschnitten");
            }
            result |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return result;
            }
        }
        throw new IOException("Varint zu lang");
    }

    private static long zigZag(long v) {
        return (v << 1) ^ (v >> 63);
    }

    private static long unZigZag(long v) {
        return (v >>> 1) ^ -(v & 1);
    }
}
