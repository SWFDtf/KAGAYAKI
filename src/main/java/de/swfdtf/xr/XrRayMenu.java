package de.swfdtf.xr;

import de.swfdtf.math.Rect2f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Objects;

/**
 * Strahl-Interaktion für ein Menü im Raum ({@code #6032}).
 *
 * <p>Geräteunabhängig: die Zielpose kommt von Kopf, Controller oder Hand (Strahl entlang der lokalen −Z-Achse),
 * bestätigt wird per Taste (steigende Flanke) oder, falls konfiguriert, durch Verweilen.</p>
 */
public final class XrRayMenu {

    private final XrPose panel;
    private final float widthMeters;
    private final float heightMeters;
    private final XrMenuTarget target;
    private final double dwellSeconds;
    private boolean confirmWasDown = true;
    private boolean latchNext;
    private int latched = -1;
    private int hovered = -1;
    private double dwell;

    /**
     * Erzeugt das Raummenü.
     *
     * @param panel Mitte der Menüfläche; lokale +Z-Achse zeigt zum Spieler
     * @param widthMeters Breite der Fläche in Metern (Höhe folgt dem Seitenverhältnis)
     * @param target Menü
     * @param dwellSeconds Verweildauer zur Bestätigung; {@code 0} schaltet Verweilen ab
     */
    public XrRayMenu(XrPose panel, float widthMeters, XrMenuTarget target, double dwellSeconds) {
        this.panel = Objects.requireNonNull(panel, "panel");
        this.target = Objects.requireNonNull(target, "target");
        this.widthMeters = widthMeters;
        this.heightMeters = widthMeters * target.surface().height() / target.surface().width();
        this.dwellSeconds = dwellSeconds;
    }

    /**
     * Verarbeitet einen Frame.
     *
     * @param aim Zielpose
     * @param confirm Bestätigungstaste gedrückt
     * @param seconds Frame-Dauer
     * @return bestätigter Eintrag oder {@code -1}
     */
    public int update(XrPose aim, boolean confirm, double seconds) {
        List<Rect2f> items = target.items();
        int hit = hitTest(aim, items);
        if (hit != hovered) {
            hovered = hit;
            dwell = 0;
        }
        if (latchNext) {
            latched = hit;
            latchNext = false;
            dwell = 0;
        } else if (hit != latched) {
            latched = -1;
        }
        target.highlight(hit);
        boolean pressed = confirm && !confirmWasDown;
        confirmWasDown = confirm;
        if (hit < 0) {
            return -1;
        }
        dwell += seconds;
        boolean dwelled = dwellSeconds > 0 && hit != latched && dwell >= dwellSeconds;
        if ((pressed || dwelled) && target.activate(hit)) {
            // Nach dem Auslösen kann ein neues Menü unter dem Strahl liegen: erst wegbewegen, dann erneut verweilen.
            latchNext = true;
            return hit;
        }
        return -1;
    }

    /**
     * Aktuell hervorgehobener Eintrag.
     *
     * @return Index oder {@code -1}
     */
    public int hovered() {
        return hovered;
    }

    private int hitTest(XrPose aim, List<Rect2f> items) {
        Quaternionf toPanel = new Quaternionf(panel.qx(), panel.qy(), panel.qz(), panel.qw()).conjugate();
        Vector3f origin = toPanel.transform(new Vector3f(aim.px() - panel.px(), aim.py() - panel.py(),
                aim.pz() - panel.pz()));
        Vector3f direction = new Quaternionf(aim.qx(), aim.qy(), aim.qz(), aim.qw())
                .transform(new Vector3f(0, 0, -1));
        toPanel.transform(direction);
        // Nur von vorn und in Strahlrichtung.
        if (!(origin.z > 0 && direction.z < -1e-6f)) {
            return -1;
        }
        float t = -origin.z / direction.z;
        float u = (origin.x + t * direction.x) / widthMeters + 0.5f;
        float v = 0.5f - (origin.y + t * direction.y) / heightMeters;
        float x = u * target.surface().width();
        float y = v * target.surface().height();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }
}
