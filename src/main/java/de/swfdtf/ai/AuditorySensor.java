package de.swfdtf.ai;

/**
 * Ereignisbasierte Schallausbreitung mit Reichweiten-Falloff und Materialdämpfung ({@code #4439}). Der Pegel am
 * Hörer ist Quellpegel minus {@code 20·log10(max(d, 1))} minus Wanddämpfung. Liegt er über der Hörschwelle, wird
 * das Ereignis wahrgenommen: ein Schuss setzt {@link PerceptionState#ALERT}, andere Geräusche höchstens
 * {@link PerceptionState#SUSPICIOUS}.
 */
public final class AuditorySensor {

    /**
     * Ergebnis einer Hörprüfung.
     *
     * @param audible {@code true}, wenn der Pegel die Hörschwelle erreicht
     * @param intensityDb Pegel am Hörer in dB
     * @param state neuer Wahrnehmungszustand
     */
    public record Hearing(boolean audible, double intensityDb, PerceptionState state) {
    }

    private final double thresholdDb;
    private final SoundOcclusion occlusion;

    /**
     * Legt Hörschwelle und Dämpfungsquelle fest.
     *
     * @param thresholdDb Hörschwelle in dB am Hörer
     * @param occlusion Wand-Dämpfung entlang des Schallpfades
     */
    public AuditorySensor(double thresholdDb, SoundOcclusion occlusion) {
        this.thresholdDb = thresholdDb;
        this.occlusion = occlusion;
    }

    /**
     * Prüft ein Schallereignis am Hörer.
     *
     * @param soundClass Klassifikation der Quelle
     * @param sx Quelle x
     * @param sy Quelle y
     * @param sz Quelle z
     * @param lx Hörer x
     * @param ly Hörer y
     * @param lz Hörer z
     * @param current aktueller Wahrnehmungszustand des Hörers
     * @return Ergebnis mit Pegel und neuem Zustand
     */
    public Hearing hear(SoundClass soundClass, double sx, double sy, double sz,
                        double lx, double ly, double lz, PerceptionState current) {
        double dx = lx - sx;
        double dy = ly - sy;
        double dz = lz - sz;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance > soundClass.maxRange()) {
            return new Hearing(false, Double.NEGATIVE_INFINITY, current);
        }
        double loss = occlusion.lossDb(sx, sy, sz, lx, ly, lz);
        double intensity = soundClass.sourceDbAtOneMeter() - 20.0 * Math.log10(Math.max(distance, 1.0)) - loss;
        if (intensity < thresholdDb) {
            return new Hearing(false, intensity, current);
        }
        PerceptionState reached = soundClass == SoundClass.GUNSHOT ? PerceptionState.ALERT
                : PerceptionState.SUSPICIOUS;
        PerceptionState next = reached.compareTo(current) > 0 ? reached : current;
        return new Hearing(true, intensity, next);
    }
}
