package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest #5292: der Launch-Provider liefert Debug-Konfigurationen für Spiel-Start, Attach an ein
 * laufendes Studio und Start ab Label. Die Startargumente werden gegen {@link EngineConfig#fromArgs(String[])}
 * geprüft, damit sie der echten Engine entsprechen. Ob VS Code „F5“ in einem frischen Projekt ohne Handgriff startet,
 * wird hier nicht ausgeführt.
 */
class VSCodeLaunchConfigGeneratorTest {

    @Test
    void firstConfigurationStartsGameWithDebuggerForF5() {
        JsonObject first = configurations().get(0).getAsJsonObject();
        assertEquals("java", first.get("type").getAsString());
        assertEquals("launch", first.get("request").getAsString());
        assertEquals(VSCodeLaunchConfigGenerator.MAIN_CLASS, first.get("mainClass").getAsString());
        assertTrue(first.get("vmArgs").getAsString().contains("-XstartOnFirstThread"));

        EngineConfig config = EngineConfig.fromArgs(argsOf(first).toArray(String[]::new));
        assertEquals(EngineMode.STANDALONE_GAME, config.engineMode());
    }

    @Test
    void startLabelConfigPassesLabelToEngine() {
        JsonObject labelConfig = configurations().get(1).getAsJsonObject();
        List<String> args = argsOf(labelConfig);
        assertTrue(args.contains("--start-label"));

        List<String> resolved = new ArrayList<>();
        for (String arg : args) {
            resolved.add(arg.equals("${input:" + VSCodeLaunchConfigGenerator.START_LABEL_INPUT + "}") ? "intro" : arg);
        }
        assertEquals("intro", EngineConfig.fromArgs(resolved.toArray(String[]::new)).startLabel());

        JsonArray inputs = VSCodeLaunchConfigGenerator.create().getAsJsonArray("inputs");
        assertEquals(VSCodeLaunchConfigGenerator.START_LABEL_INPUT,
                inputs.get(0).getAsJsonObject().get("id").getAsString());
    }

    @Test
    void attachConfigUsesDebugPort() {
        JsonObject attach = configurations().get(2).getAsJsonObject();
        assertEquals("attach", attach.get("request").getAsString());
        assertEquals(VSCodeLaunchConfigGenerator.DEBUG_PORT, attach.get("port").getAsInt());
    }

    @Test
    void writeCreatesLaunchJsonInVscodeFolder(@TempDir Path projectDir) throws IOException {
        Path written = VSCodeLaunchConfigGenerator.write(projectDir);
        assertEquals(projectDir.resolve(VSCodeLaunchConfigGenerator.LAUNCH_FILE), written);
        String text = Files.readString(written, StandardCharsets.UTF_8);
        assertEquals(VSCodeLaunchConfigGenerator.toJson(), text);
        assertEquals(3, JsonParser.parseString(text).getAsJsonObject().getAsJsonArray("configurations").size());
    }

    private static JsonArray configurations() {
        return VSCodeLaunchConfigGenerator.create().getAsJsonArray("configurations");
    }

    private static List<String> argsOf(JsonObject config) {
        List<String> args = new ArrayList<>();
        for (var element : config.getAsJsonArray("args")) {
            args.add(element.getAsString());
        }
        return args;
    }
}
