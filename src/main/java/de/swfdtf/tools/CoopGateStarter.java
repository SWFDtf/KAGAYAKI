package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.gameplay.AdaptiveCoopCamera;
import de.swfdtf.gameplay.CoopLobbyScreen;
import de.swfdtf.gameplay.CoopLobbySubsystem;
import de.swfdtf.gameplay.CoopNetSync;
import de.swfdtf.gameplay.CoopSplitScreenDirector;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.state.StateStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

/**
 * Spielkern und Vorlagen-Generator des Starter-Templates {@code COOP_LOCAL_ONLINE} ({@code #3036}): ein
 * Zwei-Spieler-Koop-Level mit einem gemeinsamen Schalter- und Tor-Rätsel, wahlweise im lokalen Splitscreen über
 * {@link CoopSplitScreenDirector} oder als Loopback-Netzwerk-Session über {@link CoopLobbySubsystem}.
 *
 * <p>Im Netzwerkmodus läuft die Sitzung als Loopback-Simulation im selben Prozess: ein autoritativer {@link Server}
 * erhält die Eingaben der beiden {@link Client}s und sendet jeden Tick einen {@link Snapshot} an beide zurück.
 * Clients sehen den Zustand nur über diese Snapshots.</p>
 */
public final class CoopGateStarter {

    /** Breite der Arena in Pixeln. */
    public static final int ARENA_WIDTH = 1000;
    /** Druckplatte des ersten Spielers. */
    public static final int PLATE_LEFT = 200;
    /** Druckplatte des zweiten Spielers. */
    public static final int PLATE_RIGHT = 800;
    /** Schritt je Tick in Pixeln. */
    public static final int STEP = 4;
    /** Obergrenze für Lobby und Rätsel zusammen. */
    public static final int MAX_TICKS = 600;

    private static final int BG_WIDTH = 640;
    private static final int BG_HEIGHT = 360;
    private static final int SPRITE_SIZE = 64;
    private static final int AUDIO_RATE = 22_050;
    private static final int KEY_D = 68;
    private static final int KEY_LEFT = 263;

    /** Spielmodus des Zwei-Spieler-Koop-Levels. */
    public enum Mode {
        /** Lokaler Splitscreen mit getrennten Kameras und Eingabeprofilen. */
        LOCAL_SPLITSCREEN,
        /** Loopback-Netzwerk-Session mit Lobby und zwei virtuellen Clients. */
        LOOPBACK_ONLINE
    }

    /**
     * Zustand, den der Server je Tick an alle Clients sendet.
     *
     * @param tick     Tick des Snapshots
     * @param leftX    Position des ersten Spielers
     * @param rightX   Position des zweiten Spielers
     * @param gateOpen {@code true}, sobald das Tor offen ist
     */
    public record Snapshot(int tick, int leftX, int rightX, boolean gateOpen) {
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param gateOpenTick   Tick, an dem das Tor öffnet ({@code -1}, falls nie)
     * @param lobbyState     Zustand der Lobby am Ende des Laufs
     * @param clientsAgree   {@code true}, wenn beide Clients und der Server denselben letzten Snapshot haben
     */
    public record Result(int gateOpenTick, String lobbyState, boolean clientsAgree) {
    }

    /**
     * Schrittweise spielbare Sitzung des Koop-Schalter-Levels für {@code @->{ ... }<<}-Skriptblöcke und
     * reproduzierbare Save/Load-Zustände ({@code #3036}).
     */
    public static final class Session {

        private final Mode mode;
        private final CoopLobbySubsystem lobby;
        private final CoopSplitScreenDirector splitScreen;
        private final CoopLobbyScreen lobbyScreen;
        private final AdaptiveCoopCamera adaptiveCamera;
        private final CoopNetSync netSync;
        private final Server server;
        private final Client first;
        private final Client second;
        private int tick;
        private int gateOpenTick = -1;
        private Snapshot lastSnapshot;
        private boolean clientsAgree = true;
        private boolean viewportsNonOverlapping;

        /**
         * Stellt eine Sitzung aus dem im {@link StateStore} gespeicherten Zustand wieder her oder startet eine neue
         * Loopback-Sitzung, falls noch kein Zustand vorliegt.
         *
         * @param state Spielzustand
         * @return wiederhergestellte oder neue Sitzung
         */
        public static Session fromState(StateStore state) {
            String encoded = state.getString("coop_state", "");
            if (encoded == null || encoded.isBlank()) {
                return new Session(Mode.LOOPBACK_ONLINE);
            }
            String[] parts = encoded.split(";", -1);
            if (parts.length < 2) {
                return new Session(Mode.LOOPBACK_ONLINE);
            }
            Mode parsedMode = Mode.LOCAL_SPLITSCREEN.name().equals(parts[0])
                    ? Mode.LOCAL_SPLITSCREEN : Mode.LOOPBACK_ONLINE;
            int savedTicks = Math.max(0, Math.min(MAX_TICKS, Integer.parseInt(parts[1])));
            Session session = new Session(parsedMode);
            if (savedTicks > 0) {
                session.advanceTicks(savedTicks);
            }
            return session;
        }

        /**
         * Erzeugt eine neue Koop-Sitzung im gewünschten Modus.
         *
         * @param mode lokaler Splitscreen oder Loopback-Netzwerk-Session
         */
        public Session(Mode mode) {
            this.mode = Objects.requireNonNull(mode, "mode");
            this.lobby = new CoopLobbySubsystem();
            this.lobby.initialize(36L);
            this.splitScreen = new CoopSplitScreenDirector(1920, 1080);
            this.lobbyScreen = new CoopLobbyScreen(this.lobby, this.splitScreen);
            // Beide Spieler treten über den Lobby-Screen per Keyboard-Split bei und bestätigen Bereit (#3065)
            this.lobbyScreen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_E);
            this.lobbyScreen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_E);
            this.lobbyScreen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_ENTER);
            this.lobbyScreen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_ENTER);
            if (mode == Mode.LOCAL_SPLITSCREEN) {
                for (int i = 0; i < CoopLobbySubsystem.COUNTDOWN_TICKS; i++) {
                    this.lobbyScreen.tick();
                }
            }
            this.adaptiveCamera = new AdaptiveCoopCamera(this.splitScreen);
            this.netSync = new CoopNetSync(STEP * 60.0, 0.0, ARENA_WIDTH, 0.0, 1080.0,
                    new CoopNetSync.NetworkProfile(80.0, 5.0, 0.02, 3066L));
            this.netSync.addClient(1, 0.0, 540.0);
            this.netSync.addClient(2, ARENA_WIDTH, 540.0);
            this.server = new Server();
            this.first = new Client(true, PLATE_LEFT);
            this.second = new Client(false, PLATE_RIGHT);
            this.lastSnapshot = this.server.snapshot(0);
            this.first.receive(this.lastSnapshot);
            this.second.receive(this.lastSnapshot);
            updateSplitScreen();
        }

        /**
         * Führt bis zu {@code steps} synchrone Simulationsticks aus (höchstens bis das Tor öffnet oder
         * {@link #MAX_TICKS} erreicht ist).
         *
         * @param steps Anzahl Ticks ({@code >= 0})
         * @return aktueller Snapshot
         */
        public Snapshot advanceTicks(int steps) {
            int remaining = Math.max(0, steps);
            for (int i = 0; i < remaining && tick < MAX_TICKS && gateOpenTick < 0; i++) {
                if (mode == Mode.LOOPBACK_ONLINE && lobby.state() != CoopLobbySubsystem.State.IN_GAME) {
                    lobby.tick();
                    tick++;
                    lastSnapshot = server.snapshot(tick);
                    first.receive(lastSnapshot);
                    second.receive(lastSnapshot);
                } else {
                    tick++;
                    if (mode == Mode.LOCAL_SPLITSCREEN) {
                        stepLocalInputs();
                    } else {
                        double p1Dir = server.leftX() < PLATE_LEFT ? 1.0 : 0.0;
                        double p2Dir = server.rightX() > PLATE_RIGHT ? -1.0 : 0.0;
                        netSync.step(Map.of(1, new double[] {p1Dir, 0.0}, 2, new double[] {p2Dir, 0.0}), 1.0 / 60.0);
                        first.sendIntent(server);
                        second.sendIntent(server);
                    }
                    lastSnapshot = server.step(tick);
                    first.receive(lastSnapshot);
                    second.receive(lastSnapshot);
                    if (lastSnapshot.gateOpen()) {
                        gateOpenTick = tick;
                    }
                }
                updateSplitScreen();
                clientsAgree = lastSnapshot.equals(first.view()) && lastSnapshot.equals(second.view());
            }
            return lastSnapshot;
        }

        private void stepLocalInputs() {
            splitScreen.dispatch(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, KEY_D, true);
            splitScreen.dispatch(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, KEY_LEFT, true);
            if (splitScreen.actions(CoopSplitScreenDirector.Player.ONE)
                    .contains(CoopSplitScreenDirector.Action.RIGHT)) {
                first.sendIntent(server);
            }
            if (splitScreen.actions(CoopSplitScreenDirector.Player.TWO)
                    .contains(CoopSplitScreenDirector.Action.LEFT)) {
                second.sendIntent(server);
            }
            splitScreen.dispatch(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, KEY_D, false);
            splitScreen.dispatch(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, KEY_LEFT, false);
        }

        private void updateSplitScreen() {
            adaptiveCamera.update(server.leftX(), 540.0, server.rightX(), 540.0, 1.0 / 60.0);
            CoopSplitScreenDirector.Viewport leftVp = splitScreen.viewport(CoopSplitScreenDirector.Player.ONE);
            CoopSplitScreenDirector.Viewport rightVp = splitScreen.viewport(CoopSplitScreenDirector.Player.TWO);
            viewportsNonOverlapping = !leftVp.overlaps(rightVp);
        }

        /**
         * Überträgt den Sitzungsstand in den {@link StateStore} und aktualisiert die Bühnen-Sprites.
         *
         * @param state Spielzustand
         * @param scene Bühnencontroller (optional {@code null})
         */
        public void syncToStage(StateStore state, SceneController scene) {
            state.set("coop_mode", mode.name());
            state.set("lobby_state", lobbyState());
            state.set("coop_ticks", tick);
            state.set("p1_x", lastSnapshot.leftX());
            state.set("p2_x", lastSnapshot.rightX());
            state.set("plate_left_active", lastSnapshot.leftX() == PLATE_LEFT);
            state.set("plate_right_active", lastSnapshot.rightX() == PLATE_RIGHT);
            state.set("gate_open", lastSnapshot.gateOpen());
            state.set("clients_agree", clientsAgree);
            state.set("split_non_overlapping", viewportsNonOverlapping);
            state.set("split_layout", splitScreen.split().name());
            state.set("camera_mode", adaptiveCamera.mode().name());
            state.set("camera_split_weight", adaptiveCamera.splitWeight());
            state.set("net_snapshots", netSync.client(1).snapshotsApplied());
            state.set("coop_state", mode.name() + ";" + tick);
            if (scene == null) {
                return;
            }
            scene.moveSprite("player_1", 260.0f + lastSnapshot.leftX() * 1.4f, 640.0f);
            scene.moveSprite("player_2", 260.0f + lastSnapshot.rightX() * 1.4f, 640.0f);
            if (lastSnapshot.gateOpen()) {
                scene.hideSprite("gate_door", null);
            }
        }

        /**
         * Liefert den Spielmodus.
         *
         * @return Spielmodus
         */
        public Mode mode() {
            return mode;
        }

        /**
         * Liefert die verstrichenen Simulationsticks.
         *
         * @return Tickzähler
         */
        public int tick() {
            return tick;
        }

        /**
         * Liefert den Tick, an dem das Tor geöffnet wurde, oder {@code -1}.
         *
         * @return Öffnungstick oder {@code -1}
         */
        public int gateOpenTick() {
            return gateOpenTick;
        }

        /**
         * Liefert den aktuellen Lobby-Zustand.
         *
         * @return Zustandsname
         */
        public String lobbyState() {
            return lobby.state().name();
        }

        /**
         * Gibt an, ob beide Clients denselben Snapshot wie der Server sehen.
         *
         * @return {@code true} bei Synchronität
         */
        public boolean clientsAgree() {
            return clientsAgree;
        }

        /**
         * Gibt an, ob beide Splitscreen-Viewports überlappungsfrei sind.
         *
         * @return {@code true} ohne Überlappung
         */
        public boolean viewportsNonOverlapping() {
            return viewportsNonOverlapping;
        }

        /**
         * Liefert den {@link CoopSplitScreenDirector} der Sitzung.
         *
         * @return Splitscreen-Director
         */
        public CoopSplitScreenDirector splitScreen() {
            return splitScreen;
        }

        /**
         * Liefert die adaptive Shared-/Splitscreen-Kamera der Sitzung ({@code #3064}).
         *
         * @return adaptive Koop-Kamera
         */
        public AdaptiveCoopCamera adaptiveCamera() {
            return adaptiveCamera;
        }

        /**
         * Liefert den Koop-Lobby- und Gerätezuweisungs-Screen der Sitzung ({@code #3065}).
         *
         * @return Lobby-Screen
         */
        public CoopLobbyScreen lobbyScreen() {
            return lobbyScreen;
        }

        /**
         * Liefert die Online-Co-op-Synchronisation (Prediction &amp; Interpolation) der Sitzung ({@code #3066}).
         *
         * @return Netzwerk-Synchronisation
         */
        public CoopNetSync netSync() {
            return netSync;
        }

        /**
         * Liefert den letzten Snapshot.
         *
         * @return letzter Snapshot
         */
        public Snapshot snapshot() {
            return lastSnapshot;
        }

        /**
         * Liefert das Ergebnis der Sitzung im Format {@link Result}.
         *
         * @return Laufergebnis
         */
        public Result result() {
            return new Result(gateOpenTick, lobbyState(), clientsAgree);
        }
    }

    /** Erzeugt den Spielkern. */
    public CoopGateStarter() {
    }

    /**
     * Startet eine Lobby mit zwei Spielern, wartet auf den Spielbeginn und löst das Rätsel.
     *
     * @return Ergebnis des Laufs
     */
    public Result run() {
        Session session = new Session(Mode.LOOPBACK_ONLINE);
        session.advanceTicks(MAX_TICKS);
        return session.result();
    }

    /**
     * Schreibt Skripte, HUD, englische Übersetzung und prozedurale Assets für {@code COOP_LOCAL_ONLINE}.
     *
     * @param root  Projektwurzel
     * @param title Projekttitel
     * @throws IOException bei Schreibfehlern
     */
    static void write(Path root, String title) throws IOException {
        writeUtf8(root.resolve("main.vjava"), mainScript());
        writeUtf8(root.resolve("ui/screens.vjava"), screensScript(title.replace("\"", "'")));
        writeUtf8(root.resolve("tl/english/translations.vjava"), englishScript());
        TextureManager.writePng(root.resolve("assets/images/bg/bg_coop_chamber.png"),
                BG_WIDTH, BG_HEIGHT, renderChamberBg());
        TextureManager.writePng(root.resolve("assets/images/ui/dialog_frame.png"),
                256, 96, renderDialogFrame(256, 96));
        writeCircleSprite(root.resolve("assets/images/sprites/player_1.png"), 0x58a6ff, 0xe6edf3);
        writeCircleSprite(root.resolve("assets/images/sprites/player_2.png"), 0xf0883e, 0xfff3d6);
        writePlateSprite(root.resolve("assets/images/sprites/plate_left.png"), 0x39c5cf);
        writePlateSprite(root.resolve("assets/images/sprites/plate_right.png"), 0xd29922);
        writeGateSprite(root.resolve("assets/images/sprites/gate_door.png"));
        writeTone(root.resolve("assets/audio/coop_theme.wav"), new double[] {220.0, 277.18, 329.63}, 1.2);
        writeTone(root.resolve("assets/audio/switch_click.wav"), new double[] {587.33, 880.0}, 0.20);
        writeTone(root.resolve("assets/audio/victory.wav"), new double[] {523.25, 659.25, 783.99}, 0.45);
    }

    private static String mainScript() {
        return """
                // Datei: main.vjava (COOP_LOCAL_ONLINE Starter-Template)
                :: Koop-Imports @->{
                    import de.swfdtf.tools.CoopGateStarter;
                }<<

                define guide = Character("Koop-Leitung", color="#58a6ff")
                define player1 = Character("Spieler 1", color="#79c0ff")
                define player2 = Character("Spieler 2", color="#f0883e")

                default coop_mode = "LOOPBACK_ONLINE"
                default lobby_state = "OPEN"
                default coop_ticks = 0
                default p1_x = 0
                default p2_x = 1000
                default plate_left_active = false
                default plate_right_active = false
                default gate_open = false
                default clients_agree = true
                default split_non_overlapping = true
                default split_layout = "VERTICAL"
                default coop_state = ""
                default puzzles_solved = 0
                default loopback_solved = 0
                default splitscreen_solved = 0
                default last_gate_open_tick = 0
                default last_clients_agree = false
                default last_lobby_state = "OPEN"
                default last_coop_mode = ""
                default last_split_non_overlapping = false

                image bg_coop_chamber = "assets/images/bg/bg_coop_chamber.png"
                image player_1 = "assets/images/sprites/player_1.png"
                image player_2 = "assets/images/sprites/player_2.png"
                image plate_left = "assets/images/sprites/plate_left.png"
                image plate_right = "assets/images/sprites/plate_right.png"
                image gate_door = "assets/images/sprites/gate_door.png"

                label start:
                    scene bg_coop_chamber with dissolve(0.3)
                    play music "assets/audio/coop_theme.wav" loop
                    show plate_left
                    scale plate_left 0.14
                    move plate_left to 540 700
                    show plate_right
                    scale plate_right 0.14
                    move plate_right to 1380 700
                    show gate_door
                    scale gate_door 0.18
                    move gate_door to 960 460
                    show player_1
                    scale player_1 0.12
                    show player_2
                    scale player_2 0.12
                    :: Koop-Startzustand zurücksetzen @->{
                        CoopGateStarter.Session session = new CoopGateStarter.Session(
                                CoopGateStarter.Mode.LOOPBACK_ONLINE);
                        session.syncToStage(state, scene);
                    }<<
                    guide "Zwei-Spieler-Koop-Kammer bereit! Wählt lokalen Splitscreen oder Loopback-Netzwerk-Session."
                    jump mode_select

                label mode_select:
                    menu:
                        "Lokaler Splitscreen (Spieler 1 & 2 am selben Gerät)" -> jump play_splitscreen
                        "Loopback-Netzwerk-Session (2 virtuelle Clients)" -> jump play_loopback

                label play_splitscreen:
                    :: Lokale Splitscreen-Sitzung über CoopSplitScreenDirector starten @->{
                        CoopGateStarter.Session session = new CoopGateStarter.Session(
                                CoopGateStarter.Mode.LOCAL_SPLITSCREEN);
                        session.syncToStage(state, scene);
                    }<<
                    player1 "Splitscreen aktiv ([split_layout]): Wir bewegen uns gleichzeitig auf beide Druckplatten!"
                    jump puzzle_step

                label play_loopback:
                    :: Loopback-Netzwerk-Sitzung mit Lobby und zwei Clients starten @->{
                        CoopGateStarter.Session session = new CoopGateStarter.Session(
                                CoopGateStarter.Mode.LOOPBACK_ONLINE);
                        session.syncToStage(state, scene);
                    }<<
                    player2 "Loopback-Lobby bereit ([lobby_state]): Beide Clients synchronisieren jeden Tick!"
                    jump puzzle_step

                label puzzle_step:
                    if gate_open:
                        jump gate_opened
                    menu:
                        "Beide Spieler synchron Richtung Druckplatten bewegen (+40 Ticks)" -> jump step_fast
                        "Feinschritt beider Spieler ausführen (+20 Ticks)" -> jump step_fine

                label step_fast:
                    :: 40 synchrone Ticks ausführen @->{
                        CoopGateStarter.Session session = CoopGateStarter.Session.fromState(state);
                        session.advanceTicks(40);
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/switch_click.wav"
                    player1 "Tick [coop_ticks] ([lobby_state]): P1=[p1_x], P2=[p2_x], Synchron=[clients_agree]."
                    jump puzzle_step

                label step_fine:
                    :: 20 synchrone Ticks ausführen @->{
                        CoopGateStarter.Session session = CoopGateStarter.Session.fromState(state);
                        session.advanceTicks(20);
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/switch_click.wav"
                    player2 "Tick [coop_ticks] ([lobby_state]): P1=[p1_x], P2=[p2_x], Tor offen=[gate_open]."
                    jump puzzle_step

                label gate_opened:
                    $ puzzles_solved = puzzles_solved + 1
                    $ last_gate_open_tick = coop_ticks
                    $ last_clients_agree = clients_agree
                    $ last_lobby_state = lobby_state
                    $ last_coop_mode = coop_mode
                    $ last_split_non_overlapping = split_non_overlapping
                    if coop_mode == "LOOPBACK_ONLINE":
                        $ loopback_solved = loopback_solved + 1
                    else:
                        $ splitscreen_solved = splitscreen_solved + 1
                    play sound "assets/audio/victory.wav"
                    guide "Koop-Tor geöffnet bei Tick [coop_ticks] im Modus [coop_mode]! Beide Druckplatten aktiv."
                    stop music fadeout 0.8
                    return
                """;
    }

    private static String screensScript(String title) {
        return """
                // Datei: ui/screens.vjava (COOP_LOCAL_ONLINE)
                screen coop_hud():
                    zorder 50
                    frame:
                        xalign 0.02
                        yalign 0.02
                        background "assets/images/ui/dialog_frame.png"
                        vbox:
                            spacing 6
                            text "%s - [coop_mode]" size 20
                            text "Lobby: [lobby_state] | Tick: [coop_ticks] | Split: [split_layout]" size 16
                            text "P1: [p1_x] | P2: [p2_x] | Tor: [gate_open] | Sync: [clients_agree]" size 15
                """.formatted(title);
    }

    private static String englishScript() {
        return """
                // Datei: tl/english/translations.vjava (COOP_LOCAL_ONLINE)
                translate english strings:
                    old "Zwei-Spieler-Koop-Kammer bereit! Wählt lokalen Splitscreen oder Loopback-Netzwerk-Session."
                    new "Two-player co-op chamber ready! Choose local splitscreen or loopback network session."
                    old "Splitscreen aktiv ([split_layout]): Wir bewegen uns gleichzeitig auf beide Druckplatten!"
                    new "Splitscreen active ([split_layout]): Let us move onto both pressure plates together!"
                    old "Loopback-Lobby bereit ([lobby_state]): Beide Clients synchronisieren jeden Tick!"
                    new "Loopback lobby ready ([lobby_state]): Both clients stay synchronized every tick!"
                    old "Tick [coop_ticks] ([lobby_state]): P1=[p1_x], P2=[p2_x], Synchron=[clients_agree]."
                    new "Tick [coop_ticks] ([lobby_state]): P1=[p1_x], P2=[p2_x], Sync=[clients_agree]."
                    old "Tick [coop_ticks] ([lobby_state]): P1=[p1_x], P2=[p2_x], Tor offen=[gate_open]."
                    new "Tick [coop_ticks] ([lobby_state]): P1=[p1_x], P2=[p2_x], Gate open=[gate_open]."
                    old "Koop-Tor geöffnet bei Tick [coop_ticks] im Modus [coop_mode]! Beide Druckplatten aktiv."
                    new "Co-op gate opened at tick [coop_ticks] in mode [coop_mode]! Both pressure plates active."
                """;
    }

    private static byte[] renderChamberBg() {
        byte[] rgba = new byte[BG_WIDTH * BG_HEIGHT * 4];
        int mid = BG_WIDTH / 2;
        for (int y = 0; y < BG_HEIGHT; y++) {
            for (int x = 0; x < BG_WIDTH; x++) {
                boolean divider = Math.abs(x - mid) <= 2;
                boolean floor = y >= 245;
                boolean arch = Math.abs(x - mid) < 42 && y >= 110 && y < 245;
                int rgb;
                if (divider) {
                    rgb = 0x58a6ff;
                } else if (arch) {
                    rgb = 0x2a354d;
                } else if (floor) {
                    boolean tile = ((x / 24 + y / 24) & 1) == 0;
                    rgb = x < mid ? (tile ? 0x22384f : 0x1b2d40) : (tile ? 0x453022 : 0x38261b);
                } else {
                    float t = y / (float) BG_HEIGHT;
                    int r = Math.clamp(Math.round((x < mid ? 14 : 26) + 18 * t), 0, 255);
                    int g = Math.clamp(Math.round((x < mid ? 22 : 20) + 18 * t), 0, 255);
                    int b = Math.clamp(Math.round((x < mid ? 42 : 34) + 24 * t), 0, 255);
                    rgb = (r << 16) | (g << 8) | b;
                }
                putPixel(rgba, BG_WIDTH, x, y, rgb, 255);
            }
        }
        return rgba;
    }

    private static void writeCircleSprite(Path file, int fillRgb, int innerRgb) {
        byte[] rgba = new byte[SPRITE_SIZE * SPRITE_SIZE * 4];
        int cx = SPRITE_SIZE / 2;
        int cy = SPRITE_SIZE / 2;
        int r = SPRITE_SIZE / 2 - 4;
        for (int y = 0; y < SPRITE_SIZE; y++) {
            for (int x = 0; x < SPRITE_SIZE; x++) {
                int dx = x - cx;
                int dy = y - cy;
                int d2 = dx * dx + dy * dy;
                if (d2 <= r * r) {
                    putPixel(rgba, SPRITE_SIZE, x, y, d2 <= (r / 2) * (r / 2) ? innerRgb : fillRgb, 255);
                }
            }
        }
        TextureManager.writePng(file, SPRITE_SIZE, SPRITE_SIZE, rgba);
    }

    private static void writePlateSprite(Path file, int accentRgb) {
        byte[] rgba = new byte[SPRITE_SIZE * SPRITE_SIZE * 4];
        for (int y = 24; y < SPRITE_SIZE - 8; y++) {
            for (int x = 4; x < SPRITE_SIZE - 4; x++) {
                boolean top = y < 32;
                putPixel(rgba, SPRITE_SIZE, x, y, top ? accentRgb : 0x3b4454, 255);
            }
        }
        TextureManager.writePng(file, SPRITE_SIZE, SPRITE_SIZE, rgba);
    }

    private static void writeGateSprite(Path file) {
        byte[] rgba = new byte[SPRITE_SIZE * SPRITE_SIZE * 4];
        for (int y = 4; y < SPRITE_SIZE - 4; y++) {
            for (int x = 10; x < SPRITE_SIZE - 10; x++) {
                boolean bar = (x % 8) < 3 || y < 12 || y > SPRITE_SIZE - 12;
                putPixel(rgba, SPRITE_SIZE, x, y, bar ? 0x8b949e : 0x242c38, 255);
            }
        }
        TextureManager.writePng(file, SPRITE_SIZE, SPRITE_SIZE, rgba);
    }

    private static byte[] renderDialogFrame(int w, int h) {
        byte[] rgba = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean border = x < 2 || y < 2 || x >= w - 2 || y >= h - 2;
                putPixel(rgba, w, x, y, border ? 0x58a6ff : 0x101828, border ? 245 : 220);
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

    /** Autoritativer Server der Loopback-Sitzung; besitzt die Positionen und den Torzustand. */
    static final class Server {
        private int leftX;
        private int rightX;
        private boolean gateOpen;

        /** Erzeugt den Server mit beiden Spielern am Startpunkt (linker Rand bzw. rechter Rand). */
        Server() {
            this.leftX = 0;
            this.rightX = ARENA_WIDTH;
        }

        /**
         * Schaltet das Tor, sobald beide Spieler auf ihrer Druckplatte stehen, und liefert den Snapshot.
         *
         * @param tick aktueller Tick
         * @return Snapshot für alle Clients
         */
        Snapshot step(int tick) {
            if (!gateOpen && leftX == PLATE_LEFT && rightX == PLATE_RIGHT) {
                gateOpen = true;
            }
            return snapshot(tick);
        }

        /**
         * Liefert den aktuellen Zustand.
         *
         * @param tick Tick
         * @return Snapshot
         */
        Snapshot snapshot(int tick) {
            return new Snapshot(tick, leftX, rightX, gateOpen);
        }

        /**
         * Bewegt einen Spieler in Richtung seiner Platte, ohne sie zu überschreiten.
         *
         * @param left  {@code true} für den linken Spieler
         * @param delta Schritt in Pixeln
         */
        void move(boolean left, int delta) {
            if (left) {
                leftX = Math.min(PLATE_LEFT, leftX + delta);
            } else {
                rightX = Math.max(PLATE_RIGHT, rightX - delta);
            }
        }

        int leftX() {
            return leftX;
        }

        int rightX() {
            return rightX;
        }
    }

    /** Virtueller Client, der seinen Spieler zur eigenen Druckplatte führt und nur Server-Snapshots sieht. */
    static final class Client {
        private final boolean left;
        private final int target;
        private Snapshot view;

        /**
         * Erzeugt einen Client für einen Spieler.
         *
         * @param left   {@code true} für den linken Spieler
         * @param target Zielposition (eigene Druckplatte)
         */
        Client(boolean left, int target) {
            this.left = left;
            this.target = target;
        }

        /**
         * Sendet die nächste Schrittintention an den Server.
         *
         * @param server autoritativer Server
         */
        void sendIntent(Server server) {
            int current = left ? server.leftX() : server.rightX();
            int distance = Math.abs(target - current);
            if (distance > 0) {
                server.move(left, Math.min(STEP, distance));
            }
        }

        void receive(Snapshot snapshot) {
            this.view = snapshot;
        }

        Snapshot view() {
            return view;
        }
    }
}
