package de.swfdtf.liveops;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Mod-Konflikterkennung ({@code #5845}): dieselbe Datei oder derselbe Hook in mehreren aktiven Mods. Es gewinnt die
 * oberste, also in der Ladereihenfolge letzte Ebene.
 */
public final class ModConflicts {

    private ModConflicts() {
    }

    /** Art der Überschneidung. */
    public enum Kind {
        /** Gleiche Datei. */
        FILE,
        /** Gleicher Hook. */
        HOOK
    }

    /**
     * Ein Konflikt.
     *
     * @param kind Art
     * @param name Dateipfad oder Hook-Name
     * @param mods beteiligte Mod-IDs, niedrigste Ebene zuerst
     */
    public record Conflict(Kind kind, String name, List<String> mods) {

        /**
         * Kopiert die Liste.
         */
        public Conflict {
            mods = List.copyOf(mods);
        }

        /**
         * Gewinnende Ebene.
         *
         * @return Mod-ID
         */
        public String winner() {
            return mods.get(mods.size() - 1);
        }

        /**
         * Warntext für das Mod-Menü.
         *
         * @return Text
         */
        public String warning() {
            return "Konflikt: " + (kind == Kind.FILE ? "Datei " : "Hook ") + name + " in " + String.join(", ", mods)
                    + " – es gewinnt " + winner() + " (Ebene " + mods.size() + " von " + mods.size() + ").";
        }
    }

    /**
     * Sucht Konflikte.
     *
     * @param loadOrder aktive Mods in Ladereihenfolge
     * @return Konflikte, sortiert nach Art und Name
     * @throws IOException wenn ein Mod-Verzeichnis nicht lesbar ist
     */
    public static List<Conflict> detect(List<InstalledMod> loadOrder) throws IOException {
        Map<String, List<String>> files = new TreeMap<>();
        Map<String, List<String>> hooks = new TreeMap<>();
        for (InstalledMod mod : loadOrder) {
            String id = mod.manifest().id();
            for (String file : overlayFiles(mod.directory())) {
                files.computeIfAbsent(file, k -> new ArrayList<>()).add(id);
            }
            for (String hook : mod.manifest().hooks()) {
                hooks.computeIfAbsent(hook, k -> new ArrayList<>()).add(id);
            }
        }
        List<Conflict> conflicts = new ArrayList<>();
        files.forEach((name, mods) -> add(conflicts, Kind.FILE, name, mods));
        hooks.forEach((name, mods) -> add(conflicts, Kind.HOOK, name, mods));
        return conflicts;
    }

    private static void add(List<Conflict> out, Kind kind, String name, List<String> mods) {
        if (mods.size() > 1) {
            out.add(new Conflict(kind, name, mods));
        }
    }

    private static List<String> overlayFiles(Path root) throws IOException {
        List<String> result = new ArrayList<>();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String name = root.relativize(file).toString().replace('\\', '/');
                // Manifest und Skripte überlagern keine Spieldateien.
                if (!name.equals(ModResolver.MANIFEST_FILE) && !name.endsWith(".vjava")) {
                    result.add(name);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return result;
    }
}
