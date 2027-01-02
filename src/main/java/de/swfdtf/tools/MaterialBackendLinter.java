package de.swfdtf.tools;

import de.swfdtf.tools.ShaderGraphDocument.Link;
import de.swfdtf.tools.ShaderGraphDocument.Node;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Material-Kompatibilitätsprüfer beim Wechsel zwischen Vulkan- und OpenGL-Backends ({@code #4679}).
 *
 * <p>Untersucht einen {@link ShaderGraphDocument} auf die 12 Vulkan-exklusiven Knotentypen (z. B. Ray-Query,
 * Fragment-Shader-Interlock, Bindless-Sampling, Buffer-Device-Address, Subgroup-Operationen, Meshlet-ID, VRS,
 * Sparse-Residency, Debug-Printf), meldet die jeweils benötigte Vulkan-Extension und schlägt für OpenGL-,
 * OpenGL-ES- und WebGL-Backends konkrete Ersatzknoten vor.</p>
 */
public final class MaterialBackendLinter {

    /** Ziel-Render-Backend für die Kompatibilitätsprüfung. */
    public enum TargetBackend {
        /** Vulkan 1.3 mit Erweiterungen (alle Vulkan-Knoten verfügbar). */
        VULKAN_1_3,
        /** OpenGL 3.3 Core (keine Vulkan-exklusiven Knoten). */
        OPENGL_3_3,
        /** OpenGL 4.6 Core (keine Vulkan-exklusiven Knoten). */
        OPENGL_4_6,
        /** OpenGL ES 3.0 (keine Vulkan-exklusiven Knoten). */
        OPENGLES_3_0,
        /** WebGL 2.0 (keine Vulkan-exklusiven Knoten). */
        WEBGL_2
    }

    /** Schweregrad eines Linter-Befunds. */
    public enum Severity {
        /** Knoten ist auf dem Ziel-Backend nicht ausführbar und erfordert einen Ersatzknoten. */
        ERROR,
        /** Knoten läuft nur mit Qualitäts- oder Funktionsverlust über Fallback. */
        WARNING
    }

    /**
     * Regel für einen Vulkan-exklusiven Shader-Graph-Knoten inklusive GL-Ersatzknoten.
     *
     * @param nodeKind          Vulkan-exklusiver Knotentyp im {@link ShaderGraphDocument}
     * @param requiredExtension benötigte Vulkan-Extension oder Vulkan-Feature
     * @param replacementKind   vorgeschlagener portabler Ersatzknotentyp für OpenGL/WebGL
     * @param fallbackHint      deutschsprachige Erklärung der Fallback-Strategie
     */
    public record VulkanOnlyRule(
            String nodeKind,
            String requiredExtension,
            String replacementKind,
            String fallbackHint
    ) {
        /** Validiert alle Regelfelder. */
        public VulkanOnlyRule {
            Objects.requireNonNull(nodeKind, "nodeKind");
            Objects.requireNonNull(requiredExtension, "requiredExtension");
            Objects.requireNonNull(replacementKind, "replacementKind");
            Objects.requireNonNull(fallbackHint, "fallbackHint");
        }
    }

    /**
     * Einzelner Befund des Kompatibilitätsprüfers an einem konkreten Knoten.
     *
     * @param nodeId            Knoten-ID im geprüften Graphen
     * @param nodeKind          gefundener Vulkan-only-Knotentyp
     * @param severity          Schweregrad
     * @param requiredExtension benötigte Vulkan-Extension
     * @param replacementKind   vorgeschlagener Ersatzknoten
     * @param fallbackHint      Fallback-Hinweis
     */
    public record Finding(
            int nodeId,
            String nodeKind,
            Severity severity,
            String requiredExtension,
            String replacementKind,
            String fallbackHint
    ) {
        /** Validiert alle Felder des Befunds. */
        public Finding {
            Objects.requireNonNull(nodeKind, "nodeKind");
            Objects.requireNonNull(severity, "severity");
            Objects.requireNonNull(requiredExtension, "requiredExtension");
            Objects.requireNonNull(replacementKind, "replacementKind");
            Objects.requireNonNull(fallbackHint, "fallbackHint");
        }
    }

    /**
     * Ergebnisbericht einer Backend-Kompatibilitätsprüfung.
     *
     * @param target   geprüftes Ziel-Backend
     * @param findings Liste aller Befunde in Knoten-Reihenfolge
     */
    public record LintReport(TargetBackend target, List<Finding> findings) {
        /** Prüft das Ziel-Backend und kopiert die Befundliste defensiv. */
        public LintReport {
            Objects.requireNonNull(target, "target");
            findings = List.copyOf(Objects.requireNonNull(findings, "findings"));
        }

        /**
         * Meldet, ob der Graph ohne Fehler auf dem Ziel-Backend lauffähig ist.
         *
         * @return {@code true} bei null Fehlern
         */
        public boolean isCompatible() {
            return errorCount() == 0;
        }

        /**
         * Zählt alle Befunde mit Schweregrad {@link Severity#ERROR}.
         *
         * @return Fehleranzahl
         */
        public int errorCount() {
            int count = 0;
            for (Finding f : findings) {
                if (f.severity() == Severity.ERROR) {
                    count++;
                }
            }
            return count;
        }

        /**
         * Liefert alle Befunde zu einem bestimmten Knotentyp.
         *
         * @param nodeKind gesuchter Knotentyp
         * @return gefilterte Befunde
         */
        public List<Finding> findingsForKind(String nodeKind) {
            Objects.requireNonNull(nodeKind, "nodeKind");
            List<Finding> result = new ArrayList<>();
            for (Finding f : findings) {
                if (f.nodeKind().equals(nodeKind)) {
                    result.add(f);
                }
            }
            return List.copyOf(result);
        }
    }

    private static final Map<String, VulkanOnlyRule> RULES = buildRules();

    /**
     * Erzeugt einen {@code MaterialBackendLinter}.
     */
    public MaterialBackendLinter() {
    }

    /**
     * Liefert alle 12 hinterlegten Vulkan-only-Regeln inklusive ihrer GL-Ersatzknoten.
     *
     * @return unveränderliche Regel-Map ({@code nodeKind -> VulkanOnlyRule})
     */
    public static Map<String, VulkanOnlyRule> vulkanOnlyRules() {
        return RULES;
    }

    /**
     * Prüft einen Shader-Graphen auf Inkompatibilitäten gegenüber dem gewählten Ziel-Backend.
     *
     * @param document zu prüfender Shader-Graph
     * @param target   Ziel-Backend
     * @return Linter-Bericht mit allen erkannten Vulkan-only-Knoten und Ersatzvorschlägen
     */
    public LintReport lint(ShaderGraphDocument document, TargetBackend target) {
        Objects.requireNonNull(document, "document");
        Objects.requireNonNull(target, "target");
        if (target == TargetBackend.VULKAN_1_3) {
            return new LintReport(target, List.of());
        }
        List<Finding> findings = new ArrayList<>();
        for (Node node : document.nodes()) {
            VulkanOnlyRule rule = RULES.get(node.kind());
            if (rule != null) {
                findings.add(new Finding(
                        node.id(),
                        node.kind(),
                        Severity.ERROR,
                        rule.requiredExtension(),
                        rule.replacementKind(),
                        rule.fallbackHint()));
            }
        }
        return new LintReport(target, findings);
    }

    /**
     * Erstellt eine portierbare Kopie des Shader-Graphen, in der alle für {@code target} nicht unterstützten
     * Vulkan-only-Knoten durch ihre vorgeschlagenen Ersatzknoten ersetzt wurden.
     *
     * @param document Ausgangsgraph
     * @param target   Ziel-Backend
     * @return neuer Graph mit eingesetzten Fallback-Knoten
     */
    public ShaderGraphDocument applyFallbacks(ShaderGraphDocument document, TargetBackend target) {
        Objects.requireNonNull(document, "document");
        Objects.requireNonNull(target, "target");
        ShaderGraphDocument copy = new ShaderGraphDocument();
        Map<Integer, Integer> idMap = new LinkedHashMap<>();
        for (Node node : document.nodes()) {
            String kind = node.kind();
            if (target != TargetBackend.VULKAN_1_3) {
                VulkanOnlyRule rule = RULES.get(kind);
                if (rule != null) {
                    kind = rule.replacementKind();
                }
            }
            int newId = copy.addNode(kind, node.output(), node.inputs(), node.values());
            idMap.put(node.id(), newId);
        }
        for (Link link : document.links()) {
            copy.connect(idMap.get(link.from()), idMap.get(link.to()), link.input());
        }
        return copy;
    }

    private static Map<String, VulkanOnlyRule> buildRules() {
        List<VulkanOnlyRule> list = List.of(
                new VulkanOnlyRule(
                        "ray_query_shadow",
                        "VK_KHR_ray_query",
                        "shadow_map_sample",
                        "Inline-Ray-Query-Schatten auf OpenGL durch kaskadierte Shadow-Map-Abtastung ersetzen."),
                new VulkanOnlyRule(
                        "ray_query_reflection",
                        "VK_KHR_ray_query",
                        "ssr_reflection",
                        "Ray-traced-Reflexionen durch Screen-Space-Reflections plus Reflection-Probe ersetzen."),
                new VulkanOnlyRule(
                        "ray_query_ao",
                        "VK_KHR_ray_query",
                        "ssao_sample",
                        "Ray-traced-Ambient-Occlusion durch Screen-Space-AO-Abtastung ersetzen."),
                new VulkanOnlyRule(
                        "fragment_interlock_blend",
                        "VK_EXT_fragment_shader_interlock",
                        "alpha_blend_sorted",
                        "Programmierbares Interlock-Blending durch tiefensortiertes Alpha-Blending ersetzen."),
                new VulkanOnlyRule(
                        "bindless_texture_sample",
                        "VK_EXT_descriptor_indexing",
                        "texture_array_sample",
                        "Bindless-Descriptor-Zugriff durch gebundenes GL_TEXTURE_2D_ARRAY ersetzen."),
                new VulkanOnlyRule(
                        "buffer_device_address",
                        "VK_KHR_buffer_device_address",
                        "ssbo_indexed_read",
                        "64-Bit-Device-Address-Zeiger durch indizierten UBO-/SSBO-Pufferzugriff ersetzen."),
                new VulkanOnlyRule(
                        "subgroup_ballot",
                        "VK_KHR_shader_subgroup_ballot",
                        "workgroup_shared_reduce",
                        "Subgroup-Ballot durch Workgroup-Shared-Memory-Reduktion ersetzen."),
                new VulkanOnlyRule(
                        "subgroup_shuffle",
                        "VK_KHR_shader_subgroup_shuffle",
                        "workgroup_shared_exchange",
                        "Subgroup-Shuffle durch Datenaustausch über Shared-Memory ersetzen."),
                new VulkanOnlyRule(
                        "meshlet_primitive_id",
                        "VK_EXT_mesh_shader",
                        "vertex_pull_id",
                        "Mesh-Shader-Meshlet-ID durch klassischen Vertex-Pulling-/DrawID-Pfad ersetzen."),
                new VulkanOnlyRule(
                        "vrs_shading_rate",
                        "VK_KHR_fragment_shading_rate",
                        "full_rate_shading",
                        "Variable-Rate-Shading-Abfrage durch konstante Vollraten-Schattierung ersetzen."),
                new VulkanOnlyRule(
                        "sparse_residency_sample",
                        "sparseResidencyImage2D",
                        "mip_clamped_sample",
                        "Sparse-Residency-Texturzugriff durch Mip-geklemmtes Standard-Sampling ersetzen."),
                new VulkanOnlyRule(
                        "shader_debug_printf",
                        "VK_KHR_shader_non_semantic_info",
                        "debug_color_output",
                        "Vulkan-Debug-Printf durch Debug-Farbausgabe im Fragment-Shader ersetzen.")
        );
        Map<String, VulkanOnlyRule> map = new LinkedHashMap<>();
        for (VulkanOnlyRule rule : list) {
            map.put(rule.nodeKind(), rule);
        }
        return Collections.unmodifiableMap(map);
    }
}
