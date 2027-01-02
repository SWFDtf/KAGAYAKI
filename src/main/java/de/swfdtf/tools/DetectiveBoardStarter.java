package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.gameplay.AlibiTimelineValidator;
import de.swfdtf.gameplay.BoardLinkController;
import de.swfdtf.gameplay.EvidenceBoardGraph;
import de.swfdtf.gameplay.EvidenceBoardGraph.Claim;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.state.SimpleStateStore;
import de.swfdtf.state.StateStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Spielkern und Vorlagen-Generator für das Starter-Template {@code DETECTIVE_BOARD} ({@code #3032}): ein
 * Kriminalfall mit Tatort-Hotspots, zehn sammelbaren Beweisstücken, drei Verhörszenen (Aussagen mit Alibi) und
 * einer interaktiven Pinnwand zur Hypothesenprüfung über {@link EvidenceBoardGraph}.
 *
 * <p>Genau ein Beweisstück widerlegt das Alibi des Täters. Die übrigen Beweise stützen die Alibis oder betreffen
 * andere Merkmale. Der Bot prüft Paare aus Beweis und Aussage, deckt den Widerspruch auf und führt den Fall bis zum
 * Überführungs-Ending.</p>
 */
public final class DetectiveBoardStarter {

    /** Anzahl sammelbarer Beweisstücke. */
    public static final int EVIDENCE_COUNT = 10;
    /** Glaubwürdigkeitsabzug für eine fehlgeschlagene Pinnwand-Prüfung. */
    public static final int PENALTY = 5;
    /** Name des Täters. */
    public static final String CULPRIT = "butler";
    /** Dokumentiertes Tatmotiv des Täters. */
    public static final String CULPRIT_MOTIVE = "Schulden durch heimliche Versteigerung der Erbstücke";
    /** Bezeichnung des Endes bei überführtem Täter. */
    public static final String ENDING_CONVICTION = "conviction";

    private static final long FROM = 10;
    private static final long TO = 20;
    private static final int BG_WIDTH = 640;
    private static final int BG_HEIGHT = 360;
    private static final int SPRITE_SIZE = 64;
    private static final int AUDIO_RATE = 22_050;
    private static final List<String> SUSPECTS = List.of("gardener", "butler", "cook");
    private static final List<String> ALIBIS = List.of("garden", "pantry", "kitchen");

    /**
     * Ergebnis der Ermittlung.
     *
     * @param accused      angeklagte Person oder {@code null}
     * @param solved       {@code true}, wenn der Täter überführt wurde
     * @param ending       Ending-Bezeichnung ({@link #ENDING_CONVICTION} oder {@code "open"})
     * @param presented    geprüfte Beweis-Aussage-Paare (nur echte Widersprüche)
     * @param credibility  Glaubwürdigkeit am Ende
     * @param labels       ausgelöste Hinweis-Labels in Reihenfolge
     */
    public record Result(String accused, boolean solved, String ending, int presented, int credibility,
                         List<String> labels) {

        /** Kopiert die Labelliste unveränderlich. */
        public Result {
            labels = List.copyOf(labels);
        }
    }

    /** Erzeugt den Spielkern. */
    public DetectiveBoardStarter() {
    }

    /**
     * Liefert die Ids der zehn sammelbaren Beweisstücke.
     *
     * @return Beweis-Ids in fester Reihenfolge
     */
    public List<String> evidenceIds() {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < EVIDENCE_COUNT; i++) {
            ids.add("clue" + i);
        }
        return ids;
    }

    /**
     * Erzeugt den {@link EvidenceBoardGraph} des Falls mit allen zehn Beweisstücken und drei Alibi-Aussagen und
     * setzt den Indizien-Zustand im {@link StateStore} auf den Ausgangszustand zurück.
     *
     * @param state     Spielzustand
     * @param labelHook Empfänger ausgelöster Konter-Labels
     * @return initialisierter Indizien-Graph
     */
    public static EvidenceBoardGraph createCaseBoard(StateStore state, Consumer<String> labelHook) {
        state.set("evidence.credibility", EvidenceBoardGraph.MAX_CREDIBILITY);
        for (String suspect : SUSPECTS) {
            state.set("evidence.refuted." + suspect, false);
        }
        return openCaseBoard(state, labelHook);
    }

    /**
     * Öffnet den {@link EvidenceBoardGraph} des Falls auf einem bestehenden {@link StateStore}, ohne bereits
     * gespeicherte Glaubwürdigkeit oder widerlegte Aussagen zurückzusetzen (Save/Load-sicher).
     *
     * @param state     Spielzustand
     * @param labelHook Empfänger ausgelöster Konter-Labels
     * @return an {@code state} gebundener Indizien-Graph
     */
    public static EvidenceBoardGraph openCaseBoard(StateStore state, Consumer<String> labelHook) {
        EvidenceBoardGraph board = new EvidenceBoardGraph(state, labelHook, PENALTY);
        defineCase(board);
        return board;
    }

    /**
     * Erzeugt den vorkonfigurierten {@link BoardLinkController} ({@code #3058}) mit den Verdächtigen- und
     * Beweiskarten der {@code DETECTIVE_BOARD}-Vorlage.
     *
     * @return Pinnwand-Link-Controller
     */
    public static BoardLinkController createBoardLinkController() {
        BoardLinkController controller = new BoardLinkController(1920.0, 1080.0);
        for (int i = 0; i < SUSPECTS.size(); i++) {
            String suspect = SUSPECTS.get(i);
            controller.addCard(new BoardLinkController.BoardCard(
                    suspect, suspect, 260.0 + i * 520.0, 160.0, 220.0, 120.0, 0.5, 0.0));
        }
        for (int i = 0; i < EVIDENCE_COUNT; i++) {
            int col = i % 5;
            int row = i / 5;
            String id = "clue" + i;
            controller.addCard(new BoardLinkController.BoardCard(
                    id, id, 160.0 + col * 320.0, 460.0 + row * 220.0, 200.0, 110.0, 0.5, 0.0));
        }
        return controller;
    }

    /**
     * Erzeugt den {@link AlibiTimelineValidator} ({@code #3059}) mit den drei Alibi-Aussagen (10:00–20:00 Uhr)
     * und den Orts-Beweisen der Vorlage.
     *
     * @return konfigurierter Timeline-Validator
     */
    public static AlibiTimelineValidator createAlibiValidator() {
        AlibiTimelineValidator validator = new AlibiTimelineValidator();
        for (int i = 0; i < SUSPECTS.size(); i++) {
            String suspect = SUSPECTS.get(i);
            validator.addFromHourClaim("alibi_" + suspect,
                    new Claim(suspect, "location", ALIBIS.get(i), FROM, TO), "statement:" + suspect);
        }
        for (int i = 0; i < EVIDENCE_COUNT; i++) {
            validator.addFromHourClaim("evidence_clue" + i, evidenceClaim(i), "clue" + i);
        }
        return validator;
    }

    /**
     * Prüft ein generiertes {@code DETECTIVE_BOARD}-Projekt statisch über {@link DetectiveCaseVerifier}
     * ({@code #3060}).
     *
     * @param projectDir Projektwurzel
     * @return Prüfbericht
     */
    public static DetectiveCaseVerifier.VerificationReport verifyGeneratedCase(Path projectDir) {
        return DetectiveCaseVerifier.verify(projectDir);
    }

    /**
     * Löst den Fall: prüft jede Aussage gegen jedes Beweisstück, das ihr widerspricht, und klagt die einzige
     * widerlegte Person an.
     *
     * @return Ergebnis der Ermittlung
     */
    public Result solve() {
        List<String> labels = new ArrayList<>();
        SimpleStateStore store = new SimpleStateStore();
        EvidenceBoardGraph board = createCaseBoard(store, labels::add);

        int presented = 0;
        for (String suspect : SUSPECTS) {
            for (String clue : evidenceIds()) {
                if (!board.isRefuted(suspect) && board.contradicts(clue, suspect)) {
                    board.presentEvidence(suspect, clue);
                    presented++;
                }
            }
        }

        List<String> refuted = new ArrayList<>();
        for (String suspect : SUSPECTS) {
            if (board.isRefuted(suspect)) {
                refuted.add(suspect);
            }
        }
        String accused = refuted.size() == 1 ? refuted.get(0) : null;
        boolean solved = CULPRIT.equals(accused);
        return new Result(accused, solved, solved ? ENDING_CONVICTION : "open", presented, board.credibility(),
                labels);
    }

    /**
     * Schreibt Skripte, Tatort-Hotspots, Pinnwand-Screen, englische Übersetzung und prozedurale Assets für
     * {@code DETECTIVE_BOARD}.
     *
     * @param root  Projektwurzel
     * @param title Projekttitel
     * @throws IOException bei Schreibfehlern
     */
    static void write(Path root, String title) throws IOException {
        writeUtf8(root.resolve("main.vjava"), mainScript());
        writeUtf8(root.resolve("ui/screens.vjava"), screensScript(title.replace("\"", "'")));
        writeUtf8(root.resolve("tl/english/translations.vjava"), englishScript());
        TextureManager.writePng(root.resolve("assets/images/bg/bg_crime_scene.png"),
                BG_WIDTH, BG_HEIGHT, renderCrimeSceneBg());
        TextureManager.writePng(root.resolve("assets/images/bg/bg_board.png"),
                BG_WIDTH, BG_HEIGHT, renderPinboardBg());
        TextureManager.writePng(root.resolve("assets/images/ui/dialog_frame.png"),
                256, 96, renderDialogFrame(256, 96));
        writePortrait(root.resolve("assets/images/sprites/char_detective.png"), 0x58a6ff);
        writePortrait(root.resolve("assets/images/sprites/char_gardener.png"), 0x3fb950);
        writePortrait(root.resolve("assets/images/sprites/char_butler.png"), 0xf85149);
        writePortrait(root.resolve("assets/images/sprites/char_cook.png"), 0xf0883e);
        writeTone(root.resolve("assets/audio/mystery_theme.wav"), new double[] {164.81, 196.0, 246.94}, 1.2);
        writeTone(root.resolve("assets/audio/clue_chime.wav"), new double[] {659.25, 880.0}, 0.22);
        writeTone(root.resolve("assets/audio/victory.wav"), new double[] {523.25, 659.25, 783.99}, 0.45);
    }

    private static String mainScript() {
        return """
                // Datei: main.vjava (DETECTIVE_BOARD Starter-Template)
                :: Indizien-Imports @->{
                    import de.swfdtf.gameplay.AlibiTimelineValidator;
                    import de.swfdtf.gameplay.BoardLinkController;
                    import de.swfdtf.gameplay.EvidenceBoardGraph;
                    import de.swfdtf.tools.DetectiveBoardStarter;
                }<<

                define detective = Character("Inspektorin Clara", color="#58a6ff")
                define gardener = Character("Gärtner Henrik", color="#7ee787")
                define butler = Character("Butler Arthur", color="#ff7b72")
                define cook = Character("Köchin Marta", color="#f0883e")

                default clues_collected = 0
                default credibility = 100
                default hotspot_library = false
                default hotspot_garden = false
                default hotspot_kitchen = false
                default heard_gardener = false
                default heard_butler = false
                default heard_cook = false
                default tested_gardener = false
                default tested_cook = false
                default board_ready = false
                default butler_refuted = false
                default evidence_linked = false
                default board_links_count = 0
                default alibi_contradictions = 0
                default culprit_motive = "Schulden durch heimliche Versteigerung der Erbstücke"
                default case_solved = false
                default accused = ""
                default ending = "open"
                default counter_label_fired = ""
                default convictions_count = 0
                default last_ending = "open"
                default last_accused = ""
                default last_evidence_linked = false
                default last_refuted_label = ""
                default last_clues_collected = 0

                image bg_crime_scene = "assets/images/bg/bg_crime_scene.png"
                image bg_board = "assets/images/bg/bg_board.png"
                image char_detective = "assets/images/sprites/char_detective.png"
                image char_gardener = "assets/images/sprites/char_gardener.png"
                image char_butler = "assets/images/sprites/char_butler.png"
                image char_cook = "assets/images/sprites/char_cook.png"

                label start:
                    scene bg_crime_scene with dissolve(0.3)
                    play music "assets/audio/mystery_theme.wav" loop
                    show char_detective at left
                    :: Fall mit 10 Beweisstücken und 3 Aussagen initialisieren @->{
                        EvidenceBoardGraph board = DetectiveBoardStarter.createCaseBoard(
                                state, lbl -> state.set("counter_label_fired", lbl));
                        state.set("clues_collected", 0);
                        state.set("credibility", board.credibility());
                        state.set("hotspot_library", false);
                        state.set("hotspot_garden", false);
                        state.set("hotspot_kitchen", false);
                        state.set("heard_gardener", false);
                        state.set("heard_butler", false);
                        state.set("heard_cook", false);
                        state.set("tested_gardener", false);
                        state.set("tested_cook", false);
                        state.set("board_ready", false);
                        state.set("butler_refuted", false);
                        state.set("evidence_linked", false);
                        state.set("case_solved", false);
                        state.set("accused", "");
                        state.set("ending", "open");
                        state.set("counter_label_fired", "");
                    }<<
                    detective "Diebstahl im Herrenhaus. Prüfe Tatort-Hotspots, sammle 10 Indizien und verhöre alle."
                    jump investigation_hub

                label investigation_hub:
                    if clues_collected >= 10 && heard_gardener && heard_butler && heard_cook:
                        $ board_ready = true
                    menu:
                        "Hotspot Bibliothek (clue0-clue2)" if !hotspot_library -> jump hotspot_library
                        "Hotspot Wintergarten (clue3-clue5)" if !hotspot_garden -> jump hotspot_garden
                        "Hotspot Küche & Kammer (clue6-clue9)" if !hotspot_kitchen -> jump hotspot_kitchen
                        "Verhör: Gärtner Henrik" if !heard_gardener -> jump interrogate_gardener
                        "Verhör: Butler Arthur" if !heard_butler -> jump interrogate_butler
                        "Verhör: Köchin Marta" if !heard_cook -> jump interrogate_cook
                        "Pinnwand öffnen und Hypothesen prüfen" if board_ready -> jump evidence_board

                label hotspot_library:
                    if !hotspot_library:
                        $ hotspot_library = true
                        $ clues_collected = clues_collected + 3
                    play sound "assets/audio/clue_chime.wav"
                    detective "Bibliothek gesichert: clue0, clue1 und clue2 (Butler in Bibliothek 10-20 Uhr)."
                    jump investigation_hub

                label hotspot_garden:
                    if !hotspot_garden:
                        $ hotspot_garden = true
                        $ clues_collected = clues_collected + 3
                    play sound "assets/audio/clue_chime.wav"
                    detective "Wintergarten gesichert: clue3, clue4 und clue5 aufgenommen."
                    jump investigation_hub

                label hotspot_kitchen:
                    if !hotspot_kitchen:
                        $ hotspot_kitchen = true
                        $ clues_collected = clues_collected + 4
                    play sound "assets/audio/clue_chime.wav"
                    detective "Küche und Vorratskammer gesichert: clue6 bis clue9 aufgenommen."
                    jump investigation_hub

                label interrogate_gardener:
                    $ heard_gardener = true
                    show char_gardener at right
                    gardener "Zwischen 10 und 20 Uhr war ich im Garten beim Schneiden der Hecken."
                    hide char_gardener
                    jump investigation_hub

                label interrogate_butler:
                    $ heard_butler = true
                    show char_butler at right
                    butler "Zwischen 10 und 20 Uhr ordnete ich die Vorratskammer."
                    hide char_butler
                    jump investigation_hub

                label interrogate_cook:
                    $ heard_cook = true
                    show char_cook at right
                    cook "Zwischen 10 und 20 Uhr bereitete ich das Abendessen in der Küche zu."
                    hide char_cook
                    jump investigation_hub

                label evidence_board:
                    scene bg_board with dissolve(0.2)
                    show char_detective at left
                    detective "Pinnwand aktiv: [clues_collected]/10 Indizien. Glaubwürdigkeit: [credibility]."
                    menu:
                        "Prüfe Gärtner mit clue0 (Garten)" if !tested_gardener -> jump check_gardener_alibi
                        "Prüfe Köchin mit clue1 (Küche)" if !tested_cook -> jump check_cook_alibi
                        "Verknüpfe Butler-Alibi mit clue2" if !butler_refuted -> jump link_butler
                        "Anklage: Butler überführen" if butler_refuted -> jump ending_conviction

                label check_gardener_alibi:
                    $ tested_gardener = true
                    :: Gärtner-Hypothese prüfen @->{
                        EvidenceBoardGraph board = DetectiveBoardStarter.openCaseBoard(
                                state, lbl -> state.set("counter_label_fired", lbl));
                        EvidenceBoardGraph.Verdict v = board.presentEvidence("gardener", "clue0");
                        state.set("credibility", v.credibility());
                    }<<
                    detective "Kein Widerspruch beim Gärtner. Glaubwürdigkeit sinkt auf [credibility]."
                    jump evidence_board

                label check_cook_alibi:
                    $ tested_cook = true
                    :: Köchin-Hypothese prüfen @->{
                        EvidenceBoardGraph board = DetectiveBoardStarter.openCaseBoard(
                                state, lbl -> state.set("counter_label_fired", lbl));
                        EvidenceBoardGraph.Verdict v = board.presentEvidence("cook", "clue1");
                        state.set("credibility", v.credibility());
                    }<<
                    detective "Kein Widerspruch bei der Köchin. Glaubwürdigkeit sinkt auf [credibility]."
                    jump evidence_board

                label link_butler:
                    :: Widerspruch Butler gegen clue2 über EvidenceBoardGraph, Pinnwand-Faden und Timeline prüfen @->{
                        EvidenceBoardGraph board = DetectiveBoardStarter.openCaseBoard(
                                state, lbl -> state.set("counter_label_fired", lbl));
                        EvidenceBoardGraph.Verdict v = board.presentEvidence("butler", "clue2");
                        BoardLinkController links = DetectiveBoardStarter.createBoardLinkController();
                        links.addLink("clue2", "butler", BoardLinkController.DEFAULT_LINK_COLOR, "Alibi-Widerspruch");
                        links.syncToState(state, "board_");
                        AlibiTimelineValidator.ValidationReport timeline =
                                DetectiveBoardStarter.createAlibiValidator().validate();
                        state.set("alibi_contradictions", timeline.contradictions().size());
                        state.set("credibility", v.credibility());
                        state.set("butler_refuted", v.contradiction());
                        state.set("evidence_linked", v.contradiction());
                        if (v.counterLabel() != null) {
                            state.set("last_refuted_label", v.counterLabel());
                        }
                    }<<
                    if butler_refuted:
                        jump refuted_butler
                    else:
                        jump evidence_board

                label refuted_butler:
                    show char_butler at right
                    butler "Unmöglich! Die Spur aus der Bibliothek widerlegt mein Alibi für die Vorratskammer."
                    detective "Der Widerspruch auf der Pinnwand ist bewiesen. Das Alibi ist gebrochen."
                    jump ending_conviction

                label ending_conviction:
                    $ case_solved = true
                    $ accused = "butler"
                    $ ending = "conviction"
                    $ convictions_count = convictions_count + 1
                    $ last_ending = "conviction"
                    $ last_accused = "butler"
                    $ last_evidence_linked = true
                    $ last_clues_collected = clues_collected
                    play sound "assets/audio/victory.wav"
                    detective "Überführung! Butler Arthur ist überführt (Indizien: [clues_collected]/10)."
                    stop music fadeout 0.8
                    return
                """;
    }

    private static String screensScript(String title) {
        return """
                // Datei: ui/screens.vjava (DETECTIVE_BOARD)
                screen detective_hud():
                    zorder 50
                    key "h" action "ShowMenu(\\"crime_scene_hotspots\\")"
                    key "b" action "ShowMenu(\\"detective_board\\")"
                    frame:
                        xalign 0.02
                        yalign 0.02
                        background "assets/images/ui/dialog_frame.png"
                        vbox:
                            spacing 6
                            text "%s" size 20
                            text "Indizien: [clues_collected]/10 | Glaubwürdigkeit: [credibility]" size 16
                            textbutton "Tatort-Hotspots (H)" action "ShowMenu(\\"crime_scene_hotspots\\")"
                            textbutton "Pinnwand (B)" action "ShowMenu(\\"detective_board\\")"

                screen crime_scene_hotspots():
                    modal true
                    zorder 410
                    imagemap:
                        ground "assets/images/bg/bg_crime_scene.png"
                        hotspot (60, 140, 520, 360) action "Jump(\\"hotspot_library\\")"
                        hotspot (680, 140, 520, 360) action "Jump(\\"hotspot_garden\\")"
                        hotspot (1300, 140, 520, 360) action "Jump(\\"hotspot_kitchen\\")"
                    frame:
                        xalign 0.98
                        yalign 0.04
                        background "assets/images/ui/dialog_frame.png"
                        vbox:
                            spacing 6
                            text "Tatort-Hotspots" size 22
                            textbutton "Schließen" action "Hide(\\"crime_scene_hotspots\\")"

                screen detective_board():
                    modal true
                    zorder 420
                    frame:
                        xalign 0.5
                        yalign 0.5
                        background "assets/images/ui/dialog_frame.png"
                        vbox:
                            spacing 8
                            text "Ermittlungs-Pinnwand" size 26
                            text "Beweise gesammelt: [clues_collected]/10" size 18
                            text "Glaubwürdigkeit: [credibility] | Ende: [ending]" size 18
                            textbutton "Hypothesen prüfen" action "Jump(\\"evidence_board\\")"
                            textbutton "Schließen" action "Hide(\\"detective_board\\")"
                """.formatted(title);
    }

    private static String englishScript() {
        return """
                // Datei: tl/english/translations.vjava (DETECTIVE_BOARD)
                translate english strings:
                    old "Diebstahl im Herrenhaus. Prüfe Tatort-Hotspots, sammle 10 Indizien und verhöre alle."
                    new "Theft at the manor. Inspect crime-scene hotspots, collect 10 clues, and question all."
                    old "Bibliothek gesichert: clue0, clue1 und clue2 (Butler in Bibliothek 10-20 Uhr)."
                    new "Library cleared: clue0, clue1, and clue2 (butler in library 10-20)."
                    old "Wintergarten gesichert: clue3, clue4 und clue5 aufgenommen."
                    new "Conservatory cleared: clue3, clue4, and clue5 logged."
                    old "Küche und Vorratskammer gesichert: clue6 bis clue9 aufgenommen."
                    new "Kitchen and pantry cleared: clue6 through clue9 logged."
                    old "Zwischen 10 und 20 Uhr war ich im Garten beim Schneiden der Hecken."
                    new "Between 10 and 20 I was trimming hedges in the garden."
                    old "Zwischen 10 und 20 Uhr ordnete ich die Vorratskammer."
                    new "Between 10 and 20 I was organizing the pantry."
                    old "Zwischen 10 und 20 Uhr bereitete ich das Abendessen in der Küche zu."
                    new "Between 10 and 20 I was preparing dinner in the kitchen."
                    old "Pinnwand aktiv: [clues_collected]/10 Indizien. Glaubwürdigkeit: [credibility]."
                    new "Pinboard active: [clues_collected]/10 clues. Credibility: [credibility]."
                    old "Kein Widerspruch beim Gärtner. Glaubwürdigkeit sinkt auf [credibility]."
                    new "No contradiction for the gardener. Credibility drops to [credibility]."
                    old "Kein Widerspruch bei der Köchin. Glaubwürdigkeit sinkt auf [credibility]."
                    new "No contradiction for the cook. Credibility drops to [credibility]."
                    old "Unmöglich! Die Spur aus der Bibliothek widerlegt mein Alibi für die Vorratskammer."
                    new "Impossible! The library clue contradicts my pantry alibi."
                    old "Der Widerspruch auf der Pinnwand ist bewiesen. Das Alibi ist gebrochen."
                    new "The pinboard contradiction is proven. The alibi is broken."
                    old "Überführung! Butler Arthur ist überführt (Indizien: [clues_collected]/10)."
                    new "Conviction! Butler Arthur is exposed (clues: [clues_collected]/10)."
                """;
    }

    private static byte[] renderCrimeSceneBg() {
        byte[] rgba = new byte[BG_WIDTH * BG_HEIGHT * 4];
        for (int y = 0; y < BG_HEIGHT; y++) {
            for (int x = 0; x < BG_WIDTH; x++) {
                int rgb;
                if (y > 250) {
                    rgb = ((x / 32 + y / 24) & 1) == 0 ? 0x3b2820 : 0x2f1e18;
                } else if (x < 210) {
                    rgb = (y % 36 < 4) ? 0x5c3d28 : 0x2a2030;
                } else if (x > 430) {
                    rgb = (y % 36 < 4) ? 0x4c5840 : 0x1d2b24;
                } else {
                    float d = (float) Math.hypot(x - 320, y - 120);
                    float glow = Math.max(0.0f, 1.0f - d / 170.0f);
                    int r = Math.clamp(Math.round(30 + 185 * glow), 0, 255);
                    int g = Math.clamp(Math.round(24 + 140 * glow), 0, 255);
                    int b = Math.clamp(Math.round(32 + 60 * glow), 0, 255);
                    rgb = (r << 16) | (g << 8) | b;
                }
                putPixel(rgba, BG_WIDTH, x, y, rgb, 255);
            }
        }
        return rgba;
    }

    private static byte[] renderPinboardBg() {
        byte[] rgba = new byte[BG_WIDTH * BG_HEIGHT * 4];
        for (int y = 0; y < BG_HEIGHT; y++) {
            for (int x = 0; x < BG_WIDTH; x++) {
                boolean frame = x < 16 || y < 16 || x >= BG_WIDTH - 16 || y >= BG_HEIGHT - 16;
                boolean card = (x > 60 && x < 190 && y > 60 && y < 150)
                        || (x > 250 && x < 390 && y > 60 && y < 150)
                        || (x > 450 && x < 580 && y > 60 && y < 150);
                boolean yarn = Math.abs(y - (105 + (x - 125) / 6)) < 2 && x > 125 && x < 515;
                int rgb = frame ? 0x3b2416 : yarn ? 0xd93838 : card ? 0xe8dec8
                        : (((x * 13 + y * 7) % 17 == 0) ? 0x8f6942 : 0x9e764d);
                putPixel(rgba, BG_WIDTH, x, y, rgb, 255);
            }
        }
        return rgba;
    }

    private static void writePortrait(Path file, int rgb) {
        byte[] rgba = new byte[SPRITE_SIZE * SPRITE_SIZE * 4];
        int cx = SPRITE_SIZE / 2;
        int cy = SPRITE_SIZE / 2;
        int r = SPRITE_SIZE / 2 - 4;
        for (int y = 0; y < SPRITE_SIZE; y++) {
            for (int x = 0; x < SPRITE_SIZE; x++) {
                int dx = x - cx;
                int dy = y - cy;
                if (dx * dx + dy * dy <= r * r) {
                    putPixel(rgba, SPRITE_SIZE, x, y, dy < 0 ? 0xf2d6c0 : rgb, 255);
                }
            }
        }
        TextureManager.writePng(file, SPRITE_SIZE, SPRITE_SIZE, rgba);
    }

    private static byte[] renderDialogFrame(int w, int h) {
        byte[] rgba = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean border = x < 2 || y < 2 || x >= w - 2 || y >= h - 2;
                putPixel(rgba, w, x, y, border ? 0xd29922 : 0x161420, border ? 245 : 225);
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

    private static void defineCase(EvidenceBoardGraph board) {
        for (int i = 0; i < SUSPECTS.size(); i++) {
            board.addStatement(SUSPECTS.get(i), "refuted_" + SUSPECTS.get(i),
                    new Claim(SUSPECTS.get(i), "location", ALIBIS.get(i), FROM, TO));
        }
        for (int i = 0; i < EVIDENCE_COUNT; i++) {
            board.addEvidence("clue" + i, evidenceClaim(i));
        }
    }

    private static Claim evidenceClaim(int index) {
        return switch (index) {
            case 0 -> new Claim("gardener", "location", "garden", FROM, TO);
            case 1 -> new Claim("cook", "location", "kitchen", FROM, TO);
            case 2 -> new Claim(CULPRIT, "location", "library", FROM, TO);
            default -> new Claim(SUSPECTS.get(index % SUSPECTS.size()), "item", "item" + index, FROM, TO);
        };
    }
}
