package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Material-Domänen, Blend-Modi, Master-Knoten-Definitionen und automatische Render-Queue-Zuordnung
 * ({@code #4676}).
 *
 * <p>Jede Domäne definiert die zulässigen {@link BlendMode Blend-Modi}, ihren zugehörigen Master-Knoten
 * ({@link MasterNodeSpec}) und wählt über {@link #defaultQueue(BlendMode)} automatisch die passende
 * {@link RenderQueue}: Post-Process-Materialien landen stets im {@link RenderQueue#POST_STACK},
 * Decal-Materialien im {@link RenderQueue#DECAL_PASS}, UI-Materialien im {@link RenderQueue#UI_OVERLAY}
 * und Sprite-Materialien in der {@link RenderQueue#SPRITE_LAYER}.</p>
 */
public enum MaterialDomain {

    /** Physikalisch beleuchtete 3D-Oberfläche (PBR-G-Buffer / Forward+). */
    SURFACE(
            "master_surface",
            EnumSet.of(BlendMode.OPAQUE, BlendMode.MASKED, BlendMode.TRANSLUCENT,
                    BlendMode.ADDITIVE, BlendMode.MODULATE),
            List.of(
                    new MasterNodeInput("base_color", "FLOAT3", true),
                    new MasterNodeInput("metallic", "FLOAT1", false),
                    new MasterNodeInput("roughness", "FLOAT1", false),
                    new MasterNodeInput("normal", "FLOAT3", false),
                    new MasterNodeInput("emissive", "FLOAT3", false),
                    new MasterNodeInput("ambient_occlusion", "FLOAT1", false),
                    new MasterNodeInput("opacity", "FLOAT1", false)
            )
    ),

    /** Unbeleuchtete 3D-Oberfläche (Emission, Skybox, VFX-Meshes). */
    UNLIT(
            "master_unlit",
            EnumSet.of(BlendMode.OPAQUE, BlendMode.MASKED, BlendMode.TRANSLUCENT,
                    BlendMode.ADDITIVE, BlendMode.MODULATE),
            List.of(
                    new MasterNodeInput("emissive_color", "FLOAT3", true),
                    new MasterNodeInput("opacity", "FLOAT1", false)
            )
    ),

    /** Projiziertes Oberflächen-Decal auf bestehende G-Buffer-Geometrie. */
    DECAL(
            "master_decal",
            EnumSet.of(BlendMode.TRANSLUCENT, BlendMode.MODULATE, BlendMode.ADDITIVE),
            List.of(
                    new MasterNodeInput("base_color", "FLOAT3", true),
                    new MasterNodeInput("normal", "FLOAT3", false),
                    new MasterNodeInput("roughness", "FLOAT1", false),
                    new MasterNodeInput("opacity", "FLOAT1", true)
            )
    ),

    /** Vollbild-Nachbearbeitung im Post-Processing-Stack. */
    POST_PROCESS(
            "master_post_process",
            EnumSet.of(BlendMode.OPAQUE, BlendMode.TRANSLUCENT, BlendMode.ADDITIVE),
            List.of(
                    new MasterNodeInput("scene_color", "FLOAT3", true),
                    new MasterNodeInput("blend_weight", "FLOAT1", false)
            )
    ),

    /** Benutzeroberflächen-Material im Screen-/HUD-Overlay. */
    UI(
            "master_ui",
            EnumSet.of(BlendMode.OPAQUE, BlendMode.MASKED, BlendMode.TRANSLUCENT,
                    BlendMode.PREMULTIPLIED_ALPHA, BlendMode.ADDITIVE),
            List.of(
                    new MasterNodeInput("color", "FLOAT3", true),
                    new MasterNodeInput("alpha", "FLOAT1", true)
            )
    ),

    /** 2D-Sprite-Material für Bühnenfiguren, Kacheln und 2D-Effekte. */
    SPRITE(
            "master_sprite",
            EnumSet.of(BlendMode.OPAQUE, BlendMode.MASKED, BlendMode.TRANSLUCENT,
                    BlendMode.PREMULTIPLIED_ALPHA, BlendMode.ADDITIVE),
            List.of(
                    new MasterNodeInput("albedo", "FLOAT4", true),
                    new MasterNodeInput("normal", "FLOAT3", false),
                    new MasterNodeInput("emissive", "FLOAT3", false)
            )
    );

    /** Mischmodus eines Materials. */
    public enum BlendMode {
        /** Vollständig deckend, Tiefenschreibzugriff aktiv. */
        OPAQUE,
        /** Alpha-Test / Cutout ohne Teiltransparenz. */
        MASKED,
        /** Standard-Alpha-Blending ({@code srcAlpha, 1 - srcAlpha}). */
        TRANSLUCENT,
        /** Additives Licht-Blending ({@code srcAlpha, 1}). */
        ADDITIVE,
        /** Multiplikatives Abdunkeln ({@code dstColor, 0}). */
        MODULATE,
        /** Vormultipliziertes Alpha ({@code 1, 1 - srcAlpha}) für 2D/UI. */
        PREMULTIPLIED_ALPHA
    }

    /** Ziel-Render-Queue in aufsteigender Ausführungsreihenfolge. */
    public enum RenderQueue {
        /** Deckende 3D-Geometrie. */
        OPAQUE_GEOMETRY(1000),
        /** Alpha-getestete 3D-Geometrie (Cutout). */
        ALPHA_TEST(2000),
        /** Deferred-/Forward-Decal-Pass auf bereits gezeichneter Geometrie. */
        DECAL_PASS(2500),
        /** Sortierte transparente 3D-Geometrie. */
        TRANSPARENT_GEOMETRY(3000),
        /** Post-Processing-Stack nach dem Szenen-Rendering. */
        POST_STACK(4000),
        /** 2D-Sprite-Ebene. */
        SPRITE_LAYER(4500),
        /** UI- und HUD-Overlay als letzter Schritt. */
        UI_OVERLAY(5000);

        private final int sortOrder;

        RenderQueue(int sortOrder) {
            this.sortOrder = sortOrder;
        }

        /**
         * Liefert die numerische Sortierpriorität der Queue.
         *
         * @return Sortierwert (kleinere Werte laufen früher)
         */
        public int sortOrder() {
            return sortOrder;
        }
    }

    /**
     * Eingangsport eines Domänen-Master-Knotens.
     *
     * @param name      Portname
     * @param valueType Typbezeichnung (z. B. {@code FLOAT3})
     * @param required  ob der Port belegt sein muss
     */
    public record MasterNodeInput(String name, String valueType, boolean required) {
        /** Prüft Name und Typ auf Nicht-Null. */
        public MasterNodeInput {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(valueType, "valueType");
        }
    }

    /**
     * Beschreibung des Master-Knotens einer Material-Domäne.
     *
     * @param domain   zugehörige Domäne
     * @param nodeKind Knotentyp im Shader-Graph
     * @param inputs   Eingangsports des Master-Knotens
     */
    public record MasterNodeSpec(MaterialDomain domain, String nodeKind, List<MasterNodeInput> inputs) {
        /** Prüft die Komponenten und kopiert die Eingangsliste defensiv. */
        public MasterNodeSpec {
            Objects.requireNonNull(domain, "domain");
            Objects.requireNonNull(nodeKind, "nodeKind");
            inputs = List.copyOf(Objects.requireNonNull(inputs, "inputs"));
        }
    }

    /**
     * Deskriptor eines Materials mit Domäne und Blend-Modus.
     *
     * @param name      eindeutiger Materialname
     * @param domain    Material-Domäne
     * @param blendMode Mischmodus (muss von {@code domain} unterstützt werden)
     */
    public record MaterialDescriptor(String name, MaterialDomain domain, BlendMode blendMode) {
        /** Validiert Name, Domäne und die Verträglichkeit des Blend-Modus. */
        public MaterialDescriptor {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(domain, "domain");
            Objects.requireNonNull(blendMode, "blendMode");
            if (name.isBlank()) {
                throw new IllegalArgumentException("Materialname darf nicht leer sein");
            }
            if (!domain.supportsBlendMode(blendMode)) {
                throw new IllegalArgumentException(
                        "Blend-Modus " + blendMode + " wird von Domäne " + domain + " nicht unterstützt");
            }
        }

        /**
         * Ermittelt die automatische Render-Queue für dieses Material.
         *
         * @return Ziel-Render-Queue
         */
        public RenderQueue resolveQueue() {
            return domain.defaultQueue(blendMode);
        }
    }

    /**
     * Verteilt Materialien anhand ihrer Domäne und ihres Blend-Modus automatisch in Render-Queues.
     */
    public static final class QueueRouter {

        private final Map<RenderQueue, List<MaterialDescriptor>> buckets = new EnumMap<>(RenderQueue.class);
        private final Map<String, RenderQueue> queueByMaterial = new LinkedHashMap<>();

        /**
         * Erzeugt einen Router und ordnet die übergebenen Materialien direkt ein.
         *
         * @param materials einzuordnende Materialien
         */
        public QueueRouter(Collection<MaterialDescriptor> materials) {
            Objects.requireNonNull(materials, "materials");
            for (RenderQueue queue : RenderQueue.values()) {
                buckets.put(queue, new ArrayList<>());
            }
            for (MaterialDescriptor material : materials) {
                register(material);
            }
        }

        /**
         * Erzeugt einen leeren Queue-Router.
         */
        public QueueRouter() {
            this(List.of());
        }

        /**
         * Ordnet ein einzelnes Material seiner automatischen Render-Queue zu.
         *
         * @param material Materialdeskriptor
         * @return zugewiesene Render-Queue
         * @throws IllegalArgumentException bei doppeltem Materialnamen
         */
        public RenderQueue register(MaterialDescriptor material) {
            Objects.requireNonNull(material, "material");
            if (queueByMaterial.containsKey(material.name())) {
                throw new IllegalArgumentException("Material bereits registriert: " + material.name());
            }
            RenderQueue queue = material.resolveQueue();
            buckets.get(queue).add(material);
            queueByMaterial.put(material.name(), queue);
            return queue;
        }

        /**
         * Liefert alle Materialien einer bestimmten Render-Queue in Einfügereihenfolge.
         *
         * @param queue Ziel-Queue
         * @return unveränderliche Materialliste
         */
        public List<MaterialDescriptor> materialsIn(RenderQueue queue) {
            Objects.requireNonNull(queue, "queue");
            return List.copyOf(buckets.get(queue));
        }

        /**
         * Liefert die zugeordnete Render-Queue eines registrierten Materials.
         *
         * @param materialName Materialname
         * @return zugewiesene Queue oder {@code null}, falls unbekannt
         */
        public RenderQueue queueOf(String materialName) {
            Objects.requireNonNull(materialName, "materialName");
            return queueByMaterial.get(materialName);
        }

        /**
         * Liefert alle belegten Queues in Ausführungsreihenfolge.
         *
         * @return unveränderliche Liste der aktiven Queues
         */
        public List<RenderQueue> activeQueuesInOrder() {
            List<RenderQueue> active = new ArrayList<>();
            for (RenderQueue queue : RenderQueue.values()) {
                if (!buckets.get(queue).isEmpty()) {
                    active.add(queue);
                }
            }
            return Collections.unmodifiableList(active);
        }
    }

    private final String masterNodeKind;
    private final Set<BlendMode> supportedBlendModes;
    private final List<MasterNodeInput> masterInputs;

    MaterialDomain(String masterNodeKind, Set<BlendMode> supportedBlendModes, List<MasterNodeInput> masterInputs) {
        this.masterNodeKind = masterNodeKind;
        this.supportedBlendModes = Collections.unmodifiableSet(EnumSet.copyOf(supportedBlendModes));
        this.masterInputs = List.copyOf(masterInputs);
    }

    /**
     * Liefert die Master-Knoten-Spezifikation für diese Domäne.
     *
     * @return Master-Knoten-Beschreibung
     */
    public MasterNodeSpec masterNode() {
        return new MasterNodeSpec(this, masterNodeKind, masterInputs);
    }

    /**
     * Liefert alle in dieser Domäne erlaubten Blend-Modi.
     *
     * @return unveränderliche Menge der unterstützten Blend-Modi
     */
    public Set<BlendMode> supportedBlendModes() {
        return supportedBlendModes;
    }

    /**
     * Prüft, ob ein Blend-Modus in dieser Domäne zulässig ist.
     *
     * @param blendMode zu prüfender Blend-Modus
     * @return {@code true}, wenn unterstützt
     */
    public boolean supportsBlendMode(BlendMode blendMode) {
        Objects.requireNonNull(blendMode, "blendMode");
        return supportedBlendModes.contains(blendMode);
    }

    /**
     * Wählt automatisch die Render-Queue für diese Domäne und den angegebenen Blend-Modus.
     *
     * @param blendMode gewählter Blend-Modus
     * @return Ziel-Render-Queue
     * @throws IllegalArgumentException wenn der Blend-Modus für diese Domäne ungültig ist
     */
    public RenderQueue defaultQueue(BlendMode blendMode) {
        Objects.requireNonNull(blendMode, "blendMode");
        if (!supportsBlendMode(blendMode)) {
            throw new IllegalArgumentException(
                    "Blend-Modus " + blendMode + " ist für Domäne " + this + " nicht erlaubt");
        }
        return switch (this) {
            case POST_PROCESS -> RenderQueue.POST_STACK;
            case DECAL -> RenderQueue.DECAL_PASS;
            case UI -> RenderQueue.UI_OVERLAY;
            case SPRITE -> RenderQueue.SPRITE_LAYER;
            case SURFACE, UNLIT -> surfaceQueue(blendMode);
        };
    }

    private static RenderQueue surfaceQueue(BlendMode blendMode) {
        return switch (blendMode) {
            case OPAQUE -> RenderQueue.OPAQUE_GEOMETRY;
            case MASKED -> RenderQueue.ALPHA_TEST;
            case TRANSLUCENT, ADDITIVE, MODULATE, PREMULTIPLIED_ALPHA -> RenderQueue.TRANSPARENT_GEOMETRY;
        };
    }

    /**
     * Gibt an, ob Materialien dieser Domäne bei dem angegebenen Blend-Modus in den Tiefenpuffer schreiben.
     *
     * @param blendMode gewählter Blend-Modus
     * @return {@code true}, wenn Depth-Write aktiv ist
     */
    public boolean writesDepth(BlendMode blendMode) {
        Objects.requireNonNull(blendMode, "blendMode");
        return (this == SURFACE || this == UNLIT)
                && (blendMode == BlendMode.OPAQUE || blendMode == BlendMode.MASKED);
    }
}
