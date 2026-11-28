package de.swfdtf.platform;

/**
 * Plattformfamilie eines {@link PlatformServices}-Backends ({@code #5422}).
 */
public enum PlatformKind {
    /** Desktop (Windows, macOS, Linux) mit GLFW-Fenster und blockierender Schleife. */
    DESKTOP,
    /** Browser (WebAssembly/WebGL 2) mit {@code requestAnimationFrame}. */
    WEB,
    /** Android mit {@code Choreographer}. */
    ANDROID,
    /** iOS mit {@code CADisplayLink}. */
    IOS
}
