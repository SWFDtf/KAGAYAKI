package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Prüft einen {@link AssetImporter} auf bitidentische Reproduzierbarkeit ({@code #5685}).
 *
 * <p>Führt denselben Import mindestens zweimal mit identischer GUID, identischer Kopie der Quellbytes und
 * identischen Einstellungen aus und vergleicht Artefaktnamen, Artefaktinhalte sowie deklarierte Abhängigkeiten.
 * Nicht-deterministische Importer (z. B. mit Zeitstempel oder Zufallszahl im Ergebnis) werden mit konkreten
 * Abweichungen gemeldet.</p>
 */
public final class ImporterDeterminismChecker {

    /**
     * Ergebnis einer Reproduzierbarkeitsprüfung.
     *
     * @param importerId geprüfte Importer-ID
     * @param runs Anzahl durchgeführter Läufe
     * @param deterministic {@code true}, wenn alle Läufe bitidentisch waren
     * @param baselineFingerprint Fingerabdruck des ersten Laufs
     * @param differences gefundene Abweichungen (leer bei Determinismus)
     */
    public record CheckReport(
            String importerId,
            int runs,
            boolean deterministic,
            ContentHash baselineFingerprint,
            List<String> differences
    ) {

        /**
         * Prüft Pflichtfelder und kopiert die Abweichungsliste unveränderlich.
         *
         * @param importerId Importer-ID
         * @param runs Anzahl der Läufe
         * @param deterministic Determinismus-Ergebnis
         * @param baselineFingerprint Fingerabdruck des Referenzlaufs
         * @param differences Abweichungen
         */
        public CheckReport {
            Objects.requireNonNull(importerId, "importerId");
            Objects.requireNonNull(baselineFingerprint, "baselineFingerprint");
            differences = List.copyOf(Objects.requireNonNull(differences, "differences"));
        }
    }

    private ImporterDeterminismChecker() {
    }

    /**
     * Führt einen Importer zweimal aus und prüft auf Bitidentität.
     *
     * @param importer zu prüfender Importer
     * @param guid Asset-GUID
     * @param source Quellbytes
     * @param settings Importeinstellungen
     * @return Prüfbericht
     */
    public static CheckReport verify(AssetImporter importer, AssetGuid guid, byte[] source,
            ImportSettings settings) {
        return verify(importer, guid, source, settings, 2);
    }

    /**
     * Führt einen Importer {@code runs}-mal aus und vergleicht jeden Folgelauf mit dem ersten Lauf.
     *
     * @param importer zu prüfender Importer
     * @param guid Asset-GUID
     * @param source Quellbytes
     * @param settings Importeinstellungen
     * @param runs Anzahl der Läufe (&ge; 2)
     * @return Prüfbericht
     */
    public static CheckReport verify(AssetImporter importer, AssetGuid guid, byte[] source,
            ImportSettings settings, int runs) {
        Objects.requireNonNull(importer, "importer");
        Objects.requireNonNull(guid, "guid");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(settings, "settings");
        if (runs < 2) {
            throw new IllegalArgumentException("runs muss >= 2 sein: " + runs);
        }

        ImportResult baseline = AssetImporter.execute(importer, guid, source, settings);
        ContentHash baselineFp = baseline.fingerprint();
        List<String> differences = new ArrayList<>();

        for (int run = 2; run <= runs; run++) {
            ImportResult current = AssetImporter.execute(importer, guid, source, settings);
            compare(run, baseline, current, differences);
        }
        return new CheckReport(importer.id(), runs, differences.isEmpty(), baselineFp, differences);
    }

    private static void compare(int runIndex, ImportResult baseline, ImportResult current,
            List<String> differences) {
        Map<String, byte[]> baseArtifacts = baseline.artifacts();
        Map<String, byte[]> currArtifacts = current.artifacts();
        Set<String> names = new TreeSet<>(baseArtifacts.keySet());
        names.addAll(currArtifacts.keySet());

        for (String name : names) {
            byte[] a = baseArtifacts.get(name);
            byte[] b = currArtifacts.get(name);
            if (a == null) {
                differences.add("Lauf " + runIndex + ": zusätzliches Artefakt '" + name + "'");
            } else if (b == null) {
                differences.add("Lauf " + runIndex + ": fehlendes Artefakt '" + name + "'");
            } else if (!Arrays.equals(a, b)) {
                differences.add("Lauf " + runIndex + ": Artefakt '" + name + "' weicht ab ("
                        + ContentHash.of(a).toHex().substring(0, 12) + " != "
                        + ContentHash.of(b).toHex().substring(0, 12) + ")");
            }
        }
        if (!baseline.dependencies().equals(current.dependencies())) {
            differences.add("Lauf " + runIndex + ": Abhängigkeiten weichen ab ("
                    + baseline.dependencies() + " != " + current.dependencies() + ")");
        }
        if (differences.isEmpty() && !baseline.fingerprint().equals(current.fingerprint())) {
            differences.add("Lauf " + runIndex + ": Fingerabdruck weicht ab");
        }
    }
}
