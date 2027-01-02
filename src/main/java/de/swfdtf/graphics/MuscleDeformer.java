package de.swfdtf.graphics;

import org.joml.Vector3f;

import java.util.Objects;

/**
 * Volumenerhaltende Ellipsoid-Muskel-Simulation mit Kontraktion und optionaler Jiggle-Dynamik ({@code #4920}).
 *
 * <p>Bei Beugung eines Gelenks verkürzt sich die Längsachse (Y) des Muskel-Ellipsoids exakt so, dass sich die
 * Querachsen (X/Z) um den konfigurierten Prozentsatz wölben und das Volumen
 * {@code (4/3) · π · rx · ry · rz} konstant bleibt.</p>
 */
public final class MuscleDeformer {

    /**
     * Beschreibung eines Muskel-Ellipsoids in Ruhe.
     *
     * @param name Muskelname
     * @param restRadiusX Ruhe-Radius X (quer) (&gt; 0)
     * @param restRadiusY Ruhe-Radius Y (längs) (&gt; 0)
     * @param restRadiusZ Ruhe-Radius Z (quer) (&gt; 0)
     * @param maxFlexAngleRad Beugewinkel in Radiant für volle Kontraktion (&gt; 0)
     * @param maxBulgeFraction maximale relative Querwölbung (z. B. {@code 0.25f} für +25 %) (&ge; 0)
     */
    public record MuscleSpec(String name, float restRadiusX, float restRadiusY, float restRadiusZ,
                             float maxFlexAngleRad, float maxBulgeFraction) {
        /**
         * Validiert Name und Abmessungen.
         *
         * @param name Muskelname
         * @param restRadiusX Ruhe-Radius X
         * @param restRadiusY Ruhe-Radius Y
         * @param restRadiusZ Ruhe-Radius Z
         * @param maxFlexAngleRad maximaler Beugewinkel
         * @param maxBulgeFraction maximale Querwölbung
         */
        public MuscleSpec {
            Objects.requireNonNull(name, "name");
            if (name.isBlank() || !(restRadiusX > 0f) || !(restRadiusY > 0f) || !(restRadiusZ > 0f)
                    || !(maxFlexAngleRad > 0f) || !(maxBulgeFraction >= 0f)) {
                throw new IllegalArgumentException("Ungültige MuscleSpec-Parameter");
            }
        }
    }

    /**
     * Momentaner Verformungszustand eines Muskels.
     *
     * @param radiusX aktueller Quer-Radius X
     * @param radiusY aktueller Längs-Radius Y
     * @param radiusZ aktueller Quer-Radius Z
     * @param bulgeFraction aktuelle relative Querwölbung
     * @param volumeRatio Verhältnis {@code aktuellesVolumen / ruheVolumen}
     */
    public record MuscleState(float radiusX, float radiusY, float radiusZ, float bulgeFraction, float volumeRatio) {
    }

    private final MuscleSpec spec;
    private final float stiffness;
    private final float damping;

    private float currentBulge;
    private float bulgeVelocity;

    /**
     * Erzeugt einen Muskel-Deformer mit moderater Jiggle-Dämpfung.
     *
     * @param spec Muskel-Spezifikation
     */
    public MuscleDeformer(MuscleSpec spec) {
        this(spec, 180f, 18f);
    }

    /**
     * Erzeugt einen Muskel-Deformer mit konfigurierbarer Sekundärfeder.
     *
     * @param spec Muskel-Spezifikation
     * @param stiffness Federsteifigkeit (&gt; 0)
     * @param damping Dämpfung (&ge; 0)
     */
    public MuscleDeformer(MuscleSpec spec, float stiffness, float damping) {
        this.spec = Objects.requireNonNull(spec, "spec");
        if (!(stiffness > 0f) || !(damping >= 0f)) {
            throw new IllegalArgumentException("Ungültige Federparameter");
        }
        this.stiffness = stiffness;
        this.damping = damping;
    }

    /**
     * Berechnet den statischen, volumenerhaltenden Zustand für einen gegebenen Beugewinkel.
     *
     * @param flexAngleRad aktueller Gelenk-Beugewinkel in Radiant
     * @return Muskelzustand
     */
    public MuscleState evaluateStatic(float flexAngleRad) {
        float targetBulge = targetBulge(flexAngleRad);
        return buildState(targetBulge);
    }

    /**
     * Aktualisiert den Zustand inklusive gedämpfter Jiggle-Dynamik um {@code dt}.
     *
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     * @param flexAngleRad aktueller Gelenk-Beugewinkel in Radiant
     * @return neuer Muskelzustand
     */
    public MuscleState update(float dt, float flexAngleRad) {
        float target = targetBulge(flexAngleRad);
        if (dt > 0f) {
            float accel = stiffness * (target - currentBulge) - damping * bulgeVelocity;
            bulgeVelocity += accel * dt;
            currentBulge = Math.max(-0.2f, currentBulge + bulgeVelocity * dt);
        }
        return buildState(currentBulge);
    }

    /**
     * Setzt Kontraktion und Jiggle-Geschwindigkeit auf den statischen Zielzustand zurück.
     *
     * @param flexAngleRad Beugewinkel in Radiant
     * @return gesetzter Muskelzustand
     */
    public MuscleState reset(float flexAngleRad) {
        this.currentBulge = targetBulge(flexAngleRad);
        this.bulgeVelocity = 0f;
        return buildState(currentBulge);
    }

    /**
     * Verformt einen Punkt im lokalen Muskelraum entsprechend dem gegebenen Zustand.
     *
     * @param localPoint Punkt im Ruhe-Muskelraum
     * @param state Muskelzustand
     * @param out Zielvektor
     * @return {@code out}
     */
    public Vector3f deformPoint(Vector3f localPoint, MuscleState state, Vector3f out) {
        float sx = state.radiusX() / spec.restRadiusX();
        float sy = state.radiusY() / spec.restRadiusY();
        float sz = state.radiusZ() / spec.restRadiusZ();
        return out.set(localPoint.x * sx, localPoint.y * sy, localPoint.z * sz);
    }

    /**
     * Liefert die Muskel-Spezifikation.
     *
     * @return Spezifikation
     */
    public MuscleSpec spec() {
        return spec;
    }

    private float targetBulge(float flexAngleRad) {
        float t = Math.max(0f, Math.min(1f, flexAngleRad / spec.maxFlexAngleRad()));
        return t * spec.maxBulgeFraction();
    }

    private MuscleState buildState(float bulge) {
        float radialScale = 1f + bulge;
        float lengthScale = 1f / (radialScale * radialScale);
        float rx = spec.restRadiusX() * radialScale;
        float ry = spec.restRadiusY() * lengthScale;
        float rz = spec.restRadiusZ() * radialScale;
        float restVol = spec.restRadiusX() * spec.restRadiusY() * spec.restRadiusZ();
        float curVol = rx * ry * rz;
        return new MuscleState(rx, ry, rz, bulge, curVol / restVol);
    }
}
