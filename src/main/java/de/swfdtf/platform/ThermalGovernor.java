package de.swfdtf.platform;

import java.util.Optional;

/**
 * Thermik-Regler ({@code #5473}): senkt Auflösung und Bildrate, bevor das Betriebssystem drosselt.
 *
 * <p>Eingang sind Abtastwerte in einer gemeinsamen Stufe {@link Level}. Android liefert den Headroom
 * ({@code getThermalHeadroom}, {@code 1.0} = Drosselung), iOS den {@code thermalState}. Beide werden in
 * {@link #fromAndroidHeadroom(double)} und {@link #fromIosThermalState(int)} übersetzt. Ein Anstieg wirkt sofort, eine
 * Abkühlung erst nach {@link #COOL_SAMPLES_TO_STEP_DOWN} aufeinanderfolgenden kühleren Abtastwerten (Hysterese).
 * Unbekannte Abtastwerte (Headroom {@code NaN}) ändern den Zustand nicht.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt 30 Minuten Dauerlauf auf realer Hardware. Die Klasse ist die
 * pure-Java-Logik. Die Anbindung an {@code getThermalHeadroom} und {@code thermalState} auf echten Geräten fehlt.</p>
 */
public final class ThermalGovernor {

    /** Anzahl kühlerer Abtastwerte in Folge, bevor die Stufe sinkt. */
    public static final int COOL_SAMPLES_TO_STEP_DOWN = 3;

    /** Android-Headroom ab dem die Stufe {@link Level#ELEVATED} gilt. */
    static final double HEADROOM_ELEVATED = 0.6;
    /** Android-Headroom ab dem die Stufe {@link Level#HOT} gilt. */
    static final double HEADROOM_HOT = 0.8;
    /** Android-Headroom ab dem die Drosselung unmittelbar bevorsteht. */
    static final double HEADROOM_CRITICAL = 1.0;

    /** Gemeinsame Thermikstufe, aufsteigend nach Schwere. */
    public enum Level {
        /** Keine Maßnahmen nötig. */
        NOMINAL,
        /** Leichte Absenkung der Auflösung. */
        ELEVATED,
        /** Stärkere Absenkung von Auflösung und Bildrate. */
        HOT,
        /** Drosselung steht unmittelbar bevor. */
        CRITICAL
    }

    /**
     * Vorgabe für den Renderer.
     *
     * @param level           angewendete Stufe
     * @param resolutionScale Skalierung der Renderauflösung zwischen {@code 0.0} und {@code 1.0}
     * @param targetFps       angeforderte Bildrate
     */
    public record Decision(Level level, float resolutionScale, int targetFps) {
    }

    private Level current = Level.NOMINAL;
    private int coolStreak;

    /** Erzeugt den Regler im Zustand {@link Level#NOMINAL}. */
    public ThermalGovernor() {
    }

    /**
     * Übersetzt den Android-Headroom in eine Stufe.
     *
     * @param headroom Headroom aus {@code getThermalHeadroom}; {@code NaN} bedeutet unbekannt
     * @return Stufe oder leer, wenn der Wert unbekannt ist
     */
    public static Optional<Level> fromAndroidHeadroom(double headroom) {
        if (Double.isNaN(headroom) || headroom < 0.0) {
            return Optional.empty();
        }
        if (headroom >= HEADROOM_CRITICAL) {
            return Optional.of(Level.CRITICAL);
        }
        if (headroom >= HEADROOM_HOT) {
            return Optional.of(Level.HOT);
        }
        if (headroom >= HEADROOM_ELEVATED) {
            return Optional.of(Level.ELEVATED);
        }
        return Optional.of(Level.NOMINAL);
    }

    /**
     * Übersetzt den iOS-{@code ProcessInfo.ThermalState} (0 nominal, 1 fair, 2 serious, 3 critical) in eine Stufe.
     *
     * @param thermalState Rohwert des Zustands
     * @return Stufe
     * @throws IllegalArgumentException bei unbekanntem Rohwert
     */
    public static Level fromIosThermalState(int thermalState) {
        return switch (thermalState) {
            case 0 -> Level.NOMINAL;
            case 1 -> Level.ELEVATED;
            case 2 -> Level.HOT;
            case 3 -> Level.CRITICAL;
            default -> throw new IllegalArgumentException("unbekannter thermalState: " + thermalState);
        };
    }

    /**
     * Verarbeitet einen Abtastwert und liefert die aktuelle Vorgabe.
     *
     * @param sample gemessene Stufe; leer bedeutet unbekannt und lässt den Zustand unverändert
     * @return Vorgabe für Auflösung und Bildrate
     */
    public Decision update(Optional<Level> sample) {
        if (sample.isPresent()) {
            Level observed = sample.get();
            if (observed.compareTo(current) > 0) {
                current = observed;
                coolStreak = 0;
            } else if (observed.compareTo(current) < 0) {
                coolStreak++;
                if (coolStreak >= COOL_SAMPLES_TO_STEP_DOWN) {
                    current = observed;
                    coolStreak = 0;
                }
            } else {
                coolStreak = 0;
            }
        }
        return decisionFor(current);
    }

    /**
     * Aktuelle Stufe ohne neuen Abtastwert.
     *
     * @return Stufe
     */
    public Level level() {
        return current;
    }

    /**
     * Vorgabe je Stufe. Die Auflösung sinkt zuerst, die Bildrate erst ab {@link Level#HOT}.
     *
     * @param level Stufe
     * @return Vorgabe
     */
    static Decision decisionFor(Level level) {
        return switch (level) {
            case NOMINAL -> new Decision(level, 1.0f, 60);
            case ELEVATED -> new Decision(level, 0.85f, 60);
            case HOT -> new Decision(level, 0.7f, 45);
            case CRITICAL -> new Decision(level, 0.5f, 30);
        };
    }
}
