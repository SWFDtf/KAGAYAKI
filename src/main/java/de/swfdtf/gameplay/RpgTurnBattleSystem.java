package de.swfdtf.gameplay;

import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Rundenbasiertes Top-Down-RPG-Kampfmodul mit Elementar-Schwächen ({@code #3052}, {@code TOP_DOWN_RPG}):
 * unterstützt physischen Angriff, Elementar-Magie, Gegenstands-Einsatz und geschwindigkeitsabhängige
 * Fluchtchance auf Basis von {@link DamageType}, {@link DamageTypeMatrix} und {@link SeededRandom}.
 * Nicht thread-sicher.
 */
public final class RpgTurnBattleSystem {

    /** Aktionsart einer Kampfrunde. */
    public enum ActionKind {
        /** Physischer oder waffenbasierter Angriff. */
        ATTACK,
        /** Elementarer Zauber gegen MP-Kosten. */
        MAGIC,
        /** Einsatz eines Verbrauchsgegenstands. */
        ITEM,
        /** Fluchtversuch aus dem Kampf. */
        FLEE
    }

    /** Ausgangszustand des Kampfes. */
    public enum BattleOutcome {
        /** Kampf läuft noch. */
        ONGOING,
        /** Alle Gegner wurden besiegt. */
        VICTORY,
        /** Held wurde besiegt. */
        DEFEAT,
        /** Held ist erfolgreich geflohen. */
        FLED
    }

    /**
     * Zauberdefinition.
     *
     * @param id        eindeutige Kennung
     * @param name      Anzeigename
     * @param element   Schadenstyp des Zaubers
     * @param mpCost    MP-Kosten ({@code >= 0})
     * @param basePower Grundstärke ({@code >= 1})
     */
    public record Spell(String id, String name, DamageType element, int mpCost, int basePower) {
        /** Prüft die Eingaben. */
        public Spell {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Zauber-ID darf nicht leer sein");
            }
            name = name == null || name.isBlank() ? id : name;
            Objects.requireNonNull(element, "element");
            if (mpCost < 0 || basePower < 1) {
                throw new IllegalArgumentException("Ungültige Zauberwerte: mpCost=" + mpCost + ", power=" + basePower);
            }
        }
    }

    /**
     * Verbrauchsgegenstand für den Kampf.
     *
     * @param id        eindeutige Kennung
     * @param name      Anzeigename
     * @param healHp    geheilte Lebenspunkte ({@code >= 0})
     * @param restoreMp wiederhergestellte Magiepunkte ({@code >= 0})
     */
    public record Item(String id, String name, int healHp, int restoreMp) {
        /** Prüft die Eingaben. */
        public Item {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Item-ID darf nicht leer sein");
            }
            name = name == null || name.isBlank() ? id : name;
            if (healHp < 0 || restoreMp < 0) {
                throw new IllegalArgumentException("Heilwerte dürfen nicht negativ sein");
            }
        }
    }

    /**
     * Vorschau einer Elementar-Schadensberechnung.
     *
     * @param rawDamage   Rohschaden vor Elementar-Faktor
     * @param damageType  Schadenstyp
     * @param affinity    Affinität des Ziels
     * @param multiplier  angewendeter Multiplikator
     * @param finalDamage berechneter Schaden (negativ bei Absorption = Heilung)
     */
    public record DamagePreview(
            int rawDamage,
            DamageType damageType,
            DamageTypeMatrix.Affinity affinity,
            double multiplier,
            int finalDamage
    ) {
    }

    /**
     * Ergebnis einer einzelnen Kampfaktion.
     *
     * @param actorId    handelnde Figur
     * @param kind       Aktionsart
     * @param targetId   Ziel-ID (bei Flucht gleich {@code actorId})
     * @param damageType Schadenstyp (oder {@code null} bei Item/Flucht)
     * @param multiplier Elementar-Multiplikator ({@code 1.0} ohne Schadenswirkung)
     * @param amount     Schadens- oder Heilbetrag
     * @param succeeded  {@code true}, wenn die Aktion erfolgreich ausgeführt wurde
     * @param outcome    Kampfstatus nach der Aktion
     * @param message    Kurzbeschreibung
     */
    public record TurnResult(
            String actorId,
            ActionKind kind,
            String targetId,
            DamageType damageType,
            double multiplier,
            int amount,
            boolean succeeded,
            BattleOutcome outcome,
            String message
    ) {
    }

    /**
     * Teilnehmer eines Rundenkampfes (Held oder Gegner).
     */
    public static final class Fighter {

        private final String id;
        private final String name;
        private final int maxHp;
        private final int maxMp;
        private final int attack;
        private final int defense;
        private final int magic;
        private final int speed;
        private final DamageType weaponType;
        private int hp;
        private int mp;

        /**
         * Erzeugt einen Kämpfer mit physischem Standardangriff.
         *
         * @param id      Kennung
         * @param name    Anzeigename
         * @param maxHp   maximale Lebenspunkte ({@code >= 1})
         * @param maxMp   maximale Magiepunkte ({@code >= 0})
         * @param attack  Angriffswert ({@code >= 1})
         * @param defense Verteidigungswert ({@code >= 0})
         * @param magic   Magiewert ({@code >= 0})
         * @param speed   Geschwindigkeit ({@code >= 1})
         */
        public Fighter(String id, String name, int maxHp, int maxMp, int attack, int defense, int magic, int speed) {
            this(id, name, maxHp, maxMp, attack, defense, magic, speed, DamageType.PHYSICAL);
        }

        /**
         * Erzeugt einen Kämpfer mit frei wählbarem Waffenschadenstyp.
         *
         * @param id         Kennung
         * @param name       Anzeigename
         * @param maxHp      maximale Lebenspunkte ({@code >= 1})
         * @param maxMp      maximale Magiepunkte ({@code >= 0})
         * @param attack     Angriffswert ({@code >= 1})
         * @param defense    Verteidigungswert ({@code >= 0})
         * @param magic      Magiewert ({@code >= 0})
         * @param speed      Geschwindigkeit ({@code >= 1})
         * @param weaponType Schadenstyp des Standardangriffs
         */
        public Fighter(
                String id,
                String name,
                int maxHp,
                int maxMp,
                int attack,
                int defense,
                int magic,
                int speed,
                DamageType weaponType
        ) {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Kämpfer-ID darf nicht leer sein");
            }
            if (maxHp < 1 || maxMp < 0 || attack < 1 || defense < 0 || magic < 0 || speed < 1) {
                throw new IllegalArgumentException("Ungültige Kampfwerte für " + id);
            }
            this.id = id;
            this.name = name == null || name.isBlank() ? id : name;
            this.maxHp = maxHp;
            this.hp = maxHp;
            this.maxMp = maxMp;
            this.mp = maxMp;
            this.attack = attack;
            this.defense = defense;
            this.magic = magic;
            this.speed = speed;
            this.weaponType = Objects.requireNonNull(weaponType, "weaponType");
        }

        /**
         * Liefert die eindeutige Kennung.
         *
         * @return ID
         */
        public String id() {
            return id;
        }

        /**
         * Liefert den Anzeigenamen.
         *
         * @return Name
         */
        public String name() {
            return name;
        }

        /**
         * Liefert die maximalen Lebenspunkte.
         *
         * @return maximale HP
         */
        public int maxHp() {
            return maxHp;
        }

        /**
         * Liefert die aktuellen Lebenspunkte.
         *
         * @return HP
         */
        public int hp() {
            return hp;
        }

        /**
         * Setzt die aktuellen Lebenspunkte begrenzt auf {@code [0, maxHp]}.
         *
         * @param hp neue Lebenspunkte
         */
        public void setHp(int hp) {
            this.hp = Math.clamp(hp, 0, maxHp);
        }

        /**
         * Liefert die maximalen Magiepunkte.
         *
         * @return maximale MP
         */
        public int maxMp() {
            return maxMp;
        }

        /**
         * Liefert die aktuellen Magiepunkte.
         *
         * @return MP
         */
        public int mp() {
            return mp;
        }

        /**
         * Setzt die aktuellen Magiepunkte begrenzt auf {@code [0, maxMp]}.
         *
         * @param mp neue Magiepunkte
         */
        public void setMp(int mp) {
            this.mp = Math.clamp(mp, 0, maxMp);
        }

        /**
         * Liefert den Angriffswert.
         *
         * @return Angriff
         */
        public int attack() {
            return attack;
        }

        /**
         * Liefert den Verteidigungswert.
         *
         * @return Verteidigung
         */
        public int defense() {
            return defense;
        }

        /**
         * Liefert den Magiewert.
         *
         * @return Magie
         */
        public int magic() {
            return magic;
        }

        /**
         * Liefert die Geschwindigkeit.
         *
         * @return Geschwindigkeit
         */
        public int speed() {
            return speed;
        }

        /**
         * Liefert den Schadenstyp des Standardangriffs.
         *
         * @return Schadenstyp
         */
        public DamageType weaponType() {
            return weaponType;
        }

        /**
         * Gibt an, ob der Kämpfer noch kampffähig ist.
         *
         * @return {@code true} bei {@code hp > 0}
         */
        public boolean isAlive() {
            return hp > 0;
        }
    }

    private final Fighter hero;
    private final Map<String, Fighter> enemies = new LinkedHashMap<>();
    private final DamageTypeMatrix affinities;
    private final SeededRandom random;
    private final Map<String, Spell> spells = new LinkedHashMap<>();
    private final Map<String, Item> items = new LinkedHashMap<>();
    private final Map<String, Integer> itemCounts = new LinkedHashMap<>();
    private BattleOutcome outcome = BattleOutcome.ONGOING;
    private int turn;

    /**
     * Erzeugt einen Rundenkampf.
     *
     * @param hero       Spielerfigur
     * @param enemies    Gegnergruppe (nicht leer)
     * @param affinities Elementar-Affinitätsmatrix
     * @param seed       deterministischer Zufalls-Seed (z. B. für Fluchtchancen)
     */
    public RpgTurnBattleSystem(Fighter hero, List<Fighter> enemies, DamageTypeMatrix affinities, long seed) {
        this.hero = Objects.requireNonNull(hero, "hero");
        Objects.requireNonNull(enemies, "enemies");
        if (enemies.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Gegner erforderlich");
        }
        for (Fighter enemy : enemies) {
            Objects.requireNonNull(enemy, "enemy");
            if (this.enemies.putIfAbsent(enemy.id(), enemy) != null) {
                throw new IllegalArgumentException("Doppelte Gegner-ID: " + enemy.id());
            }
        }
        this.affinities = Objects.requireNonNull(affinities, "affinities");
        this.random = SeededRandom.derive(seed, "rpg-turn-battle");
        updateOutcome();
    }

    /**
     * Registriert einen verfügbaren Zauber.
     *
     * @param spell Zauberdefinition
     */
    public void registerSpell(Spell spell) {
        Objects.requireNonNull(spell, "spell");
        spells.put(spell.id(), spell);
    }

    /**
     * Fügt Gegenstände zum Kampfvorrat hinzu.
     *
     * @param item  Gegenstandsdefinition
     * @param count Anzahl ({@code >= 0})
     */
    public void addItem(Item item, int count) {
        Objects.requireNonNull(item, "item");
        if (count < 0) {
            throw new IllegalArgumentException("count < 0: " + count);
        }
        items.put(item.id(), item);
        itemCounts.merge(item.id(), count, Integer::sum);
    }

    /**
     * Liefert die verfügbare Menge eines Gegenstands.
     *
     * @param itemId Kennung
     * @return Anzahl
     */
    public int itemCount(String itemId) {
        return itemCounts.getOrDefault(itemId, 0);
    }

    /**
     * Liefert den Helden.
     *
     * @return Held
     */
    public Fighter hero() {
        return hero;
    }

    /**
     * Liefert die Gegnerliste in Einfügereihenfolge.
     *
     * @return Gegnerliste
     */
    public List<Fighter> enemies() {
        return List.copyOf(enemies.values());
    }

    /**
     * Liefert einen Gegner anhand seiner Kennung.
     *
     * @param enemyId Gegner-ID
     * @return Gegner
     * @throws IllegalArgumentException wenn unbekannt
     */
    public Fighter enemy(String enemyId) {
        Fighter enemy = enemies.get(enemyId);
        if (enemy == null) {
            throw new IllegalArgumentException("Unbekannter Gegner: " + enemyId);
        }
        return enemy;
    }

    /**
     * Liefert die hinterlegte Elementar-Matrix.
     *
     * @return Matrix
     */
    public DamageTypeMatrix affinities() {
        return affinities;
    }

    /**
     * Liefert den aktuellen Kampfstatus.
     *
     * @return Status
     */
    public BattleOutcome outcome() {
        return outcome;
    }

    /**
     * Liefert die Anzahl abgeschlossener Spielzüge.
     *
     * @return Zugzähler
     */
    public int turn() {
        return turn;
    }

    /**
     * Liefert alle registrierten Zauber.
     *
     * @return unveränderliche Zauber-Map
     */
    public Map<String, Spell> spells() {
        return Collections.unmodifiableMap(spells);
    }

    /**
     * Berechnet den Elementar-Schaden für beliebige {@link DamageType}-Arten anhand der {@link DamageTypeMatrix}.
     *
     * @param rawDamage  Rohschaden ({@code >= 1})
     * @param targetId   Ziel-Kennung
     * @param damageType Schadenstyp
     * @return Schadensvorschau mit Multiplikator und Endschaden
     */
    public DamagePreview previewDamage(int rawDamage, String targetId, DamageType damageType) {
        if (rawDamage < 1) {
            throw new IllegalArgumentException("rawDamage < 1: " + rawDamage);
        }
        Objects.requireNonNull(targetId, "targetId");
        Objects.requireNonNull(damageType, "damageType");
        DamageTypeMatrix.Affinity affinity = affinities.affinity(targetId, damageType);
        double multiplier = affinities.factor(targetId, damageType);
        int finalDamage;
        if (multiplier == 0.0) {
            finalDamage = 0;
        } else if (multiplier < 0.0) {
            finalDamage = -(int) Math.round(rawDamage * (-multiplier));
        } else {
            finalDamage = Math.max(1, (int) Math.round(rawDamage * multiplier));
        }
        return new DamagePreview(rawDamage, damageType, affinity, multiplier, finalDamage);
    }

    /**
     * Berechnet die aktuelle Fluchtchance in Prozent ({@code 15..95}) aus dem Geschwindigkeitsvergleich.
     *
     * @return Fluchtchance in Prozent
     */
    public int fleeChancePercent() {
        int maxEnemySpeed = 1;
        for (Fighter enemy : enemies.values()) {
            if (enemy.isAlive()) {
                maxEnemySpeed = Math.max(maxEnemySpeed, enemy.speed());
            }
        }
        return Math.clamp(50 + (hero.speed() - maxEnemySpeed) * 5, 15, 95);
    }

    /**
     * Führt einen Standardangriff des Helden auf {@code targetId} aus.
     *
     * @param targetId Gegner-ID
     * @return Aktionsergebnis
     */
    public TurnResult playerAttack(String targetId) {
        if (outcome != BattleOutcome.ONGOING) {
            return rejected(hero.id(), ActionKind.ATTACK, targetId, "Kampf bereits beendet.");
        }
        Fighter target = enemy(targetId);
        if (!target.isAlive()) {
            return rejected(hero.id(), ActionKind.ATTACK, targetId, "Ziel bereits besiegt.");
        }
        int raw = Math.max(1, hero.attack() - target.defense() / 2);
        DamagePreview preview = previewDamage(raw, target.id(), hero.weaponType());
        applyDamage(target, preview.finalDamage());
        turn++;
        updateOutcome();
        return new TurnResult(hero.id(), ActionKind.ATTACK, target.id(), preview.damageType(),
                preview.multiplier(), preview.finalDamage(), true, outcome,
                hero.name() + " greift " + target.name() + " an (" + preview.finalDamage() + ").");
    }

    /**
     * Wirkt einen registrierten Elementar-Zauber des Helden auf {@code targetId}.
     *
     * @param spellId  Zauber-ID
     * @param targetId Gegner-ID
     * @return Aktionsergebnis
     */
    public TurnResult playerCastMagic(String spellId, String targetId) {
        if (outcome != BattleOutcome.ONGOING) {
            return rejected(hero.id(), ActionKind.MAGIC, targetId, "Kampf bereits beendet.");
        }
        Spell spell = spells.get(spellId);
        if (spell == null) {
            throw new IllegalArgumentException("Unbekannter Zauber: " + spellId);
        }
        Fighter target = enemy(targetId);
        if (!target.isAlive()) {
            return rejected(hero.id(), ActionKind.MAGIC, targetId, "Ziel bereits besiegt.");
        }
        if (hero.mp() < spell.mpCost()) {
            return rejected(hero.id(), ActionKind.MAGIC, targetId, "Nicht genug MP für " + spell.name() + ".");
        }
        hero.setMp(hero.mp() - spell.mpCost());
        int raw = Math.max(1, spell.basePower() + hero.magic() - target.defense() / 2);
        DamagePreview preview = previewDamage(raw, target.id(), spell.element());
        applyDamage(target, preview.finalDamage());
        turn++;
        updateOutcome();
        return new TurnResult(hero.id(), ActionKind.MAGIC, target.id(), preview.damageType(),
                preview.multiplier(), preview.finalDamage(), true, outcome,
                hero.name() + " wirkt " + spell.name() + " auf " + target.name()
                        + " (" + preview.finalDamage() + ", x" + preview.multiplier() + ").");
    }

    /**
     * Nutzt einen Gegenstand aus dem Kampfvorrat zur Heilung von HP/MP des Helden.
     *
     * @param itemId Gegenstands-ID
     * @return Aktionsergebnis
     */
    public TurnResult playerUseItem(String itemId) {
        if (outcome != BattleOutcome.ONGOING) {
            return rejected(hero.id(), ActionKind.ITEM, hero.id(), "Kampf bereits beendet.");
        }
        Item item = items.get(itemId);
        int count = itemCounts.getOrDefault(itemId, 0);
        if (item == null || count <= 0) {
            return rejected(hero.id(), ActionKind.ITEM, hero.id(), "Kein Vorrat für Item: " + itemId);
        }
        itemCounts.put(itemId, count - 1);
        int beforeHp = hero.hp();
        int beforeMp = hero.mp();
        hero.setHp(beforeHp + item.healHp());
        hero.setMp(beforeMp + item.restoreMp());
        int restored = (hero.hp() - beforeHp) + (hero.mp() - beforeMp);
        turn++;
        return new TurnResult(hero.id(), ActionKind.ITEM, hero.id(), null, 1.0, restored, true, outcome,
                hero.name() + " nutzt " + item.name() + " (+" + (hero.hp() - beforeHp) + " HP, +"
                        + (hero.mp() - beforeMp) + " MP).");
    }

    /**
     * Versucht aus dem Kampf zu fliehen (deterministisch über {@link SeededRandom}).
     *
     * @return Aktionsergebnis ({@code succeeded == true} bei gelungener Flucht)
     */
    public TurnResult playerFlee() {
        if (outcome != BattleOutcome.ONGOING) {
            return rejected(hero.id(), ActionKind.FLEE, hero.id(), "Kampf bereits beendet.");
        }
        turn++;
        int roll = random.nextInt(100);
        int chance = fleeChancePercent();
        if (roll < chance) {
            outcome = BattleOutcome.FLED;
            return new TurnResult(hero.id(), ActionKind.FLEE, hero.id(), null, 1.0, chance, true, outcome,
                    hero.name() + " ist erfolgreich geflohen.");
        }
        return new TurnResult(hero.id(), ActionKind.FLEE, hero.id(), null, 1.0, chance, false, outcome,
                "Flucht fehlgeschlagen (" + chance + "% Chance).");
    }

    /**
     * Führt die Gegenangriffe aller lebenden Gegner auf den Helden aus.
     *
     * @return Ergebnisse der Gegnerzüge
     */
    public List<TurnResult> enemyTurn() {
        if (outcome != BattleOutcome.ONGOING) {
            return List.of();
        }
        List<TurnResult> results = new ArrayList<>();
        for (Fighter enemy : enemies.values()) {
            if (!enemy.isAlive() || outcome != BattleOutcome.ONGOING) {
                continue;
            }
            int raw = Math.max(1, enemy.attack() - hero.defense() / 2);
            DamagePreview preview = previewDamage(raw, hero.id(), enemy.weaponType());
            applyDamage(hero, preview.finalDamage());
            updateOutcome();
            results.add(new TurnResult(enemy.id(), ActionKind.ATTACK, hero.id(), preview.damageType(),
                    preview.multiplier(), preview.finalDamage(), true, outcome,
                    enemy.name() + " trifft " + hero.name() + " (" + preview.finalDamage() + ")."));
        }
        return List.copyOf(results);
    }

    /**
     * Führt eine Spieleraktion aus und lässt bei laufendem Kampf anschließend die Gegner handeln.
     *
     * @param kind        Aktionsart
     * @param actionParam Zauber- oder Item-ID (bei Angriff/Flucht ignoriert)
     * @param targetId    Ziel-ID (bei Item/Flucht ignoriert)
     * @return chronologische Ergebnisse der Runde
     */
    public List<TurnResult> executeRound(ActionKind kind, String actionParam, String targetId) {
        Objects.requireNonNull(kind, "kind");
        TurnResult player = switch (kind) {
            case ATTACK -> playerAttack(targetId);
            case MAGIC -> playerCastMagic(actionParam, targetId);
            case ITEM -> playerUseItem(actionParam);
            case FLEE -> playerFlee();
        };
        List<TurnResult> round = new ArrayList<>();
        round.add(player);
        boolean enemyResponds = outcome == BattleOutcome.ONGOING && (player.succeeded() || kind == ActionKind.FLEE);
        if (enemyResponds) {
            round.addAll(enemyTurn());
        }
        return List.copyOf(round);
    }

    /**
     * Überträgt die aktuellen Kampfwerte als primitive Schlüssel in einen {@link StateStore}.
     *
     * @param state  Spielzustand
     * @param prefix Schlüsselpräfix (z. B. {@code "battle_"})
     */
    public void syncToState(StateStore state, String prefix) {
        Objects.requireNonNull(state, "state");
        String p = prefix == null ? "" : prefix;
        state.set(p + "hero_hp", hero.hp());
        state.set(p + "hero_mp", hero.mp());
        state.set(p + "outcome", outcome.name());
        state.set(p + "turn", turn);
        int totalEnemyHp = 0;
        for (Fighter enemy : enemies.values()) {
            totalEnemyHp += enemy.hp();
        }
        state.set(p + "enemy_hp", totalEnemyHp);
    }

    private static void applyDamage(Fighter target, int damage) {
        long next = DamageTypeMatrix.applyToHp(damage, target.hp(), target.maxHp());
        target.setHp((int) next);
    }

    private void updateOutcome() {
        if (!hero.isAlive()) {
            outcome = BattleOutcome.DEFEAT;
            return;
        }
        boolean anyEnemyAlive = false;
        for (Fighter enemy : enemies.values()) {
            if (enemy.isAlive()) {
                anyEnemyAlive = true;
                break;
            }
        }
        if (!anyEnemyAlive) {
            outcome = BattleOutcome.VICTORY;
        }
    }

    private TurnResult rejected(String actorId, ActionKind kind, String targetId, String message) {
        return new TurnResult(actorId, kind, targetId, null, 1.0, 0, false, outcome, message);
    }
}
