package de.swfdtf.liveops;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * Installierte Mods eines Verzeichnisses samt Aktivierungszustand. Alles wird von der Platte gelesen, ein Neustart
 * stellt also denselben Stand wieder her. Neu installierte Mods sind aktiv.
 */
public final class ModLibrary {

    private static final String STATE_FILE = "mods-state.properties";
    private static final String ORDER_FILE = "mods-order.txt";

    private final Path root;

    /**
     * Öffnet das Mod-Verzeichnis.
     *
     * @param root Mod-Wurzelverzeichnis
     */
    public ModLibrary(Path root) {
        this.root = Objects.requireNonNull(root, "root");
    }

    /**
     * Mod-Wurzelverzeichnis, in das Pakete installiert werden.
     *
     * @return Wurzelverzeichnis
     */
    public Path root() {
        return root;
    }

    /**
     * Installierte Mods, nach Verzeichnisname sortiert. Verzeichnisse ohne gültiges Manifest und Links fehlen.
     *
     * @return Mods
     * @throws IOException bei Lesefehlern
     */
    public List<InstalledMod> installed() throws IOException {
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        Set<String> disabled = disabled();
        Set<Path> dirs = new TreeSet<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(root)) {
            for (Path dir : stream) {
                if (Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)
                        && !dir.getFileName().toString().startsWith(".")) {
                    dirs.add(dir);
                }
            }
        }
        List<InstalledMod> mods = new ArrayList<>();
        for (Path dir : dirs) {
            Path file = dir.resolve(ModResolver.MANIFEST_FILE);
            if (!Files.isRegularFile(file) || Files.size(file) > 65_536) {
                continue;
            }
            try {
                ModManifest manifest = ModManifest.parse(dir.getFileName() + "/" + ModResolver.MANIFEST_FILE,
                        Files.readString(file, StandardCharsets.UTF_8));
                mods.add(new InstalledMod(manifest, dir, !disabled.contains(manifest.id())));
            } catch (ModManifestException ignored) {
                // Defekte Mods werden nicht geladen.
            }
        }
        return mods;
    }

    /**
     * Aktive Mods in Ladereihenfolge; leer, wenn die Auflösung scheitert (siehe {@link #problems()}).
     *
     * @return Ladereihenfolge
     * @throws IOException bei Lesefehlern
     */
    public List<InstalledMod> loadOrder() throws IOException {
        List<InstalledMod> active = installed().stream().filter(InstalledMod::enabled).toList();
        List<ModManifest> resolved = new ArrayList<>(
                ModResolver.resolve(active.stream().map(InstalledMod::manifest).toList()).loadOrder());
        // Die Wunschreihenfolge gilt, soweit Abhängigkeiten sie zulassen.
        List<String> wanted = order();
        resolved.sort(Comparator.comparingInt(m -> {
            int at = wanted.indexOf(m.id());
            return at < 0 ? wanted.size() : at;
        }));
        List<InstalledMod> result = new ArrayList<>();
        Set<String> placed = new TreeSet<>();
        while (!resolved.isEmpty()) {
            ModManifest next = resolved.stream().filter(m -> placed.containsAll(m.dependencies().keySet()))
                    .findFirst().orElseThrow();
            resolved.remove(next);
            placed.add(next.id());
            result.add(active.stream().filter(a -> a.manifest() == next).findFirst().orElseThrow());
        }
        return result;
    }

    /**
     * Gespeicherte Wunschreihenfolge.
     *
     * @return Mod-IDs, niedrigste Ebene zuerst; leer ohne Vorgabe
     * @throws IOException bei Lesefehlern
     */
    public List<String> order() throws IOException {
        Path file = root.resolve(ORDER_FILE);
        return Files.isRegularFile(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : List.of();
    }

    /**
     * Speichert die Wunschreihenfolge.
     *
     * @param modIds Mod-IDs, niedrigste Ebene zuerst
     * @throws IOException bei Schreibfehlern
     */
    public void setOrder(List<String> modIds) throws IOException {
        Files.createDirectories(root);
        Files.write(root.resolve(ORDER_FILE), modIds, StandardCharsets.UTF_8);
    }

    /**
     * Auflösungsprobleme der aktiven Mods.
     *
     * @return Meldungen (leer = alles ladbar)
     * @throws IOException bei Lesefehlern
     */
    public List<String> problems() throws IOException {
        return ModResolver.resolve(installed().stream().filter(InstalledMod::enabled)
                .map(InstalledMod::manifest).toList()).problems();
    }

    /**
     * Aktiviert oder deaktiviert einen Mod dauerhaft.
     *
     * @param modId Mod-ID
     * @param enabled neuer Zustand
     * @throws IOException bei Schreibfehlern
     */
    public void setEnabled(String modId, boolean enabled) throws IOException {
        Set<String> disabled = disabled();
        if (enabled) {
            disabled.remove(modId);
        } else {
            disabled.add(modId);
        }
        Properties properties = new Properties();
        disabled.forEach(id -> properties.setProperty(id, "disabled"));
        Files.createDirectories(root);
        try (OutputStream out = Files.newOutputStream(root.resolve(STATE_FILE))) {
            properties.store(out, "Deaktivierte Mods");
        }
    }

    /**
     * Installiert fehlende und aktualisiert veraltete Abonnements eines Anbieters.
     *
     * @param provider Anbieter
     * @return IDs der installierten oder aktualisierten Mods
     * @throws IOException bei Zugriffsfehlern oder abgelehntem Paket
     */
    public List<String> synchronize(ModProvider provider) throws IOException {
        List<InstalledMod> present = installed();
        List<String> changed = new ArrayList<>();
        for (ModListing listing : provider.subscribed()) {
            boolean current = present.stream().anyMatch(m -> m.manifest().id().equals(listing.modId())
                    && m.manifest().version().compareTo(listing.version()) >= 0);
            if (!current) {
                ModInstaller.install(provider.download(listing), listing, root);
                changed.add(listing.modId());
            }
        }
        return changed;
    }

    private Set<String> disabled() throws IOException {
        Path file = root.resolve(STATE_FILE);
        Properties properties = new Properties();
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                properties.load(in);
            }
        }
        return new TreeSet<>(properties.stringPropertyNames());
    }
}
