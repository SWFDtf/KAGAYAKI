package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.util.Objects;

/**
 * Momentaufnahme einer Skelett-Pose für das Savegame ({@code #1107}): lokale Knochenwinkel, aktive IK-Ziele mit
 * Gewicht und die Geschwindigkeiten der Spring-Bones. Alle Gleitkommawerte werden als rohe IEEE-754-Bits
 * kodiert, damit eine Wiederherstellung bitgenau ist.
 *
 * @param tick Simulationstick der Aufnahme
 * @param localAngles lokale Knochenwinkel in Radiant
 * @param ikTargets aktive IK-Ziele
 * @param springVelocities Geschwindigkeiten der Spring-Bones
 */
public record SkeletonPoseSnapshot(long tick, float[] localAngles, IkTarget[] ikTargets, float[] springVelocities) {

    /** Format-Magic des Binärformats ({@code "KPS1"}). */
    public static final int MAGIC = 0x4B505331;

    /**
     * Aktives IK-Ziel einer Gliederkette.
     *
     * @param chainId Kettenkennung
     * @param x Zielposition X
     * @param y Zielposition Y
     * @param weight Einflussgewicht in {@code [0, 1]}
     */
    public record IkTarget(int chainId, float x, float y, float weight) {
    }

    /**
     * Validiert die Momentaufnahme und kopiert die Arrays.
     *
     * @param tick Simulationstick
     * @param localAngles lokale Knochenwinkel
     * @param ikTargets aktive IK-Ziele
     * @param springVelocities Spring-Bone-Geschwindigkeiten
     */
    public SkeletonPoseSnapshot {
        localAngles = Objects.requireNonNull(localAngles, "localAngles").clone();
        ikTargets = Objects.requireNonNull(ikTargets, "ikTargets").clone();
        springVelocities = Objects.requireNonNull(springVelocities, "springVelocities").clone();
    }

    /**
     * Prüft bitgenaue Gleichheit aller Komponenten (auch {@code NaN} und {@code -0.0} werden unterschieden).
     *
     * @param other Vergleichsobjekt
     * @return {@code true}, wenn alle Werte identische Bits besitzen
     */
    public boolean sameBits(SkeletonPoseSnapshot other) {
        return tick == other.tick
                && sameFloatBits(localAngles, other.localAngles)
                && sameFloatBits(springVelocities, other.springVelocities)
                && ikTargets.length == other.ikTargets.length
                && bitsOfIk(ikTargets, other.ikTargets);
    }

    /**
     * Kodiert die Momentaufnahme in ein Big-Endian-Binärformat.
     *
     * @return kodierte Bytes
     */
    public byte[] encode() {
        ByteBuffer buf = ByteBuffer.allocate(Integer.BYTES + Long.BYTES
                + Integer.BYTES + localAngles.length * Float.BYTES
                + Integer.BYTES + ikTargets.length * (Integer.BYTES + 3 * Float.BYTES)
                + Integer.BYTES + springVelocities.length * Float.BYTES);
        buf.putInt(MAGIC).putLong(tick);
        putFloats(buf, localAngles);
        buf.putInt(ikTargets.length);
        for (IkTarget t : ikTargets) {
            buf.putInt(t.chainId()).putFloat(t.x()).putFloat(t.y()).putFloat(t.weight());
        }
        putFloats(buf, springVelocities);
        return buf.array();
    }

    /**
     * Dekodiert eine mit {@link #encode()} erzeugte Momentaufnahme.
     *
     * @param data kodierte Bytes
     * @return wiederhergestellte Momentaufnahme
     * @throws IllegalArgumentException bei falschem Magic
     */
    public static SkeletonPoseSnapshot decode(byte[] data) {
        ByteBuffer buf = ByteBuffer.wrap(data);
        if (buf.getInt() != MAGIC) {
            throw new IllegalArgumentException("Kein KPS1-Pose-Snapshot");
        }
        long tick = buf.getLong();
        float[] angles = getFloats(buf);
        IkTarget[] targets = new IkTarget[buf.getInt()];
        for (int i = 0; i < targets.length; i++) {
            targets[i] = new IkTarget(buf.getInt(), buf.getFloat(), buf.getFloat(), buf.getFloat());
        }
        float[] springs = getFloats(buf);
        return new SkeletonPoseSnapshot(tick, angles, targets, springs);
    }

    private static void putFloats(ByteBuffer buf, float[] values) {
        buf.putInt(values.length);
        for (float v : values) {
            buf.putFloat(v);
        }
    }

    private static float[] getFloats(ByteBuffer buf) {
        float[] values = new float[buf.getInt()];
        for (int i = 0; i < values.length; i++) {
            values[i] = buf.getFloat();
        }
        return values;
    }

    private static boolean sameFloatBits(float[] a, float[] b) {
        if (a.length != b.length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            if (Float.floatToRawIntBits(a[i]) != Float.floatToRawIntBits(b[i])) {
                return false;
            }
        }
        return true;
    }

    private static boolean bitsOfIk(IkTarget[] a, IkTarget[] b) {
        for (int i = 0; i < a.length; i++) {
            if (a[i].chainId() != b[i].chainId()
                    || Float.floatToRawIntBits(a[i].x()) != Float.floatToRawIntBits(b[i].x())
                    || Float.floatToRawIntBits(a[i].y()) != Float.floatToRawIntBits(b[i].y())
                    || Float.floatToRawIntBits(a[i].weight()) != Float.floatToRawIntBits(b[i].weight())) {
                return false;
            }
        }
        return true;
    }
}
