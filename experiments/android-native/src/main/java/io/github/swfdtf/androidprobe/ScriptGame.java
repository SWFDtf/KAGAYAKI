package io.github.swfdtf.androidprobe;

import android.graphics.Color;
import android.util.Log;

import de.swfdtf.graphics.LayeredImage;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.math.Rect2f;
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
    private String error;
    private String lastSpeaker;
    private int lastColor = Color.WHITE;
    private String lastText = "";

    /**
     * @param driver gestartetes Skript
     */
    public ScriptGame(ScriptDriver driver) {
        this.driver = driver;
        log();
    }

    @Override
    public void update(double dt) {
        guard(() -> {
            boolean pausing = driver.runtime().getStatus() == ScriptRuntime.Status.PAUSING;
            driver.session().update(dt);
            if (pausing && driver.runtime().getStatus() != ScriptRuntime.Status.PAUSING) {
                log();
            }
            SceneController scene = driver.session().getSceneController();
            scene.updateMotion(dt, ObjectMotionController.MotionInput.NONE);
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

    private static void add(List<Sprite> sprites, SpriteNode node) {
        Transform2D t = node.getTransform();
        Rect2f b = t.resolveBounds(node.getWidth(), node.getHeight(), 1920f, 1080f);
        float pivotX = b.x() + t.getXanchor() * b.width();
        float pivotY = b.y() + t.getYanchor() * b.height();
        if (node.getCustomDisplayable() instanceof LayeredImage layered) {
            for (LayeredImage.LayerRenderInfo layer : layered.getActiveRenderLayers()) {
                sprites.add(new Sprite(layer.assetPath(), b.x(), b.y(), b.width(), b.height(),
                        t.getAlpha() * layer.alpha(), t.getRotate(), pivotX, pivotY));
            }
        } else if (node.getAssetPath() != null) {
            sprites.add(new Sprite(node.getAssetPath(), b.x(), b.y(), b.width(), b.height(), t.getAlpha(),
                    t.getRotate(), pivotX, pivotY));
        }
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
