package de.swfdtf.assets;

import de.swfdtf.state.Blake3;
import de.swfdtf.state.ContentHash;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Kanonisches Ergebnis eines Importlaufs ({@code #5624}).
 *
 * <p>Artefakte und Abhängigkeiten sind sortiert; {@link #fingerprint()} hasht Importer-ID/-Version, Quell- und
 * Einstellungs-Hash sowie alle Artefakte in fester Reihenfolge und ist damit auf jedem Rechner identisch, wenn der
 * Importer den Vertrag aus {@link AssetImporter} einhält. Byte-Arrays werden defensiv kopiert.</p>
 *
 * @param guid Asset-GUID
 * @param importerId Importer-ID
 * @param importerVersion Importer-Version
 * @param sourceHash Hash der Quellbytes
 * @param settingsHash Hash der Einstellungen
 * @param artifacts Artefakte (Name → Bytes), sortiert
 * @param dependencies deklarierte Abhängigkeiten, sortiert
 */
public record ImportResult(
        AssetGuid guid,
        String importerId,
        int importerVersion,
        ContentHash sourceHash,
        ContentHash settingsHash,
        SortedMap<String, byte[]> artifacts,
        SortedSet<AssetGuid> dependencies
) {

    /**
     * Prüft die Komponenten und erstellt tiefe, unveränderliche Kopien.
     *
     * @param guid Asset-GUID
     * @param importerId Importer-ID
     * @param importerVersion Importer-Version
     * @param sourceHash Quell-Hash
     * @param settingsHash Einstellungs-Hash
     * @param artifacts Artefakte
     * @param dependencies Abhängigkeiten
     */
    public ImportResult {
        Objects.requireNonNull(guid, "guid");
        Objects.requireNonNull(importerId, "importerId");
        Objects.requireNonNull(sourceHash, "sourceHash");
        Objects.requireNonNull(settingsHash, "settingsHash");
        artifacts = deepCopy(artifacts);
        dependencies = Collections.unmodifiableSortedSet(new TreeSet<>(dependencies));
    }

    private static SortedMap<String, byte[]> deepCopy(SortedMap<String, byte[]> source) {
        TreeMap<String, byte[]> copy = new TreeMap<>();
        for (Map.Entry<String, byte[]> entry : source.entrySet()) {
            copy.put(entry.getKey(), entry.getValue().clone());
        }
        return Collections.unmodifiableSortedMap(copy);
    }

    /**
     * Liefert eine tiefe Kopie der Artefakte.
     *
     * @return Artefakte (Name → Bytes)
     */
    @Override
    public SortedMap<String, byte[]> artifacts() {
        return deepCopy(artifacts);
    }

    /**
     * Liefert ein einzelnes Artefakt.
     *
     * @param name Artefaktname
     * @return Kopie der Bytes oder {@code null}
     */
    public byte[] artifact(String name) {
        byte[] data = artifacts.get(name);
        return data == null ? null : data.clone();
    }

    /**
     * Liefert die Inhalts-Hashes aller Artefakte.
     *
     * @return Name → Hash, sortiert
     */
    public SortedMap<String, ContentHash> artifactHashes() {
        TreeMap<String, ContentHash> hashes = new TreeMap<>();
        for (Map.Entry<String, byte[]> entry : artifacts.entrySet()) {
            hashes.put(entry.getKey(), ContentHash.of(entry.getValue()));
        }
        return Collections.unmodifiableSortedMap(hashes);
    }

    /**
     * Liefert einen deterministischen Fingerabdruck über das gesamte Ergebnis.
     *
     * @return BLAKE3-Hash
     */
    public ContentHash fingerprint() {
        Blake3 hasher = new Blake3();
        update(hasher, importerId.getBytes(StandardCharsets.UTF_8));
        update(hasher, ByteBuffer.allocate(4).putInt(importerVersion).array());
        update(hasher, sourceHash.toBytes());
        update(hasher, settingsHash.toBytes());
        for (Map.Entry<String, byte[]> entry : artifacts.entrySet()) {
            update(hasher, entry.getKey().getBytes(StandardCharsets.UTF_8));
            update(hasher, entry.getValue());
        }
        for (AssetGuid dependency : dependencies) {
            update(hasher, dependency.toString().getBytes(StandardCharsets.UTF_8));
        }
        return ContentHash.fromBytes(hasher.digest());
    }

    private static void update(Blake3 hasher, byte[] data) {
        hasher.update(ByteBuffer.allocate(8).putLong(data.length).array(), 0, 8);
        hasher.update(data, 0, data.length);
    }

    /**
     * Erzeugt den zugehörigen Datenbankeintrag.
     *
     * @param sourcePath relativer Quellpfad
     * @return Eintrag für die {@link ImportDatabase}
     */
    public ImportRecord toRecord(String sourcePath) {
        return new ImportRecord(guid, sourcePath, importerId, importerVersion, settingsHash, sourceHash,
                artifactHashes());
    }
}
