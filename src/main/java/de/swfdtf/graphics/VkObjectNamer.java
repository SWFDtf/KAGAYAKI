package de.swfdtf.graphics;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToIntFunction;

/**
 * Ressourcen-Debugnamen und Command-Labels ({@code #4646}): Jedes über den Namer erzeugte Vulkan-Objekt (Images,
 * Buffer, Pipelines, …) erhält automatisch einen {@code vkSetDebugUtilsObjectNameEXT}-Namen — ohne expliziten
 * Namen einen generierten ({@code image_3}). Pro Render-Graph-Pass entsteht ein verschachteltes Label
 * ({@link #labeled(FrameGraph2D.PassExecutor)}, {@link #scope(String)}).
 *
 * <p>Nicht threadsicher: ein Namer gehört zu einem Aufzeichnungs-Thread.</p>
 */
public final class VkObjectNamer {

    /** Label-Scope; schließt das Label bei {@link #close()}. */
    public final class Scope implements AutoCloseable {
        private boolean closed;

        private Scope() {
        }

        /** Beendet das Label. */
        @Override
        public void close() {
            if (!closed) {
                closed = true;
                depth--;
                backend.endLabel();
            }
        }
    }

    private final VulkanDevice device;
    private final DebugUtilsBackend backend;
    private final Map<Long, VulkanObjectType> named = new HashMap<>();
    private final Map<VulkanObjectType, Integer> counters = new EnumMap<>(VulkanObjectType.class);
    private int depth;

    /**
     * Erzeugt den Namer.
     *
     * @param device Gerät, über das Objekte erzeugt werden
     * @param backend Debug-Utils-Backend
     */
    public VkObjectNamer(VulkanDevice device, DebugUtilsBackend backend) {
        this.device = Objects.requireNonNull(device, "device");
        this.backend = Objects.requireNonNull(backend, "backend");
    }

    /**
     * Erzeugt ein Objekt und benennt es.
     *
     * @param type Objekttyp
     * @param name Anzeigename oder {@code null} für einen generierten Namen
     * @return Handle
     */
    public long create(VulkanObjectType type, String name) {
        long handle = device.createObject(type);
        name(type, handle, name);
        return handle;
    }

    /**
     * Benennt ein extern erzeugtes Objekt.
     *
     * @param type Objekttyp
     * @param handle Handle
     * @param name Anzeigename oder {@code null} für einen generierten Namen
     */
    public void name(VulkanObjectType type, long handle, String name) {
        String label = name;
        if (label == null || label.isBlank()) {
            int n = counters.merge(type, 1, Integer::sum);
            label = type.name().toLowerCase(java.util.Locale.ROOT) + "_" + n;
        }
        backend.setObjectName(type, handle, label);
        named.put(handle, type);
    }

    /**
     * Zerstört ein Objekt und entfernt es aus der Buchführung.
     *
     * @param handle Handle
     */
    public void destroy(long handle) {
        named.remove(handle);
        device.destroyObject(handle);
    }

    /**
     * Liefert die Zahl benannter, lebender Objekte eines Typs.
     *
     * @param type Objekttyp
     * @return Anzahl
     */
    public int namedCount(VulkanObjectType type) {
        int n = 0;
        for (VulkanObjectType t : named.values()) {
            n += t == type ? 1 : 0;
        }
        return n;
    }

    /**
     * Berechnet den Anteil benannter Objekte der angegebenen Typen gegenüber den insgesamt lebenden.
     *
     * @param liveCount Quelle der Gesamtzahl lebender Objekte je Typ (z. B. {@code driver::liveCount})
     * @param types betrachtete Typen
     * @return Anteil in [0, 1]; 1, wenn keine Objekte leben
     */
    public double coverage(ToIntFunction<VulkanObjectType> liveCount, VulkanObjectType... types) {
        int live = 0;
        int namedLive = 0;
        for (VulkanObjectType t : types) {
            live += liveCount.applyAsInt(t);
            namedLive += namedCount(t);
        }
        return live == 0 ? 1.0 : Math.min(1.0, (double) namedLive / live);
    }

    /**
     * Öffnet ein verschachteltes Label ({@code vkCmdBeginDebugUtilsLabelEXT}).
     *
     * @param name Label-Name
     * @return Scope, der per {@code close()} das Label beendet
     */
    public Scope scope(String name) {
        depth++;
        backend.beginLabel(name);
        return new Scope();
    }

    /**
     * Liefert die aktuelle Verschachtelungstiefe offener Labels.
     *
     * @return Tiefe
     */
    public int openDepth() {
        return depth;
    }

    /**
     * Umhüllt einen Render-Graph-Pass-Executor: Pro Ausführung wird ein Label mit dem Pass-Namen geöffnet.
     *
     * @param inner eigentlicher Executor
     * @return Executor mit Label
     */
    public FrameGraph2D.PassExecutor labeled(FrameGraph2D.PassExecutor inner) {
        return context -> {
            Scope label = scope(context.passName());
            try {
                inner.execute(context);
            } finally {
                label.close();
            }
        };
    }
}
