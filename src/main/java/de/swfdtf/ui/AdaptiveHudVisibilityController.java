package de.swfdtf.ui;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Blendet unbenutzte HUD-Elemente bei Inaktivität und in Dialogen auf eine Rest-Deckkraft ab ({@code #1939}).
 *
 * <p>Ein Schadensereignis oder eine zugeordnete Taste blendet nur das betroffene Element in
 * {@value #FADE_IN_SECONDS} s wieder ein.</p>
 */
public final class AdaptiveHudVisibilityController {

    /** Dauer des Einblendens in Sekunden (unter den geforderten 0,12 s auch bei 30 fps). */
    public static final double FADE_IN_SECONDS = 0.1;
    private static final double FADE_OUT_SECONDS = 0.6;

    private static final class Element {
        private final UiNode node;
        private double awake;
        private float alpha;

        Element(UiNode node, float alpha) {
            this.node = node;
            this.alpha = alpha;
        }
    }

    private final Map<String, Element> elements = new LinkedHashMap<>();
    private final Map<Integer, String> keys = new HashMap<>();
    private final float restOpacity;
    private final double idleSeconds;
    private boolean dialogueActive;

    /**
     * Erzeugt den Controller.
     *
     * @param restOpacity Deckkraft im Ruhezustand in {@code [0, 1]}
     * @param idleSeconds Zeit ohne Ereignis bis zum Abblenden
     */
    public AdaptiveHudVisibilityController(float restOpacity, double idleSeconds) {
        if (!(restOpacity >= 0.0f && restOpacity <= 1.0f) || !(idleSeconds >= 0.0)) {
            throw new IllegalArgumentException("restOpacity/idleSeconds: " + restOpacity + "/" + idleSeconds);
        }
        this.restOpacity = restOpacity;
        this.idleSeconds = idleSeconds;
    }

    /**
     * Verwaltet ein Element, zunächst abgeblendet.
     *
     * @param id       Kennung
     * @param node     HUD-Element
     * @param glfwKeys Tasten, die es einblenden
     * @return dieser Controller
     */
    public AdaptiveHudVisibilityController register(String id, UiNode node, int... glfwKeys) {
        elements.put(Objects.requireNonNull(id, "id"), new Element(node, restOpacity));
        node.setAlpha(restOpacity);
        for (int key : glfwKeys) {
            keys.put(key, id);
        }
        return this;
    }

    /**
     * Hängt den Controller an Frame-Schleife und Tastatur.
     *
     * @param manager Screen-Stapel
     * @param screen  HUD-Screen
     * @return dieser Controller
     */
    public AdaptiveHudVisibilityController attach(ScreenManager manager, Screen screen) {
        screen.addAnimator(this::update);
        manager.addKeyObserver(this::keyPressed);
        return this;
    }

    /**
     * Meldet Schaden oder Benutzung.
     *
     * @param id Kennung
     */
    public void notifyDamage(String id) {
        Element element = elements.get(id);
        if (element != null) {
            element.awake = idleSeconds + FADE_IN_SECONDS;
        }
    }

    /**
     * Meldet einen Tastendruck.
     *
     * @param glfwKey Taste
     */
    public void keyPressed(int glfwKey) {
        String id = keys.get(glfwKey);
        if (id != null) {
            notifyDamage(id);
        }
    }

    /**
     * Blendet während Dialogen alles ab, was nicht gerade ein Ereignis hatte.
     *
     * @param active Dialog läuft
     */
    public void setDialogueActive(boolean active) {
        dialogueActive = active;
        if (active) {
            elements.values().forEach(e -> e.awake = 0.0);
        }
    }

    /**
     * Schreitet die Blenden fort.
     *
     * @param dt Sekunden
     */
    public void update(double dt) {
        for (Element e : elements.values()) {
            boolean visible = e.awake > 0.0;
            e.awake = Math.max(0.0, e.awake - dt);
            double step = (1.0 - restOpacity) * dt / (visible ? FADE_IN_SECONDS : FADE_OUT_SECONDS);
            float target = visible ? 1.0f : restOpacity;
            e.alpha = visible ? (float) Math.min(target, e.alpha + step) : (float) Math.max(target, e.alpha - step);
            e.node.setAlpha(e.alpha);
        }
    }

    /**
     * Liefert, ob ein Dialog das HUD abblendet.
     *
     * @return {@code true} im Dialog
     */
    public boolean isDialogueActive() {
        return dialogueActive;
    }
}
