package de.swfdtf.gameplay;

import de.swfdtf.gameplay.CardCombatEngine.Side;
import de.swfdtf.gameplay.CardCombatEngine.Status;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Gegner-Intent-Vorschau für {@code CARD_DECKBUILDER} ({@code #3069}): berechnet für jeden registrierten Gegner
 * den geplanten Angriffsschaden, Block oder Debuff des nächsten Zuges und reflektiert aktive {@link Status#WEAK}-,
 * {@link Status#STRENGTH}- und {@link Status#VULNERABLE}-Modifikatoren aus der {@link CardCombatEngine} in
 * Echtzeit.
 */
public final class EnemyIntentPredictor {

    /** Kategorie der geplanten Gegneraktion. */
    public enum IntentType {
        /** Reiner Angriff. */
        ATTACK,
        /** Reiner Verteidigungs-/Blockzug. */
        BLOCK,
        /** Belegt den Spieler mit einem Debuff. */
        DEBUFF,
        /** Kombinierter Angriff und eigener Block. */
        ATTACK_AND_BLOCK,
        /** Kombinierter Angriff und Debuff. */
        ATTACK_AND_DEBUFF,
        /** Eigener Stärkungs-Buff (z. B. Strength). */
        BUFF
    }

    /**
     * Geplante Rohaktion eines Gegners vor Anwendung von Kampfmodifikatoren.
     *
     * @param type         Intent-Typ
     * @param baseDamage   Grundschaden je Treffer ({@code >= 0})
     * @param hits         Anzahl Treffer ({@code >= 1} bei Angriff, sonst {@code 0})
     * @param blockAmount  geplanter Block ({@code >= 0})
     * @param debuffStatus geplanter Status-Effekt oder {@code null}
     * @param debuffStacks Stapelanzahl des Status-Effekts ({@code >= 0})
     * @param label        optionale Kurzbezeichnung
     */
    public record PlannedIntent(
            IntentType type,
            int baseDamage,
            int hits,
            int blockAmount,
            Status debuffStatus,
            int debuffStacks,
            String label
    ) {
        /** Prüft die Rohwerte. */
        public PlannedIntent {
            Objects.requireNonNull(type, "type");
            if (baseDamage < 0 || hits < 0 || blockAmount < 0 || debuffStacks < 0) {
                throw new IllegalArgumentException("Negative Intent-Werte nicht zulässig");
            }
            label = label == null ? "" : label;
        }

        /**
         * Erzeugt einen Einzelangriff.
         *
         * @param baseDamage Grundschaden ({@code >= 1})
         * @return Angriffs-Intent
         */
        public static PlannedIntent attack(int baseDamage) {
            return new PlannedIntent(IntentType.ATTACK, baseDamage, 1, 0, null, 0, "Angriff");
        }

        /**
         * Erzeugt einen Mehrfachangriff.
         *
         * @param baseDamage Grundschaden je Treffer
         * @param hits       Anzahl Treffer ({@code >= 1})
         * @return Mehrfachangriffs-Intent
         */
        public static PlannedIntent multiAttack(int baseDamage, int hits) {
            return new PlannedIntent(IntentType.ATTACK, baseDamage, Math.max(1, hits), 0, null, 0, "Mehrfachangriff");
        }

        /**
         * Erzeugt einen Block-Intent.
         *
         * @param blockAmount Blockwert
         * @return Block-Intent
         */
        public static PlannedIntent block(int blockAmount) {
            return new PlannedIntent(IntentType.BLOCK, 0, 0, blockAmount, null, 0, "Block");
        }

        /**
         * Erzeugt einen Debuff-Intent.
         *
         * @param status Debuff-Status
         * @param stacks Stapelanzahl
         * @return Debuff-Intent
         */
        public static PlannedIntent debuff(Status status, int stacks) {
            return new PlannedIntent(IntentType.DEBUFF, 0, 0, 0, Objects.requireNonNull(status, "status"),
                    stacks, "Debuff");
        }

        /**
         * Erzeugt einen kombinierten Angriffs- und Block-Intent.
         *
         * @param baseDamage  Grundschaden
         * @param blockAmount Blockwert
         * @return kombinierter Intent
         */
        public static PlannedIntent attackAndBlock(int baseDamage, int blockAmount) {
            return new PlannedIntent(IntentType.ATTACK_AND_BLOCK, baseDamage, 1, blockAmount, null, 0,
                    "Angriff + Block");
        }

        /**
         * Erzeugt einen kombinierten Angriffs- und Debuff-Intent.
         *
         * @param baseDamage Grundschaden
         * @param status     Debuff-Status
         * @param stacks     Stapelanzahl
         * @return kombinierter Intent
         */
        public static PlannedIntent attackAndDebuff(int baseDamage, Status status, int stacks) {
            return new PlannedIntent(IntentType.ATTACK_AND_DEBUFF, baseDamage, 1, 0,
                    Objects.requireNonNull(status, "status"), stacks, "Angriff + Debuff");
        }

        /**
         * Gibt an, ob dieser Intent einen Angriff enthält.
         *
         * @return {@code true} bei Angriffskomponente
         */
        public boolean hasAttack() {
            return hits > 0 && (type == IntentType.ATTACK
                    || type == IntentType.ATTACK_AND_BLOCK
                    || type == IntentType.ATTACK_AND_DEBUFF);
        }
    }

    /**
     * Echtzeit-Vorschau des nächsten Gegnerzugs inklusive angewendeter {@code Weak}- und
     * {@code Strength}-Modifikatoren.
     *
     * @param enemyId               Gegner-ID
     * @param enemyName             Anzeigename
     * @param type                  Intent-Typ
     * @param baseDamage            Grundschaden je Treffer
     * @param effectiveDamagePerHit berechneter Schaden je Treffer nach Modifikatoren
     * @param hits                  Trefferzahl
     * @param totalEffectiveDamage  Gesamtschaden ({@code effectiveDamagePerHit * hits})
     * @param blockAmount           geplanter Block
     * @param debuffStatus          geplanter Debuff oder {@code null}
     * @param debuffStacks          Debuff-Stapel
     * @param weakActive            {@code true}, wenn Gegner aktuell {@link Status#WEAK} ist
     * @param strengthStacks        aktuelle {@link Status#STRENGTH}-Stapel des Gegners
     * @param playerVulnerable      {@code true}, wenn der Spieler aktuell {@link Status#VULNERABLE} ist
     * @param displayText           Anzeigetext für das HUD über dem Gegner
     */
    public record PredictedIntent(
            String enemyId,
            String enemyName,
            IntentType type,
            int baseDamage,
            int effectiveDamagePerHit,
            int hits,
            int totalEffectiveDamage,
            int blockAmount,
            Status debuffStatus,
            int debuffStacks,
            boolean weakActive,
            int strengthStacks,
            boolean playerVulnerable,
            String displayText
    ) {
    }

    private static final class EnemySchedule {
        private final String id;
        private final String name;
        private final List<PlannedIntent> pattern;
        private int turnIndex;

        private EnemySchedule(String id, String name, List<PlannedIntent> pattern) {
            this.id = id;
            this.name = name;
            this.pattern = List.copyOf(pattern);
        }

        private PlannedIntent current() {
            return pattern.get(turnIndex % pattern.size());
        }
    }

    private final Map<String, EnemySchedule> enemies = new LinkedHashMap<>();

    /** Erzeugt einen leeren Intent-Predictor. */
    public EnemyIntentPredictor() {
    }

    /**
     * Registriert einen Gegner mit seinem zyklischen Zugmuster.
     *
     * @param enemyId     eindeutige Gegner-ID
     * @param displayName Anzeigename
     * @param pattern     nicht-leere Liste geplanter Züge
     */
    public void registerEnemy(String enemyId, String displayName, List<PlannedIntent> pattern) {
        if (enemyId == null || enemyId.isBlank()) {
            throw new IllegalArgumentException("Gegner-ID darf nicht leer sein");
        }
        Objects.requireNonNull(pattern, "pattern");
        if (pattern.isEmpty()) {
            throw new IllegalArgumentException("Zugmuster darf nicht leer sein");
        }
        String name = displayName == null || displayName.isBlank() ? enemyId : displayName;
        enemies.put(enemyId, new EnemySchedule(enemyId, name, pattern));
    }

    /**
     * Schaltet den Zugindex eines Gegners um einen Zug weiter.
     *
     * @param enemyId Gegner-ID
     */
    public void advanceTurn(String enemyId) {
        EnemySchedule schedule = requireEnemy(enemyId);
        schedule.turnIndex++;
    }

    /**
     * Schaltet alle registrierten Gegner um einen Zug weiter.
     */
    public void advanceAllTurns() {
        for (EnemySchedule schedule : enemies.values()) {
            schedule.turnIndex++;
        }
    }

    /**
     * Berechnet die Echtzeit-Intent-Vorschau eines Gegners direkt aus dem aktuellen Zustand einer
     * {@link CardCombatEngine} ({@code Weak}, {@code Strength} und {@code Vulnerable}).
     *
     * @param enemyId Gegner-ID
     * @param engine  laufende Kampf-Engine
     * @return berechnete Vorschau
     */
    public PredictedIntent predict(String enemyId, CardCombatEngine engine) {
        Objects.requireNonNull(engine, "engine");
        return predict(
                enemyId,
                engine.stacks(Side.ENEMY, Status.WEAK),
                engine.stacks(Side.ENEMY, Status.STRENGTH),
                engine.stacks(Side.PLAYER, Status.VULNERABLE));
    }

    /**
     * Berechnet die Echtzeit-Intent-Vorschau aller registrierten Gegner aus der {@link CardCombatEngine}.
     *
     * @param engine laufende Kampf-Engine
     * @return Vorschau-Liste in Registrierungsreihenfolge
     */
    public List<PredictedIntent> predictAll(CardCombatEngine engine) {
        Objects.requireNonNull(engine, "engine");
        List<PredictedIntent> out = new ArrayList<>(enemies.size());
        for (String id : enemies.keySet()) {
            out.add(predict(id, engine));
        }
        return List.copyOf(out);
    }

    /**
     * Berechnet die Echtzeit-Intent-Vorschau eines Gegners für explizit übergebene Status-Modifikatoren.
     *
     * @param enemyId                Gegner-ID
     * @param enemyWeakStacks        aktive {@code Weak}-Stapel des Gegners ({@code > 0} = ×3/4)
     * @param enemyStrengthStacks    aktive {@code Strength}-Stapel des Gegners (additiv auf Grundschaden)
     * @param playerVulnerableStacks aktive {@code Vulnerable}-Stapel des Spielers ({@code > 0} = ×3/2)
     * @return berechnete Vorschau
     */
    public PredictedIntent predict(
            String enemyId,
            int enemyWeakStacks,
            int enemyStrengthStacks,
            int playerVulnerableStacks
    ) {
        EnemySchedule schedule = requireEnemy(enemyId);
        PlannedIntent raw = schedule.current();
        boolean weak = enemyWeakStacks > 0;
        boolean vulnerable = playerVulnerableStacks > 0;

        int perHit = 0;
        int total = 0;
        if (raw.hasAttack()) {
            long dmg = Math.max(0L, (long) raw.baseDamage() + enemyStrengthStacks);
            if (weak) {
                dmg = dmg * 3L / 4L;
            }
            if (vulnerable) {
                dmg = dmg * 3L / 2L;
            }
            perHit = (int) dmg;
            total = perHit * raw.hits();
        }
        String text = formatDisplayText(raw, perHit);
        return new PredictedIntent(
                schedule.id,
                schedule.name,
                raw.type(),
                raw.baseDamage(),
                perHit,
                raw.hits(),
                total,
                raw.blockAmount(),
                raw.debuffStatus(),
                raw.debuffStacks(),
                weak,
                enemyStrengthStacks,
                vulnerable,
                text);
    }

    private EnemySchedule requireEnemy(String enemyId) {
        EnemySchedule schedule = enemies.get(Objects.requireNonNull(enemyId, "enemyId"));
        if (schedule == null) {
            throw new IllegalArgumentException("Unbekannter Gegner im IntentPredictor: " + enemyId);
        }
        return schedule;
    }

    private static String formatDisplayText(PlannedIntent raw, int perHit) {
        List<String> parts = new ArrayList<>();
        if (raw.hasAttack()) {
            parts.add(raw.hits() > 1 ? "Angriff: " + perHit + "x" + raw.hits() : "Angriff: " + perHit);
        }
        if (raw.blockAmount() > 0) {
            parts.add("Block: " + raw.blockAmount());
        }
        if (raw.debuffStatus() != null && raw.debuffStacks() > 0) {
            parts.add("Debuff: " + raw.debuffStatus().name() + " (" + raw.debuffStacks() + ")");
        }
        if (parts.isEmpty()) {
            return raw.label().isBlank() ? raw.type().name() : raw.label();
        }
        return String.join(" + ", parts);
    }
}
