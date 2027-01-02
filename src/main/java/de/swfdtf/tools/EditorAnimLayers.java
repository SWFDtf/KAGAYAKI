package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Nicht-destruktive Korrekturebenen über einem Basis-{@link ClipAsset} im Keyframe-Editor ({@code #4977}).
 *
 * <p>Der Original-Clip bleibt jederzeit unverändert. Sichtbare Ebenen mit Gewicht {@code > 0} werden in Reihenfolge
 * auf die Basispose überblendet; das Ausblenden aller Korrekturebenen stellt den Original-Clip bitidentisch
 * wieder her.</p>
 */
public final class EditorAnimLayers {

    /**
     * Einzelne nicht-destruktive Korrekturebene.
     */
    public static final class Layer {
        private final String name;
        private final ClipAsset clip;
        private float weight;
        private boolean visible;

        /**
         * Erzeugt eine sichtbare Korrekturebene.
         *
         * @param name Ebenenname
         * @param clip Korrektur-Clip (gleiche Bone-Anzahl wie Basis-Clip)
         * @param weight Gewicht in {@code [0, 1]}
         * @param visible Sichtbarkeitsflag
         */
        public Layer(String name, ClipAsset clip, float weight, boolean visible) {
            this.name = Objects.requireNonNull(name, "name");
            this.clip = Objects.requireNonNull(clip, "clip");
            setWeight(weight);
            this.visible = visible;
        }

        /**
         * Liefert den Ebenennamen.
         *
         * @return Name
         */
        public String name() {
            return name;
        }

        /**
         * Liefert den zugehörigen Korrektur-Clip.
         *
         * @return Clip
         */
        public ClipAsset clip() {
            return clip;
        }

        /**
         * Liefert das aktuelle Mischgewicht in {@code [0, 1]}.
         *
         * @return Gewicht
         */
        public float weight() {
            return weight;
        }

        /**
         * Setzt das Mischgewicht (geklemmt auf {@code [0, 1]}).
         *
         * @param weight Gewicht
         */
        public void setWeight(float weight) {
            if (!Float.isFinite(weight)) {
                throw new IllegalArgumentException("weight muss endlich sein");
            }
            this.weight = Math.max(0f, Math.min(1f, weight));
        }

        /**
         * Prüft, ob die Ebene sichtbar (aktiv) ist.
         *
         * @return {@code true}, wenn sichtbar
         */
        public boolean isVisible() {
            return visible;
        }

        /**
         * Blendet die Ebene ein oder aus.
         *
         * @param visible Sichtbarkeitsflag
         */
        public void setVisible(boolean visible) {
            this.visible = visible;
        }
    }

    private final ClipAsset baseClip;
    private final List<Layer> layers = new ArrayList<>();

    /**
     * Erzeugt einen Ebenenstapel über dem unveränderlichen Basis-Clip.
     *
     * @param baseClip Original-Clip (z. B. Mocap)
     */
    public EditorAnimLayers(ClipAsset baseClip) {
        this.baseClip = Objects.requireNonNull(baseClip, "baseClip");
    }

    /**
     * Fügt eine neue Korrekturebene oben auf den Stapel an.
     *
     * @param name Ebenenname
     * @param clip Korrektur-Clip (gleiche Bone-Anzahl)
     * @param weight Anfangsgewicht in {@code [0, 1]}
     * @param visible Anfangssichtbarkeit
     * @return angelegte Ebene
     */
    public Layer addLayer(String name, ClipAsset clip, float weight, boolean visible) {
        Objects.requireNonNull(clip, "clip");
        if (clip.boneCount() != baseClip.boneCount()) {
            throw new IllegalArgumentException("Korrektur-Clip hat abweichende Bone-Anzahl");
        }
        Layer layer = new Layer(name, clip, weight, visible);
        layers.add(layer);
        return layer;
    }

    /**
     * Wertet Basis-Clip und alle sichtbaren Korrekturebenen zum Zeitpunkt {@code timeSeconds} aus.
     *
     * @param timeSeconds Zeit in Sekunden
     * @param out Ziel-Pose-Puffer
     * @param poseIndex Ziel-Pose-Index
     * @param scratch Hilfspuffer für aktive Ebenen (gleiche Bone-Anzahl)
     */
    public void evaluate(float timeSeconds, PoseBuffer out, int poseIndex, PoseBuffer scratch) {
        baseClip.sample(timeSeconds, out, poseIndex);
        for (Layer layer : layers) {
            if (!layer.isVisible() || layer.weight() <= 0f) {
                continue;
            }
            layer.clip().sample(timeSeconds, scratch, 0);
            out.blend(out, poseIndex, scratch, 0, layer.weight(), poseIndex);
        }
    }

    /**
     * Liefert den unveränderten Basis-Clip.
     *
     * @return Basis-Clip
     */
    public ClipAsset baseClip() {
        return baseClip;
    }

    /**
     * Liefert alle Korrekturebenen unveränderlich.
     *
     * @return Ebenenliste
     */
    public List<Layer> layers() {
        return Collections.unmodifiableList(layers);
    }
}
