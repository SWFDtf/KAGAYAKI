package de.swfdtf.ui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Headless Referenz-Implementierung von {@link NativeWindowBackend} ({@code #1223}).
 *
 * <p>Bildet die für Multi-Monitor-Abdocken relevante OpenGL-3.3-Core-Semantik nach: Texturen und Puffer leben in
 * der Share-Group (für alle geteilten Kontexte sichtbar), VAOs nur im erzeugenden Kontext; ein in einem fremden
 * Kontext erzeugtes VAO, nicht erzeugte Namen oder Aufrufe ohne aktuellen Kontext liefern
 * {@link #GL_INVALID_OPERATION}, ungültige Größen {@link #GL_INVALID_VALUE}. Die Framebuffer-Größe ergibt sich aus
 * dem DPI-Faktor des Monitors, auf dem der Fenstermittelpunkt liegt.</p>
 */
public final class SimulatedGlWindowBackend implements NativeWindowBackend {

    private static final class ShareGroup {
        private final Set<Integer> textures = new HashSet<>();
        private final Set<Integer> buffers = new HashSet<>();
        private int nextName = 1;
    }

    private static final class Context {
        private final ShareGroup group;
        private final Map<Integer, Integer> vertexArrays = new HashMap<>();
        private final Deque<Integer> errors = new ArrayDeque<>();
        private int nextVao = 1;
        private int[] viewport = {0, 0, 0, 0};
        private int drawCalls;

        Context(ShareGroup group) {
            this.group = group;
        }
    }

    private static final class Window {
        private int x;
        private int y;
        private int width;
        private int height;
        private final Context context;
        private int swaps;

        Window(int x, int y, int width, int height, Context context) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.context = context;
        }
    }

    private List<MonitorDescriptor> monitors;
    private Runnable monitorListener = () -> {
    };
    private final Map<Long, Window> windows = new HashMap<>();
    private final Deque<Integer> noContextErrors = new ArrayDeque<>();
    private final Set<Long> closing = new HashSet<>();
    private long nextHandle = 0x1000;
    private Window current;

    /**
     * Erzeugt einen simulierten Desktop.
     *
     * @param monitors Monitore (mindestens einer)
     */
    public SimulatedGlWindowBackend(List<MonitorDescriptor> monitors) {
        if (monitors.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Monitor erforderlich");
        }
        this.monitors = List.copyOf(monitors);
    }

    @Override
    public List<MonitorDescriptor> monitors() {
        return monitors;
    }

    @Override
    public long createWindow(String title, int x, int y, int width, int height, long shareWith) {
        Objects.requireNonNull(title, "title");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Fenstergröße muss positiv sein");
        }
        ShareGroup group;
        if (shareWith == 0) {
            group = new ShareGroup();
        } else {
            Window share = windows.get(shareWith);
            if (share == null) {
                throw new IllegalArgumentException("Unbekanntes Share-Fenster " + shareWith);
            }
            group = share.context.group;
        }
        long handle = nextHandle++;
        windows.put(handle, new Window(x, y, width, height, new Context(group)));
        return handle;
    }

    @Override
    public void destroyWindow(long window) {
        Window w = windows.remove(window);
        if (w != null && w == current) {
            current = null;
        }
    }

    @Override
    public void setWindowPosition(long window, int x, int y) {
        Window w = require(window);
        w.x = x;
        w.y = y;
    }

    @Override
    public int[] framebufferSize(long window) {
        Window w = require(window);
        MonitorDescriptor m = monitorAt(w.x + w.width / 2, w.y + w.height / 2);
        return new int[] {Math.round(w.width * m.contentScaleX()), Math.round(w.height * m.contentScaleY())};
    }

    @Override
    public void makeContextCurrent(long window) {
        current = window == 0 ? null : require(window);
    }

    @Override
    public void swapBuffers(long window) {
        require(window).swaps++;
    }

    @Override
    public int createTexture(int width, int height) {
        if (current == null) {
            return noContext();
        }
        if (width <= 0 || height <= 0) {
            current.context.errors.add(GL_INVALID_VALUE);
            return 0;
        }
        int name = current.context.group.nextName++;
        current.context.group.textures.add(name);
        return name;
    }

    @Override
    public int createBuffer(float[] data) {
        if (current == null) {
            return noContext();
        }
        int name = current.context.group.nextName++;
        current.context.group.buffers.add(name);
        return name;
    }

    @Override
    public int createVertexArray(int buffer) {
        if (current == null) {
            return noContext();
        }
        Context c = current.context;
        if (!c.group.buffers.contains(buffer)) {
            c.errors.add(GL_INVALID_OPERATION);
            return 0;
        }
        int name = c.nextVao++;
        c.vertexArrays.put(name, buffer);
        return name;
    }

    @Override
    public void viewport(int x, int y, int width, int height) {
        if (current == null) {
            noContext();
            return;
        }
        if (width < 0 || height < 0) {
            current.context.errors.add(GL_INVALID_VALUE);
            return;
        }
        current.context.viewport = new int[] {x, y, width, height};
    }

    @Override
    public void drawTextured(int vertexArray, int texture, int vertexCount) {
        if (current == null) {
            noContext();
            return;
        }
        Context c = current.context;
        if (vertexCount < 0) {
            c.errors.add(GL_INVALID_VALUE);
        } else if (!c.vertexArrays.containsKey(vertexArray) || !c.group.textures.contains(texture)
                || !c.group.buffers.contains(c.vertexArrays.get(vertexArray))) {
            c.errors.add(GL_INVALID_OPERATION);
        } else {
            c.drawCalls++;
        }
    }

    @Override
    public int getError() {
        Deque<Integer> queue = current == null ? noContextErrors : current.context.errors;
        Integer e = queue.poll();
        return e == null ? GL_NO_ERROR : e;
    }

    /**
     * Liefert die Zahl erfolgreicher Zeichenaufrufe im Kontext eines Fensters (Testhilfe).
     *
     * @param window Handle
     * @return Zeichenaufrufe
     */
    public int drawCalls(long window) {
        return require(window).context.drawCalls;
    }

    /**
     * Liefert die Zahl präsentierter Frames eines Fensters (Testhilfe).
     *
     * @param window Handle
     * @return Swaps
     */
    public int swapCount(long window) {
        return require(window).swaps;
    }

    /**
     * Liefert den zuletzt gesetzten Viewport eines Fensters (Testhilfe).
     *
     * @param window Handle
     * @return {@code {x, y, breite, höhe}}
     */
    public int[] viewportOf(long window) {
        return require(window).context.viewport.clone();
    }

    /**
     * Liefert die Handles aller offenen Fenster.
     *
     * @return Handles
     */
    public List<Long> openWindows() {
        return new ArrayList<>(windows.keySet());
    }

    @Override
    public boolean closeRequested(long window) {
        return closing.contains(window);
    }

    /**
     * Simuliert den Schließen-Knopf des Betriebssystems.
     *
     * @param window Handle
     */
    public void requestClose(long window) {
        require(window);
        closing.add(window);
    }

    private int noContext() {
        noContextErrors.add(GL_INVALID_OPERATION);
        return 0;
    }

    private Window require(long window) {
        Window w = windows.get(window);
        if (w == null) {
            throw new IllegalArgumentException("Unbekanntes Fenster " + window);
        }
        return w;
    }

    private MonitorDescriptor monitorAt(int x, int y) {
        for (MonitorDescriptor m : monitors) {
            if (x >= m.x() && x < m.x() + m.width() && y >= m.y() && y < m.y() + m.height()) {
                return m;
            }
        }
        return monitors.get(0);
    }

    @Override
    public void setMonitorListener(Runnable listener) {
        monitorListener = listener;
    }

    @Override
    public void setWindowSize(long window, int width, int height) {
        Window w = require(window);
        w.width = width;
        w.height = height;
    }

    /**
     * Simuliert das Abstecken eines Monitors.
     *
     * @param index {@link MonitorDescriptor#index()} des Monitors
     */
    public void disconnectMonitor(int index) {
        monitors = monitors.stream().filter(m -> m.index() != index).toList();
        monitorListener.run();
    }
}
