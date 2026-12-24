package io.github.swfdtf.androidprobe;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.SaveValueCodec;
import de.swfdtf.state.StateStore;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Fuehrt ein vJava-Projekt Schritt fuer Schritt aus; identisch auf JDK und ART. */
public final class ScriptDriver {

    private final VJavaAst.ProjectAst ast;
    private final ScriptSession session;

    /**
     * Laedt und startet das Projekt.
     *
     * @param project Projektverzeichnis
     * @param blocks  vorkompilierte Java-Bloecke
     * @param audio   Tonausgabe oder {@code null}
     * @throws IOException wenn Projekt oder Zustand nicht gelesen werden koennen
     */
    public ScriptDriver(Path project, JavaBlockCompiler.CompiledBytecodePackage blocks,
            ScriptRuntime.AudioBridge audio) throws IOException {
        this(project, blocks, audio, null, null);
    }

    /**
     * Wie oben, mit eigenem Speicherverzeichnis und Uebergaengen.
     *
     * @param project     Projektverzeichnis
     * @param blocks      vorkompilierte Java-Bloecke
     * @param audio       Tonausgabe oder {@code null}
     * @param savesDir    Spielstaende oder {@code null} fuer {@code <projekt>/saves}
     * @param transitions erhaelt jeden {@code with}-Ausdruck, schon ab der ersten Szene, oder {@code null}
     * @throws IOException wenn Projekt oder Zustand nicht gelesen werden koennen
     */
    public ScriptDriver(Path project, JavaBlockCompiler.CompiledBytecodePackage blocks,
            ScriptRuntime.AudioBridge audio, Path savesDir, Consumer<String> transitions) throws IOException {
        ast = ProjectScanner.scan(project);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(project).headless(true).build());
        if (ast.descriptor() != null) {
            api.setProjectDescriptor(ast.descriptor());
        }
        session = new ScriptSession(ast, api,
                new SceneController(new SceneGraph(), null, api.getLogger(), ast.projectRoot(), false),
                savesDir != null ? savesDir : project.resolve("saves"));
        if (transitions != null) {
            session.getSceneController().setTransitionListener((context, expr) -> transitions.accept(expr));
        }
        session.getRuntime().setPrecompiledBlocks(JavaBlockCompiler.loadFromBytecode(blocks));
        session.getRuntime().setAudioBridge(audio);
        session.start();
    }

    /** {@return das gelesene Projekt} */
    public VJavaAst.ProjectAst ast() {
        return ast;
    }

    /** {@return die Laufzeit der Sitzung} */
    public ScriptRuntime runtime() {
        return session.getRuntime();
    }

    /** {@return die laufende Sitzung} */
    public ScriptSession session() {
        return session;
    }

    /** {@return die aktuelle Zeile fuer Bildschirm und Protokoll} */
    public String line() {
        ScriptRuntime runtime = session.getRuntime();
        return switch (runtime.getStatus()) {
            case WAITING_DIALOGUE -> {
                ScriptRuntime.DialoguePrompt d = runtime.getActiveDialogue();
                yield (d.speakerName() == null ? "" : d.speakerName() + ": ") + d.interpolatedText();
            }
            case WAITING_MENU -> "[Menue] " + runtime.getActiveMenu().options().stream()
                    .filter(o -> o.visible() && o.enabled()).map(ScriptRuntime.ChoiceOption::text)
                    .collect(Collectors.toList());
            case WAITING_INPUT -> "[Eingabe] " + runtime.getActiveInput().prompt();
            default -> "[" + runtime.getStatus() + "]";
        };
    }

    /** {@return ob das Skript zu Ende ist} */
    public boolean ended() {
        return session.getRuntime().getStatus() == ScriptRuntime.Status.ENDED;
    }

    /** {@return alle Zustandsvariablen als JSON, sortiert, zum Vergleich vor und nach dem Laden} */
    public List<String> state() {
        StateStore store = session.getStateStore();
        return store.keys().stream().sorted()
                .map(key -> key + "=" + SaveValueCodec.encode(store.get(key)))
                .collect(Collectors.toList());
    }

    /** Ein Tipp: weiter, erste waehlbare Menueoption, Vorgabe-Eingabe oder Pause ueberspringen. */
    public void step() {
        ScriptRuntime runtime = session.getRuntime();
        switch (runtime.getStatus()) {
            case WAITING_MENU -> session.choose(runtime.getActiveMenu().options().stream()
                    .filter(o -> o.visible() && o.enabled()).findFirst().get().index());
            case WAITING_INPUT -> session.submitInput(runtime.getActiveInput().defaultValue());
            case PAUSING -> session.update(60.0);
            default -> session.advance();
        }
    }
}
