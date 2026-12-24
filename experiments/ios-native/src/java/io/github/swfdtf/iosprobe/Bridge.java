package io.github.swfdtf.iosprobe;

import de.swfdtf.core.ProjectDescriptor;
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

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** C-Schnittstelle zum iOS-Host. Alle Aufrufe kommen vom selben Thread. */
public final class Bridge {

    /** Schritte je Agentenlauf und Anzahl der Laeufe mit unterschiedlicher Menuewahl. */
    private static final int MAX_STEPS = 2000;
    private static final int STRATEGIES = 4;

    private static final List<String> AUDIO = new ArrayList<>();
    private static ScriptDriver driver;
    private static Path project;
    private static JavaBlockCompiler.CompiledBytecodePackage blocks;
    private static String error;

    private Bridge() {
    }

    /**
     * JVM-Lauf fuer den native-image-Agent: mehrere Menue-Strategien mit Speichern und Laden.
     *
     * @param args Projektverzeichnis (wird beschrieben: {@code saves/}), {@code blocks.bin}
     * @throws IOException bei Dateifehlern
     */
    public static void main(String[] args) throws IOException {
        project = Path.of(args[0]);
        blocks = readBlocks(Path.of(args[1]));
        for (int strategy = 0; strategy < STRATEGIES; strategy++) {
            explore(strategy);
        }
    }

    // Geladen wird in einer zweiten Sitzung: Laden in der laufenden hielte den Lauf an derselben Stelle fest.
    private static void explore(int strategy) throws IOException {
        restart();
        ScriptDriver player = driver;
        restart();
        ScriptDriver loader = driver;
        driver = player;
        try {
            for (int i = 0; i < MAX_STEPS && !driver.ended() && error == null; i++) {
                ScriptRuntime runtime = driver.runtime();
                if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                    List<ScriptRuntime.ChoiceOption> open = runtime.getActiveMenu().options().stream()
                            .filter(o -> o.visible() && o.enabled()).toList();
                    driver.session().choose(open.get(Math.min(strategy, open.size() - 1)).index());
                } else {
                    driver.step();
                }
                view();
                driver.state();
                AUDIO.clear();
                save();
                loader.session().quickLoad();
            }
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
        }
    }

    @CEntryPoint(name = "kg_start")
    static int start(IsolateThread thread, CCharPointer projectDir, CCharPointer blockFile, CCharPointer home,
            CCharPointer temp) {
        // Die Vorgaben stammen von macOS und zeigen ausserhalb der Sandbox.
        System.setProperty("user.home", CTypeConversion.toJavaString(home));
        System.setProperty("java.io.tmpdir", CTypeConversion.toJavaString(temp));
        // C-Zeiger (Word-Typen) darf ein Lambda nicht einfangen.
        project = Path.of(CTypeConversion.toJavaString(projectDir));
        Path classes = Path.of(CTypeConversion.toJavaString(blockFile));
        guard(() -> {
            blocks = readBlocks(classes);
            restart();
        });
        return error == null ? 0 : 1;
    }

    /** {@code tap != 0}: ein Tipp wie am Geraet, sonst ein Autoplay-Schritt wie in der Referenz. */
    @CEntryPoint(name = "kg_step")
    static void step(IsolateThread thread, int tap) {
        guard(() -> {
            if (driver.ended()) {
                return;
            }
            if (tap == 0) {
                driver.step();
                return;
            }
            ScriptRuntime.Status status = driver.runtime().getStatus();
            // Menue und Eingabe beantwortet nur kg_choose bzw. kg_submit.
            if (status != ScriptRuntime.Status.WAITING_MENU && status != ScriptRuntime.Status.WAITING_INPUT) {
                driver.session().advance();
            }
        });
    }

    @CEntryPoint(name = "kg_choose")
    static void choose(IsolateThread thread, int index) {
        guard(() -> {
            // Ein Menue mit Frist kann inzwischen abgelaufen sein.
            if (driver.runtime().getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                driver.session().choose(index);
            }
        });
    }

    @CEntryPoint(name = "kg_submit")
    static void submit(IsolateThread thread, CCharPointer text) {
        String value = utf8(text);
        guard(() -> {
            if (driver.runtime().getStatus() == ScriptRuntime.Status.WAITING_INPUT) {
                driver.session().submitInput(value);
            }
        });
    }

    @CEntryPoint(name = "kg_update")
    static void update(IsolateThread thread, double seconds) {
        guard(() -> driver.session().update(seconds));
    }

    /** Schnellspielstand schreiben; die Meldung fuer den Spieler landet im Puffer. */
    @CEntryPoint(name = "kg_save")
    static void save(IsolateThread thread, CCharPointer buffer, int size) {
        write(save(), buffer, size);
    }

    /** Schnellspielstand laden; die Meldung fuer den Spieler landet im Puffer. */
    @CEntryPoint(name = "kg_load")
    static void load(IsolateThread thread, CCharPointer buffer, int size) {
        write(load(), buffer, size);
    }

    @CEntryPoint(name = "kg_restart")
    static void restart(IsolateThread thread) {
        error = null;
        guard(Bridge::restart);
    }

    /** Zustandsvariablen, eine je Zeile (Vergleich vor Speichern und nach Laden). */
    @CEntryPoint(name = "kg_state")
    static void state(IsolateThread thread, CCharPointer buffer, int size) {
        String state;
        try {
            state = String.join("\n", driver.state());
        } catch (Throwable t) {
            state = t.toString();
        }
        write(state, buffer, size);
    }

    /** Aufgelaufene Tonbefehle, eine Zeile je Befehl; der Aufruf leert die Liste. */
    @CEntryPoint(name = "kg_audio")
    static void audio(IsolateThread thread, CCharPointer buffer, int size) {
        write(String.join("\n", AUDIO), buffer, size);
        AUDIO.clear();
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
        write(view, buffer, size);
    }

    private static void write(String text, CCharPointer buffer, int size) {
        CTypeConversion.toCString(text, StandardCharsets.UTF_8, buffer, WordFactory.unsigned(size));
    }

    private static String utf8(CCharPointer text) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (int i = 0; text.read(i) != 0; i++) {
            bytes.write(text.read(i));
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private static void restart() throws IOException {
        AUDIO.add("reset");
        driver = new ScriptDriver(project, blocks, new ScriptRuntime.AudioBridge() {
            @Override
            public void play(String ch, String path, boolean loop, double fadeIn, double vol) {
                AUDIO.add("play\t" + ch + '\t' + path + '\t' + (loop ? 1 : 0) + '\t' + fadeIn + '\t' + vol);
            }

            @Override
            public void queue(String ch, List<String> paths) {
                paths.forEach(path -> AUDIO.add("queue\t" + ch + '\t' + path));
            }

            @Override
            public void stop(String ch, double fadeOut) {
                AUDIO.add("stop\t" + ch + '\t' + fadeOut);
            }

            @Override
            public void voice(String path) {
                play("voice", path, false, 0, 1);
            }
        });
    }

    // Fehler beim Speichern und Laden sind behebbar und duerfen die Sitzung nicht sperren (guard).
    private static String save() {
        try {
            driver.session().quickSave();
            return "Gespeichert.";
        } catch (Throwable t) {
            t.printStackTrace();
            return "Speichern fehlgeschlagen: " + t.getMessage();
        }
    }

    private static String load() {
        try {
            driver.session().quickLoad();
            error = null;
            return "Geladen.";
        } catch (NoSuchFileException e) {
            return "Kein Spielstand vorhanden.";
        } catch (Throwable t) {
            t.printStackTrace();
            return "Laden fehlgeschlagen: " + t.getMessage();
        }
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

    /**
     * Zeilen {@code Kennung TAB Werte}: V Buehnengroesse, B Hintergrund, S Sprite, N Sprecher, T Text,
     * O Menueoption, I Eingabe, L Protokoll, E Ende.
     */
    private static String view() {
        if (error != null) {
            return "T\t" + field(error);
        }
        ScriptRuntime runtime = driver.runtime();
        SceneController scene = driver.session().getSceneController();
        ProjectDescriptor descriptor = driver.ast().descriptor();
        int width = descriptor == null ? 1920 : descriptor.getLogicalWidth();
        int height = descriptor == null ? 1080 : descriptor.getLogicalHeight();
        StringBuilder out = new StringBuilder();
        out.append("V\t").append(width).append('\t').append(height).append('\n');
        SpriteNode background = scene.getBackgroundNode();
        if (background != null && background.getAssetPath() != null) {
            out.append("B\t").append(background.getAssetPath()).append('\n');
        }
        for (SceneNode node : scene.getSceneGraph().getLayer(SceneGraph.LAYER_MASTER).getSortedNodes()) {
            if (node instanceof SpriteNode sprite && sprite.isVisible() && sprite.getAssetPath() != null) {
                Transform2D t = sprite.getTransform();
                Rect2f b = t.resolveBounds(sprite.getWidth(), sprite.getHeight(), width, height);
                out.append("S\t").append(sprite.getAssetPath()).append('\t').append(b.x()).append('\t')
                        .append(b.y()).append('\t').append(b.width()).append('\t').append(b.height())
                        .append('\t').append(t.getAlpha()).append('\n');
            }
        }
        switch (runtime.getStatus()) {
            case WAITING_DIALOGUE -> {
                ScriptRuntime.DialoguePrompt dialogue = runtime.getActiveDialogue();
                if (dialogue.speakerName() != null && !dialogue.speakerName().isEmpty()) {
                    out.append("N\t").append(field(dialogue.speakerName())).append('\n');
                }
                text(out, dialogue.interpolatedText());
            }
            case WAITING_MENU -> {
                ScriptRuntime.MenuPrompt menu = runtime.getActiveMenu();
                if (menu.caption() != null) {
                    text(out, menu.caption());
                }
                for (ScriptRuntime.ChoiceOption option : menu.options()) {
                    if (option.visible()) {
                        out.append("O\t").append(option.index()).append('\t').append(option.enabled() ? 1 : 0)
                                .append('\t').append(field(plain(option.text()))).append('\n');
                    }
                }
            }
            case WAITING_INPUT -> {
                ScriptRuntime.InputPrompt input = runtime.getActiveInput();
                out.append("I\t").append(input.maxLength()).append('\t')
                        .append(field(input.defaultValue() == null ? "" : input.defaultValue())).append('\t')
                        .append(field(plain(input.prompt()))).append('\n');
                text(out, input.prompt());
            }
            case ENDED -> out.append("T\tEnde.\nE\t1\n");
            default -> {
            }
        }
        return out.append("L\t").append(driver.line().replace('\n', ' ')).append('\n').toString();
    }

    // U+2028 bricht im Host um, ohne die Zeile des Protokolls zu beenden.
    private static String field(String value) {
        return value.replace('\t', ' ').replace('\n', '\u2028');
    }

    private static String plain(String markup) {
        StringBuilder out = new StringBuilder();
        append(out, DialogueMarkupParser.parse(markup).nodes());
        return out.toString();
    }

    private static void text(StringBuilder out, String markup) {
        out.append("T\t").append(field(plain(markup))).append('\n');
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
