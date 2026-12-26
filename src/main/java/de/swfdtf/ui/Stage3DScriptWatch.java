package de.swfdtf.ui;

import de.swfdtf.parser.HotReloadWatcher;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Meldet im Entwicklungsmodus gespeicherte {@code .vjava}-Dateien mit 3D-Definitionen ({@code object3d},
 * {@code room3d}) und {@code .java}-Dateien. Andere Skripte bleiben beim Neuladen auf Knopfdruck.
 */
final class Stage3DScriptWatch {

    private static final double INTERVAL_SECONDS = 0.5;
    private static final Pattern DECLARATION = Pattern.compile("(?m)^(object3d|room3d)\\s");

    private final HotReloadWatcher watcher;
    private final Set<Path> declaring = new HashSet<>();
    private double waited;

    Stage3DScriptWatch(Path projectRoot) {
        this.watcher = new HotReloadWatcher(projectRoot);
        watcher.initializeSnapshot();
        try (var files = Files.walk(watcher.getProjectRoot())) {
            files.filter(f -> f.toString().endsWith(".vjava") && declares(f)).forEach(declaring::add);
        } catch (IOException | UncheckedIOException e) {
            // Unlesbare Ordner: dann meldet sich die Datei erst nach der naechsten Aenderung.
            declaring.clear();
        }
    }

    /** {@code true}, wenn seit der letzten Meldung eine Datei mit 3D-Definitionen geaendert wurde. */
    boolean poll(double seconds) {
        waited += seconds;
        if (waited < INTERVAL_SECONDS) {
            return false;
        }
        waited = 0;
        HotReloadWatcher.ReloadDelta delta;
        try {
            delta = watcher.pollChanges();
        } catch (UncheckedIOException e) {
            return false;
        }
        boolean changed = false;
        for (Path file : delta.added()) {
            changed |= update(file);
        }
        for (Path file : delta.modified()) {
            changed |= update(file);
        }
        for (Path file : delta.deleted()) {
            changed |= declaring.remove(file) || file.toString().endsWith(".java");
        }
        return changed;
    }

    /** Ob die Datei Definitionen hat oder hatte; eigene Java-Klassen laden immer neu. */
    private boolean update(Path file) {
        if (file.toString().endsWith(".java")) {
            return true;
        }
        if (declares(file)) {
            declaring.add(file);
            return true;
        }
        return declaring.remove(file);
    }

    private static boolean declares(Path file) {
        try {
            return file.toString().endsWith(".vjava")
                    && DECLARATION.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).find();
        } catch (IOException e) {
            return false;
        }
    }
}
