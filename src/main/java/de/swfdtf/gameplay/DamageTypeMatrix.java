package de.swfdtf.gameplay;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Konfigurierbare Elementar-Matrix ({@code #4035}): pro Ziel und {@link DamageType} eine {@link Affinity} mit
 * Faktor. Ohne Eintrag gilt {@link Affinity#NEUTRAL}. {@link DamageType#TRUE} ist nicht konfigurierbar.
 * Nicht thread-sicher.
 */
public final class DamageTypeMatrix {

    /** Affinität eines Ziels gegenüber einem Schadenstyp mit Multiplikator. */
    public enum Affinity {
        /** Normaler Schaden, Faktor 1,0. */
        NEUTRAL(1.0),
        /** Schwäche, Faktor 1,5. */
        WEAKNESS(1.5),
        /** Resistenz, Faktor 0,5. */
        RESISTANCE(0.5),
        /** Immunität, Faktor 0,0. */
        IMMUNITY(0.0),
        /** Absorption, Faktor -1,0: Schaden wird in Heilung umgewandelt. */
        ABSORPTION(-1.0);

        private final double factor;

        Affinity(double factor) {
            this.factor = factor;
        }

        /**
         * Liefert den Multiplikator.
         *
         * @return Faktor
         */
        public double factor() {
            return factor;
        }
    }

    private final Map<String, EnumMap<DamageType, Affinity>> profiles = new HashMap<>();

    /** Erzeugt eine leere Matrix, in der alle Ziele neutral sind. */
    public DamageTypeMatrix() {
    }

    /**
     * Setzt die Affinität eines Ziels gegenüber einem Schadenstyp.
     *
     * @param targetId Ziel-Kennung
     * @param type     Schadenstyp (nicht {@link DamageType#TRUE})
     * @param affinity Affinität
     * @throws IllegalArgumentException wenn {@code type} {@link DamageType#TRUE} ist
     */
    public void setAffinity(String targetId, DamageType type, Affinity affinity) {
        Objects.requireNonNull(targetId, "targetId");
        Objects.requireNonNull(affinity, "affinity");
        if (type == DamageType.TRUE) {
            throw new IllegalArgumentException("Wahrer Schaden ist nicht konfigurierbar");
        }
        profiles.computeIfAbsent(targetId, ignored -> new EnumMap<>(DamageType.class)).put(type, affinity);
    }

    /**
     * Liefert die Affinität eines Ziels gegenüber einem Schadenstyp.
     *
     * @param targetId Ziel-Kennung
     * @param type     Schadenstyp
     * @return Affinität; {@link Affinity#NEUTRAL} für {@link DamageType#TRUE} oder unbekannte Einträge
     */
    public Affinity affinity(String targetId, DamageType type) {
        if (type == DamageType.TRUE) {
            return Affinity.NEUTRAL;
        }
        EnumMap<DamageType, Affinity> profile = profiles.get(targetId);
        return profile == null ? Affinity.NEUTRAL : profile.getOrDefault(type, Affinity.NEUTRAL);
    }

    /**
     * Liefert den Multiplikator eines Ziels gegenüber einem Schadenstyp.
     *
     * @param targetId Ziel-Kennung
     * @param type     Schadenstyp
     * @return Faktor
     */
    public double factor(String targetId, DamageType type) {
        return affinity(targetId, type).factor();
    }

    /**
     * Wendet einen berechneten Schaden auf Lebenspunkte an. Positiver Schaden reduziert die Lebenspunkte (min. 0),
     * negativer Schaden heilt bis höchstens {@code maxHp}.
     *
     * @param damage berechneter Schaden (negativ = Heilung)
     * @param hp     aktuelle Lebenspunkte
     * @param maxHp  maximale Lebenspunkte
     * @return neue Lebenspunkte
     */
    public static long applyToHp(long damage, long hp, long maxHp) {
        if (damage >= 0) {
            return Math.max(0, hp - damage);
        }
        return Math.min(maxHp, hp - damage);
    }
}
