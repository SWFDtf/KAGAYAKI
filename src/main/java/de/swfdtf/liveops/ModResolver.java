package de.swfdtf.liveops;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Abhängigkeitsauflöser für Mods ({@code #5826}).
 *
 * <p>Prüft doppelte IDs, fehlende und versionsunverträgliche Abhängigkeiten, Konflikte und Zyklen und berechnet
 * per topologischer Sortierung (Kahn, bei Gleichstand alphabetisch für Determinismus) eine Ladereihenfolge, in der
 * jede Abhängigkeit vor ihrem Nutzer steht. Fehler werden nie als Ausnahme geworfen, sondern als verständliche
 * deutsche Meldungen in {@link Resolution#problems()} geliefert; die Ladereihenfolge ist dann leer.
 */
public final class ModResolver {

    /** Dateiname des Manifests in jedem Mod-Verzeichnis. */
    public static final String MANIFEST_FILE = "mod.toml";

    private ModResolver() {
    }

    /**
     * Ergebnis der Auflösung.
     *
     * @param loadOrder gültige Ladereihenfolge (leer bei Problemen)
     * @param problems verständliche Fehlermeldungen (leer = Erfolg)
     */
    public record Resolution(List<ModManifest> loadOrder, List<String> problems) {

        /**
         * Kopiert die Listen.
         */
        public Resolution {
            loadOrder = List.copyOf(loadOrder);
            problems = List.copyOf(problems);
        }

        /**
         * Erfolg der Auflösung.
         *
         * @return {@code true}, wenn keine Probleme vorliegen
         */
        public boolean ok() {
            return problems.isEmpty();
        }
    }

    /**
     * Liest alle {@code <modsRoot>/<mod>/mod.toml} und löst sie auf; Lese- und Syntaxfehler werden als Probleme
     * gemeldet.
     *
     * @param modsRoot Mod-Wurzelverzeichnis
     * @return Ergebnis
     */
    public static Resolution resolveDirectory(Path modsRoot) {
        List<ModManifest> manifests = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        if (!Files.isDirectory(modsRoot)) {
            return new Resolution(List.of(), List.of());
        }
        List<Path> dirs = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(modsRoot, Files::isDirectory)) {
            ds.forEach(dirs::add);
        } catch (IOException e) {
            return new Resolution(List.of(), List.of("Mod-Verzeichnis nicht lesbar: " + modsRoot + " ("
                    + e.getMessage() + ")"));
        }
        dirs.sort(null);
        for (Path dir : dirs) {
            Path manifest = dir.resolve(MANIFEST_FILE);
            if (!Files.isRegularFile(manifest)) {
                continue;
            }
            try {
                manifests.add(ModManifest.parse(dir.getFileName() + "/" + MANIFEST_FILE,
                        Files.readString(manifest, StandardCharsets.UTF_8)));
            } catch (ModManifestException e) {
                problems.add(e.getMessage());
            } catch (IOException e) {
                problems.add(dir.getFileName() + "/" + MANIFEST_FILE + ": nicht lesbar (" + e.getMessage() + ")");
            }
        }
        Resolution r = resolve(manifests);
        problems.addAll(r.problems());
        return problems.isEmpty() ? r : new Resolution(List.of(), problems);
    }

    /**
     * Löst eine Menge von Manifesten auf.
     *
     * @param mods installierte Mods
     * @return Ergebnis mit Ladereihenfolge oder Problemen
     */
    public static Resolution resolve(Collection<ModManifest> mods) {
        List<String> problems = new ArrayList<>();
        Map<String, ModManifest> byId = new TreeMap<>();
        for (ModManifest m : mods) {
            ModManifest prev = byId.putIfAbsent(m.id(), m);
            if (prev != null) {
                problems.add("Mod '" + m.id() + "' ist doppelt installiert (Versionen " + prev.version() + " und "
                        + m.version() + ").");
            }
        }
        Map<String, Set<String>> edges = new TreeMap<>();
        for (ModManifest m : byId.values()) {
            Set<String> deps = new TreeSet<>();
            for (Map.Entry<String, ModManifest.VersionRange> d : new TreeMap<>(m.dependencies()).entrySet()) {
                String depId = d.getKey();
                ModManifest dep = byId.get(depId);
                if (depId.equals(m.id())) {
                    problems.add("Zyklische Abhängigkeit: '" + m.id() + "' hängt von sich selbst ab.");
                } else if (dep == null) {
                    problems.add("Mod '" + m.id() + "' " + m.version() + " benötigt '" + depId + "' ("
                            + d.getValue() + "), aber '" + depId + "' ist nicht installiert.");
                } else if (!d.getValue().matches(dep.version())) {
                    problems.add("Mod '" + m.id() + "' " + m.version() + " benötigt '" + depId + "' ("
                            + d.getValue() + "), installiert ist aber Version " + dep.version() + ".");
                } else {
                    deps.add(depId);
                }
            }
            edges.put(m.id(), deps);
        }
        Set<String> reportedPairs = new HashSet<>();
        for (ModManifest m : byId.values()) {
            for (Map.Entry<String, ModManifest.VersionRange> c : new TreeMap<>(m.conflicts()).entrySet()) {
                ModManifest other = byId.get(c.getKey());
                if (other == null || other == m || !c.getValue().matches(other.version())) {
                    continue;
                }
                String pair = m.id().compareTo(other.id()) < 0
                        ? m.id() + "|" + other.id()
                        : other.id() + "|" + m.id();
                if (reportedPairs.add(pair)) {
                    problems.add("Mod '" + m.id() + "' " + m.version() + " ist unverträglich mit '" + other.id()
                            + "' " + other.version() + " (Konflikt '" + c.getValue() + "'); bitte einen der beiden"
                            + " entfernen.");
                }
            }
        }
        List<String> order = topologicalOrder(edges, problems);
        if (!problems.isEmpty()) {
            return new Resolution(List.of(), problems);
        }
        List<ModManifest> loadOrder = new ArrayList<>(order.size());
        for (String id : order) {
            loadOrder.add(byId.get(id));
        }
        return new Resolution(loadOrder, List.of());
    }

    private static List<String> topologicalOrder(Map<String, Set<String>> edges, List<String> problems) {
        Map<String, Integer> remaining = new HashMap<>();
        Map<String, List<String>> dependents = new HashMap<>();
        for (Map.Entry<String, Set<String>> e : edges.entrySet()) {
            remaining.put(e.getKey(), e.getValue().size());
            for (String dep : e.getValue()) {
                dependents.computeIfAbsent(dep, k -> new ArrayList<>()).add(e.getKey());
            }
        }
        TreeSet<String> ready = new TreeSet<>();
        remaining.forEach((id, n) -> {
            if (n == 0) {
                ready.add(id);
            }
        });
        List<String> order = new ArrayList<>(edges.size());
        while (!ready.isEmpty()) {
            String id = ready.pollFirst();
            order.add(id);
            for (String user : dependents.getOrDefault(id, List.of())) {
                if (remaining.merge(user, -1, Integer::sum) == 0) {
                    ready.add(user);
                }
            }
        }
        if (order.size() == edges.size()) {
            return order;
        }
        Set<String> stuck = new TreeSet<>(edges.keySet());
        stuck.removeAll(order);
        Set<String> inCycle = new HashSet<>();
        Set<String> done = new HashSet<>();
        for (String start : stuck) {
            if (!done.contains(start)) {
                findCycle(start, edges, stuck, new ArrayDeque<>(), new HashSet<>(), done, inCycle, problems);
            }
        }
        for (String id : stuck) {
            if (!inCycle.contains(id)) {
                problems.add("Mod '" + id + "' kann nicht geladen werden, weil eine seiner Abhängigkeiten in einem"
                        + " Zyklus liegt.");
            }
        }
        return order;
    }

    private static void findCycle(String node, Map<String, Set<String>> edges, Set<String> stuck,
                                  Deque<String> path, Set<String> onPath, Set<String> done, Set<String> inCycle,
                                  List<String> problems) {
        path.addLast(node);
        onPath.add(node);
        for (String next : edges.get(node)) {
            if (!stuck.contains(next) || done.contains(next)) {
                continue;
            }
            if (onPath.contains(next)) {
                List<String> cycle = new ArrayList<>();
                boolean collecting = false;
                for (String p : path) {
                    collecting |= p.equals(next);
                    if (collecting) {
                        cycle.add(p);
                    }
                }
                inCycle.addAll(cycle);
                cycle.add(next);
                problems.add("Zyklische Abhängigkeit: " + String.join(" → ", cycle)
                        + ". Mindestens eine dieser Abhängigkeiten muss entfernt werden.");
            } else {
                findCycle(next, edges, stuck, path, onPath, done, inCycle, problems);
            }
        }
        onPath.remove(node);
        path.removeLast();
        done.add(node);
    }
}
