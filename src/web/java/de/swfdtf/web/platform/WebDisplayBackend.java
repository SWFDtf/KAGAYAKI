package de.swfdtf.web.platform;

import de.swfdtf.platform.DisplayBackend;
import org.teavm.jso.JSBody;

import java.util.List;

/**
 * Browser-Gegenstück zu {@link DisplayBackend} ({@code #5463}): Vollbild läuft über die Fullscreen-API des
 * Dokuments, das Fenster ist die Seite selbst. Es gibt genau einen Monitor, den Bildschirm des Browsers.
 *
 * <p>Der Wechsel in Vollbild muss aus einer Nutzergeste kommen; der Browser lehnt sonst ab. Das Ergebnis der
 * Anforderung meldet der Browser über {@code fullscreenchange}, nicht über den Rückgabewert.</p>
 */
public final class WebDisplayBackend implements DisplayBackend {

    private static final int REFRESH_HZ = 60;

    /** Erzeugt das Backend. */
    public WebDisplayBackend() {
        // Zustand liegt im Browser (Dokument-Vollbild), daher keine Felder.
    }

    @Override
    public List<Monitor> monitors() {
        return List.of(new Monitor(0, "browser", 0, 0, screenWidth(), screenHeight(), REFRESH_HZ));
    }

    @Override
    public List<VideoMode> videoModes(int monitorIndex) {
        return List.of(new VideoMode(screenWidth(), screenHeight(), REFRESH_HZ));
    }

    @Override
    public void applyWindowed(int x, int y, int width, int height) {
        exitFullscreen();
    }

    @Override
    public void applyBorderless(Monitor monitor) {
        requestFullscreen();
    }

    @Override
    public void applyExclusive(Monitor monitor, VideoMode mode) {
        requestFullscreen();
    }

    @Override
    public int[] windowBounds() {
        return new int[] {0, 0, innerWidth(), innerHeight()};
    }

    @Override
    public long contextHandle() {
        // Der WebGL-Kontext lebt, solange die Seite läuft; ein fester Wert genügt als Kennung.
        return 1L;
    }

    @JSBody(script = "return screen.width;")
    private static native int screenWidth();

    @JSBody(script = "return screen.height;")
    private static native int screenHeight();

    @JSBody(script = "return window.innerWidth;")
    private static native int innerWidth();

    @JSBody(script = "return window.innerHeight;")
    private static native int innerHeight();

    @JSBody(script = """
            if (!document.fullscreenElement) {
              document.documentElement.requestFullscreen().catch(() => { });
            }""")
    private static native void requestFullscreen();

    @JSBody(script = """
            if (document.fullscreenElement) {
              document.exitFullscreen().catch(() => { });
            }""")
    private static native void exitFullscreen();
}
