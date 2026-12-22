package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Erzeugt die VS-Code-Debug-Konfiguration {@code .vscode/launch.json} für ein KAGAYAKI-Projekt (#5292).
 *
 * <p>Die erste Konfiguration ist „Spiel starten“ mit Debugger; VS Code startet sie bei „F5“ ohne weitere Auswahl.
 * Zusätzlich gibt es „Start ab Label“ (über das Eingabefeld {@code startLabel}, Engine-Argument
 * {@code --start-label}) und „An laufendes Studio anhängen“ (JDWP-Port {@value #DEBUG_PORT}). Der Attach-Eintrag
 * setzt voraus, dass das Studio mit {@code -agentlib:jdwp} auf diesem Port gestartet wurde; die Engine tut das nicht
 * selbst.</p>
 */
public final class VSCodeLaunchConfigGenerator {

    /** Relativer Pfad der erzeugten Datei im Projektverzeichnis. */
    public static final String LAUNCH_FILE = ".vscode/launch.json";

    /** Einstiegsklasse der Engine (Studio und Standalone). */
    public static final String MAIN_CLASS = "de.swfdtf.Main";

    /** JDWP-Port für „An laufendes Studio anhängen“. */
    public static final int DEBUG_PORT = 5005;

    /** Name des Eingabefelds für das Startlabel. */
    public static final String START_LABEL_INPUT = "startLabel";

    private VSCodeLaunchConfigGenerator() {
    }

    /**
     * Baut das Launch-Dokument mit allen Konfigurationen.
     *
     * @return JSON-Objekt mit {@code version}, {@code configurations} und {@code inputs}
     */
    public static JsonObject create() {
        JsonObject root = new JsonObject();
        root.addProperty("version", "0.2.0");

        JsonArray configurations = new JsonArray();
        configurations.add(gameLaunch("KAGAYAKI: Spiel starten", launchArgs()));

        JsonArray labelArgs = launchArgs();
        labelArgs.add("--start-label");
        labelArgs.add("${input:" + START_LABEL_INPUT + "}");
        configurations.add(gameLaunch("KAGAYAKI: Start ab Label", labelArgs));

        JsonObject attach = new JsonObject();
        attach.addProperty("type", "java");
        attach.addProperty("name", "KAGAYAKI: An laufendes Studio anhängen");
        attach.addProperty("request", "attach");
        attach.addProperty("hostName", "localhost");
        attach.addProperty("port", DEBUG_PORT);
        configurations.add(attach);
        root.add("configurations", configurations);

        JsonObject startLabelInput = new JsonObject();
        startLabelInput.addProperty("id", START_LABEL_INPUT);
        startLabelInput.addProperty("type", "promptString");
        startLabelInput.addProperty("description", "Startlabel des vJava-Skripts");
        startLabelInput.addProperty("default", "start");
        JsonArray inputs = new JsonArray();
        inputs.add(startLabelInput);
        root.add("inputs", inputs);
        return root;
    }

    /**
     * Liefert das Launch-Dokument als eingerückten JSON-Text.
     *
     * @return JSON-Text für {@link #LAUNCH_FILE}
     */
    public static String toJson() {
        return new GsonBuilder().setPrettyPrinting().create().toJson(create()) + System.lineSeparator();
    }

    /**
     * Schreibt {@link #LAUNCH_FILE} in das Projektverzeichnis und legt das Verzeichnis {@code .vscode} an.
     *
     * @param projectDir Wurzel des KAGAYAKI-Projekts
     * @return Pfad der geschriebenen Datei
     * @throws IOException wenn das Schreiben fehlschlägt
     */
    public static Path write(Path projectDir) throws IOException {
        Path target = projectDir.resolve(LAUNCH_FILE);
        Files.createDirectories(target.getParent());
        Files.writeString(target, toJson(), StandardCharsets.UTF_8);
        return target;
    }

    private static JsonArray launchArgs() {
        JsonArray args = new JsonArray();
        args.add("--standalone");
        args.add("${workspaceFolder}");
        return args;
    }

    private static JsonObject gameLaunch(String name, JsonArray args) {
        JsonObject config = new JsonObject();
        config.addProperty("type", "java");
        config.addProperty("name", name);
        config.addProperty("request", "launch");
        config.addProperty("mainClass", MAIN_CLASS);
        config.add("args", args);
        config.addProperty("vmArgs", "-XstartOnFirstThread");
        config.addProperty("console", "integratedTerminal");
        return config;
    }
}
