package de.swfdtf.xr;

/**
 * Stereo-Renderpfade des {@link StereoRenderer} ({@code #6024}).
 */
public enum StereoMode {
    /** Ein Auge, eine Ansicht (Referenz für Draw-Call-Vergleiche). */
    MONO,
    /** {@code OVR_multiview2}: ein Draw-Call rendert beide Ebenen, Matrixwahl über {@code gl_ViewID_OVR}. */
    MULTIVIEW,
    /** Layered-Rendering: ein instanzierter Draw-Call, {@code gl_Layer = gl_InstanceID % 2}. */
    LAYERED,
    /** Naiver Rückfall: jedes Auge einzeln (doppelte Draw-Calls). */
    PER_EYE
}
