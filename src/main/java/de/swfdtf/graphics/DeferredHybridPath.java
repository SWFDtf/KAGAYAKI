package de.swfdtf.graphics;

import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Render-Graph-Planung des Deferred-Hybrid-Pfads für lichtintensive Innenräume ({@code #1631}).
 *
 * <p>Beide Pfade teilen sich Lichtgitter, Transparenz-Pass und Nachbearbeitung und unterscheiden sich nur im
 * Erzeuger des opaken HDR-Bildes:</p>
 * <ul>
 *   <li>{@link RenderPath#FORWARD_PLUS}: {@code lightCulling} → {@code forwardPlusOpaque} (Clustered Forward+,
 *       schreibt HDR und Tiefe);</li>
 *   <li>{@link RenderPath#DEFERRED_HYBRID}: {@code lightCulling} → {@code gbuffer} (drei Ziele,
 *       {@link GBufferPacking}, plus Tiefe) → {@code deferredLighting} (liest G-Buffer und Tiefe, rekonstruiert die
 *       Position, beleuchtet mit {@link PbrLighting});</li>
 *   <li>gemeinsam: {@code forwardTransparent} (separater Forward-Pass für Transparenzen über dem opaken Bild, mit
 *       Tiefentest gegen dieselbe Tiefe) → {@code tonemap} (schreibt den importierten Backbuffer).</li>
 * </ul>
 *
 * <p>Ein Wechsel des Pfads erzeugt einen neuen Plan über denselben Graphen-Baukasten — Ziele, Backbuffer und alle
 * Pässe ab dem opaken HDR-Bild bleiben identisch. Die Planung ist headless; die GL-Ausführung übernimmt
 * {@link DeferredHybridRenderer} über die Pass-Callbacks.</p>
 */
public final class DeferredHybridPath {

    /** Pass-Name: Clustered-Light-Culling. */
    public static final String PASS_LIGHT_CULLING = "lightCulling";
    /** Pass-Name: opaker Forward+-Pass. */
    public static final String PASS_FORWARD_OPAQUE = "forwardPlusOpaque";
    /** Pass-Name: G-Buffer-Pass. */
    public static final String PASS_GBUFFER = "gbuffer";
    /** Pass-Name: Deferred-Beleuchtung. */
    public static final String PASS_DEFERRED_LIGHTING = "deferredLighting";
    /** Pass-Name: Forward-Pass für Transparenzen. */
    public static final String PASS_TRANSPARENT = "forwardTransparent";
    /** Pass-Name: Tonemapping in den Backbuffer. */
    public static final String PASS_TONEMAP = "tonemap";

    /** Auswahl des Beleuchtungspfads. */
    public enum RenderPath {
        /** Clustered Forward+ für alles. */
        FORWARD_PLUS,
        /** G-Buffer + Deferred-Beleuchtung für Opakes, Forward für Transparenzen. */
        DEFERRED_HYBRID
    }

    private DeferredHybridPath() {
    }

    /**
     * Plant und kompiliert den Render-Graphen eines Pfads.
     *
     * @param path      Beleuchtungspfad
     * @param width     Breite der Ziele
     * @param height    Höhe der Ziele
     * @param executors liefert je Pass-Name den Callback
     * @param device    vom Gerät unterstützte Formate
     * @return kompilierter Plan
     * @throws IllegalStateException wenn das Gerät kein passendes Format anbietet
     */
    public static FrameGraph3D.Compiled plan(RenderPath path, int width, int height,
                                             Function<String, FrameGraph2D.PassExecutor> executors,
                                             Set<GpuTextureFormat> device) {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(executors, "executors");
        FrameGraph3D graph = new FrameGraph3D();
        FrameGraph2D.ResourceHandle depth = graph.createDepthTarget("depth", width, height, GpuTextureFormat.DEPTH32F);
        FrameGraph2D.ResourceHandle lightGrid = graph.createColorTarget("lightGrid", 16 * 24, 9,
                GpuTextureFormat.R32F);
        FrameGraph2D.ResourceHandle hdrOpaque = graph.createColorTarget("hdrOpaque", width, height,
                GpuTextureFormat.RGBA16F);
        FrameGraph2D.ResourceHandle hdrFinal = graph.createColorTarget("hdrFinal", width, height,
                GpuTextureFormat.RGBA16F);
        FrameGraph2D.ResourceHandle backbuffer = graph.importTarget("backbuffer", width, height,
                GpuTextureFormat.RGBA8);

        graph.addPass(PASS_LIGHT_CULLING, FrameGraph3D.PassKind.LIGHT_CULLING, executors.apply(PASS_LIGHT_CULLING))
                .writes(lightGrid);
        if (path == RenderPath.FORWARD_PLUS) {
            graph.addPass(PASS_FORWARD_OPAQUE, FrameGraph3D.PassKind.FORWARD_PLUS,
                    executors.apply(PASS_FORWARD_OPAQUE)).reads(lightGrid).writes(hdrOpaque).writes(depth);
        } else {
            FrameGraph2D.ResourceHandle albedo = graph.createColorTarget("gbufferAlbedo", width, height,
                    GpuTextureFormat.RGB10_A2, GpuTextureFormat.RGBA8);
            FrameGraph2D.ResourceHandle normalMaterial = graph.createColorTarget("gbufferNormalMaterial", width,
                    height, GpuTextureFormat.RGBA16F);
            FrameGraph2D.ResourceHandle emissive = graph.createColorTarget("gbufferEmissive", width, height,
                    GpuTextureFormat.RGBA16F);
            graph.addPass(PASS_GBUFFER, FrameGraph3D.PassKind.GBUFFER, executors.apply(PASS_GBUFFER))
                    .writes(albedo).writes(normalMaterial).writes(emissive).writes(depth);
            graph.addPass(PASS_DEFERRED_LIGHTING, FrameGraph3D.PassKind.LIGHTING,
                    executors.apply(PASS_DEFERRED_LIGHTING))
                    .reads(albedo).reads(normalMaterial).reads(emissive).reads(depth).reads(lightGrid)
                    .writes(hdrOpaque);
        }
        graph.addPass(PASS_TRANSPARENT, FrameGraph3D.PassKind.FORWARD_PLUS, executors.apply(PASS_TRANSPARENT))
                .reads(hdrOpaque).reads(depth).writes(hdrFinal);
        graph.addPass(PASS_TONEMAP, FrameGraph3D.PassKind.POST_FX, executors.apply(PASS_TONEMAP))
                .reads(hdrFinal).writes(backbuffer);
        return graph.compile(device);
    }
}
