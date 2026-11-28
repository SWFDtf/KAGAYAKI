package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Index der stabilen Asset-GUIDs eines Projektordners über {@code .vmeta}-Sidecars ({@code #5623}).
 *
 * <p>{@link #scan()} legt für jede Quelldatei ohne Sidecar eine neue {@code .vmeta} mit UUIDv7 an und baut die
 * Zuordnung GUID ↔ relativer Pfad auf. Skripte referenzieren Assets über {@code guid:<uuid>}
 * ({@link #referenceOf(Path)}), sodass Umbenennen/Verschieben Referenzen nicht bricht:</p>
 * <ul>
 *   <li>Wird die Sidecar mitverschoben ({@link #moveAsset(Path, Path)}, Studio, {@code git mv} beider Dateien),
 *       wandert die GUID einfach mit.</li>
 *   <li>Wird nur die Quelldatei verschoben (Dateimanager), bleibt die Sidecar verwaist zurück. Der nächste
 *       {@link #scan()} ordnet sie über den zuletzt bekannten BLAKE3-Inhalts-Hash der neuen Datei zu, schreibt die
 *       Sidecar dorthin und löscht die verwaiste.</li>
 *   <li>Kopien inklusive Sidecar (doppelte GUID) erhalten eine neue GUID; der bisherige Pfad behält die alte.</li>
 * </ul>
 * <p>Ordner, deren Name mit {@code .} beginnt (z. B. {@code .kagayaki}), werden ignoriert. Die Inhalts-Hashes
 * leben im Speicher dieser Instanz. Nicht thread-sicher.</p>
 */
public final class AssetGuidIndex {

    /** Präfix von GUID-Referenzen in Skripten. */
    public static final String REFERENCE_PREFIX = "guid:";

    private final Path root;
    private final Function<Path, String> importerIdResolver;
    private final Map<AssetGuid, Path> pathByGuid = new TreeMap<>();
    private final Map<Path, AssetGuid> guidByPath = new TreeMap<>();
    private final Map<AssetGuid, AssetMeta> metaByGuid = new HashMap<>();
    private final Map<AssetGuid, ContentHash> lastKnownHash = new HashMap<>();

    /**
     * Ergebnis eines {@link #scan()}.
     *
     * @param created Quelldateien, für die eine neue Sidecar angelegt wurde
     * @param relinked Quelldateien, denen eine verwaiste Sidecar per Inhalts-Hash zugeordnet wurde
     * @param duplicated Quelldateien mit kopierter (doppelter) GUID, die eine neue GUID erhielten
     * @param orphaned verbliebene Sidecars ohne Quelldatei
     */
    public record ScanReport(List<Path> created, List<Path> relinked, List<Path> duplicated, List<Path> orphaned) {

        /**
         * Erstellt unveränderliche Kopien.
         *
         * @param created neu angelegte Sidecars
         * @param relinked neu zugeordnete Sidecars
         * @param duplicated Dateien mit neuer GUID wegen Kopie
         * @param orphaned verwaiste Sidecars
         */
        public ScanReport {
            created = List.copyOf(created);
            relinked = List.copyOf(relinked);
            duplicated = List.copyOf(duplicated);
            orphaned = List.copyOf(orphaned);
        }
    }

    /**
     * Erstellt einen Index.
     *
     * @param root Projektordner
     * @param importerIdResolver bestimmt die Importer-ID für neue Sidecars aus dem relativen Pfad
     */
    public AssetGuidIndex(Path root, Function<Path, String> importerIdResolver) {
        this.root = Objects.requireNonNull(root, "root").toAbsolutePath().normalize();
        this.importerIdResolver = Objects.requireNonNull(importerIdResolver, "importerIdResolver");
    }

    /**
     * Gleicht den Index mit dem Dateisystem ab und legt fehlende Sidecars an.
     *
     * @return Bericht über angelegte, neu zugeordnete, duplizierte und verwaiste Sidecars
     * @throws IOException bei Dateisystemfehlern
     */
    public ScanReport scan() throws IOException {
        List<Path> sources = new ArrayList<>();
        List<Path> sidecars = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            walk.filter(Files::isRegularFile)
                    .map(root::relativize)
                    .filter(rel -> !isHidden(rel))
                    .sorted()
                    .forEach(rel -> (AssetMeta.isSidecar(rel) ? sidecars : sources).add(rel));
        }

        Map<AssetGuid, Path> previousPaths = new HashMap<>(pathByGuid);
        Map<AssetGuid, List<Path>> claims = new LinkedHashMap<>();
        Map<Path, AssetMeta> metas = new HashMap<>();
        List<Path> withoutSidecar = new ArrayList<>();
        for (Path source : sources) {
            Path sidecar = AssetMeta.sidecarOf(source);
            if (Files.isRegularFile(root.resolve(sidecar))) {
                AssetMeta meta = AssetMeta.read(root.resolve(sidecar));
                metas.put(source, meta);
                claims.computeIfAbsent(meta.guid(), ignored -> new ArrayList<>()).add(source);
            } else {
                withoutSidecar.add(source);
            }
        }

        pathByGuid.clear();
        guidByPath.clear();
        metaByGuid.clear();
        List<Path> duplicated = new ArrayList<>();
        for (Map.Entry<AssetGuid, List<Path>> claim : claims.entrySet()) {
            List<Path> claimants = claim.getValue();
            Path previous = previousPaths.get(claim.getKey());
            Path owner = previous != null && claimants.contains(previous) ? previous : claimants.get(0);
            register(owner, metas.get(owner));
            for (Path other : claimants) {
                if (!other.equals(owner)) {
                    AssetMeta old = metas.get(other);
                    AssetMeta fresh = new AssetMeta(AssetGuid.newGuid(), old.importerId(), old.settings());
                    fresh.write(root.resolve(AssetMeta.sidecarOf(other)));
                    register(other, fresh);
                    duplicated.add(other);
                }
            }
        }

        List<Path> orphanSidecars = new ArrayList<>();
        for (Path sidecar : sidecars) {
            String name = sidecar.getFileName().toString();
            String sourceName = name.substring(0, name.length() - AssetMeta.SIDECAR_EXTENSION.length());
            Path source = sidecar.resolveSibling(sourceName);
            if (!Files.isRegularFile(root.resolve(source))) {
                orphanSidecars.add(sidecar);
            }
        }

        Map<ContentHash, Path> candidatesByHash = new HashMap<>();
        Map<Path, ContentHash> newSourceHashes = new HashMap<>();
        for (Path source : withoutSidecar) {
            ContentHash hash = hashOf(source);
            newSourceHashes.put(source, hash);
            candidatesByHash.putIfAbsent(hash, source);
        }
        List<Path> relinked = new ArrayList<>();
        Iterator<Path> orphanIt = orphanSidecars.iterator();
        while (orphanIt.hasNext()) {
            Path orphan = orphanIt.next();
            AssetMeta meta = AssetMeta.read(root.resolve(orphan));
            ContentHash known = lastKnownHash.get(meta.guid());
            Path target = known == null ? null : candidatesByHash.get(known);
            if (target != null && !pathByGuid.containsKey(meta.guid())) {
                meta.write(root.resolve(AssetMeta.sidecarOf(target)));
                Files.delete(root.resolve(orphan));
                register(target, meta);
                candidatesByHash.remove(known);
                withoutSidecar.remove(target);
                relinked.add(target);
                orphanIt.remove();
            }
        }

        List<Path> created = new ArrayList<>();
        for (Path source : withoutSidecar) {
            AssetMeta meta = new AssetMeta(
                    AssetGuid.newGuid(), importerIdResolver.apply(source), ImportSettings.EMPTY);
            meta.write(root.resolve(AssetMeta.sidecarOf(source)));
            register(source, meta);
            created.add(source);
        }

        for (Map.Entry<AssetGuid, Path> entry : pathByGuid.entrySet()) {
            ContentHash hash = newSourceHashes.get(entry.getValue());
            lastKnownHash.put(entry.getKey(), hash != null ? hash : hashOf(entry.getValue()));
        }
        return new ScanReport(created, relinked, duplicated, orphanSidecars);
    }

    /**
     * Verschiebt eine Quelldatei samt Sidecar (legt Zielordner an) und aktualisiert den Index.
     *
     * @param fromRelative bisheriger relativer Pfad
     * @param toRelative neuer relativer Pfad
     * @throws IOException bei Dateisystemfehlern
     * @throws IllegalArgumentException wenn die Quelle nicht indiziert ist
     */
    public void moveAsset(Path fromRelative, Path toRelative) throws IOException {
        Path from = fromRelative.normalize();
        Path to = toRelative.normalize();
        AssetGuid guid = guidByPath.get(from);
        if (guid == null) {
            throw new IllegalArgumentException("Nicht indiziertes Asset: " + fromRelative);
        }
        Path target = root.resolve(to);
        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        Files.move(root.resolve(from), target, StandardCopyOption.ATOMIC_MOVE);
        Files.move(root.resolve(AssetMeta.sidecarOf(from)), root.resolve(AssetMeta.sidecarOf(to)),
                StandardCopyOption.ATOMIC_MOVE);
        guidByPath.remove(from);
        guidByPath.put(to, guid);
        pathByGuid.put(guid, to);
    }

    /**
     * Liefert die GUID eines relativen Pfads.
     *
     * @param relativePath Pfad relativ zum Projektordner
     * @return GUID, falls indiziert
     */
    public Optional<AssetGuid> guidOf(Path relativePath) {
        return Optional.ofNullable(guidByPath.get(relativePath.normalize()));
    }

    /**
     * Liefert den aktuellen relativen Pfad einer GUID.
     *
     * @param guid Asset-GUID
     * @return Pfad, falls indiziert
     */
    public Optional<Path> pathOf(AssetGuid guid) {
        return Optional.ofNullable(pathByGuid.get(guid));
    }

    /**
     * Liefert die Metadaten einer GUID.
     *
     * @param guid Asset-GUID
     * @return Metadaten, falls indiziert
     */
    public Optional<AssetMeta> metaOf(AssetGuid guid) {
        return Optional.ofNullable(metaByGuid.get(guid));
    }

    /**
     * Liefert die umbenennungsstabile Skriptreferenz {@code guid:<uuid>} eines Assets.
     *
     * @param relativePath Pfad relativ zum Projektordner
     * @return Referenztext
     * @throws IllegalArgumentException wenn der Pfad nicht indiziert ist
     */
    public String referenceOf(Path relativePath) {
        AssetGuid guid = guidByPath.get(relativePath.normalize());
        if (guid == null) {
            throw new IllegalArgumentException("Nicht indiziertes Asset: " + relativePath);
        }
        return REFERENCE_PREFIX + guid;
    }

    /**
     * Löst eine Skriptreferenz {@code guid:<uuid>} auf den aktuellen relativen Pfad auf.
     *
     * @param reference Referenztext
     * @return aktueller Pfad, falls die Referenz gültig ist
     */
    public Optional<Path> resolve(String reference) {
        if (reference == null || !reference.startsWith(REFERENCE_PREFIX)) {
            return Optional.empty();
        }
        try {
            return pathOf(AssetGuid.parse(reference.substring(REFERENCE_PREFIX.length())));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    /**
     * Liefert den absoluten Projektordner.
     *
     * @return Projektordner
     */
    public Path root() {
        return root;
    }

    /**
     * Liefert die Anzahl indizierter Assets.
     *
     * @return Anzahl
     */
    public int size() {
        return pathByGuid.size();
    }

    private void register(Path source, AssetMeta meta) {
        pathByGuid.put(meta.guid(), source);
        guidByPath.put(source, meta.guid());
        metaByGuid.put(meta.guid(), meta);
    }

    private ContentHash hashOf(Path relative) throws IOException {
        return ContentHash.of(Files.readAllBytes(root.resolve(relative)));
    }

    private static boolean isHidden(Path relative) {
        for (Path part : relative) {
            String name = part.toString();
            if (name.startsWith(".") || name.endsWith(".vmeta.tmp")) {
                return true;
            }
        }
        return false;
    }
}
