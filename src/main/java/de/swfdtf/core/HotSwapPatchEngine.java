package de.swfdtf.core;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Hot-Swap-Patch-Engine für {@code .vjava}-Statements und {@code @->{...}<<}-Blöcke im Live-Lauf ({@code #1239}).
 *
 * <p>Die Engine verwaltet benannte Quell-Einheiten (z. B. Label-Statements und Java-Block-Code) als
 * XXH3-64-Inhaltshashes. Ein beliebiger Thread (Datei-Watcher, Studio) reicht mit {@link #submit(Map, Object)}
 * einen neuen Stand ein; die Engine berechnet die Differenz (geändert/neu/entfernt) und hält den Patch bereit.
 * Der Haupt-Loop ruft {@link #applyAtStepBoundary()} unmittelbar vor dem nächsten Skript-Step auf: erst dort wird
 * der Patch über den {@link PatchApplier} (z. B. {@code ScriptRuntime#hotSwapProject}) eingespielt. Damit bleibt
 * der Instruktionszeiger stabil und alle Laufzeitvariablen bleiben unangetastet; ein fehlschlagender Patch
 * (Compile-Fehler) lässt den laufenden Stand unverändert.</p>
 *
 * @param <P> Nutzlast eines Patches (z. B. der aktualisierte Projekt-AST)
 */
public final class HotSwapPatchEngine<P> {

    /**
     * Spielt einen Patch atomar in die laufende Instanz ein.
     *
     * @param <P> Nutzlast eines Patches
     */
    @FunctionalInterface
    public interface PatchApplier<P> {
        /**
         * Kompiliert und tauscht die geänderten Einheiten ein.
         *
         * @param payload      Patch-Nutzlast
         * @param changedUnits geänderte, neue und entfernte Einheiten
         * @throws Exception wenn der Patch nicht eingespielt werden kann (Stand bleibt unverändert)
         */
        void apply(P payload, Set<String> changedUnits) throws Exception;
    }

    /**
     * Ergebnis eines Patch-Versuchs an einer Step-Grenze.
     *
     * @param generation   Patch-Generation nach dem Versuch
     * @param changedUnits Einheiten mit geändertem Inhalt
     * @param addedUnits   neu hinzugekommene Einheiten
     * @param removedUnits entfernte Einheiten
     * @param applied      {@code true}, wenn der Patch eingespielt wurde
     * @param error        Fehlermeldung bei Misserfolg, sonst leer
     */
    public record PatchReport(
            long generation,
            Set<String> changedUnits,
            Set<String> addedUnits,
            Set<String> removedUnits,
            boolean applied,
            String error
    ) {
        /** Erzwingt unveränderliche Mengen und eine nicht-leere Fehlerzeichenkette. */
        public PatchReport {
            changedUnits = Collections.unmodifiableSet(new LinkedHashSet<>(changedUnits));
            addedUnits = Collections.unmodifiableSet(new LinkedHashSet<>(addedUnits));
            removedUnits = Collections.unmodifiableSet(new LinkedHashSet<>(removedUnits));
            error = error != null ? error : "";
        }
    }

    private record Pending<P>(P payload, Map<String, Long> hashes, Set<String> changed, Set<String> added,
                              Set<String> removed) {
    }

    private final PatchApplier<P> applier;
    private final Object lock = new Object();
    private Map<String, Long> appliedHashes;
    private Pending<P> pending;
    private long generation;

    /**
     * Erzeugt eine Engine für den aktuell laufenden Stand.
     *
     * @param initialUnits Einheit → Quelltext des laufenden Stands
     * @param applier      spielt Patches an der Step-Grenze ein
     */
    public HotSwapPatchEngine(Map<String, String> initialUnits, PatchApplier<P> applier) {
        this.applier = Objects.requireNonNull(applier, "applier");
        this.appliedHashes = hashAll(Objects.requireNonNull(initialUnits, "initialUnits"));
    }

    /**
     * Reicht einen neuen Quellstand ein (thread-sicher). Ein späterer Stand ersetzt einen noch nicht
     * eingespielten früheren.
     *
     * @param units   Einheit → Quelltext des neuen Stands
     * @param payload Nutzlast für den {@link PatchApplier}
     * @return {@code true}, wenn sich mindestens eine Einheit unterscheidet und ein Patch bereitsteht
     */
    public boolean submit(Map<String, String> units, P payload) {
        Objects.requireNonNull(payload, "payload");
        Map<String, Long> hashes = hashAll(Objects.requireNonNull(units, "units"));
        synchronized (lock) {
            Set<String> changed = new LinkedHashSet<>();
            Set<String> added = new LinkedHashSet<>();
            Set<String> removed = new LinkedHashSet<>();
            for (Map.Entry<String, Long> e : hashes.entrySet()) {
                Long old = appliedHashes.get(e.getKey());
                if (old == null) {
                    added.add(e.getKey());
                } else if (!old.equals(e.getValue())) {
                    changed.add(e.getKey());
                }
            }
            for (String key : appliedHashes.keySet()) {
                if (!hashes.containsKey(key)) {
                    removed.add(key);
                }
            }
            if (changed.isEmpty() && added.isEmpty() && removed.isEmpty()) {
                pending = null;
                return false;
            }
            pending = new Pending<>(payload, hashes, changed, added, removed);
            return true;
        }
    }

    /**
     * Prüft, ob ein Patch auf die nächste Step-Grenze wartet.
     *
     * @return {@code true} bei wartendem Patch
     */
    public boolean hasPending() {
        synchronized (lock) {
            return pending != null;
        }
    }

    /**
     * Spielt einen wartenden Patch ein; aufzurufen unmittelbar vor dem nächsten Skript-Step.
     *
     * @return Bericht, oder leer, wenn kein Patch wartet
     */
    public Optional<PatchReport> applyAtStepBoundary() {
        Pending<P> p;
        synchronized (lock) {
            p = pending;
            pending = null;
        }
        if (p == null) {
            return Optional.empty();
        }
        Set<String> all = new LinkedHashSet<>(p.changed());
        all.addAll(p.added());
        all.addAll(p.removed());
        try {
            applier.apply(p.payload(), Collections.unmodifiableSet(all));
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            return Optional.of(new PatchReport(generation(), p.changed(), p.added(), p.removed(), false, msg));
        }
        synchronized (lock) {
            appliedHashes = p.hashes();
            generation++;
            return Optional.of(new PatchReport(generation, p.changed(), p.added(), p.removed(), true, ""));
        }
    }

    /**
     * Liefert die Anzahl erfolgreich eingespielter Patches.
     *
     * @return Patch-Generation
     */
    public long generation() {
        synchronized (lock) {
            return generation;
        }
    }

    private static Map<String, Long> hashAll(Map<String, String> units) {
        Map<String, Long> out = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : units.entrySet()) {
            String src = e.getValue() != null ? e.getValue() : "";
            out.put(Objects.requireNonNull(e.getKey(), "unit id"), Xxh3.hash64(src.getBytes(StandardCharsets.UTF_8)));
        }
        return Collections.unmodifiableMap(out);
    }
}
