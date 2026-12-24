package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.stage3d.Object3D;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.graphics.stage3d.Stage3DMeshes;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.Stage3DMeshLoader;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaCstParser;
import de.swfdtf.parser.VJavaSyntaxTree;
import de.swfdtf.state.StateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Das 3D-Abenteuer unter {@code 3d-dem/} auf der Engine-Buehne, von Anfang bis Ende ohne Fenster gespielt. */
class Demo3DGameTest {

    private static final Path PROJECT_DIR = Path.of("3d-dem");

    @TempDir
    Path saves;

    private ScriptSession session;

    @Test
    void demo3dProjectLintsCleanlyParsesWithZeroCstErrorsAndHasItsAssets() throws Exception {
        VJavaAst.ProjectAst project = ProjectScanner.scan(PROJECT_DIR);
        assertEquals(List.of(), project.warnings());
        assertTrue(project.screens().containsKey("welt_hud"));
        assertTrue(project.screens().containsKey("welt_karte"));
        VJavaLinter.LintReport lint = VJavaLinter.lint(PROJECT_DIR);
        assertTrue(lint.isClean(), () -> "3d-dem lint issues: " + lint.issues());
        for (Path script : project.scriptFiles()) {
            VJavaSyntaxTree cst = VJavaCstParser.parse(Files.readString(script));
            assertTrue(cst.errors().isEmpty(), () -> "CST errors in " + script + ": " + cst.errors());
        }
        for (String png : new String[] {"tiles/boden_tile.png", "tex/stein.png"}) {
            byte[] bytes = Files.readAllBytes(PROJECT_DIR.resolve("assets/images/" + png));
            assertEquals(64, ByteBuffer.wrap(bytes, 16, 4).getInt(), png);
        }
        assertArrayEquals(Demo3DModels.kristall(), Files.readAllBytes(model("kristall")));
        assertArrayEquals(Demo3DModels.schluessel(), Files.readAllBytes(model("schluessel")));
        assertTrue(Files.isRegularFile(PROJECT_DIR.resolve("obj/kiste.vjava")));
    }

    private static Path model(String name) {
        return PROJECT_DIR.resolve("assets/models/" + name + ".glb");
    }

    @Test
    void modelsHaveTheirLoopingAnimation() throws IOException {
        for (byte[] glb : new byte[][] {Demo3DModels.kristall(), Demo3DModels.schluessel()}) {
            var imported = de.swfdtf.graphics.GltfImporter.load(glb, path -> new byte[0]);
            assertEquals("idle", imported.animations().get(0).name());
        }
    }

    @Test
    void fullPlaythroughUnlocksBothAchievementsAndOpensTheStoneGate() throws Exception {
        session = open();
        session.start("start");
        ScriptRuntime runtime = session.getRuntime();
        StateStore state = session.getStateStore();
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        assertEquals("npc_aeltester", runtime.getActiveDialogue().speakerId());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.EXPLORING, runtime.getStatus());
        assertEquals(Object3D.Shape.BILLBOARD, stage().object("figur_bram").shape());

        // Zu Fuss zu Bram: sein Bild steht im Weg, der Hinweis erscheint.
        frames(120, Stage3DInput.move(1, 0));
        assertEquals("dorfplatz", state.getString("zone_id", ""));
        assertEquals("npc_aeltester", state.getString("world3d_target", ""));
        assertTrue(player().position().z > 10.5f && player().position().z < 12, "vor Bram: " + player().position().z);
        interact();
        answer(2);
        assertTrue(state.getBoolean("befragt_aeltester", false));
        assertEquals(2, state.getInt("fragen_gestellt", 0));

        visit(30, 16, 0);
        assertEquals("markt", state.getString("zone_id", ""));
        interact();
        answer(2);
        assertEquals(4, state.getInt("fragen_gestellt", 0));

        // Ohne Schluessel bleibt das Tor zu und im Weg.
        visit(32, -16, 0);
        assertEquals("steintor", state.getString("zone_id", ""));
        interact();
        next();
        assertFalse(state.getBoolean("tor_offen", false));
        frames(90, Stage3DInput.move(1, 0));
        assertTrue(player().position().z > -17.6f, "Tor blockiert: " + player().position().z);
        assertNull(stage().instance("gold_schluessel"));

        visit(-6, -14.3f, 0);
        assertEquals("ruine", state.getString("zone_id", ""));
        interact();
        next();
        assertTrue(state.getBoolean("schalter_aktiv", false));
        assertEquals("schalter_an", stage().instance("schalter").object());
        assertNotNull(stage().instance("gold_schluessel"));

        // Mitten in der Quest speichern und in einer frischen Sitzung weiterspielen.
        session.saveToSlot("mitte", "t", 0, 0, null);
        session = open();
        session.loadFromSlot("mitte");
        runtime = session.getRuntime();
        state = session.getStateStore();
        assertEquals(ScriptRuntime.Status.EXPLORING, runtime.getStatus());
        assertEquals("schalter_an", stage().instance("schalter").object());

        // Hineinlaufen sammelt den Schluessel ein.
        place(6, -12, 0);
        frames(60, Stage3DInput.move(1, 0));
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        next();
        assertTrue(state.getBoolean("hat_schluessel", false));
        assertNull(stage().instance("gold_schluessel"));

        int crystals = 0;
        for (String[] k : new String[][] {{"dorf", "-10", "22"}, {"markt", "22", "8"}, {"wald", "-36", "-22"},
            {"fluss", "-21", "23"}}) {
            place(Float.parseFloat(k[1]), Float.parseFloat(k[2]) + 2.5f, 0);
            frames(30, Stage3DInput.move(1, 0));
            assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus(), k[0]);
            next();
            assertEquals(++crystals, state.getInt("kristalle", 0));
            assertNull(stage().instance("k_" + k[0]));
        }

        visit(-30, -12, 0);
        assertEquals("waldpfad", state.getString("zone_id", ""));
        interact();
        answer(1);
        assertTrue(state.getBoolean("befragt_waldlaeufer", false));

        visit(-25, 18, 0);
        assertEquals("flussufer", state.getString("zone_id", ""));
        interact();
        assertEquals("npc_angler", runtime.getActiveDialogue().speakerId());
        runtime.advance();
        runtime.choose(0);
        runtime.advance();
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus(), "Achievement-Meldung");
        runtime.advance();
        runtime.choose(3);
        next();
        assertTrue(session.getAchievementManager().isUnlocked("ach_neugieriger_entdecker"));

        visit(32, -16, 0);
        interact();
        runtime.advance();
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        runtime.choose(0);
        frames(2, Stage3DInput.NONE);
        assertEquals(ScriptRuntime.Status.EXPLORING, runtime.getStatus());
        assertTrue(session.getAchievementManager().isUnlocked("ach_schluesselmeister"));
        assertEquals("tor_portal", stage().instance("tor").object());
        frames(90, Stage3DInput.move(1, 0));
        assertTrue(player().position().z < -20, "durch das Portal: " + player().position().z);

    }

    @Test
    void restartFromTheGateMenuRebuildsTheWorld() throws Exception {
        session = open();
        session.start("start");
        session.getRuntime().advance();
        session.getStateStore().set("hat_schluessel", true);
        session.getStateStore().set("kristalle", 3);
        visit(32, -16, 0);
        interact();
        session.getRuntime().advance();
        session.getRuntime().choose(1);
        frames(2, Stage3DInput.NONE);
        assertEquals(ScriptRuntime.Status.EXPLORING, session.getRuntime().getStatus());
        assertEquals(0, session.getStateStore().getInt("kristalle", -1));
        assertEquals("tor_zu", stage().instance("tor").object());
        assertEquals(19, player().position().z, 0.01f);
        assertNotNull(stage().instance("k_dorf"));
    }

    @Test
    void cratesArePushedAndTheFenceKeepsThePlayerDry() throws Exception {
        session = open();
        session.start("start");
        session.getRuntime().advance();
        place(4, 7, 0);
        float before = stage().instance("kiste_d").position().z;
        frames(60, Stage3DInput.move(1, 0));
        assertTrue(stage().instance("kiste_d").position().z < before - 0.5f, "Kiste geschoben");
        assertEquals(0.8f, stage().instance("kiste_c").position().y, 0.05f, "liegt oben auf dem Stapel");

        place(-34, 5, 90);
        for (int i = 0; i < 4; i++) {
            frames(1, new Stage3DInput(0, 0, 0, 0, 0, false, List.of(), 1, 1, false, true));
            frames(45, new Stage3DInput(1, 0, 0, 0, 0, false, List.of(), 1, 1, true, false));
            if (session.getRuntime().getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                next();
            }
        }
        assertTrue(player().position().x > -36.4f, "Gelaender haelt auch beim Sprung: " + player().position().x);
    }

    private ScriptSession open() throws IOException {
        EngineAPI api = new EngineAPI(EngineConfig.defaults().toBuilder().projectDir(PROJECT_DIR).headless(true)
                .build());
        api.registerService(Stage3DMeshes.class, new Stage3DMeshLoader(api));
        return new ScriptSession(ProjectScanner.scan(PROJECT_DIR), api, new SceneGraph(), null, false, saves);
    }

    private Stage3D stage() {
        return session.getRuntime().getStage3d();
    }

    private Stage3D.Instance player() {
        return stage().instance(Stage3DSimulation.PLAYER);
    }

    private void frames(int count, Stage3DInput input) {
        for (int i = 0; i < count; i++) {
            session.getRuntime().setStage3dInput(input, false);
            session.update(Stage3DSimulation.STEP);
        }
    }

    /** Setzt die Figur um (die Strecke dazwischen laeuft niemand im Test) und dreht den Blick. */
    private void place(float x, float z, float yaw) {
        player().position().set(x, 0, z);
        frames(1, new Stage3DInput(0, 0, 0, yaw - stage().cameraYaw(), -stage().cameraPitch(), false, List.of(), 1,
                1));
    }

    /** Umsetzen und warten, bis die Gebietszone gemeldet hat. */
    private void visit(float x, float z, float yaw) {
        place(x, z, yaw);
        frames(3, Stage3DInput.NONE);
        assertEquals(ScriptRuntime.Status.EXPLORING, session.getRuntime().getStatus());
    }

    private void interact() {
        frames(1, new Stage3DInput(0, 0, 0, 0, 0, true, List.of(), 1, 1));
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, session.getRuntime().getStatus(),
                "Ziel: " + session.getStateStore().getString("world3d_target", ""));
    }

    /** Letzte Zeile wegklicken; danach gehoert die Figur wieder dem Spieler. */
    private void next() {
        session.getRuntime().advance();
        frames(2, Stage3DInput.NONE);
        assertEquals(ScriptRuntime.Status.EXPLORING, session.getRuntime().getStatus());
    }

    private void answer(int questions) {
        ScriptRuntime runtime = session.getRuntime();
        runtime.advance();
        for (int q = 0; q < questions; q++) {
            assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
            runtime.choose(q);
            runtime.advance();
        }
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        runtime.choose(3);
        next();
    }
}
