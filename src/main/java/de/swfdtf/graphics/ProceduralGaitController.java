package de.swfdtf.graphics;

import java.util.List;
import java.util.Objects;

/**
 * Prozedurale Laufbewegung für Mehrbeiner (Spinnen, Hunde, Insekten) ({@code #4861}).
 *
 * <p>Plant Schritte über ein abwechselndes Gangmuster (Phasengruppen), tastet die Bodenhöhe über einen
 * {@link TerrainSampler} (Schritt-Raycast) ab, führt angehobene Beine auf einem Sinus-Bogen über die lokale
 * Geländehöhe (keine Penetration) und richtet Körperhöhe sowie Nick- und Rollwinkel an den Standfüßen aus.</p>
 */
public final class ProceduralGaitController {

    /** Raycast-Abstraktion für die Bodenhöhe an einer horizontalen Weltposition. */
    @FunctionalInterface
    public interface TerrainSampler {
        /**
         * Liefert die Bodenhöhe an {@code (worldX, worldZ)}.
         *
         * @param worldX Welt-X
         * @param worldZ Welt-Z
         * @return Geländehöhe Y in Metern
         */
        float sampleHeight(float worldX, float worldZ);
    }

    /**
     * Beschreibung eines Beins im lokalen Körperraum.
     *
     * @param name Bein-Name
     * @param restOffsetX seitlicher Ruhe-Offset X
     * @param restOffsetZ Längs-Ruhe-Offset Z
     * @param phaseGroup Gangphasen-Gruppe (Beine derselben Gruppe dürfen gleichzeitig schreiten)
     */
    public record LegConfig(String name, float restOffsetX, float restOffsetZ, int phaseGroup) {
        /**
         * Validiert den Bein-Namen.
         *
         * @param name Bein-Name
         * @param restOffsetX Ruhe-Offset X
         * @param restOffsetZ Ruhe-Offset Z
         * @param phaseGroup Gangphasen-Gruppe
         */
        public LegConfig {
            Objects.requireNonNull(name, "name");
        }
    }

    /**
     * Laufzeitzustand eines einzelnen Beins im Weltraum.
     *
     * @param x aktuelle Fuß-X-Position
     * @param y aktuelle Fuß-Y-Position
     * @param z aktuelle Fuß-Z-Position
     * @param stepping {@code true}, solange das Bein in der Luft ist
     * @param stepProgress Fortschritt in {@code [0, 1]}
     */
    public record LegState(float x, float y, float z, boolean stepping, float stepProgress) {
    }

    /**
     * Ausgerichtete Körpertransformation aus den aktuellen Standfüßen.
     *
     * @param heightY Körperhöhe Y
     * @param pitchRad Nickwinkel (um X) in Radiant
     * @param rollRad Rollwinkel (um Z) in Radiant
     */
    public record BodyPose(float heightY, float pitchRad, float rollRad) {
    }

    private final List<LegConfig> configs;
    private final TerrainSampler terrain;
    private final float bodyClearance;
    private final float stepThreshold;
    private final float stepHeight;
    private final float stepDuration;
    private final float predictionTime;

    private final float[] footX;
    private final float[] footY;
    private final float[] footZ;
    private final float[] startX;
    private final float[] startY;
    private final float[] startZ;
    private final float[] targetX;
    private final float[] targetY;
    private final float[] targetZ;
    private final float[] progress;
    private final boolean[] stepping;

    private float bodyHeight;
    private float bodyPitch;
    private float bodyRoll;

    /**
     * Erzeugt einen Controller für ein Mehrbeiner-Rig.
     *
     * @param legs Bein-Konfigurationen (mindestens 2)
     * @param terrain Geländehöhen-Sampler (Schritt-Raycast)
     * @param bodyClearance gewünschte Körperhöhe über den Füßen in Metern (&gt; 0)
     * @param stepThreshold Abstand, ab dem ein Standbein einen Schritt auslöst (&gt; 0)
     * @param stepHeight maximale Schritthöhe über dem Gelände in Metern (&gt; 0)
     * @param stepDuration Dauer eines Schritts in Sekunden (&gt; 0)
     * @param predictionTime Vorhaltezeit für die Landepunkt-Planung in Sekunden (&ge; 0)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public ProceduralGaitController(List<LegConfig> legs, TerrainSampler terrain, float bodyClearance,
                                    float stepThreshold, float stepHeight, float stepDuration, float predictionTime) {
        this.configs = List.copyOf(Objects.requireNonNull(legs, "legs"));
        this.terrain = Objects.requireNonNull(terrain, "terrain");
        if (configs.size() < 2 || !(bodyClearance > 0f) || !(stepThreshold > 0f)
                || !(stepHeight > 0f) || !(stepDuration > 0f) || !(predictionTime >= 0f)) {
            throw new IllegalArgumentException("Ungültige Gait-Parameter");
        }
        this.bodyClearance = bodyClearance;
        this.stepThreshold = stepThreshold;
        this.stepHeight = stepHeight;
        this.stepDuration = stepDuration;
        this.predictionTime = predictionTime;

        int n = configs.size();
        this.footX = new float[n];
        this.footY = new float[n];
        this.footZ = new float[n];
        this.startX = new float[n];
        this.startY = new float[n];
        this.startZ = new float[n];
        this.targetX = new float[n];
        this.targetY = new float[n];
        this.targetZ = new float[n];
        this.progress = new float[n];
        this.stepping = new boolean[n];
    }

    /**
     * Platziert alle Füße initial bodennah unter dem Körper.
     *
     * @param bodyX Körper-X
     * @param bodyZ Körper-Z
     * @param bodyYaw Körper-Yaw in Radiant
     */
    public void reset(float bodyX, float bodyZ, float bodyYaw) {
        float c = (float) Math.cos(bodyYaw);
        float s = (float) Math.sin(bodyYaw);
        for (int i = 0; i < configs.size(); i++) {
            LegConfig leg = configs.get(i);
            float wx = bodyX + c * leg.restOffsetX + s * leg.restOffsetZ;
            float wz = bodyZ - s * leg.restOffsetX + c * leg.restOffsetZ;
            float wy = terrain.sampleHeight(wx, wz);
            footX[i] = wx;
            footY[i] = wy;
            footZ[i] = wz;
            startX[i] = wx;
            startY[i] = wy;
            startZ[i] = wz;
            targetX[i] = wx;
            targetY[i] = wy;
            targetZ[i] = wz;
            progress[i] = 0f;
            stepping[i] = false;
        }
        updateBodyPose(bodyX, bodyZ, bodyYaw);
    }

    /**
     * Aktualisiert Schrittplanung, Fußbögen und Körperneigung für einen Zeitschritt.
     *
     * @param bodyX Körper-X
     * @param bodyZ Körper-Z
     * @param bodyYaw Körper-Yaw in Radiant
     * @param velX Körpergeschwindigkeit X in m/s
     * @param velZ Körpergeschwindigkeit Z in m/s
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     */
    public void update(float bodyX, float bodyZ, float bodyYaw, float velX, float velZ, float dt) {
        float c = (float) Math.cos(bodyYaw);
        float s = (float) Math.sin(bodyYaw);
        int n = configs.size();

        // Laufende Schritte fortschreiben
        for (int i = 0; i < n; i++) {
            if (!stepping[i]) {
                // Standbein bleibt exakt auf dem Gelände
                footY[i] = terrain.sampleHeight(footX[i], footZ[i]);
                continue;
            }
            progress[i] = Math.min(1f, progress[i] + Math.max(0f, dt) / stepDuration);
            float u = progress[i];
            float smooth = u * u * (3f - 2f * u);
            float x = startX[i] + (targetX[i] - startX[i]) * smooth;
            float z = startZ[i] + (targetZ[i] - startZ[i]) * smooth;
            float groundAtFoot = terrain.sampleHeight(x, z);
            float baseLineY = startY[i] + (targetY[i] - startY[i]) * smooth;
            float arc = stepHeight * (float) Math.sin(Math.PI * u);
            footX[i] = x;
            footZ[i] = z;
            footY[i] = Math.max(baseLineY, groundAtFoot) + arc;
            if (u >= 1f) {
                stepping[i] = false;
                footX[i] = targetX[i];
                footZ[i] = targetZ[i];
                footY[i] = terrain.sampleHeight(targetX[i], targetZ[i]);
            }
        }

        // Neue Schritte nur starten, wenn keine fremde Phasengruppe gerade in der Luft ist
        for (int i = 0; i < n; i++) {
            if (stepping[i]) {
                continue;
            }
            LegConfig leg = configs.get(i);
            float dx = bodyX + c * leg.restOffsetX + s * leg.restOffsetZ + velX * predictionTime;
            float dz = bodyZ - s * leg.restOffsetX + c * leg.restOffsetZ + velZ * predictionTime;
            float dist = (float) Math.hypot(dx - footX[i], dz - footZ[i]);
            if (dist >= stepThreshold && !otherGroupStepping(leg.phaseGroup)) {
                startX[i] = footX[i];
                startY[i] = footY[i];
                startZ[i] = footZ[i];
                targetX[i] = dx;
                targetZ[i] = dz;
                targetY[i] = terrain.sampleHeight(dx, dz);
                progress[i] = 0f;
                stepping[i] = true;
            }
        }

        updateBodyPose(bodyX, bodyZ, bodyYaw);
    }

    private boolean otherGroupStepping(int group) {
        for (int i = 0; i < configs.size(); i++) {
            if (stepping[i] && configs.get(i).phaseGroup != group) {
                return true;
            }
        }
        return false;
    }

    private void updateBodyPose(float bodyX, float bodyZ, float bodyYaw) {
        float c = (float) Math.cos(bodyYaw);
        float s = (float) Math.sin(bodyYaw);
        float sumY = 0f;
        float frontY = 0f;
        float backY = 0f;
        float leftY = 0f;
        float rightY = 0f;
        int frontCount = 0;
        int backCount = 0;
        int leftCount = 0;
        int rightCount = 0;
        float frontDist = 0f;
        float backDist = 0f;
        float leftDist = 0f;
        float rightDist = 0f;

        for (int i = 0; i < configs.size(); i++) {
            sumY += footY[i];
            float rx = footX[i] - bodyX;
            float rz = footZ[i] - bodyZ;
            float localX = c * rx - s * rz;
            float localZ = s * rx + c * rz;
            if (localZ >= 0f) {
                frontY += footY[i];
                frontDist += localZ;
                frontCount++;
            } else {
                backY += footY[i];
                backDist += -localZ;
                backCount++;
            }
            if (localX < 0f) {
                leftY += footY[i];
                leftDist += -localX;
                leftCount++;
            } else {
                rightY += footY[i];
                rightDist += localX;
                rightCount++;
            }
        }
        bodyHeight = (sumY / configs.size()) + bodyClearance;
        if (frontCount > 0 && backCount > 0) {
            float spanZ = (frontDist / frontCount) + (backDist / backCount);
            if (spanZ > 1e-4f) {
                bodyPitch = (float) Math.atan2((backY / backCount) - (frontY / frontCount), spanZ);
            }
        }
        if (leftCount > 0 && rightCount > 0) {
            float spanX = (leftDist / leftCount) + (rightDist / rightCount);
            if (spanX > 1e-4f) {
                bodyRoll = (float) Math.atan2((rightY / rightCount) - (leftY / leftCount), spanX);
            }
        }
    }

    /**
     * Liefert die Anzahl der Beine.
     *
     * @return Bein-Anzahl
     */
    public int legCount() {
        return configs.size();
    }

    /**
     * Liefert den aktuellen Zustand eines Beins.
     *
     * @param index Bein-Index
     * @return Fußzustand im Weltraum
     */
    public LegState legState(int index) {
        return new LegState(footX[index], footY[index], footZ[index], stepping[index], progress[index]);
    }

    /**
     * Liefert die aus den Standfüßen berechnete Körperpose.
     *
     * @return Körperhöhe, Nick- und Rollwinkel
     */
    public BodyPose bodyPose() {
        return new BodyPose(bodyHeight, bodyPitch, bodyRoll);
    }
}
