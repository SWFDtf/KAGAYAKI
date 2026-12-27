package de.swfdtf.web.sub.org.lwjgl.openal;

/** Siehe LWJGL. */
public final class ALC {

    private ALC() {
    }

    /** Siehe LWJGL. */
    public static ALCCapabilities createCapabilities(long device) {
        return new ALCCapabilities();
    }
}
