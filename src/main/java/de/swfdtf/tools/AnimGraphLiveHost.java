package de.swfdtf.tools;

import de.swfdtf.graphics.AnimGraphRuntime;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.PoseSource;
import de.swfdtf.graphics.SkeletonAsset;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/**
 * Laufender Animations-Graph des Spiels mit Austausch im Betrieb ({@code #4838}): hält die
 * {@link AnimGraphRuntime}, setzt die Eingabeparameter je Charakter, ruft vor jedem Tick die Treiber des
 * {@link AnimGraphDocument.Compiled}-Graphen auf (Übergangsbedingungen, Blend-Gewichte, IK-Ziele) und übernimmt einen
 * neu gespeicherten Graphen ohne Neustart.
 *
 * <p>{@link #reload(Path)} liest und übersetzt die Datei auf dem aufrufenden Thread (kein Hänger im Spiel-Tick) und
 * legt das Ergebnis ab; {@link #update(float)} tauscht es zu Beginn des nächsten Ticks aus. Charaktere, Parameterwerte
 * (nach Namen), Clip-Zeiten und der aktive Zustand je Automat (nach Zustandsnamen) bleiben erhalten, es gibt keine
 * Überblendung als Nebenwirkung. Ein fehlerhaftes Dokument lässt den alten Graphen laufen
 * ({@link #lastError()}). Alle lesenden und schreibenden Methoden sind synchronisiert; {@code update} läuft auf dem
 * Spiel-Thread, {@code reload} darf von jedem Thread kommen.</p>
 */
public final class AnimGraphLiveHost {

    private static final String[] AUX_PREFIXES = {"sm:", "bs:", "ik:"};

    private final SkeletonAsset skeleton;
    private final Function<String, PoseSource> clips;
    private final int capacity;
    private final AtomicReference<AnimGraphDocument.Compiled> pending = new AtomicReference<>();
    private final List<Map<String, Float>> inputs = new ArrayList<>();
    private AnimGraphDocument.Compiled compiled;
    private AnimGraphRuntime runtime;
    private volatile String lastError;
    private volatile int generation;
    private long ticks;

    /**
     * Erzeugt den Host.
     *
     * @param skeleton Skelett der Charaktere
     * @param clips löst Clip-Namen auf
     * @param capacity größte Charakterzahl
     * @param initial erster Graph
     */
    public AnimGraphLiveHost(SkeletonAsset skeleton, Function<String, PoseSource> clips, int capacity,
                             AnimGraphDocument initial) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        this.clips = Objects.requireNonNull(clips, "clips");
        this.capacity = capacity;
        this.compiled = initial.compile(skeleton, clips);
        this.runtime = new AnimGraphRuntime(compiled.graph(), capacity, null);
        this.generation = 1;
    }

    /**
     * Liest ein gespeichertes Dokument und legt den übersetzten Graphen für den nächsten Tick ab.
     *
     * @param file {@code .kaganim}-Datei
     * @return {@code true}, wenn der neue Graph übernommen wurde; sonst steht der Grund in {@link #lastError()}
     */
    public boolean reload(Path file) {
        try {
            reload(AnimGraphDocument.load(file));
            return true;
        } catch (IOException | RuntimeException e) {
            lastError = String.valueOf(e.getMessage());
            return false;
        }
    }

    /**
     * Übersetzt ein Dokument und legt es für den nächsten Tick ab.
     *
     * @param document Dokument
     * @throws IllegalArgumentException wenn das Dokument ungültig ist (alter Graph bleibt aktiv)
     */
    public void reload(AnimGraphDocument document) {
        try {
            pending.set(document.compile(skeleton, clips));
            lastError = null;
        } catch (IllegalArgumentException e) {
            lastError = e.getMessage();
            throw e;
        }
    }

    /**
     * Liefert den Grund des letzten fehlgeschlagenen {@link #reload}.
     *
     * @return Meldung oder {@code null}
     */
    public String lastError() {
        return lastError;
    }

    /**
     * Liefert die Nummer des aktiven Graphen (steigt mit jedem Austausch).
     *
     * @return Generation, beginnend bei 1
     */
    public int generation() {
        return generation;
    }

    /**
     * Liefert die Zahl der bisherigen Ticks.
     *
     * @return Ticks
     */
    public synchronized long ticks() {
        return ticks;
    }

    /**
     * Fügt einen Charakter hinzu.
     *
     * @return Charakterindex
     */
    public synchronized int addCharacter() {
        int c = runtime.addCharacter();
        inputs.add(new HashMap<>());
        return c;
    }

    /**
     * Setzt einen Eingabeparameter (bleibt über Graph-Austausche erhalten, sofern der Name noch existiert).
     *
     * @param character Charakter
     * @param name Parametername
     * @param value Wert
     */
    public synchronized void setInput(int character, String name, float value) {
        inputs.get(character).put(name, value);
    }

    /**
     * Schreitet einen Tick fort: tauscht einen abgelegten Graphen aus, schreibt die Eingaben, ruft die Treiber auf
     * und aktualisiert die Laufzeit.
     *
     * @param deltaSeconds Zeitschritt
     */
    public synchronized void update(float deltaSeconds) {
        AnimGraphDocument.Compiled next = pending.getAndSet(null);
        if (next != null) {
            swap(next);
        }
        for (int c = 0; c < runtime.characterCount(); c++) {
            for (Map.Entry<String, Float> e : inputs.get(c).entrySet()) {
                int index = compiled.parameter(e.getKey());
                if (index >= 0) {
                    runtime.setParameter(c, index, e.getValue());
                }
            }
            compiled.drive(runtime, c);
        }
        runtime.update(deltaSeconds);
        ticks++;
    }

    private void swap(AnimGraphDocument.Compiled next) {
        AnimGraphRuntime fresh = new AnimGraphRuntime(next.graph(), capacity, null);
        for (int c = 0; c < runtime.characterCount(); c++) {
            fresh.addCharacter();
            copyParameters(compiled, next, runtime, fresh, c);
            for (String machine : next.machineIds()) {
                restoreMachine(compiled, next, runtime, fresh, c, machine);
            }
            for (AnimGraphDocument.Node n : next.document().nodes) {
                int oldNode = compiled.graphNode(n.id);
                int newNode = next.graphNode(n.id);
                if (n.kind == AnimGraphDocument.Kind.CLIP && oldNode >= 0 && newNode >= 0
                        && compiled.document().node(n.id) != null
                        && compiled.document().node(n.id).kind == AnimGraphDocument.Kind.CLIP) {
                    fresh.restoreNode(c, newNode, 0, -1, runtime.nodeTime(c, oldNode));
                }
            }
        }
        compiled = next;
        runtime = fresh;
        generation++;
    }

    private static void copyParameters(AnimGraphDocument.Compiled oldGraph, AnimGraphDocument.Compiled newGraph,
                                       AnimGraphRuntime oldRuntime, AnimGraphRuntime newRuntime, int character) {
        for (int i = 0; i < oldGraph.graph().parameterCount(); i++) {
            String name = oldGraph.graph().parameterName(i);
            int target = newGraph.parameter(name);
            if (target >= 0 && !isAux(name)) {
                newRuntime.setParameter(character, target, oldRuntime.parameter(character, i));
            }
        }
    }

    private static boolean isAux(String name) {
        for (String prefix : AUX_PREFIXES) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static void restoreMachine(AnimGraphDocument.Compiled oldGraph, AnimGraphDocument.Compiled newGraph,
                                       AnimGraphRuntime oldRuntime, AnimGraphRuntime newRuntime, int character,
                                       String machine) {
        if (!oldGraph.machineIds().contains(machine)) {
            return;
        }
        AnimGraphDocument.MachineState was = oldGraph.machineState(oldRuntime, character, machine);
        List<AnimGraphDocument.State> states = newGraph.document().node(machine).states;
        int cur = indexOf(states, was.current());
        if (cur < 0) {
            return;
        }
        int prev = was.previous() == null ? -1 : indexOf(states, was.previous());
        float time = oldRuntime.nodeTime(character, oldGraph.graphNode(machine));
        newRuntime.setParameter(character, newGraph.parameter("sm:" + machine), cur);
        newRuntime.restoreNode(character, newGraph.graphNode(machine), cur, prev, time);
    }

    private static int indexOf(List<AnimGraphDocument.State> states, String name) {
        for (int i = 0; i < states.size(); i++) {
            if (states.get(i).name.equals(name)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Momentaufnahme der Anzeigewerte eines Charakters.
     *
     * @param tick Tick, nach dem die Werte gelten
     * @param generation Nummer des aktiven Graphen
     * @param clipWeights Clip-Knoten-ID → effektives Gewicht an der Ausgabepose
     * @param machines Zustand je Automat
     */
    public record DebugFrame(long tick, int generation, Map<String, Float> clipWeights,
                             List<AnimGraphDocument.MachineState> machines) {
    }

    /**
     * Liest Zustände und Gewichte eines Charakters konsistent zum letzten Tick.
     *
     * @param character Charakter
     * @return Momentaufnahme
     */
    public synchronized DebugFrame debugFrame(int character) {
        List<AnimGraphDocument.MachineState> states = new ArrayList<>();
        for (String id : compiled.machineIds()) {
            states.add(compiled.machineState(runtime, character, id));
        }
        return new DebugFrame(ticks, generation, compiled.clipWeights(runtime, character), states);
    }

    /**
     * Prüft ein Dokument gegen Skelett und Clip-Quelle dieses Hosts.
     *
     * @param document Dokument
     * @return Fehlermeldungen, leer = gültig
     */
    public List<String> validate(AnimGraphDocument document) {
        return document.validate(skeleton, clips);
    }

    /**
     * Liefert den aktiven übersetzten Graphen.
     *
     * @return Graph mit Treibern
     */
    public synchronized AnimGraphDocument.Compiled compiled() {
        return compiled;
    }

    /**
     * Liefert die aktive Laufzeit (nur auf dem Spiel-Thread verwenden).
     *
     * @return Laufzeit
     */
    public synchronized AnimGraphRuntime runtime() {
        return runtime;
    }

    /**
     * Liefert das Skelett.
     *
     * @return Skelett
     */
    public SkeletonAsset skeleton() {
        return skeleton;
    }

    /**
     * Liest einen Wert der Ausgabepose eines Charakters (thread-sicher).
     *
     * @param character Charakter
     * @param channel Kanal ({@code PoseBuffer.TX} …)
     * @param bone Bone
     * @return Wert
     */
    public synchronized float output(int character, int channel, int bone) {
        return runtime.output().get(channel, character, bone);
    }

    /**
     * Liefert die Ausgabepose eines Charakters als Modellraum-Gelenkpositionen (Live-Vorschau).
     *
     * @param character Charakter
     * @return {@code x,y,z} je Bone
     */
    public synchronized float[] jointPositions(int character) {
        float[] model = new float[skeleton.boneCount() * 16];
        skeleton.computeModelMatrices(runtime.output(), character, model);
        float[] out = new float[skeleton.boneCount() * 3];
        for (int b = 0; b < skeleton.boneCount(); b++) {
            out[b * 3] = model[b * 16 + 12];
            out[b * 3 + 1] = model[b * 16 + 13];
            out[b * 3 + 2] = model[b * 16 + 14];
        }
        return out;
    }

    /**
     * Liefert die Ausgabeposen.
     *
     * @return Puffer
     */
    public synchronized PoseBuffer outputBuffer() {
        return runtime.output();
    }
}
