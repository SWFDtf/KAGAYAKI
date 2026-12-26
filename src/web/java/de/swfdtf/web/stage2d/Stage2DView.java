package de.swfdtf.web.stage2d;

import de.swfdtf.graphics.LayeredImage;
import de.swfdtf.graphics.ObjectMotionController;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import de.swfdtf.math.Vec2f;
import de.swfdtf.parser.ScriptRuntime;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 2D-Bühne im Browser: zeichnet Hintergrund und Figuren aus dem {@link SceneController} als DOM-Bilder in logischen
 * 1920x1080-Pixeln, führt die 2D-Bewegung aus und setzt die Sprechblasen.
 */
public final class Stage2DView {

    private static final float WIDTH = 1920.0f;
    private static final float HEIGHT = 1080.0f;
    private static final double MAX_STEP = 0.05;
    private static final Pattern SECONDS = 
            Pattern.compile("\\(\\s*(?:(?:time|duration)\\s*=\\s*)?([0-9]*\\.?[0-9]+)");

    private final ScriptRuntime runtime;
    private final SceneController scene;
    private final Map<String, int[]> sizes = new HashMap<>();
    private final Map<String, Sprite> sprites = new HashMap<>();
    private final Map<String, Double> transitions = new HashMap<>();
    private final Set<String> missing = new HashSet<>();
    private final HTMLElement root;
    private final HTMLElement world;
    private HTMLElement background;
    private String backgroundKey = "";
    private String backgroundStyle = "";

    private static final class Sprite {
        private HTMLElement element;
        private String images = "";
        private String style = "";
    }

    /**
     * Legt die Bühne an.
     *
     * @param runtime Skriptlaufzeit
     * @param images  Zeilen {@code Pfad<TAB>Breite<TAB>Höhe} aus {@code game/images.txt}
     */
    public Stage2DView(ScriptRuntime runtime, String images) {
        this.runtime = runtime;
        this.scene = runtime.getSceneController();
        for (String line : images.split("\n")) {
            String[] field = line.trim().split("\t");
            if (field.length == 3) {
                sizes.put(field[0], new int[] {Integer.parseInt(field[1]), Integer.parseInt(field[2])});
            }
        }
        HTMLDocument document = Window.current().getDocument();
        root = document.createElement("div");
        root.setAttribute("id", "kg-stage");
        root.setAttribute("aria-hidden", "true");
        world = document.createElement("div");
        world.setAttribute("id", "kg-world");
        root.appendChild(world);
        document.getBody().appendChild(root);
        markCanvas();
        // "scene", "show:tag", "hide:tag" mit Ausdrücken wie fade(0.2) oder dissolve(0.5).
        scene.setTransitionListener((context, expression) -> {
            if ("none".equalsIgnoreCase(expression)) {
                return;
            }
            Matcher match = SECONDS.matcher(expression);
            transitions.put(context, match.find() ? Double.parseDouble(match.group(1)) : 0.4);
        });
    }

    /**
     * Ein Bild: 2D-Bewegung, Trigger und Darstellung.
     *
     * @param seconds Zeit seit dem letzten Bild
     * @param blocked {@code true}, solange ein Menü oder modaler Screen offen ist
     */
    public void frame(double seconds, boolean blocked) {
        applySizes();
        // Immer abfragen (auch gesperrt), damit kein Tastendruck aus einem Menü nachwirkt; vor data-walk, damit das A,
        // das eben den Dialog geschlossen hat, nicht als neue Interaktion zählt.
        double[] input = poll();
        boolean stage3d = runtime.getStage3d().active();
        ScriptRuntime.Status status = runtime.getStatus();
        // Bei Dialog, Auswahl und Eingabe gehören Stick und A der Oberfläche.
        boolean prompt = status == ScriptRuntime.Status.WAITING_DIALOGUE
                || status == ScriptRuntime.Status.WAITING_MENU || status == ScriptRuntime.Status.WAITING_INPUT;
        ObjectMotionController motion = scene.getMotionController();
        boolean walk = !stage3d && !blocked && !prompt && motion.hasActiveWasd();
        Window.current().getDocument().getBody().setAttribute("data-walk", String.valueOf(walk));
        double step = Math.min(seconds, MAX_STEP);
        // Ein offenes Menü hält auch Figuren und Trigger an.
        if (!blocked && step > 0) {
            scene.updateMotion(step, walk ? motionInput(input) : ObjectMotionController.MotionInput.NONE);
            applySizes();
        }
        sync(stage3d);
    }

    private static ObjectMotionController.MotionInput motionInput(double[] input) {
        int bits = (int) input[0];
        return new ObjectMotionController.MotionInput((bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0,
                (bits & 8) != 0, (bits & 32) != 0, (float) input[1], (float) input[2], false, (bits & 16) != 0);
    }

    /**
     * Setzt die Bildgrößen an die Figuren. Kollisionen und Positionen rechnen damit wie am Desktop mit geladenen
     * Texturen; geschichtete Bilder behalten dort wie hier die 600x960 aus {@code showSprite}.
     */
    public void applySizes() {
        for (SpriteNode sprite : scene.getActiveSprites().values()) {
            int[] size = sprite.getCustomDisplayable() == null ? sizes.get(resolve(sprite.getAssetPath())) : null;
            if (size != null && (sprite.getWidth() != size[0] || sprite.getHeight() != size[1])) {
                sprite.setSize(size[0], size[1]);
            }
        }
    }

    // Ohne "image"-Zeile rät die Engine "assets/images/<Name>.png", weil sie im Browser keine Dateien sieht.
    String resolve(String path) {
        if (path == null || sizes.containsKey(path)) {
            return path;
        }
        String file = path.substring(path.lastIndexOf('/') + 1);
        for (String folder : new String[] {"bg/", "char/", "sprites/"}) {
            if (sizes.containsKey("assets/images/" + folder + file)) {
                return "assets/images/" + folder + file;
            }
        }
        if (missing.add(path)) {
            warn("Bild fehlt im Web-Build: " + path);
        }
        return path;
    }

    private void sync(boolean stage3d) {
        // Nahtstelle zur 3D-Bühne: Solange sie aktiv ist, zeigt die DOM-Bühne nichts (CSS blendet sie aus).
        root.setAttribute("data-stage3d", String.valueOf(stage3d));
        if (stage3d) {
            return;
        }
        SceneGraph graph = scene.getSceneGraph();
        SceneLayer master = graph.getLayer(SceneGraph.LAYER_MASTER);
        syncBackground(scene.getBackgroundNode());
        Vec2f shake = master.getShakeOffset();
        Set<String> present = new HashSet<>();
        int order = 1;
        for (SceneNode node : master.getSortedNodes()) {
            if (node instanceof SpriteNode sprite && sprite.isVisible()) {
                String tag = sprite.getImageTag();
                present.add(tag);
                syncSprite(tag, sprite, order++, shake);
            }
        }
        for (String tag : new ArrayList<>(sprites.keySet())) {
            if (!present.contains(tag)) {
                Double fade = transitions.remove("hide:" + tag);
                leave(sprites.remove(tag).element, fade == null ? 0 : fade);
            }
        }
        transitions.clear();
    }

    private void syncBackground(SpriteNode node) {
        String path = node == null ? null : resolve(node.getAssetPath());
        Double fade = transitions.remove("scene");
        String key = path == null ? "" : path;
        if (!key.equals(backgroundKey) || fade != null) {
            HTMLElement old = background;
            background = null;
            backgroundKey = key;
            backgroundStyle = "";
            if (path != null && sizes.containsKey(path)) {
                background = world.getOwnerDocument().createElement("div");
                background.setAttribute("data-bg", node.getImageTag());
                background.appendChild(image(path));
                world.appendChild(background);
            }
            if (old != null) {
                leave(old, fade == null ? 0 : fade);
            }
            if (background != null && fade != null) {
                enter(background, fade);
            }
        }
        if (background != null) {
            Transform2D transform = node.getTransform();
            float x = Float.isNaN(transform.getXalign()) ? transform.getXpos() : 0;
            float y = Float.isNaN(transform.getYalign()) ? transform.getYpos() : 0;
            String style = "z-index:0;left:" + x + "px;top:" + y + "px;width:1920px;height:1080px";
            if (!style.equals(backgroundStyle)) {
                backgroundStyle = style;
                background.setAttribute("style", style);
            }
        }
    }

    private void syncSprite(String tag, SpriteNode node, int order, Vec2f shake) {
        List<String> assets = new ArrayList<>();
        if (node.getCustomDisplayable() instanceof LayeredImage layered) {
            layered.getResolvedLayerAssets().forEach(asset -> assets.add(resolve(asset)));
        } else if (node.getAssetPath() != null) {
            assets.add(resolve(node.getAssetPath()));
        }
        Sprite sprite = sprites.get(tag);
        if (sprite == null) {
            sprite = new Sprite();
            sprite.element = world.getOwnerDocument().createElement("div");
            sprite.element.setAttribute("data-tag", tag);
            world.appendChild(sprite.element);
            sprites.put(tag, sprite);
            Double fade = transitions.remove("show:" + tag);
            if (fade != null) {
                enter(sprite.element, fade);
            }
        }
        String images = String.join("\n", assets);
        if (!images.equals(sprite.images)) {
            sprite.images = images;
            sprite.style = "";
            sprite.element.clear();
            for (String asset : assets) {
                if (sizes.containsKey(asset)) {
                    sprite.element.appendChild(image(asset));
                }
            }
        }
        Transform2D transform = node.getTransform();
        Rect2f bounds = transform.resolveBounds(node.getWidth(), node.getHeight(), WIDTH, HEIGHT);
        String style = "z-index:" + order + ";left:" + (bounds.x() + shake.x()) + "px;top:" + (bounds.y() + shake.y())
                + "px;width:" + bounds.width() + "px;height:" + bounds.height() + "px;opacity:" + transform.getAlpha()
                + ";transform-origin:" + transform.getXanchor() * 100 + "% " + transform.getYanchor() * 100
                + "%;transform:rotate(" + transform.getRotate() + "deg)";
        String flip = Math.signum(transform.getXzoom()) + "," + Math.signum(transform.getYzoom());
        if (!(style + flip).equals(sprite.style)) {
            sprite.style = style + flip;
            sprite.element.setAttribute("style", style);
            flip(sprite.element, transform.getXzoom() < 0, transform.getYzoom() < 0);
        }
    }

    private HTMLElement image(String path) {
        HTMLElement image = world.getOwnerDocument().createElement("img");
        image.setAttribute("src", "game/" + path);
        image.setAttribute("alt", "");
        image.setAttribute("draggable", "false");
        return image;
    }

    /**
     * Sprechblasen-Modus: setzt {@code #app} über die sprechende Figur; ohne Figur unten in die Mitte.
     *
     * @param app       Dialogbereich
     * @param speakerId Sprecher oder {@code null}
     */
    public void placeBubble(HTMLElement app, String speakerId) {
        float x = WIDTH * 0.5f;
        float y = HEIGHT;
        boolean stage3d = runtime.getStage3d().active();
        SpriteNode sprite = speakerId == null || stage3d ? null : scene.getActiveSprite(speakerId);
        boolean above = sprite != null;
        if (stage3d) {
            // Die 3D-Fläche füllt das Fenster (nicht 16:9): Lage in Fensterpixeln.
            x = windowWidth() * 0.5f;
            y = windowHeight();
        }
        if (stage3d && speakerId != null) {
            float[] head = runtime.getStage3d().screenTop(speakerId, windowWidth(), windowHeight());
            // Ohne gezeichnete 3D-Bühne liefert screenTop keine brauchbare Lage.
            if (head.length == 2 && head[1] > 0) {
                x = head[0];
                y = head[1];
                above = true;
            }
        }
        if (sprite != null) {
            Rect2f bounds = sprite.getTransform().resolveBounds(sprite.getWidth(), sprite.getHeight(), WIDTH, HEIGHT);
            x = bounds.x() + bounds.width() * 0.5f;
            y = bounds.y();
        }
        position(app, x, y, above, stage3d);
    }

    // Die Blase wächst nach oben; passt sie über der Figur nicht ins Fenster, rückt sie an den Rand.
    @JSBody(params = {"app", "x", "y", "above", "pixels"}, script = """
            const s = pixels ? 1 : Math.min(innerWidth / 1920, innerHeight / 1080);
            const ox = pixels ? 0 : (innerWidth - 1920 * s) / 2;
            const oy = pixels ? 0 : (innerHeight - 1080 * s) / 2;
            const width = Math.min(520, innerWidth - 16);
            const left = ox + x * s - width / 2;
            const anchor = oy + y * s - 12;
            const bottom = above ? innerHeight - anchor : 24;
            app.style.width = width + 'px';
            app.style.left = Math.max(8, Math.min(innerWidth - width - 8, left)) + 'px';
            app.style.bottom = Math.max(8, Math.min(innerHeight - app.offsetHeight - 72, bottom)) + 'px';""")
    private static native void position(HTMLElement app, float x, float y, boolean above, boolean pixels);

    @JSBody(script = "return window.innerWidth;")
    private static native float windowWidth();

    @JSBody(script = "return window.innerHeight;")
    private static native float windowHeight();

    // Die Verlaufsfläche (#stage) bleibt darunter; mit aktiver 3D-Bühne wird sie ausgeblendet.
    @JSBody(script = "const c = document.getElementById('stage'); if (c) { c.dataset.kg2d = ''; }")
    private static native void markCanvas();

    @JSBody(params = "message", script = "console.warn(message);")
    private static native void warn(String message);

    @JSBody(script = "return window.kagayaki2d.poll();")
    private static native double[] poll();

    @JSBody(params = {"element", "x", "y"}, script = """
            for (const image of element.children) {
              image.style.transform = 'scale(' + (x ? -1 : 1) + ',' + (y ? -1 : 1) + ')';
            }""")
    private static native void flip(HTMLElement element, boolean x, boolean y);

    @JSBody(params = {"element", "seconds"}, script = """
            element.animate([{ opacity: 0 }, { opacity: element.style.opacity || 1 }], seconds * 1000);""")
    private static native void enter(HTMLElement element, double seconds);

    @JSBody(params = {"element", "seconds"}, script = """
            element.removeAttribute('data-tag');
            element.removeAttribute('data-bg');
            if (!seconds) { element.remove(); return; }
            element.animate([{ opacity: element.style.opacity || 1 }, { opacity: 0 }],
              { duration: seconds * 1000, fill: 'forwards' });
            setTimeout(() => element.remove(), seconds * 1000);""")
    private static native void leave(HTMLElement element, double seconds);
}
