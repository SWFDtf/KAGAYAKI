package org.lwjgl.glfw;

/** Android-Ersatz fuer die gleichnamige LWJGL-Klasse: nur der Name des Controllers (fuer die Tastensymbole). */
public final class GLFW {

    private static volatile String gamepadName;

    private GLFW() {
    }

    /** Vom Host gesetzt, sobald ein Controller Eingaben liefert. */
    public static void setGamepadName(String name) {
        gamepadName = name;
    }

    /** Siehe LWJGL. */
    public static String glfwGetGamepadName(int joystick) {
        return gamepadName;
    }
}
