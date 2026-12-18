package de.swfdtf.demo.act2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mehrphasen-Spiegel-Bosskampf „Spiegelbild der Eitelkeit“ ({@code #3043}, {@code mirror_boss_encounter}).
 *
 * <p>Zustandsautomat gegen die Spiegelkönigin in drei Phasen mit Ausweichfeldern, Lichtstrahl-Reflektion und
 * Dialog-Unterbrechungen. Er ist das Java-Zwillingsmodell des Skripts
 * {@code demo/akt2/kapitel/06_spiegel_bosskampf.vjava} und verwendet dieselben Variablennamen {@code mb_*}
 * ({@link #variables()}).</p>
 *
 * <p>Regeln: Spieler {@value #PLAYER_HP} Herzen, jede Phase {@value #SHARDS_PER_PHASE} Splitter. Jede Runde zeichnet
 * die Königin ein Gefahrenfeld {@code (phase + runde) % 3}. Züge: {@link #mercy()} (Zwerge helfen, 1 Splitter, keine
 * Gefahr), {@link #smash(int, int)} (selbst zielen: Ausweichfeld wählen, Spiegelwinkel wählen; richtiger Winkel
 * schlägt 2 Splitter, falscher kostet ein Herz; Stehen im Gefahrenfeld kostet ein Herz), {@link #hesitate()}
 * (ein Herz). Nach {@value #MAX_ROUNDS} Runden ohne Entscheidung gilt der Kampf als verloren.</p>
 *
 * <p><b>Lichtstrahl-Reflektion:</b> Der Strahl fällt mit Richtung {@code (1, 0)} ein; ein Spiegel im Winkel
 * {@code θ} wirft ihn nach {@code (cos 2θ, sin 2θ)} zurück ({@link #reflect(double)}). Die Königin steht je Phase
 * in der Richtung {@link #bossDirection(int)}; der richtige Winkel ist {@link #correctAngleDegrees(int)}.</p>
 */
public final class MirrorBossEncounter {

    /** Kennung des Kampfes (Skript-Label). */
    public static final String LABEL = "mirror_boss_encounter";
    /** Herzen des Spielers. */
    public static final int PLAYER_HP = 3;
    /** Anzahl der Phasen. */
    public static final int PHASES = 3;
    /** Spiegelsplitter je Phase. */
    public static final int SHARDS_PER_PHASE = 2;
    /** Anzahl der Ausweichfelder. */
    public static final int FIELDS = 3;
    /** Rundenlimit. */
    public static final int MAX_ROUNDS = 12;
    /** Mögliche Spiegelwinkel in Grad (Menüreihenfolge im Skript). */
    public static final int[] ANGLES_DEGREES = {45, 90, 135};

    /** Ausgang des Kampfes. */
    public enum Outcome {
        /** Alle drei Phasen bestanden. */
        VICTORY("sieg"),
        /** Herzen aufgebraucht oder Rundenlimit erreicht. */
        DEFEAT("niederlage");

        private final String id;

        Outcome(String id) {
            this.id = id;
        }

        /**
         * Liefert die Skript-Kennung ({@code boss_ausgang}).
         *
         * @return Kennung
         */
        public String id() {
            return id;
        }
    }

    /** Taktik, nach der Spieler gekämpft hat. */
    public enum Tactic {
        /** Überwiegend Zwergenhilfe. */
        MERCY("gnade"),
        /** Überwiegend selbst zerschlagen. */
        SMASH("zerschlagung");

        private final String id;

        Tactic(String id) {
            this.id = id;
        }

        /**
         * Liefert die Skript-Kennung ({@code boss_taktik}).
         *
         * @return Kennung
         */
        public String id() {
            return id;
        }
    }

    /** Dialog-Unterbrechungen im Kampf. */
    public enum Interruption {
        /** Die Königin unterbricht beim Phasenwechsel. */
        PHASE_TRANSITION,
        /** Der Spiegel meldet einen Sprung im Glas (einmal je Phase bei 1 Splitter). */
        SHIELD_CRACKS,
        /** Der Zwergenmeister mahnt bei einem Herz (einmal je Kampf). */
        LOW_HEALTH
    }

    private int phase;
    private int shards;
    private int hp;
    private int round;
    private int mercyMoves;
    private int smashMoves;
    private boolean crackAnnounced;
    private boolean warningAnnounced;
    private int hazard;
    private int lastField;
    private int lastAngle;
    private Outcome outcome;
    private final List<Interruption> interruptions = new ArrayList<>();

    /** Erzeugt einen frischen Kampf (Phase 1, volle Herzen). */
    public MirrorBossEncounter() {
        reset();
    }

    /** Setzt den Kampf vollständig auf den Startzustand zurück (keine Reste früherer Kämpfe). */
    public void reset() {
        phase = 1;
        shards = SHARDS_PER_PHASE;
        hp = PLAYER_HP;
        round = 0;
        mercyMoves = 0;
        smashMoves = 0;
        crackAnnounced = false;
        warningAnnounced = false;
        hazard = 0;
        lastField = 0;
        lastAngle = 0;
        outcome = null;
        interruptions.clear();
    }

    /**
     * Liefert das Gefahrenfeld, das die Königin in einer Runde markiert.
     *
     * @param phase Phase {@code 1..3}
     * @param round Rundennummer ab {@code 1}
     * @return Feld {@code 0..2}
     */
    public static int hazardField(int phase, int round) {
        return (phase + round) % FIELDS;
    }

    /**
     * Liefert die Richtung, in der die Königin in einer Phase steht (Einheitsvektor).
     *
     * @param phase Phase {@code 1..3}
     * @return {@code {x, y}} (y-Achse nach unten)
     */
    public static double[] bossDirection(int phase) {
        return switch (phase) {
            case 1 -> new double[]{0, 1};
            case 2 -> new double[]{-1, 0};
            case 3 -> new double[]{0, -1};
            default -> throw new IllegalArgumentException("Phase 1..3 erwartet: " + phase);
        };
    }

    /**
     * Reflektiert den einfallenden Strahl {@code (1, 0)} an einem Spiegel.
     *
     * @param angleDegrees Winkel der Spiegelfläche in Grad
     * @return ausfallende Richtung {@code {cos 2θ, sin 2θ}}
     */
    public static double[] reflect(double angleDegrees) {
        double twice = Math.toRadians(2 * angleDegrees);
        return new double[]{Math.cos(twice), Math.sin(twice)};
    }

    /**
     * Berechnet aus der Geometrie den Spiegelwinkel, der den Strahl zur Königin lenkt.
     *
     * @param phase Phase {@code 1..3}
     * @return Winkel in Grad ({@code 45}, {@code 90} oder {@code 135})
     */
    public static int correctAngleDegrees(int phase) {
        double[] boss = bossDirection(phase);
        double theta = Math.toDegrees(Math.atan2(boss[1], boss[0])) / 2.0;
        int degrees = (int) Math.round(((theta % 180) + 180) % 180);
        double[] out = reflect(degrees);
        if (Math.abs(out[0] - boss[0]) > 1e-9 || Math.abs(out[1] - boss[1]) > 1e-9) {
            throw new IllegalStateException("Kein Spiegelwinkel lenkt den Strahl in Phase " + phase);
        }
        return degrees;
    }

    /**
     * Liefert den Menüindex des richtigen Winkels ({@link #ANGLES_DEGREES}).
     *
     * @param phase Phase {@code 1..3}
     * @return Index {@code 0..2}
     */
    public static int correctAngleIndex(int phase) {
        int degrees = correctAngleDegrees(phase);
        for (int i = 0; i < ANGLES_DEGREES.length; i++) {
            if (ANGLES_DEGREES[i] == degrees) {
                return i;
            }
        }
        throw new IllegalStateException("Winkel " + degrees + " nicht im Menü");
    }

    /** Zug „Zwerge helfen“ (Gnade): ein Splitter, keine Gefahr. */
    public void mercy() {
        requireRunning();
        startRound();
        shards -= 1;
        mercyMoves++;
        resolve();
    }

    /**
     * Zug „selbst zielen“ (Zerschlagung).
     *
     * @param field      gewähltes Ausweichfeld {@code 0..2}
     * @param angleIndex gewählter Spiegelwinkel, Index in {@link #ANGLES_DEGREES}
     */
    public void smash(int field, int angleIndex) {
        requireRunning();
        if (field < 0 || field >= FIELDS || angleIndex < 0 || angleIndex >= ANGLES_DEGREES.length) {
            throw new IllegalArgumentException("Feld/Winkel außerhalb des Bereichs");
        }
        startRound();
        smashMoves++;
        lastField = field;
        lastAngle = angleIndex;
        if (field == hazard) {
            hp -= 1;
        }
        if (angleIndex == correctAngleIndex(phase)) {
            shards -= 2;
        } else {
            hp -= 1;
        }
        resolve();
    }

    /** Zug „zögern“: ein Herz Schaden. */
    public void hesitate() {
        requireRunning();
        startRound();
        hp -= 1;
        resolve();
    }

    private void requireRunning() {
        if (outcome != null) {
            throw new IllegalStateException("Der Kampf ist bereits entschieden: " + outcome);
        }
    }

    private void startRound() {
        round++;
        hazard = hazardField(phase, round);
    }

    private void resolve() {
        if (hp <= 0) {
            outcome = Outcome.DEFEAT;
            return;
        }
        if (shards <= 0) {
            if (phase >= PHASES) {
                outcome = Outcome.VICTORY;
                return;
            }
            phase++;
            shards = SHARDS_PER_PHASE;
            crackAnnounced = false;
            interruptions.add(Interruption.PHASE_TRANSITION);
        } else if (shards == 1 && !crackAnnounced) {
            crackAnnounced = true;
            interruptions.add(Interruption.SHIELD_CRACKS);
        }
        if (hp == 1 && !warningAnnounced) {
            warningAnnounced = true;
            interruptions.add(Interruption.LOW_HEALTH);
        }
        if (round >= MAX_ROUNDS) {
            outcome = Outcome.DEFEAT;
        }
    }

    /**
     * Liefert den Ausgang oder {@code null}, solange der Kampf läuft.
     *
     * @return Ausgang oder {@code null}
     */
    public Outcome outcome() {
        return outcome;
    }

    /**
     * Liefert die gespielte Taktik (bei Gleichstand {@link Tactic#MERCY}).
     *
     * @return Taktik
     */
    public Tactic tactic() {
        return smashMoves > mercyMoves ? Tactic.SMASH : Tactic.MERCY;
    }

    /**
     * Liefert die bisher ausgelösten Dialog-Unterbrechungen in Reihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<Interruption> interruptions() {
        return Collections.unmodifiableList(new ArrayList<>(interruptions));
    }

    /**
     * Liefert das Gefahrenfeld der aktuellen Runde.
     *
     * @return Feld
     */
    public int currentHazard() {
        return hazard;
    }

    /**
     * Liefert den Zustand als Skript-Variablen {@code mb_*} (gleiche Namen und Werte wie im vJava-Zwilling).
     *
     * @return Variablen in fester Reihenfolge
     */
    public Map<String, Object> variables() {
        Map<String, Object> vars = new LinkedHashMap<>();
        vars.put("mb_phase", (long) phase);
        vars.put("mb_shards", (long) shards);
        vars.put("mb_hp", (long) hp);
        vars.put("mb_round", (long) round);
        vars.put("mb_gnade", (long) mercyMoves);
        vars.put("mb_smash", (long) smashMoves);
        vars.put("mb_riss", crackAnnounced ? 1L : 0L);
        vars.put("mb_warnung", warningAnnounced ? 1L : 0L);
        vars.put("mb_hazard", (long) hazard);
        vars.put("mb_feld", (long) lastField);
        vars.put("mb_winkel", (long) lastAngle);
        return vars;
    }
}
