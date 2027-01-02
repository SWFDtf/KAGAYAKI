package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.gameplay.TacticalGridSolver;
import de.swfdtf.gameplay.TacticalLineOfSight;
import de.swfdtf.gameplay.TacticalMoveHistory;
import de.swfdtf.gameplay.TacticalUtilityAi;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.state.StateStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Spielkern und Vorlagen-Generator für das Starter-Template {@code TURN_TACTICS} ({@code #3030}): rundenbasiertes
 * Taktikgefecht auf einem 12×12-Schlachtfeld mit drei Heldenklassen, Höhenstufen (Aufstieg höchstens eine Stufe),
 * Aktionspunkten und gegnerischer KI-Runde. Helden handeln in fester Reihenfolge, danach die Gegner; eine Runde ohne
 * verbrauchte Aktionspunkte gilt als Verklemmung.
 */
public final class TurnTacticsStarter {

    /** Kantenlänge des Schlachtfeldes. */
    public static final int SIZE = 12;
    /** Aktionspunkte je Einheit und Runde. */
    public static final int AP_PER_TURN = 3;
    /** Kosten eines Schritts. */
    public static final int MOVE_COST = 1;
    /** Kosten eines Angriffs. */
    public static final int ATTACK_COST = 2;
    /** Obergrenze der Runden; ein Sieg muss davor liegen. */
    public static final int MAX_ROUNDS = 11;

    private static final int BG_WIDTH = 640;
    private static final int BG_HEIGHT = 360;
    private static final int SPRITE_SIZE = 64;
    private static final int AUDIO_RATE = 22_050;

    /** Seite einer Einheit. */
    public enum Side {
        /** Spielerseite. */
        HERO,
        /** Gegnerseite. */
        ENEMY
    }

    /**
     * Heldenklasse mit Basiswerten.
     */
    public enum HeroClass {
        /** Nahkämpfer mit hoher Lebensenergie. */
        KNIGHT(14, 5, 1, 3),
        /** Fernkämpfer mit großer Reichweite. */
        ARCHER(9, 4, 3, 3),
        /** Magier mit hohem Schaden auf kurze Distanz. */
        MAGE(8, 6, 2, 2);

        private final int hp;
        private final int attack;
        private final int range;
        private final int move;

        HeroClass(int hp, int attack, int range, int move) {
            this.hp = hp;
            this.attack = attack;
            this.range = range;
            this.move = move;
        }

        /**
         * Liefert die Lebenspunkte.
         *
         * @return Lebenspunkte
         */
        public int hp() {
            return hp;
        }

        /**
         * Liefert den Angriffswert.
         *
         * @return Schaden je Angriff
         */
        public int attack() {
            return attack;
        }

        /**
         * Liefert die Angriffsreichweite in Feldern.
         *
         * @return Reichweite
         */
        public int range() {
            return range;
        }

        /**
         * Liefert die Schritte je Runde (Bewegung).
         *
         * @return Bewegungsweite
         */
        public int move() {
            return move;
        }
    }

    /**
     * Ergebnis eines Gefechts.
     *
     * @param rounds        gespielte Runden
     * @param winner        Siegerseite oder {@code null}, wenn kein Sieg erreicht wurde
     * @param heroesAlive   überlebende Helden
     * @param enemiesAlive  überlebende Gegner
     * @param deadlock      {@code true}, wenn eine Runde ohne verbrauchte Aktionspunkte verstrich
     */
    public record Battle(int rounds, Side winner, int heroesAlive, int enemiesAlive, boolean deadlock) {
    }

    /**
     * Schrittweise spielbare Sitzung des 12×12-Taktikgefechts für {@code @->{ ... }<<}-Skriptblöcke und
     * interaktive Züge ({@code #3030}, {@code #3055}, {@code #3056}, {@code #3057}).
     */
    public static final class Session {

        private final List<Unit> units = new ArrayList<>();
        private final TacticalGridSolver solver = createGridSolver();
        private final TacticalLineOfSight lineOfSight = createLineOfSight();
        private final TacticalMoveHistory moveHistory = new TacticalMoveHistory();
        private final TacticalUtilityAi utilityAi = new TacticalUtilityAi();
        private int round;
        private boolean deadlock;
        private int lastRoundApSpent;
        private int activeHeroAp = AP_PER_TURN;

        /**
         * Stellt eine Sitzung aus dem im {@link StateStore} gespeicherten Zustand wieder her oder startet eine neue
         * Tutorial-Schlacht, falls noch kein Zustand vorhanden ist.
         *
         * @param state Spielzustand
         * @return wiederhergestellte oder neue Sitzung
         */
        public static Session fromState(StateStore state) {
            String encoded = state.getString("tactics_state", "");
            if (encoded == null || encoded.isBlank()) {
                return new Session();
            }
            String[] parts = encoded.split(";", -1);
            if (parts.length < 4) {
                return new Session();
            }
            Session session = new Session(true);
            session.round = Integer.parseInt(parts[0]);
            session.deadlock = "1".equals(parts[1]);
            session.lastRoundApSpent = Integer.parseInt(parts[2]);
            if (!parts[3].isBlank()) {
                for (String token : parts[3].split(",")) {
                    String[] fields = token.split(":");
                    if (fields.length == 4) {
                        session.units.add(unitFromFields(
                                fields[0],
                                Integer.parseInt(fields[1]),
                                Integer.parseInt(fields[2]),
                                Integer.parseInt(fields[3])));
                    }
                }
            }
            session.syncSolverEnemies();
            return session;
        }

        private Session(boolean empty) {
            if (!empty) {
                initDefaultUnits();
            }
        }

        /** Erzeugt eine neue Tutorial-Schlacht auf dem 12×12-Feld. */
        public Session() {
            initDefaultUnits();
        }

        private void initDefaultUnits() {
            int row = 2;
            for (HeroClass heroClass : HeroClass.values()) {
                units.add(new Unit(heroClass.name(), Side.HERO, heroClass.hp(), heroClass.attack(),
                        heroClass.range(), heroClass.move(), 0, row));
                row += 3;
            }
            int enemyIndex = 1;
            for (int y : new int[] {2, 5, 8}) {
                units.add(new Unit("ENEMY_" + enemyIndex++, Side.ENEMY, 6, 3, 1, 3, SIZE - 1, y));
            }
            syncSolverEnemies();
        }

        private static Unit unitFromFields(String id, int hp, int x, int y) {
            for (HeroClass hc : HeroClass.values()) {
                if (hc.name().equals(id)) {
                    return new Unit(id, Side.HERO, hp, hc.attack(), hc.range(), hc.move(), x, y);
                }
            }
            return new Unit(id, Side.ENEMY, hp, 3, 1, 3, x, y);
        }

        /**
         * Führt eine vollständige Runde (Heldenzug nach Zugreihenfolge, anschließend Gegner-KI per
         * {@link TacticalUtilityAi} und {@link TacticalLineOfSight}) aus.
         *
         * @param focus Reihenfolge-Fokus ({@code "BALANCED"}, {@code "KNIGHT_FOCUS"} oder {@code "RANGED_FOCUS"})
         * @return aktueller Gefechtsstand
         */
        public Battle playRound(String focus) {
            if (isFinished()) {
                return battle();
            }
            round++;
            moveHistory.beginTurn();
            activeHeroAp = AP_PER_TURN;
            int spent = 0;
            for (Unit hero : orderedHeroes(focus)) {
                if (units.contains(hero)) {
                    spent += takeHeroTurn(hero, units, lineOfSight);
                }
            }
            for (Unit enemy : List.copyOf(units)) {
                if (enemy.side == Side.ENEMY && units.contains(enemy)) {
                    spent += takeEnemyTurnWithAi(enemy, units, lineOfSight, utilityAi, 3057L + round * 31L);
                }
            }
            syncSolverEnemies();
            lastRoundApSpent = spent;
            if (spent == 0 && !decided(units)) {
                deadlock = true;
            }
            return battle();
        }

        /**
         * Bewegt einen Helden um einen reinen Bewegungsschritt und zeichnet ihn im {@link TacticalMoveHistory}
         * zum möglichen Zurücknehmen vor einer Angriffsaktion auf ({@code #3055}).
         *
         * @param heroId  Helden-ID (z. B. {@code "KNIGHT"})
         * @param targetX Zielspalte ({@code 0..SIZE-1})
         * @param targetY Zielzeile ({@code 0..SIZE-1})
         * @return {@code true}, wenn die Bewegung ausgeführt wurde
         */
        public boolean moveHero(String heroId, int targetX, int targetY) {
            Unit hero = findUnit(heroId);
            if (hero == null || hero.side != Side.HERO || moveHistory.isLockedByAttack()) {
                return false;
            }
            if (targetX < 0 || targetY < 0 || targetX >= SIZE || targetY >= SIZE
                    || occupied(units, targetX, targetY)) {
                return false;
            }
            int dist = Math.abs(targetX - hero.x) + Math.abs(targetY - hero.y);
            int cost = dist * MOVE_COST;
            if (dist < 1 || dist > hero.move || cost > activeHeroAp) {
                return false;
            }
            TacticalMoveHistory.GridSnapshot before = TacticalMoveHistory.capture(solver);
            int prevX = hero.x;
            int prevY = hero.y;
            int prevAp = activeHeroAp;
            hero.x = targetX;
            hero.y = targetY;
            activeHeroAp -= cost;
            moveHistory.recordMove(hero.id, prevX, prevY, targetX, targetY, prevAp, activeHeroAp, before);
            return true;
        }

        /**
         * Nimmt den letzten reinen Bewegungszug über {@link TacticalMoveHistory} zurück und stellt Position,
         * AP und Kontrollzonen im {@link TacticalGridSolver} bitgenau wieder her ({@code #3055}).
         *
         * @return {@code true}, wenn ein Zug zurückgenommen wurde
         */
        public boolean undoLastHeroMove() {
            Optional<TacticalMoveHistory.UndoResult> undone = moveHistory.undo(solver);
            if (undone.isEmpty()) {
                return false;
            }
            TacticalMoveHistory.UndoResult res = undone.get();
            Unit hero = findUnit(res.unitId());
            if (hero != null) {
                hero.x = res.restoredX();
                hero.y = res.restoredY();
            }
            activeHeroAp = res.restoredAp();
            return true;
        }

        /**
         * Führt einen Heldenangriff mit Deckungs- und Flankenbewertung ({@link TacticalLineOfSight}) aus und
         * sperrt anschließend das Bewegungs-Undo für den laufenden Zug ({@code #3055}, {@code #3056}).
         *
         * @param heroId   angreifender Held
         * @param targetId angegriffener Gegner
         * @return verursachter Schaden oder {@code 0}, wenn der Angriff nicht möglich war
         */
        public int attackWithHero(String heroId, String targetId) {
            Unit hero = findUnit(heroId);
            Unit target = findUnit(targetId);
            if (hero == null || target == null || hero.side != Side.HERO || target.side != Side.ENEMY) {
                return 0;
            }
            if (activeHeroAp < ATTACK_COST || hero.distance(target) > hero.range) {
                return 0;
            }
            TacticalLineOfSight.ShotEvaluation shot = lineOfSight.evaluateShot(
                    new TacticalGridSolver.Cell(hero.x, hero.y),
                    new TacticalGridSolver.Cell(target.x, target.y),
                    TacticalLineOfSight.Facing.WEST,
                    hero.attack);
            if (!shot.lineOfSight()) {
                return 0;
            }
            activeHeroAp -= ATTACK_COST;
            moveHistory.lockOnAttack();
            target.hp -= shot.finalDamage();
            if (target.hp <= 0) {
                units.remove(target);
                syncSolverEnemies();
            }
            return shot.finalDamage();
        }

        /**
         * Liefert die verbleibenden Aktionspunkte des laufenden Heldenzugs.
         *
         * @return Aktionspunkte
         */
        public int activeHeroAp() {
            return activeHeroAp;
        }

        /**
         * Liefert die Bewegungshistorie der Sitzung.
         *
         * @return Undo-Historie
         */
        public TacticalMoveHistory moveHistory() {
            return moveHistory;
        }

        /**
         * Liefert die Deckungs- und Sichtlinienkarte des 12×12-Schlachtfelds.
         *
         * @return Sichtlinienkarte
         */
        public TacticalLineOfSight lineOfSight() {
            return lineOfSight;
        }

        /**
         * Liefert den Utility-AI-Zugplaner der Sitzung.
         *
         * @return Utility-AI
         */
        public TacticalUtilityAi utilityAi() {
            return utilityAi;
        }

        private Unit findUnit(String id) {
            for (Unit u : units) {
                if (u.id.equals(id)) {
                    return u;
                }
            }
            return null;
        }

        private void syncSolverEnemies() {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    boolean enemyHere = false;
                    for (Unit u : units) {
                        if (u.side == Side.ENEMY && u.x == x && u.y == y) {
                            enemyHere = true;
                            break;
                        }
                    }
                    solver.setEnemy(x, y, enemyHere);
                }
            }
        }

        /**
         * Überträgt den aktuellen Gefechtsstand in den {@link StateStore} und positioniert die Bühnen-Sprites.
         *
         * @param state Spielzustand
         * @param scene Bühnencontroller (optional {@code null})
         */
        public void syncToStage(StateStore state, SceneController scene) {
            Battle b = battle();
            state.set("grid_size", SIZE);
            state.set("tactics_round", b.rounds());
            state.set("active_phase", b.winner() == null && !b.deadlock() ? "HERO" : "END");
            state.set("active_ap", AP_PER_TURN);
            state.set("heroes_alive", b.heroesAlive());
            state.set("enemies_alive", b.enemiesAlive());
            state.set("battle_winner", b.winner() == null ? "NONE" : b.winner().name());
            state.set("battle_deadlock", b.deadlock());
            state.set("battle_status", b.rounds() == 0
                    ? "Aufstellung 12x12"
                    : "Runde " + b.rounds() + " (AP: " + lastRoundApSpent + ")");
            saveTo(state);
            if (scene == null) {
                return;
            }
            moveUnitSprite(scene, "hero_knight", "KNIGHT");
            moveUnitSprite(scene, "hero_archer", "ARCHER");
            moveUnitSprite(scene, "hero_mage", "MAGE");
            moveUnitSprite(scene, "enemy_1", "ENEMY_1");
            moveUnitSprite(scene, "enemy_2", "ENEMY_2");
            moveUnitSprite(scene, "enemy_3", "ENEMY_3");
        }

        /**
         * Prüft, ob das Gefecht entschieden, verklemmt oder an der Rundenobergrenze angekommen ist.
         *
         * @return {@code true}, wenn kein weiterer Zug möglich ist
         */
        public boolean isFinished() {
            return deadlock || decided(units) || round >= MAX_ROUNDS;
        }

        /**
         * Liefert den aktuellen Gefechtsstand.
         *
         * @return Gefechtsstand
         */
        public Battle battle() {
            int heroes = count(units, Side.HERO);
            int enemies = count(units, Side.ENEMY);
            Side winner = enemies == 0 && heroes > 0 ? Side.HERO : heroes == 0 && enemies > 0 ? Side.ENEMY : null;
            return new Battle(round, winner, heroes, enemies, deadlock);
        }

        /**
         * Liefert die zuletzt verbrauchten Aktionspunkte der abgeschlossenen Runde.
         *
         * @return verbrauchte Aktionspunkte
         */
        public int lastRoundApSpent() {
            return lastRoundApSpent;
        }

        /**
         * Liefert die Spalte einer Einheit auf dem 12×12-Raster oder {@code -1}, falls sie besiegt ist.
         *
         * @param id Einheiten-ID (z. B. {@code "KNIGHT"} oder {@code "ENEMY_1"})
         * @return Spalte {@code 0..11} oder {@code -1}
         */
        public int unitX(String id) {
            for (Unit u : units) {
                if (u.id.equals(id)) {
                    return u.x;
                }
            }
            return -1;
        }

        /**
         * Liefert die Zeile einer Einheit auf dem 12×12-Raster oder {@code -1}, falls sie besiegt ist.
         *
         * @param id Einheiten-ID
         * @return Zeile {@code 0..11} oder {@code -1}
         */
        public int unitY(String id) {
            for (Unit u : units) {
                if (u.id.equals(id)) {
                    return u.y;
                }
            }
            return -1;
        }

        /**
         * Liefert den zugrunde liegenden {@link TacticalGridSolver} des 12×12-Schlachtfelds.
         *
         * @return Pfadfindungs- und Reichweitensolver
         */
        public TacticalGridSolver solver() {
            return solver;
        }

        private void saveTo(StateStore state) {
            StringBuilder sb = new StringBuilder();
            sb.append(round).append(';').append(deadlock ? '1' : '0').append(';')
                    .append(lastRoundApSpent).append(';');
            for (int i = 0; i < units.size(); i++) {
                Unit u = units.get(i);
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(u.id).append(':').append(u.hp).append(':').append(u.x).append(':').append(u.y);
            }
            state.set("tactics_state", sb.toString());
        }

        private void moveUnitSprite(SceneController scene, String tag, String unitId) {
            int x = unitX(unitId);
            int y = unitY(unitId);
            if (x >= 0 && y >= 0) {
                scene.moveSprite(tag, 220.0f + x * 128.0f, 150.0f + y * 68.0f);
            } else {
                scene.hideSprite(tag, null);
            }
        }

        private List<Unit> orderedHeroes(String focus) {
            List<Unit> heroes = new ArrayList<>();
            for (Unit unit : units) {
                if (unit.side == Side.HERO) {
                    heroes.add(unit);
                }
            }
            if ("RANGED_FOCUS".equals(focus)) {
                heroes.sort((a, b) -> Integer.compare(b.range, a.range));
            } else if ("KNIGHT_FOCUS".equals(focus)) {
                heroes.sort((a, b) -> Integer.compare(a.range, b.range));
            }
            return heroes;
        }
    }

    /** Erzeugt den Spielkern. */
    public TurnTacticsStarter() {
    }

    /**
     * Liefert die Höhenstufe eines Feldes. Drei Bänder aus je vier Spalten, Stufen 0 bis 2.
     *
     * @param x Spalte ({@code 0..SIZE-1})
     * @return Höhenstufe
     */
    public static int height(int x) {
        return x / 4;
    }

    /**
     * Erzeugt einen {@link TacticalGridSolver} für das 12×12-Schlachtfeld mit Geländekosten nach Höhenstufe.
     *
     * @return konfigurierter Solver
     */
    public static TacticalGridSolver createGridSolver() {
        TacticalGridSolver solver = new TacticalGridSolver(SIZE, SIZE);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                solver.setTerrain(x, y, 1 + height(x));
            }
        }
        return solver;
    }

    /**
     * Erzeugt die Deckungs- und Sichtlinienkarte ({@link TacticalLineOfSight}) des 12×12-Schlachtfelds
     * mit symmetrischen Deckungsfeldern in der Spielfeldmitte ({@code #3056}).
     *
     * @return konfigurierte Deckungskarte
     */
    public static TacticalLineOfSight createLineOfSight() {
        TacticalLineOfSight los = new TacticalLineOfSight(SIZE, SIZE);
        los.setCover(5, 3, TacticalLineOfSight.CoverType.HALF);
        los.setCover(6, 7, TacticalLineOfSight.CoverType.HALF);
        return los;
    }

    /**
     * Spielt das Tutorial-Gefecht mit dem Bot-Taktikmodell bis zum Sieg, zur Verklemmung oder zur Rundenobergrenze.
     *
     * @return Ergebnis des Gefechts
     */
    public Battle playTutorial() {
        Session session = new Session();
        while (!session.isFinished()) {
            session.playRound("BALANCED");
        }
        return session.battle();
    }

    /**
     * Schreibt Skripte, UI-Screens, englische Übersetzung und prozedurale Assets für {@code TURN_TACTICS}.
     *
     * @param root  Projektwurzel
     * @param title Projekttitel
     * @throws IOException bei Schreibfehlern
     */
    static void write(Path root, String title) throws IOException {
        writeUtf8(root.resolve("main.vjava"), mainScript());
        writeUtf8(root.resolve("ui/screens.vjava"), screensScript(title.replace("\"", "'")));
        writeUtf8(root.resolve("tl/english/translations.vjava"), englishScript());
        TextureManager.writePng(root.resolve("assets/images/bg/bg_battlefield.png"),
                BG_WIDTH, BG_HEIGHT, renderBattlefieldBg());
        TextureManager.writePng(root.resolve("assets/images/ui/dialog_frame.png"),
                256, 96, renderDialogFrame(256, 96));
        writeUnitSprite(root.resolve("assets/images/sprites/hero_knight.png"), 0x58a6ff, 0xe6edf3);
        writeUnitSprite(root.resolve("assets/images/sprites/hero_archer.png"), 0x3fb950, 0xf2cc60);
        writeUnitSprite(root.resolve("assets/images/sprites/hero_mage.png"), 0xa371f7, 0x79c0ff);
        writeUnitSprite(root.resolve("assets/images/sprites/enemy_raider.png"), 0xf85149, 0x30363d);
        writeTone(root.resolve("assets/audio/tactics_theme.wav"), new double[] {196.0, 246.94, 293.66}, 1.2);
        writeTone(root.resolve("assets/audio/hit.wav"), new double[] {330.0}, 0.18);
        writeTone(root.resolve("assets/audio/victory.wav"), new double[] {523.25, 659.25, 783.99}, 0.45);
    }

    private static String mainScript() {
        return """
                // Datei: main.vjava (TURN_TACTICS Starter-Template)
                :: Taktik-Imports @->{
                    import de.swfdtf.tools.TurnTacticsStarter;
                }<<

                define commander = Character("Taktik-Leitung", color="#58a6ff")
                define knight = Character("Ritterin Alva", color="#79c0ff")
                define archer = Character("Schütze Corin", color="#7ee787")
                define mage = Character("Magierin Lyra", color="#d2a8ff")

                default grid_size = 12
                default tactics_round = 0
                default active_phase = "HERO"
                default active_ap = 3
                default heroes_alive = 3
                default enemies_alive = 3
                default battle_winner = "NONE"
                default battle_deadlock = false
                default battle_status = "Bereit"
                default tactics_state = ""
                default battles_won = 0
                default last_victory_rounds = 0

                image bg_battlefield = "assets/images/bg/bg_battlefield.png"
                image hero_knight = "assets/images/sprites/hero_knight.png"
                image hero_archer = "assets/images/sprites/hero_archer.png"
                image hero_mage = "assets/images/sprites/hero_mage.png"
                image enemy_1 = "assets/images/sprites/enemy_raider.png"
                image enemy_2 = "assets/images/sprites/enemy_raider.png"
                image enemy_3 = "assets/images/sprites/enemy_raider.png"

                label start:
                    scene bg_battlefield with dissolve(0.3)
                    play music "assets/audio/tactics_theme.wav" loop
                    show hero_knight
                    scale hero_knight 0.1
                    show hero_archer
                    scale hero_archer 0.1
                    show hero_mage
                    scale hero_mage 0.1
                    show enemy_1
                    scale enemy_1 0.1
                    show enemy_2
                    scale enemy_2 0.1
                    show enemy_3
                    scale enemy_3 0.1
                    :: 12x12-Schlachtfeld mit 3 Heldenklassen und Höhenstufen initialisieren @->{
                        TurnTacticsStarter.Session session = new TurnTacticsStarter.Session();
                        session.syncToStage(state, scene);
                    }<<
                    commander "12x12-Schlachtfeld bereit: 3 Heldenklassen, Höhenstufen 0 bis 2, je 3 AP."
                    jump battle_turn

                label battle_turn:
                    if battle_winner == "HERO":
                        jump battle_victory
                    elif battle_winner == "ENEMY" || battle_deadlock:
                        jump battle_defeat
                    menu:
                        "Taktikrunde ausführen (Ausgewogen + Gegner-KI)" -> jump round_balanced
                        "Ritterin Alva priorisieren (Nahkampf-Fokus)" -> jump round_knight
                        "Schütze und Magierin priorisieren (Fernkampf)" -> jump round_ranged

                label round_balanced:
                    :: Ausgewogene Taktikrunde mit Aktionspunkten und Gegner-KI @->{
                        TurnTacticsStarter.Session session = TurnTacticsStarter.Session.fromState(state);
                        session.playRound("BALANCED");
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/hit.wav"
                    knight "Runde [tactics_round]: Helden [heroes_alive], Gegner [enemies_alive]."
                    jump battle_turn

                label round_knight:
                    :: Nahkampf-Fokus-Runde mit Aktionspunkten und Gegner-KI @->{
                        TurnTacticsStarter.Session session = TurnTacticsStarter.Session.fromState(state);
                        session.playRound("KNIGHT_FOCUS");
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/hit.wav"
                    archer "Alva hält die Höhenlinie in Runde [tactics_round]. Gegner: [enemies_alive]."
                    jump battle_turn

                label round_ranged:
                    :: Fernkampf-Fokus-Runde mit Aktionspunkten und Gegner-KI @->{
                        TurnTacticsStarter.Session session = TurnTacticsStarter.Session.fromState(state);
                        session.playRound("RANGED_FOCUS");
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/hit.wav"
                    mage "Fernkampf und Magie in Runde [tactics_round]. Gegner: [enemies_alive]."
                    jump battle_turn

                label battle_victory:
                    $ battles_won = battles_won + 1
                    $ last_victory_rounds = tactics_round
                    play sound "assets/audio/victory.wav"
                    commander "Sieg auf dem [grid_size]x[grid_size]-Feld in Runde [tactics_round]!"
                    stop music fadeout 0.8
                    return

                label battle_defeat:
                    commander "Das Taktikgefecht endete ohne Sieg in Runde [tactics_round]."
                    stop music fadeout 0.8
                    return
                """;
    }

    private static String screensScript(String title) {
        return """
                // Datei: ui/screens.vjava (TURN_TACTICS)
                screen tactics_hud():
                    zorder 50
                    frame:
                        xalign 0.02
                        yalign 0.02
                        background "assets/images/ui/dialog_frame.png"
                        vbox:
                            spacing 6
                            text "%s" size 20
                            text "Runde: [tactics_round] | Phase: [active_phase] | AP: [active_ap]" size 16
                            text "Helden: [heroes_alive] | Gegner: [enemies_alive] | [battle_status]" size 15
                """.formatted(title);
    }

    private static String englishScript() {
        return """
                // Datei: tl/english/translations.vjava (TURN_TACTICS)
                translate english strings:
                    old "12x12-Schlachtfeld bereit: 3 Heldenklassen, Höhenstufen 0 bis 2, je 3 AP."
                    new "12x12 battlefield ready: 3 hero classes, elevation tiers 0 to 2, 3 AP each."
                    old "Runde [tactics_round]: Helden [heroes_alive], Gegner [enemies_alive]."
                    new "Round [tactics_round]: Heroes [heroes_alive], Enemies [enemies_alive]."
                    old "Alva hält die Höhenlinie in Runde [tactics_round]. Gegner: [enemies_alive]."
                    new "Alva holds the ridge in round [tactics_round]. Enemies: [enemies_alive]."
                    old "Fernkampf und Magie in Runde [tactics_round]. Gegner: [enemies_alive]."
                    new "Ranged and arcane fire in round [tactics_round]. Enemies: [enemies_alive]."
                    old "Sieg auf dem [grid_size]x[grid_size]-Feld in Runde [tactics_round]!"
                    new "Victory on the [grid_size]x[grid_size] grid in round [tactics_round]!"
                    old "Das Taktikgefecht endete ohne Sieg in Runde [tactics_round]."
                    new "The tactical battle ended without victory in round [tactics_round]."
                """;
    }

    private static byte[] renderBattlefieldBg() {
        byte[] rgba = new byte[BG_WIDTH * BG_HEIGHT * 4];
        int[] bandColors = {0x3d6b43, 0x8f7a49, 0x5c677d};
        int boardLeft = 40;
        int boardTop = 24;
        int cellW = 46;
        int cellH = 26;
        for (int y = 0; y < BG_HEIGHT; y++) {
            for (int x = 0; x < BG_WIDTH; x++) {
                int gx = (x - boardLeft) / cellW;
                int gy = (y - boardTop) / cellH;
                int rgb;
                if (x >= boardLeft && y >= boardTop && gx >= 0 && gx < SIZE && gy >= 0 && gy < SIZE) {
                    int lx = (x - boardLeft) % cellW;
                    int ly = (y - boardTop) % cellH;
                    int base = bandColors[height(gx)];
                    boolean border = lx == 0 || ly == 0;
                    boolean checker = ((gx + gy) & 1) == 0;
                    rgb = scaleRgb(base, border ? 0.65f : checker ? 1.0f : 0.90f);
                } else {
                    float t = y / (float) BG_HEIGHT;
                    int r = (int) (14 + 12 * t);
                    int g = (int) (20 + 18 * t);
                    int b = (int) (34 + 26 * t);
                    rgb = (r << 16) | (g << 8) | b;
                }
                putPixel(rgba, BG_WIDTH, x, y, rgb, 255);
            }
        }
        return rgba;
    }

    private static void writeUnitSprite(Path file, int fillRgb, int accentRgb) {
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
                    int rgb = d2 <= (r / 2) * (r / 2) ? accentRgb : fillRgb;
                    putPixel(rgba, SPRITE_SIZE, x, y, rgb, 255);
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
                putPixel(rgba, w, x, y, border ? 0x58a6ff : 0x101828, border ? 245 : 220);
            }
        }
        return rgba;
    }

    private static int scaleRgb(int rgb, float factor) {
        int r = Math.clamp(Math.round(((rgb >> 16) & 0xFF) * factor), 0, 255);
        int g = Math.clamp(Math.round(((rgb >> 8) & 0xFF) * factor), 0, 255);
        int b = Math.clamp(Math.round((rgb & 0xFF) * factor), 0, 255);
        return (r << 16) | (g << 8) | b;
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

    /** Eine Einheit auf dem Schlachtfeld. */
    private static final class Unit {
        private final String id;
        private final Side side;
        private final int attack;
        private final int range;
        private final int move;
        private int hp;
        private int x;
        private int y;

        Unit(String id, Side side, int hp, int attack, int range, int move, int x, int y) {
            this.id = id;
            this.side = side;
            this.hp = hp;
            this.attack = attack;
            this.range = range;
            this.move = move;
            this.x = x;
            this.y = y;
        }

        int distance(Unit other) {
            return Math.abs(x - other.x) + Math.abs(y - other.y);
        }
    }

    private static boolean decided(List<Unit> units) {
        return count(units, Side.HERO) == 0 || count(units, Side.ENEMY) == 0;
    }

    private static int count(List<Unit> units, Side side) {
        int n = 0;
        for (Unit unit : units) {
            if (unit.side == side) {
                n++;
            }
        }
        return n;
    }

    /** Führt den Zug eines Helden mit Sichtlinien- und Deckungsberechnung aus; liefert verbrauchte AP. */
    private static int takeHeroTurn(Unit unit, List<Unit> units, TacticalLineOfSight los) {
        int ap = AP_PER_TURN;
        int spent = 0;
        int moved = 0;
        while (ap > 0) {
            Unit target = nearestEnemy(unit, units);
            if (target == null) {
                break;
            }
            if (unit.distance(target) <= unit.range && ap >= ATTACK_COST) {
                TacticalLineOfSight.ShotEvaluation shot = los.evaluateShot(
                        new TacticalGridSolver.Cell(unit.x, unit.y),
                        new TacticalGridSolver.Cell(target.x, target.y),
                        TacticalLineOfSight.Facing.WEST,
                        unit.attack);
                if (shot.lineOfSight()) {
                    target.hp -= shot.finalDamage();
                    if (target.hp <= 0) {
                        units.remove(target);
                    }
                    ap -= ATTACK_COST;
                    spent += ATTACK_COST;
                    continue;
                }
            }
            if (ap >= MOVE_COST && moved < unit.move && step(unit, target, units)) {
                moved++;
                ap -= MOVE_COST;
                spent += MOVE_COST;
            } else {
                break;
            }
        }
        return spent;
    }

    /** Führt den Gegnerzug über {@link TacticalUtilityAi} und {@link TacticalLineOfSight} deterministisch aus. */
    private static int takeEnemyTurnWithAi(
            Unit enemy,
            List<Unit> units,
            TacticalLineOfSight los,
            TacticalUtilityAi ai,
            long seed
    ) {
        List<TacticalUtilityAi.TargetState> heroes = new ArrayList<>();
        List<TacticalUtilityAi.TargetState> allies = new ArrayList<>();
        for (Unit u : units) {
            if (u.side == Side.HERO) {
                heroes.add(new TacticalUtilityAi.TargetState(
                        u.id, u.x, u.y, u.hp, maxHpOf(u), TacticalLineOfSight.Facing.EAST));
            } else if (u != enemy) {
                allies.add(new TacticalUtilityAi.TargetState(
                        u.id, u.x, u.y, u.hp, 6, TacticalLineOfSight.Facing.WEST));
            }
        }
        if (heroes.isEmpty()) {
            return 0;
        }
        TacticalGridSolver stepSolver = new TacticalGridSolver(SIZE, SIZE);
        for (Unit u : units) {
            if (u.side == Side.HERO) {
                stepSolver.setEnemy(u.x, u.y, true);
            }
        }

        // Prüfen, ob innerhalb von 1 Schritt (1 AP) ein Angriff (2 AP) möglich ist
        TacticalUtilityAi.ActorState attackActor = new TacticalUtilityAi.ActorState(
                enemy.id, enemy.x, enemy.y, enemy.hp, 6, enemy.attack, enemy.range,
                TacticalGridSolver.STRAIGHT, 0, false, TacticalLineOfSight.Facing.WEST);
        TacticalUtilityAi.MovePlan attackPlan = ai.chooseMove(attackActor, heroes, allies, stepSolver, los, seed);
        if (attackPlan.action() == TacticalUtilityAi.PlanAction.ATTACK) {
            int spent = 0;
            int dist = Math.abs(attackPlan.destination().x() - enemy.x)
                    + Math.abs(attackPlan.destination().y() - enemy.y);
            if (dist == 1 && !occupied(units, attackPlan.destination().x(), attackPlan.destination().y())) {
                enemy.x = attackPlan.destination().x();
                enemy.y = attackPlan.destination().y();
                spent += MOVE_COST;
            }
            Unit target = findById(units, attackPlan.targetId());
            if (target != null && enemy.distance(target) <= enemy.range) {
                TacticalLineOfSight.ShotEvaluation shot = los.evaluateShot(
                        new TacticalGridSolver.Cell(enemy.x, enemy.y),
                        new TacticalGridSolver.Cell(target.x, target.y),
                        TacticalLineOfSight.Facing.EAST,
                        enemy.attack);
                if (shot.lineOfSight()) {
                    target.hp -= shot.finalDamage();
                    if (target.hp <= 0) {
                        units.remove(target);
                    }
                    spent += ATTACK_COST;
                }
            }
            return spent;
        }

        // Kein Angriff in Reichweite: Utility-AI wählt bestes Annäherungs-/Deckungsfeld im Bewegungsbudget
        TacticalUtilityAi.ActorState moveActor = new TacticalUtilityAi.ActorState(
                enemy.id, enemy.x, enemy.y, enemy.hp, 6, enemy.attack, enemy.range,
                enemy.move * TacticalGridSolver.STRAIGHT, 0, false, TacticalLineOfSight.Facing.WEST);
        TacticalUtilityAi.MovePlan movePlan = ai.chooseMove(moveActor, heroes, allies, stepSolver, los, seed);
        int destX = movePlan.destination().x();
        int destY = movePlan.destination().y();
        int steps = Math.abs(destX - enemy.x) + Math.abs(destY - enemy.y);
        if (steps > 0 && steps <= enemy.move && !occupied(units, destX, destY)) {
            enemy.x = destX;
            enemy.y = destY;
            return Math.min(AP_PER_TURN, steps * MOVE_COST);
        }
        int spent = 0;
        Unit nearest = nearestEnemy(enemy, units);
        while (nearest != null && spent + MOVE_COST <= AP_PER_TURN && spent < enemy.move
                && step(enemy, nearest, units)) {
            spent += MOVE_COST;
        }
        return spent;
    }

    private static int maxHpOf(Unit u) {
        for (HeroClass hc : HeroClass.values()) {
            if (hc.name().equals(u.id)) {
                return hc.hp();
            }
        }
        return 6;
    }

    private static Unit findById(List<Unit> units, String id) {
        for (Unit u : units) {
            if (u.id.equals(id)) {
                return u;
            }
        }
        return null;
    }

    private static Unit nearestEnemy(Unit unit, List<Unit> units) {
        Unit best = null;
        for (Unit other : units) {
            if (other.side != unit.side && (best == null || unit.distance(other) < unit.distance(best))) {
                best = other;
            }
        }
        return best;
    }

    /** Schritt auf das freie Nachbarfeld, das den Abstand zum Ziel verkleinert und die Höhenregel erfüllt. */
    private static boolean step(Unit unit, Unit target, List<Unit> units) {
        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int bestX = unit.x;
        int bestY = unit.y;
        int bestDistance = unit.distance(target);
        for (int[] d : directions) {
            int nx = unit.x + d[0];
            int ny = unit.y + d[1];
            if (nx < 0 || ny < 0 || nx >= SIZE || ny >= SIZE || occupied(units, nx, ny)) {
                continue;
            }
            if (Math.abs(height(nx) - height(unit.x)) > 1) {
                continue;
            }
            int distance = Math.abs(nx - target.x) + Math.abs(ny - target.y);
            if (distance < bestDistance) {
                bestDistance = distance;
                bestX = nx;
                bestY = ny;
            }
        }
        if (bestX == unit.x && bestY == unit.y) {
            return false;
        }
        unit.x = bestX;
        unit.y = bestY;
        return true;
    }

    private static boolean occupied(List<Unit> units, int x, int y) {
        for (Unit unit : units) {
            if (unit.x == x && unit.y == y) {
                return true;
            }
        }
        return false;
    }
}
