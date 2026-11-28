package de.swfdtf.platform;

/**
 * Headless Referenz-Fenster ({@code #5422}): hält Titel, Größe und Cursor-Zustand ohne native Oberfläche. Das
 * echte Desktop-Fenster verwaltet weiterhin {@code de.swfdtf.graphics.WindowManager} in {@code EngineApplication}.
 */
public final class HeadlessPlatformWindow implements PlatformWindow {

    private final boolean cursorSupported;
    private String title;
    private int width;
    private int height;
    private boolean cursorVisible;

    /**
     * Erzeugt ein Fenster.
     *
     * @param title           Titel
     * @param width           Breite (> 0)
     * @param height          Höhe (> 0)
     * @param cursorSupported ob die Plattform einen Mauszeiger hat
     */
    public HeadlessPlatformWindow(String title, int width, int height, boolean cursorSupported) {
        this.title = title;
        this.cursorSupported = cursorSupported;
        this.cursorVisible = cursorSupported;
        onResize(width, height);
    }

    @Override
    public synchronized String title() {
        return title;
    }

    @Override
    public synchronized void setTitle(String title) {
        this.title = title;
    }

    @Override
    public synchronized int width() {
        return width;
    }

    @Override
    public synchronized int height() {
        return height;
    }

    @Override
    public synchronized void onResize(int newWidth, int newHeight) {
        if (newWidth <= 0 || newHeight <= 0) {
            throw new IllegalArgumentException("Fenstergröße muss > 0 sein: " + newWidth + "x" + newHeight);
        }
        this.width = newWidth;
        this.height = newHeight;
    }

    @Override
    public synchronized boolean setCursorVisible(boolean visible) {
        cursorVisible = cursorSupported && visible;
        return cursorVisible;
    }

    @Override
    public synchronized boolean cursorVisible() {
        return cursorVisible;
    }
}
