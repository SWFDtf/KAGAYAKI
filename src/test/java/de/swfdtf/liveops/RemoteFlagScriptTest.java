package de.swfdtf.liveops;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.ScriptFlags;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Akzeptanz {@code #5840}: {@code flag("new_ending")} liest den Wert aus {@link RemoteConfig} mit lokalem Standard.
 * Ein im Remote-Dokument umgeschaltetes Flag ändert den Skriptzweig nach einem Neustart, nicht im laufenden Betrieb.
 */
class RemoteFlagScriptTest {

    private static final long NOW = 1_800_000_000_000L;
    private static final String FLAG = "new_ending";

    private static final String SCRIPT = """
            define lena = Character("Lena", color="#58a6ff", image="lena", voice_tag="lena")

            label start:
                if flag("new_ending"):
                    lena "Neues Ende."
                else:
                    lena "Altes Ende."
                return
            """;

    private static KeyPair trusted;

    @BeforeAll
    static void keys() throws Exception {
        trusted = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
    }

    @AfterEach
    void resetFlags() {
        ScriptFlags.reset();
    }

    private static RemoteConfig newConfig() {
        Map<String, Object> defaults = new LinkedHashMap<>();
        defaults.put(FLAG, false);
        return new RemoteConfig(Map.of("live-1", trusted.getPublic()), defaults);
    }

    private static byte[] signedDocument(long version, boolean enabled) throws Exception {
        String payload = "{\"configVersion\":" + version + ",\"notBefore\":" + (NOW - 1000)
                + ",\"expiresAt\":" + (NOW + 60_000) + ",\"values\":{\"" + FLAG + "\":" + enabled + "}}";
        return RemoteConfig.signDocument(payload, "live-1", trusted.getPrivate());
    }

    private static String startDialogue(Path projectDir) throws Exception {
        VJavaAst.ProjectAst project = ProjectScanner.scan(projectDir);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(projectDir).headless(true).build());
        ScriptSession session = new ScriptSession(project, api);
        session.start();
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, session.getRuntime().getStatus());
        return session.getRuntime().getActiveDialogue().interpolatedText();
    }

    @Test
    void remoteFlagSwitchesScriptBranchOnlyAfterRestart(@TempDir Path projectDir) throws Exception {
        Files.writeString(projectDir.resolve("main.vjava"), SCRIPT);

        // Start ohne Remote-Dokument: lokaler Standard false.
        ScriptFlags.install(RemoteFlags.fromRemoteConfig(newConfig()));
        assertEquals("Altes Ende.", startDialogue(projectDir));

        // Das Dokument mit true liegt bereit, der laufende Prozess lädt es nicht neu: Zweig bleibt.
        byte[] published = signedDocument(2, true);
        assertEquals("Altes Ende.", startDialogue(projectDir));

        // Neustart: die Konfiguration wird mit dem Dokument geladen, der Zweig ändert sich.
        RemoteConfig restarted = newConfig();
        assertEquals(RemoteConfig.Status.APPLIED, restarted.load(published, NOW));
        ScriptFlags.install(RemoteFlags.fromRemoteConfig(restarted));
        assertEquals("Neues Ende.", startDialogue(projectDir));
    }

    @Test
    void unknownFlagIsOff() {
        assertFalse(RemoteFlags.fromRemoteConfig(newConfig()).isEnabled("unbekannt"));
    }
}
