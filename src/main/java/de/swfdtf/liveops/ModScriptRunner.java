package de.swfdtf.liveops;

import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

/**
 * Führt die vJava-Skripte eines Mods nur mit den im Manifest deklarierten Fähigkeiten aus ({@code #5843}).
 *
 * <p>Das Skript erreicht Netzwerk und Dateisystem ausschließlich über die Objekte {@code net} und {@code fs} im
 * Skript-State; jeder Aufruf prüft die Fähigkeit und wirft sonst {@link ModCapabilityException}. Eingebettete
 * Java-Blöcke ({@code @->{ … }<<}) könnten diese Prüfung umgehen und werden deshalb vor der Ausführung abgelehnt.
 */
public final class ModScriptRunner {

    private static final int MAX_BYTES = 1 << 20;
    private static final int MAX_STEPS = 10_000;

    private final ModManifest manifest;
    private final Path modDir;
    private final Path dataDir;

    /**
     * Erzeugt den Ausführer.
     *
     * @param manifest Manifest mit den deklarierten Fähigkeiten
     * @param modDir Mod-Verzeichnis mit den Skripten
     * @param dataDir einziges Verzeichnis, das der Mod über {@code fs} erreicht
     */
    public ModScriptRunner(ModManifest manifest, Path modDir, Path dataDir) {
        this.manifest = Objects.requireNonNull(manifest, "manifest");
        this.modDir = Objects.requireNonNull(modDir, "modDir");
        this.dataDir = Objects.requireNonNull(dataDir, "dataDir").toAbsolutePath().normalize();
    }

    /**
     * Führt das Skript ab dem Einstiegslabel aus. Dialoge werden weitergeschaltet; bei Menü oder Eingabe hält die
     * Ausführung an.
     *
     * @return Laufzeit mit dem Ergebniszustand
     * @throws ModCapabilityException wenn das Skript Java-Blöcke enthält oder das Manifest sie nicht zulässt
     * @throws IllegalStateException bei Skriptfehlern; bei fehlender Fähigkeit mit {@link ModCapabilityException}
     *     als Ursache
     */
    public ScriptRuntime run() {
        VJavaAst.ProjectAst project = ProjectScanner.scan(modDir);
        if (!JavaBlockCompiler.collectJavaBlocks(project).isEmpty()) {
            throw new SecurityException("Mod '" + manifest.id() + "': Java-Blöcke sind in Mods gesperrt.");
        }
        ScriptRuntime runtime = new ScriptRuntime(project);
        runtime.getStateStore().set("net", new NetAccess());
        runtime.getStateStore().set("fs", new FileAccess());
        runtime.start();
        for (int i = 0; i < MAX_STEPS; i++) {
            ScriptRuntime.Status status = runtime.getStatus();
            if (status != ScriptRuntime.Status.WAITING_DIALOGUE && status != ScriptRuntime.Status.PAUSING) {
                break;
            }
            runtime.advance();
        }
        return runtime;
    }

    private void require(ModCapability capability) {
        if (!manifest.capabilities().contains(capability)) {
            throw new ModCapabilityException(manifest.id(), capability);
        }
    }

    /** Netzwerkzugriff eines Mods ({@code net.fetch("…")} im Skript). */
    public final class NetAccess {

        private NetAccess() {
        }

        /**
         * Ruft eine HTTP(S)-Adresse ab (höchstens 1 MiB, ohne Weiterleitungen).
         *
         * @param url Adresse
         * @return Antworttext
         * @throws ModCapabilityException ohne Fähigkeit {@code net}
         */
        public String fetch(String url) {
            require(ModCapability.NET);
            URI uri = URI.create(url);
            if (!"http".equals(uri.getScheme()) && !"https".equals(uri.getScheme())) {
                throw new IllegalArgumentException("nur http/https: " + url);
            }
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
            try {
                HttpResponse<InputStream> response = client.send(
                        HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).build(),
                        HttpResponse.BodyHandlers.ofInputStream());
                try (InputStream in = response.body()) {
                    byte[] body = in.readNBytes(MAX_BYTES + 1);
                    if (response.statusCode() != 200 || body.length > MAX_BYTES) {
                        throw new IllegalStateException("Abruf abgelehnt: HTTP " + response.statusCode());
                    }
                    return new String(body, StandardCharsets.UTF_8);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Abruf unterbrochen", e);
            }
        }
    }

    /** Dateizugriff eines Mods, beschränkt auf sein Datenverzeichnis ({@code fs.read}, {@code fs.write}). */
    public final class FileAccess {

        private FileAccess() {
        }

        /**
         * Liest eine Textdatei.
         *
         * @param name relativer Pfad
         * @return Inhalt
         * @throws ModCapabilityException ohne Fähigkeit {@code fs.read}
         */
        public String read(String name) {
            require(ModCapability.FS_READ);
            try {
                Path file = inside(name);
                if (Files.size(file) > MAX_BYTES) {
                    throw new IllegalStateException("Datei zu groß: " + name);
                }
                return Files.readString(file);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        /**
         * Schreibt eine Textdatei.
         *
         * @param name relativer Pfad
         * @param text Inhalt
         * @return {@code true}
         * @throws ModCapabilityException ohne Fähigkeit {@code fs.write}
         */
        public boolean write(String name, String text) {
            require(ModCapability.FS_WRITE);
            if (text.length() > MAX_BYTES) {
                throw new IllegalStateException("Inhalt zu groß");
            }
            try {
                Path file = inside(name);
                Files.createDirectories(file.getParent());
                Files.writeString(file, text);
                return true;
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        private Path inside(String name) {
            Path file = dataDir.resolve(name).normalize();
            if (!file.startsWith(dataDir) || file.equals(dataDir)) {
                throw new SecurityException("Pfad verlässt das Mod-Datenverzeichnis: " + name);
            }
            for (Path p = file; !p.equals(dataDir); p = p.getParent()) {
                if (Files.exists(p, LinkOption.NOFOLLOW_LINKS) && Files.isSymbolicLink(p)) {
                    throw new SecurityException("Symbolische Links sind gesperrt: " + name);
                }
            }
            return file;
        }
    }
}
