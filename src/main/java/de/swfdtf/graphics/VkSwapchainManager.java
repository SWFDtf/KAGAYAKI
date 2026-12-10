package de.swfdtf.graphics;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Swapchain-Verwaltung mit Recreate-on-Resize ({@code #4632}).
 *
 * <p>Behandelt {@code OUT_OF_DATE} (neu erzeugen und Acquire wiederholen) und {@code SUBOPTIMAL} (Frame noch
 * zeigen, danach neu erzeugen), wählt Present-Modus (gewünschter Modus, sonst {@code FIFO}) und Surface-Format
 * (HDR10, sonst scRGB, sonst SDR, wenn HDR gewünscht ist) und kommt mit Minimierung ohne Deadlock aus: Bei
 * {@code 0×0}-Surface wird kein Acquire abgesetzt ({@link Status#SKIPPED}), sonst nur mit endlicher Frist. Beim
 * Neuerzeugen wird der Vorgänger übergeben, nach {@code vkDeviceWaitIdle} zerstört; es lebt nie mehr als eine
 * Swapchain.</p>
 */
public final class VkSwapchainManager implements AutoCloseable {

    /** Zustand eines Frames. */
    public enum Status {
        /** Ein Image wurde geholt; es kann gerendert werden. */
        RENDER,
        /**
         * Fenster minimiert, kein Image frei oder die Surface ändert sich noch: Frame überspringen, Events weiter
         * pumpen, später erneut versuchen.
         */
        SKIPPED
    }

    /**
     * Ein geholter Frame.
     *
     * @param status     Zustand
     * @param imageIndex Index des Images oder {@code -1}
     * @param width      Breite der Swapchain
     * @param height     Höhe der Swapchain
     * @param recreated  ob für diesen Frame die Swapchain neu erzeugt wurde
     */
    public record Frame(Status status, int imageIndex, int width, int height, boolean recreated) {
    }

    /** Frist eines Acquire-Aufrufs in Nanosekunden (verhindert Hängen bei plötzlicher Minimierung). */
    public static final long ACQUIRE_TIMEOUT_NANOS = 50_000_000L;

    private static final int MAX_ATTEMPTS = 4;
    private static final int DESIRED_IMAGES = 3;

    private final SwapchainDriver driver;
    private final SwapchainDriver.PresentMode preferred;
    private final boolean preferHdr;
    private long swapchain;
    private int width;
    private int height;
    private boolean dirty = true;
    private int recreateCount;
    private SwapchainDriver.SurfaceFormat format;
    private SwapchainDriver.PresentMode presentMode;

    /**
     * Erzeugt den Manager (die Swapchain entsteht beim ersten {@link #acquire()}).
     *
     * @param driver    Treiber
     * @param preferred gewünschter Present-Modus ({@code FIFO} ist immer verfügbar und dient als Rückfall)
     * @param preferHdr ob ein HDR-Format bevorzugt wird
     */
    public VkSwapchainManager(SwapchainDriver driver, SwapchainDriver.PresentMode preferred, boolean preferHdr) {
        this.driver = Objects.requireNonNull(driver, "driver");
        this.preferred = Objects.requireNonNull(preferred, "preferred");
        this.preferHdr = preferHdr;
    }

    /**
     * Meldet eine Größenänderung (aus dem Fenster-Callback, beliebiger Thread); die Swapchain wird beim nächsten
     * {@link #acquire()} neu erzeugt.
     */
    public synchronized void requestResize() {
        dirty = true;
    }

    /**
     * Holt den nächsten Frame; erzeugt die Swapchain bei Bedarf neu.
     *
     * @return Frame; bei {@link Status#SKIPPED} darf nicht gerendert werden
     */
    public synchronized Frame acquire() {
        boolean recreated = false;
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            SwapchainDriver.SurfaceCapabilities caps = driver.capabilities();
            if (caps.currentWidth() < 1 || caps.currentHeight() < 1) {
                dirty = true;
                return new Frame(Status.SKIPPED, -1, 0, 0, recreated);
            }
            if (swapchain == 0 || dirty || caps.currentWidth() != width || caps.currentHeight() != height) {
                recreate(caps);
                recreated = true;
            }
            SwapchainDriver.Acquired acquired = driver.acquire(swapchain, ACQUIRE_TIMEOUT_NANOS);
            switch (acquired.result()) {
                case SUCCESS:
                    return new Frame(Status.RENDER, acquired.imageIndex(), width, height, recreated);
                case SUBOPTIMAL:
                    dirty = true;
                    return new Frame(Status.RENDER, acquired.imageIndex(), width, height, recreated);
                case TIMEOUT:
                    return new Frame(Status.SKIPPED, -1, width, height, recreated);
                default:
                    dirty = true;
                    break;
            }
        }
        dirty = true;
        return new Frame(Status.SKIPPED, -1, width, height, recreated);
    }

    /**
     * Zeigt einen Frame an; {@code OUT_OF_DATE} und {@code SUBOPTIMAL} lösen das Neuerzeugen vor dem nächsten
     * Acquire aus.
     *
     * @param frame Frame aus {@link #acquire()}
     * @throws IllegalArgumentException wenn der Frame nicht gerendert werden sollte
     */
    public synchronized void present(Frame frame) {
        if (frame.status() != Status.RENDER) {
            throw new IllegalArgumentException("nur Frames mit Status RENDER werden angezeigt");
        }
        SwapchainDriver.Result result = driver.present(swapchain, frame.imageIndex());
        if (result != SwapchainDriver.Result.SUCCESS) {
            dirty = true;
        }
    }

    private void recreate(SwapchainDriver.SurfaceCapabilities caps) {
        SwapchainDriver.SurfaceFormat chosenFormat = chooseFormat(driver.surfaceFormats());
        SwapchainDriver.PresentMode chosenMode = choosePresentMode(driver.presentModes());
        int w = Math.min(caps.currentWidth(), caps.maxExtent());
        int h = Math.min(caps.currentHeight(), caps.maxExtent());
        int images = Math.max(caps.minImageCount(), Math.min(DESIRED_IMAGES, caps.maxImageCount()));
        long old = swapchain;
        long created = driver.createSwapchain(new SwapchainDriver.SwapchainCreateInfo(w, h, images, chosenFormat,
                chosenMode, old));
        if (old != 0) {
            driver.deviceWaitIdle();
            driver.destroySwapchain(old);
        }
        swapchain = created;
        width = w;
        height = h;
        format = chosenFormat;
        presentMode = chosenMode;
        dirty = false;
        recreateCount++;
    }

    private SwapchainDriver.SurfaceFormat chooseFormat(List<SwapchainDriver.SurfaceFormat> formats) {
        if (formats.isEmpty()) {
            throw new IllegalStateException("Surface bietet kein Format");
        }
        if (preferHdr) {
            for (SwapchainDriver.ColorSpace space : List.of(SwapchainDriver.ColorSpace.HDR10_ST2084,
                    SwapchainDriver.ColorSpace.EXTENDED_SRGB_LINEAR)) {
                for (SwapchainDriver.SurfaceFormat f : formats) {
                    if (f.colorSpace() == space) {
                        return f;
                    }
                }
            }
        }
        return formats.stream().filter(f -> !f.isHdr()).min(Comparator.comparing(f -> f.bytesPerPixel()))
                .orElse(formats.get(0));
    }

    private SwapchainDriver.PresentMode choosePresentMode(Set<SwapchainDriver.PresentMode> available) {
        return available.contains(preferred) ? preferred : SwapchainDriver.PresentMode.FIFO;
    }

    /**
     * Aktuelle Breite der Swapchain.
     *
     * @return Breite oder {@code 0} vor dem ersten Acquire
     */
    public synchronized int width() {
        return width;
    }

    /**
     * Aktuelle Höhe der Swapchain.
     *
     * @return Höhe oder {@code 0} vor dem ersten Acquire
     */
    public synchronized int height() {
        return height;
    }

    /**
     * Gewähltes Surface-Format.
     *
     * @return Format oder {@code null} vor dem ersten Acquire
     */
    public synchronized SwapchainDriver.SurfaceFormat format() {
        return format;
    }

    /**
     * Gewählter Present-Modus.
     *
     * @return Modus oder {@code null} vor dem ersten Acquire
     */
    public synchronized SwapchainDriver.PresentMode presentMode() {
        return presentMode;
    }

    /**
     * Anzahl bisheriger Neuerzeugungen (inklusive der ersten Erzeugung).
     *
     * @return Anzahl
     */
    public synchronized int recreateCount() {
        return recreateCount;
    }

    /** Zerstört die Swapchain. */
    @Override
    public synchronized void close() {
        if (swapchain != 0) {
            driver.deviceWaitIdle();
            driver.destroySwapchain(swapchain);
            swapchain = 0;
        }
    }
}
