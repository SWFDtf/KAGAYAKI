package de.swfdtf.graphics;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL43;

import java.util.Objects;

/**
 * Debug-Marker für Render-Graph-Pässe ({@code #1510}): hierarchische Klartext-Gruppen über
 * {@link DebugUtilsBackend} – für OpenGL per {@code glPushDebugGroup} ({@code KHR_debug}), für Vulkan per
 * {@code vkCmdBeginDebugUtilsLabelEXT} eines entsprechenden Backends. Ohne Unterstützung (macOS-OpenGL) wirkungslos.
 */
public final class GpuDebugMarker {

    /** Offene Gruppe; {@link #close()} beendet sie. */
    public interface Group extends AutoCloseable {
        @Override
        void close();
    }

    private final DebugUtilsBackend backend;

    /**
     * Erzeugt einen Marker.
     *
     * @param backend Ziel oder {@code null} für wirkungslose Marker
     */
    public GpuDebugMarker(DebugUtilsBackend backend) {
        this.backend = backend;
    }

    /**
     * Marker für den aktuellen GL-Kontext; wirkungslos ohne {@code KHR_debug}/GL 4.3.
     *
     * @return Marker
     */
    public static GpuDebugMarker openGl() {
        if (!GL.getCapabilities().GL_KHR_debug && !GL.getCapabilities().OpenGL43) {
            return new GpuDebugMarker(null);
        }
        return new GpuDebugMarker(new DebugUtilsBackend() {
            @Override
            public void setObjectName(VulkanObjectType type, long handle, String name) {
                // GL-Objektnamen sind nicht Teil dieses Markers.
            }

            @Override
            public void beginLabel(String name) {
                GL43.glPushDebugGroup(GL43.GL_DEBUG_SOURCE_APPLICATION, 0, name);
            }

            @Override
            public void endLabel() {
                GL43.glPopDebugGroup();
            }
        });
    }

    /**
     * Ob Marker wirklich ankommen.
     *
     * @return {@code true} mit Backend
     */
    public boolean isActive() {
        return backend != null;
    }

    /**
     * Öffnet eine (verschachtelbare) Gruppe.
     *
     * @param name Klartextname
     * @return Gruppe
     */
    public Group group(String name) {
        Objects.requireNonNull(name, "name");
        if (backend == null) {
            return () -> { };
        }
        backend.beginLabel(name);
        return backend::endLabel;
    }

    /**
     * Umhüllt einen Render-Graph-Pass mit einer Gruppe seines Namens.
     *
     * @param inner Pass
     * @return annotierter Pass
     */
    public FrameGraph2D.PassExecutor labeled(FrameGraph2D.PassExecutor inner) {
        return context -> {
            try (Group ignored = group(context.passName())) {
                inner.execute(context);
            }
        };
    }
}
