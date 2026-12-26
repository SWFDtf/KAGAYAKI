package de.swfdtf.web.stage2d;

import de.swfdtf.parser.GameDrawList;
import de.swfdtf.parser.ScriptRuntime;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;

import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * {@code @Draw} im Browser: ein Canvas ueber der Buehne fuer die unbenannten Zeichner, je {@code draw "name"} eines im
 * Screen. {@code stage2d.js} und {@code input.js} melden Zeiger, Tasten und Gamepad ueber
 * {@code window.kagayakiDraw}, bevor die Oberflaeche sie sieht; dort laeuft auch der Treffertest fuer 2D-Objekte mit
 * {@code @OnClick}.
 */
public final class DrawLayer {

    private static final float WIDTH = 1920.0f;
    private static final float HEIGHT = 1080.0f;

    private final ScriptRuntime runtime;
    private final Stage2DView view;
    private final BooleanSupplier playing;
    private final BooleanSupplier modal;
    private final Runnable changed;
    private final HTMLElement overlay;
    private double pointerX = -1;
    private double pointerY = -1;

    @JSFunctor
    private interface Listener extends JSObject {
        boolean on(String kind, double clientX, double clientY, String action, boolean onUi);
    }

    /**
     * Legt die Flaeche an.
     *
     * @param runtime Laufzeit
     * @param view    2D-Buehne (Bildpfade)
     * @param playing ob gespielt wird (kein Menue, nicht angehalten)
     * @param modal   ob ein modaler Screen offen ist
     * @param changed nach einem Klick auf ein Objekt neu zeichnen
     */
    public DrawLayer(ScriptRuntime runtime, Stage2DView view, BooleanSupplier playing, BooleanSupplier modal,
                     Runnable changed) {
        this.runtime = runtime;
        this.view = view;
        this.playing = playing;
        this.modal = modal;
        this.changed = changed;
        HTMLDocument document = Window.current().getDocument();
        overlay = document.createElement("canvas");
        overlay.setAttribute("id", "kg-draw");
        overlay.setAttribute("width", "1920");
        overlay.setAttribute("height", "1080");
        overlay.setAttribute("aria-hidden", "true");
        overlay.setAttribute("style", "display:none");
        document.getBody().appendChild(overlay);
        connect(this::event);
    }

    /** Ein Bild: alle Flaechen ohne neue Eingaben zeichnen. */
    public void frame() {
        run("", false);
    }

    private boolean event(String kind, double clientX, double clientY, String action, boolean onUi) {
        if ("move".equals(kind) || "click".equals(kind)) {
            pointerX = clientX;
            pointerY = clientY;
        }
        if ("move".equals(kind) || !playing.getAsBoolean()) {
            return false;
        }
        boolean click = "click".equals(kind);
        if (run(click ? "" : action, click)) {
            return true;
        }
        // 2D-@OnClick: nur auf der freien Buehne.
        if (click && !onUi && !modal.getAsBoolean() && !runtime.getStage3d().active() && runtime.hasGameCode()
                && runtime.getStatus() != ScriptRuntime.Status.ENDED) {
            view.applySizes();
            double[] at = stagePoint(clientX, clientY);
            if (runtime.clickSprite((float) at[0], (float) at[1], WIDTH, HEIGHT)) {
                changed.run();
                return true;
            }
        }
        return false;
    }

    private boolean run(String action, boolean click) {
        boolean active = runtime.hasGameCode() && playing.getAsBoolean();
        boolean overlaid = active && !modal.getAsBoolean() && runtime.getStatus() != ScriptRuntime.Status.ENDED
                && runtime.gameDrawers().stream().anyMatch(drawer -> drawer.name().isEmpty());
        show(overlay, overlaid);
        if (!active) {
            return false;
        }
        boolean consumed = overlaid && draw(overlay, "", action, click);
        for (int i = 0; i < embeddedCount(); i++) {
            HTMLElement canvas = embedded(i);
            consumed |= draw(canvas, canvas.getAttribute("data-draw"), action, click);
        }
        return consumed;
    }

    private boolean draw(HTMLElement canvas, String name, String action, boolean click) {
        double[] box = box(canvas);
        double width = box[4];
        double height = box[5];
        if (box[2] <= 0 || box[3] <= 0) {
            return false;
        }
        double x = (pointerX - box[0]) * width / box[2];
        double y = (pointerY - box[1]) * height / box[3];
        boolean inside = x >= 0 && y >= 0 && x < width && y < height;
        Set<String> pressed = action.isEmpty() ? Set.of() : Set.of(action);
        GameDrawList list = new GameDrawList(width, height,
                new GameDrawList.Input(x, y, click && inside, pressed));
        runtime.drawGame(name, list);
        paint(canvas, list);
        return click ? inside && list.consumesClick(x, y) : list.usedActions().contains(action);
    }

    private void paint(HTMLElement canvas, GameDrawList list) {
        clear(canvas);
        for (GameDrawList.Command command : list.commands()) {
            if (command instanceof GameDrawList.Rect r) {
                rect(canvas, color(r.color()), r.x(), r.y(), r.w(), r.h());
            } else if (command instanceof GameDrawList.Line l) {
                line(canvas, color(l.color()), l.x1(), l.y1(), l.x2(), l.y2(), l.width());
            } else if (command instanceof GameDrawList.Image image) {
                String path = view.resolve(runtime.getSceneController().imagePath(image.image()));
                image(canvas, "game/" + path, image.x(), image.y(), image.w(), image.h());
            } else if (command instanceof GameDrawList.Text text) {
                text(canvas, color(text.color()), text.text(), text.x(), text.y(), GameDrawList.TEXT_SIZE);
            }
        }
    }

    private static String color(String color) {
        String trimmed = color.trim();
        return trimmed.startsWith("#") ? trimmed : "#" + trimmed;
    }

    private static double[] stagePoint(double clientX, double clientY) {
        double scale = Math.min(Window.current().getInnerWidth() / WIDTH, Window.current().getInnerHeight() / HEIGHT);
        return new double[] {(clientX - (Window.current().getInnerWidth() - WIDTH * scale) / 2) / scale,
            (clientY - (Window.current().getInnerHeight() - HEIGHT * scale) / 2) / scale};
    }

    @JSBody(params = "listener", script = "window.kagayakiDraw = listener;")
    private static native void connect(Listener listener);

    @JSBody(params = {"canvas", "shown"}, script = "canvas.style.display = shown ? '' : 'none';")
    private static native void show(HTMLElement canvas, boolean shown);

    @JSBody(script = "return document.querySelectorAll('canvas[data-draw]').length;")
    private static native int embeddedCount();

    @JSBody(params = "index", script = "return document.querySelectorAll('canvas[data-draw]')[index];")
    private static native HTMLElement embedded(int index);

    @JSBody(params = "canvas", script = """
            const r = canvas.getBoundingClientRect();
            return [r.left, r.top, r.width, r.height, canvas.width, canvas.height];""")
    private static native double[] box(HTMLElement canvas);

    @JSBody(params = "canvas", script = "canvas.getContext('2d').clearRect(0, 0, canvas.width, canvas.height);")
    private static native void clear(HTMLElement canvas);

    @JSBody(params = {"canvas", "color", "x", "y", "w", "h"}, script = """
            const g = canvas.getContext('2d');
            g.fillStyle = color;
            if (w > 0 && h > 0) { g.fillRect(x, y, w, h); }""")
    private static native void rect(HTMLElement canvas, String color, double x, double y, double w, double h);

    @JSBody(params = {"canvas", "color", "x1", "y1", "x2", "y2", "width"}, script = """
            const g = canvas.getContext('2d');
            g.strokeStyle = color;
            g.lineWidth = width;
            g.beginPath();
            g.moveTo(x1, y1);
            g.lineTo(x2, y2);
            g.stroke();""")
    private static native void line(HTMLElement canvas, String color, double x1, double y1, double x2, double y2,
                                    double width);

    @JSBody(params = {"canvas", "src", "x", "y", "w", "h"}, script = """
            const images = window.kagayakiImages || (window.kagayakiImages = {});
            let image = images[src];
            if (!image) { image = images[src] = new Image(); image.src = src; }
            if (image.complete && image.naturalWidth) { canvas.getContext('2d').drawImage(image, x, y, w, h); }""")
    private static native void image(HTMLElement canvas, String src, double x, double y, double w, double h);

    @JSBody(params = {"canvas", "color", "text", "x", "y", "size"}, script = """
            const g = canvas.getContext('2d');
            g.fillStyle = color;
            g.font = size + 'px sans-serif';
            g.textBaseline = 'alphabetic';
            g.fillText(text, x, y);""")
    private static native void text(HTMLElement canvas, String color, String text, double x, double y, double size);
}
