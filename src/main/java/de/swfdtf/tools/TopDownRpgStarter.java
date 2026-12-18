package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.graphics.TextureManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Erzeugt die Vorlage {@code TOP_DOWN_RPG} ({@code #3028}): begehbares Dorf mit Mehr-Ebenen-Tilemap
 * ({@code assets/maps/*.tmj} plus {@code @tilemap}-Deklaration), drei NPCs, Quest-Log, Inventar (Anzeige im HUD
 * und Menü per Taste) und Portalübergang in ein Dungeon-Gebiet.
 *
 * <p>Hintergrundbilder und Kollisionsrechtecke werden aus denselben Kacheldaten erzeugt wie die Kartendateien,
 * da die Laufzeit {@code @tilemap}-Deklarationen nicht selbst zeichnet.</p>
 */
final class TopDownRpgStarter {

    /** Kartenbreite in Kacheln. */
    static final int MAP_WIDTH = 32;
    /** Kartenhöhe in Kacheln. */
    static final int MAP_HEIGHT = 18;

    private static final int TILE_PX = 20;
    private static final int TILE_LOGICAL = 60;
    private static final int SPRITE = 64;

    private static final int GRASS = 1;
    private static final int PATH = 2;
    private static final int WALL = 3;
    private static final int ROOF = 4;
    private static final int TREE = 5;
    private static final int STONE = 6;
    private static final int ROCK = 7;
    private static final int FLOWER = 8;
    private static final int[] TILE_COLORS = {0x4a8f46, 0xb89a66, 0x8a5a3b, 0xa83c32, 0x25592b, 0x5b5f6b, 0x2b2d38,
        0xe9c94f};

    /** Haus- bzw. Felsblöcke als {@code x, y, breite, höhe} in Kacheln. */
    private static final int[][] HOUSES = {{3, 2, 5, 3}, {13, 2, 6, 3}, {24, 2, 5, 3}};
    private static final int[][] PILLARS = {{8, 5, 2, 3}, {15, 9, 2, 3}, {22, 5, 2, 3}};

    private TopDownRpgStarter() {
    }

    /**
     * Schreibt Skripte, Karten, Bilder und Audio der Vorlage.
     *
     * @param root  Projektwurzel
     * @param title Projekttitel
     * @throws IOException bei Schreibfehlern
     */
    static void write(Path root, String title) throws IOException {
        int[][] village = villageLayers();
        int[][] dungeon = dungeonLayers();
        text(root.resolve("main.vjava"), mainScript());
        text(root.resolve("ui/screens.vjava"), screensScript(title.replace("\"", "'")));
        text(root.resolve("tl/english/translations.vjava"), englishScript());
        text(root.resolve("assets/maps/village.tmj"), tiledJson(village));
        text(root.resolve("assets/maps/dungeon.tmj"), tiledJson(dungeon));
        writeAtlas(root.resolve("assets/images/tiles/rpg_atlas.png"));
        writeBackground(root.resolve("assets/images/bg/bg_village.png"), village);
        writeBackground(root.resolve("assets/images/bg/bg_dungeon.png"), dungeon);
        sprite(root, "player", 0x58a6ff);
        sprite(root, "npc_elder", 0xf0883e);
        sprite(root, "npc_smith", 0xc9512e);
        sprite(root, "npc_healer", 0x7ee787);
        sprite(root, "portal", 0xbc8cff);
        sprite(root, "relic", 0xffd648);
        sprite(root, "dialog_frame", 0x141c2c);
        tone(root.resolve("assets/audio/village_theme.wav"), new double[]{261.63, 329.63, 392.0}, 1.5);
        tone(root.resolve("assets/audio/dungeon_theme.wav"), new double[]{146.83, 174.61, 220.0}, 1.5);
        tone(root.resolve("assets/audio/chime.wav"), new double[]{880.0}, 0.25);
    }

    private static int[][] villageLayers() {
        int[] ground = filled(GRASS);
        rect(ground, 1, 8, 30, 2, PATH);
        rect(ground, 15, 6, 2, 6, PATH);
        int[] buildings = filled(0);
        for (int[] h : HOUSES) {
            rect(buildings, h[0], h[1], h[2], 1, ROOF);
            rect(buildings, h[0], h[1] + 1, h[2], h[3] - 1, WALL);
        }
        int[] decor = filled(0);
        for (int x = 0; x < MAP_WIDTH; x++) {
            decor[x] = TREE;
            decor[(MAP_HEIGHT - 1) * MAP_WIDTH + x] = TREE;
        }
        for (int x = 3; x < 12; x += 2) {
            decor[15 * MAP_WIDTH + x] = FLOWER;
        }
        return new int[][] {ground, buildings, decor};
    }

    private static int[][] dungeonLayers() {
        int[] ground = filled(STONE);
        int[] buildings = filled(0);
        for (int[] p : PILLARS) {
            rect(buildings, p[0], p[1], p[2], p[3], ROCK);
        }
        int[] decor = filled(0);
        rect(decor, 0, 0, MAP_WIDTH, 1, ROCK);
        rect(decor, 0, MAP_HEIGHT - 1, MAP_WIDTH, 1, ROCK);
        return new int[][] {ground, buildings, decor};
    }

    private static int[] filled(int gid) {
        int[] data = new int[MAP_WIDTH * MAP_HEIGHT];
        Arrays.fill(data, gid);
        return data;
    }

    private static void rect(int[] layer, int x, int y, int w, int h, int gid) {
        for (int row = y; row < y + h; row++) {
            Arrays.fill(layer, row * MAP_WIDTH + x, row * MAP_WIDTH + x + w, gid);
        }
    }

    private static String tiledJson(int[][] layers) {
        String[] names = {"ground", "buildings", "decor"};
        StringBuilder out = new StringBuilder("{\"type\":\"map\",\"version\":\"1.10\",\"orientation\":\"orthogonal\",")
                .append("\"renderorder\":\"right-down\",\"infinite\":false,\"width\":").append(MAP_WIDTH)
                .append(",\"height\":").append(MAP_HEIGHT).append(",\"tilewidth\":").append(TILE_PX)
                .append(",\"tileheight\":").append(TILE_PX).append(",\"layers\":[");
        for (int i = 0; i < names.length; i++) {
            out.append(i == 0 ? "" : ",").append("{\"type\":\"tilelayer\",\"id\":").append(i + 1)
                    .append(",\"name\":\"").append(names[i]).append("\",\"x\":0,\"y\":0,\"visible\":true,")
                    .append("\"opacity\":1,\"width\":").append(MAP_WIDTH).append(",\"height\":").append(MAP_HEIGHT)
                    .append(",\"data\":[")
                    .append(Arrays.stream(layers[i]).mapToObj(Integer::toString).collect(Collectors.joining(",")))
                    .append("]}");
        }
        int tiles = TILE_COLORS.length;
        return out.append("],\"nextlayerid\":4,\"nextobjectid\":1,\"tilesets\":[{\"firstgid\":1,\"name\":\"rpg\",")
                .append("\"tilewidth\":").append(TILE_PX).append(",\"tileheight\":").append(TILE_PX)
                .append(",\"tilecount\":").append(tiles).append(",\"columns\":").append(tiles)
                .append(",\"margin\":0,\"spacing\":0,\"image\":\"../images/tiles/rpg_atlas.png\",\"imagewidth\":")
                .append(tiles * TILE_PX).append(",\"imageheight\":").append(TILE_PX).append("}]}\n").toString();
    }

    private static String colliders(String prefix, int[][] blocks) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < blocks.length; i++) {
            int[] b = blocks[i];
            out.append("    collider wall ").append(prefix).append(i + 1).append(' ')
                    .append(b[0] * TILE_LOGICAL).append(' ').append(b[1] * TILE_LOGICAL).append(' ')
                    .append(b[2] * TILE_LOGICAL).append(' ').append(b[3] * TILE_LOGICAL).append('\n');
        }
        return out.toString();
    }

    private static String mainScript() {
        String head = """
                // Datei: main.vjava (Top-Down-RPG Vorlage)
                define hero = Character("Mira", color="#58a6ff")
                define elder = Character("Dorfältester Bran", color="#f0883e")
                define smith = Character("Schmiedin Oda", color="#ff7b72")
                define healer = Character("Heilerin Lis", color="#7ee787")

                default area_name = "Dorf Aue"
                default quest_stage = 0
                default potions = 0
                default has_sword = false
                default relics = 0

                image bg_village = "assets/images/bg/bg_village.png"
                image bg_dungeon = "assets/images/bg/bg_dungeon.png"
                image player = "assets/images/sprites/player.png"
                image npc_elder = "assets/images/sprites/npc_elder.png"
                image npc_smith = "assets/images/sprites/npc_smith.png"
                image npc_healer = "assets/images/sprites/npc_healer.png"
                image portal = "assets/images/sprites/portal.png"
                image portal_exit = "assets/images/sprites/portal.png"
                image relic = "assets/images/sprites/relic.png"

                @tilemap(width=32, height=18, tileSize=60, atlas="assets/images/tiles/rpg_atlas.png")
                @layer(name="ground")
                @layer(name="buildings", after="ground")
                @layer(name="decor", after="buildings")
                tilemap village_map

                @tilemap(width=32, height=18, tileSize=60, atlas="assets/images/tiles/rpg_atlas.png")
                @layer(name="ground")
                @layer(name="buildings", after="ground")
                @layer(name="decor", after="buildings")
                tilemap dungeon_map

                label start:
                    jump village

                label village:
                    $ area_name = "Dorf Aue"
                    scene bg_village with dissolve(0.4)
                    play music "assets/audio/village_theme.wav" loop
                    show player
                    scale player 0.1
                    hitbox player rect 60 60
                    show npc_elder
                    scale npc_elder 0.1
                    hitbox npc_elder rect 60 60
                    show npc_smith
                    scale npc_smith 0.1
                    hitbox npc_smith rect 60 60
                    show npc_healer
                    scale npc_healer 0.1
                    hitbox npc_healer rect 60 60
                    show portal
                    scale portal 0.1
                    hitbox portal rect 60 60
                    move player to 960 540
                    move npc_elder to 420 420
                    move npc_smith to 1020 420
                    move npc_healer to 1560 420
                    move portal to 1760 540
                    wasd_init player speed 300 bounds 60 60 1860 1020 diagonal_norm true
                """;
        String middle = """
                    on_collide player npc_elder jump talk_elder
                    on_collide player npc_smith jump talk_smith
                    on_collide player npc_healer jump talk_healer
                    on_collide player portal jump enter_dungeon
                    hero "Ich sollte mit dem Dorfältesten sprechen. I öffnet das Inventar, J das Quest-Log."
                    jump village_idle

                label village_idle:
                    pause
                    jump village_idle

                label talk_elder:
                    if quest_stage == 0:
                        $ quest_stage = 1
                        elder "Das Relikt des Dorfes liegt im Gewölbe. Geh durch das violette Portal."
                    elif quest_stage == 2:
                        $ quest_stage = 3
                        elder "Du hast das Relikt! Das Dorf steht in deiner Schuld."
                    else:
                        elder "Das Portal wartet im Osten."
                    jump village_idle

                label talk_smith:
                    if has_sword:
                        smith "Pass gut auf die Klinge auf."
                    else:
                        $ has_sword = true
                        smith "Nimm dieses Kurzschwert mit ins Gewölbe."
                    jump village_idle

                label talk_healer:
                    $ potions = potions + 1
                    healer "Ein Heiltrank für unterwegs."
                    jump village_idle

                label enter_dungeon:
                    $ area_name = "Gewölbe"
                    wasd_stop player
                    scene bg_dungeon with fade(0.5)
                    play music "assets/audio/dungeon_theme.wav" loop
                    show player
                    scale player 0.1
                    hitbox player rect 60 60
                    show relic
                    scale relic 0.1
                    hitbox relic rect 60 60
                    show portal_exit
                    scale portal_exit 0.1
                    hitbox portal_exit rect 60 60
                    move player to 180 800
                    move relic to 1740 240
                    move portal_exit to 180 240
                    wasd_init player speed 300 bounds 60 60 1860 1020 diagonal_norm true
                """;
        String tail = """
                    on_collide player relic jump take_relic
                    on_collide player portal_exit jump village
                    hero "Kalt hier unten. Irgendwo muss das Relikt liegen."
                    jump dungeon_idle

                label dungeon_idle:
                    pause
                    jump dungeon_idle

                label take_relic:
                    hide relic with dissolve(0.3)
                    play sound "assets/audio/chime.wav"
                    if relics == 0:
                        $ relics = 1
                        $ quest_stage = 2
                    hero "Das Relikt! Jetzt zurück durch das Portal."
                    jump dungeon_idle
                """;
        return head + colliders("house_", HOUSES) + middle + colliders("pillar_", PILLARS) + tail;
    }

    private static String screensScript(String title) {
        return """
                // Datei: ui/screens.vjava (Top-Down-RPG)
                screen persistent_hud():
                    zorder 50
                    key "i" action "ShowMenu(\\"rpg_inventory\\")"
                    key "j" action "ShowMenu(\\"rpg_questlog\\")"
                    frame:
                        xalign 0.01
                        yalign 0.01
                        background "assets/images/sprites/dialog_frame.png"
                        vbox:
                            spacing 6
                            text "%s - [area_name]" size 18
                            text "Tränke: [potions] | Relikte: [relics]" size 16
                            textbutton "Inventar (I)" action "ShowMenu(\\"rpg_inventory\\")"
                            textbutton "Quest-Log (J)" action "ShowMenu(\\"rpg_questlog\\")"

                screen rpg_inventory():
                    modal true
                    zorder 420
                    frame:
                        xalign 0.5
                        yalign 0.5
                        background "assets/images/sprites/dialog_frame.png"
                        vbox:
                            spacing 8
                            text "Inventar" size 28
                            text "Heiltränke: [potions]" size 18
                            text "Relikte: [relics]" size 18
                            if has_sword:
                                text "Kurzschwert" size 18
                            textbutton "Schließen" action "Hide(\\"rpg_inventory\\")"

                screen rpg_questlog():
                    modal true
                    zorder 420
                    frame:
                        xalign 0.5
                        yalign 0.5
                        background "assets/images/sprites/dialog_frame.png"
                        vbox:
                            spacing 8
                            text "Quest-Log" size 28
                            if quest_stage == 0:
                                text "Sprich mit dem Dorfältesten." size 18
                            elif quest_stage == 1:
                                text "Hole das Relikt aus dem Gewölbe." size 18
                            elif quest_stage == 2:
                                text "Bring das Relikt zum Dorfältesten." size 18
                            else:
                                text "Abgeschlossen: Das Relikt des Dorfes" size 18
                            textbutton "Schließen" action "Hide(\\"rpg_questlog\\")"
                """.formatted(title);
    }

    private static String englishScript() {
        List<String[]> lines = List.of(
                new String[] {"Ich sollte mit dem Dorfältesten sprechen. I öffnet das Inventar, J das Quest-Log.",
                    "I should talk to the village elder. I opens the inventory, J the quest log."},
                new String[] {"Das Relikt des Dorfes liegt im Gewölbe. Geh durch das violette Portal.",
                    "The village relic lies in the vault. Step through the purple portal."},
                new String[] {"Du hast das Relikt! Das Dorf steht in deiner Schuld.",
                    "You have the relic! The village is in your debt."},
                new String[] {"Das Portal wartet im Osten.", "The portal waits in the east."},
                new String[] {"Pass gut auf die Klinge auf.", "Take good care of the blade."},
                new String[] {"Nimm dieses Kurzschwert mit ins Gewölbe.", "Take this short sword into the vault."},
                new String[] {"Ein Heiltrank für unterwegs.", "A healing potion for the road."},
                new String[] {"Kalt hier unten. Irgendwo muss das Relikt liegen.",
                    "Cold down here. The relic must be somewhere."},
                new String[] {"Das Relikt! Jetzt zurück durch das Portal.", "The relic! Now back through the portal."});
        StringBuilder out = new StringBuilder("// Datei: tl/english/translations.vjava (Top-Down-RPG)\n")
                .append("translate english strings:\n");
        for (String[] line : lines) {
            out.append("    old \"").append(line[0]).append("\"\n    new \"").append(line[1]).append("\"\n");
        }
        return out.toString();
    }

    private static void writeAtlas(Path file) {
        int width = TILE_COLORS.length * TILE_PX;
        byte[] rgba = new byte[width * TILE_PX * 4];
        for (int tile = 0; tile < TILE_COLORS.length; tile++) {
            paintTile(rgba, width, tile * TILE_PX, 0, tile + 1);
        }
        TextureManager.writePng(file, width, TILE_PX, rgba);
    }

    private static void writeBackground(Path file, int[][] layers) {
        int width = MAP_WIDTH * TILE_PX;
        int height = MAP_HEIGHT * TILE_PX;
        byte[] rgba = new byte[width * height * 4];
        for (int[] layer : layers) {
            for (int i = 0; i < layer.length; i++) {
                if (layer[i] != 0) {
                    paintTile(rgba, width, (i % MAP_WIDTH) * TILE_PX, (i / MAP_WIDTH) * TILE_PX, layer[i]);
                }
            }
        }
        TextureManager.writePng(file, width, height, rgba);
    }

    private static void paintTile(byte[] rgba, int width, int left, int top, int gid) {
        for (int y = 0; y < TILE_PX; y++) {
            for (int x = 0; x < TILE_PX; x++) {
                boolean shade = x == 0 || y == 0 || (x * 7 + y * 13) % 29 == 0;
                pixel(rgba, width, left + x, top + y, TILE_COLORS[gid - 1], shade ? 0.82f : 1.0f);
            }
        }
    }

    private static void pixel(byte[] rgba, int width, int x, int y, int rgb, float light) {
        int i = (y * width + x) * 4;
        rgba[i] = (byte) (((rgb >> 16) & 0xFF) * light);
        rgba[i + 1] = (byte) (((rgb >> 8) & 0xFF) * light);
        rgba[i + 2] = (byte) ((rgb & 0xFF) * light);
        rgba[i + 3] = (byte) 255;
    }

    private static void sprite(Path root, String name, int rgb) {
        byte[] rgba = new byte[SPRITE * SPRITE * 4];
        int radius = SPRITE / 2 - 2;
        for (int y = 0; y < SPRITE; y++) {
            for (int x = 0; x < SPRITE; x++) {
                int dx = x - SPRITE / 2;
                int dy = y - SPRITE / 2;
                if (dx * dx + dy * dy <= radius * radius) {
                    pixel(rgba, SPRITE, x, y, rgb, dy < -radius / 4 ? 1.0f : 0.78f);
                }
            }
        }
        TextureManager.writePng(root.resolve("assets/images/sprites/" + name + ".png"), SPRITE, SPRITE, rgba);
    }

    private static void tone(Path file, double[] frequencies, double seconds) throws IOException {
        AudioDecoder.DecodedAudio audio = AudioDecoder.synthesizeChord(frequencies, seconds, 22_050, 0.22f);
        Files.createDirectories(file.getParent());
        Files.write(file, AudioDecoder.encodeWav(audio.pcm16(), audio.channels(), audio.sampleRate()));
    }

    private static void text(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
