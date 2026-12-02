package de.swfdtf.parser;

import de.swfdtf.parser.VJavaAudioAst.AudioDeclaration;
import de.swfdtf.parser.VJavaAudioAst.DspBusDecl;
import de.swfdtf.parser.VJavaAudioAst.MusicGraphDecl;
import de.swfdtf.parser.VJavaAudioAst.MusicStateDecl;
import de.swfdtf.parser.VJavaAudioAst.Property;
import de.swfdtf.parser.VJavaAudioAst.SourceSpan;
import de.swfdtf.parser.VJavaAudioAst.StingerDecl;
import de.swfdtf.parser.VJavaAudioAst.TransitionDecl;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Statische Analyse der Adaptive-Music- und DSP-Graph-Deklarationen ({@code #2049}).
 *
 * <p>Prüft Zyklenfreiheit der {@code dsp_bus}-Verbindungen ({@code -> parent}), das Vorhandensein der Stem-Dateien,
 * konsistente Abtastraten und Stem-Längen sowie die Erreichbarkeit aller {@code state}-Knoten eines
 * {@code music_graph} vom Startzustand. Die Analyse ist frei von Datei- und Audio-Abhängigkeiten: Audio-Metadaten
 * liefert ein {@link StemProbe}, den {@code de.swfdtf.tools.VJavaLinter} über den Audio-Decoder bereitstellt.</p>
 */
public final class VJavaAudioGraphAnalyzer {

    /** Toleranz in Sekunden, innerhalb derer zwei Stem-Längen als gleich lang gelten. */
    public static final double DURATION_TOLERANCE_SECONDS = 0.002;

    private VJavaAudioGraphAnalyzer() {
    }

    /** Stabile Fehlercodes der Audio-Graph-Analyse. */
    public enum Code {
        /** Zyklus in den {@code dsp_bus}-Verbindungen. */
        AUDIO_GRAPH_CYCLE,
        /** Stems desselben Zustands haben unterschiedliche Längen. */
        STEM_DURATION_MISMATCH,
        /** Zustand ist vom Startzustand aus über keine Transition erreichbar. */
        UNREACHABLE_MUSIC_STATE,
        /** Referenzierte Stem- oder Stinger-Datei existiert nicht. */
        MISSING_STEM_FILE,
        /** Stems eines {@code music_graph} haben unterschiedliche Abtastraten. */
        STEM_SAMPLE_RATE_MISMATCH
    }

    /**
     * Audio-Metadaten einer Datei.
     *
     * @param sampleRate      Abtastrate in Hz ({@code <= 0}, wenn unbekannt)
     * @param durationSeconds Länge in Sekunden ({@code NaN}, wenn unbekannt)
     */
    public record StemInfo(int sampleRate, double durationSeconds) {
    }

    /** Liefert Audio-Metadaten zu einem Asset-Pfad der Deklaration. */
    @FunctionalInterface
    public interface StemProbe {
        /**
         * Untersucht eine Audiodatei.
         *
         * @param assetPath Pfad, wie er in der Deklaration steht (ohne Anführungszeichen)
         * @return Metadaten oder {@link Optional#empty()}, wenn die Datei nicht existiert
         */
        Optional<StemInfo> probe(String assetPath);
    }

    /**
     * Einzelner Befund mit exakter Quellposition.
     *
     * @param code       Fehlercode
     * @param message    Meldung
     * @param sourceFile Quelldatei
     * @param line       1-basierte Zeile
     * @param column     1-basierte Spalte
     */
    public record Finding(Code code, String message, String sourceFile, int line, int column) {
    }

    /**
     * Analysiert Audio-Deklarationen.
     *
     * @param declarations Deklarationen (beliebig viele Dateien; Spans tragen ihre Datei)
     * @param probe        Audio-Metadaten
     * @return Befunde in Quellreihenfolge je Prüfung
     */
    public static List<Finding> analyze(List<? extends AudioDeclaration> declarations, StemProbe probe) {
        Objects.requireNonNull(declarations, "declarations must not be null");
        Objects.requireNonNull(probe, "probe must not be null");
        List<Finding> out = new ArrayList<>();
        List<DspBusDecl> buses = new ArrayList<>();
        for (AudioDeclaration d : declarations) {
            if (d instanceof DspBusDecl bus) {
                buses.add(bus);
            } else if (d instanceof MusicGraphDecl graph) {
                analyzeMusicGraph(graph, probe, out);
            }
        }
        findBusCycles(buses, out);
        return List.copyOf(out);
    }

    // ---- DSP-Zyklen ----

    private static void findBusCycles(List<DspBusDecl> buses, List<Finding> out) {
        Map<String, DspBusDecl> byName = new LinkedHashMap<>();
        for (DspBusDecl b : buses) {
            byName.putIfAbsent(b.name(), b);
        }
        Set<String> done = new HashSet<>();
        for (DspBusDecl start : byName.values()) {
            List<String> path = new ArrayList<>();
            Set<String> onPath = new HashSet<>();
            String cur = start.name();
            while (cur != null && !done.contains(cur)) {
                if (!onPath.add(cur)) {
                    reportCycle(path.subList(path.indexOf(cur), path.size()), byName, out);
                    break;
                }
                path.add(cur);
                DspBusDecl d = byName.get(cur);
                cur = d == null ? null : d.parent();
            }
            done.addAll(path);
        }
    }

    private static void reportCycle(List<String> cycle, Map<String, DspBusDecl> byName, List<Finding> out) {
        DspBusDecl first = null;
        for (String name : cycle) {
            DspBusDecl d = byName.get(name);
            if (first == null || d.span().startLine() < first.span().startLine()) {
                first = d;
            }
        }
        List<String> shown = new ArrayList<>(cycle);
        int at = shown.indexOf(first.name());
        List<String> ring = new ArrayList<>(shown.subList(at, shown.size()));
        ring.addAll(shown.subList(0, at));
        ring.add(first.name());
        SourceSpan s = first.span();
        out.add(new Finding(Code.AUDIO_GRAPH_CYCLE,
                "Zyklus in den DSP-Verbindungen: " + String.join(" -> ", ring), s.sourceFile(), s.startLine(),
                s.startColumn()));
    }

    // ---- Musik-Graph ----

    private static void analyzeMusicGraph(MusicGraphDecl graph, StemProbe probe, List<Finding> out) {
        checkReachability(graph, out);
        checkStems(graph, probe, out);
    }

    private static void checkReachability(MusicGraphDecl graph, List<Finding> out) {
        if (graph.states().isEmpty()) {
            return;
        }
        String initial = graph.states().get(0).name();
        for (Property p : graph.properties()) {
            if ("initial".equals(p.key()) && !p.values().isEmpty()) {
                initial = p.value(0);
            }
        }
        Set<String> names = new LinkedHashSet<>();
        for (MusicStateDecl s : graph.states()) {
            names.add(s.name());
        }
        Set<String> reachable = new HashSet<>();
        Deque<String> work = new ArrayDeque<>();
        if (names.contains(initial)) {
            reachable.add(initial);
            work.add(initial);
        }
        for (TransitionDecl t : graph.transitions()) {
            if ("*".equals(t.from()) && reachable.add(t.to()) && names.contains(t.to())) {
                work.add(t.to());
            }
        }
        while (!work.isEmpty()) {
            String cur = work.poll();
            for (TransitionDecl t : graph.transitions()) {
                if (t.from().equals(cur) && reachable.add(t.to())) {
                    work.add(t.to());
                }
            }
        }
        for (MusicStateDecl s : graph.states()) {
            if (!reachable.contains(s.name())) {
                out.add(new Finding(Code.UNREACHABLE_MUSIC_STATE, "Musik-Zustand '" + s.name() + "' in '"
                        + graph.name() + "' ist vom Startzustand '" + initial + "' aus nicht erreichbar",
                        s.span().sourceFile(), s.span().startLine(), s.span().startColumn()));
            }
        }
    }

    private static void checkStems(MusicGraphDecl graph, StemProbe probe, List<Finding> out) {
        Map<String, Optional<StemInfo>> cache = new HashMap<>();
        StemInfo rateReference = null;
        String rateReferencePath = null;
        for (MusicStateDecl state : graph.states()) {
            StemInfo lengthReference = null;
            String lengthReferencePath = null;
            for (Property p : state.properties()) {
                if (!"stem".equals(p.key()) || p.values().isEmpty()) {
                    continue;
                }
                String path = p.value(0);
                Optional<StemInfo> info = cache.computeIfAbsent(path, probe::probe);
                if (info.isEmpty()) {
                    out.add(missing(p, "Stem-Datei '" + path + "' in Zustand '" + state.name() + "' fehlt"));
                    continue;
                }
                StemInfo si = info.get();
                if (si.sampleRate() > 0) {
                    if (rateReference == null) {
                        rateReference = si;
                        rateReferencePath = path;
                    } else if (si.sampleRate() != rateReference.sampleRate()) {
                        out.add(at(Code.STEM_SAMPLE_RATE_MISMATCH, p, "Stem '" + path + "' hat " + si.sampleRate()
                                + " Hz, '" + rateReferencePath + "' aber " + rateReference.sampleRate() + " Hz"));
                    }
                }
                if (!Double.isNaN(si.durationSeconds())) {
                    if (lengthReference == null) {
                        lengthReference = si;
                        lengthReferencePath = path;
                    } else if (Math.abs(si.durationSeconds() - lengthReference.durationSeconds())
                            > DURATION_TOLERANCE_SECONDS) {
                        out.add(at(Code.STEM_DURATION_MISMATCH, p, "Stem '" + path + "' ist "
                                + si.durationSeconds() + " s lang, '" + lengthReferencePath + "' aber "
                                + lengthReference.durationSeconds() + " s (Zustand '" + state.name() + "')"));
                    }
                }
            }
        }
        for (StingerDecl st : graph.stingers()) {
            if (st.asset() != null) {
                String path = VJavaAudioAst.unquote(st.asset());
                if (cache.computeIfAbsent(path, probe::probe).isEmpty()) {
                    SourceSpan s = st.span();
                    out.add(new Finding(Code.MISSING_STEM_FILE, "Stinger-Datei '" + path + "' fehlt",
                            s.sourceFile(), s.startLine(), s.startColumn()));
                }
            }
        }
    }

    private static Finding missing(Property p, String message) {
        return at(Code.MISSING_STEM_FILE, p, message);
    }

    private static Finding at(Code code, Property p, String message) {
        SourceSpan s = p.span();
        return new Finding(code, message, s.sourceFile(), s.startLine(), s.startColumn());
    }
}
