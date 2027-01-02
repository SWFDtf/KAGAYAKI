package de.swfdtf.assets;

import de.swfdtf.state.Blake3;
import de.swfdtf.state.ContentHash;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Zusammengesetzter Cache-Schlüssel aus Quell-Hash, Einstellungs-Hash, Importer-ID/-Version, Zielplattform
 * und sortierten Abhängigkeits-Hashes ({@code #5684}).
 *
 * <p>Jeder Faktor wird längenpräfigiert in den BLAKE3-Hash eingespeist und kann über
 * {@link #changedFactors(CompositeCacheKey)} getrennt gegen einen anderen Schlüssel geprüft werden.</p>
 */
public final class CompositeCacheKey {

    /** Einzelner Einflussfaktor eines zusammengesetzten Cache-Schlüssels. */
    public enum Factor {
        /** Hash der Quelldatei. */
        SOURCE,
        /** Hash der Importeinstellungen. */
        SETTINGS,
        /** Importer-ID oder -Version. */
        IMPORTER,
        /** Zielplattform (z. B. {@code desktop-vulkan}, {@code web-wasm32}). */
        PLATFORM,
        /** Hashes der direkten/transitiven Abhängigkeiten. */
        DEPENDENCIES
    }

    private final ContentHash sourceHash;
    private final ContentHash settingsHash;
    private final String importerId;
    private final int importerVersion;
    private final String targetPlatform;
    private final SortedMap<String, ContentHash> dependencyHashes;
    private final ContentHash hash;

    /**
     * Erzeugt einen neuen zusammengesetzten Cache-Schlüssel.
     *
     * @param sourceHash Hash der Quellbytes
     * @param settingsHash Hash der Importeinstellungen
     * @param importerId Importer-ID (nicht leer)
     * @param importerVersion Importer-Version (&ge; 1)
     * @param targetPlatform Zielplattform-Kennung (nicht leer, wird kleingeschrieben normalisiert)
     * @param dependencyHashes Abhängigkeitsname bzw. -GUID auf Inhalts-Hash (wird sortiert kopiert)
     */
    public CompositeCacheKey(ContentHash sourceHash, ContentHash settingsHash, String importerId,
            int importerVersion, String targetPlatform, Map<String, ContentHash> dependencyHashes) {
        this.sourceHash = Objects.requireNonNull(sourceHash, "sourceHash");
        this.settingsHash = Objects.requireNonNull(settingsHash, "settingsHash");
        this.importerId = Objects.requireNonNull(importerId, "importerId");
        if (importerId.isBlank()) {
            throw new IllegalArgumentException("importerId darf nicht leer sein");
        }
        if (importerVersion < 1) {
            throw new IllegalArgumentException("importerVersion muss >= 1 sein: " + importerVersion);
        }
        this.importerVersion = importerVersion;
        Objects.requireNonNull(targetPlatform, "targetPlatform");
        String normPlatform = targetPlatform.trim().toLowerCase(Locale.ROOT);
        if (normPlatform.isEmpty()) {
            throw new IllegalArgumentException("targetPlatform darf nicht leer sein");
        }
        this.targetPlatform = normPlatform;
        TreeMap<String, ContentHash> copy = new TreeMap<>();
        for (Map.Entry<String, ContentHash> entry : Objects.requireNonNull(dependencyHashes, "dependencyHashes")
                .entrySet()) {
            copy.put(Objects.requireNonNull(entry.getKey(), "dependencyKey"),
                    Objects.requireNonNull(entry.getValue(), "dependencyHash"));
        }
        this.dependencyHashes = Collections.unmodifiableSortedMap(copy);
        this.hash = computeHash();
    }

    /**
     * Liefert den kombinierten BLAKE3-Hash aller Faktoren.
     *
     * @return Cache-Schlüssel-Hash
     */
    public ContentHash hash() {
        return hash;
    }

    /**
     * Liefert den Quell-Hash.
     *
     * @return Quell-Hash
     */
    public ContentHash sourceHash() {
        return sourceHash;
    }

    /**
     * Liefert den Einstellungs-Hash.
     *
     * @return Einstellungs-Hash
     */
    public ContentHash settingsHash() {
        return settingsHash;
    }

    /**
     * Liefert die Importer-ID.
     *
     * @return Importer-ID
     */
    public String importerId() {
        return importerId;
    }

    /**
     * Liefert die Importer-Version.
     *
     * @return Importer-Version
     */
    public int importerVersion() {
        return importerVersion;
    }

    /**
     * Liefert die normalisierte Zielplattform.
     *
     * @return Zielplattform
     */
    public String targetPlatform() {
        return targetPlatform;
    }

    /**
     * Liefert die sortierten Abhängigkeits-Hashes.
     *
     * @return unveränderliche, sortierte Map
     */
    public SortedMap<String, ContentHash> dependencyHashes() {
        return dependencyHashes;
    }

    /**
     * Erzeugt eine Kopie mit geänderter Zielplattform.
     *
     * @param newPlatform neue Zielplattform
     * @return neuer Schlüssel
     */
    public CompositeCacheKey withPlatform(String newPlatform) {
        return new CompositeCacheKey(sourceHash, settingsHash, importerId, importerVersion,
                newPlatform, dependencyHashes);
    }

    /**
     * Erzeugt eine Kopie mit geändertem Quell-Hash.
     *
     * @param newSourceHash neuer Quell-Hash
     * @return neuer Schlüssel
     */
    public CompositeCacheKey withSourceHash(ContentHash newSourceHash) {
        return new CompositeCacheKey(newSourceHash, settingsHash, importerId, importerVersion,
                targetPlatform, dependencyHashes);
    }

    /**
     * Erzeugt eine Kopie mit geändertem Einstellungs-Hash.
     *
     * @param newSettingsHash neuer Einstellungs-Hash
     * @return neuer Schlüssel
     */
    public CompositeCacheKey withSettingsHash(ContentHash newSettingsHash) {
        return new CompositeCacheKey(sourceHash, newSettingsHash, importerId, importerVersion,
                targetPlatform, dependencyHashes);
    }

    /**
     * Erzeugt eine Kopie mit geänderter Importer-Version.
     *
     * @param newVersion neue Importer-Version
     * @return neuer Schlüssel
     */
    public CompositeCacheKey withImporterVersion(int newVersion) {
        return new CompositeCacheKey(sourceHash, settingsHash, importerId, newVersion,
                targetPlatform, dependencyHashes);
    }

    /**
     * Erzeugt eine Kopie mit geänderten Abhängigkeits-Hashes.
     *
     * @param newDependencies neue Abhängigkeiten
     * @return neuer Schlüssel
     */
    public CompositeCacheKey withDependencies(Map<String, ContentHash> newDependencies) {
        return new CompositeCacheKey(sourceHash, settingsHash, importerId, importerVersion,
                targetPlatform, newDependencies);
    }

    /**
     * Ermittelt, welche einzelnen Faktoren sich gegenüber {@code other} unterscheiden.
     *
     * @param other Vergleichsschlüssel
     * @return unveränderliche Menge der abweichenden Faktoren
     */
    public Set<Factor> changedFactors(CompositeCacheKey other) {
        Objects.requireNonNull(other, "other");
        EnumSet<Factor> diff = EnumSet.noneOf(Factor.class);
        if (!sourceHash.equals(other.sourceHash)) {
            diff.add(Factor.SOURCE);
        }
        if (!settingsHash.equals(other.settingsHash)) {
            diff.add(Factor.SETTINGS);
        }
        if (!importerId.equals(other.importerId) || importerVersion != other.importerVersion) {
            diff.add(Factor.IMPORTER);
        }
        if (!targetPlatform.equals(other.targetPlatform)) {
            diff.add(Factor.PLATFORM);
        }
        if (!dependencyHashes.equals(other.dependencyHashes)) {
            diff.add(Factor.DEPENDENCIES);
        }
        return Collections.unmodifiableSet(diff);
    }

    private ContentHash computeHash() {
        Blake3 hasher = new Blake3();
        feedBytes(hasher, sourceHash.toBytes());
        feedBytes(hasher, settingsHash.toBytes());
        feedString(hasher, importerId);
        feedInt(hasher, importerVersion);
        feedString(hasher, targetPlatform);
        feedInt(hasher, dependencyHashes.size());
        for (Map.Entry<String, ContentHash> entry : dependencyHashes.entrySet()) {
            feedString(hasher, entry.getKey());
            feedBytes(hasher, entry.getValue().toBytes());
        }
        return ContentHash.fromBytes(hasher.digest());
    }

    private static void feedInt(Blake3 hasher, int value) {
        byte[] bytes = ByteBuffer.allocate(Integer.BYTES).putInt(value).array();
        hasher.update(bytes, 0, bytes.length);
    }

    private static void feedString(Blake3 hasher, String value) {
        feedBytes(hasher, value.getBytes(StandardCharsets.UTF_8));
    }

    private static void feedBytes(Blake3 hasher, byte[] data) {
        feedInt(hasher, data.length);
        hasher.update(data, 0, data.length);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof CompositeCacheKey other && hash.equals(other.hash)
                && sourceHash.equals(other.sourceHash)
                && settingsHash.equals(other.settingsHash)
                && importerId.equals(other.importerId)
                && importerVersion == other.importerVersion
                && targetPlatform.equals(other.targetPlatform)
                && dependencyHashes.equals(other.dependencyHashes);
    }

    @Override
    public int hashCode() {
        return hash.hashCode();
    }

    @Override
    public String toString() {
        return "CompositeCacheKey[" + importerId + "@" + importerVersion
                + ", platform=" + targetPlatform + ", hash=" + hash.toHex() + "]";
    }
}
