package de.swfdtf.tools;

import de.swfdtf.assets.AssetReachability;
import de.swfdtf.core.ProjectDescriptor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Release-Packer mit erreichbarkeitsbasiertem Asset-Ausschluss ({@code #5651}).
 *
 * <p>Ermittelt mit {@link AssetReachability} ausgehend von den Skripten, die das Einstiegslabel des Projekts
 * ({@code entryLabel} in {@code project.vjava.json}, Standard {@code start}) definieren, alle erreichbaren Assets
 * und packt per {@link VpakArchiver#packExcluding} alle übrigen Assets nicht in das {@code .vpak}. Der Bericht
 * listet jede ausgeschlossene Datei.</p>
 */
public final class ReachableReleasePacker {

    /**
     * Ergebnis eines Release-Packlaufs.
     *
     * @param entries gepackte Einträge des Archivs
     * @param report Erreichbarkeitsbericht mit den ausgeschlossenen Assets
     */
    public record Result(List<VpakArchiver.VpakEntryInfo> entries, AssetReachability.Report report) {
    }

    private ReachableReleasePacker() {
    }

    /**
     * Packt ein Projekt ohne unreferenzierte Assets; Einstiegsskripte folgen dem Einstiegslabel.
     *
     * @param projectDir Projektordner
     * @param outputVpak Zielarchiv
     * @param encryptionKey optionale Passphrase (leer/{@code null} = unverschlüsselt)
     * @return Archiveinträge und Bericht
     * @throws IOException bei Lese-/Schreibfehlern oder wenn kein Skript das Einstiegslabel definiert
     */
    public static Result pack(Path projectDir, Path outputVpak, String encryptionKey) throws IOException {
        String entryLabel = Files.isRegularFile(projectDir.resolve(ProjectDescriptor.FILE_NAME))
                ? ProjectDescriptor.load(projectDir).getEntryLabel() : "start";
        List<String> entryScripts = AssetReachability.scriptsDefiningLabel(projectDir, entryLabel);
        if (entryScripts.isEmpty()) {
            throw new IOException("Kein Skript definiert das Einstiegslabel '" + entryLabel + "'");
        }
        return pack(projectDir, outputVpak, encryptionKey, entryScripts);
    }

    /**
     * Packt ein Projekt ohne unreferenzierte Assets, ausgehend von expliziten Einstiegsskripten.
     *
     * @param projectDir Projektordner
     * @param outputVpak Zielarchiv
     * @param encryptionKey optionale Passphrase (leer/{@code null} = unverschlüsselt)
     * @param entryScripts projektrelative Einstiegsskripte
     * @return Archiveinträge und Bericht
     * @throws IOException bei Lese-/Schreibfehlern
     */
    public static Result pack(Path projectDir, Path outputVpak, String encryptionKey,
            Collection<String> entryScripts) throws IOException {
        AssetReachability.Report report = AssetReachability.analyze(projectDir, entryScripts);
        List<VpakArchiver.VpakEntryInfo> entries = VpakArchiver.packExcluding(projectDir, outputVpak, encryptionKey,
                Set.copyOf(report.excludedPaths()));
        return new Result(entries, report);
    }
}
