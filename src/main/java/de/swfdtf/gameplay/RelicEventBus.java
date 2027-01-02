package de.swfdtf.gameplay;

import de.swfdtf.gameplay.CardCombatEngine.Apply;
import de.swfdtf.gameplay.CardCombatEngine.Card;
import de.swfdtf.gameplay.CardCombatEngine.Damage;
import de.swfdtf.gameplay.CardCombatEngine.Draw;
import de.swfdtf.gameplay.CardCombatEngine.Effect;
import de.swfdtf.gameplay.CardCombatEngine.Side;
import de.swfdtf.gameplay.CardCombatEngine.Status;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Relikt-Trigger-Bus und Karten-Upgrade-System für {@code CARD_DECKBUILDER} ({@code #3068}): führt passive
 * Relikt-Effekte an den Haken {@link Hook#ON_COMBAT_START}, {@link Hook#ON_CARD_PLAY}, {@link Hook#ON_TURN_END}
 * und {@link Hook#ON_SHUFFLE} in deterministischer Reihenfolge (Priorität aufsteigend, dann Registrierungsreihenfolge)
 * aus und ermöglicht das gezielte Aufwerten von {@link Card}-Instanzen inklusive dynamischer Tooltip-Aktualisierung.
 */
public final class RelicEventBus {

    /** Lebenszyklus-Haken für passive Relikt-Effekte. */
    public enum Hook {
        /** Zu Beginn eines Kampfes. */
        ON_COMBAT_START,
        /** Beim Ausspielen einer Karte. */
        ON_CARD_PLAY,
        /** Am Ende des Spielerzugs. */
        ON_TURN_END,
        /** Beim Neumischen des Ablagestapels in den Nachziehstapel. */
        ON_SHUFFLE
    }

    /**
     * Funktionaler Auslöser eines Relikts für einen Haken.
     */
    @FunctionalInterface
    public interface RelicHandler {
        /**
         * Führt den Relikteffekt im übergebenen Kontext aus.
         *
         * @param context aktueller Relikt-Kontext
         */
        void trigger(RelicContext context);
    }

    /**
     * Passives Relikt mit deterministischer Auslösepriorität und registrierten Haken-Handlern.
     *
     * @param id          eindeutige Relikt-ID
     * @param name        Anzeigename
     * @param description Beschreibungstext
     * @param priority    Ausführungsreihenfolge (kleinere Werte werden zuerst ausgeführt)
     * @param handlers    Zuordnung Haken → Effekt-Handler
     */
    public record Relic(String id, String name, String description, int priority, Map<Hook, RelicHandler> handlers) {
        /** Prüft Pflichtfelder und kopiert die Handler-Map unveränderlich. */
        public Relic {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Relikt-ID darf nicht leer sein");
            }
            name = name == null || name.isBlank() ? id : name;
            description = description == null ? "" : description;
            EnumMap<Hook, RelicHandler> copy = new EnumMap<>(Hook.class);
            copy.putAll(Objects.requireNonNull(handlers, "handlers"));
            handlers = Map.copyOf(copy);
        }
    }

    /**
     * Veränderbarer Auslösekontext, über den Relikte Kampf-Boni und Ereignisse akkumulieren oder direkt auf eine
     * {@link CardCombatEngine} anwenden.
     */
    public static final class RelicContext {

        private final Hook hook;
        private final int turn;
        private final Card playedCard;
        private final CardCombatEngine combatEngine;
        private final List<String> triggeredRelicIds = new ArrayList<>();
        private final List<String> notes = new ArrayList<>();
        private int bonusBlock;
        private int bonusDamage;
        private int bonusStrength;
        private int bonusDraw;
        private int bonusHeal;

        /**
         * Erzeugt einen Kontext für ein Relikt-Ereignis.
         *
         * @param hook         ausgelöster Haken
         * @param turn         aktuelle Zugnummer
         * @param playedCard   gespielte Karte (nur bei {@link Hook#ON_CARD_PLAY}, sonst {@code null})
         * @param combatEngine optionale aktive {@link CardCombatEngine} (kann {@code null} sein)
         */
        public RelicContext(Hook hook, int turn, Card playedCard, CardCombatEngine combatEngine) {
            this.hook = Objects.requireNonNull(hook, "hook");
            this.turn = turn;
            this.playedCard = playedCard;
            this.combatEngine = combatEngine;
        }

        /**
         * Gewährt dem Spieler zusätzlichen Block (wird bei vorhandener Engine sofort angewendet).
         *
         * @param amount Blockpunkte ({@code >= 0})
         */
        public void addBlock(int amount) {
            if (amount > 0) {
                bonusBlock += amount;
                if (combatEngine != null) {
                    combatEngine.applyStatus(Side.PLAYER, Status.BLOCK, amount);
                }
            }
        }

        /**
         * Vermerkt Bonusschaden durch ein Relikt.
         *
         * @param amount Schadenspunkte ({@code >= 0})
         */
        public void addBonusDamage(int amount) {
            if (amount > 0) {
                bonusDamage += amount;
            }
        }

        /**
         * Gewährt dem Spieler zusätzliche Stärke (wird bei vorhandener Engine sofort angewendet).
         *
         * @param stacks Stärkestapel ({@code >= 0})
         */
        public void addStrength(int stacks) {
            if (stacks > 0) {
                bonusStrength += stacks;
                if (combatEngine != null) {
                    combatEngine.applyStatus(Side.PLAYER, Status.STRENGTH, stacks);
                }
            }
        }

        /**
         * Vermerkt zusätzliche gezogene Karten.
         *
         * @param count Kartenanzahl ({@code >= 0})
         */
        public void addBonusDraw(int count) {
            if (count > 0) {
                bonusDraw += count;
            }
        }

        /**
         * Vermerkt zusätzliche Heilung.
         *
         * @param amount Lebenspunkte ({@code >= 0})
         */
        public void addHeal(int amount) {
            if (amount > 0) {
                bonusHeal += amount;
            }
        }

        /**
         * Protokolliert eine lesbare Relikt-Notiz.
         *
         * @param note Hinweistext
         */
        public void log(String note) {
            if (note != null && !note.isBlank()) {
                notes.add(note);
            }
        }

        /**
         * Liefert den ausgelösten Haken.
         *
         * @return Haken
         */
        public Hook hook() {
            return hook;
        }

        /**
         * Liefert die Zugnummer.
         *
         * @return Zugnummer
         */
        public int turn() {
            return turn;
        }

        /**
         * Liefert die gespielte Karte oder {@code null}.
         *
         * @return gespielte Karte
         */
        public Card playedCard() {
            return playedCard;
        }

        /**
         * Liefert die angebundene Kampf-Engine oder {@code null}.
         *
         * @return Kampf-Engine
         */
        public CardCombatEngine combatEngine() {
            return combatEngine;
        }

        /**
         * Liefert die IDs der ausgelösten Relikte in exakter Ausführungsreihenfolge.
         *
         * @return Relikt-IDs
         */
        public List<String> triggeredRelicIds() {
            return List.copyOf(triggeredRelicIds);
        }

        /**
         * Liefert die protokollierten Notizen.
         *
         * @return Notizen
         */
        public List<String> notes() {
            return List.copyOf(notes);
        }

        /**
         * Liefert den angesammelten Bonus-Block.
         *
         * @return Block
         */
        public int bonusBlock() {
            return bonusBlock;
        }

        /**
         * Liefert den angesammelten Bonusschaden.
         *
         * @return Schaden
         */
        public int bonusDamage() {
            return bonusDamage;
        }

        /**
         * Liefert die angesammelte Bonus-Stärke.
         *
         * @return Stärke
         */
        public int bonusStrength() {
            return bonusStrength;
        }

        /**
         * Liefert die angesammelte Bonus-Kartenziehung.
         *
         * @return Kartenanzahl
         */
        public int bonusDraw() {
            return bonusDraw;
        }

        /**
         * Liefert die angesammelte Heilung.
         *
         * @return Heilung
         */
        public int bonusHeal() {
            return bonusHeal;
        }

        private void recordTriggered(String relicId) {
            triggeredRelicIds.add(relicId);
        }
    }

    /**
     * Upgrade-Spezifikation einer Karte inklusive dynamischer Tooltip-Vorlage mit Platzhaltern
     * ({@code {damage}}, {@code {block}}, {@code {draw}}, {@code {stacks}}, {@code {cost}}).
     *
     * @param displayName      Basisname der Karte (aufgewertet wird {@code "+"} angehängt)
     * @param costDelta        Änderung der Energiekosten (z. B. {@code -1})
     * @param damageDelta      Erhöhung jedes {@link Damage}-Effekts
     * @param blockDelta       Erhöhung jedes {@link Status#BLOCK}-Effekts
     * @param statusStackDelta Erhöhung nicht-Block-{@link Apply}-Stapel (z. B. {@code WEAK}, {@code VULNERABLE},
     *                         {@code POISON})
     * @param drawDelta        Erhöhung jedes {@link Draw}-Effekts
     * @param upgradedExhausts optional neuer Exhaust-Wert ({@code null} behält den bisherigen Wert)
     * @param tooltipTemplate  dynamische Tooltip-Vorlage
     */
    public record CardUpgradeSpec(
            String displayName,
            int costDelta,
            int damageDelta,
            int blockDelta,
            int statusStackDelta,
            int drawDelta,
            Boolean upgradedExhausts,
            String tooltipTemplate
    ) {
        /** Prüft die Pflichtfelder. */
        public CardUpgradeSpec {
            if (displayName == null || displayName.isBlank()) {
                throw new IllegalArgumentException("Anzeigename darf nicht leer sein");
            }
            tooltipTemplate = tooltipTemplate == null ? "" : tooltipTemplate;
        }
    }

    /**
     * Ansicht einer Karte inklusive aktuellem Upgrade-Level und dynamisch aufgelöstem Tooltip.
     *
     * @param card         Karteninstanz mit aktuellen Werten
     * @param displayName  Anzeigename (mit {@code "+"} nach Upgrade)
     * @param upgradeLevel aktuelle Ausbaustufe ({@code 0} = Basis, {@code >= 1} = aufgewertet)
     * @param tooltip      dynamisch aus den aktuellen Kartenwerten berechneter Tooltip-Text
     */
    public record UpgradedCardView(Card card, String displayName, int upgradeLevel, String tooltip) {
    }

    private record RegisteredRelic(Relic relic, long registrationOrder) {
    }

    private final Map<String, RegisteredRelic> relics = new LinkedHashMap<>();
    private final Map<String, CardUpgradeSpec> upgradeSpecs = new LinkedHashMap<>();
    private long nextOrder;

    /** Erzeugt einen neuen Relikt-Bus mit den Standard-Upgrade-Spezifikationen der Starter-Karten. */
    public RelicEventBus() {
        registerDefaultStarterUpgrades();
    }

    /**
     * Registriert ein Relikt am Bus. Bei identischer ID wird die vorherige Registrierung ersetzt.
     *
     * @param relic Relikt
     */
    public void register(Relic relic) {
        Objects.requireNonNull(relic, "relic");
        relics.put(relic.id(), new RegisteredRelic(relic, nextOrder++));
    }

    /**
     * Entfernt ein Relikt anhand seiner ID.
     *
     * @param relicId Relikt-ID
     * @return {@code true}, wenn entfernt
     */
    public boolean unregister(String relicId) {
        return relics.remove(relicId) != null;
    }

    /**
     * Liefert alle registrierten Relikte in ihrer deterministischen Ausführungsreihenfolge.
     *
     * @return sortierte Reliktliste
     */
    public List<Relic> relics() {
        return orderedRelics().stream().map(RegisteredRelic::relic).toList();
    }

    /**
     * Löst alle für {@code hook} registrierten Relikte in deterministischer Reihenfolge aus.
     *
     * @param hook    auszulösender Haken
     * @param context Relikt-Kontext
     * @return IDs der ausgeführten Relikte in Ausführungsreihenfolge
     */
    public List<String> fire(Hook hook, RelicContext context) {
        Objects.requireNonNull(hook, "hook");
        Objects.requireNonNull(context, "context");
        List<String> executed = new ArrayList<>();
        for (RegisteredRelic entry : orderedRelics()) {
            RelicHandler handler = entry.relic().handlers().get(hook);
            if (handler != null) {
                handler.trigger(context);
                context.recordTriggered(entry.relic().id());
                executed.add(entry.relic().id());
            }
        }
        return List.copyOf(executed);
    }

    /**
     * Komfortmethode für {@link Hook#ON_COMBAT_START}.
     *
     * @param engine optionale Kampf-Engine
     * @return Kontext mit akkumulierten Effekten
     */
    public RelicContext onCombatStart(CardCombatEngine engine) {
        RelicContext ctx = new RelicContext(Hook.ON_COMBAT_START, 0, null, engine);
        fire(Hook.ON_COMBAT_START, ctx);
        return ctx;
    }

    /**
     * Komfortmethode für {@link Hook#ON_CARD_PLAY}.
     *
     * @param turn   aktueller Zug
     * @param card   gespielte Karte
     * @param engine optionale Kampf-Engine
     * @return Kontext mit akkumulierten Effekten
     */
    public RelicContext onCardPlay(int turn, Card card, CardCombatEngine engine) {
        RelicContext ctx = new RelicContext(Hook.ON_CARD_PLAY, turn, card, engine);
        fire(Hook.ON_CARD_PLAY, ctx);
        return ctx;
    }

    /**
     * Komfortmethode für {@link Hook#ON_TURN_END}.
     *
     * @param turn   aktueller Zug
     * @param engine optionale Kampf-Engine
     * @return Kontext mit akkumulierten Effekten
     */
    public RelicContext onTurnEnd(int turn, CardCombatEngine engine) {
        RelicContext ctx = new RelicContext(Hook.ON_TURN_END, turn, null, engine);
        fire(Hook.ON_TURN_END, ctx);
        return ctx;
    }

    /**
     * Komfortmethode für {@link Hook#ON_SHUFFLE}.
     *
     * @param turn   aktueller Zug
     * @param engine optionale Kampf-Engine
     * @return Kontext mit akkumulierten Effekten
     */
    public RelicContext onShuffle(int turn, CardCombatEngine engine) {
        RelicContext ctx = new RelicContext(Hook.ON_SHUFFLE, turn, null, engine);
        fire(Hook.ON_SHUFFLE, ctx);
        return ctx;
    }

    /**
     * Registriert eine Upgrade-Spezifikation für eine Karten-ID.
     *
     * @param cardId Basis-Karten-ID (ohne {@code "+"})
     * @param spec   Upgrade-Regel und Tooltip-Vorlage
     */
    public void registerUpgradeSpec(String cardId, CardUpgradeSpec spec) {
        if (cardId == null || cardId.isBlank()) {
            throw new IllegalArgumentException("Karten-ID darf nicht leer sein");
        }
        upgradeSpecs.put(baseId(cardId), Objects.requireNonNull(spec, "spec"));
    }

    /**
     * Registriert die Standard-Upgrade-Regeln für sämtliche Starter- und Shop-Karten von {@code CARD_DECKBUILDER}.
     */
    public void registerDefaultStarterUpgrades() {
        registerUpgradeSpec("strike", new CardUpgradeSpec(
                "Strike", 0, 3, 0, 0, 0, null, "Fügt {damage} Schaden zu (Kosten: {cost})."));
        registerUpgradeSpec("defend", new CardUpgradeSpec(
                "Defend", 0, 0, 3, 0, 0, null, "Erhalte {block} Block (Kosten: {cost})."));
        registerUpgradeSpec("draw", new CardUpgradeSpec(
                "Draw", 0, 0, 0, 0, 1, null, "Ziehe {draw} Karten (Kosten: {cost})."));
        registerUpgradeSpec("vulnerable", new CardUpgradeSpec(
                "Vulnerable", 0, 0, 0, 1, 0, null, "Verursacht {stacks} Verwundbar (Kosten: {cost})."));
        registerUpgradeSpec("poison", new CardUpgradeSpec(
                "Poison", 0, 0, 0, 2, 0, null, "Verursacht {stacks} Gift (Kosten: {cost})."));
        registerUpgradeSpec("heavy_strike", new CardUpgradeSpec(
                "Heavy Strike", 0, 4, 0, 0, 0, false, "Fügt {damage} Schaden zu (Kosten: {cost})."));
        registerUpgradeSpec("weaken", new CardUpgradeSpec(
                "Weaken", 0, 0, 0, 1, 0, null, "Verursacht {stacks} Schwach (Kosten: {cost})."));
        registerUpgradeSpec("double_strike", new CardUpgradeSpec(
                "Double Strike", 0, 2, 0, 0, 0, null, "Fügt 2× {damage} Schaden zu (Kosten: {cost})."));
        registerUpgradeSpec("guard", new CardUpgradeSpec(
                "Guard", 0, 0, 4, 0, 0, null, "Erhalte {block} Block (Kosten: {cost})."));
        registerUpgradeSpec("insight", new CardUpgradeSpec(
                "Insight", 0, 0, 0, 0, 1, null, "Ziehe {draw} Karten (Kosten: {cost})."));
    }

    /**
     * Erzeugt die aktuelle Tooltip- und Namensansicht einer Karte (unaufgewertet oder bereits aufgewertet).
     *
     * @param card Karte
     * @return Kartenansicht mit dynamisch aufgelöstem Tooltip
     */
    public UpgradedCardView inspectCard(Card card) {
        Objects.requireNonNull(card, "card");
        int level = upgradeLevelOf(card.id());
        String base = baseId(card.id());
        CardUpgradeSpec spec = upgradeSpecs.get(base);
        String name = spec != null ? spec.displayName() : base;
        String displayName = level > 0 ? name + "+".repeat(level) : name;
        String tooltip = formatTooltip(card, spec);
        return new UpgradedCardView(card, displayName, level, tooltip);
    }

    /**
     * Wertet eine Karte gemäß ihrer {@link CardUpgradeSpec} exakt auf und berechnet den aktualisierten Tooltip
     * dynamisch neu.
     *
     * @param card Basis- oder bereits aufgewertete Karte
     * @return aufgewertete Kartenansicht mit erhöhten Werten und aktualisiertem Tooltip
     * @throws IllegalArgumentException wenn keine Upgrade-Spezifikation für die Karten-ID registriert ist
     */
    public UpgradedCardView upgradeCard(Card card) {
        Objects.requireNonNull(card, "card");
        String base = baseId(card.id());
        CardUpgradeSpec spec = upgradeSpecs.get(base);
        if (spec == null) {
            throw new IllegalArgumentException("Keine Upgrade-Spezifikation für Karte: " + card.id());
        }
        int newCost = Math.max(0, card.cost() + spec.costDelta());
        boolean newExhausts = spec.upgradedExhausts() != null ? spec.upgradedExhausts() : card.exhausts();
        List<Effect> upgradedEffects = new ArrayList<>(card.effects().size());
        for (Effect effect : card.effects()) {
            upgradedEffects.add(upgradeEffect(effect, spec));
        }
        String upgradedId = card.id() + "+";
        Card upgraded = new Card(upgradedId, newCost, newExhausts, upgradedEffects);
        return inspectCard(upgraded);
    }

    private static Effect upgradeEffect(Effect effect, CardUpgradeSpec spec) {
        return switch (effect) {
            case Damage d -> new Damage(d.amount() + spec.damageDelta());
            case Apply a -> a.status() == Status.BLOCK
                    ? new Apply(a.side(), a.status(), a.stacks() + spec.blockDelta())
                    : new Apply(a.side(), a.status(), a.stacks() + spec.statusStackDelta());
            case Draw d -> new Draw(d.count() + spec.drawDelta());
            default -> effect;
        };
    }

    private static String formatTooltip(Card card, CardUpgradeSpec spec) {
        int damage = 0;
        int block = 0;
        int draw = 0;
        int stacks = 0;
        for (Effect effect : card.effects()) {
            if (effect instanceof Damage d && damage == 0) {
                damage = d.amount();
            } else if (effect instanceof Apply a) {
                if (a.status() == Status.BLOCK) {
                    block += a.stacks();
                } else {
                    stacks += a.stacks();
                }
            } else if (effect instanceof Draw d) {
                draw += d.count();
            }
        }
        String template = (spec != null && !spec.tooltipTemplate().isBlank())
                ? spec.tooltipTemplate()
                : "Kosten: {cost}, Schaden: {damage}, Block: {block}, Ziehen: {draw}, Stapel: {stacks}";
        return template
                .replace("{damage}", Integer.toString(damage))
                .replace("{block}", Integer.toString(block))
                .replace("{draw}", Integer.toString(draw))
                .replace("{stacks}", Integer.toString(stacks))
                .replace("{cost}", Integer.toString(card.cost()));
    }

    private List<RegisteredRelic> orderedRelics() {
        List<RegisteredRelic> list = new ArrayList<>(relics.values());
        list.sort(Comparator.comparingInt((RegisteredRelic r) -> r.relic().priority())
                .thenComparingLong(RegisteredRelic::registrationOrder));
        return list;
    }

    private static String baseId(String id) {
        int idx = id.indexOf('+');
        return idx >= 0 ? id.substring(0, idx) : id;
    }

    private static int upgradeLevelOf(String id) {
        int count = 0;
        for (int i = id.length() - 1; i >= 0 && id.charAt(i) == '+'; i--) {
            count++;
        }
        return count;
    }
}
