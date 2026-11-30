package de.swfdtf.xr;

/**
 * Kennzahlen eines vom {@link StereoRenderer} gerenderten Frames ({@code #6024}).
 *
 * @param mode verwendeter Pfad
 * @param drawCalls ausgelöste Draw-Calls
 * @param passes Renderdurchgänge (Framebuffer-Bindungen)
 * @param viewCount Anzahl Ansichten
 */
public record StereoFrameStats(StereoMode mode, int drawCalls, int passes, int viewCount) {
}
