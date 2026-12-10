package de.swfdtf.graphics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Breadcrumb-Marker für die Device-Lost-Diagnose ({@code #4648}): Vor und nach jedem Pass wird ein Marker
 * geschrieben ({@code vkCmdWriteBufferMarkerAMD} bzw. {@code vkCmdSetCheckpointNV}); nach {@code VK_ERROR_DEVICE_LOST}
 * verrät der letzte gelesene Marker, welcher Pass die GPU zum Absturz brachte.
 *
 * <p>Ohne Treiber-Erweiterung bleibt nur {@link Backend#CPU_SUBMISSION}: dann kennt man nur den zuletzt
 * <em>eingereichten</em> Pass, nicht den zuletzt ausgeführten.</p>
 */
public final class BreadcrumbTrail {

    /** Quelle der Marker. */
    public enum Backend {
        /** {@code VK_AMD_buffer_marker}. */
        AMD_BUFFER_MARKER("VK_AMD_buffer_marker"),
        /** {@code VK_NV_device_diagnostic_checkpoints}. */
        NV_CHECKPOINTS("VK_NV_device_diagnostic_checkpoints"),
        /** Rückfall ohne GPU-Marker: nur CPU-seitige Einreichung. */
        CPU_SUBMISSION(null);

        private final String extension;

        Backend(String extension) {
            this.extension = extension;
        }

        /**
         * Liefert den Namen der Vulkan-Erweiterung.
         *
         * @return Erweiterungsname oder {@code null} beim CPU-Rückfall
         */
        public String extension() {
            return extension;
        }

        /**
         * Wählt das beste verfügbare Backend (AMD vor NV vor CPU).
         *
         * @param deviceExtensions aktivierte Geräteerweiterungen
         * @return Backend
         */
        public static Backend select(Collection<String> deviceExtensions) {
            if (deviceExtensions.contains(AMD_BUFFER_MARKER.extension)) {
                return AMD_BUFFER_MARKER;
            }
            if (deviceExtensions.contains(NV_CHECKPOINTS.extension)) {
                return NV_CHECKPOINTS;
            }
            return CPU_SUBMISSION;
        }
    }

    private static final int RING = 32;

    private final Backend backend;
    private final Deque<String> recent = new ArrayDeque<>();
    private String running;
    private String lastCompleted;

    /**
     * Erzeugt einen Trail.
     *
     * @param backend Marker-Backend
     */
    public BreadcrumbTrail(Backend backend) {
        this.backend = Objects.requireNonNull(backend, "backend");
    }

    /**
     * Schreibt den Start-Marker eines Passes.
     *
     * @param pass Pass-Name
     */
    public synchronized void begin(String pass) {
        running = pass;
        recent.addLast("begin " + pass);
        while (recent.size() > RING) {
            recent.removeFirst();
        }
    }

    /**
     * Schreibt den End-Marker des laufenden Passes.
     *
     * @param pass Pass-Name
     */
    public synchronized void end(String pass) {
        lastCompleted = pass;
        if (pass.equals(running)) {
            running = null;
        }
        recent.addLast("end " + pass);
        while (recent.size() > RING) {
            recent.removeFirst();
        }
    }

    /**
     * Umhüllt einen Render-Graph-Pass-Executor mit Begin/End-Markern.
     *
     * @param inner eigentlicher Executor
     * @return markierender Executor
     */
    public FrameGraph2D.PassExecutor tracked(FrameGraph2D.PassExecutor inner) {
        return context -> {
            begin(context.passName());
            inner.execute(context);
            end(context.passName());
        };
    }

    /**
     * Liefert den Pass, der gerade lief (Start-, aber kein End-Marker).
     *
     * @return Pass-Name oder {@code null}
     */
    public synchronized String runningPass() {
        return running;
    }

    /**
     * Liefert den zuletzt vollständig abgeschlossenen Pass.
     *
     * @return Pass-Name oder {@code null}
     */
    public synchronized String lastCompletedPass() {
        return lastCompleted;
    }

    /**
     * Liefert die letzten Marker (max. 32), älteste zuerst.
     *
     * @return Markerliste
     */
    public synchronized List<String> recentMarkers() {
        return new ArrayList<>(recent);
    }

    /**
     * Liefert das Marker-Backend.
     *
     * @return Backend
     */
    public Backend backend() {
        return backend;
    }

    /** Verwirft alle Marker (nach einem Neustart). */
    public synchronized void reset() {
        recent.clear();
        running = null;
        lastCompleted = null;
    }
}
