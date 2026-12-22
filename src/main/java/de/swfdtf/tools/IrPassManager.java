package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Registriert, ordnet und führt KIR-Passes aus und hält Analyse-Ergebnisse je Funktion vor ({@code #5304}).
 *
 * <p>Die Pipeline ist eine Liste registrierter Pass-Namen; sie lässt sich per {@link #configure(List)} oder aus
 * dem Abschnitt {@code [ir]} einer {@code kagayaki.toml} ({@code passes = ["constfold", "dce"]}) setzen. Ein
 * Analyse-Ergebnis bleibt gültig, solange sich die Funktion nicht ändert oder der ändernde Pass die Analyse in
 * {@link IrPass#preservedAnalyses()} nennt. Nach jedem Pass prüft {@link IrVerifier} das Modul.</p>
 *
 * <p>Nicht threadsicher.</p>
 */
public final class IrPassManager {

    private static final Pattern PASSES = Pattern.compile("(?<![\\w-])passes\\s*=\\s*\\[([^\\]]*)]");
    private static final Pattern PASSES_KEY = Pattern.compile("(?<![\\w-])passes\\s*=");

    /** Zugriff der Passes auf gecachte Analysen. */
    public interface Analyses {
        /**
         * Liefert das Analyse-Ergebnis, bei Bedarf neu berechnet.
         *
         * @param function Funktion
         * @param analysis Analyse
         * @param <R>      Ergebnistyp
         * @return Ergebnis
         */
        <R> R get(KagayakiIr.Function function, IrAnalysis<R> analysis);
    }

    /**
     * Anwendung eines Passes auf eine Funktion.
     *
     * @param index  Position in der Pipeline (ab 0)
     * @param pass   Pass-Name
     * @param before Funktion vor dem Pass
     * @param after  Funktion nach dem Pass
     */
    public record Step(int index, String pass, KagayakiIr.Function before, KagayakiIr.Function after) {
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param module optimiertes Modul
     * @param steps  alle Pass-Anwendungen in Ausführungsreihenfolge
     */
    public record Result(KagayakiIr.Module module, List<Step> steps) {
        /**
         * Kopiert die Liste.
         *
         * @param module Modul
         * @param steps  Schritte
         */
        public Result {
            steps = List.copyOf(steps);
        }
    }

    private static final class CacheEntry {
        private KagayakiIr.Function function;
        private final Map<IrAnalysis<?>, Object> results = new HashMap<>();
    }

    private final Map<String, IrPass> registry = new LinkedHashMap<>();
    private final Map<String, CacheEntry> cache = new HashMap<>();
    private final Map<String, Integer> computations = new HashMap<>();
    private List<String> pipeline = List.of();

    /** Erzeugt einen Manager ohne Passes und mit leerer Pipeline. */
    public IrPassManager() {
    }

    /**
     * Liefert einen Manager mit den Standard-Passes aus {@link IrStandardPasses} in deren Reihenfolge.
     *
     * @return Manager mit konfigurierter Standard-Pipeline
     */
    public static IrPassManager standard() {
        IrPassManager manager = new IrPassManager();
        List<String> names = new ArrayList<>();
        for (IrPass pass : IrStandardPasses.all()) {
            manager.register(pass);
            names.add(pass.name());
        }
        manager.configure(names);
        return manager;
    }

    /**
     * Registriert einen Pass; er läuft erst, wenn die Pipeline ihn nennt.
     *
     * @param pass Pass
     * @throws IllegalArgumentException bei doppeltem Namen
     */
    public void register(IrPass pass) {
        Objects.requireNonNull(pass, "pass");
        if (registry.putIfAbsent(pass.name(), pass) != null) {
            throw new IllegalArgumentException("Pass doppelt registriert: " + pass.name());
        }
    }

    /**
     * Legt Reihenfolge und Auswahl der Passes fest; ein Name darf mehrfach vorkommen.
     *
     * @param names Pass-Namen
     * @throws IllegalArgumentException bei unbekanntem Namen (die alte Pipeline bleibt)
     */
    public void configure(List<String> names) {
        for (String name : names) {
            if (!registry.containsKey(name)) {
                throw new IllegalArgumentException("Unbekannter KIR-Pass: " + name);
            }
        }
        pipeline = List.copyOf(names);
    }

    /**
     * Setzt die Pipeline aus einem {@code kagayaki.toml}-Text. Fehlt {@code [ir] passes}, bleibt sie unverändert.
     *
     * @param toml Dateiinhalt
     * @throws IllegalArgumentException bei unbekanntem Pass-Namen oder wenn {@code passes} keine Liste ist
     */
    public void configureFromToml(String toml) {
        boolean inIr = false;
        StringBuilder section = new StringBuilder();
        for (String raw : toml.split("\\R")) {
            int hash = raw.indexOf('#');
            String line = (hash < 0 ? raw : raw.substring(0, hash)).strip();
            if (line.startsWith("[") && line.endsWith("]") && !line.contains("=")) {
                inIr = line.equals("[ir]");
            } else if (inIr) {
                section.append(line).append(' ');
            }
        }
        Matcher m = PASSES.matcher(section);
        if (!m.find()) {
            if (PASSES_KEY.matcher(section).find()) {
                throw new IllegalArgumentException("[ir] passes muss eine Liste sein: passes = [\"dce\"]");
            }
            return;
        }
        List<String> names = new ArrayList<>();
        for (String item : m.group(1).split(",")) {
            String name = item.strip().replace("\"", "");
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        configure(names);
    }

    /**
     * Liefert die aktive Pipeline.
     *
     * @return Pass-Namen in Ausführungsreihenfolge
     */
    public List<String> pipeline() {
        return pipeline;
    }

    /**
     * Führt die Pipeline aus: jeder Pass läuft über alle Funktionen, bevor der nächste beginnt.
     *
     * @param module Eingabemodul
     * @return optimiertes Modul und Zwischenstände
     * @throws IrVerifier.IrVerificationException wenn ein Pass ungültiges KIR erzeugt
     */
    public Result run(KagayakiIr.Module module) {
        KagayakiIr.Module current = module;
        List<Step> steps = new ArrayList<>();
        for (int i = 0; i < pipeline.size(); i++) {
            IrPass pass = registry.get(pipeline.get(i));
            List<KagayakiIr.Function> next = new ArrayList<>();
            for (KagayakiIr.Function before : current.functions()) {
                KagayakiIr.Function after = DebugLocationTracker.repair(before, pass.run(before, analyses()));
                if (!after.equals(before)) {
                    invalidate(before, after, pass);
                }
                next.add(after);
                steps.add(new Step(i, pass.name(), before, after));
            }
            current = new KagayakiIr.Module(current.name(), current.sourceFile(), next);
            IrVerifier.verifyOrThrow(current);
        }
        return new Result(current, steps);
    }

    /**
     * Liefert den gecachten Analyse-Zugriff (auch außerhalb eines Laufs nutzbar).
     *
     * @return Zugriff
     */
    public Analyses analyses() {
        return new Analyses() {
            @Override
            public <R> R get(KagayakiIr.Function function, IrAnalysis<R> analysis) {
                return lookup(function, analysis);
            }
        };
    }

    /**
     * Liefert, wie oft eine Analyse für eine Funktion tatsächlich berechnet wurde.
     *
     * @param analysis Analyse
     * @param function Funktionsname
     * @return Anzahl der Berechnungen
     */
    public int computationCount(IrAnalysis<?> analysis, String function) {
        return computations.getOrDefault(analysis.name() + '@' + function, 0);
    }

    @SuppressWarnings("unchecked")
    private <R> R lookup(KagayakiIr.Function function, IrAnalysis<R> analysis) {
        CacheEntry entry = cache.computeIfAbsent(function.name(), k -> new CacheEntry());
        if (!function.equals(entry.function)) {
            entry.results.clear();
            entry.function = function;
        }
        Object result = entry.results.get(analysis);
        if (result == null) {
            result = Objects.requireNonNull(analysis.compute().apply(function), analysis.name());
            entry.results.put(analysis, result);
            computations.merge(analysis.name() + '@' + function.name(), 1, Integer::sum);
        }
        return (R) result;
    }

    private void invalidate(KagayakiIr.Function before, KagayakiIr.Function after, IrPass pass) {
        CacheEntry entry = cache.get(before.name());
        if (entry == null) {
            return;
        }
        if (before.equals(entry.function)) {
            entry.results.keySet().retainAll(pass.preservedAnalyses());
        } else {
            entry.results.clear();
        }
        entry.function = after;
    }
}
