package de.swfdtf.xr;

import java.util.List;

/**
 * Rendert einen XR-Frame in das erworbene Swapchain-Bild ({@code #6023}).
 */
@FunctionalInterface
public interface XrFrameRenderer {

    /**
     * Rendert beide Augen.
     *
     * @param frameIndex fortlaufender Index gerenderter Frames
     * @param views Augen-Ansichten aus {@code xrLocateViews}
     * @param swapchainImage Index des erworbenen Swapchain-Bildes (Array-Textur mit einer Ebene je Auge)
     */
    void render(long frameIndex, List<XrView> views, int swapchainImage);
}
