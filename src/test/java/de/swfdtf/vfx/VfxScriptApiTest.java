package de.swfdtf.vfx;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.BoneNode2D;
import de.swfdtf.graphics.Skeleton2D;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;

import static de.swfdtf.vfx.VfxTestAssets.asset;
import static de.swfdtf.vfx.VfxTestAssets.life;
import static de.swfdtf.vfx.VfxTestAssets.rate;
import static de.swfdtf.vfx.VfxTestAssets.world;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Akzeptanztest für {@code #4848}: {@code vfx.play("spark", at = hero.hand_r)} folgt dem Bone ohne Drift. */
class VfxScriptApiTest {

    private static final EmitterAsset SPARK = asset("spark", true, rate(64f), life(10f, 10f));
    private static final Function<String, Object> NO_VARIABLES = text -> null;

    private final Skeleton2D skeleton = new Skeleton2D();
    private final BoneNode2D arm = skeleton.addBone("arm", null, 2.0);
    private final BoneNode2D hand = skeleton.addBone("hand_r", arm, 1.0);
    private final VfxWorld world = world(1L);
    private final VfxScriptApi api = new VfxScriptApi(world);

    VfxScriptApiTest() {
        pose(0);
        api.registerEffect("spark", SPARK);
        api.bindBones("hero", new VfxScriptApi.BoneSource() {
            @Override
            public List<String> boneNames() {
                return skeleton.bones().stream().map(BoneNode2D::name).toList();
            }

            @Override
            public boolean bonePosition(String bone, float[] out) {
                BoneNode2D node = skeleton.bone(bone);
                if (node == null) {
                    return false;
                }
                out[0] = (float) node.worldX();
                out[1] = (float) node.worldY();
                out[2] = 0f;
                return true;
            }
        });
    }

    private void pose(int frame) {
        arm.setLocal(frame * 0.1, 1.0, frame * 0.07, 1.0, 1.0);
        hand.setLocal(2.0, 0.0, 0.0, 1.0, 1.0);
        skeleton.update();
    }

    @Test
    void scriptedPlayFollowsTheBoneOverHundredFramesWithoutDrift(@TempDir Path project) throws IOException {
        Files.writeString(project.resolve("script.vjava"),
                "label start:\n    vfx.play(\"spark\", at = hero.hand_r)\n    pause\n");
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(project),
                new EngineAPI(EngineConfig.builder().headless(true).build()));
        runtime.setHostCommandHandler("vfx", api::execute);
        runtime.start("start");
        int handle = api.handle("spark");
        assertNotEquals(-1, handle);

        float[][] expected = new float[100][2];
        float[] origin = new float[3];
        for (int f = 0; f < 100; f++) {
            pose(f + 1);
            api.update(1f / 64f);
            expected[f][0] = (float) hand.worldX();
            expected[f][1] = (float) hand.worldY();
            world.position(handle, origin);
            assertEquals(expected[f][0], origin[0], "Frame " + f);
            assertEquals(expected[f][1], origin[1], "Frame " + f);
        }
        assertNotEquals(expected[0][0], expected[99][0], "Bone muss sich bewegt haben");
        // Genau ein Partikel je Frame, jedes exakt am Bone seines Frames
        float[] data = new float[8 * SPARK.maxParticles()];
        assertEquals(100, world.writeRenderData(handle, data));
        for (int f = 0; f < 100; f++) {
            assertEquals(expected[f][0], data[f * 8], "Partikel " + f);
            assertEquals(expected[f][1], data[f * 8 + 1], "Partikel " + f);
        }
    }

    @Test
    void attachSetAndStopControlTheRunningEffect() {
        api.execute("play", List.of("\"spark\"", "id = \"s1\""), NO_VARIABLES);
        int handle = api.handle("s1");
        float[] origin = new float[3];
        world.position(handle, origin);
        assertEquals(0f, origin[0]);
        api.execute("attach", List.of("\"s1\"", "hero.arm"), NO_VARIABLES);
        world.position(handle, origin);
        assertEquals((float) arm.worldY(), origin[1]);
        api.execute("set", List.of("\"s1\"", "\"rate\"", "speed"), text -> 128L);
        api.execute("set", List.of("\"s1\"", "\"sizeScale\"", "2"), NO_VARIABLES);
        api.execute("set", List.of("\"s1\"", "\"tint\"", "[1, 0, 0, 0.5]"), NO_VARIABLES);
        api.update(1f / 64f);
        float[] data = new float[16];
        assertEquals(2, world.writeRenderData(handle, data));
        assertEquals(0.2f, data[3], 1e-6f);
        assertEquals(0f, data[5]);
        assertEquals(0.5f, data[7]);
        api.execute("stop", List.of("\"s1\""), NO_VARIABLES);
        assertEquals(-1, api.handle("s1"));
    }

    @Test
    void typeCheckRejectsWrongArguments() {
        for (List<String> bad : List.of(List.of("boom", "\"spark\""), List.of("play", "spark"),
                List.of("play", "\"nope\""), List.of("play", "\"spark\"", "at = hero.tail"),
                List.of("play", "\"spark\"", "speed = 1"), List.of("stop"),
                List.of("set", "\"s\"", "\"rate\"", "\"fast\""), List.of("set", "\"s\"", "\"tint\"", "3"),
                List.of("set", "\"s\"", "\"colour\"", "3"))) {
            assertThrows(IllegalArgumentException.class,
                    () -> api.check(bad.get(0), bad.subList(1, bad.size())), bad.toString());
        }
        api.execute("play", List.of("\"spark\""), NO_VARIABLES);
        assertThrows(IllegalArgumentException.class,
                () -> api.execute("set", List.of("\"spark\"", "\"rate\"", "name"), text -> "text"));
    }

    @Test
    void completionOffersCommandsEffectsAnchorsParametersAndIds() {
        assertEquals(List.of("vfx.play"), api.complete("    vfx.p"));
        assertEquals(List.of("spark"), api.complete("vfx.play(\"sp"));
        assertEquals(List.of("hero.hand_r"), api.complete("vfx.play(\"spark\", at = hero.h"));
        assertEquals(List.of("hero.arm", "hero.hand_r"), api.complete("vfx.attach(\"spark\", "));
        assertEquals(List.of("rate"), api.complete("vfx.set(\"spark\", \"ra"));
        api.execute("play", List.of("\"spark\"", "id = \"s1\""), NO_VARIABLES);
        assertEquals(List.of("s1"), api.complete("vfx.stop(\""));
    }
}
