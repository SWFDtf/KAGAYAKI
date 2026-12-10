package de.swfdtf.graphics;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Headless Referenz-Implementierung von {@link SwapchainDriver} ({@code #4632}).
 *
 * <p>Bildet die für einen Resize-Sturm relevanten Treiberregeln nach: Die Surface hat eine veränderliche
 * Fenstergröße ({@link #setSurfaceExtent}); eine Swapchain mit abweichender Größe liefert beim Acquire/Present
 * {@code OUT_OF_DATE}, bei {@link #setSuboptimalOnPresent} {@code SUBOPTIMAL}; {@code 0×0} ist beim Erzeugen
 * ungültig, und ein Acquire mit unendlichem Timeout auf einer minimierten Surface würde für immer blockieren — das
 * Referenzgerät wirft dafür {@link IllegalStateException}, statt zu hängen; mit endlicher Frist meldet es
 * {@code TIMEOUT}. Gebucht werden lebende Swapchains,
 * Images und deren Bytes.</p>
 */
public final class SimulatedSwapchainDriver implements SwapchainDriver {

    private record Chain(int width, int height, int imageCount, long bytes) {
    }

    private final List<SurfaceFormat> formats;
    private final Set<PresentMode> modes;
    private final Map<Long, Chain> chains = new HashMap<>();
    private int surfaceWidth;
    private int surfaceHeight;
    private long nextHandle = 0x3000;
    private int nextImage;
    private int created;
    private int destroyed;
    private long liveBytes;
    private long peakBytes;
    private boolean suboptimalOnPresent;
    private int timeouts;

    /**
     * Erzeugt eine Surface.
     *
     * @param formats unterstützte Formate
     * @param modes   unterstützte Present-Modi
     * @param width   Anfangsbreite
     * @param height  Anfangshöhe
     */
    public SimulatedSwapchainDriver(List<SurfaceFormat> formats, Set<PresentMode> modes, int width, int height) {
        this.formats = List.copyOf(formats);
        this.modes = EnumSet.copyOf(modes);
        this.surfaceWidth = width;
        this.surfaceHeight = height;
    }

    /**
     * Typische Desktop-Surface mit SDR, HDR10, scRGB und allen drei Present-Modi.
     *
     * @param width  Anfangsbreite
     * @param height Anfangshöhe
     * @return Treiber
     */
    public static SimulatedSwapchainDriver desktop(int width, int height) {
        return new SimulatedSwapchainDriver(List.of(
                new SurfaceFormat("B8G8R8A8_UNORM", ColorSpace.SRGB_NONLINEAR, 4),
                new SurfaceFormat("A2B10G10R10_UNORM_PACK32", ColorSpace.HDR10_ST2084, 4),
                new SurfaceFormat("R16G16B16A16_SFLOAT", ColorSpace.EXTENDED_SRGB_LINEAR, 8)),
                EnumSet.allOf(PresentMode.class), width, height);
    }

    /**
     * Setzt die Fenstergröße der Surface (Fenstersystem). {@code 0×0} entspricht einem minimierten Fenster.
     *
     * @param width  Breite
     * @param height Höhe
     */
    public synchronized void setSurfaceExtent(int width, int height) {
        this.surfaceWidth = width;
        this.surfaceHeight = height;
    }

    /**
     * Legt fest, dass {@link #present} {@code SUBOPTIMAL} statt {@code SUCCESS} meldet.
     *
     * @param value {@code true} für {@code SUBOPTIMAL}
     */
    public synchronized void setSuboptimalOnPresent(boolean value) {
        this.suboptimalOnPresent = value;
    }

    @Override
    public synchronized List<SurfaceFormat> surfaceFormats() {
        return formats;
    }

    @Override
    public synchronized Set<PresentMode> presentModes() {
        return EnumSet.copyOf(modes);
    }

    @Override
    public synchronized SurfaceCapabilities capabilities() {
        return new SurfaceCapabilities(surfaceWidth, surfaceHeight, 2, 8, 16384);
    }

    @Override
    public synchronized long createSwapchain(SwapchainCreateInfo info) {
        if (info.width() < 1 || info.height() < 1) {
            throw new VulkanDriver.VulkanException("VUID-VkSwapchainCreateInfoKHR-imageExtent-01689: "
                    + info.width() + "x" + info.height());
        }
        if (info.imageCount() < 2 || info.imageCount() > 8) {
            throw new VulkanDriver.VulkanException("VUID-VkSwapchainCreateInfoKHR-minImageCount-01272");
        }
        if (!modes.contains(info.presentMode()) || !formats.contains(info.format())) {
            throw new VulkanDriver.VulkanException("VK_ERROR_INITIALIZATION_FAILED: Format/Present-Modus fehlt");
        }
        if (info.oldSwapchain() != 0 && !chains.containsKey(info.oldSwapchain())) {
            throw new VulkanDriver.VulkanException("VUID-VkSwapchainCreateInfoKHR-oldSwapchain-01933");
        }
        long bytes = (long) info.width() * info.height() * info.format().bytesPerPixel() * info.imageCount();
        long handle = nextHandle++;
        chains.put(handle, new Chain(info.width(), info.height(), info.imageCount(), bytes));
        created++;
        liveBytes += bytes;
        peakBytes = Math.max(peakBytes, liveBytes);
        return handle;
    }

    @Override
    public synchronized Acquired acquire(long swapchain, long timeoutNanos) {
        Chain chain = chains.get(swapchain);
        if (chain == null) {
            throw new IllegalArgumentException("unbekannte Swapchain 0x" + Long.toHexString(swapchain));
        }
        if (surfaceWidth == 0 || surfaceHeight == 0) {
            if (timeoutNanos == Long.MAX_VALUE) {
                throw new IllegalStateException(
                        "vkAcquireNextImageKHR(UINT64_MAX) auf minimierter Surface würde ewig blockieren");
            }
            timeouts++;
            return new Acquired(Result.TIMEOUT, -1);
        }
        if (chain.width() != surfaceWidth || chain.height() != surfaceHeight) {
            return new Acquired(Result.OUT_OF_DATE, -1);
        }
        return new Acquired(Result.SUCCESS, nextImage++ % chain.imageCount());
    }

    @Override
    public synchronized Result present(long swapchain, int imageIndex) {
        Chain chain = chains.get(swapchain);
        if (chain == null) {
            throw new IllegalArgumentException("unbekannte Swapchain 0x" + Long.toHexString(swapchain));
        }
        if (chain.width() != surfaceWidth || chain.height() != surfaceHeight) {
            return Result.OUT_OF_DATE;
        }
        return suboptimalOnPresent ? Result.SUBOPTIMAL : Result.SUCCESS;
    }

    @Override
    public synchronized void destroySwapchain(long swapchain) {
        Chain chain = chains.remove(swapchain);
        if (chain == null) {
            throw new IllegalArgumentException("Swapchain 0x" + Long.toHexString(swapchain)
                    + " unbekannt oder bereits zerstört");
        }
        destroyed++;
        liveBytes -= chain.bytes();
    }

    @Override
    public void deviceWaitIdle() {
        // Headless: es gibt keine ausstehende GPU-Arbeit.
    }

    /**
     * Anzahl lebender Swapchains.
     *
     * @return Anzahl
     */
    public synchronized int liveSwapchains() {
        return chains.size();
    }

    /**
     * Anzahl lebender Swapchain-Images.
     *
     * @return Anzahl
     */
    public synchronized int liveImages() {
        int n = 0;
        for (Chain c : chains.values()) {
            n += c.imageCount();
        }
        return n;
    }

    /**
     * Bytes aller lebenden Swapchain-Images.
     *
     * @return Bytes
     */
    public synchronized long liveBytes() {
        return liveBytes;
    }

    /**
     * Höchststand der gebuchten Bytes.
     *
     * @return Bytes
     */
    public synchronized long peakBytes() {
        return peakBytes;
    }

    /**
     * Anzahl der Acquire-Aufrufe, die auf einer minimierten Surface in die Frist gelaufen sind.
     *
     * @return Anzahl
     */
    public synchronized int timeoutCount() {
        return timeouts;
    }

    /**
     * Anzahl insgesamt erzeugter Swapchains.
     *
     * @return Anzahl
     */
    public synchronized int createdCount() {
        return created;
    }

    /**
     * Anzahl insgesamt zerstörter Swapchains.
     *
     * @return Anzahl
     */
    public synchronized int destroyedCount() {
        return destroyed;
    }
}
