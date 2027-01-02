package de.swfdtf.tools;

import de.swfdtf.gameplay.DamageType;
import de.swfdtf.gameplay.DamageTypeMatrix;
import de.swfdtf.gameplay.LootTable;
import de.swfdtf.gameplay.RpgTurnBattleSystem;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.VBox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * RPG-Loot-Tabellen- und Gegner-Balancer-Inspector im Studio ({@code #3054}, {@code TOP_DOWN_RPG}):
 * berechnet erwarteten Gold-, Item- und XP-Gewinn pro Dungeon-Ebene auf Basis von {@link LootTable} und
 * Gegnerdaten, prüft HP-/Schadenskurven auf unbesiegbare Begegnungen sowie 0-Schaden-Treffer und markiert
 * unausgewogene Gegner direkt im Studio-Inspector-Panel.
 */
public final class RpgBalancePreview {

    /** Art einer rechnerisch erkannten Balance-Unwucht. */
    public enum ImbalanceKind {
        /** Held verursacht 0 Schaden pro Treffer — Gegner ist im regulären Kampf unbesiegbar. */
        ZERO_DAMAGE_HERO_HIT,
        /** Gegner besiegt den Helden schneller, als der Held den Gegner besiegen kann. */
        UNWINNABLE_DAMAGE_CURVE,
        /** Gegner verursacht 0 Schaden pro Treffer — Begegnung stellt keine Bedrohung dar. */
        ZERO_DAMAGE_ENEMY_HIT
    }

    /**
     * Referenzwerte des Helden für die Balance-Berechnung.
     *
     * @param name    Anzeigename
     * @param maxHp   maximale Lebenspunkte ({@code >= 1})
     * @param attack  Angriffswert ({@code >= 0})
     * @param defense Verteidigungswert ({@code >= 0})
     * @param magic   Magiewert ({@code >= 0})
     * @param mp      maximale Magiepunkte ({@code >= 0})
     */
    public record HeroBaseline(String name, int maxHp, int attack, int defense, int magic, int mp) {
        /** Prüft die Basiswerte. */
        public HeroBaseline {
            name = name == null || name.isBlank() ? "Hero" : name;
            if (maxHp < 1 || attack < 0 || defense < 0 || magic < 0 || mp < 0) {
                throw new IllegalArgumentException("Ungültige Helden-Basiswerte für " + name);
            }
        }

        /**
         * Erzeugt eine Referenz-Baseline aus einem {@link RpgTurnBattleSystem.Fighter}.
         *
         * @param fighter Helden-Kämpfer
         * @return Basiswerte
         */
        public static HeroBaseline fromFighter(RpgTurnBattleSystem.Fighter fighter) {
            Objects.requireNonNull(fighter, "fighter");
            return new HeroBaseline(
                    fighter.name(),
                    fighter.maxHp(),
                    fighter.attack(),
                    fighter.defense(),
                    fighter.magic(),
                    fighter.maxMp());
        }
    }

    /**
     * Gegner-Spezifikation samt Begegnungsgewicht, XP-Belohnung und {@link LootTable}.
     *
     * @param id                 eindeutige Gegner-ID
     * @param name               Anzeigename
     * @param maxHp              maximale Lebenspunkte ({@code >= 1})
     * @param attack             Angriffswert ({@code >= 0})
     * @param defense            Verteidigungswert ({@code >= 0})
     * @param physicalMultiplier Elementar-/Schadensfaktor gegen Standardangriffe ({@code >= 0}; {@code 0} = immun)
     * @param encounterWeight    relatives Begegnungsgewicht auf der Ebene ({@code > 0})
     * @param xpReward           XP-Gewinn pro Sieg ({@code >= 0})
     * @param lootTable          zugeordnete Loot-Tabelle
     */
    public record EnemySpec(
            String id,
            String name,
            int maxHp,
            int attack,
            int defense,
            double physicalMultiplier,
            double encounterWeight,
            int xpReward,
            LootTable lootTable
    ) {
        /** Prüft die Gegnerwerte. */
        public EnemySpec {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Gegner-ID darf nicht leer sein");
            }
            name = name == null || name.isBlank() ? id : name;
            if (maxHp < 1 || attack < 0 || defense < 0 || xpReward < 0) {
                throw new IllegalArgumentException("Ungültige Kampf-/XP-Werte für " + id);
            }
            if (!Double.isFinite(physicalMultiplier) || !Double.isFinite(encounterWeight) || encounterWeight <= 0.0) {
                throw new IllegalArgumentException("Ungültiger Multiplikator/Gewicht für " + id);
            }
            Objects.requireNonNull(lootTable, "lootTable");
        }

        /**
         * Erzeugt eine Gegner-Spezifikation mit neutralem Schadensfaktor {@code 1.0}.
         *
         * @param id              Gegner-ID
         * @param name            Anzeigename
         * @param maxHp           maximale HP
         * @param attack          Angriff
         * @param defense         Verteidigung
         * @param encounterWeight Begegnungsgewicht
         * @param xpReward        XP-Gewinn
         * @param lootTable       Loot-Tabelle
         */
        public EnemySpec(
                String id,
                String name,
                int maxHp,
                int attack,
                int defense,
                double encounterWeight,
                int xpReward,
                LootTable lootTable
        ) {
            this(id, name, maxHp, attack, defense, 1.0, encounterWeight, xpReward, lootTable);
        }

        /**
         * Erzeugt eine Gegner-Spezifikation aus einem {@link RpgTurnBattleSystem.Fighter} samt Affinitätsmatrix.
         *
         * @param fighter         Gegner-Kämpfer
         * @param affinities      Elementar-Matrix (oder {@code null} für neutral)
         * @param encounterWeight Begegnungsgewicht ({@code > 0})
         * @param xpReward        XP-Gewinn ({@code >= 0})
         * @param lootTable       Loot-Tabelle
         * @return Gegner-Spezifikation
         */
        public static EnemySpec fromFighter(
                RpgTurnBattleSystem.Fighter fighter,
                DamageTypeMatrix affinities,
                double encounterWeight,
                int xpReward,
                LootTable lootTable
        ) {
            Objects.requireNonNull(fighter, "fighter");
            double factor = affinities != null ? affinities.factor(fighter.id(), DamageType.PHYSICAL) : 1.0;
            return new EnemySpec(
                    fighter.id(),
                    fighter.name(),
                    fighter.maxHp(),
                    fighter.attack(),
                    fighter.defense(),
                    factor,
                    encounterWeight,
                    xpReward,
                    lootTable);
        }
    }

    /**
     * Beschreibung einer Dungeon-Ebene mit erwarteter Begegnungszahl und Gegnerpool.
     *
     * @param floorNumber        Ebenennummer ({@code >= 1})
     * @param name               Ebenenname
     * @param expectedEncounters erwartete Anzahl Kämpfe pro Durchgang ({@code >= 1})
     * @param enemies            Gegner auf dieser Ebene (nicht leer)
     */
    public record DungeonFloorSpec(int floorNumber, String name, int expectedEncounters, List<EnemySpec> enemies) {
        /** Prüft Pflichtfelder und kopiert die Gegnerliste. */
        public DungeonFloorSpec {
            if (floorNumber < 1 || expectedEncounters < 1) {
                throw new IllegalArgumentException("floorNumber und expectedEncounters müssen >= 1 sein");
            }
            name = name == null || name.isBlank() ? "Ebene " + floorNumber : name;
            Objects.requireNonNull(enemies, "enemies");
            if (enemies.isEmpty()) {
                throw new IllegalArgumentException("Mindestens ein Gegner pro Dungeon-Ebene erforderlich");
            }
            enemies = List.copyOf(enemies);
        }
    }

    /**
     * Auswertung eines einzelnen Gegners inklusive Inspector-Markierungsstatus.
     *
     * @param enemyId             Gegner-ID
     * @param enemyName           Anzeigename
     * @param floorNumber         Dungeon-Ebene
     * @param heroDamagePerHit    rechnerischer Schaden des Helden je Treffer ({@code >= 0})
     * @param enemyDamagePerHit   rechnerischer Schaden des Gegners je Treffer ({@code >= 0})
     * @param turnsToKillEnemy    benötigte Züge des Helden ({@link Integer#MAX_VALUE} bei 0 Schaden)
     * @param turnsHeroSurvives   überlebte Züge des Helden ({@link Integer#MAX_VALUE} bei 0 Gegnerschaden)
     * @param expectedGoldPerKill erwarteter Gold-Gewinn je Sieg
     * @param xpReward            XP-Gewinn je Sieg
     * @param imbalances          erkannte Unwuchtarten (leer bei ausgeglichenem Gegner)
     * @param markedInInspector   {@code true}, wenn der Gegner im Inspector als Unwucht markiert wird
     * @param warningMessage      Warnhinweis (leer, wenn ausgeglichen)
     */
    public record EnemyBalanceRow(
            String enemyId,
            String enemyName,
            int floorNumber,
            int heroDamagePerHit,
            int enemyDamagePerHit,
            int turnsToKillEnemy,
            int turnsHeroSurvives,
            double expectedGoldPerKill,
            int xpReward,
            Set<ImbalanceKind> imbalances,
            boolean markedInInspector,
            String warningMessage
    ) {
        /** Kopiert die Unwuchtmenge unveränderlich. */
        public EnemyBalanceRow {
            imbalances = Set.copyOf(Objects.requireNonNull(imbalances, "imbalances"));
            warningMessage = warningMessage == null ? "" : warningMessage;
        }

        /**
         * Gibt an, ob ein 0-Schaden-Treffer (Held oder Gegner) erkannt wurde.
         *
         * @return {@code true} bei 0-Schaden-Unwucht
         */
        public boolean hasZeroDamageImbalance() {
            return imbalances.contains(ImbalanceKind.ZERO_DAMAGE_HERO_HIT)
                    || imbalances.contains(ImbalanceKind.ZERO_DAMAGE_ENEMY_HIT);
        }

        /**
         * Gibt an, ob der Gegner für die Helden-Baseline unbesiegbar ist.
         *
         * @return {@code true} bei unbesiegbarer HP-/Schadenskurve
         */
        public boolean isUnwinnable() {
            return imbalances.contains(ImbalanceKind.ZERO_DAMAGE_HERO_HIT)
                    || imbalances.contains(ImbalanceKind.UNWINNABLE_DAMAGE_CURVE);
        }
    }

    /**
     * Aggregierter Balance- und Belohnungsbericht einer Dungeon-Ebene.
     *
     * @param floorNumber        Ebenennummer
     * @param floorName          Ebenenname
     * @param expectedEncounters erwartete Kämpfe pro Durchgang
     * @param expectedGold       erwarteter Gold-Gewinn auf dieser Ebene
     * @param expectedXp         erwarteter XP-Gewinn auf dieser Ebene
     * @param expectedItemDrops  erwartete Item-Drop-Mengen je Item-ID auf dieser Ebene
     * @param enemies            ausgewertete Gegnerzeilen
     * @param imbalancedCount    Anzahl markierter Gegner auf dieser Ebene
     */
    public record FloorSummary(
            int floorNumber,
            String floorName,
            int expectedEncounters,
            double expectedGold,
            double expectedXp,
            Map<String, Double> expectedItemDrops,
            List<EnemyBalanceRow> enemies,
            int imbalancedCount
    ) {
        /** Kopiert alle Sammlungen unveränderlich. */
        public FloorSummary {
            expectedItemDrops = Collections.unmodifiableMap(new LinkedHashMap<>(expectedItemDrops));
            enemies = List.copyOf(enemies);
        }
    }

    /**
     * Gesamtergebnis der Balance-Analyse über alle Dungeon-Ebenen.
     *
     * @param hero              verwendete Helden-Baseline
     * @param floors            ausgewertete Ebenen
     * @param totalExpectedGold erwarteter Gesamt-Goldgewinn über alle Ebenen
     * @param totalExpectedXp   erwarteter Gesamt-XP-Gewinn über alle Ebenen
     * @param markedEnemies     alle im Inspector markierten unausgewogenen Gegner
     */
    public record BalanceReport(
            HeroBaseline hero,
            List<FloorSummary> floors,
            double totalExpectedGold,
            double totalExpectedXp,
            List<EnemyBalanceRow> markedEnemies
    ) {
        /** Kopiert alle Listen unveränderlich. */
        public BalanceReport {
            floors = List.copyOf(floors);
            markedEnemies = List.copyOf(markedEnemies);
        }

        /**
         * Gibt an, ob mindestens eine Unwucht erkannt wurde.
         *
         * @return {@code true} bei mindestens einem markierten Gegner
         */
        public boolean hasImbalances() {
            return !markedEnemies.isEmpty();
        }

        /**
         * Prüft, ob ein bestimmter Gegner im Bericht als unausgewogen markiert ist.
         *
         * @param enemyId Gegner-ID
         * @return {@code true}, wenn markiert
         */
        public boolean isEnemyMarked(String enemyId) {
            for (EnemyBalanceRow row : markedEnemies) {
                if (row.enemyId().equals(enemyId)) {
                    return true;
                }
            }
            return false;
        }
    }

    private final VBox rootNode = new VBox();
    private final TextWidget headerWidget;
    private final TextWidget summaryWidget;
    private final VBox rowsBox = new VBox();
    private final Map<String, TextWidget> enemyRowWidgets = new LinkedHashMap<>();
    private final Set<String> markedEnemyIds = new LinkedHashSet<>();
    private BalanceReport lastReport;

    /** Erzeugt ein leeres Studio-Inspector-Panel für den RPG-Balancer. */
    public RpgBalancePreview() {
        rootNode.setSpacing(6.0f).setFillWidth(true);
        headerWidget = new TextWidget("RPG Loot- & Gegner-Balancer");
        headerWidget.setFontSize(14.0f).setColorHex(ThemePalette.ACCENT_HOVER);
        summaryWidget = new TextWidget("Keine Dungeon-Ebenen geladen.");
        summaryWidget.setFontSize(13.0f).setColorHex(ThemePalette.TEXT_MUTED);
        rowsBox.setSpacing(4.0f).setFillWidth(true);
        rootNode.addChild(headerWidget);
        rootNode.addChild(summaryWidget);
        rootNode.addChild(rowsBox);
    }

    /**
     * Berechnet den erwarteten Münzgewinn einer einzelnen {@link LootTable}-Auswertung.
     *
     * @param lootTable Loot-Tabelle
     * @return erwartetes Gold
     */
    public static double expectedGold(LootTable lootTable) {
        Objects.requireNonNull(lootTable, "lootTable");
        return (lootTable.minCoins() + lootTable.maxCoins()) * 0.5;
    }

    /**
     * Berechnet die erwartete Anzahl je gedropptem Item aus einer {@link LootTable}.
     *
     * @param lootTable Loot-Tabelle
     * @return erwartete Drop-Menge je Item-ID
     */
    public static Map<String, Double> expectedItemDrops(LootTable lootTable) {
        Objects.requireNonNull(lootTable, "lootTable");
        Map<String, Double> drops = new LinkedHashMap<>();
        if (lootTable.rolls() == 0 || lootTable.entries().isEmpty()) {
            return Collections.unmodifiableMap(drops);
        }
        double totalWeight = lootTable.totalWeight();
        for (LootTable.Entry entry : lootTable.entries()) {
            double avgCount = (entry.minCount() + entry.maxCount()) * 0.5;
            double expected = lootTable.rolls() * (entry.weight() / totalWeight) * avgCount;
            drops.merge(entry.itemId(), expected, Double::sum);
        }
        return Collections.unmodifiableMap(drops);
    }

    /**
     * Analysiert alle Dungeon-Ebenen rechnerisch gegen die {@code hero}-Baseline.
     *
     * @param hero   Helden-Referenzwerte
     * @param floors Dungeon-Ebenen (nicht leer)
     * @return vollständiger Balance-Bericht
     */
    public static BalanceReport analyze(HeroBaseline hero, List<DungeonFloorSpec> floors) {
        Objects.requireNonNull(hero, "hero");
        Objects.requireNonNull(floors, "floors");
        if (floors.isEmpty()) {
            throw new IllegalArgumentException("Mindestens eine Dungeon-Ebene erforderlich");
        }

        List<FloorSummary> floorSummaries = new ArrayList<>(floors.size());
        List<EnemyBalanceRow> allMarked = new ArrayList<>();
        double totalGold = 0.0;
        double totalXp = 0.0;

        for (DungeonFloorSpec floor : floors) {
            double weightSum = 0.0;
            for (EnemySpec enemy : floor.enemies()) {
                weightSum += enemy.encounterWeight();
            }

            double floorGoldPerEncounter = 0.0;
            double floorXpPerEncounter = 0.0;
            Map<String, Double> floorDrops = new LinkedHashMap<>();
            List<EnemyBalanceRow> rows = new ArrayList<>(floor.enemies().size());
            int imbalancedOnFloor = 0;

            for (EnemySpec enemy : floor.enemies()) {
                double prob = enemy.encounterWeight() / weightSum;
                double goldPerKill = expectedGold(enemy.lootTable());
                floorGoldPerEncounter += prob * goldPerKill;
                floorXpPerEncounter += prob * enemy.xpReward();

                for (Map.Entry<String, Double> drop : expectedItemDrops(enemy.lootTable()).entrySet()) {
                    floorDrops.merge(drop.getKey(), prob * drop.getValue() * floor.expectedEncounters(), Double::sum);
                }

                EnemyBalanceRow row = evaluateEnemy(hero, floor.floorNumber(), enemy, goldPerKill);
                rows.add(row);
                if (row.markedInInspector()) {
                    imbalancedOnFloor++;
                    allMarked.add(row);
                }
            }

            double floorGold = floorGoldPerEncounter * floor.expectedEncounters();
            double floorXp = floorXpPerEncounter * floor.expectedEncounters();
            totalGold += floorGold;
            totalXp += floorXp;

            floorSummaries.add(new FloorSummary(
                    floor.floorNumber(),
                    floor.name(),
                    floor.expectedEncounters(),
                    floorGold,
                    floorXp,
                    floorDrops,
                    rows,
                    imbalancedOnFloor));
        }

        return new BalanceReport(hero, floorSummaries, totalGold, totalXp, allMarked);
    }

    /**
     * Berechnet den Bericht und aktualisiert das Studio-Inspector-Widget samt Markierungen für unausgewogene Gegner.
     *
     * @param hero   Helden-Referenzwerte
     * @param floors Dungeon-Ebenen
     * @return berechneter Balance-Bericht
     */
    public BalanceReport update(HeroBaseline hero, List<DungeonFloorSpec> floors) {
        BalanceReport report = analyze(hero, floors);
        this.lastReport = report;
        refreshInspectorWidgets(report);
        return report;
    }

    /**
     * Liefert die Wurzel des Studio-Inspector-Panels.
     *
     * @return UI-Knoten
     */
    public UiNode node() {
        return rootNode;
    }

    /**
     * Liefert den zuletzt berechneten Bericht oder {@code null}.
     *
     * @return letzter Balance-Bericht
     */
    public BalanceReport lastReport() {
        return lastReport;
    }

    /**
     * Liefert alle aktuell im Inspector als unausgewogen markierten Gegner-IDs.
     *
     * @return unveränderliche Menge markierter Gegner-IDs
     */
    public Set<String> markedEnemyIds() {
        return Set.copyOf(markedEnemyIds);
    }

    /**
     * Prüft, ob ein Gegner aktuell im Inspector markiert ist.
     *
     * @param enemyId Gegner-ID
     * @return {@code true}, wenn markiert
     */
    public boolean isEnemyMarkedInInspector(String enemyId) {
        return markedEnemyIds.contains(enemyId);
    }

    /**
     * Liefert das Inspector-Zeilen-Widget eines Gegners (oder {@code null}, wenn nicht vorhanden).
     *
     * @param enemyId Gegner-ID
     * @return Text-Widget der Gegnerzeile
     */
    public TextWidget enemyRowWidget(String enemyId) {
        return enemyRowWidgets.get(enemyId);
    }

    /**
     * Liefert den aktuellen Übersichtstext des Inspectors.
     *
     * @return Übersichtstext
     */
    public String summaryText() {
        return summaryWidget.getText();
    }

    private void refreshInspectorWidgets(BalanceReport report) {
        rowsBox.clearChildren();
        enemyRowWidgets.clear();
        markedEnemyIds.clear();

        summaryWidget.setText(String.format(
                Locale.ROOT,
                "Ebenen: %d | Erwartet: %.1f Gold, %.1f XP | Unwuchten: %d",
                report.floors().size(),
                report.totalExpectedGold(),
                report.totalExpectedXp(),
                report.markedEnemies().size()));
        summaryWidget.setColorHex(report.hasImbalances() ? ThemePalette.WARNING : ThemePalette.SUCCESS);

        for (FloorSummary floor : report.floors()) {
            TextWidget floorHeader = new TextWidget(String.format(
                    Locale.ROOT,
                    "Ebene %d (%s): %.1f Gold, %.1f XP (%d Kämpfe)",
                    floor.floorNumber(),
                    floor.floorName(),
                    floor.expectedGold(),
                    floor.expectedXp(),
                    floor.expectedEncounters()));
            floorHeader.setFontSize(13.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
            rowsBox.addChild(floorHeader);

            for (EnemyBalanceRow row : floor.enemies()) {
                String line;
                String colorHex;
                if (row.markedInInspector()) {
                    markedEnemyIds.add(row.enemyId());
                    line = String.format(
                            Locale.ROOT,
                            "[UNWUCHT] %s (%s): Held %d Dmg / Gegner %d Dmg — %s",
                            row.enemyName(),
                            row.enemyId(),
                            row.heroDamagePerHit(),
                            row.enemyDamagePerHit(),
                            row.warningMessage());
                    colorHex = ThemePalette.ERROR;
                } else {
                    line = String.format(
                            Locale.ROOT,
                            "[OK] %s (%s): Held %d Dmg (%d Züge), %.1f Gold, %d XP",
                            row.enemyName(),
                            row.enemyId(),
                            row.heroDamagePerHit(),
                            row.turnsToKillEnemy(),
                            row.expectedGoldPerKill(),
                            row.xpReward());
                    colorHex = ThemePalette.TEXT_MUTED;
                }
                TextWidget rowWidget = new TextWidget(line);
                rowWidget.setFontSize(12.5f).setColorHex(colorHex);
                rowsBox.addChild(rowWidget);
                enemyRowWidgets.put(row.enemyId(), rowWidget);
            }
        }
    }

    private static EnemyBalanceRow evaluateEnemy(
            HeroBaseline hero,
            int floorNumber,
            EnemySpec enemy,
            double expectedGoldPerKill
    ) {
        int heroDamage;
        if (enemy.physicalMultiplier() <= 0.0) {
            heroDamage = 0;
        } else {
            int raw = Math.max(0, hero.attack() - enemy.defense());
            heroDamage = (int) Math.floor(raw * enemy.physicalMultiplier());
        }
        int enemyDamage = Math.max(0, enemy.attack() - hero.defense());

        int turnsToKill = heroDamage <= 0 ? Integer.MAX_VALUE : ceilDiv(enemy.maxHp(), heroDamage);
        int turnsHeroSurvives = enemyDamage <= 0 ? Integer.MAX_VALUE : ceilDiv(hero.maxHp(), enemyDamage);

        Set<ImbalanceKind> imbalances = EnumSet.noneOf(ImbalanceKind.class);
        List<String> warnings = new ArrayList<>();

        if (heroDamage == 0) {
            imbalances.add(ImbalanceKind.ZERO_DAMAGE_HERO_HIT);
            warnings.add("0-Schaden-Treffer des Helden (Gegner unbesiegbar)");
        } else if (turnsToKill > turnsHeroSurvives) {
            imbalances.add(ImbalanceKind.UNWINNABLE_DAMAGE_CURVE);
            warnings.add("Unbesiegbare HP/Schaden-Kurve (" + turnsToKill
                    + " Züge benötigt vs. " + turnsHeroSurvives + " überlebt)");
        }
        if (enemyDamage == 0) {
            imbalances.add(ImbalanceKind.ZERO_DAMAGE_ENEMY_HIT);
            warnings.add("0-Schaden-Treffer des Gegners");
        }

        boolean marked = !imbalances.isEmpty();
        return new EnemyBalanceRow(
                enemy.id(),
                enemy.name(),
                floorNumber,
                heroDamage,
                enemyDamage,
                turnsToKill,
                turnsHeroSurvives,
                expectedGoldPerKill,
                enemy.xpReward(),
                imbalances,
                marked,
                String.join("; ", warnings));
    }

    private static int ceilDiv(int numerator, int denominator) {
        return (numerator + denominator - 1) / denominator;
    }
}
