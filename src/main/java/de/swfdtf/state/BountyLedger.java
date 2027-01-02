package de.swfdtf.state;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Kopfgeld und Vergebung über dem {@link FactionReputationSystem} ({@code #4477}): Delikte kosten Ruf und setzen ein
 * Kopfgeld; Bezahlen gibt beides zurück, Kleindelikte verjähren.
 */
public final class BountyLedger {

    /** Haltung einer Fraktion gegenüber dem Spieler. */
    public enum Standing {
        /** Feindlich: Kopfgeld offen oder Ruf zu niedrig. */
        HOSTILE,
        /** Neutral. */
        NEUTRAL,
        /** Freundlich. */
        FRIENDLY
    }

    private static final class Record {
        int bounty;
        int owed;
        int petty;
        double pettyDecay;
    }

    private final FactionReputationSystem reputation;
    private final double pettyRecoveryPerHour;
    private final Map<String, Record> records = new HashMap<>();

    /**
     * Buch über einem Rufsystem.
     *
     * @param reputation           Rufsystem
     * @param pettyRecoveryPerHour Rufpunkte, die je Spielstunde bei Kleindelikten zurückkommen
     */
    public BountyLedger(FactionReputationSystem reputation, double pettyRecoveryPerHour) {
        this.reputation = Objects.requireNonNull(reputation, "reputation");
        this.pettyRecoveryPerHour = pettyRecoveryPerHour;
    }

    /**
     * Ein Delikt gegen eine Fraktion.
     *
     * @param faction Fraktion
     * @param penalty Rufverlust {@code > 0}
     * @param bounty  Kopfgeld, {@code 0} für ein Kleindelikt ohne Fahndung
     */
    public void commit(String faction, int penalty, int bounty) {
        if (penalty <= 0 || bounty < 0) {
            throw new IllegalArgumentException("penalty must be positive, bounty not negative");
        }
        int before = reputation.reputation(faction);
        reputation.change(faction, -penalty);
        int lost = before - reputation.reputation(faction);
        Record record = records.computeIfAbsent(faction, k -> new Record());
        if (bounty > 0) {
            record.bounty += bounty;
            record.owed += lost;
        } else {
            record.petty += lost;
        }
    }

    /**
     * Offenes Kopfgeld.
     *
     * @param faction Fraktion
     * @return Betrag
     */
    public int bounty(String faction) {
        Record record = records.get(faction);
        return record == null ? 0 : record.bounty;
    }

    /**
     * Bezahlt das ganze Kopfgeld; der dadurch verlorene Ruf kommt zurück.
     *
     * @param faction Fraktion
     * @param money   verfügbares Geld
     * @return Restgeld, unverändert wenn es nicht reicht
     */
    public int payBounty(String faction, int money) {
        Record record = records.get(faction);
        if (record == null || record.bounty == 0 || money < record.bounty) {
            return money;
        }
        int rest = money - record.bounty;
        reputation.change(faction, record.owed);
        record.bounty = 0;
        record.owed = 0;
        return rest;
    }

    /**
     * Lässt Spielzeit vergehen; Ruf aus Kleindelikten erholt sich.
     *
     * @param hours Spielstunden
     */
    public void elapse(double hours) {
        records.forEach((faction, record) -> {
            if (record.petty == 0) {
                record.pettyDecay = 0;
                return;
            }
            record.pettyDecay += hours * pettyRecoveryPerHour;
            int back = (int) Math.min(record.petty, Math.floor(record.pettyDecay));
            if (back > 0) {
                record.pettyDecay -= back;
                record.petty -= back;
                reputation.change(faction, back);
            }
        });
    }

    /**
     * Haltung der Fraktion.
     *
     * @param faction Fraktion
     * @return Haltung
     */
    public Standing standing(String faction) {
        FactionReputationSystem.Tier tier = reputation.tier(faction);
        if (bounty(faction) > 0 || tier == FactionReputationSystem.Tier.HOSTILE) {
            return Standing.HOSTILE;
        }
        return tier == FactionReputationSystem.Tier.NEUTRAL ? Standing.NEUTRAL : Standing.FRIENDLY;
    }
}
