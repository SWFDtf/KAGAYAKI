package io.github.swfdtf.androidprobe;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.GameCode;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.SaveValueCodec;
import de.swfdtf.state.StateStore;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Fuehrt ein vJava-Projekt Schritt fuer Schritt aus; identisch auf JDK und ART. */
public final class ScriptDriver {

    /** Eigene Klassen aus {@code blocks.bin}: Name, Tabulator, Quelldatei. */
    private static List<String> ownClasses = List.of();

    private final VJavaAst.ProjectAst ast;
    private final ScriptSession session;

    /**
     * Merkt sich die mitgebauten Klassen der {@code .java}-Dateien.
     *
     * @param listing Zeilen aus Klassenname, Tabulator und Quelldatei
     */
    public static void ownClasses(List<String> listing) {
        ownClasses = List.copyOf(listing);
    }

    /**
     * Setzt die mitgebauten Klassen; ohne eigene Klassen geschieht nichts.
     *
     * @param runtime Laufzeit
     */
    public static void installOwnClasses(ScriptRuntime runtime) {
        if (ownClasses.isEmpty()) {
            return;
        }
        VJavaAst.ProjectAst project = runtime.getProjectAst();
        List<Class<?>> types = new ArrayList<>();
        Map<String, String> sources = new HashMap<>();
        for (String line : ownClasses) {
            String[] parts = line.split("\t", -1);
            try {
                types.add(Class.forName(parts[0], false, ScriptDriver.class.getClassLoader()));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("Klasse fehlt in der App: " + parts[0], e);
            }
            if (!parts[1].isEmpty()) {
                sources.put(parts[0], parts[1]);
            }
        }
        runtime.setGameCode(GameCode.fromClasses(types, sources, project.javaImports(),
                project.descriptor() != null && project.descriptor().isJavaFullAccess()));
    }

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
        this(project, blocks, audio, null);
    }

    /**
     * Wie oben mit bereits geladenen eigenen Klassen (Referenzlauf auf dem JDK).
     *
     * @param project Projektverzeichnis
     * @param blocks  vorkompilierte Java-Bloecke
     * @param audio   Tonausgabe oder {@code null}
     * @param code    eigene Klassen oder {@code null} fuer die mitgebauten
     * @throws IOException wenn Projekt oder Zustand nicht gelesen werden koennen
     */
    public ScriptDriver(Path project, JavaBlockCompiler.CompiledBytecodePackage blocks,
            ScriptRuntime.AudioBridge audio, GameCode code) throws IOException {
        ast = ProjectScanner.scan(project);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(project).headless(true).build());
        if (ast.descriptor() != null) {
            api.setProjectDescriptor(ast.descriptor());
        }
        session = new ScriptSession(ast, api);
        session.getRuntime().setPrecompiledBlocks(JavaBlockCompiler.loadFromBytecode(blocks));
        session.getRuntime().setAudioBridge(audio);
        if (code != null) {
            session.getRuntime().setGameCode(code);
        } else {
            installOwnClasses(session.getRuntime());
        }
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
        return line(session.getRuntime());
    }

    /**
     * @param runtime Laufzeit
     * @return die aktuelle Zeile fuer das Protokoll
     */
    public static String line(ScriptRuntime runtime) {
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
        return state(session);
    }

    /**
     * @param session Sitzung
     * @return alle Zustandsvariablen als JSON, sortiert
     */
    public static List<String> state(ScriptSession session) {
        StateStore store = session.getStateStore();
        return store.keys().stream().sorted()
                .map(key -> key + "=" + SaveValueCodec.encode(store.get(key)))
                .collect(Collectors.toList());
    }

    /** Ein Tipp: weiter, erste waehlbare Menueoption, Vorgabe-Eingabe oder Pause ueberspringen. */
    public void step() {
        step(session);
    }

    /**
     * @param session Sitzung, die einen Schritt weiter soll
     */
    public static void step(ScriptSession session) {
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
