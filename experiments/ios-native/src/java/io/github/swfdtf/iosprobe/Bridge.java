package io.github.swfdtf.iosprobe;

import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import de.swfdtf.parser.DialogueMarkupParser;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ScriptRuntime;
import io.github.swfdtf.androidprobe.ScriptDriver;
import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;
import org.graalvm.word.WordFactory;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** C-Schnittstelle zum iOS-Host. Alle Aufrufe kommen vom selben Thread. */
public final class Bridge {

    private static ScriptDriver driver;
    private static String error;

    private Bridge() {
    }

    /**
     * JVM-Lauf fuer Referenz und native-image-Agent.
     *
     * @param args Projektverzeichnis, {@code blocks.bin}
     * @throws IOException bei Dateifehlern
     */
    public static void main(String[] args) throws IOException {
        load(Path.of(args[0]), Path.of(args[1]));
        System.out.println(driver.line().replace('\n', ' '));
        for (int i = 0; i < 2000 && !driver.ended(); i++) {
            driver.step();
            view();
            System.out.println(driver.line().replace('\n', ' '));
        }
    }

    @CEntryPoint(name = "kg_start")
    static int start(IsolateThread thread, CCharPointer project, CCharPointer blocks) {
        // C-Zeiger (Word-Typen) darf ein Lambda nicht einfangen.
        Path dir = Path.of(CTypeConversion.toJavaString(project));
        Path classes = Path.of(CTypeConversion.toJavaString(blocks));
        guard(() -> load(dir, classes));
        return error == null ? 0 : 1;
    }

    /** {@code tap != 0}: ein Tipp (Pause ueberspringen), sonst ein Autoplay-Schritt wie in der Referenz. */
    @CEntryPoint(name = "kg_step")
    static void step(IsolateThread thread, int tap) {
        guard(() -> {
            if (tap != 0 && driver.runtime().getStatus() == ScriptRuntime.Status.PAUSING) {
                driver.session().advance();
            } else if (!driver.ended()) {
                driver.step();
            }
        });
    }

    @CEntryPoint(name = "kg_update")
    static void update(IsolateThread thread, double seconds) {
        guard(() -> driver.session().update(seconds));
    }

    /** Schreibt {@link #view()} als C-Zeichenkette in den Puffer des Hosts. */
    @CEntryPoint(name = "kg_view")
    static void view(IsolateThread thread, CCharPointer buffer, int size) {
        String view;
        try {
            view = view();
        } catch (Throwable t) {
            view = "T\t" + t;
        }
        CTypeConversion.toCString(view, buffer, WordFactory.unsigned(size));
    }

    private static void load(Path project, Path blocks) throws IOException {
        driver = new ScriptDriver(project, readBlocks(blocks), null);
    }

    private static void guard(Action action) {
        if (error != null) {
            return;
        }
        try {
            action.run();
        } catch (Throwable t) {
            t.printStackTrace();
            error = t.toString();
        }
    }

    /** Zeilen {@code Kennung TAB Werte}: B Hintergrund, S Sprite, N Sprecher, T Text, L Protokoll, E Ende. */
    private static String view() {
        if (error != null) {
            return "T\t" + error;
        }
        ScriptRuntime runtime = driver.runtime();
        SceneController scene = driver.session().getSceneController();
        StringBuilder out = new StringBuilder();
        SpriteNode background = scene.getBackgroundNode();
        if (background != null && background.getAssetPath() != null) {
            out.append("B\t").append(background.getAssetPath()).append('\n');
        }
        for (SceneNode node : scene.getSceneGraph().getLayer(SceneGraph.LAYER_MASTER).getSortedNodes()) {
            if (node instanceof SpriteNode sprite && sprite.isVisible() && sprite.getAssetPath() != null) {
                Transform2D t = sprite.getTransform();
                Rect2f b = t.resolveBounds(sprite.getWidth(), sprite.getHeight(), 1920f, 1080f);
                out.append("S\t").append(sprite.getAssetPath()).append('\t').append(b.x()).append('\t')
                        .append(b.y()).append('\t').append(b.width()).append('\t').append(b.height())
                        .append('\t').append(t.getAlpha()).append('\n');
            }
        }
        switch (runtime.getStatus()) {
            case WAITING_DIALOGUE -> {
                ScriptRuntime.DialoguePrompt dialogue = runtime.getActiveDialogue();
                if (dialogue.speakerName() != null) {
                    out.append("N\t").append(dialogue.speakerName()).append('\n');
                }
                text(out, dialogue.interpolatedText());
            }
            case WAITING_MENU -> text(out, String.join("\n", runtime.getActiveMenu().options().stream()
                    .filter(o -> o.visible() && o.enabled()).map(o -> "> " + o.text()).toList()));
            case WAITING_INPUT -> text(out, runtime.getActiveInput().prompt());
            case ENDED -> out.append("T\tEnde.\nE\t1\n");
            default -> {
            }
        }
        return out.append("L\t").append(driver.line().replace('\n', ' ')).append('\n').toString();
    }

    private static void text(StringBuilder out, String markup) {
        StringBuilder plain = new StringBuilder();
        append(plain, DialogueMarkupParser.parse(markup).nodes());
        // U+2028 bricht im Host um, ohne die Zeile des Protokolls zu beenden.
        out.append("T\t").append(plain.toString().replace('\n', '\u2028')).append('\n');
    }

    private static void append(StringBuilder out, List<DialogueMarkupParser.Node> nodes) {
        for (DialogueMarkupParser.Node node : nodes) {
            if (node instanceof DialogueMarkupParser.Text text) {
                out.append(text.text());
            } else if (node instanceof DialogueMarkupParser.Interpolation value) {
                out.append('[').append(value.expression()).append(']');
            } else if (node instanceof DialogueMarkupParser.Tag tag) {
                append(out, tag.children());
            }
        }
    }

    /** Liest {@code blocks.bin}; die Klassen selbst sind Teil des Images, die Bytes bleiben leer. */
    private static JavaBlockCompiler.CompiledBytecodePackage readBlocks(Path file) throws IOException {
        try (DataInputStream data = new DataInputStream(Files.newInputStream(file))) {
            boolean userTypes = data.readBoolean();
            Map<String, byte[]> classes = new LinkedHashMap<>();
            for (int i = data.readInt(); i > 0; i--) {
                classes.put(data.readUTF(), new byte[0]);
            }
            Map<String, String> snippets = new LinkedHashMap<>();
            for (int i = data.readInt(); i > 0; i--) {
                snippets.put(data.readUTF(), data.readUTF());
            }
            Set<String> empty = new LinkedHashSet<>();
            for (int i = data.readInt(); i > 0; i--) {
                empty.add(data.readUTF());
            }
            return new JavaBlockCompiler.CompiledBytecodePackage(userTypes, classes, snippets, empty);
        }
    }

    private interface Action {
        void run() throws Exception;
    }
}
