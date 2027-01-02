package de.swfdtf.core;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * Virtuelles Dateisystem mit Mount-Schemata ({@code res://}, {@code user://}, {@code cache://}) ({@code #5424}).
 *
 * <p>Jedes Schema hat einen Stapel von {@link VfsSource}s; zuletzt gemountete Quellen haben Vorrang (Overlay,
 * z. B. Mod-Verzeichnis über {@code .vpak}). Gelesen wird aus der ersten Quelle, die die Datei enthält; geschrieben
 * in die erste beschreibbare Quelle. Welche physischen Orte hinter {@code user://} und {@code cache://} liegen,
 * entscheidet die Plattform ({@link VfsPlatformPaths}, {@code de.swfdtf.platform.PlatformServices}).</p>
 */
public final class VirtualFileSystem {

    /** Schema für schreibgeschützte Spielressourcen. */
    public static final String RES = "res";
    /** Schema für persistente Nutzerdaten (Saves, Einstellungen). */
    public static final String USER = "user";
    /** Schema für verwerfbare Cache-Daten. */
    public static final String CACHE = "cache";

    private static final Pattern SCHEME = Pattern.compile("[a-z][a-z0-9]*");

    /**
     * Zerlegte VFS-Adresse.
     *
     * @param scheme Schema (z. B. {@code res})
     * @param path   normalisierter relativer Pfad
     */
    public record Location(String scheme, String path) {

        /**
         * Parst {@code scheme://pfad}.
         *
         * @param uri VFS-Adresse
         * @return zerlegte Adresse
         * @throws IllegalArgumentException bei fehlendem/ungültigem Schema oder Pfad
         */
        public static Location parse(String uri) {
            int sep = uri.indexOf("://");
            if (sep <= 0) {
                throw new IllegalArgumentException("VFS-Adresse ohne Schema: " + uri);
            }
            String scheme = uri.substring(0, sep);
            if (!SCHEME.matcher(scheme).matches()) {
                throw new IllegalArgumentException("Ungültiges VFS-Schema: " + scheme);
            }
            return new Location(scheme, normalizePath(uri.substring(sep + 3)));
        }

        @Override
        public String toString() {
            return scheme + "://" + path;
        }
    }

    private final Map<String, List<VfsSource>> mounts = new ConcurrentHashMap<>();

    /** Erzeugt ein VFS ohne Mounts. */
    public VirtualFileSystem() {
    }

    /**
     * Erzeugt das Standard-Layout: {@code res://} auf {@code resources}, {@code user://} und {@code cache://} als
     * beschreibbare Verzeichnisse der Plattform.
     *
     * @param resources Ressourcenquelle (Verzeichnis, {@code .vpak} oder HTTP)
     * @param paths     plattformabhängige Nutzer-/Cache-Verzeichnisse
     * @return konfiguriertes VFS
     */
    public static VirtualFileSystem standard(VfsSource resources, VfsPlatformPaths paths) {
        return new VirtualFileSystem()
                .mount(RES, resources)
                .mount(USER, new DirectoryVfsSource(paths.userDir(), true))
                .mount(CACHE, new DirectoryVfsSource(paths.cacheDir(), true));
    }

    /**
     * Normalisiert einen relativen VFS-Pfad ({@code \} → {@code /}, doppelte und {@code .}-Segmente entfernt).
     *
     * @param path Pfad
     * @return normalisierter Pfad ({@code ""} für die Wurzel)
     * @throws IllegalArgumentException bei absoluten Pfaden, Laufwerksbuchstaben oder {@code ..}-Segmenten
     */
    public static String normalizePath(String path) {
        if (path == null) {
            throw new IllegalArgumentException("VFS-Pfad darf nicht null sein");
        }
        if (path.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Null-Byte ist in VFS-Pfaden nicht erlaubt");
        }
        String unified = path.replace('\\', '/');
        if (unified.startsWith("/") || unified.matches("^[A-Za-z]:.*")) {
            throw new IllegalArgumentException("VFS-Pfade müssen relativ sein: " + path);
        }
        StringBuilder out = new StringBuilder();
        for (String segment : unified.split("/")) {
            if (segment.isEmpty() || ".".equals(segment)) {
                continue;
            }
            if ("..".equals(segment)) {
                throw new IllegalArgumentException("'..' ist in VFS-Pfaden nicht erlaubt: " + path);
            }
            if (!out.isEmpty()) {
                out.append('/');
            }
            out.append(segment);
        }
        return out.toString();
    }

    /**
     * Mountet eine Quelle oberhalb bereits gemounteter Quellen desselben Schemas.
     *
     * @param scheme Schema
     * @param source Quelle
     * @return dieses VFS
     */
    public VirtualFileSystem mount(String scheme, VfsSource source) {
        if (!SCHEME.matcher(scheme).matches()) {
            throw new IllegalArgumentException("Ungültiges VFS-Schema: " + scheme);
        }
        mounts.computeIfAbsent(scheme, ignored -> new CopyOnWriteArrayList<>()).add(0, source);
        return this;
    }

    /**
     * Entfernt eine gemountete Quelle.
     *
     * @param scheme Schema
     * @param source Quelle
     * @return {@code true}, wenn sie gemountet war
     */
    public boolean unmount(String scheme, VfsSource source) {
        List<VfsSource> list = mounts.get(scheme);
        return list != null && list.remove(source);
    }

    /**
     * Gemountete Quellen eines Schemas in Vorrangreihenfolge.
     *
     * @param scheme Schema
     * @return Quellen (höchster Vorrang zuerst)
     */
    public List<VfsSource> sources(String scheme) {
        return List.copyOf(mounts.getOrDefault(scheme, List.of()));
    }

    /**
     * Prüft, ob eine Datei existiert.
     *
     * @param uri VFS-Adresse
     * @return {@code true}, wenn eine Quelle sie enthält
     * @throws IOException bei Zugriffsfehlern
     */
    public boolean exists(String uri) throws IOException {
        Location location = Location.parse(uri);
        for (VfsSource source : sources(location.scheme())) {
            if (source.exists(location.path())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Liest eine Datei aus der Quelle mit höchstem Vorrang, die sie enthält.
     *
     * @param uri VFS-Adresse
     * @return Inhalt
     * @throws NoSuchFileException wenn keine Quelle die Datei enthält
     * @throws IOException         bei Lesefehlern
     */
    public byte[] read(String uri) throws IOException {
        Location location = Location.parse(uri);
        for (VfsSource source : sources(location.scheme())) {
            if (source.exists(location.path())) {
                return source.read(location.path());
            }
        }
        throw new NoSuchFileException(location.toString());
    }

    /**
     * Schreibt in die beschreibbare Quelle mit höchstem Vorrang.
     *
     * @param uri  VFS-Adresse
     * @param data Inhalt
     * @throws IOException wenn kein beschreibbarer Mount existiert oder Schreiben scheitert
     */
    public void write(String uri, byte[] data) throws IOException {
        Location location = Location.parse(uri);
        writableSource(location).write(location.path(), data);
    }

    /**
     * Löscht eine Datei in der beschreibbaren Quelle mit höchstem Vorrang.
     *
     * @param uri VFS-Adresse
     * @return {@code true}, wenn gelöscht
     * @throws IOException wenn kein beschreibbarer Mount existiert oder Löschen scheitert
     */
    public boolean delete(String uri) throws IOException {
        Location location = Location.parse(uri);
        return writableSource(location).delete(location.path());
    }

    /**
     * Listet die Vereinigung aller Dateien unterhalb eines Verzeichnisses über alle Quellen.
     *
     * @param uri VFS-Verzeichnisadresse (z. B. {@code res://assets})
     * @return sortierte relative Pfade ohne Duplikate
     * @throws IOException bei Zugriffsfehlern
     */
    public List<String> list(String uri) throws IOException {
        Location location = Location.parse(uri);
        TreeSet<String> all = new TreeSet<>();
        for (VfsSource source : sources(location.scheme())) {
            all.addAll(source.list(location.path()));
        }
        return new ArrayList<>(all);
    }

    private VfsSource writableSource(Location location) throws IOException {
        for (VfsSource source : sources(location.scheme())) {
            if (source.writable()) {
                return source;
            }
        }
        throw new IOException("Kein beschreibbarer Mount für " + location.scheme() + "://");
    }
}
