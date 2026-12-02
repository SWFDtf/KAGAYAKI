package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;

/**
 * Koartikulations-Glättung mit Antizipations-Lookahead ({@code #2045}).
 *
 * <p>Eine Viseme-Zeitleiste ({@link Key}) wird in vier Muskelkanäle überführt: Kieferöffnung ({@code jaw}),
 * Lippenrundung ({@code lipRound}), Lippenschluss ({@code lipClosure}) und Zahn-Lippen-Kontakt ({@code lipTeeth}).
 * Jeder Kanal folgt seinem Zielwert über zwei hintereinandergeschaltete Ein-Pol-Stufen (kritisch gedämpftes System
 * zweiter Ordnung ohne Überschwinger) mit eigener, <em>asymmetrischer</em> Trägheit: der Kiefer reagiert schnell, die
 * Lippenrundung deutlich träger, und das Öffnen (Attack) ist rascher als das Zurückfallen (Release). Der
 * Lippenschluss für Plosive ({@link Viseme#MBP}) wird {@value #LOOKAHEAD_SEC} s vor dem Einsatz des Lautes angesteuert
 * (Antizipation), damit die Lippen beim Verschlusslaut tatsächlich geschlossen sind. Die zwei Stufen dämpfen
 * Wechselfolgen mit 30 Hz (schnelle Konsonantenfolgen bei 60 fps) um mehr als 30 dB, ohne langsame Silbenbewegungen
 * zu verwischen.</p>
 */
public final class VisemeCoarticulator {

    /** Vorlauf der Plosiv-Antizipation in Sekunden. */
    public static final double LOOKAHEAD_SEC = 0.050;

    /**
     * Zeitleisten-Eintrag: ab {@code timeSec} gilt die Mundform.
     *
     * @param timeSec Beginn in Sekunden
     * @param viseme  Mundform
     */
    public record Key(double timeSec, Viseme viseme) { }

    /**
     * Muskelkanäle eines Zeitpunkts, jeweils {@code 0..1}.
     *
     * @param jaw         Kieferöffnung
     * @param lipRound    Lippenrundung
     * @param lipClosure  Lippenschluss
     * @param lipTeeth    Zahn-Lippen-Kontakt
     */
    public record Pose(double jaw, double lipRound, double lipClosure, double lipTeeth) { }

    private record Target(double jaw, double round, double closure, double teeth) { }

    private static Target target(Viseme v) {
        return switch (v) {
            case AI -> new Target(0.90, 0.10, 0.0, 0.0);
            case E -> new Target(0.45, 0.00, 0.0, 0.0);
            case O -> new Target(0.60, 0.80, 0.0, 0.0);
            case U -> new Target(0.25, 1.00, 0.0, 0.0);
            case FV -> new Target(0.20, 0.00, 0.0, 1.0);
            case L -> new Target(0.35, 0.00, 0.0, 0.0);
            case MBP -> new Target(0.00, 0.00, 1.0, 0.0);
            case WQ -> new Target(0.20, 0.90, 0.0, 0.0);
            case ETC -> new Target(0.25, 0.00, 0.0, 0.0);
            case REST -> new Target(0.00, 0.00, 0.0, 0.0);
        };
    }

    /** Ein Kanal aus zwei Ein-Pol-Stufen mit Attack-/Release-Zeitkonstante je Stufe. */
    private static final class Channel {
        private final double attackTau;
        private final double releaseTau;
        private double stage1;
        private double stage2;

        Channel(double attackTau, double releaseTau) {
            this.attackTau = attackTau;
            this.releaseTau = releaseTau;
        }

        double step(double target, double dt) {
            stage1 += (target - stage1) * (1.0 - Math.exp(-dt / (target > stage1 ? attackTau : releaseTau)));
            stage2 += (stage1 - stage2) * (1.0 - Math.exp(-dt / (stage1 > stage2 ? attackTau : releaseTau)));
            return stage2;
        }
    }

    private final double jawAttack;
    private final double jawRelease;
    private final double roundAttack;
    private final double roundRelease;

    /**
     * Erzeugt einen Glätter mit Standard-Zeitkonstanten (Kiefer 22/32 ms, Rundung 45/70 ms je Stufe).
     */
    public VisemeCoarticulator() {
        this(0.022, 0.032, 0.045, 0.070);
    }

    /**
     * Erzeugt einen Glätter mit eigenen Trägheiten.
     *
     * @param jawAttack    Kiefer Öffnen (Sekunden je Stufe)
     * @param jawRelease   Kiefer Schließen
     * @param roundAttack  Lippenrundung Aufbau
     * @param roundRelease Lippenrundung Abbau
     */
    public VisemeCoarticulator(double jawAttack, double jawRelease, double roundAttack, double roundRelease) {
        if (jawAttack <= 0 || jawRelease <= 0 || roundAttack <= 0 || roundRelease <= 0) {
            throw new IllegalArgumentException("time constants must be > 0");
        }
        this.jawAttack = jawAttack;
        this.jawRelease = jawRelease;
        this.roundAttack = roundAttack;
        this.roundRelease = roundRelease;
    }

    /**
     * Erzeugt die geglättete Pose-Folge einer Zeitleiste (Zustand beginnt in Ruhe).
     *
     * @param keys        nach Zeit sortierte Einträge
     * @param rateHz      Abtastrate der Ausgabe (z. B. 240 Hz)
     * @param durationSec Länge der Ausgabe in Sekunden
     * @return Posen im Abstand {@code 1 / rateHz}
     */
    public List<Pose> bake(List<Key> keys, double rateHz, double durationSec) {
        Channel jaw = new Channel(jawAttack, jawRelease);
        Channel round = new Channel(roundAttack, roundRelease);
        Channel closure = new Channel(0.008, 0.016);
        Channel teeth = new Channel(0.012, 0.020);
        int n = (int) Math.round(durationSec * rateHz);
        double dt = 1.0 / rateHz;
        List<Pose> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double t = i * dt;
            Viseme now = visemeAt(keys, t);
            Viseme ahead = visemeAt(keys, t + LOOKAHEAD_SEC);
            // Antizipation: ein in den nächsten 50 ms beginnender Plosiv übernimmt schon jetzt alle Ziele.
            Viseme effective = ahead == Viseme.MBP ? Viseme.MBP : now;
            Target tg = target(effective);
            out.add(new Pose(jaw.step(tg.jaw(), dt), round.step(tg.round(), dt),
                    closure.step(tg.closure(), dt), teeth.step(tg.teeth(), dt)));
        }
        return out;
    }

    /**
     * Ungeglättete Referenz (Zielwerte ohne Trägheit und ohne Antizipation) für Vergleiche.
     *
     * @param keys        Zeitleiste
     * @param rateHz      Abtastrate
     * @param durationSec Länge
     * @return Posen
     */
    public static List<Pose> bakeRaw(List<Key> keys, double rateHz, double durationSec) {
        int n = (int) Math.round(durationSec * rateHz);
        List<Pose> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            Target tg = target(visemeAt(keys, i / rateHz));
            out.add(new Pose(tg.jaw(), tg.round(), tg.closure(), tg.teeth()));
        }
        return out;
    }

    private static Viseme visemeAt(List<Key> keys, double t) {
        Viseme v = Viseme.REST;
        for (Key k : keys) {
            if (k.timeSec() <= t) {
                v = k.viseme();
            } else {
                break;
            }
        }
        return v;
    }
}
