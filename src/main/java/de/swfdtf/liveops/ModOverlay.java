package de.swfdtf.liveops;

import de.swfdtf.core.DirectoryVfsSource;
import de.swfdtf.core.VirtualFileSystem;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.UnaryOperator;

/**
 * Hängt aktive Mods als zusätzliche Ebenen in das {@link VirtualFileSystem} ein ({@code #5844}). Originaldateien
 * bleiben unverändert; spätere Mods der Ladereihenfolge liegen oben.
 */
public final class ModOverlay {

    private final VirtualFileSystem vfs;
    private final String scheme;
    /** Eingehängte Ebenen, niedrigste zuerst. */
    private volatile List<DirectoryVfsSource> layers = List.of();
    private final List<Runnable> changeListeners = new CopyOnWriteArrayList<>();

    /**
     * Erzeugt die Überlagerung.
     *
     * @param vfs Dateisystem, dessen Schema überlagert wird
     * @param scheme Schema, z. B. {@link VirtualFileSystem#RES}
     */
    public ModOverlay(VirtualFileSystem vfs, String scheme) {
        this.vfs = Objects.requireNonNull(vfs, "vfs");
        this.scheme = Objects.requireNonNull(scheme, "scheme");
    }

    /**
     * Registriert einen Beobachter, der nach jeder Änderung der Mod-Ebenen sofort aufgerufen wird ({@code #5844}).
     *
     * @param listener Rückruf bei Aktivieren oder Deaktivieren von Mods
     */
    public void addChangeListener(Runnable listener) {
        changeListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Ersetzt alle Mod-Ebenen und benachrichtigt registrierte Beobachter sofort.
     *
     * @param loadOrder aktive Mods in Ladereihenfolge
     */
    public synchronized void apply(List<InstalledMod> loadOrder) {
        layers.forEach(layer -> vfs.unmount(scheme, layer));
        List<DirectoryVfsSource> next = new ArrayList<>();
        for (InstalledMod mod : loadOrder) {
            DirectoryVfsSource layer = new DirectoryVfsSource(mod.directory(), false);
            vfs.mount(scheme, layer);
            next.add(layer);
        }
        layers = List.copyOf(next);
        for (Runnable listener : changeListeners) {
            listener.run();
        }
    }

    /**
     * Pfad-Umleitung für Lader, die mit Dateipfaden arbeiten (z. B. {@code TextureManager.setPathOverlay}). Dateien
     * unterhalb von {@code baseRoot}, die eine Mod-Ebene enthält, werden auf deren Datei umgeleitet.
     *
     * @param baseRoot Wurzel der Originaldateien
     * @return Umleitung; unverändert, wenn keine Ebene die Datei enthält
     */
    public UnaryOperator<Path> pathOverlay(Path baseRoot) {
        Path base = baseRoot.toAbsolutePath().normalize();
        return original -> {
            if (!original.startsWith(base) || original.equals(base)) {
                return original;
            }
            String relative = base.relativize(original).toString().replace('\\', '/');
            List<DirectoryVfsSource> current = layers;
            for (int i = current.size() - 1; i >= 0; i--) {
                Path candidate = current.get(i).root().resolve(relative);
                try {
                    // Auflösen verhindert, dass ein Link im Mod auf Dateien außerhalb zeigt.
                    if (current.get(i).exists(relative)
                            && candidate.toRealPath().startsWith(current.get(i).root().toRealPath())) {
                        return candidate;
                    }
                } catch (IOException e) {
                    return original;
                }
            }
            return original;
        };
    }
}
