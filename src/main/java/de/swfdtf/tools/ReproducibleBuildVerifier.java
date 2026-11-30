package de.swfdtf.tools;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Reproducible-Build-Prüfung für JAR-Artefakte ({@code #3224}).
 *
 * <p>Schreibt JARs nach denselben Regeln wie die Gradle-Konfiguration ({@code preserveFileTimestamps = false},
 * {@code reproducibleFileOrder = true}, feste Rechte): Manifest zuerst, danach Einträge lexikographisch sortiert,
 * alle Zeitstempel fest auf {@code 1980-02-01T00:00} (DOS-Zeit, zeitzonenunabhängig), keine Extra-Felder, keine
 * Kommentare, kein Build-Datum im Manifest. Zwei unabhängige Builds lassen sich per SHA-256 vergleichen; weichen
 * sie ab, benennt {@link #compare(Path, Path)} die Ursache (Reihenfolge, Zeitstempel oder Inhalt je Eintrag).</p>
 */
public final class ReproducibleBuildVerifier {

    /** Fester Zeitstempel aller Einträge (wie Gradles {@code CONSTANT_TIME_FOR_ZIP_ENTRIES}). */
    public static final LocalDateTime CONSTANT_ENTRY_TIME = LocalDateTime.of(1980, 2, 1, 0, 0);

    private ReproducibleBuildVerifier() {
    }

    /**
     * Vergleichsergebnis zweier Artefakte.
     *
     * @param sha256A      SHA-256 von A
     * @param sha256B      SHA-256 von B
     * @param differences  gefundene Unterschiede (leer, wenn bit-identisch)
     */
    public record Report(String sha256A, String sha256B, List<String> differences) {

        /**
         * Kopiert die Liste.
         *
         * @param sha256A     Hash A
         * @param sha256B     Hash B
         * @param differences Unterschiede
         */
        public Report {
            differences = List.copyOf(differences);
        }

        /**
         * Ob beide Artefakte bit-identisch sind.
         *
         * @return {@code true} bei gleichen SHA-256-Hashes
         */
        public boolean identical() {
            return sha256A.equals(sha256B);
        }
    }

    /**
     * Packt ein Klassenverzeichnis reproduzierbar in ein JAR.
     *
     * @param classesDir Verzeichnis mit Klassen und Ressourcen
     * @param jar        Ziel-JAR
     * @param mainClass  {@code Main-Class} oder {@code null}
     * @throws IOException bei Dateifehlern
     */
    public static void writeReproducibleJar(Path classesDir, Path jar, String mainClass) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(classesDir)) {
            files = walk.filter(Files::isRegularFile).toList();
        }
        List<String> names = new ArrayList<>();
        Map<String, Path> byName = new LinkedHashMap<>();
        for (Path file : files) {
            String name = classesDir.relativize(file).toString().replace('\\', '/');
            if (name.equals("META-INF/MANIFEST.MF")) {
                continue;
            }
            names.add(name);
            byName.put(name, file);
        }
        names.sort(String::compareTo);
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        if (mainClass != null) {
            manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, mainClass);
        }
        try (OutputStream out = Files.newOutputStream(jar); JarOutputStream jos = new JarOutputStream(out)) {
            jos.setLevel(9);
            ZipEntry manifestEntry = entry("META-INF/MANIFEST.MF");
            jos.putNextEntry(manifestEntry);
            manifest.write(jos);
            jos.closeEntry();
            for (String name : names) {
                jos.putNextEntry(entry(name));
                Files.copy(byName.get(name), jos);
                jos.closeEntry();
            }
        }
    }

    /**
     * Vergleicht zwei Archive bitgenau und benennt bei Abweichung die Ursache.
     *
     * @param a Archiv A
     * @param b Archiv B
     * @return Vergleichsbericht
     * @throws IOException bei Lesefehlern
     */
    public static Report compare(Path a, Path b) throws IOException {
        String hashA = CycloneDxSbomGenerator.sha256(a);
        String hashB = CycloneDxSbomGenerator.sha256(b);
        List<String> differences = new ArrayList<>();
        if (!hashA.equals(hashB)) {
            List<ZipEntry> entriesA = new ArrayList<>();
            List<ZipEntry> entriesB = new ArrayList<>();
            Map<String, byte[]> contentA = read(a, entriesA);
            Map<String, byte[]> contentB = read(b, entriesB);
            if (!contentA.keySet().equals(contentB.keySet())) {
                differences.add("Eintragsmengen unterscheiden sich");
            } else if (!new ArrayList<>(contentA.keySet()).equals(new ArrayList<>(contentB.keySet()))) {
                differences.add("Eintragsreihenfolge unterscheidet sich");
            }
            for (int i = 0; i < Math.min(entriesA.size(), entriesB.size()); i++) {
                ZipEntry ea = entriesA.get(i);
                ZipEntry eb = entriesB.get(i);
                if (ea.getName().equals(eb.getName()) && ea.getTime() != eb.getTime()) {
                    differences.add("Zeitstempel: " + ea.getName());
                }
            }
            for (Map.Entry<String, byte[]> e : contentA.entrySet()) {
                byte[] other = contentB.get(e.getKey());
                if (other != null && !Arrays.equals(e.getValue(), other)) {
                    differences.add("Inhalt: " + e.getKey());
                }
            }
            if (differences.isEmpty()) {
                differences.add("Container-Metadaten (Kompression, Extra-Felder oder Kommentare) unterscheiden sich");
            }
        }
        return new Report(hashA, hashB, differences);
    }

    private static ZipEntry entry(String name) {
        ZipEntry entry = new ZipEntry(name);
        entry.setTimeLocal(CONSTANT_ENTRY_TIME);
        return entry;
    }

    private static Map<String, byte[]> read(Path archive, List<ZipEntry> entries) throws IOException {
        Map<String, byte[]> content = new LinkedHashMap<>();
        try (InputStream in = Files.newInputStream(archive); ZipInputStream zip = new ZipInputStream(in)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.add(entry);
                content.put(entry.getName(), zip.readAllBytes());
            }
        }
        return content;
    }
}
