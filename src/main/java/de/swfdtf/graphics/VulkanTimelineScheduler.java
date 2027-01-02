package de.swfdtf.graphics;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo;
import org.lwjgl.vulkan.VkCommandBufferBeginInfo;
import org.lwjgl.vulkan.VkCommandBufferSubmitInfo;
import org.lwjgl.vulkan.VkCommandPoolCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkSemaphoreCreateInfo;
import org.lwjgl.vulkan.VkSemaphoreSubmitInfo;
import org.lwjgl.vulkan.VkSemaphoreTypeCreateInfo;
import org.lwjgl.vulkan.VkSemaphoreWaitInfo;
import org.lwjgl.vulkan.VkSubmitInfo2;

import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Echte Vulkan-1.3-Anbindung des Timeline-Semaphore-Frame-Schedulers ({@code #4624}).
 *
 * <p>Ersetzt Fences pro Frame vollständig durch je eine echte {@code VK_SEMAPHORE_TYPE_TIMELINE}-Semaphore für
 * Grafik- und Transfer-Queue. Submits laufen über {@code vkQueueSubmit2} mit den Sync2-Stage-Masks aus
 * {@link TimelineFrameScheduler.PipelineStage}: vor Wiederverwendung des Frame-Slots {@code n mod F} wartet die CPU
 * über {@code vkWaitSemaphores} auf {@code n − F}; asynchrone Uploads auf der Transfer-Queue signalisieren ihre
 * Timeline, auf die der folgende Grafik-Submit GPU-seitig wartet.</p>
 */
public final class VulkanTimelineScheduler implements AutoCloseable {

    /** Standard-Wait-Stages eines Grafik-Frames auf abgeschlossene Transfer-Uploads. */
    public static final long DEFAULT_UPLOAD_WAIT_STAGES = TimelineFrameScheduler.PipelineStage.COPY.mask()
            | TimelineFrameScheduler.PipelineStage.VERTEX_INPUT.mask()
            | TimelineFrameScheduler.PipelineStage.FRAGMENT_SHADER.mask();

    private static final long WAIT_TIMEOUT_NANOS = 10_000_000_000L;

    /**
     * Geöffneter Frame-Slot mit zurückgesetztem und begonnenem Command-Buffer.
     *
     * @param number        monotone Frame-Nummer ab 1
     * @param slot          Ring-Index {@code 0..framesInFlight-1}
     * @param commandBuffer offener primärer Command-Buffer
     */
    public record FrameSlot(long number, int slot, VkCommandBuffer commandBuffer) {
    }

    private final VkDevice vkDevice;
    private final VkQueue graphicsQueue;
    private final VkQueue transferQueue;
    private final int framesInFlight;
    private final int uploadRingSize;
    private final long graphicsTimeline;
    private final long transferTimeline;
    private final long[] framePools;
    private final VkCommandBuffer[] frameCmds;
    private final long[] uploadPools;
    private final VkCommandBuffer[] uploadCmds;
    private final long[] uploadSlotLastUpload;
    private final long[] uploadSlotLastFrame;
    private final List<Integer> pendingUploadSlots = new ArrayList<>();
    private final Object queueLock = new Object();

    private long frameNumber;
    private long uploadNumber;
    private long lastPendingUploadValue;
    private long cpuWaits;
    private long maxFramesInFlight;
    private FrameSlot open;
    private boolean closed;

    /**
     * Erzeugt den Scheduler mit Standard-Upload-Ringgröße ({@code max(8, 2 * framesInFlight)}).
     *
     * @param device         Vulkan-Gerät mit {@link VulkanFeature#TIMELINE_SEMAPHORE} und
     *                       {@link VulkanFeature#SYNCHRONIZATION_2}
     * @param framesInFlight Frames-in-Flight (1..8)
     */
    public VulkanTimelineScheduler(VulkanDevice device, int framesInFlight) {
        this(device, framesInFlight, Math.max(8, framesInFlight * 2));
    }

    /**
     * Erzeugt den Scheduler.
     *
     * @param device         Vulkan-Gerät mit {@link VulkanFeature#TIMELINE_SEMAPHORE} und
     *                       {@link VulkanFeature#SYNCHRONIZATION_2}
     * @param framesInFlight Frames-in-Flight (1..8)
     * @param uploadRingSize Anzahl Upload-Slots im Transfer-Ring (≥ 1)
     */
    public VulkanTimelineScheduler(VulkanDevice device, int framesInFlight, int uploadRingSize) {
        Objects.requireNonNull(device, "device");
        if (!(device.driver() instanceof LwjglVulkanDriver driver)) {
            throw new IllegalArgumentException("VulkanTimelineScheduler benötigt LwjglVulkanDriver");
        }
        if (!device.isEnabled(VulkanFeature.TIMELINE_SEMAPHORE)
                || !device.isEnabled(VulkanFeature.SYNCHRONIZATION_2)) {
            throw new IllegalArgumentException("TIMELINE_SEMAPHORE und SYNCHRONIZATION_2 müssen aktiviert sein");
        }
        if (framesInFlight < 1 || framesInFlight > 8) {
            throw new IllegalArgumentException("framesInFlight 1..8: " + framesInFlight);
        }
        if (uploadRingSize < 1) {
            throw new IllegalArgumentException("uploadRingSize >= 1: " + uploadRingSize);
        }
        this.vkDevice = driver.vkDevice(device);
        this.graphicsQueue = driver.vkQueue(device, device.queueFamilies().graphics(), 0);
        this.transferQueue = driver.vkQueue(device, device.queueFamilies().transfer(), 0);
        this.framesInFlight = framesInFlight;
        this.uploadRingSize = uploadRingSize;
        this.graphicsTimeline = createTimelineSemaphore(vkDevice, 0L);
        this.transferTimeline = createTimelineSemaphore(vkDevice, 0L);
        driver.recordCreated(VulkanObjectType.SEMAPHORE);
        driver.recordCreated(VulkanObjectType.SEMAPHORE);
        driver.setObjectName(device, VulkanObjectType.SEMAPHORE, graphicsTimeline, "timeline-graphics");
        driver.setObjectName(device, VulkanObjectType.SEMAPHORE, transferTimeline, "timeline-transfer");

        this.framePools = new long[framesInFlight];
        this.frameCmds = new VkCommandBuffer[framesInFlight];
        int graphicsFamily = device.queueFamilies().graphics();
        for (int i = 0; i < framesInFlight; i++) {
            framePools[i] = createCommandPool(vkDevice, graphicsFamily);
            frameCmds[i] = allocatePrimaryCommandBuffer(vkDevice, framePools[i]);
            driver.recordCreated(VulkanObjectType.COMMAND_POOL);
        }

        this.uploadPools = new long[uploadRingSize];
        this.uploadCmds = new VkCommandBuffer[uploadRingSize];
        this.uploadSlotLastUpload = new long[uploadRingSize];
        this.uploadSlotLastFrame = new long[uploadRingSize];
        int transferFamily = device.queueFamilies().transfer();
        for (int i = 0; i < uploadRingSize; i++) {
            uploadPools[i] = createCommandPool(vkDevice, transferFamily);
            uploadCmds[i] = allocatePrimaryCommandBuffer(vkDevice, uploadPools[i]);
            driver.recordCreated(VulkanObjectType.COMMAND_POOL);
        }
    }

    /**
     * Beginnt Frame {@code n}: wartet bei Bedarf per {@code vkWaitSemaphores} auf {@code n − F}, setzt den
     * Command-Pool des Slots zurück und öffnet den Command-Buffer.
     *
     * @return geöffneter Frame-Slot
     * @throws IllegalStateException wenn bereits ein Frame offen ist oder der Scheduler geschlossen wurde
     */
    public FrameSlot beginFrame() {
        requireOpen();
        if (open != null) {
            throw new IllegalStateException("Frame " + open.number() + " wurde nicht abgeschickt");
        }
        long n = ++frameNumber;
        long waitValue = n - framesInFlight;
        if (waitValue > 0L) {
            if (counterValue(graphicsTimeline) < waitValue) {
                cpuWaits++;
            }
            waitTimeline(graphicsTimeline, waitValue);
        }
        int slot = (int) (n % framesInFlight);
        checkResult(VK10.vkResetCommandPool(vkDevice, framePools[slot], 0), "vkResetCommandPool");
        beginCommandBuffer(frameCmds[slot]);
        open = new FrameSlot(n, slot, frameCmds[slot]);
        return open;
    }

    /**
     * Startet einen asynchronen Upload auf der Transfer-Queue.
     *
     * @param recorder zeichnet die Transfer-Befehle in den Command-Buffer auf
     * @return Timeline-Wert dieses Uploads
     */
    public long uploadAsync(Consumer<VkCommandBuffer> recorder) {
        Objects.requireNonNull(recorder, "recorder");
        return uploadAsync((cmd, slot) -> recorder.accept(cmd));
    }

    /**
     * Startet einen asynchronen Upload auf der Transfer-Queue und übergibt zusätzlich den freien Upload-Slot-Index
     * ({@code 0..uploadRingSize-1}), dessen vorige Nutzung bereits abgeschlossen ist.
     *
     * @param recorder zeichnet die Transfer-Befehle für {@code (commandBuffer, uploadSlot)} auf
     * @return Timeline-Wert dieses Uploads
     */
    public long uploadAsync(BiConsumer<VkCommandBuffer, Integer> recorder) {
        requireOpen();
        Objects.requireNonNull(recorder, "recorder");
        int uSlot = (int) (uploadNumber % uploadRingSize);
        long prevUpload = uploadSlotLastUpload[uSlot];
        long prevFrame = uploadSlotLastFrame[uSlot];
        if (prevUpload > 0L) {
            waitTimeline(transferTimeline, prevUpload);
        }
        if (prevFrame > 0L) {
            waitTimeline(graphicsTimeline, prevFrame);
        }
        checkResult(VK10.vkResetCommandPool(vkDevice, uploadPools[uSlot], 0), "vkResetCommandPool(transfer)");
        VkCommandBuffer cmd = uploadCmds[uSlot];
        beginCommandBuffer(cmd);
        recorder.accept(cmd, uSlot);
        checkResult(VK10.vkEndCommandBuffer(cmd), "vkEndCommandBuffer(transfer)");

        long value = ++uploadNumber;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandBufferSubmitInfo.Buffer cmdInfo = VkCommandBufferSubmitInfo.calloc(1, stack);
            cmdInfo.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_COMMAND_BUFFER_SUBMIT_INFO)
                    .commandBuffer(cmd);

            VkSemaphoreSubmitInfo.Buffer waitInfo = null;
            if (prevFrame > 0L) {
                waitInfo = VkSemaphoreSubmitInfo.calloc(1, stack);
                waitInfo.get(0)
                        .sType(VK13.VK_STRUCTURE_TYPE_SEMAPHORE_SUBMIT_INFO)
                        .semaphore(graphicsTimeline)
                        .value(prevFrame)
                        .stageMask(TimelineFrameScheduler.PipelineStage.COPY.mask());
            } else if (prevUpload > 0L) {
                waitInfo = VkSemaphoreSubmitInfo.calloc(1, stack);
                waitInfo.get(0)
                        .sType(VK13.VK_STRUCTURE_TYPE_SEMAPHORE_SUBMIT_INFO)
                        .semaphore(transferTimeline)
                        .value(prevUpload)
                        .stageMask(TimelineFrameScheduler.PipelineStage.COPY.mask());
            }

            VkSemaphoreSubmitInfo.Buffer signalInfo = VkSemaphoreSubmitInfo.calloc(1, stack);
            signalInfo.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_SEMAPHORE_SUBMIT_INFO)
                    .semaphore(transferTimeline)
                    .value(value)
                    .stageMask(TimelineFrameScheduler.PipelineStage.COPY.mask());

            VkSubmitInfo2.Buffer submit = VkSubmitInfo2.calloc(1, stack);
            submit.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_SUBMIT_INFO_2)
                    .pWaitSemaphoreInfos(waitInfo)
                    .pCommandBufferInfos(cmdInfo)
                    .pSignalSemaphoreInfos(signalInfo);

            synchronized (queueLock) {
                checkResult(VK13.vkQueueSubmit2(transferQueue, submit, VK10.VK_NULL_HANDLE),
                        "vkQueueSubmit2(transfer)");
            }
        }
        uploadSlotLastUpload[uSlot] = value;
        pendingUploadSlots.add(uSlot);
        lastPendingUploadValue = value;
        return value;
    }

    /**
     * Schließt den offenen Command-Buffer und schickt den Frame per {@code vkQueueSubmit2} ab (Standard-Wait-Stages).
     *
     * @param frame geöffneter Frame
     */
    public void submitFrame(FrameSlot frame) {
        submitFrame(frame, DEFAULT_UPLOAD_WAIT_STAGES);
    }

    /**
     * Schließt den offenen Command-Buffer und schickt den Frame per {@code vkQueueSubmit2} ab.
     *
     * @param frame            geöffneter Frame
     * @param uploadWaitStages Sync2-Stage-Mask für das GPU-Warten auf offene Uploads
     */
    public void submitFrame(FrameSlot frame, long uploadWaitStages) {
        requireOpen();
        if (frame == null || !frame.equals(open)) {
            throw new IllegalArgumentException("Nicht der offene Frame: " + frame);
        }
        open = null;
        checkResult(VK10.vkEndCommandBuffer(frame.commandBuffer()), "vkEndCommandBuffer");

        long waitUploadValue = 0L;
        if (!pendingUploadSlots.isEmpty()) {
            for (int uSlot : pendingUploadSlots) {
                uploadSlotLastFrame[uSlot] = frame.number();
            }
            pendingUploadSlots.clear();
            waitUploadValue = lastPendingUploadValue;
        }

        long waitSlotFrame = frame.number() - framesInFlight;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandBufferSubmitInfo.Buffer cmdInfo = VkCommandBufferSubmitInfo.calloc(1, stack);
            cmdInfo.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_COMMAND_BUFFER_SUBMIT_INFO)
                    .commandBuffer(frame.commandBuffer());

            int waitCount = (waitSlotFrame > 0L ? 1 : 0) + (waitUploadValue > 0L ? 1 : 0);
            VkSemaphoreSubmitInfo.Buffer waitInfo = null;
            if (waitCount > 0) {
                waitInfo = VkSemaphoreSubmitInfo.calloc(waitCount, stack);
                int idx = 0;
                if (waitSlotFrame > 0L) {
                    waitInfo.get(idx++)
                            .sType(VK13.VK_STRUCTURE_TYPE_SEMAPHORE_SUBMIT_INFO)
                            .semaphore(graphicsTimeline)
                            .value(waitSlotFrame)
                            .stageMask(TimelineFrameScheduler.PipelineStage.ALL_COMMANDS.mask());
                }
                if (waitUploadValue > 0L) {
                    waitInfo.get(idx)
                            .sType(VK13.VK_STRUCTURE_TYPE_SEMAPHORE_SUBMIT_INFO)
                            .semaphore(transferTimeline)
                            .value(waitUploadValue)
                            .stageMask(uploadWaitStages);
                }
            }

            VkSemaphoreSubmitInfo.Buffer signalInfo = VkSemaphoreSubmitInfo.calloc(1, stack);
            signalInfo.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_SEMAPHORE_SUBMIT_INFO)
                    .semaphore(graphicsTimeline)
                    .value(frame.number())
                    .stageMask(TimelineFrameScheduler.PipelineStage.ALL_COMMANDS.mask());

            VkSubmitInfo2.Buffer submit = VkSubmitInfo2.calloc(1, stack);
            submit.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_SUBMIT_INFO_2)
                    .pWaitSemaphoreInfos(waitInfo)
                    .pCommandBufferInfos(cmdInfo)
                    .pSignalSemaphoreInfos(signalInfo);

            synchronized (queueLock) {
                checkResult(VK13.vkQueueSubmit2(graphicsQueue, submit, VK10.VK_NULL_HANDLE),
                        "vkQueueSubmit2(graphics)");
            }
        }
        long inFlight = frame.number() - counterValue(graphicsTimeline);
        if (inFlight > maxFramesInFlight) {
            maxFramesInFlight = inFlight;
        }
    }

    /** Wartet per Timeline-Semaphoren, bis alle abgeschickten Frames und Uploads beendet sind. */
    public void waitIdle() {
        if (closed) {
            return;
        }
        long submittedFrames = open == null ? frameNumber : frameNumber - 1L;
        if (submittedFrames > 0L) {
            waitTimeline(graphicsTimeline, submittedFrames);
        }
        if (uploadNumber > 0L) {
            waitTimeline(transferTimeline, uploadNumber);
        }
        synchronized (queueLock) {
            checkResult(VK10.vkQueueWaitIdle(graphicsQueue), "vkQueueWaitIdle(graphics)");
            if (transferQueue != graphicsQueue) {
                checkResult(VK10.vkQueueWaitIdle(transferQueue), "vkQueueWaitIdle(transfer)");
            }
        }
    }

    /**
     * Aktueller Zählerstand der Grafik-Timeline ({@code vkGetSemaphoreCounterValue}).
     *
     * @return zuletzt abgeschlossene Frame-Nummer
     */
    public long graphicsTimelineValue() {
        return counterValue(graphicsTimeline);
    }

    /**
     * Aktueller Zählerstand der Transfer-Timeline ({@code vkGetSemaphoreCounterValue}).
     *
     * @return zuletzt abgeschlossener Upload
     */
    public long transferTimelineValue() {
        return counterValue(transferTimeline);
    }

    /**
     * Handle der Grafik-Timeline-Semaphore.
     *
     * @return {@code VkSemaphore}-Handle
     */
    public long graphicsTimelineHandle() {
        return graphicsTimeline;
    }

    /**
     * Handle der Transfer-Timeline-Semaphore.
     *
     * @return {@code VkSemaphore}-Handle
     */
    public long transferTimelineHandle() {
        return transferTimeline;
    }

    /**
     * Konfigurierte Frames-in-Flight.
     *
     * @return Anzahl
     */
    public int framesInFlight() {
        return framesInFlight;
    }

    /**
     * Konfigurierte Upload-Ringgröße.
     *
     * @return Anzahl Slots
     */
    public int uploadRingSize() {
        return uploadRingSize;
    }

    /**
     * Anzahl der {@link #beginFrame()}-Aufrufe, bei denen die CPU auf die Timeline warten musste.
     *
     * @return Warteanzahl
     */
    public long cpuWaits() {
        return cpuWaits;
    }

    /**
     * Höchste beobachtete Zahl gleichzeitig unfertiger Frames direkt nach einem Submit.
     *
     * @return Maximum
     */
    public long maxFramesInFlight() {
        return maxFramesInFlight;
    }

    /** Wartet auf Leerlauf und gibt alle Command-Pools und Timeline-Semaphoren frei. */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        waitIdle();
        closed = true;
        VK10.vkDeviceWaitIdle(vkDevice);
        for (long pool : uploadPools) {
            VK10.vkDestroyCommandPool(vkDevice, pool, null);
        }
        for (long pool : framePools) {
            VK10.vkDestroyCommandPool(vkDevice, pool, null);
        }
        VK10.vkDestroySemaphore(vkDevice, transferTimeline, null);
        VK10.vkDestroySemaphore(vkDevice, graphicsTimeline, null);
    }

    private long counterValue(long semaphore) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer pValue = stack.mallocLong(1);
            checkResult(VK12.vkGetSemaphoreCounterValue(vkDevice, semaphore, pValue), "vkGetSemaphoreCounterValue");
            return pValue.get(0);
        }
    }

    private void waitTimeline(long semaphore, long targetValue) {
        if (targetValue <= 0L) {
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkSemaphoreWaitInfo info = VkSemaphoreWaitInfo.calloc(stack)
                    .sType(VK12.VK_STRUCTURE_TYPE_SEMAPHORE_WAIT_INFO)
                    .semaphoreCount(1)
                    .pSemaphores(stack.longs(semaphore))
                    .pValues(stack.longs(targetValue));
            checkResult(VK12.vkWaitSemaphores(vkDevice, info, WAIT_TIMEOUT_NANOS), "vkWaitSemaphores");
        }
    }

    private static long createTimelineSemaphore(VkDevice device, long initialValue) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkSemaphoreTypeCreateInfo typeInfo = VkSemaphoreTypeCreateInfo.calloc(stack)
                    .sType(VK12.VK_STRUCTURE_TYPE_SEMAPHORE_TYPE_CREATE_INFO)
                    .semaphoreType(VK12.VK_SEMAPHORE_TYPE_TIMELINE)
                    .initialValue(initialValue);
            VkSemaphoreCreateInfo info = VkSemaphoreCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO)
                    .pNext(typeInfo.address());
            LongBuffer pSem = stack.mallocLong(1);
            checkResult(VK10.vkCreateSemaphore(device, info, null, pSem), "vkCreateSemaphore(timeline)");
            return pSem.get(0);
        }
    }

    private static long createCommandPool(VkDevice device, int queueFamily) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandPoolCreateInfo info = VkCommandPoolCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO)
                    .queueFamilyIndex(queueFamily);
            LongBuffer pPool = stack.mallocLong(1);
            checkResult(VK10.vkCreateCommandPool(device, info, null, pPool), "vkCreateCommandPool");
            return pPool.get(0);
        }
    }

    private static VkCommandBuffer allocatePrimaryCommandBuffer(VkDevice device, long pool) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandBufferAllocateInfo info = VkCommandBufferAllocateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO)
                    .commandPool(pool)
                    .level(VK10.VK_COMMAND_BUFFER_LEVEL_PRIMARY)
                    .commandBufferCount(1);
            PointerBuffer pCmd = stack.mallocPointer(1);
            checkResult(VK10.vkAllocateCommandBuffers(device, info, pCmd), "vkAllocateCommandBuffers");
            return new VkCommandBuffer(pCmd.get(0), device);
        }
    }

    private static void beginCommandBuffer(VkCommandBuffer cmd) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandBufferBeginInfo info = VkCommandBufferBeginInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO)
                    .flags(VK10.VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT);
            checkResult(VK10.vkBeginCommandBuffer(cmd, info), "vkBeginCommandBuffer");
        }
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("VulkanTimelineScheduler ist bereits geschlossen");
        }
    }

    private static void checkResult(int result, String call) {
        if (result != VK10.VK_SUCCESS) {
            throw new VulkanDriver.VulkanException(call + " fehlgeschlagen: VkResult=" + result);
        }
    }
}
