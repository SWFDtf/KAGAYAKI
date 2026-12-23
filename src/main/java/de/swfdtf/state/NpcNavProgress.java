package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistierter Patrouillenfortschritt eines NPC ({@code #1108}): Wegpunktindex, Bogenlänge und verbleibende
 * Pausenzeit.
 *
 * @param npcId stabile NPC-Kennung
 * @param waypointIndex Index des zuletzt passierten Wegpunkts
 * @param arcLength zurückgelegte Bogenlänge auf dem {@link NavPath}
 * @param pauseRemaining verbleibende Pausenzeit in Ticks
 */
public record NpcNavProgress(long npcId, int waypointIndex, double arcLength, int pauseRemaining) {

    /** Format-Magic des Binärformats ({@code "KNP1"}). */
    public static final int MAGIC = 0x4B4E5031;

    private static final int RECORD_BYTES = Long.BYTES + Integer.BYTES + Double.BYTES + Integer.BYTES;

    /**
     * Kodiert eine Liste von Fortschritten.
     *
     * @param progress Fortschritte aller NPCs einer Szene
     * @return kodierte Bytes (Magic, Anzahl, je Eintrag fester Satz)
     */
    public static byte[] encodeAll(List<NpcNavProgress> progress) {
        ByteBuffer buf = ByteBuffer.allocate(Integer.BYTES * 2 + progress.size() * RECORD_BYTES);
        buf.putInt(MAGIC).putInt(progress.size());
        for (NpcNavProgress p : progress) {
            buf.putLong(p.npcId()).putInt(p.waypointIndex()).putDouble(p.arcLength()).putInt(p.pauseRemaining());
        }
        return buf.array();
    }

    /**
     * Dekodiert eine mit {@link #encodeAll(List)} erzeugte Liste.
     *
     * @param data kodierte Bytes
     * @return Fortschritte in gespeicherter Reihenfolge
     * @throws IllegalArgumentException bei falschem Magic
     */
    public static List<NpcNavProgress> decodeAll(byte[] data) {
        ByteBuffer buf = ByteBuffer.wrap(data);
        if (buf.getInt() != MAGIC) {
            throw new IllegalArgumentException("Kein KNP1-Navigationsfortschritt");
        }
        int count = buf.getInt();
        List<NpcNavProgress> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            result.add(new NpcNavProgress(buf.getLong(), buf.getInt(), buf.getDouble(), buf.getInt()));
        }
        return result;
    }
}
