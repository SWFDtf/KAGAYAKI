package de.swfdtf.web.render;

import de.swfdtf.core.RenderCommandBuffer;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * Bildfüllendes Canvas hinter der Oberfläche, dessen Pufferauflösung der CSS-Größe mal {@code devicePixelRatio}
 * folgt ({@code #5464}). Beobachtet wird mit {@code ResizeObserver} ({@code device-pixel-content-box}, wo vorhanden)
 * und {@code matchMedia} für reine DPR-Wechsel. Gezeichnet wird bei jeder Größenänderung neu.
 */
public final class CanvasSurface {

    /** Baut das Bild für eine Pufferauflösung in Gerätepixeln. */
    public interface Painter {
        /**
         * Zeichnet ein Bild auf.
         *
         * @param commands leerer Befehlspuffer
         * @param width    Pufferbreite
         * @param height   Pufferhöhe
         */
        void paint(RenderCommandBuffer commands, int width, int height);
    }

    private final Painter painter;
    private final JSObject canvas;
    private final WebGl2Renderer renderer;
    private int width;
    private int height;

    /**
     * Legt das Canvas an und beginnt zu beobachten.
     *
     * @param id      Element-Kennung
     * @param painter Bildaufbau
     * @throws IllegalStateException ohne WebGL 2
     */
    public CanvasSurface(String id, Painter painter) {
        this.painter = painter;
        this.canvas = createCanvas(id);
        this.renderer = new WebGl2Renderer(canvas, this::redraw);
        observe(canvas, (newWidth, newHeight) -> {
            width = newWidth;
            height = newHeight;
            redraw();
        });
    }

    /** Zeichnet mit der aktuellen Auflösung neu (etwa nach einem Szenenwechsel). */
    public void redraw() {
        if (width <= 0 || height <= 0 || renderer.contextLost()) {
            return;
        }
        RenderCommandBuffer commands = new RenderCommandBuffer();
        painter.paint(commands, width, height);
        renderer.present(commands, width, height);
    }

    @JSFunctor
    private interface Size extends JSObject {
        void resized(int width, int height);
    }

    @JSBody(params = "id", script = """
            const canvas = document.createElement('canvas');
            canvas.id = id;
            canvas.setAttribute('aria-hidden', 'true');
            canvas.style.cssText = 'position:fixed;inset:0;width:100%;height:100%;z-index:-1';
            document.body.appendChild(canvas);
            // Ein deckender body-Hintergrund läge über dem Canvas; html behält die Grundfarbe.
            document.body.style.background = 'transparent';
            return canvas;""")
    private static native JSObject createCanvas(String id);

    @JSBody(params = {"canvas", "size"}, script = """
            let exact = null;
            const apply = () => {
              const rect = canvas.getBoundingClientRect();
              const ratio = window.devicePixelRatio || 1;
              let width = Math.round(rect.width * ratio);
              let height = Math.round(rect.height * ratio);
              // Gerätepixel-Box nur übernehmen, wenn sie zum Verhältnis passt (Emulation meldet CSS-Pixel).
              if (exact && Math.abs(exact.inlineSize - width) <= 1 && Math.abs(exact.blockSize - height) <= 1) {
                width = exact.inlineSize;
                height = exact.blockSize;
              }
              canvas.width = width;
              canvas.height = height;
              size(width, height);
            };
            const observer = new ResizeObserver(entries => {
              const box = entries[entries.length - 1].devicePixelContentBoxSize;
              exact = box ? box[0] : null;
              apply();
            });
            try { observer.observe(canvas, { box: 'device-pixel-content-box' }); }
            catch (e) { observer.observe(canvas); }
            const watchRatio = () => window.matchMedia('(resolution: ' + window.devicePixelRatio + 'dppx)')
              .addEventListener('change', () => { exact = null; apply(); watchRatio(); }, { once: true });
            watchRatio();""")
    private static native void observe(JSObject canvas, Size size);
}
