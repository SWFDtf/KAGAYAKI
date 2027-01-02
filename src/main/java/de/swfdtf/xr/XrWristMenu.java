package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Objects;

/**
 * Handgelenk-Menüpanel für Schnellmenü und Lesefortschritt ({@code #6066}).
 *
 * <p>Das Panel blendet sich mit Hysterese ein, sobald die Innenseite des Handgelenks (lokale {@code +Y}-Achse)
 * zum Kopf zeigt, und blendet sich beim Wegdrehen weich wieder aus.</p>
 */
public final class XrWristMenu {

    /**
     * Eintrag im Schnellmenü am Handgelenk.
     *
     * @param id    Befehlskennung
     * @param label Beschriftung
     */
    public record Action(String id, String label) {

        /**
         * Prüft den Menüeintrag.
         *
         * @param id    Befehlskennung (nicht leer)
         * @param label Beschriftung (nicht leer)
         */
        public Action {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(label, "label");
            if (id.isBlank() || label.isBlank()) {
                throw new IllegalArgumentException("Aktion und Beschriftung dürfen nicht leer sein");
            }
        }
    }

    /**
     * Momentaufnahme des Handgelenk-Menüpanels.
     *
     * @param visible         ob das Panel aktuell aktiv eingeblendet ist
     * @param opacity         Deckkraft im Bereich {@code 0..1}
     * @param panelPose       Weltpose des Panels über dem Handgelenk
     * @param readingProgress Lesefortschritt im Bereich {@code 0..1}
     * @param actions         verfügbare Schnellmenü-Einträge
     */
    public record State(boolean visible, float opacity, XrPose panelPose,
                        float readingProgress, List<Action> actions) {
    }

    private final float showAngleDegrees;
    private final float hideAngleDegrees;
    private final float fadeSeconds;
    private final float panelOffsetMeters;
    private final List<Action> actions;

    private boolean visible;
    private float opacity;
    private float readingProgress;

    /**
     * Erzeugt das Handgelenk-Menüpanel.
     *
     * @param showAngleDegrees  Einschaltwinkel zwischen Handgelenknormale und Blickvektor in Grad
     * @param hideAngleDegrees  Ausschaltwinkel (größer als Einschaltwinkel für Hysterese) in Grad
     * @param fadeSeconds       Ein-/Ausblenddauer in Sekunden (&gt; 0)
     * @param panelOffsetMeters Abstand des Panels über dem Handgelenk in Metern (&ge; 0)
     * @param actions           Einträge des Schnellmenüs
     * @throws IllegalArgumentException bei ungültigen Winkeln oder Zeiten
     */
    public XrWristMenu(float showAngleDegrees, float hideAngleDegrees, float fadeSeconds,
                       float panelOffsetMeters, List<Action> actions) {
        if (!(showAngleDegrees > 0.0f && showAngleDegrees < hideAngleDegrees && hideAngleDegrees < 180.0f)) {
            throw new IllegalArgumentException("Es muss 0 < showAngle < hideAngle < 180 gelten");
        }
        if (!(fadeSeconds > 0.0f) || !(panelOffsetMeters >= 0.0f)) {
            throw new IllegalArgumentException("Ungültige Blenddauer oder Panel-Abstand");
        }
        this.showAngleDegrees = showAngleDegrees;
        this.hideAngleDegrees = hideAngleDegrees;
        this.fadeSeconds = fadeSeconds;
        this.panelOffsetMeters = panelOffsetMeters;
        this.actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
    }

    /**
     * Aktualisiert den angezeigten Lesefortschritt (wird auf {@code 0..1} begrenzt).
     *
     * @param progress Fortschritt
     * @throws IllegalArgumentException bei {@code NaN}
     */
    public void setReadingProgress(float progress) {
        if (Float.isNaN(progress)) {
            throw new IllegalArgumentException("Lesefortschritt darf nicht NaN sein");
        }
        this.readingProgress = Math.clamp(progress, 0.0f, 1.0f);
    }

    /**
     * Aktualisiert Sichtbarkeit, Deckkraft und Weltpose des Panels anhand von Handgelenk- und Kopfpose.
     *
     * @param wristPose Pose des Handgelenks (lokale {@code +Y}-Achse = Panel-Normale)
     * @param headPose  aktuelle Kopfpose
     * @param seconds   Frame-Dauer in Sekunden (&gt; 0)
     * @return neuer Panel-Zustand
     */
    public State update(XrPose wristPose, XrPose headPose, float seconds) {
        Objects.requireNonNull(wristPose, "wristPose");
        Objects.requireNonNull(headPose, "headPose");
        if (!(seconds > 0.0f) || !Float.isFinite(seconds)) {
            throw new IllegalArgumentException("Frame-Dauer muss positiv und endlich sein");
        }
        Quaternionf wristRot = new Quaternionf(
                wristPose.qx(), wristPose.qy(), wristPose.qz(), wristPose.qw());
        Vector3f panelNormal = wristRot.transform(new Vector3f(0.0f, 1.0f, 0.0f)).normalize();
        Vector3f toHead = new Vector3f(
                headPose.px() - wristPose.px(),
                headPose.py() - wristPose.py(),
                headPose.pz() - wristPose.pz());
        float angleDeg = 180.0f;
        if (toHead.lengthSquared() > 1e-6f) {
            toHead.normalize();
            float dot = Math.clamp(panelNormal.dot(toHead), -1.0f, 1.0f);
            angleDeg = (float) Math.toDegrees(Math.acos(dot));
        }

        if (!visible && angleDeg <= showAngleDegrees) {
            visible = true;
        } else if (visible && angleDeg >= hideAngleDegrees) {
            visible = false;
        }

        float step = seconds / fadeSeconds;
        if (visible) {
            opacity = Math.min(1.0f, opacity + step);
        } else {
            opacity = Math.max(0.0f, opacity - step);
        }

        Vector3f panelPos = new Vector3f(wristPose.px(), wristPose.py(), wristPose.pz())
                .fma(panelOffsetMeters, panelNormal);
        XrPose panelPose = new XrPose(
                panelPos.x, panelPos.y, panelPos.z,
                wristPose.qx(), wristPose.qy(), wristPose.qz(), wristPose.qw());
        return new State(visible, opacity, panelPose, readingProgress, actions);
    }

    /**
     * Gibt an, ob das Panel aktuell eingeblendet ist.
     *
     * @return {@code true} wenn sichtbar
     */
    public boolean isVisible() {
        return visible;
    }

    /**
     * Aktuelle Deckkraft im Bereich {@code 0..1}.
     *
     * @return Deckkraft
     */
    public float opacity() {
        return opacity;
    }

    /**
     * Aktueller Lesefortschritt im Bereich {@code 0..1}.
     *
     * @return Lesefortschritt
     */
    public float readingProgress() {
        return readingProgress;
    }

    /**
     * Konfigurierte Schnellmenü-Aktionen.
     *
     * @return unveränderliche Aktionsliste
     */
    public List<Action> actions() {
        return actions;
    }
}
