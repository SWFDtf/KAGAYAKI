package de.swfdtf.tools;

import de.swfdtf.core.DirectoryVfsSource;
import de.swfdtf.core.VirtualFileSystem;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Lädt Chunk-Gruppen eines {@link VpakStreamManifest} on demand in ein Installationsverzeichnis ({@code #2851}).
 * Erlaubt sind {@code https} sowie {@code http} nur auf Loopback; Größe und SHA-256 werden vor dem Entpacken
 * geprüft, Archivpfade dürfen das Zielverzeichnis nicht verlassen. Nicht thread-sicher.
 */
public final class VpakStreamInstaller implements AutoCloseable {

    private static final Duration TIMEOUT = Duration.ofSeconds(60);
    private static final long MAX_EXPANDED_BYTES = 4L << 30;

    private final VpakStreamManifest manifest;
    private final Path installDir;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final Set<String> installed = new LinkedHashSet<>();

    /**
     * Erzeugt einen Installer.
     *
     * @param manifest   geprüftes Manifest
     * @param installDir Zielverzeichnis des Spiels
     */
    public VpakStreamInstaller(VpakStreamManifest manifest, Path installDir) {
        this.manifest = Objects.requireNonNull(manifest, "manifest");
        this.installDir = installDir.toAbsolutePath().normalize();
    }

    /**
     * Installiert die Bootstrap-Gruppe.
     *
     * @throws IOException bei Download-, Prüf- oder Schreibfehlern
     */
    public void installBootstrap() throws IOException {
        install(manifest.groups().get(0));
    }

    /**
     * Stellt sicher, dass die Gruppe installiert ist, die das Label definiert.
     *
     * @param label Label-Name
     * @return {@code true}, wenn dafür jetzt heruntergeladen wurde
     * @throws IOException              bei Download-, Prüf- oder Schreibfehlern
     * @throws IllegalArgumentException wenn keine Gruppe das Label kennt
     */
    public boolean ensureLabel(String label) throws IOException {
        VpakStreamManifest.Group group = manifest.groups().stream().filter(g -> g.labels().contains(label))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unbekanntes Label: " + label));
        return install(group);
    }

    /**
     * Installierte Gruppen dieser Instanz.
     *
     * @return Gruppen-IDs in Installationsreihenfolge
     */
    public Set<String> installedGroups() {
        return Set.copyOf(installed);
    }

    private boolean install(VpakStreamManifest.Group group) throws IOException {
        if (installed.contains(group.id())) {
            return false;
        }
        Files.createDirectories(installDir);
        Path download = Files.createTempFile(installDir, "." + group.id(), ".part");
        try {
            download(group, download);
            extract(download);
        } finally {
            Files.deleteIfExists(download);
        }
        installed.add(group.id());
        return true;
    }

    private void download(VpakStreamManifest.Group group, Path target) throws IOException {
        URI uri = URI.create(group.url());
        boolean loopback = "127.0.0.1".equals(uri.getHost()) || "localhost".equals(uri.getHost())
                || "[::1]".equals(uri.getHost());
        if (!"https".equals(uri.getScheme()) && !("http".equals(uri.getScheme()) && loopback)) {
            throw new IOException("Unzulässige CDN-Adresse: " + uri);
        }
        try {
            HttpResponse<InputStream> response = http.send(HttpRequest.newBuilder(uri).timeout(TIMEOUT).build(),
                    HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                response.body().close();
                throw new IOException("Download fehlgeschlagen: HTTP " + response.statusCode() + " " + uri);
            }
            long total = 0;
            try (InputStream in = response.body(); OutputStream out = Files.newOutputStream(target)) {
                byte[] buffer = new byte[1 << 16];
                for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
                    total += n;
                    if (total > group.size()) {
                        throw new IOException("Chunk größer als im Manifest: " + group.id());
                    }
                    out.write(buffer, 0, n);
                }
            }
            if (total != group.size() || !VpakStreamPackager.sha256(target).equals(group.sha256())) {
                throw new IOException("Prüfsumme oder Größe falsch: " + group.id());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Download abgebrochen: " + uri, ex);
        }
    }

    private void extract(Path vpak) throws IOException {
        try (VpakV3Archive archive = VpakV3Archive.open(vpak)) {
            long expanded = 0;
            for (VpakV3Writer.EntryInfo entry : archive.entries()) {
                expanded += Math.max(0, entry.uncompressedSize());
                if (expanded > MAX_EXPANDED_BYTES) {
                    throw new IOException("Chunk entpackt zu groß");
                }
                String name = VirtualFileSystem.normalizePath(entry.path());
                Path target = installDir.resolve(name).normalize();
                if (!target.startsWith(installDir) || target.equals(installDir)) {
                    throw new IOException("Unzulässiger Archivpfad: " + entry.path());
                }
                try {
                    DirectoryVfsSource.rejectSymlinkEscape(installDir, target, entry.path());
                } catch (IllegalArgumentException e) {
                    throw new IOException("Symlink-Ausbruch beim Entpacken blockiert: " + entry.path(), e);
                }
                Files.createDirectories(target.getParent());
                Path temp = target.resolveSibling(target.getFileName() + ".part");
                Files.write(temp, archive.read(entry.path()));
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    /**
     * Liest ein Manifest aus einer Datei.
     *
     * @param file Manifest-Datei
     * @return geprüftes Manifest
     * @throws IOException bei Lesefehlern oder Überschreiten der Größengrenze
     */
    public static VpakStreamManifest readManifest(Path file) throws IOException {
        if (Files.size(file) > VpakStreamManifest.MAX_JSON_BYTES) {
            throw new IOException("Manifest zu groß: " + file);
        }
        return VpakStreamManifest.parse(Files.readString(file, StandardCharsets.UTF_8));
    }

    @Override
    public void close() {
        http.close();
    }
}
