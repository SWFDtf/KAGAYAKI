package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Shape-Matching-Partikelcluster für sekundäre Weichteil-Schwingungen (Fleisch-Jiggle) ({@code #4921}).
 *
 * <p>Jedes Partikel folgt seinem gedrehten und verschobenen Ruhe-Offset über ein gedämpftes Feder-Dämpfer-System.
 * Die Eigenfrequenz wird aus der konfigurierten Abklingzeit ({@code settlingTimeSeconds}) und dem Lehr'schen
 * Dämpfungsmaß ({@code dampingRatio}) so bestimmt, dass die Schwingungsamplitude nach einem Stopp innerhalb der
 * Dämpfungszeit unter 2 % der Maximalauslenkung abklingt.</p>
 */
public final class SoftTissueJiggle {

    private static final float DECAY_FACTOR = 4.2f;

    private final Vector3f[] restOffsets;
    private final Vector3f[] positions;
    private final Vector3f[] velocities;
    private final float settlingTimeSeconds;
    private final float dampingRatio;
    private final float stiffness;
    private final float damping;

    /**
     * Erzeugt einen Weichteil-Cluster mit Dämpfungsmaß {@code 0.65}.
     *
     * @param restOffsets lokale Ruhe-Offsets der Partikel relativ zum Anker-Bone (mindestens eines)
     * @param settlingTimeSeconds konfigurierte Abklingzeit in Sekunden (&gt; 0)
     */
    public SoftTissueJiggle(Vector3f[] restOffsets, float settlingTimeSeconds) {
        this(restOffsets, settlingTimeSeconds, 0.65f);
    }

    /**
     * Erzeugt einen Weichteil-Cluster mit wählbarem Dämpfungsmaß.
     *
     * @param restOffsets lokale Ruhe-Offsets relativ zum Anker-Bone (mindestens eines)
     * @param settlingTimeSeconds Abklingzeit bis &lt; 2 % Restamplitude in Sekunden (&gt; 0)
     * @param dampingRatio Lehr'sches Dämpfungsmaß in {@code (0, 1]}
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public SoftTissueJiggle(Vector3f[] restOffsets, float settlingTimeSeconds, float dampingRatio) {
        Objects.requireNonNull(restOffsets, "restOffsets");
        if (restOffsets.length == 0 || !(settlingTimeSeconds > 0f)
                || !(dampingRatio > 0f && dampingRatio <= 1f)) {
            throw new IllegalArgumentException("Ungültige SoftTissueJiggle-Parameter");
        }
        this.restOffsets = new Vector3f[restOffsets.length];
        this.positions = new Vector3f[restOffsets.length];
        this.velocities = new Vector3f[restOffsets.length];
        for (int i = 0; i < restOffsets.length; i++) {
            this.restOffsets[i] = new Vector3f(restOffsets[i]);
            this.positions[i] = new Vector3f(restOffsets[i]);
            this.velocities[i] = new Vector3f();
        }
        this.settlingTimeSeconds = settlingTimeSeconds;
        this.dampingRatio = dampingRatio;
        float omega = DECAY_FACTOR / (dampingRatio * settlingTimeSeconds);
        this.stiffness = omega * omega;
        this.damping = 2f * dampingRatio * omega;
    }

    /**
     * Setzt alle Partikel exakt auf ihre Ruhelage am angegebenen Anker zurück.
     *
     * @param anchorPos Ankerposition
     * @param anchorRot Ankerrotation
     */
    public void reset(Vector3f anchorPos, Quaternionf anchorRot) {
        for (int i = 0; i < restOffsets.length; i++) {
            anchorRot.transform(restOffsets[i], positions[i]).add(anchorPos);
            velocities[i].zero();
        }
    }

    /**
     * Simuliert einen Zeitschritt mit internen Substeps (stabil auch bei steifer Feder).
     *
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     * @param anchorPos aktuelle Ankerposition
     * @param anchorRot aktuelle Ankerrotation
     */
    public void update(float dt, Vector3f anchorPos, Quaternionf anchorRot) {
        if (!(dt > 0f)) {
            return;
        }
        int substeps = Math.max(1, (int) Math.ceil(dt / (1f / 240f)));
        float h = dt / substeps;
        Vector3f target = new Vector3f();
        for (int s = 0; s < substeps; s++) {
            for (int i = 0; i < restOffsets.length; i++) {
                anchorRot.transform(restOffsets[i], target).add(anchorPos);
                Vector3f p = positions[i];
                Vector3f v = velocities[i];
                // Semi-implizites Euler (stabil für große omega bei kleinem Substep)
                float ax = stiffness * (target.x - p.x) - damping * v.x;
                float ay = stiffness * (target.y - p.y) - damping * v.y;
                float az = stiffness * (target.z - p.z) - damping * v.z;
                v.add(ax * h, ay * h, az * h);
                p.add(v.x * h, v.y * h, v.z * h);
            }
        }
    }

    /**
     * Liefert die maximale Abweichung eines Partikels von seinem aktuellen Zielpunkt (Ruheform).
     *
     * @param anchorPos Ankerposition
     * @param anchorRot Ankerrotation
     * @return maximale Verschiebung in Metern
     */
    public float maxDisplacement(Vector3f anchorPos, Quaternionf anchorRot) {
        Vector3f target = new Vector3f();
        float max = 0f;
        for (int i = 0; i < restOffsets.length; i++) {
            anchorRot.transform(restOffsets[i], target).add(anchorPos);
            max = Math.max(max, positions[i].distance(target));
        }
        return max;
    }

    /**
     * Liefert eine Kopie der aktuellen Position eines Partikels.
     *
     * @param index Partikelindex
     * @return Weltposition
     */
    public Vector3f particlePosition(int index) {
        return new Vector3f(positions[index]);
    }

    /**
     * Liefert die Anzahl der Partikel im Cluster.
     *
     * @return Partikelanzahl
     */
    public int particleCount() {
        return positions.length;
    }

    /**
     * Liefert die konfigurierte Abklingzeit in Sekunden.
     *
     * @return Sekunden
     */
    public float settlingTimeSeconds() {
        return settlingTimeSeconds;
    }

    /**
     * Liefert das konfigurierte Dämpfungsmaß.
     *
     * @return Dämpfungsmaß in {@code (0, 1]}
     */
    public float dampingRatio() {
        return dampingRatio;
    }
}
