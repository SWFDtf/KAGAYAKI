package io.github.swfdtf.iosprobe;

import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.graphics.stage3d.Gl3;
import de.swfdtf.graphics.stage3d.Stage3DAssets;
import de.swfdtf.graphics.stage3d.render.ProjectStage3DAssets;
import de.swfdtf.graphics.stage3d.render.Stage3DBackdrop;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.ui.SaveLoadScreen;
import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;
import org.graalvm.word.WordFactory;

import io.github.swfdtf.androidprobe.ScriptDriver;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** C-Schnittstelle zum iOS-Host. Alle Aufrufe kommen vom selben Thread. */
public final class Bridge {

    /** Schritte je Agentenlauf und Anzahl der Laeufe mit unterschiedlicher Menuewahl. */
    private static final int MAX_STEPS = 2000;
    private static final int STRATEGIES = 4;

    private static final List<String> AUDIO = new ArrayList<>();
    private static UiHost host;
    private static String error;
    private static String mix = "";

    private Bridge() {
    }

    /**
     * JVM-Lauf fuer den native-image-Agent: alle Screens, mehrere Menue-Strategien mit Speichern und Laden.
     *
     * @param args Projektverzeichnis (wird beschrieben: {@code saves/}), {@code blocks.bin}
     * @throws IOException bei Dateifehlern
     */
    public static void main(String[] args) throws IOException {
        Path project = Path.of(args[0]);
        JavaBlockCompiler.CompiledBytecodePackage blocks = readBlocks(Path.of(args[1]));
        for (int strategy = 0; strategy < STRATEGIES; strategy++) {
            explore(project, blocks, strategy);
        }
    }

    // Geladen wird in einer zweiten Sitzung: Laden in der laufenden hielte den Lauf an derselben Stelle fest.
    private static void explore(Path project, JavaBlockCompiler.CompiledBytecodePackage blocks, int strategy)
            throws IOException {
        UiHost player = new UiHost(project, blocks, recorder());
        UiHost loader = new UiHost(project, blocks, recorder());
        player.showMainMenu();
        player.tick(0.1);
        player.ui();
        Deque<String> labels = new ArrayDeque<>(player.session.getRuntime().getProjectAst().labels().keySet());
        Stage3DBackdrop backdrop = dryStage(player, project);
        try {
            player.step();
            for (int i = 0; i < MAX_STEPS
                    && player.session.getRuntime().getStatus() != ScriptRuntime.Status.ENDED; i++) {
                ScriptRuntime runtime = player.session.getRuntime();
                if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                    List<ScriptRuntime.ChoiceOption> open = runtime.getActiveMenu().options().stream()
                            .filter(o -> o.visible() && o.enabled()).toList();
                    player.tick(0.1);
                    player.ui();
                    player.session.choose(open.get(Math.min(strategy, open.size() - 1)).index());
                } else if (runtime.getStatus() == ScriptRuntime.Status.EXPLORING) {
                    // Beim Laufen steht das Skript: die Label der Welt einzeln anspringen.
                    if (labels.isEmpty()) {
                        break;
                    }
                    runtime.jumpToLabel(labels.poll());
                } else {
                    player.step();
                }
                if (backdrop.active()) {
                    backdrop.draw();
                }
                player.tick(0.1);
                player.ui();
                player.state();
                player.session.quickSave();
                loader.session.quickLoad();
                if (i == 5) {
                    screens(player);
                }
            }
            screens(player);
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
        }
        AUDIO.clear();
    }

    // Der Renderer laeuft auf der JVM gegen eine leere Grafikschnittstelle, damit der Agent seine Zugriffe sieht.
    private static Stage3DBackdrop dryStage(UiHost player, Path project) {
        Gl3 nothing = (Gl3) Proxy.newProxyInstance(Gl3.class.getClassLoader(), new Class<?>[] {Gl3.class},
                (proxy, method, args) -> {
                    Class<?> type = method.getReturnType();
                    if (type == int.class) {
                        return 1;
                    }
                    if (type == boolean.class) {
                        return false;
                    }
                    if (type == int[].class) {
                        return new int[] {0, 0, 1920, 1080};
                    }
                    if (type == Runnable.class) {
                        return (Runnable) () -> { };
                    }
                    return type == String.class ? "" : null;
                });
        ProjectStage3DAssets files = new ProjectStage3DAssets(project, null);
        Stage3DAssets assets = new Stage3DAssets() {
            @Override
            public byte[] bytes(String path) throws IOException {
                return files.bytes(path);
            }

            @Override
            public Image decode(byte[] encoded, String name) {
                return new Image(1, 1, new byte[4]);
            }
        };
        return new Stage3DBackdrop(() -> player.session.getRuntime().getStage3d(), () -> nothing, assets,
                System.err::println);
    }

    private static void screens(UiHost player) throws IOException {
        for (String name : player.screenNames) {
            player.openForMetadata(name);
        }
        player.saveLoad.setMode(SaveLoadScreen.Mode.SAVE);
        player.saveLoad.handleSlotAction("slot_1");
        player.openForMetadata(SaveLoadScreen.SCREEN_NAME);
        player.saveLoad.handleSlotDelete("slot_1");
        player.saveLoad.setMode(SaveLoadScreen.Mode.LOAD);
    }

    @CEntryPoint(name = "kg_start")
    static int start(IsolateThread thread, CCharPointer projectDir, CCharPointer blockFile, CCharPointer home,
            CCharPointer temp) {
        // Die Vorgaben stammen von macOS und zeigen ausserhalb der Sandbox.
        System.setProperty("user.home", CTypeConversion.toJavaString(home));
        System.setProperty("java.io.tmpdir", CTypeConversion.toJavaString(temp));
        // C-Zeiger (Word-Typen) darf ein Lambda nicht einfangen.
        Path project = Path.of(CTypeConversion.toJavaString(projectDir));
        Path classes = Path.of(CTypeConversion.toJavaString(blockFile));
        guard(() -> {
            host = new UiHost(project, readBlocks(classes), recorder());
            host.showMainMenu();
        });
        return error == null ? 0 : 1;
    }

    /** Autoplay-Schritt wie in der JVM-Referenz. */
    @CEntryPoint(name = "kg_step")
    static void step(IsolateThread thread) {
        guard(() -> host.step());
    }

    @CEntryPoint(name = "kg_tick")
    static void tick(IsolateThread thread, double seconds) {
        guard(() -> host.tick(seconds));
    }

    @CEntryPoint(name = "kg_pointer")
    static void pointer(IsolateThread thread, int phase, float x, float y) {
        guard(() -> host.pointer(phase, x, y));
    }

    @CEntryPoint(name = "kg_scroll")
    static void scroll(IsolateThread thread, float x, float y, double amount) {
        guard(() -> host.scroll(x, y, amount));
    }

    @CEntryPoint(name = "kg_escape")
    static void escape(IsolateThread thread) {
        guard(() -> host.escape());
    }

    @CEntryPoint(name = "kg_text")
    static void text(IsolateThread thread, int index, CCharPointer text) {
        String value = utf8(text);
        guard(() -> host.text(index, value));
    }

    /** 1, wenn ein laufendes Spiel zum Fortsetzen gesichert wurde. */
    @CEntryPoint(name = "kg_background")
    static int background(IsolateThread thread) {
        boolean[] saved = new boolean[1];
        guard(() -> saved[0] = host.background());
        return saved[0] ? 1 : 0;
    }

    @CEntryPoint(name = "kg_resume")
    static void resume(IsolateThread thread) {
        guard(() -> host.resume());
    }

    /** Zeichnet die Buehne in den gesetzten Ausschnitt; 1, wenn eine aktiv ist. */
    @CEntryPoint(name = "kg_draw_stage")
    static int drawStage(IsolateThread thread) {
        boolean[] drawn = new boolean[1];
        guard(() -> drawn[0] = host.drawStage());
        return drawn[0] ? 1 : 0;
    }

    /** 1, wenn ein dort aufgesetzter Finger der Buehne gehoert. */
    @CEntryPoint(name = "kg_stage_takes")
    static int stageTakes(IsolateThread thread, float x, float y) {
        boolean[] takes = new boolean[1];
        guard(() -> takes[0] = host.stageTakesTouch(x, y));
        return takes[0] ? 1 : 0;
    }

    /** {@code phase}: 0 = ab, 1 = bewegt, 2 = auf. */
    @CEntryPoint(name = "kg_stage_touch")
    static void stageTouch(IsolateThread thread, int id, int phase, float x, float y) {
        guard(() -> host.stageTouch(id, phase, x, y));
    }

    @CEntryPoint(name = "kg_stage_release")
    static void stageRelease(IsolateThread thread) {
        guard(() -> host.releaseStageTouches());
    }

    @CEntryPoint(name = "kg_stage_info")
    static int stageInfo(IsolateThread thread, CCharPointer buffer, int size) {
        String[] info = {""};
        guard(() -> info[0] = host.stageInfo());
        return write(info[0], buffer, size);
    }

    /** Zustandsvariablen, eine je Zeile (Vergleich vor Speichern und nach Laden). */
    @CEntryPoint(name = "kg_state")
    static int state(IsolateThread thread, CCharPointer buffer, int size) {
        String state;
        try {
            state = host.state();
        } catch (Throwable t) {
            state = t.toString();
        }
        return write(state, buffer, size);
    }

    /** Aufgelaufene Tonbefehle, eine Zeile je Befehl; der Aufruf leert die Liste. */
    @CEntryPoint(name = "kg_audio")
    static int audio(IsolateThread thread, CCharPointer buffer, int size) {
        if (host != null && !host.mix().equals(mix)) {
            mix = host.mix();
            AUDIO.add(0, mix);
        }
        int length = write(String.join("\n", AUDIO), buffer, size);
        AUDIO.clear();
        return length;
    }

    /** Schreibt {@link #view()} in den Puffer; liefert die noetige Laenge in Byte. */
    @CEntryPoint(name = "kg_view")
    static int view(IsolateThread thread, CCharPointer buffer, int size) {
        String view;
        try {
            view = view();
        } catch (Throwable t) {
            t.printStackTrace();
            view = "X\t" + t;
        }
        return write(view, buffer, size);
    }

    private static int write(String text, CCharPointer buffer, int size) {
        CTypeConversion.toCString(text, StandardCharsets.UTF_8, buffer, WordFactory.unsigned(size));
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    private static String utf8(CCharPointer text) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (int i = 0; text.read(i) != 0; i++) {
            bytes.write(text.read(i));
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private static ScriptRuntime.AudioBridge recorder() {
        return new ScriptRuntime.AudioBridge() {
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
        };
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
     * Zeilen {@code Kennung TAB Werte}: V Buehnengroesse, B Hintergrund, S Sprite, L Protokoll, Q Beenden,
     * X Fehler, M Hauptmenue offen, K Stick, W Menue-Knopf der 3D-Welt steht; dazu die Oberflaeche ({@code de.swfdtf.ui.UiExport}).
     */
    private static String view() {
        if (error != null) {
            return "X\t" + error.replace('\n', ' ');
        }
        int width = host.width;
        int height = host.height;
        SceneController scene = host.session.getSceneController();
        StringBuilder out = new StringBuilder();
        out.append("V\t").append(width).append('\t').append(height).append('\n');
        SpriteNode background = scene.getBackgroundNode();
        if (background != null && background.getAssetPath() != null) {
            out.append("G\t").append(background.getAssetPath()).append('\n');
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
        out.append(host.ui());
        float[] stick = host.stick();
        if (stick.length == 4) {
            out.append(String.format(Locale.ROOT, "K\t%.1f\t%.1f\t%.1f\t%.1f\n", stick[0], stick[1], stick[2],
                    stick[3]));
        }
        if (host.stageMenuKey()) {
            out.append("W\t1\n");
        }
        if (host.atMainMenu()) {
            out.append("M\t1\n");
        }
        if (host.quitRequested()) {
            host.saveMetaState();
            out.append("Q\t1\n");
        }
        if (host.started()) {
            out.append("L\t").append(host.line().replace('\n', ' ')).append('\n');
        }
        return out.toString();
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
            List<String> own = new ArrayList<>();
            for (int i = data.readInt(); i > 0; i--) {
                own.add(data.readUTF() + "\t" + data.readUTF());
            }
            ScriptDriver.ownClasses(own);
            return new JavaBlockCompiler.CompiledBytecodePackage(userTypes, classes, snippets, empty);
        }
    }

    private interface Action {
        void run() throws Exception;
    }
}
