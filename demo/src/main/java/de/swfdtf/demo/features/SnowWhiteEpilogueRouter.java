package de.swfdtf.demo.features;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Schneewittchen-Epilog-Verzweigungsmatrix ({@code #3044}): wertet Mine-Geheimnisse, Bosskampf-Taktik (Gnade vs.
 * Zerschlagung) und Zwergen-Affinität zu vier eigenständigen Nachspiel-Kapiteln aus.
 *
 * <p>Regel: {@code verbunden = Affinität + (Geheimnisse >= 2 ? 1 : 0) >= 3}. Verbunden und Gnade ergibt
 * {@link Epilogue#HERZ_DER_BERGE}, verbunden und Zerschlagung {@link Epilogue#KRISTALLKRONE}, nicht verbunden und
 * Gnade {@link Epilogue#STILLE_WAHRHEIT}, nicht verbunden und Zerschlagung {@link Epilogue#GLANZ_DER_MINE}. Das
 * Skript {@code demo/akt2/kapitel/07_epilog_matrix.vjava} implementiert dieselbe Regel.</p>
 */
public final class SnowWhiteEpilogueRouter {

    /** Affinitätsschwelle (inklusive Geheimnis-Bonus) für „verbunden“. */
    public static final int BOND_THRESHOLD = 3;
    /** Anzahl Mine-Geheimnisse, ab der die Zwerge Vertrauen schenken (+1 Affinität). */
    public static final int SECRETS_BONUS_THRESHOLD = 2;

    /** Bosskampf-Taktik. */
    public enum Tactic {
        /** Gnade: Zwergenhilfe, Versöhnung. */
        MERCY("gnade"),
        /** Zerschlagung: Spiegel wird zerschlagen. */
        SMASH("zerschlagung");

        private final String id;

        Tactic(String id) {
            this.id = id;
        }

        /**
         * Liefert die Skript-Kennung (Variable {@code boss_taktik}).
         *
         * @return Kennung
         */
        public String id() {
            return id;
        }

        /**
         * Löst eine Skript-Kennung auf; unbekannte oder fehlende Werte ({@code keine}) gelten als Gnade.
         *
         * @param id Kennung oder {@code null}
         * @return Taktik
         */
        public static Tactic fromId(String id) {
            return "zerschlagung".equals(id == null ? null : id.toLowerCase(Locale.ROOT)) ? SMASH : MERCY;
        }
    }

    /** Die vier Nachspiel-Kapitel. */
    public enum Epilogue {
        /** Gnade bei starker Zwergenbindung. */
        HERZ_DER_BERGE("herz_der_berge", "akt2_epilog_herz_der_berge"),
        /** Zerschlagung bei starker Zwergenbindung. */
        KRISTALLKRONE("kristallkrone", "akt2_epilog_kristallkrone"),
        /** Gnade bei schwacher Zwergenbindung. */
        STILLE_WAHRHEIT("stille_wahrheit", "akt2_epilog_stille_wahrheit"),
        /** Zerschlagung bei schwacher Zwergenbindung. */
        GLANZ_DER_MINE("glanz_der_mine", "akt2_epilog_glanz_der_mine");

        private final String id;
        private final String label;

        Epilogue(String id, String label) {
            this.id = id;
            this.label = label;
        }

        /**
         * Liefert die Kennung (Wert von {@code epilog_ende}).
         *
         * @return Kennung
         */
        public String id() {
            return id;
        }

        /**
         * Liefert das vJava-Label des Kapitels.
         *
         * @return Label
         */
        public String label() {
            return label;
        }
    }

    /**
     * Eingabe-Flags der Matrix.
     *
     * @param secrets  gefundene Mine-Geheimnisse ({@code >= 0})
     * @param tactic   Bosskampf-Taktik
     * @param affinity Zwergen-Affinität ({@code >= 0})
     */
    public record Flags(int secrets, Tactic tactic, int affinity) {

        /** Validiert die Flags. */
        public Flags {
            Objects.requireNonNull(tactic, "tactic");
            if (secrets < 0 || affinity < 0) {
                throw new IllegalArgumentException("secrets und affinity müssen >= 0 sein");
            }
        }
    }

    private SnowWhiteEpilogueRouter() {
    }

    /**
     * Prüft, ob die Zwerge Schneewittchen so vertrauen, dass sie ihr Herz öffnen.
     *
     * @param flags Flags
     * @return {@code true}, wenn verbunden
     */
    public static boolean isBonded(Flags flags) {
        int trust = flags.affinity() + (flags.secrets() >= SECRETS_BONUS_THRESHOLD ? 1 : 0);
        return trust >= BOND_THRESHOLD;
    }

    /**
     * Wählt das Nachspiel-Kapitel.
     *
     * @param flags Flags
     * @return Epilog
     */
    public static Epilogue route(Flags flags) {
        boolean bonded = isBonded(flags);
        boolean mercy = flags.tactic() == Tactic.MERCY;
        if (bonded) {
            return mercy ? Epilogue.HERZ_DER_BERGE : Epilogue.KRISTALLKRONE;
        }
        return mercy ? Epilogue.STILLE_WAHRHEIT : Epilogue.GLANZ_DER_MINE;
    }

    /**
     * Liest die Flags aus Skript-Variablen ({@code minen_geheimnisse}, {@code boss_taktik},
     * {@code zwergen_affinitaet}); fehlende Werte zählen als {@code 0} bzw. Gnade.
     *
     * @param variables Variablen
     * @return Flags
     */
    public static Flags flagsOf(Map<String, Object> variables) {
        return new Flags(Math.max(0, number(variables.get("minen_geheimnisse"))),
                Tactic.fromId(variables.get("boss_taktik") instanceof String s ? s : null),
                Math.max(0, number(variables.get("zwergen_affinitaet"))));
    }

    private static int number(Object value) {
        return value instanceof Number n ? n.intValue() : 0;
    }
}
