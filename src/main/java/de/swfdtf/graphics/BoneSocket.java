package de.swfdtf.graphics;

import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Benannter Socket mit Offset-Transform an einem Bone ({@code #4850}) für Waffen, Hüte und VFX.
 *
 * <p>Die angehängten Objekte werden über {@link Rig} geführt: {@link Rig#update} wird <em>nach</em> der
 * Animations- und IK-Auswertung eines Frames aufgerufen und berechnet die Socket-Matrizen direkt aus der Pose
 * dieses Frames, ohne Zwischenspeicher aus dem Vorframe.</p>
 *
 * @param name eindeutiger Socket-Name
 * @param bone Name des tragenden Bones
 * @param offset Transform relativ zum Bone (wird kopiert)
 */
public record BoneSocket(String name, String bone, Matrix4f offset) {

    /**
     * Prüft die Werte und kopiert den Offset.
     *
     * @param name eindeutiger Socket-Name
     * @param bone Name des tragenden Bones
     * @param offset Transform relativ zum Bone
     */
    public BoneSocket {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(bone, "bone");
        offset = new Matrix4f(offset);
    }

    /**
     * Liefert den Offset.
     *
     * @return Kopie des Offsets
     */
    @Override
    public Matrix4f offset() {
        return new Matrix4f(offset);
    }

    /**
     * Erzeugt einen Socket, der relativ zu diesem sitzt (z. B. Griff oder Mündung an einer Waffe).
     *
     * @param childName Name des neuen Sockets
     * @param childOffset Transform relativ zu diesem Socket
     * @return neuer Socket am selben Bone
     */
    public BoneSocket child(String childName, Matrix4f childOffset) {
        return new BoneSocket(childName, bone, new Matrix4f(offset).mul(childOffset));
    }

    /**
     * Berechnet die Socket-Matrix im Modellraum.
     *
     * @param skeleton Skelett
     * @param modelMatrices Modellmatrizen der Pose ({@code 16} Floats je Bone)
     * @return {@code Bone-Modellmatrix · Offset}
     * @throws IllegalArgumentException wenn das Skelett den Bone nicht kennt
     */
    public Matrix4f modelMatrix(SkeletonAsset skeleton, float[] modelMatrices) {
        int index = RigPose.require(skeleton, bone);
        return new Matrix4f().set(modelMatrices, index * 16).mul(offset);
    }

    /** Sockets und Attachments eines Charakters. */
    public static final class Rig {

        private final SkeletonAsset skeleton;
        private final Map<String, BoneSocket> sockets = new LinkedHashMap<>();
        private final Map<String, Matrix4f> world = new LinkedHashMap<>();
        private final Map<String, List<Consumer<Matrix4f>>> attachments = new LinkedHashMap<>();
        private final float[] model;

        /**
         * Erstellt ein leeres Rig.
         *
         * @param skeleton Skelett des Charakters
         */
        public Rig(SkeletonAsset skeleton) {
            this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
            this.model = new float[skeleton.boneCount() * 16];
        }

        /**
         * Registriert einen Socket.
         *
         * @param socket Socket
         * @throws IllegalArgumentException bei unbekanntem Bone oder doppeltem Namen
         */
        public void add(BoneSocket socket) {
            RigPose.require(skeleton, socket.bone());
            if (sockets.putIfAbsent(socket.name(), socket) != null) {
                throw new IllegalArgumentException("Doppelter Socket: " + socket.name());
            }
            world.put(socket.name(), new Matrix4f());
            attachments.put(socket.name(), new ArrayList<>());
        }

        /**
         * Hängt ein Objekt an einen Socket.
         *
         * @param socketName Socket
         * @param target erhält bei jedem {@link #update} die Welt-Matrix (Kopie behalten, Instanz wird
         *               wiederverwendet)
         */
        public void attach(String socketName, Consumer<Matrix4f> target) {
            requireSocket(socketName);
            attachments.get(socketName).add(Objects.requireNonNull(target, "target"));
        }

        /**
         * Löst ein Objekt vom Socket.
         *
         * @param socketName Socket
         * @param target zuvor angehängtes Objekt
         * @return {@code true}, wenn es angehängt war
         */
        public boolean detach(String socketName, Consumer<Matrix4f> target) {
            requireSocket(socketName);
            return attachments.get(socketName).remove(target);
        }

        /**
         * Hierarchie-Update nach der Animation: berechnet alle Socket-Matrizen aus der Pose und schiebt sie an die
         * angehängten Objekte.
         *
         * @param pose ausgewertete Pose dieses Frames
         * @param poseIndex Posenindex
         * @param characterWorld Welt-Transform des Charakters
         */
        public void update(PoseBuffer pose, int poseIndex, Matrix4f characterWorld) {
            skeleton.computeModelMatrices(pose, poseIndex, model);
            for (BoneSocket socket : sockets.values()) {
                Matrix4f m = world.get(socket.name());
                m.set(characterWorld).mul(socket.modelMatrix(skeleton, model));
                for (Consumer<Matrix4f> target : attachments.get(socket.name())) {
                    target.accept(m);
                }
            }
        }

        /**
         * Liefert die Welt-Matrix des letzten Updates.
         *
         * @param socketName Socket
         * @return Kopie der Matrix
         */
        public Matrix4f worldMatrix(String socketName) {
            requireSocket(socketName);
            return new Matrix4f(world.get(socketName));
        }

        private void requireSocket(String socketName) {
            if (!sockets.containsKey(socketName)) {
                throw new IllegalArgumentException("Unbekannter Socket: " + socketName);
            }
        }
    }
}
