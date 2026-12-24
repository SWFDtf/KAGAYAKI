package de.swfdtf.platform;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;

/**
 * Erzeugt das Precache-Manifest und den Service-Worker für Web-Builds, sodass geladene Kapitel ohne Netzwerk
 * spielbar bleiben ({@code #5466}).
 *
 * <p>Alle Dateien unter dem Build-Verzeichnis werden mit URL (relativ, {@code /}-getrennt), SHA-256-Revision
 * (Hex), Größe und Gruppe erfasst. Gruppe ist der Kapitelname bei Pfaden {@code chapters/<name>/…}, sonst
 * {@value #CORE_GROUP}. Die Ausgabe ist deterministisch (nach URL sortiert); die Manifest-Version ist der
 * SHA-256 über alle URL/Revision-Paare und wandelt den Cache-Namen, sodass veraltete Caches beim Aktivieren
 * gelöscht werden. Der Service-Worker liefert cache-first aus dem Cache und fällt für Navigationen auf
 * {@code index.html} zurück.</p>
 */
public final class PrecacheManifest {

    /** Gruppe für Dateien außerhalb von {@code chapters/}. */
    public static final String CORE_GROUP = "core";

    /**
     * Ein Eintrag des Manifests.
     *
     * @param url      relative URL
     * @param revision SHA-256 des Inhalts (Hex)
     * @param size     Größe in Bytes
     * @param group    {@code core} oder Kapitelname
     */
    public record Entry(String url, String revision, long size, String group) {
    }

    private final List<Entry> entries;
    private final String version;

    private PrecacheManifest(List<Entry> entries, String version) {
        this.entries = List.copyOf(entries);
        this.version = version;
    }

    /**
     * Scannt ein Web-Build-Verzeichnis.
     *
     * @param root Build-Verzeichnis
     * @return Manifest
     * @throws IOException bei Lesefehlern
     */
    public static PrecacheManifest scan(Path root) throws IOException {
        List<Entry> list = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                String url = root.relativize(file).toString().replace('\\', '/');
                if (url.equals("sw.js") || url.equals("precache-manifest.json")) {
                    continue;
                }
                list.add(new Entry(url, sha256(Files.readAllBytes(file)), Files.size(file), groupOf(url)));
            }
        }
        list.sort((a, b) -> a.url().compareTo(b.url()));
        StringBuilder all = new StringBuilder();
        list.forEach(e -> all.append(e.url()).append('\n').append(e.revision()).append('\n'));
        return new PrecacheManifest(list, sha256(all.toString().getBytes(StandardCharsets.UTF_8)).substring(0, 16));
    }

    private static String groupOf(String url) {
        String[] parts = url.split("/");
        return parts.length > 2 && parts[0].equals("chapters") ? parts[1] : CORE_GROUP;
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Alle Einträge, nach URL sortiert.
     *
     * @return unveränderliche Liste
     */
    public List<Entry> entries() {
        return entries;
    }

    /**
     * Manifest-Version (16 Hex-Zeichen).
     *
     * @return Version
     */
    public String version() {
        return version;
    }

    /**
     * Einträge einer Gruppe.
     *
     * @param group {@code core} oder Kapitelname
     * @return Einträge
     */
    public List<Entry> group(String group) {
        return entries.stream().filter(e -> e.group().equals(group)).toList();
    }

    /**
     * Manifest als JSON.
     *
     * @return JSON-Text
     */
    public String toJson() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        return gson.toJson(new Json(version, entries));
    }

    private record Json(String version, List<Entry> entries) {
    }

    /**
     * Erzeugt den Service-Worker-Quelltext, der alle Einträge vorab cached.
     *
     * <p>Installation holt jede Datei frisch vom Server ({@code cache: 'reload'}), damit kein veralteter HTTP-Cache
     * in den neuen Cache gelangt. Navigationen erhalten die gecachte {@code index.html}; Anfragen mit
     * {@code Range}-Header gehen unverändert ans Netz. Ein neuer Stand wird erst aktiv, wenn alle Fenster des
     * alten Stands geschlossen sind (kein {@code skipWaiting}, damit laufende Partien nicht umschalten).</p>
     *
     * @return JavaScript
     */
    public String serviceWorkerScript() {
        Gson gson = new Gson();
        List<String> urls = entries.stream().map(Entry::url).toList();
        return "const CACHE = 'kagayaki-" + version + "';\n"
                + "const URLS = " + gson.toJson(urls) + ";\n"
                + "self.addEventListener('install', e => e.waitUntil(caches.open(CACHE).then(c => Promise.all("
                + "URLS.map(u => c.add(new Request(u, { cache: 'reload' })))))));\n"
                + "self.addEventListener('activate', e => e.waitUntil(caches.keys().then(keys => Promise.all("
                + "keys.filter(k => k !== CACHE).map(k => caches.delete(k))))));\n"
                + "self.addEventListener('fetch', e => {\n"
                + "  const req = e.request;\n"
                + "  if (req.method !== 'GET' || req.headers.has('range')) { return; }\n"
                + "  const key = req.mode === 'navigate' ? 'index.html' : req;\n"
                + "  e.respondWith(caches.match(key).then(r => r || fetch(req)));\n"
                + "});\n";
    }

    /**
     * Schreibt {@code precache-manifest.json} und {@code sw.js} in das Build-Verzeichnis.
     *
     * @param root Build-Verzeichnis
     * @throws IOException bei Schreibfehlern
     */
    public void writeTo(Path root) throws IOException {
        Files.writeString(root.resolve("precache-manifest.json"), toJson(), StandardCharsets.UTF_8);
        Files.writeString(root.resolve("sw.js"), serviceWorkerScript(), StandardCharsets.UTF_8);
    }
}
