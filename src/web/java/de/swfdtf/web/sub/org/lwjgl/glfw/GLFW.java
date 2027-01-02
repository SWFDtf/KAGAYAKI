package de.swfdtf.web.sub.org.lwjgl.glfw;

/** Ersatz; Gamepad folgt. */
public final class GLFW {

    private GLFW() {
    }

    /** Siehe LWJGL. */
    public static String glfwGetGamepadName(int joystick) {
        return null;
    }

    /** Siehe LWJGL. */
    public static boolean glfwJoystickPresent(int joystick) {
        return false;
    }

    /** Siehe LWJGL. */
    public static void glfwPostEmptyEvent() {
        
    }

    /** Siehe LWJGL. */
    public static void glfwSetClipboardString(long window, CharSequence text) {
        
    }

    public static String glfwGetKeyName(int key, int scancode) {
        return null;
    }
}
