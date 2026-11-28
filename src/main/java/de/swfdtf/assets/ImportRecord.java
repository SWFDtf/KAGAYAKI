package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Eintrag der {@link ImportDatabase} für ein Quell-Asset ({@code #5622}).
 *
 * @param guid Asset-GUID
 * @param sourcePath relativer Quellpfad zum Importzeitpunkt (informativ)
 * @param importerId ID des verwendeten Importers
 * @param importerVersion Version des verwendeten Importers
 * @param settingsHash Hash der Importeinstellungen
 * @param sourceHash Hash der Quellbytes
 * @param artifacts erzeugte Artefakte (Name → Inhalts-Hash), sortiert
 */
public record ImportRecord(
        AssetGuid guid,
        String sourcePath,
        String importerId,
        int importerVersion,
        ContentHash settingsHash,
        ContentHash sourceHash,
        SortedMap<String, ContentHash> artifacts
) {

    private static final int FORMAT_VERSION = 1;

    /**
     * Prüft die Komponenten und kopiert die Artefaktliste unveränderlich.
     *
     * @param guid Asset-GUID
     * @param sourcePath relativer Quellpfad
     * @param importerId Importer-ID
     * @param importerVersion Importer-Version
     * @param settingsHash Einstellungs-Hash
     * @param sourceHash Quell-Hash
     * @param artifacts Artefakte
     */
    public ImportRecord {
        Objects.requireNonNull(guid, "guid");
        Objects.requireNonNull(sourcePath, "sourcePath");
        Objects.requireNonNull(importerId, "importerId");
        Objects.requireNonNull(settingsHash, "settingsHash");
        Objects.requireNonNull(sourceHash, "sourceHash");
        artifacts = Collections.unmodifiableSortedMap(new TreeMap<>(Objects.requireNonNull(artifacts, "artifacts")));
    }

    /**
     * Prüft, ob der Eintrag noch aktuell ist.
     *
     * @param currentImporterVersion aktuelle Importer-Version
     * @param currentSettingsHash aktueller Einstellungs-Hash
     * @param currentSourceHash aktueller Quell-Hash
     * @return {@code true}, wenn kein Reimport nötig ist
     */
    public boolean isUpToDate(int currentImporterVersion, ContentHash currentSettingsHash,
            ContentHash currentSourceHash) {
        return importerVersion == currentImporterVersion
                && settingsHash.equals(currentSettingsHash)
                && sourceHash.equals(currentSourceHash);
    }

    /**
     * Serialisiert den Eintrag binär.
     *
     * @return Bytes
     */
    public byte[] encode() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(FORMAT_VERSION);
            out.writeLong(guid.uuid().getMostSignificantBits());
            out.writeLong(guid.uuid().getLeastSignificantBits());
            out.writeUTF(sourcePath);
            out.writeUTF(importerId);
            out.writeInt(importerVersion);
            out.write(settingsHash.toBytes());
            out.write(sourceHash.toBytes());
            out.writeInt(artifacts.size());
            for (Map.Entry<String, ContentHash> entry : artifacts.entrySet()) {
                out.writeUTF(entry.getKey());
                out.write(entry.getValue().toBytes());
            }
            out.flush();
            return bytes.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /**
     * Liest einen mit {@link #encode()} erzeugten Eintrag.
     *
     * @param data Bytes
     * @return Eintrag
     * @throws IllegalArgumentException bei ungültigen Daten
     */
    public static ImportRecord decode(byte[] data) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int version = in.readUnsignedByte();
            if (version != FORMAT_VERSION) {
                throw new IllegalArgumentException("Unbekannte ImportRecord-Version: " + version);
            }
            AssetGuid guid = new AssetGuid(new UUID(in.readLong(), in.readLong()));
            String sourcePath = in.readUTF();
            String importerId = in.readUTF();
            int importerVersion = in.readInt();
            ContentHash settingsHash = readHash(in);
            ContentHash sourceHash = readHash(in);
            int count = in.readInt();
            TreeMap<String, ContentHash> artifacts = new TreeMap<>();
            for (int i = 0; i < count; i++) {
                artifacts.put(in.readUTF(), readHash(in));
            }
            return new ImportRecord(guid, sourcePath, importerId, importerVersion, settingsHash, sourceHash,
                    artifacts);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Ungültiger ImportRecord", ex);
        }
    }

    private static ContentHash readHash(DataInputStream in) throws IOException {
        byte[] hash = new byte[32];
        in.readFully(hash);
        return ContentHash.fromBytes(hash);
    }
}
