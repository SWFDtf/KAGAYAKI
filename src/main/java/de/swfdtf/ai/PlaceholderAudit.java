package de.swfdtf.ai;

import de.swfdtf.assets.AssetMeta;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Findet verbliebene KI-Platzhalter in einem Projekt ({@code #6046}, {@code #6047}).
 *
 * <p>Ein Platzhalter gilt als ersetzt, sobald sich seine Datei seit der Erzeugung ändert (SHA-256 weicht vom
 * Sidecar-Wert ab) oder die Datei fehlt. Verbliebene Platzhaltersprache ist ein {@link Severity#ERROR}, verbliebene
 * Platzhalterbilder eine {@link Severity#WARNING}.
 */
public final class PlaceholderAudit {

    private PlaceholderAudit() {
    }

    /** Schweregrad eines Fundes. */
    public enum Severity {
        /** Blockiert den Release-Build. */
        ERROR,
        /** Meldet den Fund, blockiert den Release-Build nicht. */
        WARNING
    }

    /**
     * Ein verbliebener Platzhalter.
     *
     * @param asset Platzhalterdatei
     * @param kind Art des Platzhalters
     * @param severity Schweregrad
     * @param message menschenlesbare Meldung
     */
    public record Finding(Path asset, PlaceholderKind kind, Severity severity, String message) {

        /**
         * Erstellt den Fund.
         */
        public Finding {
            Objects.requireNonNull(asset, "asset");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(severity, "severity");
            Objects.requireNonNull(message, "message");
        }
    }

    /**
     * Durchsucht ein Projektverzeichnis nach Sidecars mit Platzhaltermarke und prüft, ob die Datei unverändert ist.
     *
     * @param projectRoot Projektwurzel, muss existieren
     * @return verbliebene Platzhalter in Pfadreihenfolge
     * @throws IOException bei E/A-Fehlern oder beschädigten Sidecars
     */
    public static List<Finding> scan(Path projectRoot) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");
        List<Path> sidecars;
        try (Stream<Path> walk = Files.walk(projectRoot)) {
            sidecars = walk.filter(Files::isRegularFile).filter(AssetMeta::isSidecar).sorted().toList();
        }
        List<Finding> findings = new ArrayList<>();
        for (Path sidecar : sidecars) {
            AssetMeta meta = AssetMeta.read(sidecar);
            String kind = meta.settings().get(PlaceholderMedia.KIND_SETTING, "");
            if (kind.isEmpty()) {
                continue;
            }
            String name = sidecar.getFileName().toString();
            int suffix = name.length() - AssetMeta.SIDECAR_EXTENSION.length();
            Path asset = sidecar.resolveSibling(name.substring(0, suffix));
            if (!Files.isRegularFile(asset)) {
                continue;
            }
            String recorded = meta.settings().get(PlaceholderMedia.HASH_SETTING, "");
            if (!sha256Hex(Files.readAllBytes(asset)).equals(recorded)) {
                continue;
            }
            PlaceholderKind placeholder = PlaceholderKind.valueOf(kind);
            if (placeholder == PlaceholderKind.VOICE) {
                findings.add(new Finding(asset, placeholder, Severity.ERROR,
                        "Platzhalterstimme ohne Ersatz: " + asset));
            } else {
                findings.add(new Finding(asset, placeholder, Severity.WARNING,
                        "Platzhalterbild ohne Ersatz: " + asset));
            }
        }
        return findings;
    }

    static String sha256Hex(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 ist in jeder Java-21-Laufzeit verfügbar", e);
        }
    }
}
