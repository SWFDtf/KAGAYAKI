package de.swfdtf.graphics;

import de.swfdtf.core.MemoryBudgetGuard;

import java.util.function.Supplier;

/**
 * Zuschaltbare Diagnose-Overlays im RenderGraph ({@code #1711}): Cluster-Lichtdichte, Cascade-Farbbänder und
 * Hi-Z-Stufen. Alle Modi stecken in einem Programm und werden per Uniform gewählt.
 *
 * <p>Ohne {@code -Dkagayaki.debug=true} (Release) wird über {@link #register} kein Pass in den Graphen aufgenommen
 * und die Fabrik nie aufgerufen, also auch kein Shader kompiliert.</p>
 */
public final class DebugVisualizerPass implements AutoCloseable {

    /** Overlay-Modus. */
    public enum Mode {
        /** Nur das Szenenbild. */
        OFF,
        /** Lichtanzahl je Froxel als Heatmap. */
        CLUSTER_HEATMAP,
        /** Cascade-Farbbänder. */
        CASCADE_BANDS,
        /** Hi-Z-Mip-Stufe. */
        HIZ_MIP
    }

    /**
     * Eingaben eines Frames.
     *
     * @param scene       Szenenfarbe
     * @param viewDepth   lineare View-Tiefe im Rotkanal
     * @param lightCounts Lichtzahl je Froxel, Breite {@code tilesX}, Höhe {@code tilesY·slices}
     * @param hiZ         Hi-Z-Textur mit Mips
     * @param tilesX      Kacheln X
     * @param tilesY      Kacheln Y
     * @param slices      Tiefenscheiben
     * @param near        Near-Ebene
     * @param far         Far-Ebene
     * @param splits      vier Cascade-Grenzen
     * @param mip         Hi-Z-Stufe
     */
    public record Inputs(int scene, int viewDepth, int lightCounts, int hiZ, int tilesX, int tilesY, int slices,
            float near, float far, float[] splits, int mip) {
    }

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uScene;
            uniform sampler2D uDepth;
            uniform sampler2D uCounts;
            uniform sampler2D uHiZ;
            uniform int uMode;
            uniform int uTilesX;
            uniform int uTilesY;
            uniform int uSlices;
            uniform int uMip;
            uniform float uNear;
            uniform float uFar;
            uniform vec4 uSplits;
            uniform vec2 uSize;
            out vec4 fragColor;
            void main() {
                vec2 uv = gl_FragCoord.xy / uSize;
                ivec2 p = ivec2(gl_FragCoord.xy);
                vec4 scene = texelFetch(uScene, p, 0);
                float d = texelFetch(uDepth, p, 0).r;
                if (uMode == 1) {
                    int slice = clamp(int(log(d / uNear) / log(uFar / uNear) * float(uSlices)), 0, uSlices - 1);
                    ivec2 tile = ivec2(uv * vec2(uTilesX, uTilesY));
                    float n = texelFetch(uCounts, ivec2(tile.x, slice * uTilesY + tile.y), 0).r;
                    float t = clamp(n / 32.0, 0.0, 1.0);
                    fragColor = vec4(mix(scene.rgb, vec3(t, 1.0 - abs(2.0 * t - 1.0), 1.0 - t), 0.75), 1.0);
                } else if (uMode == 2) {
                    int c = d < uSplits.x ? 0 : d < uSplits.y ? 1 : d < uSplits.z ? 2 : 3;
                    vec3 bands[4] = vec3[4](vec3(1, 0, 0), vec3(0, 1, 0), vec3(0, 0, 1), vec3(1, 1, 0));
                    fragColor = vec4(mix(scene.rgb, bands[c], 0.5), 1.0);
                } else if (uMode == 3) {
                    ivec2 size = textureSize(uHiZ, uMip);
                    float z = texelFetch(uHiZ, ivec2(uv * vec2(size)), uMip).r;
                    fragColor = vec4(vec3(z), 1.0);
                } else {
                    fragColor = scene;
                }
            }
            """;

    private final FullscreenProgram program = new FullscreenProgram(FRAGMENT);
    private Mode mode = Mode.OFF;
    private int programId;

    /** Kompiliert das Overlay-Programm (verlangt einen GL-Kontext). */
    public DebugVisualizerPass() {
    }

    /**
     * Ob dieser Lauf ein Debug-Build ist.
     *
     * @return Wert der Property {@code kagayaki.debug}
     */
    public static boolean isDebugBuild() {
        return Boolean.getBoolean(MemoryBudgetGuard.DEBUG_PROPERTY);
    }

    /**
     * Nimmt den Diagnose-Pass nur im Debug-Build in den Graphen auf.
     *
     * @param graph    RenderGraph
     * @param debug    Debug-Build, üblicherweise {@link #isDebugBuild()}
     * @param target   Ziel-Ressource
     * @param executor liefert die Ausführung; im Release nie aufgerufen
     * @return {@code true}, wenn der Pass registriert wurde
     */
    public static boolean register(FrameGraph3D graph, boolean debug, FrameGraph2D.ResourceHandle target,
            Supplier<FrameGraph2D.PassExecutor> executor) {
        if (!debug) {
            return false;
        }
        graph.addPass("debug-visualizer", FrameGraph3D.PassKind.POST_FX, executor.get()).writes(target).sideEffect();
        return true;
    }

    /**
     * Wählt den Modus.
     *
     * @param newMode Modus
     */
    public void setMode(Mode newMode) {
        this.mode = java.util.Objects.requireNonNull(newMode, "mode");
    }

    /**
     * GL-Programm der letzten Ausführung.
     *
     * @return Programm-ID
     */
    public int programId() {
        return programId;
    }

    /**
     * Zeichnet das Overlay.
     *
     * @param in        Eingaben
     * @param width     Breite
     * @param height    Höhe
     * @param targetFbo Ziel
     */
    public void render(Inputs in, int width, int height, int targetFbo) {
        ShaderProgram p = program.begin(targetFbo, width, height);
        programId = p.getProgramId();
        program.texture(0, "uScene", in.scene());
        program.texture(1, "uDepth", in.viewDepth());
        program.texture(2, "uCounts", in.lightCounts());
        program.texture(3, "uHiZ", in.hiZ());
        p.setUniformInt("uMode", mode.ordinal());
        p.setUniformInt("uTilesX", in.tilesX());
        p.setUniformInt("uTilesY", in.tilesY());
        p.setUniformInt("uSlices", in.slices());
        p.setUniformInt("uMip", in.mip());
        p.setUniformFloat("uNear", in.near());
        p.setUniformFloat("uFar", in.far());
        p.setUniformVec4("uSplits", in.splits()[0], in.splits()[1], in.splits()[2], in.splits()[3]);
        p.setUniformVec2("uSize", width, height);
        program.draw();
    }

    @Override
    public void close() {
        program.close();
    }
}
