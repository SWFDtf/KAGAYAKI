package de.swfdtf.ui;

import java.util.List;

/**
 * SPI für native Fenster mit gemeinsam genutzter OpenGL-Share-Group ({@code #1223}).
 *
 * <p>Fenster, die mit {@code shareWith} erzeugt werden, teilen sich Textur-, Puffer- (VBO/IBO) und damit
 * Font-Atlas-Objekte mit dem Hauptkontext; Container-Objekte wie Vertex-Array-Objekte (VAOs) sind dagegen je
 * Kontext isoliert und müssen pro Fenster neu angelegt werden. Implementierungen: {@link GlfwNativeWindowBackend}
 * (GLFW/OpenGL 3.3 Core) und {@link SimulatedGlWindowBackend} (headless Referenz mit GL-Fehlersemantik).</p>
 */
public interface NativeWindowBackend {

    /** OpenGL-Fehlercode „kein Fehler“. */
    int GL_NO_ERROR = 0;
    /** OpenGL-Fehlercode für ungültige Werte. */
    int GL_INVALID_VALUE = 0x0501;
    /** OpenGL-Fehlercode für ungültige Operationen. */
    int GL_INVALID_OPERATION = 0x0502;

    /**
     * Beschreibung eines angeschlossenen Monitors im virtuellen Desktop.
     *
     * @param index         0-basierter Index
     * @param name          Anzeigename
     * @param x             linke Kante im virtuellen Desktop (Bildschirmkoordinaten)
     * @param y             obere Kante im virtuellen Desktop
     * @param width         Arbeitsbereichsbreite in Bildschirmkoordinaten
     * @param height        Arbeitsbereichshöhe in Bildschirmkoordinaten
     * @param contentScaleX DPI-Faktor X (z. B. 2,0 auf Retina)
     * @param contentScaleY DPI-Faktor Y
     */
    record MonitorDescriptor(int index, String name, int x, int y, int width, int height,
                             float contentScaleX, float contentScaleY) {
    }

    /**
     * Liefert die angeschlossenen Monitore.
     *
     * @return Monitore (primärer zuerst)
     */
    List<MonitorDescriptor> monitors();

    /**
     * Erzeugt ein sichtbares Fenster mit eigenem GL-Kontext in der Share-Group von {@code shareWith}.
     *
     * @param title     Fenstertitel
     * @param x         linke Kante in Bildschirmkoordinaten
     * @param y         obere Kante in Bildschirmkoordinaten
     * @param width     Breite in Bildschirmkoordinaten
     * @param height    Höhe in Bildschirmkoordinaten
     * @param shareWith Fenster, dessen Kontext geteilt wird ({@code 0} = keine Share-Group)
     * @return Fenster-Handle ({@code != 0})
     */
    long createWindow(String title, int x, int y, int width, int height, long shareWith);

    /**
     * Zerstört ein Fenster samt Kontext (kontextlokale Objekte wie VAOs verfallen).
     *
     * @param window Handle
     */
    void destroyWindow(long window);

    /**
     * Verschiebt ein Fenster (ggf. auf einen anderen Monitor mit anderem DPI-Faktor).
     *
     * @param window Handle
     * @param x      linke Kante
     * @param y      obere Kante
     */
    void setWindowPosition(long window, int x, int y);

    /**
     * Liefert die Framebuffer-Größe in Pixeln (Bildschirmkoordinaten × DPI-Faktor).
     *
     * @param window Handle
     * @return {@code {breite, höhe}}
     */
    int[] framebufferSize(long window);

    /**
     * Macht den Kontext eines Fensters aktuell.
     *
     * @param window Handle
     */
    void makeContextCurrent(long window);

    /**
     * Präsentiert den Backbuffer.
     *
     * @param window Handle
     */
    void swapBuffers(long window);

    /**
     * Erzeugt eine Textur in der Share-Group des aktuellen Kontexts.
     *
     * @param width  Breite
     * @param height Höhe
     * @return Texturname
     */
    int createTexture(int width, int height);

    /**
     * Erzeugt einen Vertex-Puffer in der Share-Group des aktuellen Kontexts.
     *
     * @param data Vertexdaten
     * @return Puffername
     */
    int createBuffer(float[] data);

    /**
     * Erzeugt ein kontextlokales VAO, das {@code buffer} als Attribut 0 (vec2) bindet.
     *
     * @param buffer geteilter Vertex-Puffer
     * @return VAO-Name im aktuellen Kontext
     */
    int createVertexArray(int buffer);

    /**
     * Setzt den Viewport.
     *
     * @param x      X
     * @param y      Y
     * @param width  Breite
     * @param height Höhe
     */
    void viewport(int x, int y, int width, int height);

    /**
     * Zeichnet Dreiecke aus einem VAO mit gebundener Textur.
     *
     * @param vertexArray VAO im aktuellen Kontext
     * @param texture     geteilte Textur
     * @param vertexCount Vertexanzahl
     */
    void drawTextured(int vertexArray, int texture, int vertexCount);

    /**
     * Liest und löscht den ältesten GL-Fehler des aktuellen Kontexts.
     *
     * @return Fehlercode oder {@link #GL_NO_ERROR}
     */
    int getError();

    /**
     * Meldet Änderungen der Monitorkonfiguration (Anschließen, Abstecken) ({@code #1252}).
     *
     * @param listener Rückruf auf dem Hauptthread
     */
    default void setMonitorListener(Runnable listener) {
    }

    /**
     * Ändert die Fenstergröße.
     *
     * @param window Handle
     * @param width  Breite in Bildschirmkoordinaten
     * @param height Höhe in Bildschirmkoordinaten
     */
    default void setWindowSize(long window, int width, int height) {
    }

    /**
     * Hat der Nutzer das Schließen dieses Fensters verlangt?
     *
     * @param window Handle
     * @return {@code true}, wenn das Fenster geschlossen werden soll
     */
    default boolean closeRequested(long window) {
        return false;
    }

    /**
     * Eingaben eines Fensters seit der letzten Abfrage.
     *
     * @param x      Zeiger X in Framebuffer-Pixeln
     * @param y      Zeiger Y
     * @param down   linke Maustaste gedrückt
     * @param scroll Radweg
     * @param keys   gedrückte Tasten (GLFW-Codes)
     * @param typed  getippte Zeichen
     */
    record Input(double x, double y, boolean down, double scroll, List<Integer> keys, String typed) {
    }

    /**
     * Liest die Eingaben eines Fensters.
     *
     * @param window Handle
     * @return Eingaben
     */
    default Input input(long window) {
        return new Input(-1.0, -1.0, false, 0.0, List.of(), "");
    }
}
