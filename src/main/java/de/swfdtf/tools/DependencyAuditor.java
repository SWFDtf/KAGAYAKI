package de.swfdtf.tools;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Abhängigkeits-Audit für die Pakete aus {@code vjava.lock} ({@code #5366}): bekannte Schwachstellen (mit
 * Fix-Version), nicht erlaubte Lizenzen und veraltete Versionen.
 *
 * <p>Schwachstellen kommen aus einer JSON-Datei
 * {@code {"advisories":[{"id","package","affected","fixed","summary"}]}}; {@code affected} ist ein SemVer-Bereich.</p>
 */
public final class DependencyAuditor {

    /** Standardmäßig erlaubte SPDX-Lizenzen. */
    public static final Set<String> DEFAULT_LICENSES = Set.of(
            "MIT", "Apache-2.0", "BSD-2-Clause", "BSD-3-Clause", "ISC", "Zlib", "CC0-1.0", "MPL-2.0");

    private DependencyAuditor() {
    }

    /** Art eines Befunds. */
    public enum Kind {
        /** Bekannte Schwachstelle. */
        VULNERABILITY,
        /** Lizenz fehlt oder ist nicht erlaubt. */
        LICENSE,
        /** Es gibt eine neuere Version. */
        OUTDATED
    }

    /**
     * Gemeldete Schwachstelle.
     *
     * @param id       Kennung
     * @param target   Paketname
     * @param affected betroffener SemVer-Bereich
     * @param fixed    erste fehlerbereinigte Version oder {@code null}
     * @param summary  Kurzbeschreibung
     */
    public record Advisory(String id, String target, String affected, String fixed, String summary) {
    }

    /**
     * Befund.
     *
     * @param kind    Art
     * @param name    Paketname
     * @param version installierte Version
     * @param message Anzeigetext
     */
    public record Finding(Kind kind, String name, String version, String message) {
        @Override
        public String toString() {
            return kind + " " + name + " " + version + ": " + message;
        }
    }

    private record Entry(String id, String affected, String fixed, String summary) {
    }

    /**
     * Liest eine Advisory-Datei. Das JSON-Feld {@code package} benennt das Paket.
     *
     * @param json Dateiinhalt
     * @return Schwachstellen
     * @throws IllegalArgumentException bei fehlenden Pflichtfeldern
     */
    public static List<Advisory> parseAdvisories(String json) {
        List<Advisory> out = new ArrayList<>();
        Gson gson = new Gson();
        for (var element : gson.fromJson(json, com.google.gson.JsonObject.class).getAsJsonArray("advisories")) {
            var object = element.getAsJsonObject();
            Entry e = gson.fromJson(object, Entry.class);
            if (e.id() == null || e.affected() == null || !object.has("package")) {
                throw new IllegalArgumentException("Advisory ohne id, package oder affected: " + object);
            }
            SemVer.Range.parse(e.affected());
            out.add(new Advisory(e.id(), object.get("package").getAsString(), e.affected(), e.fixed(),
                    e.summary() == null ? "" : e.summary()));
        }
        return out;
    }

    /**
     * Prüft die gesperrten Pakete.
     *
     * @param packages   Lockfile-Einträge
     * @param advisories Schwachstellen
     * @param licenses   erlaubte Lizenzen
     * @param latest     neueste bekannte Version je Paket
     * @return Befunde, je Paket in der Reihenfolge Schwachstelle, Lizenz, Veraltung
     */
    public static List<Finding> audit(Map<String, VJavaPackageClient.Locked> packages, List<Advisory> advisories,
                                      Set<String> licenses, Map<String, String> latest) {
        List<Finding> out = new ArrayList<>();
        packages.forEach((name, locked) -> {
            SemVer.Version version = SemVer.Version.parse(locked.version());
            for (Advisory a : advisories) {
                if (a.target().equals(name) && SemVer.Range.parse(a.affected()).contains(version)) {
                    String hint = a.fixed() == null ? "noch keine Fix-Version verfügbar"
                            : "behoben in " + a.fixed() + " – bitte aktualisieren";
                    out.add(new Finding(Kind.VULNERABILITY, name, locked.version(),
                            a.id() + " " + a.summary() + " (" + hint + ")"));
                }
            }
            if (locked.license() == null || !licenses.contains(locked.license())) {
                out.add(new Finding(Kind.LICENSE, name, locked.version(), "Lizenz nicht erlaubt: "
                        + (locked.license() == null || locked.license().isEmpty() ? "keine" : locked.license())));
            }
            String newest = latest.get(name);
            if (newest != null && SemVer.Version.parse(newest).compareTo(version) > 0) {
                out.add(new Finding(Kind.OUTDATED, name, locked.version(), "neuer ist " + newest));
            }
        });
        return out;
    }

    /**
     * Kommandozeileneinstieg: {@code DependencyAuditor <projekt> <advisories.json> [registry-url|verzeichnis]}.
     *
     * @param args Argumente
     * @throws IOException bei Lesefehlern
     */
    public static void main(String[] args) throws IOException {
        int exit = run(args, System.out);
        if (exit != 0) {
            System.exit(exit);
        }
    }

    static int run(String[] args, PrintStream out) throws IOException {
        if (args.length < 2 || args.length > 3) {
            out.println("Aufruf: DependencyAuditor <projekt> <advisories.json> [registry]");
            return 2;
        }
        Map<String, VJavaPackageClient.Locked> packages = VJavaPackageClient.readLock(Path.of(args[0]));
        Map<String, String> latest = new java.util.TreeMap<>();
        if (args.length == 3) {
            VJavaPackageClient client = new VJavaPackageClient(args[2].startsWith("http")
                    ? VJavaPackageClient.Registry.http(URI.create(args[2]))
                    : VJavaPackageClient.Registry.directory(Path.of(args[2])));
            for (String name : packages.keySet()) {
                String version = client.latestVersion(name);
                if (version != null) {
                    latest.put(name, version);
                }
            }
        }
        List<Finding> findings = audit(packages, parseAdvisories(Files.readString(Path.of(args[1]))),
                DEFAULT_LICENSES, latest);
        findings.forEach(out::println);
        out.println("Audit: " + packages.size() + " Paket(e), " + findings.size() + " Befund(e)");
        return findings.stream().anyMatch(f -> f.kind() == Kind.VULNERABILITY) ? 1 : 0;
    }
}
