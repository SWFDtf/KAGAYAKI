package de.swfdtf.platform;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * mDNS-Ankündigung eines Geräts im lokalen Netz ({@code #5619}). Kodiert eine DNS-Antwort mit PTR-Eintrag für
 * {@value #SERVICE_TYPE} und SRV-Eintrag mit dem TCP-Port. Versand per Multicast übernimmt der Aufrufer.
 *
 * @param deviceId stabile Geräte-ID (Buchstaben, Ziffern, Bindestrich; höchstens 40 Zeichen)
 * @param port     TCP-Port des Sync-Dienstes
 */
public record LanDiscoveryPacket(String deviceId, int port) {

    /** DNS-SD-Dienstname. */
    public static final String SERVICE_TYPE = "_kagayaki._tcp.local";

    private static final Pattern DEVICE_ID = Pattern.compile("[A-Za-z0-9-]{1,40}");
    private static final int TYPE_PTR = 12;
    private static final int TYPE_SRV = 33;
    private static final int CLASS_IN = 1;
    private static final int TTL_SECONDS = 120;
    private static final int RESPONSE_FLAGS = 0x8400;
    private static final int MAX_POINTER_JUMPS = 16;

    /**
     * Prüft die Felder.
     *
     * @param deviceId Geräte-ID
     * @param port     TCP-Port
     * @throws IllegalArgumentException bei ungültiger ID oder ungültigem Port
     */
    public LanDiscoveryPacket {
        if (deviceId == null || !DEVICE_ID.matcher(deviceId).matches()) {
            throw new IllegalArgumentException("ungültige Geräte-ID");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("ungültiger Port " + port);
        }
    }

    /**
     * Kodiert die Ankündigung als DNS-Antwort.
     *
     * @return Paketbytes
     */
    public byte[] encode() {
        String instance = deviceId + "." + SERVICE_TYPE;
        byte[] ptrData = encodeName(instance);
        byte[] target = encodeName(deviceId + ".local");
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeShort(0);
            out.writeShort(RESPONSE_FLAGS);
            out.writeShort(0);
            out.writeShort(1);
            out.writeShort(0);
            out.writeShort(1);
            out.write(encodeName(SERVICE_TYPE));
            out.writeShort(TYPE_PTR);
            out.writeShort(CLASS_IN);
            out.writeInt(TTL_SECONDS);
            out.writeShort(ptrData.length);
            out.write(ptrData);
            out.write(encodeName(instance));
            out.writeShort(TYPE_SRV);
            out.writeShort(CLASS_IN);
            out.writeInt(TTL_SECONDS);
            out.writeShort(6 + target.length);
            out.writeShort(0);
            out.writeShort(0);
            out.writeShort(port);
            out.write(target);
            out.flush();
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Dekodiert eine Ankündigung. Komprimierte Namen werden unterstützt.
     *
     * @param packet Paketbytes
     * @return Ankündigung
     * @throws IllegalArgumentException bei abgeschnittenen Paketen oder fehlendem SRV-Eintrag
     */
    public static LanDiscoveryPacket decode(byte[] packet) {
        try {
            ByteBuffer buf = ByteBuffer.wrap(packet);
            buf.getShort();
            int flags = buf.getShort() & 0xFFFF;
            if ((flags & 0x8000) == 0) {
                throw new IllegalArgumentException("keine DNS-Antwort");
            }
            int questions = buf.getShort() & 0xFFFF;
            int records = (buf.getShort() & 0xFFFF) + (buf.getShort() & 0xFFFF) + (buf.getShort() & 0xFFFF);
            for (int i = 0; i < questions; i++) {
                readName(buf);
                buf.position(buf.position() + 4);
            }
            String srvName = null;
            int port = -1;
            for (int i = 0; i < records; i++) {
                String name = readName(buf);
                int type = buf.getShort() & 0xFFFF;
                buf.getShort();
                buf.getInt();
                int length = buf.getShort() & 0xFFFF;
                int end = buf.position() + length;
                if (type == TYPE_SRV) {
                    buf.getShort();
                    buf.getShort();
                    port = buf.getShort() & 0xFFFF;
                    if (name.endsWith("." + SERVICE_TYPE)) {
                        srvName = name;
                    }
                }
                buf.position(end);
            }
            if (srvName == null) {
                throw new IllegalArgumentException("kein SRV-Eintrag für " + SERVICE_TYPE);
            }
            String deviceId = srvName.substring(0, srvName.length() - SERVICE_TYPE.length() - 1);
            return new LanDiscoveryPacket(deviceId, port);
        } catch (BufferUnderflowException e) {
            throw new IllegalArgumentException("abgeschnittenes Paket", e);
        }
    }

    private static byte[] encodeName(String name) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (String label : name.split("\\.")) {
            byte[] raw = label.getBytes(StandardCharsets.US_ASCII);
            if (raw.length == 0 || raw.length > 63) {
                throw new IllegalArgumentException("ungültiges Namenslabel");
            }
            out.write(raw.length);
            out.write(raw, 0, raw.length);
        }
        out.write(0);
        return out.toByteArray();
    }

    private static String readName(ByteBuffer buf) {
        StringBuilder name = new StringBuilder();
        int resume = -1;
        int jumps = 0;
        while (true) {
            int len = buf.get() & 0xFF;
            if (len == 0) {
                break;
            }
            if ((len & 0xC0) == 0xC0) {
                int offset = ((len & 0x3F) << 8) | (buf.get() & 0xFF);
                if (resume < 0) {
                    resume = buf.position();
                }
                if (++jumps > MAX_POINTER_JUMPS) {
                    throw new IllegalArgumentException("zu viele Namenszeiger");
                }
                buf.position(offset);
                continue;
            }
            if ((len & 0xC0) != 0) {
                throw new IllegalArgumentException("ungültiges Labelformat");
            }
            byte[] label = new byte[len];
            buf.get(label);
            if (name.length() > 0) {
                name.append('.');
            }
            name.append(new String(label, StandardCharsets.US_ASCII));
        }
        if (resume >= 0) {
            buf.position(resume);
        }
        return name.toString();
    }
}
