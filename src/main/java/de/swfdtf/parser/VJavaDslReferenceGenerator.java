package de.swfdtf.parser;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generates an authoritative Markdown reference for every permitted {@link VJavaAst.Statement}
 * in the KAGAYAKI {@code .vjava} DSL and verifies that every documented code example parses cleanly.
 */
public final class VJavaDslReferenceGenerator {

    /**
     * Documentation entry for a single {@link VJavaAst.Statement} subtype.
     *
     * @param statementName AST record simple name
     * @param syntax        canonical DSL syntax signature
     * @param description   concise behavioral summary
     * @param exampleScript valid multi-line {@code .vjava} snippet using the command
     */
    public record DslEntry(String statementName, String syntax, String description, String exampleScript) {
    }

    private static final Map<Class<? extends VJavaAst.Statement>, DslEntry> ENTRIES = createEntries();

    private VJavaDslReferenceGenerator() {
    }

    /**
     * Returns an unmodifiable map covering all permitted {@link VJavaAst.Statement} classes.
     *
     * @return immutable map of statement class to reference entry
     */
    public static Map<Class<? extends VJavaAst.Statement>, DslEntry> getEntries() {
        return ENTRIES;
    }

    /**
     * Renders the complete Markdown reference document covering all permitted DSL statements.
     *
     * @return Markdown documentation string
     */
    public static String generateMarkdown() {
        StringBuilder sb = new StringBuilder();
        sb.append("# KAGAYAKI `.vjava` DSL Reference\n\n");
        for (DslEntry entry : ENTRIES.values()) {
            sb.append("## `").append(entry.statementName()).append("`\n\n");
            sb.append("- **Syntax:** `").append(entry.syntax()).append("`\n");
            sb.append("- **Description:** ").append(entry.description()).append("\n\n");
            sb.append("```vjava\n").append(entry.exampleScript().stripTrailing()).append("\n```\n\n");
        }
        return sb.toString();
    }

    /**
     * Verifies at runtime that every permitted subclass of {@link VJavaAst.Statement} has a
     * documented entry whose example script parses without errors via {@link VJavaParser}.
     *
     * @return number of verified statement types
     */
    public static int verifyAllExamplesParse() {
        Class<?>[] permitted = VJavaAst.Statement.class.getPermittedSubclasses();
        if (permitted == null || permitted.length == 0) {
            throw new IllegalStateException("No permitted subclasses found on VJavaAst.Statement");
        }
        for (Class<?> cls : permitted) {
            DslEntry entry = ENTRIES.get(cls);
            if (entry == null) {
                throw new IllegalStateException("Missing DSL reference entry for: " + cls.getSimpleName());
            }
            String wrapped = entry.exampleScript().contains("label ")
                    ? entry.exampleScript()
                    : "label ref_check:\n" + indentLines(entry.exampleScript()) + "\n";
            VJavaParser.parse(Path.of("dsl_ref_" + cls.getSimpleName() + ".vjava"), wrapped);
        }
        return permitted.length;
    }

    private static String indentLines(String text) {
        String[] lines = text.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append("    ").append(line).append('\n');
        }
        return sb.toString();
    }

    private static void reg(
            Map<Class<? extends VJavaAst.Statement>, DslEntry> map,
            Class<? extends VJavaAst.Statement> cls,
            String syntax,
            String desc,
            String example
    ) {
        map.put(cls, new DslEntry(cls.getSimpleName(), syntax, desc, example));
    }

    private static Map<Class<? extends VJavaAst.Statement>, DslEntry> createEntries() {
        Map<Class<? extends VJavaAst.Statement>, DslEntry> m = new LinkedHashMap<>();
        reg(m, VJavaAst.JavaBlockStatement.class, "@->{ ... }<<", "Executes an embedded Java 21 block.",
                "@->{\nstate.set(\"ready\", true);\n}<<");
        reg(m, VJavaAst.SceneStatement.class, "scene <bgTag> [with <trans>]", "Sets the stage background.",
                "scene bg_forest with fade");
        reg(m, VJavaAst.ShowStatement.class, "show <tag> [attrs] [at <pos>]", "Displays a sprite.",
                "show lena happy at center");
        reg(m, VJavaAst.HideStatement.class, "hide <tag> [with <trans>]", "Hides an active sprite.",
                "hide lena with dissolve");
        reg(m, VJavaAst.SayStatement.class, "[speaker] \"<text>\"", "Displays a dialogue line.",
                "lena \"Hello world!\"");
        reg(m, VJavaAst.JumpStatement.class, "jump <label>", "Jumps unconditionally to a label.",
                "jump next_scene");
        reg(m, VJavaAst.CallStatement.class, "call <label>", "Calls a subroutine label.",
                "call helper_scene");
        reg(m, VJavaAst.ReturnStatement.class, "return [expr]", "Returns from a subroutine or label.",
                "return");
        reg(m, VJavaAst.PlayStatement.class, "play <ch> \"<path>\" [loop]", "Plays audio on a channel.",
                "play music \"assets/audio/bgm.wav\" loop");
        reg(m, VJavaAst.QueueStatement.class, "queue <ch> \"<p1>\" \"<p2>\"", "Queues sequential audio.",
                "queue music \"assets/audio/a.wav\" \"assets/audio/b.wav\"");
        reg(m, VJavaAst.StopStatement.class, "stop <ch> [fadeout <s>]", "Stops audio on a channel.",
                "stop music fadeout 0.5");
        reg(m, VJavaAst.VoiceStatement.class, "voice \"<path>\"", "Attaches voice audio to next line.",
                "voice \"assets/audio/voice/line1.wav\"");
        reg(m, VJavaAst.ApplySnapshotStatement.class, "apply_snapshot \"<name>\" [over <s>s]",
                "Fades to an audio_snapshot.", "apply_snapshot \"tunnel\" over 1.2s");
        reg(m, VJavaAst.NvlStatement.class, "nvl show|hide|clear", "Controls NVL narrative mode.",
                "nvl show");
        reg(m, VJavaAst.BlockRollbackStatement.class, "block_rollback", "Prevents rollback past point.",
                "block_rollback");
        reg(m, VJavaAst.InputStatement.class, "input <var> \"<prompt>\"", "Prompts player text input.",
                "input player_name \"Enter name:\"");
        reg(m, VJavaAst.MenuStatement.class, "menu:", "Presents interactive player choices.",
                "menu:\n    \"Continue\" -> jump next");
        reg(m, VJavaAst.IfStatement.class, "if <cond>: ... else:", "Conditional branch control flow.",
                "if score > 5:\n    \"High score\"");
        reg(m, VJavaAst.SetVarStatement.class, "$var = <expr>", "Assigns a runtime state variable.",
                "$score = 10");
        reg(m, VJavaAst.PauseStatement.class, "pause [seconds]", "Pauses execution temporarily.",
                "pause 0.5");
        reg(m, VJavaAst.WithStatement.class, "with <transition>", "Triggers a stage transition.",
                "with vpunch");
        reg(m, VJavaAst.WindowStatement.class, "window show|hide|auto", "Controls dialogue UI visibility.",
                "window hide");
        reg(m, VJavaAst.MoveStatement.class, "move <tag> [to|rel] <x> <y>", "Moves a sprite.",
                "move player to 400 500 duration 0.5 ease spring");
        reg(m, VJavaAst.MovePathStatement.class, "move_path <tag> x1 y1 x2 y2 x3 y3",
                "Moves a sprite along a Bezier path.",
                "move_path star 100 100 300 50 500 200 duration 1.0");
        reg(m, VJavaAst.RotateStatement.class, "rotate <tag> to <deg>", "Animates shortest-arc rotation.",
                "rotate star to 90 duration 0.5");
        reg(m, VJavaAst.ScaleStatement.class, "scale <tag> to <zx> <zy>", "Animates non-uniform scale.",
                "scale star to 1.5 1.5 duration 0.4");
        reg(m, VJavaAst.CollisionMaskStatement.class, "collision_mask <tag> <layer> collides_with ...",
                "Filters selective collision pairs.",
                "collision_mask player hero collides_with pickup");
        reg(m, VJavaAst.HitboxStatement.class, "hitbox <tag> circle <r> | rect <w> <h>",
                "Sets a custom collision hitbox shape.",
                "hitbox coin circle 24");
        reg(m, VJavaAst.OnOverlapStatement.class, "on_overlap <a > <b> <enter|stay|exit> <label>",
                "Registers an overlap lifecycle subroutine trigger.",
                "on_overlap player zone enter on_zone_enter");
        reg(m, VJavaAst.SolidPlatformStatement.class, "solid_platform <tag> [one_way]",
                "Marks a sprite as a walkable platform.",
                "solid_platform ledge one_way");
        reg(m, VJavaAst.ParallelStatement.class, "parallel:", "Runs child statements concurrently.",
                "parallel:\n    move a to 100 200 duration 0.5\n    scale a to 1.2 duration 0.5");
        reg(m, VJavaAst.WaitMoveStatement.class, "wait_move <tag>", "Waits until active tween ends.",
                "wait_move lena");
        reg(m, VJavaAst.CameraFollowStatement.class, "camera follow <tag> [smooth <f>]",
                "Tracks a target sprite with the camera.",
                "camera follow player smooth 5.0");
        reg(m, VJavaAst.TriggerZoneStatement.class, "trigger_zone <id> rect x y w h call|jump <lbl>",
                "Defines an invisible trigger rectangle.",
                "trigger_zone door rect 100 200 80 120 call open_door");
        reg(m, VJavaAst.WasdInitStatement.class, "wasd_init <tag> [speed <s>] [auto_flip <bool>]",
                "Binds keyboard/analog movement to a sprite.",
                "wasd_init player speed 280 auto_flip true");
        reg(m, VJavaAst.WasdStopStatement.class, "wasd_stop [tag]", "Disables WASD movement.",
                "wasd_stop player");
        reg(m, VJavaAst.PhysicsInitStatement.class, "physics_init <tag> gravity <g> jump_force <f> ground_y <y>",
                "Enables 2D gravity and jumping.",
                "physics_init player gravity 980 jump_force 450 ground_y 800");
        reg(m, VJavaAst.PhysicsStopStatement.class, "physics_stop [tag]", "Disables 2D physics.",
                "physics_stop player");
        reg(m, VJavaAst.OnCollideStatement.class, "on_collide <tagA> <tagB> jump <label>",
                "Jumps when two hitboxes overlap.",
                "on_collide player goal jump victory");
        reg(m, VJavaAst.MatchStatement.class, "match <expr>: case ... default:",
                "Pattern-matches a value across cases.",
                "match rank:\n    case 1:\n        \"Gold\"\n    default:\n        \"Silver\"");
        reg(m, VJavaAst.PatrolStatement.class, "patrol <tag> between x1 y1 x2 y2 [speed <s>]",
                "Moves a sprite continuously between waypoints.",
                "patrol guard between 100 500 500 500 speed 120");
        reg(m, VJavaAst.FollowStatement.class, "follow <tag> target <target> [speed <s>]",
                "Pursues a target sprite with hysteresis.",
                "follow pet target player speed 160 stop_radius 50");
        reg(m, VJavaAst.AfterTimerStatement.class, "after <sec> jump|call <label>",
                "Fires a delayed jump or subroutine call.",
                "after 2.0 jump time_up");
        reg(m, VJavaAst.CameraClampStatement.class, "camera clamp x1 y1 x2 y2",
                "Restricts camera viewport bounds.",
                "camera clamp 0 0 1280 720");
        reg(m, VJavaAst.OnInteractStatement.class, "on_interact <tag> <dist> jump|call <label>",
                "Triggers interaction when E/Enter pressed in range.",
                "on_interact chest 90 call open_chest");
        reg(m, VJavaAst.RepeatStatement.class, "repeat <count>:", "Repeats a block a fixed number of times.",
                "repeat 3:\n    $count += 1");
        reg(m, VJavaAst.WhileStatement.class, "while <cond>:", "Repeats while condition holds (guarded).",
                "while $hp > 0:\n    $hp -= 10");
        reg(m, VJavaAst.AnimStateStatement.class, "anim_state <tag> idle <a> walk <b> jump <c>",
                "Maps velocity/grounded state to sprite attributes.",
                "anim_state player idle stand walk run jump air");
        reg(m, VJavaAst.ColliderWallStatement.class, "collider wall <id> x y w h",
                "Adds solid blocking collider rectangle(s).",
                "collider wall brick 300 200 64 200");
        reg(m, VJavaAst.ShakeLayerStatement.class, "shake <layer> amp <px> dur <s>",
                "Shakes a scene layer without shifting hitboxes.",
                "shake master amp 18 dur 0.3");
        reg(m, VJavaAst.KnockbackStatement.class, "knockback <tag> vx <x> vy <y> [invuln <s>]",
                "Applies decaying knockback and invulnerability.",
                "knockback player vx -220 vy -120 invuln 0.6");
        reg(m, VJavaAst.ClimbZoneStatement.class, "climb_zone <id> rect x y w h",
                "Defines a gravity-free ladder/climb zone.",
                "climb_zone ladder rect 400 200 60 300");
        reg(m, VJavaAst.MovingPlatformStatement.class, "moving_platform <tag> between x1 y1 x2 y2",
                "Creates a moving platform carrying riders.",
                "moving_platform lift between 200 600 600 600 speed 100");
        reg(m, VJavaAst.AttractStatement.class, "attract <tag> target <player> radius <r>",
                "Pulls pickups magnetically inside radius.",
                "attract coin target player radius 140 speed 260");
        reg(m, VJavaAst.SpawnStatement.class, "spawn <tag> <asset> [at <x> <y>]",
                "Spawns a dynamic stage sprite.",
                "spawn spark \"assets/images/spark.png\" at 500 500");
        reg(m, VJavaAst.DespawnStatement.class, "despawn <tag>", "Despawns a sprite cleanly.",
                "despawn spark");
        reg(m, VJavaAst.OnTweenEndStatement.class, "on_tween_end <tag> jump|call <label>",
                "Triggers when a sprite motion tween completes.",
                "on_tween_end actor jump after_walk");
        reg(m, VJavaAst.OnEventStatement.class, "on_event \"<name>\" call|jump <label>",
                "Listens for an EngineEventBus event.",
                "on_event \"door_unlocked\" call handle_unlock");
        reg(m, VJavaAst.SpawnCutsceneStatement.class, "spawn_cutscene <label>",
                "Runs a background cutscene coroutine.",
                "spawn_cutscene bg_clouds");
        reg(m, VJavaAst.RandomStatement.class, "random: weight <w>:",
                "Chooses a weighted random branch.",
                "random:\n    weight 70:\n        $drop = \"common\"\n    weight 30:\n        $drop = \"rare\"");
        reg(m, VJavaAst.SetBlockStatement.class, "set:", "Assigns multiple variables atomically.",
                "set:\n    gold = 100\n    rank = \"A\"");
        reg(m, VJavaAst.LocalVarStatement.class, "local $tmp = <expr>",
                "Declares a call-frame-scoped local variable.",
                "local $tmp = 42");
        reg(m, VJavaAst.PreloadStatement.class, "preload chapter \"<label>\" | preload asset \"<path>\"",
                "Loads a chapter's assets or a single asset into the cache in the background.",
                "preload chapter \"ch02\"\npreload asset \"bg/park\"");
        reg(m, VJavaAst.TimeScaleStatement.class, "time_scale <factor>", "Scales motion/physics time.",
                "time_scale 0.5");
        reg(m, VJavaAst.AttachStatement.class, "attach <child> to <parent> [offset <x> <y>]",
                "Parents a child sprite onto another sprite.",
                "attach hat to player offset 0 -48");
        reg(m, VJavaAst.YSortStatement.class, "ysort <true|false>",
                "Sorts master sprites dynamically by Y coordinate.",
                "ysort true");
        reg(m, VJavaAst.PointClickInitStatement.class, "point_click_init <tag> [speed <s>]",
                "Enables click-to-walk stage navigation.",
                "point_click_init player speed 240");
        reg(m, VJavaAst.SurfaceFrictionStatement.class, "surface_friction <id> rect x y w h factor <f>",
                "Multiplies acceleration/friction inside a floor zone.",
                "surface_friction ice rect 100 600 400 80 factor 0.4");
        reg(m, VJavaAst.ImpulseStatement.class, "impulse <tag> vx <x> vy <y>",
                "Applies an instantaneous launch velocity impulse.",
                "impulse player vx 0 vy -820");
        reg(m, VJavaAst.HostCommandStatement.class, "vfx.<command>(<args>)",
                "Calls a host-registered command, e.g. particle effects.",
                "vfx.play(\"spark\", at = hero.hand_r)");
        reg(m, VJavaAst.Scene3DStatement.class, "scene3d <prefab>",
                "Loads or activates a 3D stage scene prefab.",
                "scene3d throne_room");
        reg(m, VJavaAst.Spawn3DStatement.class, "spawn3d [<id>] <mesh> at <x> <y> <z>",
                "Places a .glb or .obj 3D mesh prop in the scene.",
                "spawn3d desk \"assets/models/desk.obj\" at 0 0 -4");
        reg(m, VJavaAst.Camera3DStatement.class, "camera3d move|look_at <x> <y> <z> [duration <s>]",
                "Interpolates 3D camera position or look-at target.",
                "camera3d move 0 2 6 duration 1.0");
        reg(m, VJavaAst.Wasd3DInitStatement.class, "wasd3d_init [speed <s>] [fov <deg>]",
                "Activates 3D free-exploration WASD and mouse look controls.",
                "wasd3d_init speed 5.0 fov 75");
        reg(m, VJavaAst.Fog3DStatement.class, "fog3d <hex> [density <d>] [falloff <f>]",
                "Configures exponential distance and height fog.",
                "fog3d \"#1a2438\" density 0.04");
        reg(m, VJavaAst.Material3DStatement.class, "material3d <id> tint <hex> [roughness <r>] [metallic <m>]",
                "Overrides material properties on a spawned 3D node.",
                "material3d statue tint \"#ffd700\" roughness 0.25 metallic 0.9");
        reg(m, VJavaAst.Despawn3DStatement.class, "despawn3d <id>",
                "Removes an object from the 3D stage.",
                "despawn3d statue");
        reg(m, VJavaAst.Set3DStatement.class, "set3d <id> <property> <values> [duration <s>]",
                "Changes a placed 3D object, optionally as a transition.",
                "set3d s1 position 0 1 -2 duration 0.5");
        reg(m, VJavaAst.Light3DStatement.class, "light3d <id> at <x> <y> <z> [color <c>] [strength <s>] [range <r>]",
                "Places or removes (off) a point light.",
                "light3d lampe at 0 2.5 0 color \"#ffcc88\" range 6");
        reg(m, VJavaAst.Sun3DStatement.class,
                "sun3d [direction <x> <y> <z>] [color <c>] [strength <s>] [shadows on|off] [ambient <c>]",
                "Changes sun and ambient light.",
                "sun3d direction -0.4 -1 -0.3 strength 0.8");
        reg(m, VJavaAst.Sky3DStatement.class, "sky3d [<color>] [texture \"<image>\"]",
                "Sets the 3D sky.",
                "sky3d \"#223355\"");
        reg(m, VJavaAst.Bloom3DStatement.class, "bloom3d on|off",
                "Switches bloom.",
                "bloom3d on");
        reg(m, VJavaAst.Hide3DStatement.class, "hide3d",
                "Hides the 3D stage.",
                "hide3d");
        reg(m, VJavaAst.Explore3DStatement.class, "explore3d [first|third|off]",
                "Lets the player walk the 3D stage.",
                "explore3d third");
        reg(m, VJavaAst.Zone3DStatement.class, "zone3d <id> at <x> <y> <z> size <w> <h> <d> jump <label>",
                "Jumps when the player walks into the box; 'zone3d <id> off' removes it.",
                "zone3d tor at 0 0 -5 size 2 2 1 jump draussen");
        return java.util.Collections.unmodifiableMap(m);
    }
}
