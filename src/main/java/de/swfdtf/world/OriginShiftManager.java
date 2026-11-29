package de.swfdtf.world;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Floating-Origin-Rebasing-System ({@code #3823}).
 *
 * <p>Die absolute Weltposition wird doppelt genau als {@link Vector3d} geführt: {@code welt = origin + lokal}. Alle
 * Laufzeitsysteme arbeiten in lokalen Koordinaten nahe dem Ursprung. Entfernt sich der Fokus (Kamera/Spieler) weiter
 * als die Schwellen-Distanz (Standard 4096 Einheiten) vom Ursprung, wird der Ursprung auf den Fokus verschoben und
 * jeder registrierte {@link OriginRebasable} um denselben Betrag zurückversetzt.</p>
 *
 * <p><b>Verlustfreiheit:</b> Die Verschiebung wird auf ein Vielfaches von {@code quantum} (Standard {@code 1.0},
 * eine Zweierpotenz) gerundet. Für alle Positionen im Fokusbereich ({@code delta/2 <= lokal <= 2·delta} je Achse,
 * also alles, was nach dem Shift näher am Ursprung liegt) ist {@code lokal - delta} nach dem Sterbenz-Lemma exakt;
 * Relativlagen und Kollisionsabfragen dort bleiben bitgenau erhalten. Weit entfernte Objekte, deren lokale
 * Koordinate durch den Shift betragsmäßig wächst, verlieren höchstens ein halbes ulp der neuen Koordinate.</p>
 */
public final class OriginShiftManager {

    /** Standard-Schwellen-Distanz in Welteinheiten. */
    public static final double DEFAULT_THRESHOLD = 4096.0;

    /** Standard-Quantisierung der Verschiebung. */
    public static final double DEFAULT_QUANTUM = 1.0;

    private final double threshold;
    private final double quantum;
    private final Vector3d origin = new Vector3d();
    private final List<OriginRebasable> participants = new ArrayList<>();
    private long shiftCount;
    private final Vector3d totalShift = new Vector3d();

    /**
     * Erzeugt einen Manager mit {@link #DEFAULT_THRESHOLD} und {@link #DEFAULT_QUANTUM}.
     */
    public OriginShiftManager() {
        this(DEFAULT_THRESHOLD, DEFAULT_QUANTUM);
    }

    /**
     * Erzeugt einen Manager.
     *
     * @param threshold Schwellen-Distanz ({@code > 0})
     * @param quantum   Quantisierung der Verschiebung (Zweierpotenz {@code > 0})
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public OriginShiftManager(double threshold, double quantum) {
        if (!(threshold > 0.0) || !(quantum > 0.0) || Math.getExponent(quantum) == Double.MIN_EXPONENT - 1
                || quantum != Math.scalb(1.0, Math.getExponent(quantum))) {
            throw new IllegalArgumentException("Schwelle > 0 und Quantum als Zweierpotenz erwartet");
        }
        this.threshold = threshold;
        this.quantum = quantum;
    }

    /**
     * Registriert einen Teilnehmer (Reihenfolge = Rebasing-Reihenfolge).
     *
     * @param participant Teilnehmer
     */
    public void register(OriginRebasable participant) {
        participants.add(Objects.requireNonNull(participant, "participant"));
    }

    /**
     * Entfernt einen Teilnehmer.
     *
     * @param participant Teilnehmer
     * @return {@code true}, wenn er registriert war
     */
    public boolean unregister(OriginRebasable participant) {
        return participants.remove(participant);
    }

    /**
     * Prüft den Fokus und verschiebt bei Überschreiten der Schwelle den Ursprung auf ihn.
     *
     * @param localFocusX Fokus X in lokalen Koordinaten
     * @param localFocusY Fokus Y in lokalen Koordinaten
     * @param localFocusZ Fokus Z in lokalen Koordinaten
     * @return {@code true}, wenn ein Shift stattfand
     */
    public boolean update(double localFocusX, double localFocusY, double localFocusZ) {
        double d2 = localFocusX * localFocusX + localFocusY * localFocusY + localFocusZ * localFocusZ;
        if (d2 <= threshold * threshold) {
            return false;
        }
        return shiftBy(localFocusX, localFocusY, localFocusZ);
    }

    /**
     * Verschiebt den Ursprung (quantisiert) um einen lokalen Versatz und rebased alle Teilnehmer.
     *
     * @param dx gewünschte Verschiebung X
     * @param dy gewünschte Verschiebung Y
     * @param dz gewünschte Verschiebung Z
     * @return {@code true}, wenn die quantisierte Verschiebung nicht null ist
     */
    public boolean shiftBy(double dx, double dy, double dz) {
        double qx = quantize(dx);
        double qy = quantize(dy);
        double qz = quantize(dz);
        if (qx == 0.0 && qy == 0.0 && qz == 0.0) {
            return false;
        }
        origin.add(qx, qy, qz);
        totalShift.add(qx, qy, qz);
        for (OriginRebasable p : participants) {
            p.rebase(qx, qy, qz);
        }
        shiftCount++;
        return true;
    }

    /**
     * Verschiebt den Ursprung (quantisiert) auf eine absolute Weltposition.
     *
     * @param world neue Ursprungsposition in Weltkoordinaten
     * @return {@code true}, wenn verschoben wurde
     */
    public boolean shiftTo(Vector3dc world) {
        return shiftBy(world.x() - origin.x, world.y() - origin.y, world.z() - origin.z);
    }

    private double quantize(double v) {
        return Math.rint(v / quantum) * quantum + 0.0;
    }

    /**
     * Aktueller Weltursprung.
     *
     * @param dest Zielvektor
     * @return {@code dest}
     */
    public Vector3d origin(Vector3d dest) {
        return dest.set(origin);
    }

    /**
     * Summe aller bisherigen Verschiebungen.
     *
     * @param dest Zielvektor
     * @return {@code dest}
     */
    public Vector3d totalShift(Vector3d dest) {
        return dest.set(totalShift);
    }

    /**
     * Weltposition aus lokalen Koordinaten ({@code origin + lokal}).
     *
     * @param localX lokal X
     * @param localY lokal Y
     * @param localZ lokal Z
     * @param dest   Zielvektor
     * @return {@code dest}
     */
    public Vector3d toWorld(double localX, double localY, double localZ, Vector3d dest) {
        return dest.set(origin.x + localX, origin.y + localY, origin.z + localZ);
    }

    /**
     * Lokale doppelt genaue Koordinaten einer Weltposition.
     *
     * @param world Weltposition
     * @param dest  Zielvektor
     * @return {@code dest}
     */
    public Vector3d toLocal(Vector3dc world, Vector3d dest) {
        return dest.set(world.x() - origin.x, world.y() - origin.y, world.z() - origin.z);
    }

    /**
     * Lokale {@code float}-Koordinaten (für Render-Matrizen) einer Weltposition; die Differenz wird doppelt genau
     * gebildet und erst dann gerundet.
     *
     * @param world Weltposition
     * @param dest  Zielvektor
     * @return {@code dest}
     */
    public Vector3f toLocal(Vector3dc world, Vector3f dest) {
        return dest.set((float) (world.x() - origin.x), (float) (world.y() - origin.y),
                (float) (world.z() - origin.z));
    }

    /**
     * Schwellen-Distanz.
     *
     * @return Distanz
     */
    public double threshold() {
        return threshold;
    }

    /**
     * Quantisierung der Verschiebung.
     *
     * @return Quantum
     */
    public double quantum() {
        return quantum;
    }

    /**
     * Anzahl bisheriger Shifts.
     *
     * @return Anzahl
     */
    public long shiftCount() {
        return shiftCount;
    }

    /**
     * Anzahl registrierter Teilnehmer.
     *
     * @return Anzahl
     */
    public int participantCount() {
        return participants.size();
    }
}
