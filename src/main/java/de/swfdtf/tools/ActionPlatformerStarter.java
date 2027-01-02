package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.gameplay.CombatJuiceController;
import de.swfdtf.gameplay.OneWayTileCollider;
import de.swfdtf.gameplay.PlatformerAbilities;
import de.swfdtf.gameplay.PlatformerBody2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.StateStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Level-Kern und Vorlagen-Generator für das Starter-Template {@code ACTION_PLATFORMER_2D} ({@code #3034},
 * {@code #3061}, {@code #3062}, {@code #3063}): ein Side-Scrolling-Level mit drei Gegnertypen, Checkpoints,
 * Sammelobjekten, beweglichen Plattformen, einem Endgegner-Raum, erweiterten Bewegungsfähigkeiten
 * ({@link PlatformerAbilities}), Einweg-Plattformen und zerbrechlichen Blöcken ({@link OneWayTileCollider}),
 * Treffer-Feedback ({@link CombatJuiceController}) sowie deterministischem Headless-Physik-Replay über
 * {@link PlatformerBody2D}.
 *
 * <p>Der Lauf ist vollständig deterministisch. {@link #recordBotRun()} erzeugt einen Bot-Lauf und liefert seine
 * Sprungeingaben; {@link #replay(List)} spielt genau diese Eingaben erneut ab. Damit lässt sich jede Passage
 * reproduzierbar prüfen.</p>
 */
public final class ActionPlatformerStarter {

    /** Körperbreite in Pixeln. */
    public static final double BODY_WIDTH = 24;
    /** Körperhöhe in Pixeln. */
    public static final double BODY_HEIGHT = 32;
    /** Oberkante des Bodens. */
    public static final double GROUND_Y = 400;
    /** Höhe, unterhalb derer der Körper als gestürzt gilt. */
    public static final double DEATH_Y = 1000;
    /** Obergrenze der Frames je Lauf (60 Hz, 60 s). */
    public static final int MAX_FRAMES = 60 * 60;
    /** Frames, die die Sprungtaste nach einem Absprung gehalten wird (rund 1/3 s, bis zum Scheitelpunkt). */
    private static final int HOLD_FRAMES = 20;
    /** Rechte Kante des letzten Bodensegments. */
    public static final double LEVEL_END = 1400;

    private static final int BG_WIDTH = 640;
    private static final int BG_HEIGHT = 360;
    private static final int SPRITE_SIZE = 64;
    private static final int AUDIO_RATE = 22_050;

    /** Lücken zwischen den Bodensegmenten als Paare aus linker und rechter Kante. */
    private static final double[][] GAPS = {{300, 360}, {600, 670}, {1000, 1060}};

    /** Die drei Gegnertypen des Side-Scrolling-Levels. */
    public enum EnemyType {
        /** Bodenpatrouille. */
        PATROL_SLIME,
        /** Fliegender Luftgegner. */
        FLYING_BAT,
        /** Gepanzerter Wächter vor dem Endgegner-Tor. */
        GUARD_KNIGHT
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param x               Endposition, linke Kante
     * @param y               Endposition, obere Kante
     * @param frames          simulierte Frames
     * @param fell            {@code true}, wenn unter {@link #DEATH_Y} gestürzt
     * @param passagesCleared vollständig überquerte Lücken
     * @param jumps           Sprunghaltung je Frame (zum Replay)
     */
    public record Run(double x, double y, int frames, boolean fell, int passagesCleared, List<Boolean> jumps) {

        /** Kopiert die Sprungliste unveränderlich. */
        public Run {
            jumps = List.copyOf(jumps);
        }
    }

    /**
     * Verknüpfte Level-Simulation der {@code ACTION_PLATFORMER_2D}-Vorlage mit {@link PlatformerAbilities}
     * ({@code #3061}), {@link OneWayTileCollider} ({@code #3062}) und {@link CombatJuiceController} ({@code #3063}).
     */
    public static final class LevelSimulation {

        private final OneWayTileCollider oneWayCollider;
        private final CombatJuiceController combatJuice;
        private final PlatformerAbilities abilities;

        private LevelSimulation(List<Rect2f> solids) {
            this.oneWayCollider = new OneWayTileCollider();
            this.oneWayCollider.addOneWayPlatform("plat_1", new Rect2f(260, 320, 140, 16));
            this.oneWayCollider.addOneWayPlatform("plat_2", new Rect2f(560, 300, 150, 16));
            this.oneWayCollider.addBreakableBlock("brick_1", new Rect2f(450, 320, 40, 32), 1);
            this.combatJuice = new CombatJuiceController();
            this.abilities = new PlatformerAbilities(
                    solids, oneWayCollider, combatJuice, 20, GROUND_Y - BODY_HEIGHT, BODY_WIDTH, BODY_HEIGHT);
        }

        /**
         * Simuliert einen 60-Hz-Frame.
         *
         * @param input Frame-Eingabe
         * @return Ereignisse des Frames
         */
        public PlatformerAbilities.StepEvent step(PlatformerAbilities.Input input) {
            return abilities.step(input);
        }

        /**
         * Meldet einen Gegnerkontakt an den {@link CombatJuiceController} (50 ms Hitstop, Rückstoß, 1,0 s I-Frames).
         *
         * @param damage  Schadenspunkte
         * @param hazardX X-Position der Gefahrenquelle
         * @return Trefferergebnis
         */
        public CombatJuiceController.HitResult onHazardContact(int damage, double hazardX) {
            return combatJuice.onContactDamage(damage, hazardX, abilities.x());
        }

        /**
         * Liefert den erweiterten Bewegungskörper.
         *
         * @return Fähigkeiten-Körper
         */
        public PlatformerAbilities abilities() {
            return abilities;
        }

        /**
         * Liefert den Collider für Einweg-Plattformen und zerbrechliche Blöcke.
         *
         * @return Einweg-/Block-Collider
         */
        public OneWayTileCollider oneWayCollider() {
            return oneWayCollider;
        }

        /**
         * Liefert den Hitstop-/Knockback-/I-Frame-Controller.
         *
         * @return Combat-Juice-Controller
         */
        public CombatJuiceController combatJuice() {
            return combatJuice;
        }
    }

    /** Erzeugt den Level-Kern. */
    public ActionPlatformerStarter() {
    }

    /**
     * Erzeugt eine vollständige {@link LevelSimulation} für das {@code ACTION_PLATFORMER_2D}-Level mit
     * Wall-Slide/Wall-Jump/Air-Dash, Einweg-Plattformen, zerbrechlichem Block und Combat-Juice.
     *
     * @return neue Level-Simulation
     */
    public LevelSimulation createLevelSimulation() {
        List<Rect2f> levelSolids = new ArrayList<>(solids());
        levelSolids.add(new Rect2f(820, 220, 24, 180));
        return new LevelSimulation(levelSolids);
    }

    /**
     * Wendet einen Gefahrenkontakt im {@code .vjava}-Skript über {@link CombatJuiceController} auf den
     * {@link StateStore} an. Aktive I-Frames ignorieren weitere Kontaktschäden zuverlässig.
     *
     * @param state   Spielzustand
     * @param hazardX X-Koordinate der Gefahr
     * @param playerX X-Koordinate der Spielfigur
     * @return {@code true}, wenn Schaden wirksam wurde und ein Leben abgezogen wurde
     */
    public static boolean applyHazardContact(StateStore state, double hazardX, double playerX) {
        CombatJuiceController juice = CombatJuiceController.fromState(state, "juice_");
        CombatJuiceController.HitResult hit = juice.onContactDamage(1, hazardX, playerX);
        juice.syncToState(state, "juice_");
        if (hit.accepted()) {
            int lives = Math.max(0, state.getInt("lives", 3) - hit.damageApplied());
            state.set("lives", lives);
            return true;
        }
        return false;
    }

    /**
     * Liefert die festen Rechtecke des Levels (Bodensegmente).
     *
     * @return Bodensegmente
     */
    public List<Rect2f> solids() {
        List<Rect2f> out = new ArrayList<>();
        double left = 0;
        for (double[] gap : GAPS) {
            out.add(segment(left, gap[0]));
            left = gap[1];
        }
        out.add(segment(left, LEVEL_END));
        return out;
    }

    /**
     * Liefert die Anzahl der Lücken, die vollständig überquert werden müssen.
     *
     * @return Lückenzahl
     */
    public int passageCount() {
        return GAPS.length;
    }

    /**
     * Spielt einen Bot-Lauf, der vor jeder Lücke springt, und liefert seine Eingaben.
     *
     * @return Ergebnis mit aufgezeichneten Sprungeingaben
     */
    public Run recordBotRun() {
        PlatformerBody2D body = newBody();
        List<Boolean> held = new ArrayList<>();
        int holdFrames = 0;
        int cleared = 0;
        int frame = 0;
        boolean fell = false;
        boolean previous = false;
        while (frame < MAX_FRAMES && body.x() < LEVEL_END - BODY_WIDTH) {
            if (body.isGrounded() && nearGap(body.x())) {
                holdFrames = HOLD_FRAMES;
            }
            boolean now = holdFrames > 0;
            if (holdFrames > 0) {
                holdFrames--;
            }
            body.step(1, now && !previous, now);
            held.add(now);
            previous = now;
            cleared = passagesCleared(body.x());
            frame++;
            if (body.y() > DEATH_Y) {
                fell = true;
                break;
            }
        }
        return new Run(body.x(), body.y(), frame, fell, cleared, held);
    }

    /**
     * Spielt eine aufgezeichnete Sprunghalte-Folge erneut ab, ohne weitere Entscheidungen. Der Tastendruck ergibt
     * sich aus dem Wechsel von nicht gehalten zu gehalten.
     *
     * @param jumps Sprunghaltung je Frame
     * @return Ergebnis des Replays
     */
    public Run replay(List<Boolean> jumps) {
        PlatformerBody2D body = newBody();
        int cleared = 0;
        int frame = 0;
        boolean fell = false;
        boolean previous = false;
        for (boolean now : jumps) {
            body.step(1, now && !previous, now);
            previous = now;
            cleared = passagesCleared(body.x());
            frame++;
            if (body.y() > DEATH_Y) {
                fell = true;
                break;
            }
        }
        return new Run(body.x(), body.y(), frame, fell, cleared, jumps);
    }

    /**
     * Schreibt Skripte, HUD, englische Übersetzung und prozedurale Assets für {@code ACTION_PLATFORMER_2D}.
     *
     * @param root  Projektwurzel
     * @param title Projekttitel
     * @throws IOException bei Schreibfehlern
     */
    static void write(Path root, String title) throws IOException {
        writeUtf8(root.resolve("main.vjava"), mainScript());
        writeUtf8(root.resolve("ui/screens.vjava"), screensScript(title.replace("\"", "'")));
        writeUtf8(root.resolve("tl/english/translations.vjava"), englishScript());
        TextureManager.writePng(root.resolve("assets/images/bg/bg_platformer.png"),
                BG_WIDTH, BG_HEIGHT, renderStageBg());
        TextureManager.writePng(root.resolve("assets/images/bg/bg_boss_room.png"),
                BG_WIDTH, BG_HEIGHT, renderBossRoomBg());
        TextureManager.writePng(root.resolve("assets/images/ui/dialog_frame.png"),
                256, 96, renderDialogFrame(256, 96));
        writeCircleSprite(root.resolve("assets/images/sprites/player.png"), 0x58a6ff);
        writeCircleSprite(root.resolve("assets/images/sprites/enemy_slime.png"), 0x3fb950);
        writeCircleSprite(root.resolve("assets/images/sprites/enemy_bat.png"), 0xa371f7);
        writeCircleSprite(root.resolve("assets/images/sprites/enemy_knight.png"), 0xf85149);
        writeCircleSprite(root.resolve("assets/images/sprites/boss_guardian.png"), 0xd93838);
        writeCircleSprite(root.resolve("assets/images/sprites/coin.png"), 0xffd648);
        writeCircleSprite(root.resolve("assets/images/sprites/checkpoint_flag.png"), 0x79c0ff);
        writeCircleSprite(root.resolve("assets/images/sprites/boss_portal.png"), 0xbc8cff);
        writeCircleSprite(root.resolve("assets/images/sprites/boss_crystal.png"), 0xf2cc60);
        writePlatformSprite(root.resolve("assets/images/sprites/platform_static.png"), 0x6e7681, 0xb1bac4);
        writePlatformSprite(root.resolve("assets/images/sprites/platform_moving.png"), 0x388bfd, 0xa5d6ff);
        writeTone(root.resolve("assets/audio/platformer_theme.wav"), new double[] {261.63, 329.63, 392.0}, 1.2);
        writeTone(root.resolve("assets/audio/boss_theme.wav"), new double[] {146.83, 174.61, 220.0}, 1.2);
        writeTone(root.resolve("assets/audio/chime.wav"), new double[] {880.0}, 0.20);
        writeTone(root.resolve("assets/audio/victory.wav"), new double[] {523.25, 659.25, 783.99}, 0.45);
    }

    private static String mainScript() {
        return """
                // Datei: main.vjava (ACTION_PLATFORMER_2D Starter-Template)
                :: Platformer-Imports @->{
                    import de.swfdtf.tools.ActionPlatformerStarter;
                }<<

                define hero = Character("Kira", color="#58a6ff")
                define boss = Character("Eisenwächter", color="#f85149")

                default stage_name = "Kliff-Pfad"
                default coins_collected = 0
                default checkpoint_id = 0
                default checkpoint_x = 120
                default checkpoint_y = 840
                default lives = 3
                default boss_defeated = false
                default juice_hitstop_ms = 0
                default juice_iframe_ms = 0
                default juice_invincible = false
                default juice_kb_vx = 0.0
                default juice_kb_vy = 0.0
                default juice_hits = 0

                image bg_platformer = "assets/images/bg/bg_platformer.png"
                image bg_boss_room = "assets/images/bg/bg_boss_room.png"
                image player = "assets/images/sprites/player.png"
                image enemy_slime = "assets/images/sprites/enemy_slime.png"
                image enemy_bat = "assets/images/sprites/enemy_bat.png"
                image enemy_knight = "assets/images/sprites/enemy_knight.png"
                image boss_guardian = "assets/images/sprites/boss_guardian.png"
                image platform_1 = "assets/images/sprites/platform_static.png"
                image platform_2 = "assets/images/sprites/platform_static.png"
                image moving_plat_1 = "assets/images/sprites/platform_moving.png"
                image moving_plat_2 = "assets/images/sprites/platform_moving.png"
                image moving_plat_boss = "assets/images/sprites/platform_moving.png"
                image checkpoint_1 = "assets/images/sprites/checkpoint_flag.png"
                image checkpoint_2 = "assets/images/sprites/checkpoint_flag.png"
                image coin_1 = "assets/images/sprites/coin.png"
                image coin_2 = "assets/images/sprites/coin.png"
                image coin_3 = "assets/images/sprites/coin.png"
                image boss_portal = "assets/images/sprites/boss_portal.png"
                image boss_crystal = "assets/images/sprites/boss_crystal.png"

                label start:
                    jump stage_run

                label stage_run:
                    $ stage_name = "Kliff-Pfad"
                    scene bg_platformer with dissolve(0.3)
                    play music "assets/audio/platformer_theme.wav" loop
                    show player
                    scale player 0.1
                    hitbox player rect 48 64
                    show platform_1
                    scale platform_1 0.25 0.05
                    show platform_2
                    scale platform_2 0.25 0.05
                    show moving_plat_1
                    scale moving_plat_1 0.25 0.05
                    show moving_plat_2
                    scale moving_plat_2 0.25 0.05
                    show enemy_slime
                    scale enemy_slime 0.09
                    hitbox enemy_slime rect 48 48
                    show enemy_bat
                    scale enemy_bat 0.09
                    hitbox enemy_bat rect 48 48
                    show enemy_knight
                    scale enemy_knight 0.1
                    hitbox enemy_knight rect 52 64
                    show checkpoint_1
                    scale checkpoint_1 0.09
                    hitbox checkpoint_1 rect 48 64
                    show checkpoint_2
                    scale checkpoint_2 0.09
                    hitbox checkpoint_2 rect 48 64
                    show coin_1
                    scale coin_1 0.08
                    hitbox coin_1 rect 40 40
                    show coin_2
                    scale coin_2 0.08
                    hitbox coin_2 rect 40 40
                    show coin_3
                    scale coin_3 0.08
                    hitbox coin_3 rect 40 40
                    show boss_portal
                    scale boss_portal 0.12
                    hitbox boss_portal rect 64 80
                    move player to 120 840
                    move platform_1 to 420 740
                    move platform_2 to 1180 720
                    move checkpoint_1 to 640 840
                    move checkpoint_2 to 1600 840
                    move coin_1 to 420 680
                    move coin_2 to 920 640
                    move coin_3 to 1440 620
                    move boss_portal to 1780 840
                    solid_platform platform_1 one_way
                    solid_platform platform_2 one_way
                    moving_platform moving_plat_1 between 640 720 840 720 speed 110 one_way
                    moving_platform moving_plat_2 between 1320 700 1480 700 speed 100 one_way
                    patrol enemy_slime between 260 840 400 840 speed 80
                    patrol enemy_bat between 760 540 980 540 speed 120
                    patrol enemy_knight between 1160 840 1300 840 speed 95
                    wasd_init player speed 300 bounds 40 80 1880 920 friction 10.0 accel 18.0 auto_flip true
                    physics_init player gravity 1200 jump_force 620 ground_y 840
                    camera follow player smooth 6.0
                    camera clamp 0 0 1920 1080
                    on_collide player coin_1 jump collect_coin_1
                    on_collide player coin_2 jump collect_coin_2
                    on_collide player coin_3 jump collect_coin_3
                    on_collide player checkpoint_1 jump reach_checkpoint_1
                    on_collide player checkpoint_2 jump reach_checkpoint_2
                    on_collide player enemy_slime jump hit_hazard
                    on_collide player enemy_bat jump hit_hazard
                    on_collide player enemy_knight jump hit_hazard
                    on_collide player boss_portal jump boss_room
                    hero "Side-Scrolling bereit! Nutze Plattformen, sammle Münzen und erreiche den Endgegner-Raum."
                    jump stage_idle

                label stage_idle:
                    pause
                    jump stage_idle

                label collect_coin_1:
                    hide coin_1 with dissolve(0.15)
                    $ coins_collected = coins_collected + 1
                    play sound "assets/audio/chime.wav"
                    jump stage_idle

                label collect_coin_2:
                    hide coin_2 with dissolve(0.15)
                    $ coins_collected = coins_collected + 1
                    play sound "assets/audio/chime.wav"
                    jump stage_idle

                label collect_coin_3:
                    hide coin_3 with dissolve(0.15)
                    $ coins_collected = coins_collected + 1
                    play sound "assets/audio/chime.wav"
                    jump stage_idle

                label reach_checkpoint_1:
                    hide checkpoint_1 with dissolve(0.15)
                    $ checkpoint_id = 1
                    $ checkpoint_x = 640
                    $ checkpoint_y = 840
                    play sound "assets/audio/chime.wav"
                    jump stage_idle

                label reach_checkpoint_2:
                    hide checkpoint_2 with dissolve(0.15)
                    $ checkpoint_id = 2
                    $ checkpoint_x = 1600
                    $ checkpoint_y = 840
                    play sound "assets/audio/chime.wav"
                    jump stage_idle

                label hit_hazard:
                    :: Hitstop, Knockback und I-Frames bei Gefahrenkontakt anwenden @->{
                        ActionPlatformerStarter.applyHazardContact(state, 400.0, 260.0);
                    }<<
                    if checkpoint_id == 2:
                        move player to 1600 840
                    elif checkpoint_id == 1:
                        move player to 640 840
                    else:
                        move player to 120 840
                    jump stage_idle

                label boss_room:
                    $ stage_name = "Endgegner-Raum"
                    wasd_stop player
                    physics_stop player
                    scene bg_boss_room with fade(0.4)
                    play music "assets/audio/boss_theme.wav" loop
                    show player
                    scale player 0.1
                    hitbox player rect 48 64
                    show moving_plat_boss
                    scale moving_plat_boss 0.25 0.05
                    show boss_guardian
                    scale boss_guardian 0.14
                    hitbox boss_guardian rect 72 84
                    show boss_crystal
                    scale boss_crystal 0.1
                    hitbox boss_crystal rect 56 56
                    move player to 160 840
                    move boss_crystal to 1620 710
                    moving_platform moving_plat_boss between 1060 720 1340 720 speed 110 one_way
                    patrol boss_guardian between 780 840 1120 840 speed 130
                    wasd_init player speed 300 bounds 40 80 1880 920 friction 10.0 accel 18.0 auto_flip true
                    physics_init player gravity 1200 jump_force 620 ground_y 840
                    on_collide player boss_crystal jump boss_victory
                    on_collide player boss_guardian jump boss_hit
                    boss "Der Endgegner-Raum! Überwinde den Eisenwächter und berühre den Kristall."
                    jump boss_idle

                label boss_idle:
                    pause
                    jump boss_idle

                label boss_hit:
                    :: Hitstop, Knockback und I-Frames im Bosskampf anwenden @->{
                        ActionPlatformerStarter.applyHazardContact(state, 900.0, 760.0);
                    }<<
                    move player to 160 840
                    jump boss_idle

                label boss_victory:
                    $ boss_defeated = true
                    wasd_stop player
                    physics_stop player
                    play sound "assets/audio/victory.wav"
                    hero "Endgegner besiegt! Alle Plattform-Passagen gemeistert (Münzen: [coins_collected])."
                    stop music fadeout 0.8
                    return
                """;
    }

    private static String screensScript(String title) {
        return """
                // Datei: ui/screens.vjava (ACTION_PLATFORMER_2D)
                screen platformer_hud():
                    zorder 50
                    frame:
                        xalign 0.02
                        yalign 0.02
                        background "assets/images/ui/dialog_frame.png"
                        vbox:
                            spacing 6
                            text "%s - [stage_name]" size 20
                            text "Münzen: [coins_collected] | Checkpoint: [checkpoint_id] | Leben: [lives]" size 16
                """.formatted(title);
    }

    private static String englishScript() {
        return """
                // Datei: tl/english/translations.vjava (ACTION_PLATFORMER_2D)
                translate english strings:
                    old "Side-Scrolling bereit! Nutze Plattformen, sammle Münzen und erreiche den Endgegner-Raum."
                    new "Side-scrolling ready! Cross platforms, collect coins, and reach the boss room."
                    old "Der Endgegner-Raum! Überwinde den Eisenwächter und berühre den Kristall."
                    new "The boss room! Evade the Iron Guardian and touch the crystal."
                    old "Endgegner besiegt! Alle Plattform-Passagen gemeistert (Münzen: [coins_collected])."
                    new "Boss defeated! All platform passages cleared (coins: [coins_collected])."
                """;
    }

    private static byte[] renderStageBg() {
        byte[] rgba = new byte[BG_WIDTH * BG_HEIGHT * 4];
        for (int y = 0; y < BG_HEIGHT; y++) {
            float t = y / (float) BG_HEIGHT;
            int skyR = Math.clamp(Math.round(18 + 30 * t), 0, 255);
            int skyG = Math.clamp(Math.round(32 + 54 * t), 0, 255);
            int skyB = Math.clamp(Math.round(68 + 72 * t), 0, 255);
            int sky = (skyR << 16) | (skyG << 8) | skyB;
            for (int x = 0; x < BG_WIDTH; x++) {
                boolean gap = (x >= 135 && x <= 165) || (x >= 275 && x <= 305) || (x >= 455 && x <= 485);
                int ridge = 215 - (int) (35 * Math.sin(x * 0.025) + 18 * Math.cos(x * 0.07));
                int rgb;
                if (y >= 290 && !gap) {
                    rgb = y < 298 ? 0x3fb950 : 0x5c4330;
                } else if (y >= 290) {
                    rgb = 0x101420;
                } else if (y >= ridge) {
                    rgb = 0x263552;
                } else {
                    rgb = sky;
                }
                putPixel(rgba, BG_WIDTH, x, y, rgb, 255);
            }
        }
        return rgba;
    }

    private static byte[] renderBossRoomBg() {
        byte[] rgba = new byte[BG_WIDTH * BG_HEIGHT * 4];
        for (int y = 0; y < BG_HEIGHT; y++) {
            float t = y / (float) BG_HEIGHT;
            int base = ((int) (36 + 24 * t) << 16) | ((int) (14 + 10 * t) << 8) | (int) (22 + 16 * t);
            for (int x = 0; x < BG_WIDTH; x++) {
                boolean pillar = (x % 160) >= 24 && (x % 160) <= 52 && y < 295;
                int rgb = y >= 295 ? 0x3a2c38 : pillar ? 0x4c3a4c : base;
                putPixel(rgba, BG_WIDTH, x, y, rgb, 255);
            }
        }
        return rgba;
    }

    private static void writeCircleSprite(Path file, int rgb) {
        byte[] rgba = new byte[SPRITE_SIZE * SPRITE_SIZE * 4];
        int cx = SPRITE_SIZE / 2;
        int cy = SPRITE_SIZE / 2;
        int r = SPRITE_SIZE / 2 - 4;
        for (int y = 0; y < SPRITE_SIZE; y++) {
            for (int x = 0; x < SPRITE_SIZE; x++) {
                int dx = x - cx;
                int dy = y - cy;
                if (dx * dx + dy * dy <= r * r) {
                    putPixel(rgba, SPRITE_SIZE, x, y, rgb, 255);
                }
            }
        }
        TextureManager.writePng(file, SPRITE_SIZE, SPRITE_SIZE, rgba);
    }

    private static void writePlatformSprite(Path file, int bodyRgb, int topRgb) {
        byte[] rgba = new byte[SPRITE_SIZE * SPRITE_SIZE * 4];
        for (int y = 0; y < SPRITE_SIZE; y++) {
            for (int x = 0; x < SPRITE_SIZE; x++) {
                putPixel(rgba, SPRITE_SIZE, x, y, y < 12 ? topRgb : bodyRgb, 255);
            }
        }
        TextureManager.writePng(file, SPRITE_SIZE, SPRITE_SIZE, rgba);
    }

    private static byte[] renderDialogFrame(int w, int h) {
        byte[] rgba = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean border = x < 2 || y < 2 || x >= w - 2 || y >= h - 2;
                putPixel(rgba, w, x, y, border ? 0x388bfd : 0x101828, border ? 245 : 220);
            }
        }
        return rgba;
    }

    private static void putPixel(byte[] rgba, int width, int x, int y, int rgb, int a) {
        int idx = (y * width + x) * 4;
        rgba[idx] = (byte) ((rgb >> 16) & 0xFF);
        rgba[idx + 1] = (byte) ((rgb >> 8) & 0xFF);
        rgba[idx + 2] = (byte) (rgb & 0xFF);
        rgba[idx + 3] = (byte) a;
    }

    private static void writeTone(Path file, double[] freqs, double seconds) throws IOException {
        AudioDecoder.DecodedAudio audio = AudioDecoder.synthesizeChord(freqs, seconds, AUDIO_RATE, 0.24f);
        Files.createDirectories(file.getParent());
        Files.write(file, AudioDecoder.encodeWav(audio.pcm16(), audio.channels(), audio.sampleRate()));
    }

    private static void writeUtf8(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private static PlatformerBody2D newBody() {
        return new PlatformerBody2D(new ActionPlatformerStarter().solids(), 20, GROUND_Y - BODY_HEIGHT,
                BODY_WIDTH, BODY_HEIGHT);
    }

    private static boolean nearGap(double x) {
        for (double[] gap : GAPS) {
            double distance = gap[0] - (x + BODY_WIDTH);
            if (distance >= 0 && distance <= 30) {
                return true;
            }
        }
        return false;
    }

    private static int passagesCleared(double x) {
        int cleared = 0;
        for (double[] gap : GAPS) {
            if (x >= gap[1]) {
                cleared++;
            }
        }
        return cleared;
    }

    private static Rect2f segment(double left, double right) {
        return new Rect2f((float) left, (float) GROUND_Y, (float) (right - left), (float) (DEATH_Y - GROUND_Y));
    }
}
