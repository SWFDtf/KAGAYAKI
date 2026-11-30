package de.swfdtf.xr;

import java.util.Objects;

/**
 * Augen-Ansicht nach OpenXR {@code XrView} ({@code #6023}, {@code #6024}).
 *
 * @param pose Augenpose im Referenzraum
 * @param fov Sichtfeld des Auges
 */
public record XrView(XrPose pose, XrFov fov) {

    /**
     * Prüft die Komponenten.
     *
     * @param pose Augenpose
     * @param fov Sichtfeld
     */
    public XrView {
        Objects.requireNonNull(pose, "pose");
        Objects.requireNonNull(fov, "fov");
    }
}
