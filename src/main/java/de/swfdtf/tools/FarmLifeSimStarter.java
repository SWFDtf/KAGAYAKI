package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.gameplay.FarmSimClock;
import de.swfdtf.gameplay.FarmingTickSubsystem;
import de.swfdtf.gameplay.Wallet;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.state.StateStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Spielkern und Vorlagen-Generator des Starter-Templates {@code FARMING_LIFE_SIM} ({@code #3040}): ein
 * Dorf-Grundstück mit 24 bewirtschaftbaren Bodenfeldern, drei Saatgutsorten, einer Gießkanne (Ausdauerkosten je Feld
 * über {@link FarmSimClock}), einer Versandkiste (Verkaufserlöse über {@link Wallet}) und zwei NPC-Tagesplänen.
 *
 * <p>Die Pflanzen-Zeiten stammen aus {@link FarmingTickSubsystem#CROPS}, die Wachstums- und Gießlogik aus
 * {@link FarmSimClock}; Verkaufserlöse laufen über {@link Wallet}.</p>
 */
public final class FarmLifeSimStarter {

    /** Anzahl bewirtschaftbarer Bodenfelder. */
    public static final int PLOT_COUNT = 24;

    /** Währung der Verkaufserlöse. */
    public static final String CURRENCY = "gold";

    /** Verkaufspreis je Ernte-Einheit der drei Saatgutsorten. */
    public static final Map<String, Long> SELL_PRICES = Map.of("turnip", 5L, "potato", 8L, "pumpkin", 20L);

    /** Höchstzahl an Gießvorgängen je Tag (Ausdauer geteilt durch Gießkosten). */
    public static final int MAX_WATERINGS_PER_DAY = FarmSimClock.MAX_STAMINA / FarmSimClock.WATER_COST;

    private static final int BG_WIDTH = 640;
    private static final int BG_HEIGHT = 360;
    private static final int SPRITE_SIZE = 64;
    private static final int AUDIO_RATE = 22_050;

    /**
     * Tagesplaneintrag eines Dorf-NPCs für ein {@link FarmSimClock.DayPart}-Segment.
     *
     * @param npcId       technische NPC-ID
     * @param displayName Anzeigename
     * @param dayPart     Tageszeit-Segment
     * @param location    Aufenthaltsort im Dorf
     * @param activity    Tätigkeit in diesem Zeitfenster
     */
    public record NpcScheduleEntry(
            String npcId,
            String displayName,
            FarmSimClock.DayPart dayPart,
            String location,
            String activity
    ) {
    }

    private static final Map<String, List<NpcScheduleEntry>> NPC_SCHEDULES = Map.of(
            "mira", List.of(
                    new NpcScheduleEntry("mira", "Händlerin Mira", FarmSimClock.DayPart.MORNING,
                            "Marktplatz", "Saatgut-Stand öffnen"),
                    new NpcScheduleEntry("mira", "Händlerin Mira", FarmSimClock.DayPart.DAY,
                            "Dorfplatz", "Handel mit Dorfbewohnern"),
                    new NpcScheduleEntry("mira", "Händlerin Mira", FarmSimClock.DayPart.EVENING,
                            "Versandsteg", "Versandkisten abholen"),
                    new NpcScheduleEntry("mira", "Händlerin Mira", FarmSimClock.DayPart.NIGHT,
                            "Haus Ost", "Buchhaltung schließen")),
            "tomas", List.of(
                    new NpcScheduleEntry("tomas", "Schmied Tomas", FarmSimClock.DayPart.MORNING,
                            "Schmiede", "Gießkannen warten"),
                    new NpcScheduleEntry("tomas", "Schmied Tomas", FarmSimClock.DayPart.DAY,
                            "Feldweg", "Werkzeug ausliefern"),
                    new NpcScheduleEntry("tomas", "Schmied Tomas", FarmSimClock.DayPart.EVENING,
                            "Taverne", "Feierabend im Dorf"),
                    new NpcScheduleEntry("tomas", "Schmied Tomas", FarmSimClock.DayPart.NIGHT,
                            "Haus West", "Nachtruhe")));

    /**
     * Schrittweise spielbare Sitzung des Farming-Templates für {@code @->{ ... }<<}-Skriptblöcke mit
     * Save/Load-sicherem Aktionsprotokoll im {@link StateStore} ({@code #3040}).
     */
    public static final class Session {

        /** Anzahl Felder, die täglich gegossen werden ({@value #MAX_WATERINGS_PER_DAY}). */
        public static final int WATERED_PLOTS = MAX_WATERINGS_PER_DAY;
        /** Anzahl Rüben-Felder in der Standard-Bepflanzung (Reifezeit 3 Tage). */
        public static final int TURNIP_PLOTS = 10;
        /** Anzahl gegossener Kartoffel-Felder (Reifezeit 4 Tage). */
        public static final int POTATO_WATERED_PLOTS = 8;
        /** Anzahl gegossener Kürbis-Felder (Reifezeit 6 Tage). */
        public static final int PUMPKIN_PLOTS = 2;

        private final FarmLifeSimStarter farm = new FarmLifeSimStarter();
        private final List<String> ops = new ArrayList<>();
        private int lastHarvested;
        private long lastShippedRevenue;

        /**
         * Stellt eine Sitzung aus dem {@link StateStore} wieder her oder beginnt eine leere Sitzung.
         *
         * @param state Spielzustand
         * @return wiederhergestellte oder neue Sitzung
         */
        public static Session fromState(StateStore state) {
            Session session = new Session();
            String encoded = state.getString("farm_ops", "");
            if (encoded == null || encoded.isBlank()) {
                return session;
            }
            for (String token : encoded.split(",")) {
                if (!token.isBlank()) {
                    session.applyToken(token);
                }
            }
            return session;
        }

        /** Erzeugt eine neue Hof-Sitzung an Tag 1. */
        public Session() {
        }

        /**
         * Bepflanzt alle 24 Felder mit den drei Saatgutsorten ({@code turnip}, {@code potato}, {@code pumpkin}); die
         * Felder 20 bis 23 dienen als ungegossene Kontrollgruppe.
         */
        public void plantStarterPlotLayout() {
            applyToken("P");
        }

        /**
         * Gießt die 20 bewirtschafteten Felder mit der Gießkanne (verbraucht die Tagesausdauer).
         */
        public void waterManagedPlots() {
            applyToken("W");
        }

        /**
         * Schaltet das Tageszeit-Segment eine Stufe weiter und aktualisiert damit die NPC-Tagespläne.
         */
        public void advanceDayPart() {
            applyToken("A");
        }

        /**
         * Beendet den Spieltag über {@link FarmLifeSimStarter#endDay()}.
         */
        public void endDay() {
            applyToken("D");
        }

        /**
         * Erntet alle reifen Felder in die Versandkiste und verkauft deren Inhalt für Gold.
         */
        public void harvestAndShip() {
            applyToken("H");
        }

        /**
         * Liefert die Anzahl der reifen Felder innerhalb der gegossenen Felder {@code 0..19}.
         *
         * @return reife gegossene Felder
         */
        public int ripeWateredCount() {
            int count = 0;
            for (int plot = 0; plot < WATERED_PLOTS; plot++) {
                if (farm.isRipe(plot)) {
                    count++;
                }
            }
            return count;
        }

        /**
         * Liefert die Anzahl der reifen Felder innerhalb der ungegossenen Kontrollfelder {@code 20..23}.
         *
         * @return reife ungegossene Felder
         */
        public int ripeUnwateredCount() {
            int count = 0;
            for (int plot = WATERED_PLOTS; plot < PLOT_COUNT; plot++) {
                if (farm.isRipe(plot)) {
                    count++;
                }
            }
            return count;
        }

        /**
         * Überträgt den gesamten Hofzustand samt NPC-Standorten in den {@link StateStore} und positioniert Sprites.
         *
         * @param state Spielzustand
         * @param scene Bühnencontroller (optional {@code null})
         */
        public void syncToStage(StateStore state, SceneController scene) {
            NpcScheduleEntry mira = farm.currentNpcSchedule("mira");
            NpcScheduleEntry tomas = farm.currentNpcSchedule("tomas");
            state.set("plot_count", PLOT_COUNT);
            state.set("crop_varieties", FarmingTickSubsystem.CROPS.size());
            state.set("farm_day", farm.day());
            state.set("completed_days", farm.completedDays());
            state.set("day_part", farm.dayPart().name());
            state.set("farm_stamina", farm.stamina());
            state.set("ripe_count", ripeWateredCount());
            state.set("unwatered_ripe_count", ripeUnwateredCount());
            state.set("harvested_count", lastHarvested);
            state.set("shipped_revenue", lastShippedRevenue);
            state.set("gold_balance", farm.balance());
            state.set("mira_location", mira.location());
            state.set("mira_activity", mira.activity());
            state.set("tomas_location", tomas.location());
            state.set("tomas_activity", tomas.activity());
            state.set("farm_ops", String.join(",", ops));
            if (scene == null) {
                return;
            }
            int ordinal = farm.dayPart().ordinal();
            scene.moveSprite("npc_mira", 1320.0f + ordinal * 95.0f, 340.0f + ordinal * 60.0f);
            scene.moveSprite("npc_tomas", 420.0f + ordinal * 90.0f, 340.0f + ordinal * 60.0f);
        }

        /**
         * Liefert den zugrunde liegenden Hof-Spielkern.
         *
         * @return Hof-Spielkern
         */
        public FarmLifeSimStarter farm() {
            return farm;
        }

        /**
         * Liefert die zuletzt geerntete Feldzahl.
         *
         * @return geerntete Felder
         */
        public int lastHarvested() {
            return lastHarvested;
        }

        /**
         * Liefert den zuletzt erzielten Versandkisten-Erlös.
         *
         * @return Erlös in Gold
         */
        public long lastShippedRevenue() {
            return lastShippedRevenue;
        }

        private void applyToken(String token) {
            ops.add(token);
            switch (token) {
                case "P" -> {
                    for (int i = 0; i < TURNIP_PLOTS; i++) {
                        farm.plant(i, "turnip");
                    }
                    int potatoEnd = TURNIP_PLOTS + POTATO_WATERED_PLOTS;
                    for (int i = TURNIP_PLOTS; i < potatoEnd; i++) {
                        farm.plant(i, "potato");
                    }
                    for (int i = potatoEnd; i < WATERED_PLOTS; i++) {
                        farm.plant(i, "pumpkin");
                    }
                    for (int i = WATERED_PLOTS; i < PLOT_COUNT; i++) {
                        farm.plant(i, "potato");
                    }
                }
                case "W" -> {
                    for (int i = 0; i < WATERED_PLOTS; i++) {
                        farm.water(i);
                    }
                }
                case "A" -> farm.advanceDayPart();
                case "D" -> farm.endDay();
                case "H" -> {
                    lastHarvested += farm.harvestRipe();
                    lastShippedRevenue += farm.shipBox();
                }
                default -> {
                    // Unbekanntes Token ignorieren
                }
            }
        }
    }

    private final FarmSimClock clock;
    private final Wallet wallet = new Wallet();
    private final String[] seeds = new String[PLOT_COUNT];
    private final boolean[] harvested = new boolean[PLOT_COUNT];
    private final List<String> shippingBox = new ArrayList<>();
    private int completedDays;

    /** Erzeugt ein Grundstück am ersten Tag ohne Regen. */
    public FarmLifeSimStarter() {
        this.clock = new FarmSimClock(PLOT_COUNT, day -> false);
    }

    /**
     * Liefert die IDs der beiden Dorf-NPCs mit Tagesplan.
     *
     * @return NPC-IDs ({@code mira}, {@code tomas})
     */
    public static List<String> npcIds() {
        return List.of("mira", "tomas");
    }

    /**
     * Liefert den vollständigen Tagesplan eines Dorf-NPCs über alle vier Tageszeiten.
     *
     * @param npcId NPC-ID ({@code "mira"} oder {@code "tomas"})
     * @return Tagesplaneinträge von Morgen bis Nacht
     * @throws IllegalArgumentException bei unbekannter NPC-ID
     */
    public static List<NpcScheduleEntry> npcSchedule(String npcId) {
        Objects.requireNonNull(npcId, "npcId");
        List<NpcScheduleEntry> entries = NPC_SCHEDULES.get(npcId);
        if (entries == null) {
            throw new IllegalArgumentException("unbekannter NPC: " + npcId);
        }
        return entries;
    }

    /**
     * Liefert den aktuellen Tagesplaneintrag eines NPCs für das laufende {@link #dayPart()}-Segment.
     *
     * @param npcId NPC-ID
     * @return aktueller Tagesplaneintrag
     */
    public NpcScheduleEntry currentNpcSchedule(String npcId) {
        FarmSimClock.DayPart current = clock.dayPart();
        for (NpcScheduleEntry entry : npcSchedule(npcId)) {
            if (entry.dayPart() == current) {
                return entry;
            }
        }
        return npcSchedule(npcId).get(0);
    }

    /**
     * Liefert den aktuellen Aufenthaltsort eines NPCs.
     *
     * @param npcId NPC-ID
     * @return Ortsname
     */
    public String npcLocation(String npcId) {
        return currentNpcSchedule(npcId).location();
    }

    /**
     * Pflanzt eine Saatgutsorte auf einem leeren Feld.
     *
     * @param plot Feldindex ({@code 0..23})
     * @param seed Saatgutsorte aus {@link FarmingTickSubsystem#CROPS}
     * @return {@code true}, wenn gepflanzt
     * @throws IllegalArgumentException bei unbekannter Saatgutsorte oder ungültigem Feld
     */
    public boolean plant(int plot, String seed) {
        Objects.requireNonNull(seed, "seed");
        Integer ripeAfterDays = FarmingTickSubsystem.CROPS.get(seed);
        if (ripeAfterDays == null) {
            throw new IllegalArgumentException("unbekannte Saatgutsorte: " + seed);
        }
        if (!clock.plant(plot, ripeAfterDays)) {
            return false;
        }
        seeds[plot] = seed;
        return true;
    }

    /**
     * Gießt ein bepflanztes Feld mit der Gießkanne für den laufenden Tag.
     *
     * @param plot Feldindex
     * @return {@code true}, wenn bewässert
     */
    public boolean water(int plot) {
        return clock.water(plot);
    }

    /**
     * Schaltet das Tageszeit-Segment eine Stufe weiter ({@code MORNING -> DAY -> EVENING -> NIGHT}).
     *
     * @return neues Segment
     */
    public FarmSimClock.DayPart advanceDayPart() {
        return clock.advanceSegment();
    }

    /**
     * Liefert das aktuelle Tageszeit-Segment.
     *
     * @return Tageszeit-Segment
     */
    public FarmSimClock.DayPart dayPart() {
        return clock.dayPart();
    }

    /**
     * Liefert die verbleibende Tagesausdauer der Gießkanne.
     *
     * @return Ausdauer
     */
    public int stamina() {
        return clock.stamina();
    }

    /** Beendet den Tag: Wachstum und Verdunstung laufen, der nächste Tag beginnt mit voller Ausdauer. */
    public void endDay() {
        clock.sleepNextDay();
        completedDays++;
    }

    /**
     * Erntet alle reifen, noch nicht geernteten Felder in die Versandkiste.
     *
     * @return Anzahl der neu geernteten Felder
     */
    public int harvestRipe() {
        int count = 0;
        for (int plot = 0; plot < PLOT_COUNT; plot++) {
            if (!harvested[plot] && clock.isRipe(plot)) {
                harvested[plot] = true;
                shippingBox.add(seeds[plot]);
                count++;
            }
        }
        return count;
    }

    /**
     * Liefert die Anzahl der aktuell in der Versandkiste liegenden Ernten.
     *
     * @return Inhalt der Versandkiste
     */
    public int shippingBoxCount() {
        return shippingBox.size();
    }

    /**
     * Verkauft den Inhalt der Versandkiste zu {@link #SELL_PRICES} und leert sie.
     *
     * @return erzielter Erlös in {@link #CURRENCY}
     */
    public long shipBox() {
        long revenue = 0;
        for (String crop : shippingBox) {
            revenue += SELL_PRICES.get(crop);
        }
        wallet.credit(CURRENCY, revenue);
        shippingBox.clear();
        return revenue;
    }

    /**
     * Liefert den aktuellen Spieltag (ab 1).
     *
     * @return Spieltag
     */
    public int day() {
        return clock.day();
    }

    /**
     * Liefert die Anzahl abgeschlossener Tage.
     *
     * @return beendete Tage
     */
    public int completedDays() {
        return completedDays;
    }

    /**
     * Liefert, ob ein Feld reif ist.
     *
     * @param plot Feldindex
     * @return {@code true}, wenn reif
     */
    public boolean isRipe(int plot) {
        return clock.isRipe(plot);
    }

    /**
     * Liefert den Wachstumsstand eines Feldes.
     *
     * @param plot Feldindex
     * @return Wachstumsstufe
     */
    public int growth(int plot) {
        return clock.growth(plot);
    }

    /**
     * Liefert das Goldguthaben.
     *
     * @return Guthaben in {@link #CURRENCY}
     */
    public long balance() {
        return wallet.balance(CURRENCY);
    }

    /**
     * Schreibt Skripte, HUD-/Tagesplan-Screens, englische Übersetzung und prozedurale Assets für
     * {@code FARMING_LIFE_SIM}.
     *
     * @param root  Projektwurzel
     * @param title Projekttitel
     * @throws IOException bei Schreibfehlern
     */
    static void write(Path root, String title) throws IOException {
        writeUtf8(root.resolve("main.vjava"), mainScript());
        writeUtf8(root.resolve("ui/screens.vjava"), screensScript(title.replace("\"", "'")));
        writeUtf8(root.resolve("tl/english/translations.vjava"), englishScript());
        TextureManager.writePng(root.resolve("assets/images/bg/bg_farm.png"),
                BG_WIDTH, BG_HEIGHT, renderFarmBg());
        TextureManager.writePng(root.resolve("assets/images/ui/dialog_frame.png"),
                256, 96, renderDialogFrame(256, 96));
        writeCircleSprite(root.resolve("assets/images/sprites/farmer.png"), 0x3fb950, 0xf2cc60);
        writeCircleSprite(root.resolve("assets/images/sprites/npc_mira.png"), 0xf0883e, 0xffe4b5);
        writeCircleSprite(root.resolve("assets/images/sprites/npc_tomas.png"), 0x58a6ff, 0xc9d1d9);
        writeBoxSprite(root.resolve("assets/images/sprites/shipping_box.png"), 0x8a5a3b, 0xd29922);
        writeBoxSprite(root.resolve("assets/images/sprites/watering_can.png"), 0x388bfd, 0xa5d6ff);
        writeTone(root.resolve("assets/audio/farm_theme.wav"), new double[] {261.63, 329.63, 392.0}, 1.2);
        writeTone(root.resolve("assets/audio/water_splash.wav"), new double[] {523.25, 659.25}, 0.18);
        writeTone(root.resolve("assets/audio/victory.wav"), new double[] {523.25, 659.25, 783.99}, 0.45);
    }

    private static String mainScript() {
        return """
                // Datei: main.vjava (FARMING_LIFE_SIM Starter-Template)
                :: Hof-Imports @->{
                    import de.swfdtf.tools.FarmLifeSimStarter;
                }<<

                define farmer = Character("Bäuerin Lina", color="#3fb950")
                define mira = Character("Händlerin Mira", color="#f0883e")
                define tomas = Character("Schmied Tomas", color="#58a6ff")

                default plot_count = 24
                default crop_varieties = 3
                default farm_day = 1
                default completed_days = 0
                default day_part = "MORNING"
                default farm_stamina = 100
                default ripe_count = 0
                default unwatered_ripe_count = 0
                default harvested_count = 0
                default shipped_revenue = 0
                default gold_balance = 0
                default mira_location = "Marktplatz"
                default mira_activity = "Saatgut-Stand öffnen"
                default tomas_location = "Schmiede"
                default tomas_activity = "Gießkannen warten"
                default farm_ops = ""
                default seasons_completed = 0
                default last_completed_days = 0
                default last_harvested_count = 0
                default last_unwatered_ripe = 0
                default last_gold_earned = 0
                default npc_visits = 0

                image bg_farm = "assets/images/bg/bg_farm.png"
                image farmer = "assets/images/sprites/farmer.png"
                image npc_mira = "assets/images/sprites/npc_mira.png"
                image npc_tomas = "assets/images/sprites/npc_tomas.png"
                image shipping_box = "assets/images/sprites/shipping_box.png"
                image watering_can = "assets/images/sprites/watering_can.png"

                label start:
                    scene bg_farm with dissolve(0.3)
                    play music "assets/audio/farm_theme.wav" loop
                    show farmer
                    scale farmer 0.12
                    move farmer to 960 660
                    show npc_mira
                    scale npc_mira 0.11
                    show npc_tomas
                    scale npc_tomas 0.11
                    show shipping_box
                    scale shipping_box 0.12
                    move shipping_box to 1640 720
                    show watering_can
                    scale watering_can 0.10
                    move watering_can to 280 720
                    :: 24 Bodenfelder mit 3 Saatgutsorten (Rübe, Kartoffel, Kürbis) bepflanzen @->{
                        FarmLifeSimStarter.Session session = new FarmLifeSimStarter.Session();
                        session.plantStarterPlotLayout();
                        session.syncToStage(state, scene);
                    }<<
                    farmer "Hof bereit: [plot_count] Felder mit [crop_varieties] Saatgutsorten, Gießkanne und Kiste."
                    jump farm_day_loop

                label farm_day_loop:
                    if completed_days >= 5:
                        jump harvest_and_ship
                    menu:
                        "20 Felder mit Gießkanne gießen und Tag beenden" -> jump work_and_sleep
                        "Felder gießen, Mira & Tomas nach Tagesplan besuchen und schlafen" -> jump work_visit_and_sleep

                label work_and_sleep:
                    :: 20 Felder gießen, Tagessegmente durchlaufen und nächsten Tag starten @->{
                        FarmLifeSimStarter.Session session = FarmLifeSimStarter.Session.fromState(state);
                        session.waterManagedPlots();
                        session.advanceDayPart();
                        session.advanceDayPart();
                        session.endDay();
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/water_splash.wav"
                    farmer "Tag [farm_day] ([day_part]): 20 Felder gegossen, \
                Reif=[ripe_count], Mira am [mira_location]."
                    jump farm_day_loop

                label work_visit_and_sleep:
                    :: Gießen und Mittags-Tagesplan der beiden Dorf-NPCs prüfen @->{
                        FarmLifeSimStarter.Session session = FarmLifeSimStarter.Session.fromState(state);
                        session.waterManagedPlots();
                        session.advanceDayPart();
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/water_splash.wav"
                    mira "Am [mira_location]: [mira_activity]. Deine Versandkiste nehme ich am Abend mit!"
                    tomas "Am [tomas_location]: [tomas_activity]. Deine Gießkanne hält alle 20 Beete durch."
                    :: Abend-Segment der NPCs und Tageswechsel zum nächsten Morgen @->{
                        FarmLifeSimStarter.Session session = FarmLifeSimStarter.Session.fromState(state);
                        session.advanceDayPart();
                        session.endDay();
                        session.syncToStage(state, scene);
                    }<<
                    $ npc_visits = npc_visits + 1
                    jump farm_day_loop

                label harvest_and_ship:
                    :: Reife Pflanzen in die Versandkiste ernten und Erlös in Gold gutschreiben @->{
                        FarmLifeSimStarter.Session session = FarmLifeSimStarter.Session.fromState(state);
                        session.harvestAndShip();
                        session.syncToStage(state, scene);
                    }<<
                    $ seasons_completed = seasons_completed + 1
                    $ last_completed_days = completed_days
                    $ last_harvested_count = harvested_count
                    $ last_unwatered_ripe = unwatered_ripe_count
                    $ last_gold_earned = gold_balance
                    play sound "assets/audio/victory.wav"
                    farmer "Nach [completed_days] Tagen: [harvested_count] Pflanzen geerntet, [gold_balance] Gold!"
                    stop music fadeout 0.8
                    return
                """;
    }

    private static String screensScript(String title) {
        return """
                // Datei: ui/screens.vjava (FARMING_LIFE_SIM)
                screen farm_hud():
                    zorder 50
                    key "n" action "ShowMenu(\\"npc_schedule_screen\\")"
                    frame:
                        xalign 0.02
                        yalign 0.02
                        background "assets/images/ui/dialog_frame.png"
                        vbox:
                            spacing 6
                            text "%s - Tag [farm_day] ([day_part])" size 20
                            text "Ausdauer: [farm_stamina] | Reif: [ripe_count]/[plot_count]" size 16
                            text "Gold: [gold_balance] | Mira: [mira_location] | Tomas: [tomas_location]" size 15
                            textbutton "NPC-Tagespläne (N)" action "ShowMenu(\\"npc_schedule_screen\\")"

                screen npc_schedule_screen():
                    modal true
                    zorder 420
                    frame:
                        xalign 0.5
                        yalign 0.5
                        background "assets/images/ui/dialog_frame.png"
                        vbox:
                            spacing 8
                            text "Dorf-Tagespläne (2 NPCs)" size 26
                            text "Mira: Marktplatz -> Dorfplatz -> Versandsteg -> Haus Ost" size 16
                            text "Tomas: Schmiede -> Feldweg -> Taverne -> Haus West" size 16
                            text "Aktuell ([day_part]): Mira @ [mira_location], Tomas @ [tomas_location]" size 17
                            textbutton "Schließen" action "Hide(\\"npc_schedule_screen\\")"
                """.formatted(title);
    }

    private static String englishScript() {
        return """
                // Datei: tl/english/translations.vjava (FARMING_LIFE_SIM)
                translate english strings:
                    old "Hof bereit: [plot_count] Felder mit [crop_varieties] Saatgutsorten, Gießkanne und Kiste."
                    new "Farm ready: [plot_count] plots with [crop_varieties] seed types, watering can, and bin."
                    old "Tag [farm_day] ([day_part]): 20 Felder gegossen, Reif=[ripe_count], Mira am [mira_location]."
                    new "Day [farm_day] ([day_part]): 20 plots watered, ripe=[ripe_count], Mira at [mira_location]."
                    old "Am [mira_location]: [mira_activity]. Deine Versandkiste nehme ich am Abend mit!"
                    new "At [mira_location]: [mira_activity]. I will collect your shipping box this evening!"
                    old "Am [tomas_location]: [tomas_activity]. Deine Gießkanne hält alle 20 Beete durch."
                    new "At [tomas_location]: [tomas_activity]. Your watering can easily handles 20 plots."
                    old "Nach [completed_days] Tagen: [harvested_count] Pflanzen geerntet, [gold_balance] Gold!"
                    new "After [completed_days] days: [harvested_count] crops harvested, [gold_balance] gold!"
                """;
    }

    private static byte[] renderFarmBg() {
        byte[] rgba = new byte[BG_WIDTH * BG_HEIGHT * 4];
        int gridLeft = 110;
        int gridTop = 128;
        int cellW = 70;
        int cellH = 44;
        for (int y = 0; y < BG_HEIGHT; y++) {
            for (int x = 0; x < BG_WIDTH; x++) {
                int rgb;
                if (y < 92) {
                    float t = y / 92.0f;
                    int r = Math.clamp(Math.round(74 + 48 * t), 0, 255);
                    int g = Math.clamp(Math.round(138 + 56 * t), 0, 255);
                    int b = Math.clamp(Math.round(212 + 28 * t), 0, 255);
                    rgb = (r << 16) | (g << 8) | b;
                } else if (x >= gridLeft && x < gridLeft + 6 * cellW
                        && y >= gridTop && y < gridTop + 4 * cellH) {
                    int lx = (x - gridLeft) % cellW;
                    int ly = (y - gridTop) % cellH;
                    boolean gutter = lx < 5 || ly < 5;
                    boolean sprout = lx >= 26 && lx <= 42 && ly >= 16 && ly <= 28;
                    int col = (x - gridLeft) / cellW;
                    int row = (y - gridTop) / cellH;
                    int plot = row * 6 + col;
                    rgb = gutter ? 0x457d3b : sprout ? (plot < 10 ? 0x7ee787 : plot < 18 ? 0xd29922 : 0xf0883e)
                            : 0x6b472b;
                } else if (y >= 92 && y < 116) {
                    rgb = ((x / 18) & 1) == 0 ? 0xb89a66 : 0xa68958;
                } else {
                    rgb = ((x * 7 + y * 13) % 29 == 0) ? 0x3b7a36 : 0x4a8f46;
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

    private static void writeBoxSprite(Path file, int bodyRgb, int trimRgb) {
        byte[] rgba = new byte[SPRITE_SIZE * SPRITE_SIZE * 4];
        for (int y = 10; y < SPRITE_SIZE - 10; y++) {
            for (int x = 8; x < SPRITE_SIZE - 8; x++) {
                boolean border = x < 14 || x >= SPRITE_SIZE - 14 || y < 16 || y >= SPRITE_SIZE - 16;
                putPixel(rgba, SPRITE_SIZE, x, y, border ? trimRgb : bodyRgb, 255);
            }
        }
        TextureManager.writePng(file, SPRITE_SIZE, SPRITE_SIZE, rgba);
    }

    private static byte[] renderDialogFrame(int w, int h) {
        byte[] rgba = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean border = x < 2 || y < 2 || x >= w - 2 || y >= h - 2;
                putPixel(rgba, w, x, y, border ? 0x3fb950 : 0x121e18, border ? 245 : 225);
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
}
