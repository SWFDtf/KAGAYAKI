package de.swfdtf.ai;

import java.util.HashMap;
import java.util.Map;

/**
 * Episodisches Gedächtnis je Akteur ({@code #4440}). Eine Spur hält letzte Position, Geschwindigkeit und
 * Zeitpunkt der Sichtung. Die Konfidenz klingt exponentiell mit {@link #DECAY_SEC} ab; unterhalb von
 * {@link #MIN_CONFIDENCE} verfolgt der Agent nicht mehr, sondern kehrt zu seinem Ausgangspunkt zurück.
 */
public final class EpisodicMemory {

    /** Verfolgungsmodus eines Agenten. */
    public enum Mode {
        /** Extrapolierte Position verfolgen. */
        PURSUE,
        /** Zum Ausgangspunkt zurückkehren. */
        RETURN
    }

    /**
     * Steuerbefehl aus dem Gedächtnis.
     *
     * @param mode Verfolgung oder Rückkehr
     * @param targetX Zielpunkt x
     * @param targetY Zielpunkt y
     * @param targetZ Zielpunkt z
     */
    public record Pursuit(Mode mode, double targetX, double targetY, double targetZ) {
    }

    /** Abklingkonstante der Konfidenz in Sekunden. */
    public static final double DECAY_SEC = 10.0;

    /** Schwelle, unter der die Spur verworfen und umgekehrt wird. */
    public static final double MIN_CONFIDENCE = 0.15;

    private final Map<Integer, Trace> traces = new HashMap<>();

    /** Legt ein leeres Gedächtnis an. */
    public EpisodicMemory() {
    }

    /**
     * Spur eines wahrgenommenen Akteurs.
     *
     * @param x letzte Position x
     * @param y letzte Position y
     * @param z letzte Position z
     * @param vx Geschwindigkeit x
     * @param vy Geschwindigkeit y
     * @param vz Geschwindigkeit z
     * @param lastSeenSec Zeitpunkt der letzten Sichtung in Sekunden
     */
    public record Trace(double x, double y, double z, double vx, double vy, double vz, double lastSeenSec) {
    }

    /**
     * Speichert eine frische Sichtung und setzt die Konfidenz auf 1.
     *
     * @param actorId Akteur-ID
     * @param trace Spur der Sichtung
     */
    public void observe(int actorId, Trace trace) {
        traces.put(actorId, trace);
    }

    /**
     * Gibt die Konfidenz zum Zeitpunkt {@code nowSec} zurück.
     *
     * @param actorId Akteur-ID
     * @param nowSec aktuelle Zeit in Sekunden
     * @return Konfidenz zwischen 0 und 1; 0 ohne Spur
     */
    public double confidence(int actorId, double nowSec) {
        Trace trace = traces.get(actorId);
        if (trace == null) {
            return 0.0;
        }
        return Math.exp(-Math.max(0.0, nowSec - trace.lastSeenSec()) / DECAY_SEC);
    }

    /**
     * Berechnet den Steuerbefehl: Verfolgung der extrapolierten Position, solange die Konfidenz ausreicht, danach
     * Rückkehr zum Ausgangspunkt. Eine abgelaufene Spur wird dabei verworfen.
     *
     * @param actorId Akteur-ID
     * @param nowSec aktuelle Zeit in Sekunden
     * @param homeX Ausgangspunkt x
     * @param homeY Ausgangspunkt y
     * @param homeZ Ausgangspunkt z
     * @return Befehl mit Modus und Zielpunkt
     */
    public Pursuit pursuit(int actorId, double nowSec, double homeX, double homeY, double homeZ) {
        Trace trace = traces.get(actorId);
        if (trace == null || confidence(actorId, nowSec) < MIN_CONFIDENCE) {
            if (trace != null) {
                traces.remove(actorId);
            }
            return new Pursuit(Mode.RETURN, homeX, homeY, homeZ);
        }
        double dt = nowSec - trace.lastSeenSec();
        return new Pursuit(Mode.PURSUE,
                trace.x() + trace.vx() * dt, trace.y() + trace.vy() * dt, trace.z() + trace.vz() * dt);
    }
}
