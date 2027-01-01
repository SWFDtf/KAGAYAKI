package de.swfdtf.audio;

import de.swfdtf.parser.VJavaAudioAst;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Hierarchische Audio-Bus-Matrix mit gewichteten Mix-Snapshots und sample-genauen, zeitgesteuerten
 * Parameter-Interpolationen ({@code #2024}).
 *
 * <p>Busse bilden einen Baum unter {@link #MASTER} (z. B. {@code master -> music/sfx/voice/ambience},
 * beliebig tief). Jeder Bus besitzt Gain (dB) und einen Tiefpass-Cutoff (Hz, TPT-State-Variable-Filter,
 * modulationsstabil). Snapshots ({@code audio_snapshot}) setzen Zielwerte; Überblendungen interpolieren
 * Gain linear in dB und Cutoff logarithmisch pro Sample, sodass der Zielwert exakt nach der
 * konfigurierten {@code fade}-Dauer erreicht wird – ohne Sprünge (klickfrei).</p>
 */
public final class AudioBusMatrix {

    /** Name des Wurzelbusses. */
    public static final String MASTER = "master";
    /** Standard-Cutoff (praktisch offen) in Hz. */
    public static final double OPEN_CUTOFF_HZ = 20000.0;
    /** Untergrenze für Gain in dB (wird als Stille behandelt). */
    public static final double MIN_GAIN_DB = -96.0;

    /**
     * Parameter eines Busses.
     *
     * @param gainDb   Verstärkung in dB
     * @param cutoffHz Tiefpass-Grenzfrequenz in Hz
     */
    public record BusSettings(double gainDb, double cutoffHz) {
        /** Validiert die Werte. */
        public BusSettings {
            if (!Double.isFinite(gainDb) || !(cutoffHz > 0.0)) {
                throw new IllegalArgumentException("Invalid bus settings: " + gainDb + " dB, " + cutoffHz + " Hz");
            }
        }
    }

    /**
     * Benannter Mix-Snapshot.
     *
     * @param name     Snapshot-Name
     * @param settings Zielwerte pro Bus (nicht genannte Busse bleiben unverändert)
     */
    public record Snapshot(String name, Map<String, BusSettings> settings) {
        /** Kopiert die Einstellungen defensiv. */
        public Snapshot {
            Objects.requireNonNull(name, "name must not be null");
            settings = Collections.unmodifiableMap(new LinkedHashMap<>(settings));
        }
    }

    private static final class Bus {
        final String name;
        final int parent;
        double startGainDb;
        double targetGainDb;
        double gainDb;
        double startLogCutoff;
        double targetLogCutoff;
        double cutoffHz;
        double cachedCutoff = -1.0;
        double a1;
        double a2;
        double a3;
        double ic1eq;
        double ic2eq;
        boolean muted;
        boolean soloed;
        double peak;

        Bus(String name, int parent) {
            this.name = name;
            this.parent = parent;
            this.gainDb = 0.0;
            this.startGainDb = 0.0;
            this.targetGainDb = 0.0;
            this.cutoffHz = OPEN_CUTOFF_HZ;
            this.startLogCutoff = Math.log(OPEN_CUTOFF_HZ);
            this.targetLogCutoff = startLogCutoff;
        }
    }

    private final float sampleRate;
    private final List<Bus> buses = new ArrayList<>();
    private final Map<String, Integer> index = new LinkedHashMap<>();
    private final Map<String, Snapshot> snapshots = new LinkedHashMap<>();
    private long fadeFrames;
    private long fadePosition;
    private double[] accumulators = new double[0];
    private TruePeakLimiter masterLimiter;

    /**
     * Erzeugt eine Matrix mit dem Wurzelbus {@link #MASTER}.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public AudioBusMatrix(float sampleRate) {
        if (!(sampleRate > 0f)) {
            throw new IllegalArgumentException("sampleRate must be > 0");
        }
        this.sampleRate = sampleRate;
        buses.add(new Bus(MASTER, -1));
        index.put(MASTER, 0);
        accumulators = new double[1];
    }

    /**
     * Baut eine Matrix aus {@code dsp_bus}-Deklarationen der vJava-DSL ({@code #2025}); unterstützt
     * die Eigenschaften {@code gain <dB>} und {@code cutoff <Hz>}. Busse ohne {@code -> parent}
     * hängen unter {@link #MASTER}; die Deklarationsreihenfolge ist beliebig.
     *
     * @param sampleRate Abtastrate in Hz
     * @param decls      Bus-Deklarationen
     * @return aufgebaute Matrix
     * @throws IllegalArgumentException bei unbekannten Eltern oder Zyklen
     */
    public static AudioBusMatrix fromDeclarations(float sampleRate, List<VJavaAudioAst.DspBusDecl> decls) {
        AudioBusMatrix matrix = new AudioBusMatrix(sampleRate);
        List<VJavaAudioAst.DspBusDecl> pending = new ArrayList<>(decls);
        pending.removeIf(d -> MASTER.equals(d.name()));
        boolean progress = true;
        while (!pending.isEmpty() && progress) {
            progress = false;
            for (int i = 0; i < pending.size(); i++) {
                VJavaAudioAst.DspBusDecl d = pending.get(i);
                String parent = d.parent() == null ? MASTER : d.parent();
                if (matrix.index.containsKey(parent)) {
                    matrix.addBus(d.name(), parent);
                    pending.remove(i--);
                    progress = true;
                }
            }
        }
        if (!pending.isEmpty()) {
            throw new IllegalArgumentException("Unresolvable dsp_bus parents (unknown or cyclic): "
                    + pending.stream().map(VJavaAudioAst.DspBusDecl::name).toList());
        }
        for (VJavaAudioAst.DspBusDecl d : decls) {
            double gain = 0.0;
            double cutoff = OPEN_CUTOFF_HZ;
            for (VJavaAudioAst.Property p : d.properties()) {
                if ("gain".equals(p.key())) {
                    gain = p.number(0);
                } else if ("cutoff".equals(p.key())) {
                    cutoff = p.number(0);
                }
            }
            matrix.setBusSettings(d.name(), new BusSettings(gain, cutoff));
        }
        return matrix;
    }

    /**
     * Fügt einen Bus unter einem bestehenden Elternbus hinzu.
     *
     * @param name   Busname
     * @param parent Name des Elternbusses
     */
    public void addBus(String name, String parent) {
        Objects.requireNonNull(name, "name must not be null");
        if (index.containsKey(name)) {
            throw new IllegalArgumentException("Duplicate bus: " + name);
        }
        Integer p = index.get(parent);
        if (p == null) {
            throw new IllegalArgumentException("Unknown parent bus: " + parent);
        }
        buses.add(new Bus(name, p));
        index.put(name, buses.size() - 1);
        accumulators = new double[buses.size()];
    }

    /**
     * Setzt die Parameter eines Busses sofort (bricht keine laufende Überblendung anderer Busse ab).
     *
     * @param bus      Busname
     * @param settings neue Werte
     */
    public void setBusSettings(String bus, BusSettings settings) {
        Bus b = bus(bus);
        b.gainDb = clampGain(settings.gainDb());
        b.startGainDb = b.gainDb;
        b.targetGainDb = b.gainDb;
        b.cutoffHz = clampCutoff(settings.cutoffHz());
        b.startLogCutoff = Math.log(b.cutoffHz);
        b.targetLogCutoff = b.startLogCutoff;
    }

    /**
     * Registriert einen Snapshot.
     *
     * @param snapshot Snapshot
     */
    public void registerSnapshot(Snapshot snapshot) {
        for (String b : snapshot.settings().keySet()) {
            bus(b);
        }
        snapshots.put(snapshot.name(), snapshot);
    }

    /**
     * Blendet auf einen registrierten Snapshot über.
     *
     * @param name        Snapshot-Name
     * @param fadeSeconds Überblendzeit in Sekunden ({@code 0} = sofort)
     */
    public void applySnapshot(String name, double fadeSeconds) {
        blendSnapshots(Map.of(name, 1.0), fadeSeconds);
    }

    /**
     * Blendet auf eine gewichtete Mischung mehrerer Snapshots über (Gain gewichtet in dB,
     * Cutoff gewichtet logarithmisch; Gewichte werden normiert).
     *
     * @param weights     Snapshot-Name → Gewicht (&ge; 0)
     * @param fadeSeconds Überblendzeit in Sekunden
     */
    public void blendSnapshots(Map<String, Double> weights, double fadeSeconds) {
        double total = 0.0;
        for (Map.Entry<String, Double> e : weights.entrySet()) {
            if (!snapshots.containsKey(e.getKey())) {
                throw new IllegalArgumentException("Unknown snapshot: " + e.getKey());
            }
            if (e.getValue() < 0.0) {
                throw new IllegalArgumentException("Negative snapshot weight: " + e.getKey());
            }
            total += e.getValue();
        }
        if (!(total > 0.0)) {
            throw new IllegalArgumentException("Snapshot weights must sum to > 0");
        }
        for (Bus b : buses) {
            double gain = 0.0;
            double logCut = 0.0;
            for (Map.Entry<String, Double> e : weights.entrySet()) {
                double w = e.getValue() / total;
                BusSettings s = snapshots.get(e.getKey()).settings().get(b.name);
                gain += w * (s != null ? clampGain(s.gainDb()) : b.targetGainDb);
                logCut += w * (s != null ? Math.log(clampCutoff(s.cutoffHz())) : b.targetLogCutoff);
            }
            b.startGainDb = b.gainDb;
            b.startLogCutoff = Math.log(b.cutoffHz);
            b.targetGainDb = gain;
            b.targetLogCutoff = logCut;
        }
        fadeFrames = Math.max(0L, Math.round(fadeSeconds * sampleRate));
        fadePosition = 0L;
        if (fadeFrames == 0L) {
            finishFade();
        }
    }

    /**
     * Rückt die Parameter-Interpolation um {@code frames} Frames vor (ohne Audio).
     *
     * @param frames Anzahl Frames
     */
    public void advance(int frames) {
        for (int i = 0; i < frames; i++) {
            stepFade();
        }
    }

    private void stepFade() {
        if (fadePosition >= fadeFrames) {
            return;
        }
        fadePosition++;
        if (fadePosition >= fadeFrames) {
            finishFade();
            return;
        }
        double t = (double) fadePosition / fadeFrames;
        for (int i = 0; i < buses.size(); i++) {
            Bus b = buses.get(i);
            b.gainDb = b.startGainDb + (b.targetGainDb - b.startGainDb) * t;
            b.cutoffHz = Math.exp(b.startLogCutoff + (b.targetLogCutoff - b.startLogCutoff) * t);
        }
    }

    private void finishFade() {
        fadePosition = fadeFrames;
        for (Bus b : buses) {
            b.gainDb = b.targetGainDb;
            b.cutoffHz = Math.exp(b.targetLogCutoff);
            b.startGainDb = b.gainDb;
            b.startLogCutoff = b.targetLogCutoff;
        }
    }

    /**
     * Mischt einen Block: Eingangssignale pro Bus durchlaufen Filter und Gain ihres Busses und aller
     * Vorfahren bis {@link #MASTER}; Parameter werden pro Sample interpoliert.
     *
     * @param busInputs Busname → Mono-Eingangspuffer (fehlende Busse = Stille)
     * @param masterOut Ausgabe des Master-Busses
     * @param frames    Anzahl Frames
     */
    public void process(Map<String, float[]> busInputs, float[] masterOut, int frames) {
        int n = buses.size();
        float[][] inputs = new float[n][];
        for (Map.Entry<String, float[]> e : busInputs.entrySet()) {
            bus(e.getKey());
            inputs[index.get(e.getKey())] = e.getValue();
        }
        double[] acc = accumulators;
        boolean[] ownInput = audibleInputs();
        for (int i = 0; i < frames; i++) {
            stepFade();
            Arrays.fill(acc, 0.0);
            for (int bi = n - 1; bi >= 0; bi--) {
                Bus b = buses.get(bi);
                double x = acc[bi] + (ownInput[bi] && inputs[bi] != null ? inputs[bi][i] : 0.0);
                double y = b.muted ? 0.0 : filter(b, x) * dbToLinear(b.gainDb);
                b.peak = Math.max(b.peak, Math.abs(y));
                if (b.parent >= 0) {
                    acc[b.parent] += y;
                } else {
                    masterOut[i] = (float) y;
                }
            }
        }
        if (masterLimiter != null) {
            masterLimiter.processMono(masterOut, 0, frames);
        }
    }

    // Bei Solo zählt der eigene Eingang nur, wenn der Bus oder ein Elternbus solo ist. Eltern stehen vorn.
    private boolean[] audibleInputs() {
        boolean anySolo = buses.stream().anyMatch(b -> b.soloed);
        boolean[] audible = new boolean[buses.size()];
        for (int i = 0; i < audible.length; i++) {
            Bus b = buses.get(i);
            audible[i] = !anySolo || b.soloed || b.parent >= 0 && audible[b.parent];
        }
        return audible;
    }

    /**
     * Schaltet einen Bus stumm ({@code #2146}).
     *
     * @param bus   Busname
     * @param muted stumm
     */
    public void setMuted(String bus, boolean muted) {
        bus(bus).muted = muted;
    }

    /**
     * Hebt einen Bus samt Unterbussen allein hervor; die Stumm-Schalter bleiben unverändert.
     *
     * @param bus    Busname
     * @param soloed solo
     */
    public void setSoloed(String bus, boolean soloed) {
        bus(bus).soloed = soloed;
    }

    /**
     * Ob ein Bus stumm geschaltet ist.
     *
     * @param bus Busname
     * @return Stumm-Schalter
     */
    public boolean isMuted(String bus) {
        return bus(bus).muted;
    }

    /**
     * Ob ein Bus solo geschaltet ist.
     *
     * @param bus Busname
     * @return Solo-Schalter
     */
    public boolean isSoloed(String bus) {
        return bus(bus).soloed;
    }

    /**
     * Höchster Ausgangspegel seit dem letzten {@link #resetPeaks()}.
     *
     * @param bus Busname
     * @return linearer Spitzenwert
     */
    public double peakHold(String bus) {
        return bus(bus).peak;
    }

    /** Setzt alle Spitzenwerte zurück. */
    public void resetPeaks() {
        buses.forEach(b -> b.peak = 0.0);
    }

    private double filter(Bus b, double x) {
        if (b.cutoffHz != b.cachedCutoff) {
            double g = Math.tan(Math.PI * b.cutoffHz / sampleRate);
            double k = Math.sqrt(2.0);
            b.a1 = 1.0 / (1.0 + g * (g + k));
            b.a2 = g * b.a1;
            b.a3 = g * b.a2;
            b.cachedCutoff = b.cutoffHz;
        }
        double v3 = x - b.ic2eq;
        double v1 = b.a1 * b.ic1eq + b.a2 * v3;
        double v2 = b.ic2eq + b.a2 * b.ic1eq + b.a3 * v3;
        b.ic1eq = 2.0 * v1 - b.ic1eq;
        b.ic2eq = 2.0 * v2 - b.ic2eq;
        return v2;
    }

    /**
     * Setzt einen True-Peak-Limiter auf dem Master-Bus ({@code #2027}); {@code null} entfernt ihn.
     *
     * @param limiter Mono-Limiter oder {@code null}
     */
    public void setMasterLimiter(TruePeakLimiter limiter) {
        if (limiter != null && limiter.channels() != 1) {
            throw new IllegalArgumentException("Master limiter must be mono for the bus matrix");
        }
        masterLimiter = limiter;
    }

    /**
     * Aktueller Gain eines Busses in dB.
     *
     * @param bus Busname
     * @return Gain in dB
     */
    public double currentGainDb(String bus) {
        return bus(bus).gainDb;
    }

    /**
     * Aktueller Cutoff eines Busses in Hz.
     *
     * @param bus Busname
     * @return Cutoff in Hz
     */
    public double currentCutoffHz(String bus) {
        return bus(bus).cutoffHz;
    }

    /**
     * Effektive lineare Verstärkung eines Busses inklusive aller Vorfahren.
     *
     * @param bus Busname
     * @return Produkt der linearen Gains bis {@link #MASTER}
     */
    public double effectiveGainLinear(String bus) {
        double g = 1.0;
        int i = index.get(bus(bus).name);
        while (i >= 0) {
            Bus b = buses.get(i);
            g *= dbToLinear(b.gainDb);
            i = b.parent;
        }
        return g;
    }

    /**
     * Ob gerade eine Überblendung läuft.
     *
     * @return {@code true} während einer Überblendung
     */
    public boolean isFading() {
        return fadePosition < fadeFrames;
    }

    /**
     * Name des Elternbusses.
     *
     * @param bus Busname
     * @return Elternname oder {@code null} für {@link #MASTER}
     */
    public String parentOf(String bus) {
        Bus b = bus(bus);
        return b.parent < 0 ? null : buses.get(b.parent).name;
    }

    /**
     * Alle Busnamen in Einfügereihenfolge (Eltern vor Kindern).
     *
     * @return unveränderliche Namensliste
     */
    public List<String> busNames() {
        return List.copyOf(index.keySet());
    }

    private Bus bus(String name) {
        Integer i = index.get(name);
        if (i == null) {
            throw new IllegalArgumentException("Unknown bus: " + name);
        }
        return buses.get(i);
    }

    private double clampCutoff(double hz) {
        return Math.clamp(hz, 10.0, sampleRate * 0.45);
    }

    private static double clampGain(double db) {
        return Math.max(MIN_GAIN_DB, db);
    }

    private static double dbToLinear(double db) {
        return db <= MIN_GAIN_DB ? 0.0 : Math.pow(10.0, db / 20.0);
    }
}
