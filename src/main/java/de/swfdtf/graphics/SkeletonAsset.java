package de.swfdtf.graphics;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Objects;

/**
 * Unveränderliches 3D-Skelett mit fester Bone-Reihenfolge ({@code #4822}, {@code #4827}).
 *
 * <p>Bones sind topologisch sortiert: der Elternindex jedes Bones ist kleiner als sein eigener Index
 * ({@code -1} = Wurzel). Diese Reihenfolge ist zugleich die Spaltenreihenfolge jedes {@link PoseBuffer}s und
 * jedes {@link ClipAsset}s des Skeletts. Gespeichert werden die lokale Bind-Pose (Translation, Quaternion
 * {@code x y z w}, Skalierung) und die inversen Bind-Matrizen (spaltenweise, Modellraum → Bone-Raum) für das
 * Skinning. Serialisierung über {@link #toBytes()}/{@link #fromBytes(byte[])} (Magic {@code KSKL}).</p>
 */
public final class SkeletonAsset {

    private static final int MAGIC = 0x4B534B4C;
    private static final int FORMAT_VERSION = 1;

    private final String name;
    private final String[] boneNames;
    private final int[] parents;
    private final float[] bindLocal;
    private final float[] inverseBind;

    /**
     * Erstellt ein Skelett.
     *
     * @param name Name des Skeletts
     * @param boneNames Bone-Namen in fester Reihenfolge (eindeutig)
     * @param parents Elternindex je Bone ({@code -1} oder kleiner als der eigene Index)
     * @param bindLocal lokale Bind-Pose, {@code 10} Floats je Bone ({@code tx ty tz qx qy qz qw sx sy sz})
     * @param inverseBind inverse Bind-Matrizen ({@code 16} Floats je Bone, spaltenweise) oder {@code null}, um
     *                    sie aus der Bind-Pose zu berechnen
     * @throws IllegalArgumentException bei inkonsistenten Längen, Duplikaten oder ungültiger Topologie
     */
    public SkeletonAsset(String name, String[] boneNames, int[] parents, float[] bindLocal, float[] inverseBind) {
        this.name = Objects.requireNonNull(name, "name");
        int n = boneNames.length;
        if (n == 0 || parents.length != n || bindLocal.length != n * PoseBuffer.FLOATS_PER_BONE) {
            throw new IllegalArgumentException("Inkonsistente Skelettdaten");
        }
        for (int i = 0; i < n; i++) {
            Objects.requireNonNull(boneNames[i], "boneName");
            if (parents[i] < -1 || parents[i] >= i) {
                throw new IllegalArgumentException("Elternindex muss kleiner als der Bone-Index sein: Bone " + i);
            }
            for (int j = 0; j < i; j++) {
                if (boneNames[j].equals(boneNames[i])) {
                    throw new IllegalArgumentException("Doppelter Bone-Name: " + boneNames[i]);
                }
            }
        }
        this.boneNames = boneNames.clone();
        this.parents = parents.clone();
        this.bindLocal = bindLocal.clone();
        if (inverseBind == null) {
            float[] model = new float[n * 16];
            computeModelMatrices(this.bindLocal, 0, model);
            float[] inv = new float[n * 16];
            for (int i = 0; i < n; i++) {
                PoseMath.invertAffine(model, i * 16, inv, i * 16);
            }
            this.inverseBind = inv;
        } else {
            if (inverseBind.length != n * 16) {
                throw new IllegalArgumentException("inverseBind braucht 16 Floats je Bone");
            }
            this.inverseBind = inverseBind.clone();
        }
    }

    /**
     * Liefert den Namen.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Liefert die Bone-Anzahl.
     *
     * @return Anzahl Bones
     */
    public int boneCount() {
        return boneNames.length;
    }

    /**
     * Liefert den Namen eines Bones.
     *
     * @param bone Bone-Index
     * @return Name
     */
    public String boneName(int bone) {
        return boneNames[bone];
    }

    /**
     * Liefert den Elternindex.
     *
     * @param bone Bone-Index
     * @return Elternindex oder {@code -1}
     */
    public int parent(int bone) {
        return parents[bone];
    }

    /**
     * Sucht einen Bone per Namen.
     *
     * @param boneName Name
     * @return Index oder {@code -1}
     */
    public int indexOf(String boneName) {
        for (int i = 0; i < boneNames.length; i++) {
            if (boneNames[i].equals(boneName)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Prüft, ob ein Bone keine Kinder hat (Endeffektor).
     *
     * @param bone Bone-Index
     * @return {@code true} für Blatt-Bones
     */
    public boolean isLeaf(int bone) {
        for (int i = bone + 1; i < parents.length; i++) {
            if (parents[i] == bone) {
                return false;
            }
        }
        return true;
    }

    /**
     * Liefert einen Wert der lokalen Bind-Pose.
     *
     * @param bone Bone-Index
     * @param channel Kanal {@code 0..9} (siehe {@link PoseBuffer})
     * @return Wert
     */
    public float bindValue(int bone, int channel) {
        return bindLocal[bone * PoseBuffer.FLOATS_PER_BONE + channel];
    }

    /**
     * Liefert eine Kopie der lokalen Bind-Pose (10 Floats je Bone).
     *
     * @return Bind-Pose
     */
    public float[] bindLocalPose() {
        return bindLocal.clone();
    }

    /**
     * Liefert eine Kopie der inversen Bind-Matrizen.
     *
     * @return 16 Floats je Bone, spaltenweise
     */
    public float[] inverseBindMatrices() {
        return inverseBind.clone();
    }

    /**
     * Berechnet die Modellraum-Matrizen aus einer AoS-Pose (10 Floats je Bone).
     *
     * @param local lokale Pose
     * @param offset Startindex in {@code local}
     * @param out Ziel, 16 Floats je Bone (spaltenweise)
     */
    public void computeModelMatrices(float[] local, int offset, float[] out) {
        float[] tmp = new float[16];
        for (int i = 0; i < parents.length; i++) {
            int o = offset + i * PoseBuffer.FLOATS_PER_BONE;
            int p = parents[i];
            if (p < 0) {
                PoseMath.composeTrs(local[o], local[o + 1], local[o + 2], local[o + 3], local[o + 4], local[o + 5],
                        local[o + 6], local[o + 7], local[o + 8], local[o + 9], out, i * 16);
            } else {
                PoseMath.composeTrs(local[o], local[o + 1], local[o + 2], local[o + 3], local[o + 4], local[o + 5],
                        local[o + 6], local[o + 7], local[o + 8], local[o + 9], tmp, 0);
                PoseMath.mul(out, p * 16, tmp, 0, out, i * 16);
            }
        }
    }

    /**
     * Berechnet die Modellraum-Matrizen einer Pose aus einem {@link PoseBuffer}.
     *
     * @param pose Pose-Puffer dieses Skeletts
     * @param poseIndex Pose-Index
     * @param out Ziel, 16 Floats je Bone (spaltenweise)
     */
    public void computeModelMatrices(PoseBuffer pose, int poseIndex, float[] out) {
        float[] local = new float[parents.length * PoseBuffer.FLOATS_PER_BONE];
        pose.readPose(poseIndex, local, 0);
        computeModelMatrices(local, 0, out);
    }

    /**
     * Berechnet die Skinning-Matrizen {@code model · inverseBind} einer Pose.
     *
     * @param pose Pose-Puffer dieses Skeletts
     * @param poseIndex Pose-Index
     * @param out Ziel, 16 Floats je Bone (spaltenweise)
     */
    public void computeSkinningMatrices(PoseBuffer pose, int poseIndex, float[] out) {
        float[] model = new float[parents.length * 16];
        computeModelMatrices(pose, poseIndex, model);
        for (int i = 0; i < parents.length; i++) {
            PoseMath.mul(model, i * 16, inverseBind, i * 16, out, i * 16);
        }
    }

    /**
     * Serialisiert das Skelett (Big Endian, Magic {@code KSKL}).
     *
     * @return Bytes
     */
    public byte[] toBytes() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeInt(FORMAT_VERSION);
            out.writeUTF(name);
            out.writeInt(boneNames.length);
            for (int i = 0; i < boneNames.length; i++) {
                out.writeUTF(boneNames[i]);
                out.writeInt(parents[i]);
            }
            for (float v : bindLocal) {
                out.writeFloat(v);
            }
            for (float v : inverseBind) {
                out.writeFloat(v);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Liest ein mit {@link #toBytes()} serialisiertes Skelett.
     *
     * @param data Bytes
     * @return Skelett
     * @throws IllegalArgumentException bei ungültigen Daten
     */
    public static SkeletonAsset fromBytes(byte[] data) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readInt() != MAGIC || in.readInt() != FORMAT_VERSION) {
                throw new IllegalArgumentException("Kein KSKL-Skelett");
            }
            String name = in.readUTF();
            int n = in.readInt();
            String[] names = new String[n];
            int[] parents = new int[n];
            for (int i = 0; i < n; i++) {
                names[i] = in.readUTF();
                parents[i] = in.readInt();
            }
            float[] bind = new float[n * PoseBuffer.FLOATS_PER_BONE];
            for (int i = 0; i < bind.length; i++) {
                bind[i] = in.readFloat();
            }
            float[] inv = new float[n * 16];
            for (int i = 0; i < inv.length; i++) {
                inv[i] = in.readFloat();
            }
            return new SkeletonAsset(name, names, parents, bind, inv);
        } catch (IOException e) {
            throw new IllegalArgumentException("Defekte Skelettdaten", e);
        }
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SkeletonAsset s && name.equals(s.name) && Arrays.equals(boneNames, s.boneNames)
                && Arrays.equals(parents, s.parents) && Arrays.equals(bindLocal, s.bindLocal)
                && Arrays.equals(inverseBind, s.inverseBind);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, Arrays.hashCode(boneNames), Arrays.hashCode(parents), Arrays.hashCode(bindLocal));
    }

    @Override
    public String toString() {
        return "SkeletonAsset[" + name + ", " + boneNames.length + " Bones]";
    }
}
