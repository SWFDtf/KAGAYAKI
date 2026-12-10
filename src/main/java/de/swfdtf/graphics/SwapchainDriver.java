package de.swfdtf.graphics;

import java.util.List;
import java.util.Set;

/**
 * Service-Provider-Schnittstelle zu {@code VK_KHR_swapchain} und {@code VK_KHR_surface} ({@code #4632}).
 *
 * <p>Ein natives Backend bildet die Aufrufe auf {@code vkGetPhysicalDeviceSurface*KHR},
 * {@code vkCreateSwapchainKHR}, {@code vkAcquireNextImageKHR}, {@code vkQueuePresentKHR} und
 * {@code vkDestroySwapchainKHR} ab. Mitgeliefert wird die headless Referenz {@link SimulatedSwapchainDriver}.</p>
 */
public interface SwapchainDriver {

    /** {@code VkPresentModeKHR}. */
    enum PresentMode {
        /** Vertikale Synchronisation, immer verfügbar. */
        FIFO,
        /** Dreifachpufferung ohne Tearing. */
        MAILBOX,
        /** Sofortige Ausgabe, Tearing möglich. */
        IMMEDIATE
    }

    /** {@code VkColorSpaceKHR} (Auswahl). */
    enum ColorSpace {
        /** sRGB, nichtlinear (SDR). */
        SRGB_NONLINEAR,
        /** HDR10 (BT.2020, ST.2084/PQ). */
        HDR10_ST2084,
        /** Erweiterter linearer sRGB-Raum (scRGB, HDR). */
        EXTENDED_SRGB_LINEAR
    }

    /**
     * Surface-Format ({@code VkSurfaceFormatKHR}).
     *
     * @param format     Formatname (z. B. {@code B8G8R8A8_UNORM})
     * @param colorSpace Farbraum
     * @param bytesPerPixel Speicherbedarf je Pixel
     */
    record SurfaceFormat(String format, ColorSpace colorSpace, int bytesPerPixel) {

        /**
         * Gibt an, ob das Format ein HDR-Farbraum ist.
         *
         * @return {@code true} bei HDR10 oder scRGB
         */
        public boolean isHdr() {
            return colorSpace != ColorSpace.SRGB_NONLINEAR;
        }
    }

    /**
     * Surface-Fähigkeiten ({@code VkSurfaceCapabilitiesKHR}).
     *
     * @param currentWidth  aktuelle Breite der Surface (0 bei minimiertem Fenster)
     * @param currentHeight aktuelle Höhe der Surface (0 bei minimiertem Fenster)
     * @param minImageCount kleinste Image-Anzahl
     * @param maxImageCount größte Image-Anzahl
     * @param maxExtent     größte Kantenlänge
     */
    record SurfaceCapabilities(int currentWidth, int currentHeight, int minImageCount, int maxImageCount,
                               int maxExtent) {
    }

    /**
     * Parameter von {@link #createSwapchain} ({@code VkSwapchainCreateInfoKHR}).
     *
     * @param width          Breite
     * @param height         Höhe
     * @param imageCount     Image-Anzahl
     * @param format         Surface-Format
     * @param presentMode    Present-Modus
     * @param oldSwapchain   Vorgänger oder {@code 0}
     */
    record SwapchainCreateInfo(int width, int height, int imageCount, SurfaceFormat format,
                               PresentMode presentMode, long oldSwapchain) {
    }

    /** {@code VkResult}-Teilmenge der Swapchain-Aufrufe. */
    enum Result {
        /** {@code VK_SUCCESS}. */
        SUCCESS,
        /** {@code VK_SUBOPTIMAL_KHR}: nutzbar, aber nicht mehr optimal. */
        SUBOPTIMAL,
        /** {@code VK_ERROR_OUT_OF_DATE_KHR}: neu erzeugen. */
        OUT_OF_DATE,
        /** {@code VK_TIMEOUT}: innerhalb der Frist wurde kein Image frei (z. B. minimiertes Fenster). */
        TIMEOUT
    }

    /**
     * Ergebnis von {@link #acquire}.
     *
     * @param result     Ergebnis
     * @param imageIndex Index des Images (nur bei {@code SUCCESS}/{@code SUBOPTIMAL})
     */
    record Acquired(Result result, int imageIndex) {
    }

    /**
     * Unterstützte Surface-Formate.
     *
     * @return Formate
     */
    List<SurfaceFormat> surfaceFormats();

    /**
     * Unterstützte Present-Modi.
     *
     * @return Modi
     */
    Set<PresentMode> presentModes();

    /**
     * Aktuelle Surface-Fähigkeiten.
     *
     * @return Fähigkeiten
     */
    SurfaceCapabilities capabilities();

    /**
     * Erzeugt eine Swapchain.
     *
     * @param info Parameter
     * @return Swapchain-Handle
     * @throws VulkanDriver.VulkanException bei ungültigem Umfang (z. B. {@code 0×0})
     */
    long createSwapchain(SwapchainCreateInfo info);

    /**
     * Holt das nächste Image ({@code vkAcquireNextImageKHR}).
     *
     * @param swapchain    Swapchain
     * @param timeoutNanos Frist in Nanosekunden ({@link Long#MAX_VALUE} = unendlich, kann hängen)
     * @return Ergebnis
     */
    Acquired acquire(long swapchain, long timeoutNanos);

    /**
     * Zeigt ein Image an ({@code vkQueuePresentKHR}).
     *
     * @param swapchain  Swapchain
     * @param imageIndex Image
     * @return Ergebnis
     */
    Result present(long swapchain, int imageIndex);

    /**
     * Zerstört eine Swapchain samt ihrer Images.
     *
     * @param swapchain Swapchain
     */
    void destroySwapchain(long swapchain);

    /** Wartet, bis das Gerät untätig ist ({@code vkDeviceWaitIdle}). */
    void deviceWaitIdle();
}
