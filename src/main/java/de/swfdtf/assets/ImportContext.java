package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;

import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Einziger Ausgabekanal eines {@link AssetImporter} ({@code #5624}).
 *
 * <p>Sammelt Artefakte (Name → Bytes) und deklarierte Abhängigkeiten auf andere Assets ({@code #5625}).
 * Artefaktnamen sind auf {@code [a-z0-9._/-]} beschränkt, eindeutig und werden kanonisch sortiert. Nach dem
 * Versiegeln durch {@link AssetImporter#execute(AssetImporter, AssetGuid, byte[], ImportSettings)} sind weitere
 * Schreibversuche Fehler. Nicht thread-sicher.</p>
 */
public final class ImportContext {

    private static final Pattern ARTIFACT_NAME = Pattern.compile("[a-z0-9][a-z0-9._/-]{0,127}");

    private final AssetGuid guid;
    private final TreeMap<String, byte[]> artifacts = new TreeMap<>();
    private final TreeSet<AssetGuid> dependencies = new TreeSet<>();
    private boolean sealed;

    /**
     * Erstellt einen Kontext für ein Asset.
     *
     * @param guid GUID des importierten Assets
     */
    public ImportContext(AssetGuid guid) {
        this.guid = Objects.requireNonNull(guid, "guid");
    }

    /**
     * Liefert die GUID des importierten Assets.
     *
     * @return GUID
     */
    public AssetGuid guid() {
        return guid;
    }

    /**
     * Schreibt ein Artefakt.
     *
     * @param name eindeutiger Artefaktname ({@code [a-z0-9._/-]}, max. 128 Zeichen)
     * @param data Inhalt (wird kopiert)
     * @throws IllegalArgumentException bei ungültigem oder doppeltem Namen
     * @throws IllegalStateException wenn der Kontext versiegelt ist
     */
    public void writeArtifact(String name, byte[] data) {
        checkOpen();
        if (name == null || !ARTIFACT_NAME.matcher(name).matches() || name.contains("..")) {
            throw new IllegalArgumentException("Ungültiger Artefaktname: " + name);
        }
        if (artifacts.containsKey(name)) {
            throw new IllegalArgumentException("Artefakt doppelt geschrieben: " + name);
        }
        artifacts.put(name, Objects.requireNonNull(data, "data").clone());
    }

    /**
     * Deklariert eine Abhängigkeit auf ein anderes Asset (z. B. Karte → Tileset).
     *
     * @param other GUID des benötigten Assets
     * @throws IllegalArgumentException bei Selbstabhängigkeit
     * @throws IllegalStateException wenn der Kontext versiegelt ist
     */
    public void dependsOn(AssetGuid other) {
        checkOpen();
        if (guid.equals(Objects.requireNonNull(other, "other"))) {
            throw new IllegalArgumentException("Asset kann nicht von sich selbst abhängen: " + other);
        }
        dependencies.add(other);
    }

    /**
     * Prüft, ob der Kontext versiegelt ist.
     *
     * @return {@code true} nach Abschluss des Imports
     */
    public boolean isSealed() {
        return sealed;
    }

    ImportResult seal(String importerId, int importerVersion, byte[] source, ImportSettings settings) {
        checkOpen();
        sealed = true;
        return new ImportResult(guid, importerId, importerVersion, ContentHash.of(source), settings.hash(),
                artifacts, dependencies);
    }

    private void checkOpen() {
        if (sealed) {
            throw new IllegalStateException("ImportContext ist versiegelt");
        }
    }
}
