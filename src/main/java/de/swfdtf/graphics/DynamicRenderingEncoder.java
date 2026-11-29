package de.swfdtf.graphics;

import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.SoftwareRasterizer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Command-Encoder für Vulkan-1.3-Dynamic-Rendering ohne {@code VkRenderPass}/{@code VkFramebuffer}
 * ({@code #4627}).
 *
 * <p>Ein Pass eines kompilierten {@link FrameGraph3D} wird direkt in {@code vkCmdBeginRendering} übersetzt: die
 * Color-/Depth-Attachments kommen aus den Pass-Deklarationen, die physischen Images aus dem Aliasing des Graphen,
 * Load-/Store-Ops aus den Lebensdauern ({@code CLEAR} bei Clear-Wert, {@code DONT_CARE} beim ersten Schreiben eines
 * transienten Targets, sonst {@code LOAD}; {@code STORE} nur, wenn ein späterer Pass liest oder das Target importiert
 * ist). Die Barrieren des Graphen werden zu Sync2-Image-Barrieren ({@code vkCmdPipelineBarrier2}). Es gibt weder
 * Render-Pass- noch Framebuffer-Objekte noch Caches dafür; Pipelines werden mit
 * {@code VkPipelineRenderingCreateInfo} (nur Attachment-Formate) erzeugt.</p>
 *
 * <p>Die aufgezeichneten {@link Command}s sind backend-neutral; {@link #replay} führt sie headless auf dem
 * {@link SoftwareRasterizer} aus (Viewport-Y-Flip nach {@code VK_KHR_maintenance1}, Load/Store-Semantik). Ein natives
 * Backend bildet jeden Befehl auf den gleichnamigen {@code vkCmd*}-Aufruf ab.</p>
 */
public final class DynamicRenderingEncoder {

    /** {@code VkAttachmentLoadOp}. */
    public enum LoadOp {
        /** Vorhandenen Inhalt laden. */
        LOAD,
        /** Mit Clear-Wert löschen. */
        CLEAR,
        /** Inhalt undefiniert. */
        DONT_CARE
    }

    /** {@code VkAttachmentStoreOp}. */
    public enum StoreOp {
        /** Ergebnis speichern. */
        STORE,
        /** Ergebnis verwerfen. */
        DONT_CARE
    }

    /** {@code VkImageLayout}. */
    public enum ImageLayout {
        /** Undefiniert. */
        UNDEFINED,
        /** Color-Attachment. */
        COLOR_ATTACHMENT_OPTIMAL,
        /** Depth-Attachment. */
        DEPTH_ATTACHMENT_OPTIMAL,
        /** Shader-Lesezugriff. */
        SHADER_READ_ONLY_OPTIMAL
    }

    /**
     * Clear-Wert ({@code VkClearValue}); bei Depth-Attachments trägt {@code r} die Tiefe.
     *
     * @param r Rot bzw. Tiefe
     * @param g Grün
     * @param b Blau
     * @param a Alpha
     */
    public record ClearValue(float r, float g, float b, float a) {
    }

    /**
     * Attachment-Beschreibung ({@code VkRenderingAttachmentInfo}).
     *
     * @param resource      virtuelles Target
     * @param physicalImage physisches Image ({@code -1} = importiert)
     * @param format        Format
     * @param layout        Layout während des Renderns
     * @param loadOp        Load-Op
     * @param storeOp       Store-Op
     * @param clearValue    Clear-Wert oder {@code null}
     */
    public record AttachmentInfo(String resource, int physicalImage, GpuTextureFormat format, ImageLayout layout,
                                 LoadOp loadOp, StoreOp storeOp, ClearValue clearValue) {
    }

    /**
     * Rendering-Beschreibung ({@code VkRenderingInfo}).
     *
     * @param pass             Pass-Name
     * @param width            Breite der Render-Area
     * @param height           Höhe der Render-Area
     * @param colorAttachments Color-Attachments
     * @param depthAttachment  Depth-Attachment oder {@code null}
     */
    public record RenderingInfo(String pass, int width, int height, List<AttachmentInfo> colorAttachments,
                                AttachmentInfo depthAttachment) {

        /**
         * Kopiert die Attachment-Liste.
         *
         * @param pass             Pass-Name
         * @param width            Breite
         * @param height           Höhe
         * @param colorAttachments Color-Attachments
         * @param depthAttachment  Depth-Attachment
         */
        public RenderingInfo {
            colorAttachments = List.copyOf(colorAttachments);
        }
    }

    /** Aufgezeichneter Befehl. */
    public sealed interface Command permits ImageBarrier, BeginRendering, BindPipeline, BindDescriptorSet,
            PushConstants, SetViewport, SetScissor, ClearAttachment, Draw, EndRendering {
    }

    /**
     * Sync2-Image-Barriere.
     *
     * @param resource  Ressource
     * @param oldLayout altes Layout
     * @param newLayout neues Layout
     * @param srcStages Quell-Stages
     * @param dstStages Ziel-Stages
     */
    public record ImageBarrier(String resource, ImageLayout oldLayout, ImageLayout newLayout, long srcStages,
                               long dstStages) implements Command {
    }

    /**
     * {@code vkCmdBeginRendering}.
     *
     * @param info Rendering-Beschreibung
     */
    public record BeginRendering(RenderingInfo info) implements Command {
    }

    /**
     * {@code vkCmdBindPipeline} (Pipeline mit festem Blend-Zustand).
     *
     * @param pipeline Pipeline-Handle
     * @param blend    Blend-Modus der Pipeline
     */
    public record BindPipeline(long pipeline, RenderBlendMode blend) implements Command {
    }

    /**
     * {@code vkCmdBindDescriptorSets} für das globale Bindless-Set.
     *
     * @param set Set-Handle
     */
    public record BindDescriptorSet(long set) implements Command {
    }

    /**
     * {@code vkCmdPushConstants}.
     *
     * @param values 32-Bit-Werte (z. B. Bindless-Handles)
     */
    public record PushConstants(int[] values) implements Command {

        /**
         * Kopiert die Werte.
         *
         * @param values Werte
         */
        public PushConstants {
            values = values.clone();
        }

        /**
         * Kopie der Werte.
         *
         * @return Werte
         */
        @Override
        public int[] values() {
            return values.clone();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof PushConstants p && Arrays.equals(values, p.values);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(values);
        }

        @Override
        public String toString() {
            return "PushConstants" + Arrays.toString(values);
        }
    }

    /**
     * {@code vkCmdSetViewport} in Vulkan-Konvention (Ursprung oben links; negative Höhe = Y-Flip).
     *
     * @param x      x
     * @param y      y
     * @param width  Breite
     * @param height Höhe (negativ für GL-kompatible Y-Richtung)
     */
    public record SetViewport(float x, float y, float width, float height) implements Command {
    }

    /**
     * {@code vkCmdSetScissor} (Ursprung oben links).
     *
     * @param x      x
     * @param y      y
     * @param width  Breite
     * @param height Höhe
     */
    public record SetScissor(int x, int y, int width, int height) implements Command {
    }

    /**
     * {@code vkCmdClearAttachments} über die ganze Render-Area.
     *
     * @param attachment Color-Attachment-Index
     * @param value      Clear-Wert
     */
    public record ClearAttachment(int attachment, ClearValue value) implements Command {
    }

    /**
     * {@code vkCmdDraw} mit Vertexdaten im Format von {@link RenderCommandBuffer} (headless statt Vertex-Buffer).
     *
     * @param vertices Vertexdaten
     */
    public record Draw(float[] vertices) implements Command {

        /**
         * Kopiert die Vertexdaten.
         *
         * @param vertices Vertexdaten
         */
        public Draw {
            vertices = vertices.clone();
        }

        /**
         * Kopie der Vertexdaten.
         *
         * @return Vertexdaten
         */
        @Override
        public float[] vertices() {
            return vertices.clone();
        }

        /**
         * Anzahl Vertices.
         *
         * @return Vertices
         */
        public int vertexCount() {
            return vertices.length / RenderCommandBuffer.FLOATS_PER_VERTEX;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Draw d && Arrays.equals(vertices, d.vertices);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(vertices);
        }

        @Override
        public String toString() {
            return "Draw[" + vertexCount() + " vertices]";
        }
    }

    /** {@code vkCmdEndRendering}. */
    public record EndRendering() implements Command {
    }

    private final FrameGraph3D.Compiled plan;
    private final List<Command> commands = new ArrayList<>();
    private RenderingInfo active;
    private boolean pipelineBound;
    private int setBinds;

    /**
     * Erzeugt einen Encoder für einen kompilierten Render-Graphen.
     *
     * @param plan kompilierter Graph
     */
    public DynamicRenderingEncoder(FrameGraph3D.Compiled plan) {
        this.plan = Objects.requireNonNull(plan, "plan");
    }

    /**
     * Leitet die Rendering-Beschreibung eines Passes aus dem Graphen ab.
     *
     * @param passName Pass
     * @param width    Breite der Render-Area
     * @param height   Höhe der Render-Area
     * @param clears   Clear-Werte je Attachment (fehlend = kein Clear)
     * @return Beschreibung
     * @throws IllegalArgumentException bei unbekanntem/entferntem Pass oder Pass ohne Attachments
     */
    public RenderingInfo describe(String passName, int width, int height,
                                  Map<FrameGraph2D.ResourceHandle, ClearValue> clears) {
        int passIndex = plan.passOrder().indexOf(passName);
        if (passIndex < 0) {
            throw new IllegalArgumentException("Pass nicht im Plan: " + passName);
        }
        List<AttachmentInfo> colors = new ArrayList<>();
        for (FrameGraph2D.ResourceHandle h : plan.colorAttachments(passName)) {
            colors.add(attachment(h, passIndex, ImageLayout.COLOR_ATTACHMENT_OPTIMAL, clears));
        }
        FrameGraph2D.ResourceHandle depth = plan.depthAttachment(passName);
        AttachmentInfo depthInfo = depth == null ? null
                : attachment(depth, passIndex, ImageLayout.DEPTH_ATTACHMENT_OPTIMAL, clears);
        if (colors.isEmpty() && depthInfo == null) {
            throw new IllegalArgumentException("Pass ohne Attachments: " + passName);
        }
        return new RenderingInfo(passName, width, height, colors, depthInfo);
    }

    private AttachmentInfo attachment(FrameGraph2D.ResourceHandle h, int passIndex, ImageLayout layout,
                                      Map<FrameGraph2D.ResourceHandle, ClearValue> clears) {
        int physical = plan.physicalHandle(h);
        boolean imported = physical < 0;
        int[] life = plan.plan().lifetime(h);
        ClearValue clear = clears.get(h);
        LoadOp load = clear != null ? LoadOp.CLEAR : (!imported && life[0] == passIndex) ? LoadOp.DONT_CARE
                : LoadOp.LOAD;
        StoreOp store = imported || life[1] > passIndex ? StoreOp.STORE : StoreOp.DONT_CARE;
        return new AttachmentInfo(h.name(), physical, plan.plan().format(h), layout, load, store, clear);
    }

    /**
     * Zeichnet die Barrieren des Passes und {@code vkCmdBeginRendering} auf.
     *
     * @param passName Pass
     * @param width    Breite der Render-Area
     * @param height   Höhe der Render-Area
     * @param clears   Clear-Werte je Attachment
     * @return dieser Encoder
     * @throws IllegalStateException wenn bereits ein Rendering läuft
     */
    public DynamicRenderingEncoder beginRendering(String passName, int width, int height,
                                                  Map<FrameGraph2D.ResourceHandle, ClearValue> clears) {
        if (active != null) {
            throw new IllegalStateException("Rendering " + active.pass() + " läuft noch");
        }
        RenderingInfo info = describe(passName, width, height, clears);
        for (FrameGraph2D.Barrier b : plan.plan().barriersBefore(passName)) {
            boolean depth = isDepthResource(info, b.resource());
            commands.add(new ImageBarrier(b.resource(), layout(b.before(), depth), layout(b.after(), depth),
                    stages(b.before(), depth), stages(b.after(), depth)));
        }
        commands.add(new BeginRendering(info));
        active = info;
        pipelineBound = false;
        return this;
    }

    private static boolean isDepthResource(RenderingInfo info, String resource) {
        return info.depthAttachment() != null && info.depthAttachment().resource().equals(resource);
    }

    private static ImageLayout layout(FrameGraph2D.Access access, boolean depth) {
        return switch (access) {
            case UNDEFINED -> ImageLayout.UNDEFINED;
            case RENDER_TARGET_WRITE -> depth ? ImageLayout.DEPTH_ATTACHMENT_OPTIMAL
                    : ImageLayout.COLOR_ATTACHMENT_OPTIMAL;
            case SHADER_READ -> ImageLayout.SHADER_READ_ONLY_OPTIMAL;
        };
    }

    private static long stages(FrameGraph2D.Access access, boolean depth) {
        return switch (access) {
            case UNDEFINED -> TimelineFrameScheduler.PipelineStage.TOP_OF_PIPE.mask();
            case RENDER_TARGET_WRITE -> depth ? 0x100L | 0x200L
                    : TimelineFrameScheduler.PipelineStage.COLOR_ATTACHMENT_OUTPUT.mask();
            case SHADER_READ -> TimelineFrameScheduler.PipelineStage.FRAGMENT_SHADER.mask();
        };
    }

    /**
     * Bindet eine Pipeline (erzeugt mit {@code VkPipelineRenderingCreateInfo}, ohne Render-Pass).
     *
     * @param pipeline Pipeline-Handle
     * @param blend    Blend-Modus der Pipeline
     * @return dieser Encoder
     */
    public DynamicRenderingEncoder bindPipeline(long pipeline, RenderBlendMode blend) {
        requireActive();
        commands.add(new BindPipeline(pipeline, Objects.requireNonNull(blend, "blend")));
        pipelineBound = true;
        return this;
    }

    /**
     * Bindet das globale Bindless-Set — höchstens einmal je Command-Buffer; weitere Aufrufe sind No-ops.
     *
     * @param heap Heap
     * @param set  Set-Handle
     * @return dieser Encoder
     */
    public DynamicRenderingEncoder bindDescriptorHeap(BindlessDescriptorHeap heap, long set) {
        if (setBinds == 0) {
            commands.add(new BindDescriptorSet(set));
            heap.recordSetBind();
            setBinds++;
        }
        return this;
    }

    /**
     * Schreibt Push-Constants.
     *
     * @param values 32-Bit-Werte
     * @return dieser Encoder
     */
    public DynamicRenderingEncoder pushConstants(int... values) {
        commands.add(new PushConstants(values));
        return this;
    }

    /**
     * Setzt den Viewport (Vulkan-Konvention).
     *
     * @param x      x
     * @param y      y
     * @param width  Breite
     * @param height Höhe (negativ für Y-Flip)
     * @return dieser Encoder
     */
    public DynamicRenderingEncoder setViewport(float x, float y, float width, float height) {
        commands.add(new SetViewport(x, y, width, height));
        return this;
    }

    /**
     * Setzt das Scissor-Rechteck (Ursprung oben links).
     *
     * @param x      x
     * @param y      y
     * @param width  Breite
     * @param height Höhe
     * @return dieser Encoder
     */
    public DynamicRenderingEncoder setScissor(int x, int y, int width, int height) {
        commands.add(new SetScissor(x, y, width, height));
        return this;
    }

    /**
     * Löscht ein Color-Attachment innerhalb des laufenden Renderings.
     *
     * @param attachment Attachment-Index
     * @param value      Clear-Wert
     * @return dieser Encoder
     */
    public DynamicRenderingEncoder clearAttachment(int attachment, ClearValue value) {
        requireActive();
        if (attachment < 0 || attachment >= active.colorAttachments().size()) {
            throw new IllegalArgumentException("Kein Color-Attachment " + attachment);
        }
        commands.add(new ClearAttachment(attachment, value));
        return this;
    }

    /**
     * Zeichnet Dreiecke.
     *
     * @param vertices Vertexdaten ({@code x, y, r, g, b, a} je Vertex)
     * @return dieser Encoder
     * @throws IllegalStateException ohne laufendes Rendering oder gebundene Pipeline
     */
    public DynamicRenderingEncoder draw(float[] vertices) {
        requireActive();
        if (!pipelineBound) {
            throw new IllegalStateException("Draw ohne gebundene Pipeline");
        }
        commands.add(new Draw(vertices));
        return this;
    }

    /**
     * Beendet das laufende Rendering.
     *
     * @return dieser Encoder
     */
    public DynamicRenderingEncoder endRendering() {
        requireActive();
        commands.add(new EndRendering());
        active = null;
        return this;
    }

    /**
     * Aufgezeichnete Befehle.
     *
     * @return unveränderliche Sicht
     */
    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    /**
     * Anzahl der Bindungen des globalen Sets in diesem Command-Buffer.
     *
     * @return {@code 0} oder {@code 1}
     */
    public int descriptorSetBinds() {
        return setBinds;
    }

    private void requireActive() {
        if (active == null) {
            throw new IllegalStateException("Kein laufendes Rendering");
        }
    }

    /**
     * Führt aufgezeichnete Befehle headless aus. Gerastert wird in Color-Attachment 0; Clears und Load-/Store-Ops
     * gelten für alle Color-Attachments ({@code DONT_CARE} hinterlässt erkennbaren Müll: Magenta).
     *
     * @param commands   Befehle
     * @param images     Auflösung von Ressourcennamen auf Render-Targets
     * @param rasterizer Rasterisierer
     * @param heap       Bindless-Heap zur Prüfung der Push-Constant-Handles je Draw, oder {@code null}
     * @return Anzahl ausgeführter Draws
     * @throws IllegalStateException bei veraltetem Bindless-Handle
     */
    public static int replay(List<Command> commands, Function<String, RenderTarget> images,
                             SoftwareRasterizer rasterizer, BindlessDescriptorHeap heap) {
        RenderingInfo info = null;
        List<RenderTarget> targets = new ArrayList<>();
        RenderCommandBuffer buffer = new RenderCommandBuffer();
        int[] push = new int[0];
        int draws = 0;
        for (Command c : commands) {
            switch (c) {
                case BeginRendering b -> {
                    info = b.info();
                    targets.clear();
                    buffer.reset();
                    for (AttachmentInfo a : info.colorAttachments()) {
                        RenderTarget t = Objects.requireNonNull(images.apply(a.resource()), a.resource());
                        targets.add(t);
                        if (a.loadOp() == LoadOp.CLEAR) {
                            fill(t, rasterizer, a.clearValue());
                        } else if (a.loadOp() == LoadOp.DONT_CARE) {
                            fill(t, rasterizer, new ClearValue(1f, 0f, 1f, 1f));
                        }
                    }
                }
                case SetViewport v -> {
                    int h = targets.get(0).height();
                    float vh = Math.abs(v.height());
                    float top = v.height() < 0 ? v.y() + v.height() : v.y();
                    buffer.viewport(Math.round(v.x()), Math.round(h - top - vh), Math.round(v.width()),
                            Math.round(vh));
                }
                case SetScissor s -> {
                    int h = targets.get(0).height();
                    buffer.scissor(s.x(), h - s.y() - s.height(), s.width(), s.height());
                }
                case BindPipeline p -> buffer.blend(p.blend());
                case ClearAttachment ca -> {
                    if (ca.attachment() == 0) {
                        buffer.clear(ca.value().r(), ca.value().g(), ca.value().b(), ca.value().a());
                    } else {
                        fill(targets.get(ca.attachment()), rasterizer, ca.value());
                    }
                }
                case PushConstants pc -> push = pc.values();
                case Draw d -> {
                    if (heap != null && push.length > 0) {
                        heap.resolve(push[0]);
                    }
                    buffer.drawTriangles(d.vertices());
                    draws++;
                }
                case EndRendering e -> {
                    if (info == null) {
                        throw new IllegalStateException("EndRendering ohne BeginRendering");
                    }
                    if (!targets.isEmpty()) {
                        rasterizer.execute(buffer, targets.get(0));
                    }
                    for (int i = 0; i < targets.size(); i++) {
                        if (info.colorAttachments().get(i).storeOp() == StoreOp.DONT_CARE) {
                            fill(targets.get(i), rasterizer, new ClearValue(1f, 0f, 1f, 1f));
                        }
                    }
                    buffer.reset();
                    info = null;
                }
                case ImageBarrier ib -> {
                    // Layout-Übergänge haben headless keine Wirkung auf den Inhalt.
                }
                case BindDescriptorSet ds -> {
                    // Das globale Set enthält alle Ressourcen; nichts zu tun.
                }
            }
        }
        return draws;
    }

    private static void fill(RenderTarget target, SoftwareRasterizer rasterizer, ClearValue v) {
        rasterizer.execute(new RenderCommandBuffer().clear(v.r(), v.g(), v.b(), v.a()), target);
    }
}
