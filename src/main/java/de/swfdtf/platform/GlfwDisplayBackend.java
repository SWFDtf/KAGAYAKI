package de.swfdtf.platform;

import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

import java.util.ArrayList;
import java.util.List;

/**
 * GLFW-Implementierung von {@link DisplayBackend} ({@code #5451}): konfiguriert dasselbe GLFW-Fenster über
 * {@code glfwSetWindowMonitor} um, sodass der GL-Kontext erhalten bleibt. Aufrufe nur auf dem Haupt-Thread, nach
 * {@code glfwInit}.
 */
public final class GlfwDisplayBackend implements DisplayBackend {

    private final long window;

    /**
     * Erzeugt den Adapter für ein bestehendes Fenster.
     *
     * @param window GLFW-Fensterhandle
     */
    public GlfwDisplayBackend(long window) {
        this.window = window;
    }

    @Override
    public List<Monitor> monitors() {
        PointerBuffer handles = GLFW.glfwGetMonitors();
        List<Monitor> out = new ArrayList<>();
        if (handles == null) {
            return out;
        }
        int[] x = new int[1];
        int[] y = new int[1];
        for (int i = 0; i < handles.limit(); i++) {
            long handle = handles.get(i);
            GLFW.glfwGetMonitorPos(handle, x, y);
            GLFWVidMode mode = GLFW.glfwGetVideoMode(handle);
            String name = GLFW.glfwGetMonitorName(handle);
            out.add(new Monitor(i, name == null ? "monitor-" + i : name, x[0], y[0],
                    mode == null ? 0 : mode.width(), mode == null ? 0 : mode.height(),
                    mode == null ? 0 : mode.refreshRate()));
        }
        return out;
    }

    @Override
    public List<VideoMode> videoModes(int monitorIndex) {
        PointerBuffer handles = GLFW.glfwGetMonitors();
        List<VideoMode> out = new ArrayList<>();
        if (handles == null || monitorIndex < 0 || monitorIndex >= handles.limit()) {
            return out;
        }
        GLFWVidMode.Buffer modes = GLFW.glfwGetVideoModes(handles.get(monitorIndex));
        if (modes != null) {
            for (int i = 0; i < modes.limit(); i++) {
                VideoMode candidate = new VideoMode(modes.get(i).width(), modes.get(i).height(),
                        modes.get(i).refreshRate());
                if (!out.contains(candidate)) {
                    out.add(candidate);
                }
            }
        }
        return out;
    }

    @Override
    public void applyWindowed(int x, int y, int width, int height) {
        GLFW.glfwSetWindowAttrib(window, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
        GLFW.glfwSetWindowMonitor(window, 0L, x, y, width, height, GLFW.GLFW_DONT_CARE);
    }

    @Override
    public void applyBorderless(Monitor monitor) {
        GLFW.glfwSetWindowMonitor(window, 0L, monitor.x(), monitor.y(), monitor.width(), monitor.height(),
                GLFW.GLFW_DONT_CARE);
        GLFW.glfwSetWindowAttrib(window, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
    }

    @Override
    public void applyExclusive(Monitor monitor, VideoMode mode) {
        long handle = GLFW.glfwGetMonitors().get(monitor.index());
        GLFW.glfwSetWindowMonitor(window, handle, 0, 0, mode.width(), mode.height(), mode.refreshHz());
    }

    @Override
    public int[] windowBounds() {
        int[] x = new int[1];
        int[] y = new int[1];
        int[] w = new int[1];
        int[] h = new int[1];
        GLFW.glfwGetWindowPos(window, x, y);
        GLFW.glfwGetWindowSize(window, w, h);
        return new int[] {x[0], y[0], w[0], h[0]};
    }

    @Override
    public long contextHandle() {
        return GLFW.glfwGetCurrentContext();
    }
}
