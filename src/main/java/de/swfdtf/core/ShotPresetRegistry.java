package de.swfdtf.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Registry benannter Kamera-Schuss-Vorlagen für Regie-Skripte ({@code #1756}).
 *
 * <p>Eine {@link ShotTemplate} beschreibt einen Schuss relativ zum Körper eines Akteurs: Abstand hinter und seitlich
 * neben dem Körper-Forward, Höhe relativ zur Augenhöhe sowie Blickwinkel. {@link #bind(String, ActorPose)} löst die
 * Vorlage gegen eine konkrete Akteurspose auf. Wechselt der Akteur, bleibt der relative Schusswinkel identisch;
 * {@link #bodyFrame(ActorPose, ShotPose)} liefert die körperbezogenen Kennwerte zur Prüfung.
 *
 * <p>Konvention: Forward {@code (sin yaw, 0, cos yaw)}, Rechts {@code (cos yaw, 0, -sin yaw)}, Y ist oben.
 * Trigonometrie läuft über {@link DeterministicMath}, damit die Ergebnisse plattformübergreifend identisch sind.
 */
public final class ShotPresetRegistry {

    private final Map<String, ShotTemplate> templates = new LinkedHashMap<>();

    /**
     * Körperbezogene Pose eines Akteurs: Fußpunkt, Blickrichtung (Yaw in Radiant) und Augenhöhe in Metern.
     *
     * @param x          Weltposition X des Fußpunkts
     * @param y          Weltposition Y des Fußpunkts
     * @param z          Weltposition Z des Fußpunkts
     * @param yawRadians Blickrichtung um Y in Radiant
     * @param eyeHeight  Augenhöhe über dem Fußpunkt in Metern
     */
    public record ActorPose(double x, double y, double z, double yawRadians, double eyeHeight) {

        /**
         * Validiert, dass alle Werte endlich sind und die Augenhöhe nicht negativ ist.
         *
         * @throws IllegalArgumentException bei nicht-endlichen Werten oder negativer Augenhöhe
         */
        public ActorPose {
            requireFinite(x, "x");
            requireFinite(y, "y");
            requireFinite(z, "z");
            requireFinite(yawRadians, "yawRadians");
            requireFinite(eyeHeight, "eyeHeight");
            if (eyeHeight < 0.0) {
                throw new IllegalArgumentException("eyeHeight muss >= 0 sein");
            }
        }
    }

    /**
     * Schuss-Vorlage relativ zum Körper.
     *
     * @param name                 eindeutiger Vorlagenname, z. B. {@code over_shoulder_left}
     * @param behindMeters         Abstand hinter dem Körper entlang der Forward-Achse (positiv = dahinter)
     * @param sideMeters           seitlicher Versatz (positiv = rechts vom Körper)
     * @param heightOffsetMeters   Höhe relativ zur Augenhöhe (negativ = unterhalb der Augen)
     * @param yawOffsetRadians     Blickwinkel-Abweichung relativ zur Körper-Blickrichtung
     * @param pitchRadians         Neigung (positiv = nach oben)
     * @param rollRadians          Kipp-Winkel um die Blickachse (Dutch-Tilt)
     */
    public record ShotTemplate(String name, double behindMeters, double sideMeters, double heightOffsetMeters,
                               double yawOffsetRadians, double pitchRadians, double rollRadians) {

        /**
         * Validiert Namen und Zahlenwerte.
         *
         * @throws IllegalArgumentException bei leerem Namen oder nicht-endlichen Zahlen
         */
        public ShotTemplate {
            Objects.requireNonNull(name, "name");
            if (name.isBlank()) {
                throw new IllegalArgumentException("Vorlagenname darf nicht leer sein");
            }
            requireFinite(behindMeters, "behindMeters");
            requireFinite(sideMeters, "sideMeters");
            requireFinite(heightOffsetMeters, "heightOffsetMeters");
            requireFinite(yawOffsetRadians, "yawOffsetRadians");
            requireFinite(pitchRadians, "pitchRadians");
            requireFinite(rollRadians, "rollRadians");
        }
    }

    /**
     * Aufgelöste Kamerapose in Weltkoordinaten.
     *
     * @param x     Weltposition X
     * @param y     Weltposition Y (oben)
     * @param z     Weltposition Z
     * @param yaw   Blickrichtung um Y in Radiant
     * @param pitch Neigung in Radiant
     * @param roll  Kipp-Winkel in Radiant
     */
    public record ShotPose(double x, double y, double z, double yaw, double pitch, double roll) {
    }

    /**
     * Körperbezogene Kennwerte eines Schusses, unabhängig von der Weltposition des Akteurs.
     *
     * @param forwardMeters   Abstand entlang der Körper-Forward-Achse (negativ = hinter dem Körper)
     * @param sideMeters      seitlicher Versatz nach rechts
     * @param heightAboveEye  Höhe der Kamera relativ zur Augenhöhe
     * @param relativeYaw     Blickwinkel relativ zur Körper-Blickrichtung, normalisiert auf {@code (-pi, pi]}
     * @param pitch           Neigung in Radiant
     * @param roll            Kipp-Winkel in Radiant
     */
    public record BodyFrameShot(double forwardMeters, double sideMeters, double heightAboveEye,
                                double relativeYaw, double pitch, double roll) {
    }

    /** Erzeugt eine leere Registry. */
    public ShotPresetRegistry() {
    }

    /**
     * Erzeugt eine Registry mit den drei Standard-Vorlagen {@code over_shoulder_left}, {@code low_angle_hero} und
     * {@code dutch_tension}.
     *
     * @return vorbelegte Registry
     */
    public static ShotPresetRegistry withDefaults() {
        ShotPresetRegistry registry = new ShotPresetRegistry();
        registry.register(new ShotTemplate("over_shoulder_left", 1.1, -0.35, -0.1, 0.0, 0.0, 0.0));
        registry.register(new ShotTemplate("low_angle_hero", 2.5, 0.0, -1.0, 0.0, 0.35, 0.0));
        registry.register(new ShotTemplate("dutch_tension", 2.0, 0.5, 0.0, 0.0, 0.0, 0.2));
        return registry;
    }

    /**
     * Registriert eine Vorlage.
     *
     * @param template Vorlage
     * @throws IllegalArgumentException wenn der Name bereits vergeben ist
     */
    public void register(ShotTemplate template) {
        Objects.requireNonNull(template, "template");
        if (templates.putIfAbsent(template.name(), template) != null) {
            throw new IllegalArgumentException("Schuss-Vorlage bereits registriert: " + template.name());
        }
    }

    /**
     * Sucht eine Vorlage anhand des Namens.
     *
     * @param name Vorlagenname
     * @return Vorlage, falls vorhanden
     */
    public Optional<ShotTemplate> find(String name) {
        return Optional.ofNullable(templates.get(name));
    }

    /**
     * Liefert die Namen aller registrierten Vorlagen in Registrierungsreihenfolge.
     *
     * @return unveränderliche Namensmenge
     */
    public Set<String> names() {
        return Collections.unmodifiableSet(templates.keySet());
    }

    /**
     * Löst eine Vorlage gegen die aktuelle Pose eines Akteurs in eine Weltpose auf.
     *
     * @param name  Vorlagenname
     * @param actor Akteurspose
     * @return Kamerapose in Weltkoordinaten
     * @throws IllegalArgumentException wenn die Vorlage unbekannt ist
     */
    public ShotPose bind(String name, ActorPose actor) {
        ShotTemplate template = find(name)
                .orElseThrow(() -> new IllegalArgumentException("Unbekannte Schuss-Vorlage: " + name));
        Objects.requireNonNull(actor, "actor");
        double sinYaw = DeterministicMath.sin(actor.yawRadians());
        double cosYaw = DeterministicMath.cos(actor.yawRadians());
        // Forward = (sin, 0, cos), Rechts = (cos, 0, -sin)
        double x = actor.x() - sinYaw * template.behindMeters() + cosYaw * template.sideMeters();
        double z = actor.z() - cosYaw * template.behindMeters() - sinYaw * template.sideMeters();
        double y = actor.y() + actor.eyeHeight() + template.heightOffsetMeters();
        double yaw = actor.yawRadians() + template.yawOffsetRadians();
        return new ShotPose(x, y, z, yaw, template.pitchRadians(), template.rollRadians());
    }

    /**
     * Berechnet die körperbezogenen Kennwerte einer Kamerapose relativ zu einem Akteur.
     *
     * @param actor  Akteurspose
     * @param camera Kamerapose in Weltkoordinaten
     * @return körperbezogene Kennwerte
     */
    public static BodyFrameShot bodyFrame(ActorPose actor, ShotPose camera) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(camera, "camera");
        double dx = camera.x() - actor.x();
        double dz = camera.z() - actor.z();
        double sinYaw = DeterministicMath.sin(actor.yawRadians());
        double cosYaw = DeterministicMath.cos(actor.yawRadians());
        double forward = dx * sinYaw + dz * cosYaw;
        double side = dx * cosYaw - dz * sinYaw;
        double heightAboveEye = camera.y() - (actor.y() + actor.eyeHeight());
        double relativeYaw = normalizeAngle(camera.yaw() - actor.yawRadians());
        return new BodyFrameShot(forward, side, heightAboveEye, relativeYaw, camera.pitch(), camera.roll());
    }

    private static double normalizeAngle(double angle) {
        double twoPi = 2.0 * Math.PI;
        return angle - twoPi * Math.floor((angle + Math.PI) / twoPi);
    }

    private static void requireFinite(double value, String field) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(field + " muss endlich sein");
        }
    }
}
