package io.github.swfdtf.androidprobe;

import android.graphics.Color;
import android.util.Log;

import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.graphics.LayeredImage;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.ScreenShake;
import de.swfdtf.math.Transform2D;
import de.swfdtf.parser.DialogueMarkupParser;
import de.swfdtf.graphics.ObjectMotionController;
import de.swfdtf.parser.ScriptRuntime;

import java.util.ArrayList;
import java.util.List;

/** Bildet die laufende Engine-Sitzung auf {@link Game} ab. Fehler der Engine landen im Textkasten. */
public final class ScriptGame implements Game {

    private static final String TAG = "Probe";

    private final ScriptDriver driver;
    private final Fades fades;
    private final float stageWidth;
    private final float stageHeight;
    private String error;
    private String lastSpeaker;
    private int lastColor = Color.WHITE;
    private String lastText = "";

    /**
     * @param driver gestartetes Skript
     * @param fades  Uebergaenge dieser Sitzung
     */
    public ScriptGame(ScriptDriver driver, Fades fades) {
        this.driver = driver;
        this.fades = fades;
        ProjectDescriptor descriptor = driver.ast().descriptor();
        stageWidth = descriptor == null ? 1920f : descriptor.getLogicalWidth();
        stageHeight = descriptor == null ? 1080f : descriptor.getLogicalHeight();
        log();
    }

    @Override
    public Fade fade() {
        return fades.state();
    }

    @Override
    public void cancelFade() {
        fades.cancel();
    }

    @Override
    public float[] shake() {
        ScreenShake shake = driver.session().getSceneController().getSceneGraph().getScreenShake();
        return shake == null ? new float[2] : new float[] {shake.getOffset().x(), shake.getOffset().y()};
    }

    @Override
    public float stageWidth() {
        return stageWidth;
    }

    @Override
    public float stageHeight() {
        return stageHeight;
    }

    @Override
    public void update(double dt) {
        guard(() -> {
            fades.update(dt);
            boolean pausing = driver.runtime().getStatus() == ScriptRuntime.Status.PAUSING;
            driver.session().update(dt);
            if (pausing && driver.runtime().getStatus() != ScriptRuntime.Status.PAUSING) {
                log();
            }
            SceneController scene = driver.session().getSceneController();
            scene.updateMotion(dt, ObjectMotionController.MotionInput.NONE);
            ScreenShake shake = scene.getSceneGraph().getScreenShake();
            if (shake != null) {
                shake.update((float) dt);
                if (shake.isFinished()) {
                    scene.getSceneGraph().setScreenShake(null);
                }
            }
            for (SpriteNode sprite : scene.getActiveSprites().values()) {
                sprite.update(dt);
            }
        });
    }

    @Override
    public void advance() {
        guard(() -> {
            // step() spult Pausen fuer den Autoplay vor; ein Tipp ueberspringt sie wie am Desktop.
            if (driver.runtime().getStatus() == ScriptRuntime.Status.PAUSING) {
                driver.session().advance();
            } else {
                driver.step();
            }
            log();
        });
    }

    @Override
    public void choose(int index) {
        guard(() -> {
            driver.session().choose(index);
            log();
        });
    }

    @Override
    public void submit(String text) {
        guard(() -> {
            if (driver.runtime().getStatus() == ScriptRuntime.Status.WAITING_INPUT) {
                driver.session().submitInput(text);
                log();
            }
        });
    }

    /**
     * Spielt ohne Tippen weiter, mit denselben Schritten wie die Desktop-Referenz.
     *
     * @param steps hoechste Schrittzahl
     */
    public void autoplay(int steps) {
        for (int i = 0; i < steps && error == null && !driver.ended(); i++) {
            guard(() -> {
                driver.step();
                log();
            });
        }
    }

    private void log() {
        Log.i(TAG, "LINE " + driver.line().replace('\n', ' '));
    }

    private void guard(Runnable action) {
        if (error != null) {
            return;
        }
        try {
            action.run();
        } catch (Throwable t) {
            Log.e(TAG, "Engine-Fehler", t);
            error = t.toString();
        }
    }

    @Override
    public View view() {
        try {
            return build();
        } catch (Throwable t) {
            if (error == null) {
                Log.e(TAG, "Bildaufbau fehlgeschlagen", t);
                error = t.toString();
            }
            return new View(null, new ArrayList<>(), null, Color.WHITE, error, true, new ArrayList<>(), null, false);
        }
    }

    private View build() {
        ScriptRuntime runtime = driver.runtime();
        SceneController scene = driver.session().getSceneController();
        SpriteNode backgroundNode = scene.getBackgroundNode();
        String background = backgroundNode == null ? null : backgroundNode.getAssetPath();

        List<SceneNode> nodes = scene.getSceneGraph().getLayer(SceneGraph.LAYER_MASTER).getSortedNodes();
        List<Sprite> sprites = new ArrayList<>();
        for (SceneNode node : nodes) {
            if (node instanceof SpriteNode sprite && sprite.isVisible()) {
                add(sprites, sprite);
            }
        }

        String speaker = null;
        int color = Color.WHITE;
        String text = "";
        boolean nvl = false;
        List<Option> options = new ArrayList<>();
        Input input = null;
        ScriptRuntime.Status status = runtime.getStatus();
        if (error != null) {
            text = error;
        } else if (status == ScriptRuntime.Status.WAITING_DIALOGUE) {
            ScriptRuntime.DialoguePrompt dialogue = runtime.getActiveDialogue();
            nvl = runtime.isNvlMode();
            if (nvl) {
                text = plain(String.join("\n\n", runtime.getNvlLines()));
            } else {
                speaker = dialogue.speakerName() == null || dialogue.speakerName().isEmpty()
                        ? null : dialogue.speakerName();
                color = parseColor(dialogue.speakerColorHex());
                text = plain(dialogue.interpolatedText());
            }
            lastSpeaker = speaker;
            lastColor = color;
            lastText = text;
        } else if (status == ScriptRuntime.Status.PAUSING && !"hide".equals(runtime.getWindowAction())) {
            // Wie am Desktop bleibt der letzte Text waehrend einer Pause stehen.
            speaker = lastSpeaker;
            color = lastColor;
            text = lastText;
        } else if (status == ScriptRuntime.Status.WAITING_MENU) {
            ScriptRuntime.MenuPrompt menu = runtime.getActiveMenu();
            text = menu.caption() == null ? "" : plain(menu.caption());
            for (ScriptRuntime.ChoiceOption option : menu.options()) {
                if (option.visible()) {
                    options.add(new Option(option.index(), plain(option.text()), option.enabled()));
                }
            }
        } else if (status == ScriptRuntime.Status.WAITING_INPUT) {
            ScriptRuntime.InputPrompt prompt = runtime.getActiveInput();
            input = new Input(plain(prompt.prompt()), prompt.defaultValue(), prompt.maxLength());
            text = input.prompt() + "\n[Tippen zum Eingeben]";
        } else if (status == ScriptRuntime.Status.ENDED) {
            text = "Ende.";
        }
        return new View(background, sprites, speaker, color, text, nvl, options, input, false);
    }

    private void add(List<Sprite> sprites, SpriteNode node) {
        Transform2D t = node.getTransform();
        Rect2f b = t.resolveBounds(node.getWidth(), node.getHeight(), stageWidth, stageHeight);
        Rect2f uv = uv(node, t);
        float pivotX = b.x() + t.getXanchor() * b.width();
        float pivotY = b.y() + t.getYanchor() * b.height();
        if (node.getCustomDisplayable() instanceof LayeredImage layered) {
            for (LayeredImage.LayerRenderInfo layer : layered.getActiveRenderLayers()) {
                sprites.add(new Sprite(layer.assetPath(), b.x(), b.y(), b.width(), b.height(),
                        t.getAlpha() * layer.alpha(), t.getRotate(), pivotX, pivotY, uv.x(), uv.y(), uv.width(),
                        uv.height()));
            }
        } else if (node.getAssetPath() != null) {
            sprites.add(new Sprite(node.getAssetPath(), b.x(), b.y(), b.width(), b.height(), t.getAlpha(),
                    t.getRotate(), pivotX, pivotY, uv.x(), uv.y(), uv.width(), uv.height()));
        }
    }

    /** Zuschnitt und Spiegeln wie {@code RenderPipeline2D.resolveEffectiveUv}. */
    private static Rect2f uv(SpriteNode node, Transform2D transform) {
        Rect2f uv = node.getUvRect();
        float x = uv.x() + node.getUvScrollOffsetU();
        float y = uv.y() + node.getUvScrollOffsetV();
        float width = uv.width();
        float height = uv.height();
        Rect2f crop = transform.getCrop();
        if (crop != null && node.getWidth() > 0f && node.getHeight() > 0f) {
            x += crop.x() / node.getWidth() * width;
            y += crop.y() / node.getHeight() * height;
            width *= crop.width() / node.getWidth();
            height *= crop.height() / node.getHeight();
        }
        if (transform.getXzoom() < 0f) {
            x += width;
            width = -width;
        }
        if (transform.getYzoom() < 0f) {
            y += height;
            height = -height;
        }
        return new Rect2f(x, y, width, height);
    }

    private static int parseColor(String hex) {
        try {
            return hex == null ? Color.WHITE : Color.parseColor(hex);
        } catch (IllegalArgumentException e) {
            return Color.WHITE;
        }
    }

    private static String plain(String markup) {
        StringBuilder out = new StringBuilder();
        append(out, DialogueMarkupParser.parse(markup).nodes());
        return out.toString();
    }

    private static void append(StringBuilder out, List<DialogueMarkupParser.Node> nodes) {
        for (DialogueMarkupParser.Node node : nodes) {
            if (node instanceof DialogueMarkupParser.Text text) {
                out.append(text.text());
            } else if (node instanceof DialogueMarkupParser.Interpolation value) {
                // Der Text ist bereits interpoliert: uebrige Klammern sind woertlich gemeint.
                out.append('[').append(value.expression()).append(']');
            } else if (node instanceof DialogueMarkupParser.Tag tag) {
                // Ruby-Text (Furigana) steht ohne eigene Zeile in Klammern hinter dem Wort.
                boolean ruby = "rt".equals(tag.name());
                out.append(ruby ? "(" : "");
                append(out, tag.children());
                out.append(ruby ? ")" : "");
            }
        }
    }
}
