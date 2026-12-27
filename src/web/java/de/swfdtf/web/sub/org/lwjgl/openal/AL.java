package de.swfdtf.web.sub.org.lwjgl.openal;

/** Siehe LWJGL. */
public final class AL {

    private static ALCapabilities current;

    private AL() {
    }

    /** Siehe LWJGL. */
    public static ALCapabilities createCapabilities(ALCCapabilities device) {
        current = new ALCapabilities();
        return current;
    }

    /** Siehe LWJGL. */
    public static ALCapabilities getCapabilities() {
        return current;
    }
}
