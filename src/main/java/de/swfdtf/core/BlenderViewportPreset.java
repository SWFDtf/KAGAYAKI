package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

/**
 * Viewport-Belegung wie in Blender ({@code #2495}): Mittelklick dreht, {@code Shift+Mittelklick} verschiebt.
 */
public final class BlenderViewportPreset {

    /** Auslösbare Viewport-Aktion. */
    public enum Action {
        /** Keine. */
        NONE,
        /** Kamera umkreisen. */
        ORBIT,
        /** Ansicht verschieben. */
        PAN
    }

    private BlenderViewportPreset() {
    }

    /**
     * Ordnet eine Maustaste zu.
     *
     * @param button GLFW-Maustaste
     * @param mods   GLFW-Modifikatoren
     * @return Aktion
     */
    public static Action resolve(int button, int mods) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            return Action.NONE;
        }
        return (mods & GLFW.GLFW_MOD_SHIFT) != 0 ? Action.PAN : Action.ORBIT;
    }
}
